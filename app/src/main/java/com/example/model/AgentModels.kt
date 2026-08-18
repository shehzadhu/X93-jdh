package com.example.model

import java.util.UUID

data class AgentConfig(
    val baseUrl: String = "https://dark-cell-12ae.ffshehzadffff.workers.dev/v1",
    val apiKey: String = "sk-RL0ImWXErOYd39fzvk5OFLK0wWfeShToRjnFv2Kgv5bIMJKE",
    val model: String = "gpt-5.6-sol",
    val temperature: Float = 0.4f,
    val autoFixErrors: Boolean = true,
    val continuousMode: Boolean = true,
    val lowRamMode: Boolean = true, // Highly optimized for 1GB RAM devices
    val defaultAssistantEnabled: Boolean = true
)

enum class MessageRole {
    USER, ASSISTANT, TOOL, SYSTEM
}

enum class ToolStatus {
    PENDING, RUNNING, SUCCESS, FAILED
}

data class ToolCall(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val arguments: Map<String, String>,
    val status: ToolStatus = ToolStatus.PENDING,
    val result: String? = null,
    val error: String? = null,
    val executionTimeMs: Long = 0
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: MessageRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val toolCalls: List<ToolCall> = emptyList(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val tokensUsed: Int = 0
)

data class ProjectFile(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long = 0,
    val lastModified: Long = System.currentTimeMillis(),
    val content: String = ""
)

data class TerminalLog(
    val id: String = UUID.randomUUID().toString(),
    val command: String,
    val output: String,
    val exitCode: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val isError: Boolean = exitCode != 0
)

data class DeviceDiagnostics(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val ramUsedMb: Long = 0,
    val ramTotalMb: Long = 1024,
    val ramFreeMb: Long = 0,
    val storageFreeGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val cpuCores: Int = 4,
    val androidVersion: String = "Android 14",
    val networkState: String = "Wi-Fi Connected",
    val allPermissionsGranted: Boolean = false
)

data class PermissionItem(
    val permission: String,
    val title: String,
    val description: String,
    val isGranted: Boolean
)
