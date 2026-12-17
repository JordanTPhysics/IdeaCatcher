package com.ideacatcher

import io.ktor.client.engine.HttpClientEngine

interface SessionStore {
    fun get(key: String): String?
    fun put(key: String, value: String?)
}

expect fun sessionStore(): SessionStore

expect fun httpEngine(): HttpClientEngine

expect fun defaultServerUrl(): String
