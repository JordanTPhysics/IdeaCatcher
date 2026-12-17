package com.ideacatcher

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO
import java.io.File
import java.util.Properties

actual fun sessionStore(): SessionStore = JvmSession

actual fun httpEngine(): HttpClientEngine = CIO.create()

actual fun defaultServerUrl(): String = "http://127.0.0.1:8080"

private object JvmSession : SessionStore {
    private val file = File(System.getProperty("user.home"), ".ideacatcher/session.properties")
    private val props = Properties().also { properties ->
        if (file.exists()) file.inputStream().use { properties.load(it) }
    }

    override fun get(key: String): String? = props.getProperty(key)

    override fun put(key: String, value: String?) {
        if (value == null) props.remove(key) else props.setProperty(key, value)
        file.parentFile?.mkdirs()
        file.outputStream().use { props.store(it, "Idea Catcher") }
    }
}
