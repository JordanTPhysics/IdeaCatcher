package com.ideacatcher

import android.content.Context
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO

lateinit var androidAppContext: Context

actual fun sessionStore(): SessionStore = AndroidSession(androidAppContext)

actual fun httpEngine(): HttpClientEngine = CIO.create()

actual fun defaultServerUrl(): String = "http://10.0.2.2:8080"

private class AndroidSession(context: Context) : SessionStore {
    private val prefs = context.getSharedPreferences("ideacatcher", Context.MODE_PRIVATE)

    override fun get(key: String): String? = prefs.getString(key, null)

    override fun put(key: String, value: String?) {
        prefs.edit().apply {
            if (value == null) remove(key) else putString(key, value)
        }.apply()
    }
}
