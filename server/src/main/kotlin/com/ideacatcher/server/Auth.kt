package com.ideacatcher.server

import at.favre.lib.crypto.bcrypt.BCrypt

class RequestError(val status: Int, message: String) : RuntimeException(message)

internal fun hashPassword(password: String): String =
    BCrypt.withDefaults().hashToString(12, password.toCharArray())

internal fun verifyPassword(password: String, hash: String): Boolean =
    BCrypt.verifyer().verify(password.toCharArray(), hash).verified
