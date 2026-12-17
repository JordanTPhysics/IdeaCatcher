package com.ideacatcher.server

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

data class ProjectQuery(
    val query: String? = null,
    val posterType: String? = null,
    val niches: List<String> = emptyList(),
    val postedWithinDays: Int? = null,
    val remote: Boolean? = null,
    val country: String? = null,
    val payTypes: List<String> = emptyList(),
    val employmentTypes: List<String> = emptyList(),
)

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
}
