package mcp

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import kotlin.random.Random

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.EXISTING_PROPERTY,
    property = "type",
    visible = true
)
@JsonSubTypes(
    JsonSubTypes.Type(CallToolRequest::class, name = "call_tool"),
    JsonSubTypes.Type(ToolResultResponse::class, name = "tool_result")
)
sealed class McpMessage {
    abstract val id: String?
    abstract val type: String
}

data class CallToolRequest(
    override val id: String? = Random.nextInt(0, 10000).toString(),
    override val type: String = "call_tool",
    val tool: String,
    val args: Map<String, Any?> = emptyMap()
) : McpMessage()

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ToolResultResponse(
    override val id: String? = Random.nextInt(0, 10000).toString(),
    override val type: String = "tool_result",
    val tool: String,
    val result: Any?,
    val error: String? = null
) : McpMessage()

/**
 * Модель задачи, которая хранится в SQLite и отправляется клиенту.
 */
data class Task(
    val id: Long,
    val title: String,
    val status: String,
    val deadline: String?
)
