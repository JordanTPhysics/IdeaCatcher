package com.ideacatcher

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class ApiException(message: String) : Exception(message)

fun createHttpClient(engine: HttpClientEngine = httpEngine()): HttpClient = HttpClient(engine) {
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
            isLenient = true
        })
    }
    install(HttpTimeout) {
        requestTimeoutMillis = 20_000
        connectTimeoutMillis = 10_000
    }
}

class IdeaCatcherApi(private val client: HttpClient) {
    suspend fun health(server: String) {
        val response = client.get(url(server, "/api/health"))
        if (!response.status.isSuccess()) {
            throw ApiException("Server replied ${response.status.value}")
        }
    }

    suspend fun login(server: String, email: String, password: String): AuthResponse =
        send(url(server, "/api/auth/login"), null, AuthRequest(email, password))

    suspend fun register(server: String, name: String, email: String, password: String): AuthResponse =
        send(url(server, "/api/auth/register"), null, AuthRequest(email, password, name))

    suspend fun profile(server: String, token: String): Profile =
        get(url(server, "/api/profile"), token)

    suspend fun updateProfile(server: String, token: String, profile: Profile): Profile =
        send(url(server, "/api/profile"), token, profile, put = true)

    suspend fun industries(server: String): List<String> =
        client.get(url(server, "/api/industries")).body<IndustryList>().industries

    suspend fun search(server: String, token: String, filters: SearchFilters): List<Project> =
        get(url(server, "/api/projects${filters.queryString()}"), token)

    suspend fun project(server: String, token: String, id: String): Project =
        get(url(server, "/api/projects/$id"), token)

    suspend fun save(server: String, token: String, id: String): Project =
        postEmpty(url(server, "/api/projects/$id/save"), token)

    suspend fun unsave(server: String, token: String, id: String): Project {
        val response = client.delete(url(server, "/api/projects/$id/save")) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        return response.bodyOrThrow()
    }

    suspend fun apply(server: String, token: String, id: String): Project =
        postEmpty(url(server, "/api/projects/$id/apply"), token)

    suspend fun archive(server: String, token: String, id: String): Project =
        postEmpty(url(server, "/api/projects/$id/archive"), token)

    suspend fun myProjects(server: String, token: String, bucket: ProjectBucket): List<Project> =
        get(url(server, "/api/me/projects?bucket=${bucket.api}"), token)

    suspend fun threads(server: String, token: String): List<ThreadSummary> =
        get(url(server, "/api/messages"), token)

    suspend fun thread(server: String, token: String, id: String): ThreadDetail =
        get(url(server, "/api/messages/$id"), token)

    suspend fun reply(server: String, token: String, id: String, body: String): ThreadDetail =
        send(url(server, "/api/messages/$id"), token, SendMessageRequest(body))

    private suspend inline fun <reified T> get(url: String, token: String): T {
        val response = client.get(url) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        return response.bodyOrThrow()
    }

    private suspend inline fun <reified B, reified T> send(
        url: String,
        token: String?,
        body: B,
        put: Boolean = false,
    ): T {
        val response = if (put) {
            client.put(url) {
                contentType(ContentType.Application.Json)
                if (token != null) header(HttpHeaders.Authorization, "Bearer $token")
                setBody(body)
            }
        } else {
            client.post(url) {
                contentType(ContentType.Application.Json)
                if (token != null) header(HttpHeaders.Authorization, "Bearer $token")
                setBody(body)
            }
        }
        return response.bodyOrThrow()
    }

    private suspend inline fun <reified T> postEmpty(url: String, token: String): T {
        val response = client.post(url) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        return response.bodyOrThrow()
    }

    private fun url(server: String, path: String): String = server.trimEnd('/') + path
}

private suspend inline fun <reified T> HttpResponse.bodyOrThrow(): T {
    if (!status.isSuccess()) {
        val message = runCatching { body<ErrorResponse>().error }.getOrNull()
        throw ApiException(message ?: "Request failed (${status.value})")
    }
    return body()
}

private fun SearchFilters.queryString(): String {
    val parts = mutableListOf<String>()
    if (query.isNotBlank()) parts += "query=${query.encodeURLParameter()}"
    if (businesses) parts += "businesses=true"
    if (privateIndividuals) parts += "individuals=true"
    niches.forEach { parts += "niche=${it.encodeURLParameter()}" }
    postedWithinDays?.let { parts += "postedWithinDays=$it" }
    when {
        remote && !inPerson -> parts += "remote=true"
        inPerson && !remote -> parts += "remote=false"
    }
    if (country.isNotBlank()) parts += "country=${country.encodeURLParameter()}"
    payTypes.forEach { parts += "payType=${it.encodeURLParameter()}" }
    employmentTypes.forEach { parts += "employmentType=${it.encodeURLParameter()}" }
    return if (parts.isEmpty()) "" else "?" + parts.joinToString("&")
}
