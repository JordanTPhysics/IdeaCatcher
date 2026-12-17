package com.ideacatcher.server

import java.io.File
import java.util.Properties

/**
 * Connection settings for the seeker API.
 *
 * Defaults run an H2 file database in server/data with placeholder credentials.
 * Override with environment variables or server/local.properties:
 * PORT, JWT_SECRET, JWT_ISSUER, JWT_AUDIENCE, DB_URL, DB_USER, DB_PASSWORD.
 *
 * PostgreSQL example:
 * DB_URL=jdbc:postgresql://localhost:5432/ideacatcher
 * DB_USER=ideacatcher
 * DB_PASSWORD=replace-me
 */
data class AppConfig(
    val port: Int,
    val jwtSecret: String,
    val jwtIssuer: String,
    val jwtAudience: String,
    val dbUrl: String,
    val dbUser: String,
    val dbPassword: String,
) {
    val jdbcDriver: String
        get() = when {
            dbUrl.startsWith("jdbc:postgresql:") -> "org.postgresql.Driver"
            dbUrl.startsWith("jdbc:h2:") -> "org.h2.Driver"
            else -> error("DB_URL must start with jdbc:h2: or jdbc:postgresql:")
        }

    companion object {
        fun load(): AppConfig {
            val props = Properties()
            listOf(File("local.properties"), File("server/local.properties"))
                .firstOrNull { it.isFile }
                ?.inputStream()
                ?.use { props.load(it) }

            fun value(key: String, default: String): String =
                System.getenv(key)?.takeIf { it.isNotBlank() }
                    ?: props.getProperty(key)?.takeIf { it.isNotBlank() }
                    ?: default

            return AppConfig(
                port = value("PORT", "8080").toInt(),
                jwtSecret = value("JWT_SECRET", "replace-with-a-long-random-secret"),
                jwtIssuer = value("JWT_ISSUER", "ideacatcher"),
                jwtAudience = value("JWT_AUDIENCE", "ideacatcher-app"),
                dbUrl = value(
                    "DB_URL",
                    "jdbc:h2:file:./data/ideacatcher;DB_CLOSE_DELAY=-1",
                ),
                dbUser = value("DB_USER", "sa"),
                dbPassword = value("DB_PASSWORD", ""),
            )
        }
    }
}
