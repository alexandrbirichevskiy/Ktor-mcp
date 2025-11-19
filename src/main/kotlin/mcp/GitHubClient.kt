package mcp

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.engine.cio.*
import io.ktor.serialization.jackson.*
import com.fasterxml.jackson.databind.DeserializationFeature

class GitHubClient(private val token: String) {

    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            jackson {
                configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            }
        }
    }

    private suspend inline fun <reified T> get(url: String): T {
        return client.get(url) {
            header("Authorization", "Bearer $token")
            header("Accept", "application/vnd.github+json")
        }.body()
    }

    private suspend inline fun <reified T> post(url: String, body: Any): T {
        return client.post(url) {
            header("Authorization", "Bearer $token")
            header("Accept", "application/vnd.github+json")
            setBody(body)
        }.body()
    }

    suspend fun getUser(username: String): Map<String, Any?> =
        get("https://api.github.com/users/$username")

    suspend fun listRepos(username: String): List<Map<String, Any?>> =
        get("https://api.github.com/users/$username/repos")

    suspend fun createIssue(
        owner: String,
        repo: String,
        title: String,
        body: String?
    ): Map<String, Any?> =
        post(
            "https://api.github.com/repos/$owner/$repo/issues",
            mapOf("title" to title, "body" to body)
        )
}
