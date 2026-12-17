package com.ideacatcher

import kotlinx.serialization.Serializable

@Serializable
data class ErrorResponse(val error: String)

@Serializable
data class HealthResponse(val status: String)

@Serializable
data class AuthRequest(
    val email: String,
    val password: String,
    val fullName: String = "",
)

@Serializable
data class AuthResponse(
    val token: String,
    val userId: String,
    val fullName: String,
    val email: String,
)

@Serializable
data class WorkExperience(
    val id: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val startMonth: Int? = null,
    val startYear: Int? = null,
    val endMonth: Int? = null,
    val endYear: Int? = null,
    val currentlyWorkHere: Boolean = false,
    val unemployed: Boolean = false,
    val retired: Boolean = false,
    val description: String = "",
)

@Serializable
data class Education(
    val id: String = "",
    val school: String = "",
    val college: String = "",
    val degree: String = "",
    val major: String = "",
    val startYear: Int? = null,
    val endYear: Int? = null,
    val currentlyAttend: Boolean = false,
    val description: String = "",
)

@Serializable
data class Certificate(
    val id: String = "",
    val name: String = "",
    val issuer: String = "",
    val issueYear: Int? = null,
)

@Serializable
data class Profile(
    val fullName: String = "",
    val addressLine: String = "",
    val city: String = "",
    val region: String = "",
    val postalCode: String = "",
    val country: String = "",
    val email: String = "",
    val phone: String = "",
    val isPublic: Boolean = false,
    val resumeFileName: String = "",
    val experiences: List<WorkExperience> = emptyList(),
    val education: List<Education> = emptyList(),
    val skills: List<String> = emptyList(),
    val specialInterests: List<String> = emptyList(),
    val hobbies: List<String> = emptyList(),
    val certificates: List<Certificate> = emptyList(),
    val minimumPayAmount: String = "",
    val minimumPayCurrency: String = "USD",
    val experienceLevel: String = "",
    val highestDegree: String = "",
    val industries: List<String> = emptyList(),
)

@Serializable
data class Project(
    val id: String,
    val title: String,
    val summary: String,
    val description: String,
    val posterName: String,
    val posterType: String,
    val niche: String,
    val city: String,
    val country: String,
    val remote: Boolean,
    val payType: String,
    val payLabel: String,
    val employmentType: String,
    val postedAt: String,
    val saved: Boolean = false,
    val applicationStatus: String? = null,
)

@Serializable
data class IndustryList(val industries: List<String>)

@Serializable
data class ChatMessage(
    val id: String,
    val fromBusiness: Boolean,
    val body: String,
    val sentAt: String,
)

@Serializable
data class ThreadSummary(
    val id: String,
    val businessName: String,
    val projectTitle: String,
    val lastMessage: String,
    val updatedAt: String,
)

@Serializable
data class ThreadDetail(
    val thread: ThreadSummary,
    val messages: List<ChatMessage>,
)

@Serializable
data class SendMessageRequest(val body: String)

data class SearchFilters(
    val query: String = "",
    val businesses: Boolean = false,
    val privateIndividuals: Boolean = false,
    val niches: List<String> = emptyList(),
    val postedWithinDays: Int? = null,
    val remote: Boolean = false,
    val inPerson: Boolean = false,
    val country: String = "",
    val payTypes: List<String> = emptyList(),
    val employmentTypes: List<String> = emptyList(),
) {
    val activeCount: Int
        get() = listOf(
            businesses,
            privateIndividuals,
            niches.isNotEmpty(),
            postedWithinDays != null,
            remote || inPerson,
            country.isNotBlank(),
            payTypes.isNotEmpty(),
            employmentTypes.isNotEmpty(),
        ).count { it }
}

enum class ProjectBucket(
    val api: String,
    val label: String,
    val emptyTitle: String,
    val emptyBody: String,
) {
    Applied(
        "applied",
        "Applied",
        "No applied project yet.",
        "Projects applied for will be displayed here.",
    ),
    InProgress(
        "in_progress",
        "In Progress",
        "Nothing in progress.",
        "Projects you are working on will be displayed here.",
    ),
    Saved(
        "saved",
        "Saved",
        "No saved projects.",
        "Projects you save will be displayed here.",
    ),
    Archived(
        "archived",
        "Archived",
        "Nothing archived.",
        "Projects you archive will be displayed here.",
    ),
}

object Catalog {
    val industries = listOf(
        "Technology",
        "Healthcare",
        "Education",
        "Finance",
        "Marketing",
        "Design",
        "Construction",
        "Hospitality",
        "Retail",
        "Legal",
        "Engineering",
        "Media",
        "Nonprofit",
        "Real Estate",
        "Transportation",
        "Agriculture",
        "Energy",
        "Consulting",
        "Arts",
        "Food and Beverage",
    )
    val employmentTypes = listOf(
        "Full-time",
        "Part-time",
        "Contract",
        "Contract to hire",
        "Temporary",
        "Per Diem",
        "Other",
        "Internship",
    )
    val payTypes = listOf(
        "One-off payment",
        "Fixed payment",
        "Gift of choice as agreed",
    )
    val experienceLevels = listOf(
        "Intern",
        "Entry Level (0-2 years)",
        "Mid Level (3-6 years)",
        "Senior Level (7+ years)",
        "Director",
        "Executive",
    )
    val degrees = listOf(
        "High School Diploma/GED",
        "College",
        "Associates Degree",
        "Bachelors Degree",
        "Masters",
        "PHD",
    )
    val currencies = listOf("USD", "EUR", "GBP", "CAD", "AUD")
    val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )
    val postedOptions = listOf(
        null to "Posted anytime",
        1 to "Posted within 1 day",
        5 to "Posted within 5 days",
        10 to "Posted within 10 days",
        30 to "Posted within 30 days",
    )
}
