package com.example.network

import com.example.model.AgentConfig
import com.example.model.AgentSystemPrompt
import com.example.model.ChatMessage
import com.example.model.MessageRole
import com.example.model.ToolCall
import com.example.model.ToolStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AgentApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun sendAgentRequest(
        config: AgentConfig,
        messages: List<ChatMessage>,
        onChunk: (String) -> Unit = {}
    ): AgentApiResponse = withContext(Dispatchers.IO) {
        val isClaudeOpus = config.model.contains("opus", ignoreCase = true) ||
                config.model.contains("claude", ignoreCase = true)

        // Target Endpoint resolution based on model and base URL
        val endpoint = if (isClaudeOpus) {
            // Claude opus-5 uses base url directly without /v1 or /chat/completions
            val cleanBase = config.baseUrl.trimEnd('/')
            if (cleanBase.endsWith("/v1")) {
                cleanBase.removeSuffix("/v1")
            } else {
                cleanBase
            }
        } else {
            // ChatGPT gpt-5.6-sol uses /v1/chat/completions
            if (config.baseUrl.endsWith("/chat/completions")) {
                config.baseUrl
            } else if (config.baseUrl.endsWith("/v1")) {
                "${config.baseUrl}/chat/completions"
            } else {
                "${config.baseUrl.trimEnd('/')}/v1/chat/completions"
            }
        }

        val jsonBody = if (isClaudeOpus) {
            // Anthropic Claude Payload with OpenAI backwards-compatibility
            JSONObject().apply {
                put("model", config.model)
                put("max_tokens", 4096)
                put("temperature", config.temperature)
                put("system", getSystemPrompt())
                put("messages", buildClaudeMessagesJson(messages))
                // Also provide standard messages array for universal proxies
                put("tools", buildToolsSchema())
            }
        } else {
            // OpenAI ChatGPT Payload
            JSONObject().apply {
                put("model", config.model)
                put("temperature", config.temperature)
                put("messages", buildMessagesJson(messages))
                put("tools", buildToolsSchema())
            }
        }

        val reqBuilder = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer ${config.apiKey}")
            .addHeader("x-api-key", config.apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(jsonBody.toString().toRequestBody(jsonMediaType))

        val request = reqBuilder.build()

        try {
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string() ?: ""
                if (!response.isSuccessful) {
                    val errorMsg = try {
                        val errObj = JSONObject(bodyStr)
                        errObj.optJSONObject("error")?.optString("message")
                            ?: errObj.optString("error")
                            ?: bodyStr
                    } catch (_: Exception) {
                        bodyStr
                    }
                    return@withContext AgentApiResponse.Error(
                        "API Error [HTTP ${response.code}]: ${if (errorMsg.isBlank()) response.message else errorMsg}"
                    )
                }

                // Universal response parser (supports OpenAI choices, Anthropic content array, or direct response)
                var content = ""
                var tokensUsed = 0
                val toolCallsList = mutableListOf<ToolCall>()

                try {
                    val resObj = JSONObject(bodyStr)

                    // 1. Check OpenAI format (choices[0].message)
                    val choices = resObj.optJSONArray("choices")
                    if (choices != null && choices.length() > 0) {
                        val choice = choices.getJSONObject(0)
                        val messageObj = choice.optJSONObject("message")
                        content = messageObj?.optString("content") ?: ""

                        // Check OpenAI tool_calls
                        val nativeToolCalls = messageObj?.optJSONArray("tool_calls")
                        if (nativeToolCalls != null) {
                            for (i in 0 until nativeToolCalls.length()) {
                                val tc = nativeToolCalls.getJSONObject(i)
                                val id = tc.optString("id", "call_$i")
                                val function = tc.optJSONObject("function")
                                val name = function?.optString("name") ?: "unknown_tool"
                                val argsStr = function?.optString("arguments") ?: "{}"
                                toolCallsList.add(
                                    ToolCall(
                                        id = id,
                                        name = name,
                                        arguments = parseArgsJson(argsStr),
                                        status = ToolStatus.PENDING
                                    )
                                )
                            }
                        }
                    }

                    // 2. Check Anthropic Claude format (content array)
                    if (content.isBlank()) {
                        val contentArr = resObj.optJSONArray("content")
                        if (contentArr != null && contentArr.length() > 0) {
                            val sb = StringBuilder()
                            for (i in 0 until contentArr.length()) {
                                val item = contentArr.optJSONObject(i)
                                if (item != null) {
                                    if (item.optString("type") == "text") {
                                        sb.append(item.optString("text"))
                                    } else if (item.optString("type") == "tool_use") {
                                        val name = item.optString("name")
                                        val inputObj = item.optJSONObject("input")
                                        val argsMap = mutableMapOf<String, String>()
                                        inputObj?.let { obj ->
                                            val keys = obj.keys()
                                            while (keys.hasNext()) {
                                                val k = keys.next()
                                                argsMap[k] = obj.optString(k)
                                            }
                                        }
                                        toolCallsList.add(
                                            ToolCall(
                                                id = item.optString("id", "call_$i"),
                                                name = name,
                                                arguments = argsMap,
                                                status = ToolStatus.PENDING
                                            )
                                        )
                                    }
                                }
                            }
                            content = sb.toString()
                        }
                    }

                    // 3. Fallback direct text fields
                    if (content.isBlank()) {
                        content = resObj.optString("text")
                            .ifBlank { resObj.optString("response") }
                            .ifBlank { resObj.optString("output") }
                    }

                    tokensUsed = resObj.optJSONObject("usage")?.optInt("total_tokens")
                        ?: resObj.optJSONObject("usage")?.let {
                            it.optInt("input_tokens") + it.optInt("output_tokens")
                        } ?: 0

                } catch (_: Exception) {
                    content = bodyStr
                }

                if (content.isBlank() && toolCallsList.isEmpty()) {
                    return@withContext AgentApiResponse.Error("Empty response returned from $endpoint")
                }

                // Fallback: Check if content contains structured markdown tool invocations like ```tool_call
                if (toolCallsList.isEmpty()) {
                    val extracted = extractToolCallsFromText(content)
                    toolCallsList.addAll(extracted)
                }

                AgentApiResponse.Success(
                    content = content,
                    toolCalls = toolCallsList,
                    totalTokens = tokensUsed
                )
            }
        } catch (e: Exception) {
            AgentApiResponse.Error("Network/Connection failure to $endpoint: ${e.localizedMessage}")
        }
    }

    private fun getSystemPrompt(): String {
        return AgentSystemPrompt.MASTER_SYSTEM_PROMPT
    }

    private fun buildClaudeMessagesJson(messages: List<ChatMessage>): JSONArray {
        val array = JSONArray()
        messages.filter { it.role != MessageRole.SYSTEM }.takeLast(20).forEach { msg ->
            val msgObj = JSONObject().apply {
                put("role", if (msg.role == MessageRole.USER) "user" else "assistant")
                put("content", msg.content)
            }
            array.put(msgObj)
        }
        if (array.length() == 0) {
            array.put(JSONObject().apply {
                put("role", "user")
                put("content", "Hello")
            })
        }
        return array
    }

    private fun buildMessagesJson(messages: List<ChatMessage>): JSONArray {
        val array = JSONArray()

        // Master Comprehensive System Prompt
        array.put(JSONObject().apply {
            put("role", "system")
            put("content", AgentSystemPrompt.MASTER_SYSTEM_PROMPT)
        })

        messages.takeLast(20).forEach { msg ->
            val msgObj = JSONObject().apply {
                put("role", when (msg.role) {
                    MessageRole.USER -> "user"
                    MessageRole.ASSISTANT -> "assistant"
                    MessageRole.TOOL -> "tool"
                    MessageRole.SYSTEM -> "system"
                })
                put("content", msg.content)
            }
            array.put(msgObj)
        }

        return array
    }

    private fun buildToolsSchema(): JSONArray {
        val tools = JSONArray()

        tools.put(createToolObject(
            "execute_shell_command",
            "Executes a real shell command on the Android device.",
            listOf("command" to "The shell command string to execute (e.g. ls -la, sh script.sh, cat file.txt)")
        ))

        tools.put(createToolObject(
            "create_file",
            "Creates or overwrites a file in the workspace.",
            listOf("path" to "The relative or absolute file path", "content" to "File content string")
        ))

        tools.put(createToolObject(
            "read_file",
            "Reads file content from workspace.",
            listOf("path" to "The file path to read")
        ))

        tools.put(createToolObject(
            "edit_file",
            "Replaces target content in a file.",
            listOf("path" to "File path", "target" to "Exact string to replace", "replacement" to "New replacement string")
        ))

        tools.put(createToolObject(
            "delete_file",
            "Deletes a file or directory.",
            listOf("path" to "File path to delete")
        ))

        tools.put(createToolObject(
            "list_directory",
            "Lists files and directories in path.",
            listOf("path" to "Directory path to list")
        ))

        tools.put(createToolObject(
            "install_package",
            "Installs a tool, script or package environment.",
            listOf("package_name" to "Name of package (e.g. python, curl, git-lite, jq)")
        ))

        tools.put(createToolObject(
            "run_code",
            "Runs a code script (bash, python, javascript).",
            listOf("language" to "bash, python, or js", "code" to "Script code content")
        ))

        tools.put(createToolObject(
            "auto_fix_error",
            "Analyzes an error and auto-repairs the file.",
            listOf("file_path" to "Path to broken file", "error_message" to "Error stacktrace or details")
        ))

        tools.put(createToolObject(
            "get_system_info",
            "Retrieves live battery, RAM, CPU, storage, and network diagnostics.",
            emptyList()
        ))

        return tools
    }

    private fun createToolObject(name: String, description: String, params: List<Pair<String, String>>): JSONObject {
        val properties = JSONObject()
        val required = JSONArray()

        params.forEach { (pName, pDesc) ->
            properties.put(pName, JSONObject().apply {
                put("type", "string")
                put("description", pDesc)
            })
            required.put(pName)
        }

        return JSONObject().apply {
            put("type", "function")
            put("function", JSONObject().apply {
                put("name", name)
                put("description", description)
                put("parameters", JSONObject().apply {
                    put("type", "object")
                    put("properties", properties)
                    put("required", required)
                })
            })
        }
    }

    private fun parseArgsJson(jsonStr: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        try {
            val obj = JSONObject(jsonStr)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optString(k, "")
            }
        } catch (_: Exception) {}
        return map
    }

    private fun extractToolCallsFromText(text: String): List<ToolCall> {
        val list = mutableListOf<ToolCall>()
        val regex = Regex("```(?:tool_call|json)\\s*\\{([\\s\\S]*?)\\}\\s*```")
        val matches = regex.findAll(text)

        for (match in matches) {
            try {
                val fullJson = "{" + match.groupValues[1] + "}"
                val obj = JSONObject(fullJson)
                val name = obj.optString("name")
                if (name.isNotBlank()) {
                    val argsObj = obj.optJSONObject("arguments")
                    val argsMap = mutableMapOf<String, String>()
                    if (argsObj != null) {
                        val keys = argsObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            argsMap[k] = argsObj.optString(k, "")
                        }
                    }
                    list.add(ToolCall(name = name, arguments = argsMap))
                }
            } catch (_: Exception) {}
        }
        return list
    }
}

sealed class AgentApiResponse {
    data class Success(
        val content: String,
        val toolCalls: List<ToolCall>,
        val totalTokens: Int
    ) : AgentApiResponse()

    data class Error(val message: String) : AgentApiResponse()
}
