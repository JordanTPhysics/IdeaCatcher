package com.ideacatcher.server

import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

fun timestamp(daysAgo: Long = 0): String =
    DateTimeFormatter.ISO_INSTANT.format(
        Instant.now().minus(daysAgo, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS),
    )
