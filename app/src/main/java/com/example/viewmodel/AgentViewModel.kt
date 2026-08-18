package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgentPreferences
import com.example.model.AgentConfig
import com.example.model.ChatMessage
import com.example.model.DeviceDiagnostics
import com.example.model.MessageRole
import com.example.model.PermissionItem
import com.example.model.ProjectFile
import com.example.model.TerminalLog
import com.example.model.ToolCall
import com.example.model.ToolStatus
import com.example.network.AgentApiClient
import com.example.network.AgentApiResponse
import com.example.service.AgentBackgroundService
import com.example.tools.AgentToolEngine
import com.example.voice.VoiceAssistantManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AgentViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AgentPreferences(application)
    val toolEngine = AgentToolEngine(application)
    private val apiClient = AgentApiClient()

    // Voice Assistant Manager with continuous hotword "Shehzad"
    val voiceManager = VoiceAssistantManager(application) { spokenText ->
        sendMessage(spokenText, speakOut = true)
    }

    // Config state
    private val _config = MutableStateFlow(prefs.loadConfig())
    val config: StateFlow<AgentConfig> = _config.asStateFlow()

    // Chat messages
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    // Loading / Busy state
    private val _isAgentBusy = MutableStateFlow(false)
    val isAgentBusy: StateFlow<Boolean> = _isAgentBusy.asStateFlow()

    // Terminal state
    private val _terminalLogs = MutableStateFlow<List<TerminalLog>>(emptyList())
    val terminalLogs: StateFlow<List<TerminalLog>> = _terminalLogs.asStateFlow()

    // Workspace files
    private val _workspaceFiles = MutableStateFlow<List<ProjectFile>>(emptyList())
    val workspaceFiles: StateFlow<List<ProjectFile>> = _workspaceFiles.asStateFlow()

    // Currently opened file in editor
    private val _activeEditorFile = MutableStateFlow<ProjectFile?>(null)
    val activeEditorFile: StateFlow<ProjectFile?> = _activeEditorFile.asStateFlow()

    // Device telemetry
    private val _diagnostics = MutableStateFlow(toolEngine.getSystemDiagnostics())
    val diagnostics: StateFlow<DeviceDiagnostics> = _diagnostics.asStateFlow()

    // Permissions
    private val _permissions = MutableStateFlow(toolEngine.getPermissionsList())
    val permissions: StateFlow<List<PermissionItem>> = _permissions.asStateFlow()

    init {
        // Welcoming friendly conversational message (ChatGPT / Gemini style)
        val welcomeMsg = ChatMessage(
            role = MessageRole.ASSISTANT,
            content = """Assalam-o-Alaikum! Main aapka personal **Shehzad AI Assistant** hoon. 

Main aapke mobile mein har kaam karne ke liye tayyar hoon:
- 🎙️ **Voice Command & Wake Word**: Sirf bolo **"Shehzad"** ya mic dabao, main foran sununga aur bol kar jawab dunga.
- ⚡ **24/7 Always Active**: Ek baar active kar do, background mein 20+ ghante tak chalta rahega.
- 🛠️ **Full Mobile Agent Power**: Files banana, terminal commands chalana, code fix karna, battery/RAM optimize karna, aur apps control karna.

Aap mujhse koi bhi sawal pooch sakte hain ya mobile ka koi bhi task karwa sakte hain!"""
        )
        _messages.value = listOf(welcomeMsg)
        refreshWorkspaceFiles()
        refreshDiagnostics()
    }

    fun refreshDiagnostics() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _diagnostics.value = toolEngine.getSystemDiagnostics()
                _permissions.value = toolEngine.getPermissionsList()
            } catch (_: Exception) {}
        }
    }

    fun updateConfig(newConfig: AgentConfig) {
        _config.value = newConfig
        prefs.saveConfig(newConfig)
    }

    fun toggleContinuous24x7Assistant() {
        voiceManager.toggleContinuousHotword()
        if (voiceManager.isContinuousHotwordActive.value) {
            AgentBackgroundService.startService(
                getApplication(),
                "24/7 Voice Assistant Active (Listening for 'Shehzad')"
            )
            voiceManager.speak("Shehzad AI Assistant active ho gaya hai. Aap kisi bhi waqt Shehzad bol sakte hain.")
        } else {
            AgentBackgroundService.stopService(getApplication())
            voiceManager.speak("Assistant pause ho gaya hai.")
        }
    }

    fun refreshWorkspaceFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val files = toolEngine.getAllWorkspaceFiles()
            _workspaceFiles.value = files
            if (_activeEditorFile.value == null && files.isNotEmpty()) {
                val firstFile = files.firstOrNull { !it.isDirectory }
                _activeEditorFile.value = firstFile
            }
        }
    }

    fun selectEditorFile(file: ProjectFile) {
        _activeEditorFile.value = file
    }

    fun saveEditorFile(content: String) {
        val current = _activeEditorFile.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            toolEngine.createFile(current.path, content)
            refreshWorkspaceFiles()
            _activeEditorFile.value = current.copy(content = content, lastModified = System.currentTimeMillis())
        }
    }

    fun executeTerminalCommand(cmd: String) {
        if (cmd.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val output = toolEngine.executeShell(cmd)
            val log = TerminalLog(
                command = cmd,
                output = output,
                exitCode = if (output.startsWith("Command failed") || output.startsWith("Shell execution error")) 1 else 0
            )
            _terminalLogs.value = _terminalLogs.value + log
            refreshWorkspaceFiles()
        }
    }

    fun clearTerminal() {
        _terminalLogs.value = emptyList()
    }

    fun sendMessage(userText: String, speakOut: Boolean = false) {
        if (userText.isBlank() || _isAgentBusy.value) return

        val userMessage = ChatMessage(
            role = MessageRole.USER,
            content = userText
        )
        _messages.value = _messages.value + userMessage
        _isAgentBusy.value = true

        viewModelScope.launch(Dispatchers.IO) {
            executeAgentAutonomousLoop(maxIterations = 5, speakOut = speakOut)
            _isAgentBusy.value = false
            refreshWorkspaceFiles()
        }
    }

    private suspend fun executeAgentAutonomousLoop(maxIterations: Int, speakOut: Boolean = false) {
        var currentIteration = 0

        while (currentIteration < maxIterations) {
            currentIteration++

            val response = apiClient.sendAgentRequest(_config.value, _messages.value)

            when (response) {
                is AgentApiResponse.Success -> {
                    val toolCalls = response.toolCalls

                    if (toolCalls.isEmpty()) {
                        // Regular assistant text response
                        val assistantMsg = ChatMessage(
                            role = MessageRole.ASSISTANT,
                            content = response.content,
                            tokensUsed = response.totalTokens
                        )
                        withContext(Dispatchers.Main) {
                            _messages.value = _messages.value + assistantMsg
                            if (speakOut || voiceManager.isContinuousHotwordActive.value) {
                                voiceManager.speak(response.content)
                            }
                        }
                        break // Done
                    } else {
                        // Execute tool calls autonomously
                        val executedToolCalls = mutableListOf<ToolCall>()
                        val toolResultsSummary = StringBuilder()

                        for (tc in toolCalls) {
                            val startT = System.currentTimeMillis()
                            val output = toolEngine.executeTool(tc.name, tc.arguments)
                            val elapsed = System.currentTimeMillis() - startT

                            val isSuccess = !output.startsWith("Error") && !output.startsWith("Command failed")
                            executedToolCalls.add(
                                tc.copy(
                                    status = if (isSuccess) ToolStatus.SUCCESS else ToolStatus.FAILED,
                                    result = output,
                                    executionTimeMs = elapsed
                                )
                            )
                            toolResultsSummary.append("[Tool: ${tc.name}]\nResult:\n$output\n\n")
                        }

                        val interimAssistantMsg = ChatMessage(
                            role = MessageRole.ASSISTANT,
                            content = response.content.ifBlank { "Executing ${toolCalls.size} background actions..." },
                            toolCalls = executedToolCalls,
                            tokensUsed = response.totalTokens
                        )

                        val toolResultMsg = ChatMessage(
                            role = MessageRole.TOOL,
                            content = toolResultsSummary.toString().trimEnd()
                        )

                        withContext(Dispatchers.Main) {
                            _messages.value = _messages.value + interimAssistantMsg + toolResultMsg
                        }
                        delay(300)
                    }
                }

                is AgentApiResponse.Error -> {
                    val errorMsg = ChatMessage(
                        role = MessageRole.ASSISTANT,
                        content = "⚠️ ${response.message}",
                        isError = true
                    )
                    withContext(Dispatchers.Main) {
                        _messages.value = _messages.value + errorMsg
                        if (speakOut) {
                            voiceManager.speak("Ek issue aaya: ${response.message}")
                        }
                    }
                    break
                }
            }
        }
    }

    fun triggerAutoFixForLastError() {
        val lastError = _terminalLogs.value.lastOrNull { it.isError }
            ?: _messages.value.lastOrNull { it.isError }

        val errorContent = when (lastError) {
            is TerminalLog -> "Command '${lastError.command}' failed:\n${lastError.output}"
            is ChatMessage -> lastError.content
            else -> "Inspect workspace for syntax and configuration errors."
        }

        sendMessage("Autonomous Self-Repair: Analyze this error and fix the affected code/files automatically:\n$errorContent", speakOut = true)
    }

    fun createNewWorkspaceFile(fileName: String, initialContent: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            toolEngine.createFile(fileName, initialContent)
            refreshWorkspaceFiles()
        }
    }

    fun deleteWorkspaceFile(filePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            toolEngine.deleteFile(filePath)
            if (_activeEditorFile.value?.path == filePath) {
                _activeEditorFile.value = null
            }
            refreshWorkspaceFiles()
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
