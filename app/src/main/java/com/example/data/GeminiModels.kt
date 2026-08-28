package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GeminiLiveToolDeclaration(
    val name: String,
    val description: String,
    val parameters: GeminiParametersSchema? = null
)

@JsonClass(generateAdapter = true)
data class GeminiParametersSchema(
    val type: String = "OBJECT",
    val properties: Map<String, GeminiPropertySchema> = emptyMap(),
    val required: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GeminiPropertySchema(
    val type: String,
    val description: String,
    val enum: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class ToolCall(
    val name: String,
    val args: Map<String, Any?> = emptyMap(),
    val id: String? = null
)

@JsonClass(generateAdapter = true)
data class ToolResponse(
    val name: String,
    val response: Map<String, Any?>
)

enum class AssistantState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val audioPcm: ByteArray? = null,
    val toolCall: ToolCall? = null,
    val toolResult: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

enum class MessageSender {
    USER,
    SANA,
    SYSTEM
}

data class ContactMatch(
    val name: String,
    val phoneNumber: String,
    val type: String? = null
)

data class ActionResult(
    val success: Boolean,
    val message: String,
    val data: Map<String, Any?> = emptyMap()
)
