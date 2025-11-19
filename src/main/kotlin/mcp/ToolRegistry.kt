package mcp

typealias ToolHandler = suspend (args: Map<String, Any?>) -> Any?

class ToolRegistry {
    private val tools = mutableMapOf<String, ToolHandler>()

    fun register(name: String, handler: ToolHandler) {
        tools[name] = handler
    }

    fun get(name: String): ToolHandler? = tools[name]
}

fun createDefaultRegistry(): ToolRegistry {
    val registry = ToolRegistry()

    // --- GitHub Client ---
    val github = GitHubClient(Keys.TOKEN)

    // --- MCP Tools: GitHub ---

    registry.register("github_get_user") { args ->
        val username = args["username"]?.toString()
            ?: error("username is required")
        github.getUser(username)
    }

    registry.register("github_list_repos") { args ->
        val username = args["username"]?.toString()
            ?: error("username is required")
        github.listRepos(username)
    }

    registry.register("github_create_issue") { args ->
        val owner = args["owner"]?.toString() ?: error("owner is required")
        val repo = args["repo"]?.toString() ?: error("repo is required")
        val title = args["title"]?.toString() ?: error("title is required")
        val body = args["body"]?.toString()

        github.createIssue(owner, repo, title, body)
    }

    // --- старые инструменты ---
    registry.register("echo") { args ->
        mapOf("text" to (args["text"]?.toString() ?: ""))
    }

    registry.register("sum") { args ->
        val a = (args["a"] as? Number)?.toDouble() ?: 0.0
        val b = (args["b"] as? Number)?.toDouble() ?: 0.0
        mapOf("value" to (a + b))
    }

    registry.register("save_task") { args ->
        val title = args["title"]?.toString() ?: error("title is required")
        val status = args["status"]?.toString() ?: error("status is required")
        val deadline = args["deadline"]?.toString() ?: "Выполнено"

        Database.insertTask(title, status, deadline)

        // Явно возвращаем null — MCP-обёртка всё равно отправит tool_result,
        // но с result = null.
        "Задание выполнено!"
    }

    return registry
}
