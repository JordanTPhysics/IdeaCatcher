package com.ideacatcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun ProfileScreen(model: AppModel) {
    val profile = model.profile
    if (profile == null) {
        EmptyState(
            title = "Profile is still loading",
            body = "If the server is running, try again.",
            action = "Try again",
            onAction = model::refreshProfile,
        )
        return
    }
    var showChecklist by remember { mutableStateOf(true) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Initials(profile.initials())
        Text(profile.fullName.ifBlank { "Add your name" }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        if (profile.locationLine().isNotBlank()) {
            Text(profile.locationLine(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ContactLine(Icons.Filled.Place, profile.addressLine.ifBlank { "Add an address" })
        ContactLine(Icons.Filled.Email, profile.email.ifBlank { "Add an email" })
        ContactLine(Icons.Filled.Phone, profile.phone.ifBlank { "Add a phone number" })
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                if (profile.isPublic) {
                    "Your profile can be found by Idea Catcher businesses. It is also viewable as part of your application."
                } else {
                    "Your profile is not publicly accessible. It is viewable as part of your application."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Set to public", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = profile.isPublic,
                    onCheckedChange = { model.saveProfile(profile.copy(isPublic = it), pop = false) },
                    enabled = !model.busy,
                )
            }
        }
        WideOutlined("Preview profile") { model.push(Overlay.Preview) }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Complete your Idea Catcher profile to stand out to businesses seeking you.",
                fontWeight = FontWeight.Medium,
            )
            TextButton(onClick = { showChecklist = !showChecklist }) {
                Text(if (showChecklist) "Show less" else "Show more")
            }
            if (showChecklist) {
                Checklist("Work experience", profile.experiences.isNotEmpty())
                Checklist("Education", profile.education.isNotEmpty())
                Checklist("Skills", profile.skills.isNotEmpty())
                Checklist("Hobbies", profile.hobbies.isNotEmpty())
                Checklist("Full name", profile.fullName.isNotBlank())
                Checklist("Location", profile.locationLine().isNotBlank())
                Checklist("Phone number", profile.phone.isNotBlank())
                Checklist("Resume", profile.resumeFileName.isNotBlank())
                Checklist("Email", profile.email.isNotBlank())
            }
        }
        SectionRow(Icons.Filled.Person, "Contact", "Name, address, phone, email, resume") { model.push(Overlay.Contact) }
        SectionRow(Icons.Filled.Work, "Work experience", profile.experiences.firstOrNull()?.jobTitle ?: "Add work experience") {
            model.push(Overlay.ExperienceList)
        }
        SectionRow(Icons.Filled.School, "Education", profile.education.firstOrNull()?.college?.ifBlank { null } ?: profile.education.firstOrNull()?.school ?: "Add education") {
            model.push(Overlay.EducationList)
        }
        SectionRow(Icons.Filled.Star, "Skills", profile.skills.joinToString().ifBlank { "Add all your skills" }) { model.push(Overlay.Skills) }
        SectionRow(Icons.Filled.Interests, "Special interest", profile.specialInterests.joinToString().ifBlank { "Add a special interest" }) {
            model.push(Overlay.Interests)
        }
        SectionRow(Icons.Filled.Palette, "Hobbies", profile.hobbies.joinToString().ifBlank { "Add hobbies" }) { model.push(Overlay.Hobbies) }
        SectionRow(Icons.Filled.WorkspacePremium, "Certificates & licences", profile.certificates.firstOrNull()?.name ?: "Add certificates and licences") {
            model.push(Overlay.CertificateList)
        }
        SectionRow(Icons.Filled.Description, "Additional information", payLine(profile)) { model.push(Overlay.Additional) }
        HorizontalDivider()
        Text(
            "All information you choose to add to your profile will make it easier for your match to find you.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = model::logout) { Text("Sign out") }
    }
}

@Composable
private fun ContactLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(text, modifier = Modifier.padding(start = 10.dp))
    }
}

@Composable
private fun Checklist(label: String, done: Boolean) {
    Text(
        (if (done) "Done · " else "Add · ") + label,
        color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun payLine(profile: Profile): String {
    val pay = listOf(profile.minimumPayCurrency, profile.minimumPayAmount).filter { it.isNotBlank() }.joinToString(" ")
    return listOf(pay, profile.experienceLevel, profile.highestDegree).filter { it.isNotBlank() }.joinToString(" · ")
        .ifBlank { "Pay, experience, degree, industry" }
}

@Composable
fun PreviewScreen(model: AppModel) {
    val profile = model.profile ?: return
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("How your Idea Catcher business seeker will seek you.", fontWeight = FontWeight.SemiBold)
        Text(
            "This summary is seen before you send your resume.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Initials(profile.initials())
        Text(profile.fullName, style = MaterialTheme.typography.headlineSmall)
        Text(profile.locationLine())
        profile.experiences.forEach { item ->
            Text(item.jobTitle.ifBlank { "Work" }, fontWeight = FontWeight.SemiBold)
            Text("${item.company} · ${item.span()}")
            if (item.description.isNotBlank()) Text(item.description)
        }
        profile.education.forEach { item ->
            Text(item.degree.ifBlank { "Education" }, fontWeight = FontWeight.SemiBold)
            Text(listOf(item.college, item.school, item.major).filter { it.isNotBlank() }.joinToString(" · "))
        }
        if (profile.skills.isNotEmpty()) Text("Skills: ${profile.skills.joinToString()}")
        if (profile.hobbies.isNotEmpty()) Text("Hobbies: ${profile.hobbies.joinToString()}")
        if (profile.specialInterests.isNotEmpty()) Text("Special interests: ${profile.specialInterests.joinToString()}")
        profile.certificates.forEach { item ->
            Text("${item.name} · ${item.issuer} · ${item.issueYear ?: ""}".trim())
        }
        if (profile.resumeFileName.isNotBlank()) Text("Resume: ${profile.resumeFileName}")
    }
}

@Composable
fun ContactScreen(model: AppModel) {
    val profile = model.profile ?: return
    var draft by remember { mutableStateOf(profile) }
    FormColumn {
        Field("Full name", draft.fullName) { draft = draft.copy(fullName = it) }
        Field("Address", draft.addressLine) { draft = draft.copy(addressLine = it) }
        Field("City", draft.city) { draft = draft.copy(city = it) }
        Field("Region", draft.region) { draft = draft.copy(region = it) }
        Field("Postal code", draft.postalCode) { draft = draft.copy(postalCode = it) }
        Field("Country", draft.country) { draft = draft.copy(country = it) }
        Field("Email", draft.email) { draft = draft.copy(email = it) }
        Field("Phone number", draft.phone) { draft = draft.copy(phone = it) }
        Text("Resume", fontWeight = FontWeight.SemiBold)
        Field("Resume file name", draft.resumeFileName) { draft = draft.copy(resumeFileName = it) }
        if (draft.resumeFileName.isNotBlank()) {
            TextButton(onClick = { draft = draft.copy(resumeFileName = "") }) { Text("Delete") }
        }
        WideButton("Save", enabled = !model.busy) { model.saveProfile(draft, pop = true) }
    }
}

@Composable
fun ExperienceListScreen(model: AppModel) {
    val items = model.profile?.experiences.orEmpty()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WideButton("Add work experience") { model.push(Overlay.ExperienceEditor(null)) }
        items.forEach { item ->
            SectionRow(Icons.Filled.Work, item.jobTitle.ifBlank { "Work" }, listOf(item.company, item.span()).filter { it.isNotBlank() }.joinToString(" · ")) {
                model.push(Overlay.ExperienceEditor(item.id))
            }
        }
    }
}

@Composable
fun ExperienceEditorScreen(model: AppModel, id: String?) {
    val existing = model.profile?.experiences?.firstOrNull { it.id == id } ?: WorkExperience()
    var draft by remember(id) { mutableStateOf(existing) }
    var error by remember { mutableStateOf<String?>(null) }
    FormColumn {
        Field("Job title", draft.jobTitle) { draft = draft.copy(jobTitle = it) }
        Field("Company", draft.company) { draft = draft.copy(company = it) }
        YearField("Start year", draft.startYear) { draft = draft.copy(startYear = it) }
        MonthField("Start month", draft.startMonth) { draft = draft.copy(startMonth = it) }
        CheckRow("I currently work here", draft.currentlyWorkHere) {
            draft = draft.copy(currentlyWorkHere = it, unemployed = if (it) false else draft.unemployed, retired = if (it) false else draft.retired)
        }
        CheckRow("I am unemployed", draft.unemployed) {
            draft = draft.copy(unemployed = it, currentlyWorkHere = if (it) false else draft.currentlyWorkHere, retired = if (it) false else draft.retired)
        }
        CheckRow("I am retired", draft.retired) {
            draft = draft.copy(retired = it, currentlyWorkHere = if (it) false else draft.currentlyWorkHere, unemployed = if (it) false else draft.unemployed)
        }
        if (!draft.currentlyWorkHere) {
            YearField("End year", draft.endYear) { draft = draft.copy(endYear = it) }
            MonthField("End month", draft.endMonth) { draft = draft.copy(endMonth = it) }
        }
        Area(
            "Description",
            draft.description,
            "Describe your job role responsibilities and any accomplishments you have achieved whilst working in your job.",
        ) { draft = draft.copy(description = it) }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        WideButton("Save", enabled = !model.busy) {
            if (draft.jobTitle.isBlank() && !draft.unemployed && !draft.retired) {
                error = "Add a job title."
            } else if (draft.company.isBlank() && !draft.unemployed && !draft.retired) {
                error = "Add a company."
            } else {
                val profile = model.profile ?: return@WideButton
                val next = profile.experiences.toMutableList()
                val index = next.indexOfFirst { it.id.isNotBlank() && it.id == draft.id }
                if (index >= 0) next[index] = draft else next.add(draft)
                model.saveProfile(profile.copy(experiences = next), pop = true)
            }
        }
        if (!id.isNullOrBlank()) {
            TextButton(onClick = {
                val profile = model.profile ?: return@TextButton
                model.saveProfile(profile.copy(experiences = profile.experiences.filter { it.id != id }), pop = true)
            }) { Text("Delete") }
        }
    }
}

@Composable
fun EducationListScreen(model: AppModel) {
    val items = model.profile?.education.orEmpty()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WideButton("Add education") { model.push(Overlay.EducationEditor(null)) }
        items.forEach { item ->
            val title = item.college.ifBlank { item.school }.ifBlank { "Education" }
            SectionRow(Icons.Filled.School, title, listOf(item.degree, item.major).filter { it.isNotBlank() }.joinToString(" · ")) {
                model.push(Overlay.EducationEditor(item.id))
            }
        }
    }
}

@Composable
fun EducationEditorScreen(model: AppModel, id: String?) {
    val existing = model.profile?.education?.firstOrNull { it.id == id } ?: Education()
    var draft by remember(id) { mutableStateOf(existing) }
    FormColumn {
        Field("School", draft.school) { draft = draft.copy(school = it) }
        Field("College", draft.college) { draft = draft.copy(college = it) }
        Field("Degree", draft.degree) { draft = draft.copy(degree = it) }
        Field("Major", draft.major) { draft = draft.copy(major = it) }
        YearField("Start year", draft.startYear) { draft = draft.copy(startYear = it) }
        if (!draft.currentlyAttend) YearField("End year", draft.endYear) { draft = draft.copy(endYear = it) }
        CheckRow("I currently attend", draft.currentlyAttend) { draft = draft.copy(currentlyAttend = it) }
        Area(
            "Description",
            draft.description,
            "Describe what you have learned and the skills you have gained.",
        ) { draft = draft.copy(description = it) }
        WideButton("Save", enabled = !model.busy) {
            val profile = model.profile ?: return@WideButton
            val next = profile.education.toMutableList()
            val index = next.indexOfFirst { it.id.isNotBlank() && it.id == draft.id }
            if (index >= 0) next[index] = draft else next.add(draft)
            model.saveProfile(profile.copy(education = next), pop = true)
        }
        if (!id.isNullOrBlank()) {
            TextButton(onClick = {
                val profile = model.profile ?: return@TextButton
                model.saveProfile(profile.copy(education = profile.education.filter { it.id != id }), pop = true)
            }) { Text("Delete") }
        }
    }
}

@Composable
fun TagScreen(model: AppModel, placeholder: String, values: List<String>, onSave: (List<String>) -> Unit) {
    var items by remember { mutableStateOf(values) }
    var text by remember { mutableStateOf("") }
    FormColumn {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(placeholder) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        WideOutlined("Add") {
            val next = text.trim()
            if (next.isNotEmpty() && next !in items) items = items + next
            text = ""
        }
        items.forEach { item ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(item, modifier = Modifier.weight(1f))
                TextButton(onClick = { items = items - item }) { Text("Remove") }
            }
        }
        WideButton("Save", enabled = !model.busy) { onSave(items) }
    }
}

@Composable
fun CertificateListScreen(model: AppModel) {
    val items = model.profile?.certificates.orEmpty()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WideButton("Add certificate or licence") { model.push(Overlay.CertificateEditor(null)) }
        items.forEach { item ->
            SectionRow(
                Icons.Filled.WorkspacePremium,
                item.name.ifBlank { "Certificate" },
                listOf(item.issuer, item.issueYear?.toString().orEmpty()).filter { it.isNotBlank() }.joinToString(" · "),
            ) { model.push(Overlay.CertificateEditor(item.id)) }
        }
    }
}

@Composable
fun CertificateEditorScreen(model: AppModel, id: String?) {
    val existing = model.profile?.certificates?.firstOrNull { it.id == id } ?: Certificate()
    var draft by remember(id) { mutableStateOf(existing) }
    FormColumn {
        Field("Description of licence or certificate", draft.name) { draft = draft.copy(name = it) }
        Field("Issuing organization", draft.issuer) { draft = draft.copy(issuer = it) }
        YearField("Issue year", draft.issueYear) { draft = draft.copy(issueYear = it) }
        WideButton("Save", enabled = !model.busy) {
            val profile = model.profile ?: return@WideButton
            val next = profile.certificates.toMutableList()
            val index = next.indexOfFirst { it.id.isNotBlank() && it.id == draft.id }
            if (index >= 0) next[index] = draft else next.add(draft)
            model.saveProfile(profile.copy(certificates = next), pop = true)
        }
        if (!id.isNullOrBlank()) {
            TextButton(onClick = {
                val profile = model.profile ?: return@TextButton
                model.saveProfile(profile.copy(certificates = profile.certificates.filter { it.id != id }), pop = true)
            }) { Text("Delete") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdditionalScreen(model: AppModel) {
    val profile = model.profile ?: return
    var draft by remember { mutableStateOf(profile) }
    var customIndustry by remember { mutableStateOf("") }
    var customCurrency by remember { mutableStateOf("") }
    val choices = (model.industries + draft.industries).distinct()
    FormColumn {
        Text("Minimum desired pay", fontWeight = FontWeight.SemiBold)
        Field("Amount per year", draft.minimumPayAmount) { draft = draft.copy(minimumPayAmount = it.filter { ch -> ch.isDigit() }) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (Catalog.currencies + listOf(draft.minimumPayCurrency)).distinct().filter { it.isNotBlank() }.forEach { currency ->
                FilterChip(
                    selected = draft.minimumPayCurrency == currency,
                    onClick = { draft = draft.copy(minimumPayCurrency = currency) },
                    label = { Text(currency) },
                )
            }
        }
        OutlinedTextField(
            value = customCurrency,
            onValueChange = { customCurrency = it.uppercase().take(3) },
            label = { Text("Other currency") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        WideOutlined("Use currency") {
            if (customCurrency.length == 3) draft = draft.copy(minimumPayCurrency = customCurrency)
        }
        Text("Level of experience", fontWeight = FontWeight.SemiBold)
        Catalog.experienceLevels.forEach { level ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = draft.experienceLevel == level, onClick = { draft = draft.copy(experienceLevel = level) })
                Text(level)
            }
        }
        Text("Highest degree earned", fontWeight = FontWeight.SemiBold)
        Catalog.degrees.forEach { degree ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = draft.highestDegree == degree, onClick = { draft = draft.copy(highestDegree = degree) })
                Text(degree)
            }
        }
        Text("Industry / niche", fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.forEach { industry ->
                FilterChip(
                    selected = industry in draft.industries,
                    onClick = {
                        draft = draft.copy(
                            industries = if (industry in draft.industries) draft.industries - industry else draft.industries + industry,
                        )
                    },
                    label = { Text(industry) },
                )
            }
        }
        OutlinedTextField(
            value = customIndustry,
            onValueChange = { customIndustry = it },
            label = { Text("Add another industry") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        WideOutlined("Add industry") {
            val next = customIndustry.trim()
            if (next.isNotEmpty() && next !in draft.industries) draft = draft.copy(industries = draft.industries + next)
            customIndustry = ""
        }
        WideButton("Save", enabled = !model.busy) { model.saveProfile(draft, pop = true) }
    }
}

@Composable
private fun FormColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = { content() },
    )
}

@Composable
private fun Field(label: String, value: String, onValue: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
}

@Composable
private fun Area(label: String, value: String, hint: String, onValue: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        supportingText = { Text(hint) },
        modifier = Modifier.fillMaxWidth(),
        minLines = 4,
    )
}

@Composable
private fun YearField(label: String, year: Int?, onYear: (Int?) -> Unit) {
    OutlinedTextField(
        value = year?.toString().orEmpty(),
        onValueChange = { raw -> onYear(raw.filter { it.isDigit() }.take(4).toIntOrNull()) },
        label = { Text(label) },
        placeholder = { Text("Not answered") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
private fun MonthField(label: String, month: Int?, onMonth: (Int?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        TextButton(onClick = { open = true }) { Text("$label: ${monthName(month)}") }
        androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text("Not answered") },
                onClick = { onMonth(null); open = false },
            )
            Catalog.months.forEachIndexed { index, name ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(name) },
                    onClick = { onMonth(index + 1); open = false },
                )
            }
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Text(label, modifier = Modifier.weight(1f))
    }
}
