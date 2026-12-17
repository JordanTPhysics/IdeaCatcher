package com.ideacatcher

enum class MainTab(val label: String) {
    Home("Home"),
    Search("Search"),
    MyProjects("My projects"),
    Messages("Messages"),
    Profile("Profile"),
}

sealed interface Overlay {
    data object Filters : Overlay
    data class Project(val id: String) : Overlay
    data class Thread(val id: String) : Overlay
    data object Preview : Overlay
    data object Contact : Overlay
    data object ExperienceList : Overlay
    data class ExperienceEditor(val id: String?) : Overlay
    data object EducationList : Overlay
    data class EducationEditor(val id: String?) : Overlay
    data object Skills : Overlay
    data object Interests : Overlay
    data object Hobbies : Overlay
    data object CertificateList : Overlay
    data class CertificateEditor(val id: String?) : Overlay
    data object Additional : Overlay
}

fun overlayTitle(overlay: Overlay): String = when (overlay) {
    Overlay.Filters -> "Filters"
    is Overlay.Project -> "Project"
    is Overlay.Thread -> "Message"
    Overlay.Preview -> "Preview profile"
    Overlay.Contact -> "Contact"
    Overlay.ExperienceList -> "Work experience"
    is Overlay.ExperienceEditor -> if (overlay.id == null) "Add work experience" else "Work experience"
    Overlay.EducationList -> "Education"
    is Overlay.EducationEditor -> if (overlay.id == null) "Add education" else "Education"
    Overlay.Skills -> "Skills"
    Overlay.Interests -> "Special interest"
    Overlay.Hobbies -> "Hobbies"
    Overlay.CertificateList -> "Certificates & licences"
    is Overlay.CertificateEditor -> if (overlay.id == null) "Add certificate" else "Certificate"
    Overlay.Additional -> "Additional information"
}
