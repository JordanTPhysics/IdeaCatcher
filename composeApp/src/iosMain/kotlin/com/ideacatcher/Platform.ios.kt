package com.ideacatcher

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import platform.Foundation.NSUserDefaults

actual fun sessionStore(): SessionStore = IosSession

actual fun httpEngine(): HttpClientEngine = Darwin.create()

actual fun defaultServerUrl(): String = "http://127.0.0.1:8080"

private object IosSession : SessionStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun get(key: String): String? = defaults.stringForKey(key)

    override fun put(key: String, value: String?) {
        if (value == null) defaults.removeObjectForKey(key)
        else defaults.setObject(value, forKey = key)
    }
}
