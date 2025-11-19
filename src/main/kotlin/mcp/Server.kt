package mcp

import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.application.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.serialization.jackson.*
import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import io.ktor.server.response.respondText
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import org.slf4j.LoggerFactory
import kotlin.random.Random
import kotlin.time.Duration

fun main() {
    val registry = createDefaultRegistry()

    val mapper = ObjectMapper()
        .registerKotlinModule()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)

    val log = LoggerFactory.getLogger("McpServer")

    embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        install(WebSockets) {
            pingPeriod = Duration.INFINITE
            timeout = Duration.INFINITE
            maxFrameSize = Long.MAX_VALUE
            masking = false
        }

        install(ContentNegotiation) {
            jackson {
                registerKotlinModule()
                configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            }
        }

        routing {
            // healthcheck
            get("/") {
                call.respondText("MCP server is running")
            }

            // WebSocket endpoint
            webSocket("/mcp") {
                log.info("Client connected: ${this.hashCode()}")

                // -----------------------------
                // ФОНОВАЯ ОТПРАВКА ЗАДАЧ
                // -----------------------------
                val senderJob = launch {
                    while (true) {
                        // Если сокет закрыт → прекращаем отправлять
                        if (this@webSocket.outgoing.isClosedForSend) {
                            log.info("Socket closed → stopping periodic sender")
                            break
                        }

                        try {
                            delay(1 * 30 * 1000L) // 3 минуты

                            val tasks = Database.getAllTasks()

                            val msg = mapOf(
                                "id" to Random.nextInt(0, 10000).toString(),
                                "type" to "task_update",
                                "tasks" to tasks
                            )

                            // проверяем ещё раз перед отправкой
                            if (this@webSocket.outgoing.isClosedForSend) break

                            val json = mapper.writeValueAsString(msg)
                            send(json)
                            log.info("Sent periodic task_update: $json")

                        } catch (e: Exception) {
                            // Если ошибка из-за закрытого сокета → выходим
                            if (this@webSocket.outgoing.isClosedForSend) {
                                log.info("Socket closed during send → stopping periodic sender")
                                break
                            }

                            log.error("Error sending periodic task_update", e)
                        }
                    }
                }

                // -----------------------------
                // ОБРАБОТКА ВХОДЯЩИХ СООБЩЕНИЙ
                // -----------------------------
                try {
                    incoming.consumeEach { frame ->
                        if (frame is Frame.Text) {
                            val text = frame.readText()
                            log.info("Received: $text")

                            try {
                                val node = mapper.readTree(text)
                                log.info("node: $node")
                                val type = node.get("type")?.asText()
                                log.info("type: $type")
                                when (type) {
                                    "call_tool" -> {
                                        val msg = mapper.treeToValue(node, CallToolRequest::class.java)
                                        val response = handleCallTool(msg, registry)
                                        val json = mapper.writeValueAsString(response)
                                        send(json)
                                        log.info("Sent: $json")
                                    }

                                    else -> {
                                        val id = node.get("id")?.asText()
                                        val errorResp = ToolResultResponse(
                                            id = id,
                                            tool = "unknown",
                                            result = null,
                                            error = "Unsupported message type: $type"
                                        )
                                        send(mapper.writeValueAsString(errorResp))
                                    }
                                }
                            } catch (e: Exception) {
                                log.error("Error handling message", e)
                                val errorResp = ToolResultResponse(
                                    id = null,
                                    tool = "unknown",
                                    result = null,
                                    error = "Failed to parse or handle message: ${e.message}"
                                )
                                send(mapper.writeValueAsString(errorResp))
                            }
                        }
                    }
                } finally {
                    // Останавливаем фоновую задачу
                    senderJob.cancel()

                    log.info("Client disconnected: ${this.hashCode()}")
                }
            }
        }
    }.start(wait = true)
}


// ---------------------------------
// Обработка вызова инструмента
// ---------------------------------

suspend fun handleCallTool(
    req: CallToolRequest,
    registry: ToolRegistry
): ToolResultResponse {

    val tool = registry.get(req.tool)

    return if (tool == null) {
        ToolResultResponse(
            tool = req.tool,
            result = null,
            error = "Tool not found: ${req.tool}"
        )
    } else {
        try {
            val result = tool(req.args) // save_task возвращает null
            ToolResultResponse(
                tool = req.tool,
                result = result,
                error = null
            )
        } catch (e: Exception) {
            ToolResultResponse(
                tool = req.tool,
                result = null,
                error = "Tool execution error: ${e.message}"
            )
        }
    }
}
