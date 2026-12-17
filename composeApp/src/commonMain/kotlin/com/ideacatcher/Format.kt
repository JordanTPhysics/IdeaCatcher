package com.ideacatcher

fun formatWhen(iso: String): String {
    if (iso.length < 10) return iso
    val month = iso.substring(5, 7).toIntOrNull() ?: return iso.take(10)
    val day = iso.substring(8, 10).toIntOrNull() ?: return iso.take(10)
    val name = Catalog.months.getOrNull(month - 1)?.take(3) ?: return iso.take(10)
    return "$name $day, ${iso.substring(0, 4)}"
}

fun monthName(month: Int?): String =
    Catalog.months.getOrNull((month ?: 0) - 1) ?: "Not answered"

fun statusLabel(status: String?): String? = when (status) {
    "APPLIED" -> "Applied"
    "IN_PROGRESS" -> "In progress"
    "ARCHIVED" -> "Archived"
    else -> null
}

fun Project.place(): String {
    val where = listOf(city, country).filter { it.isNotBlank() }.joinToString(", ")
    val mode = if (remote) "Remote" else "In person"
    return if (where.isBlank()) mode else "$mode · $where"
}

fun Profile.locationLine(): String =
    listOf(city, region, country, postalCode).filter { it.isNotBlank() }.joinToString(", ")

fun Profile.initials(): String {
    val parts = fullName.split(" ").filter { it.isNotBlank() }
    val letters = parts.take(2).map { it.first().uppercaseChar() }
    return letters.joinToString("").ifBlank { "?" }
}

fun WorkExperience.span(): String {
    val start = listOfNotNull(startMonth?.let(::monthName), startYear?.toString()).joinToString(" ")
    val end = when {
        currentlyWorkHere -> "Present"
        unemployed -> "Unemployed"
        retired -> "Retired"
        else -> listOfNotNull(endMonth?.let(::monthName), endYear?.toString()).joinToString(" ")
    }
    return listOf(start, end).filter { it.isNotBlank() }.joinToString(" – ")
}

fun Throwable.friendly(server: String): String {
    val raw = message.orEmpty()
    return when {
        this is ApiException -> raw.ifBlank { "Request failed" }
        raw.contains("Connection refused", ignoreCase = true) ||
            raw.contains("failed to connect", ignoreCase = true) ||
            raw.contains("ConnectException", ignoreCase = true) ->
            "Can't reach the server at $server. Start it, then try again."
        else -> raw.ifBlank { "Something went wrong" }
    }
}
