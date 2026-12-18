package com.ideacatcher.server

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.application.log
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.auth.principal
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Routing
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date
import kotlin.system.exitProcess

fun main() {
    val config = AppConfig.load()
    println("Idea Catcher server")
    println("  http://0.0.0.0:${config.port}")
    println("  database ${config.dbUrl}")
    try {
        Repo.init(config)
    } catch (error: Exception) {
        System.err.println("Database setup failed: ${error.message}")
        error.printStackTrace()
        exitProcess(1)
    }
    embeddedServer(Netty, port = config.port, host = "0.0.0.0") {
        module(config)
    }.start(wait = true)
}

fun Application.module(config: AppConfig) {
    val tokens = TokenService(config)
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
    install(CORS) {
        anyHost()
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
    }
    install(Authentication) {
        jwt("auth") {
            realm = "Idea Catcher"
            verifier(
                JWT.require(Algorithm.HMAC256(config.jwtSecret))
                    .withAudience(config.jwtAudience)
                    .withIssuer(config.jwtIssuer)
                    .build(),
            )
            validate { credential ->
                val userId = credential.payload.getClaim("userId").asString()
                if (userId.isNullOrBlank()) null else JWTPrincipal(credential.payload)
            }
        }
    }
    install(StatusPages) {
        exception<RequestError> { call, cause ->
            call.respond(HttpStatusCode.fromValue(cause.status), ErrorResponse(cause.message ?: "Request failed"))
        }
        exception<Throwable> { call, cause ->
            call.application.log.error("Request failed", cause)
            call.respond(HttpStatusCode.InternalServerError, ErrorResponse("Something went wrong."))
        }
    }
    routing { api(tokens) }
    log.info("Idea Catcher is ready on port ${config.port}")
}

private class TokenService(private val config: AppConfig) {
    fun issue(userId: String): String =
        JWT.create()
            .withAudience(config.jwtAudience)
            .withIssuer(config.jwtIssuer)
            .withClaim("userId", userId)
            .withExpiresAt(Date.from(Instant.now().plus(14, ChronoUnit.DAYS)))
            .sign(Algorithm.HMAC256(config.jwtSecret))
}

private fun Routing.api(tokens: TokenService) {
    route("/api") {
        get("/health") {
            call.respond(HealthResponse("ok"))
        }
        post("/auth/register") {
            val body = call.receive<AuthRequest>()
            validateNewAccount(body)
            val created = db { Repo.register(body.email, body.password, body.fullName) }
            call.respond(
                HttpStatusCode.Created,
                created.copy(token = tokens.issue(created.userId)),
            )
        }
        post("/auth/login") {
            val body = call.receive<AuthRequest>()
            val signedIn = db { Repo.login(body.email, body.password) }
            call.respond(signedIn.copy(token = tokens.issue(signedIn.userId)))
        }
        get("/industries") {
            call.respond(IndustryList(Catalog.industries))
        }
        authenticate("auth") {
            get("/profile") {
                val userId = call.userId()
                call.respond(db { Repo.profile(userId) })
            }
            put("/profile") {
                val userId = call.userId()
                val body = call.receive<Profile>()
                call.respond(db { Repo.saveProfile(userId, body) })
            }
            get("/projects") {
                val userId = call.userId()
                val params = call.request.queryParameters
                val poster = when {
                    params["businesses"] == "true" && params["individuals"] != "true" -> "Business"
                    params["individuals"] == "true" && params["businesses"] != "true" -> "Private individual"
                    else -> null
                }
                val remote = when (params["remote"]) {
                    "true" -> true
                    "false" -> false
                    else -> null
                }
                val query = ProjectQuery(
                    query = params["query"],
                    posterType = poster,
                    niches = params.getAll("niche").orEmpty(),
                    postedWithinDays = params["postedWithinDays"]?.toIntOrNull(),
                    remote = remote,
                    country = params["country"],
                    payTypes = params.getAll("payType").orEmpty(),
                    employmentTypes = params.getAll("employmentType").orEmpty(),
                )
                call.respond(db { Repo.search(userId, query) })
            }
            get("/projects/{id}") {
                val userId = call.userId()
                val projectId = call.projectId()
                call.respond(db { Repo.project(userId, projectId) })
            }
            post("/projects/{id}/save") {
                val userId = call.userId()
                val projectId = call.projectId()
                call.respond(db { Repo.setSaved(userId, projectId, true) })
            }
            delete("/projects/{id}/save") {
                val userId = call.userId()
                val projectId = call.projectId()
                call.respond(db { Repo.setSaved(userId, projectId, false) })
            }
            post("/projects/{id}/apply") {
                val userId = call.userId()
                val projectId = call.projectId()
                call.respond(db { Repo.setStatus(userId, projectId, "APPLIED") })
            }
            post("/projects/{id}/archive") {
                val userId = call.userId()
                val projectId = call.projectId()
                call.respond(db { Repo.setStatus(userId, projectId, "ARCHIVED") })
            }
            get("/me/projects") {
                val userId = call.userId()
                val bucket = call.request.queryParameters["bucket"] ?: "applied"
                call.respond(db { Repo.projectsFor(userId, bucket) })
            }
            get("/messages") {
                val userId = call.userId()
                call.respond(db { Repo.threads(userId) })
            }
            get("/messages/{id}") {
                val userId = call.userId()
                val threadId = call.parameters["id"] ?: throw RequestError(400, "Missing conversation.")
                call.respond(db { Repo.thread(userId, threadId) })
            }
            post("/messages/{id}") {
                val userId = call.userId()
                val threadId = call.parameters["id"] ?: throw RequestError(400, "Missing conversation.")
                val body = call.receive<SendMessageRequest>()
                call.respond(db { Repo.reply(userId, threadId, body.body) })
            }
        }
    }
}

private fun validateNewAccount(body: AuthRequest) {
    val email = body.email.trim()
    if (!email.contains("@") || email.length < 5) {
        throw RequestError(400, "Enter a valid email address.")
    }
    if (body.password.length < 8) {
        throw RequestError(400, "Use a password of at least 8 characters.")
    }
    if (body.fullName.isBlank()) {
        throw RequestError(400, "Enter your name.")
    }
}

private fun ApplicationCall.userId(): String =
    principal<JWTPrincipal>()?.payload?.getClaim("userId")?.asString()
        ?: throw RequestError(401, "Sign in required.")

private fun ApplicationCall.projectId(): String =
    parameters["id"] ?: throw RequestError(400, "Missing project.")

private suspend fun <T> db(block: () -> T): T = withContext(Dispatchers.IO) { block() }
