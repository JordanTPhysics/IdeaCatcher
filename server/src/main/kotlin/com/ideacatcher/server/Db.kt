package com.ideacatcher.server

import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.io.File
import java.sql.DriverManager
import java.util.UUID

object Users : Table("users") {
    val id = varchar("id", 36)
    val email = varchar("email", 255).uniqueIndex()
    val passwordHash = varchar("password_hash", 100)
    val createdAt = varchar("created_at", 40)
    override val primaryKey = PrimaryKey(id)
}

object Profiles : Table("profiles") {
    val userId = varchar("user_id", 36)
    val fullName = varchar("full_name", 200)
    val addressLine = varchar("address_line", 300)
    val city = varchar("city", 120)
    val region = varchar("region", 120)
    val postalCode = varchar("postal_code", 30)
    val country = varchar("country", 120)
    val email = varchar("email", 255)
    val phone = varchar("phone", 40)
    val isPublic = bool("is_public")
    val resumeFileName = varchar("resume_file_name", 300)
    val minimumPayAmount = varchar("minimum_pay_amount", 40)
    val minimumPayCurrency = varchar("minimum_pay_currency", 8)
    val experienceLevel = varchar("experience_level", 80)
    val highestDegree = varchar("highest_degree", 80)
    override val primaryKey = PrimaryKey(userId)
}

object WorkExperiences : Table("work_experiences") {
    val id = varchar("id", 36)
    val userId = varchar("user_id", 36).index()
    val jobTitle = varchar("job_title", 200)
    val company = varchar("company", 200)
    val startMonth = integer("start_month").nullable()
    val startYear = integer("start_year").nullable()
    val endMonth = integer("end_month").nullable()
    val endYear = integer("end_year").nullable()
    val currentlyWorkHere = bool("currently_work_here")
    val unemployed = bool("unemployed")
    val retired = bool("retired")
    val description = text("description")
    override val primaryKey = PrimaryKey(id)
}

object Educations : Table("educations") {
    val id = varchar("id", 36)
    val userId = varchar("user_id", 36).index()
    val school = varchar("school", 200)
    val college = varchar("college", 200)
    val degree = varchar("degree", 200)
    val major = varchar("major", 200)
    val startYear = integer("start_year").nullable()
    val endYear = integer("end_year").nullable()
    val currentlyAttend = bool("currently_attend")
    val description = text("description")
    override val primaryKey = PrimaryKey(id)
}

object Skills : Table("skills") {
    val id = varchar("id", 36)
    val userId = varchar("user_id", 36).index()
    val name = varchar("name", 120)
    val position = integer("position")
    override val primaryKey = PrimaryKey(id)
}

object SpecialInterests : Table("special_interests") {
    val id = varchar("id", 36)
    val userId = varchar("user_id", 36).index()
    val name = varchar("name", 120)
    val position = integer("position")
    override val primaryKey = PrimaryKey(id)
}

object Hobbies : Table("hobbies") {
    val id = varchar("id", 36)
    val userId = varchar("user_id", 36).index()
    val name = varchar("name", 120)
    val position = integer("position")
    override val primaryKey = PrimaryKey(id)
}

object Certificates : Table("certificates") {
    val id = varchar("id", 36)
    val userId = varchar("user_id", 36).index()
    val name = varchar("name", 200)
    val issuer = varchar("issuer", 200)
    val issueYear = integer("issue_year").nullable()
    override val primaryKey = PrimaryKey(id)
}

object ProfileIndustries : Table("profile_industries") {
    val id = varchar("id", 36)
    val userId = varchar("user_id", 36).index()
    val name = varchar("name", 120)
    val position = integer("position")
    override val primaryKey = PrimaryKey(id)
}

object Projects : Table("projects") {
    val id = varchar("id", 36)
    val title = varchar("title", 200)
    val summary = varchar("summary", 400)
    val description = text("description")
    val posterName = varchar("poster_name", 200)
    val posterType = varchar("poster_type", 40)
    val niche = varchar("niche", 120)
    val city = varchar("city", 120)
    val country = varchar("country", 120)
    val remote = bool("remote")
    val payType = varchar("pay_type", 80)
    val payLabel = varchar("pay_label", 120)
    val employmentType = varchar("employment_type", 80)
    val postedAt = varchar("posted_at", 40)
    val searchText = text("search_text")
    override val primaryKey = PrimaryKey(id)
}

object UserProjects : Table("user_projects") {
    val userId = varchar("user_id", 36)
    val projectId = varchar("project_id", 36)
    val saved = bool("saved")
    val status = varchar("status", 40).nullable()
    val updatedAt = varchar("updated_at", 40)
    override val primaryKey = PrimaryKey(userId, projectId)
}

object MessageThreads : Table("message_threads") {
    val id = varchar("id", 36)
    val userId = varchar("user_id", 36).index()
    val businessName = varchar("business_name", 200)
    val projectTitle = varchar("project_title", 200)
    val lastMessage = varchar("last_message", 500)
    val updatedAt = varchar("updated_at", 40)
    override val primaryKey = PrimaryKey(id)
}

object Messages : Table("messages") {
    val id = varchar("id", 36)
    val threadId = varchar("thread_id", 36).index()
    val fromBusiness = bool("from_business")
    val body = text("body")
    val sentAt = varchar("sent_at", 40)
    override val primaryKey = PrimaryKey(id)
}

private fun postgresUrl(url: String): String {
    if (!url.startsWith("jdbc:postgresql:")) return url
    val local = url.contains("127.0.0.1") || url.contains("localhost")
    val extra = buildList {
        if (!url.contains("connectTimeout=")) add("connectTimeout=5")
        if (local && !url.contains("sslmode=")) add("sslmode=disable")
    }
    if (extra.isEmpty()) return url
    val separator = if (url.contains("?")) "&" else "?"
    return url + separator + extra.joinToString("&")
}

private data class Link(val saved: Boolean, val status: String?)

object Repo {
    fun init(config: AppConfig) {
        val dbUrl = postgresUrl(config.dbUrl)
        if (dbUrl.startsWith("jdbc:h2:file:")) {
            val filePart = dbUrl.removePrefix("jdbc:h2:file:").substringBefore(";")
            File(filePart).parentFile?.mkdirs()
        }
        DriverManager.setLoginTimeout(10)
        Database.connect(
            url = dbUrl,
            driver = config.jdbcDriver,
            user = config.dbUser,
            password = config.dbPassword,
        )
        transaction {
            SchemaUtils.create(
                Users,
                Profiles,
                WorkExperiences,
                Educations,
                Skills,
                SpecialInterests,
                Hobbies,
                Certificates,
                ProfileIndustries,
                Projects,
                UserProjects,
                MessageThreads,
                Messages,
            )
            if (Users.selectAll().count() == 0L) {
                seed()
            }
        }
    }

    fun register(email: String, password: String, fullName: String): AuthResponse = transaction {
        val normalized = email.trim().lowercase()
        if (Users.selectAll().where { Users.email eq normalized }.count() > 0) {
            throw RequestError(409, "An account with that email already exists.")
        }
        val userId = newId()
        Users.insert {
            it[id] = userId
            it[Users.email] = normalized
            it[passwordHash] = hashPassword(password)
            it[createdAt] = timestamp()
        }
        insertProfile(
            userId,
            Profile(fullName = fullName.trim(), email = normalized, isPublic = false),
        )
        AuthResponse(token = "", userId = userId, fullName = fullName.trim(), email = normalized)
    }

    fun login(email: String, password: String): AuthResponse = transaction {
        val normalized = email.trim().lowercase()
        val row = Users.selectAll().where { Users.email eq normalized }.singleOrNull()
            ?: throw RequestError(401, "Email or password is incorrect.")
        if (!verifyPassword(password, row[Users.passwordHash])) {
            throw RequestError(401, "Email or password is incorrect.")
        }
        val profile = profileRow(row[Users.id])
        AuthResponse(
            token = "",
            userId = row[Users.id],
            fullName = profile.fullName,
            email = normalized,
        )
    }

    fun profile(userId: String): Profile = transaction { profileRow(userId) }

    fun saveProfile(userId: String, profile: Profile): Profile = transaction {
        val clean = profile.copy(
            fullName = profile.fullName.trim(),
            addressLine = profile.addressLine.trim(),
            city = profile.city.trim(),
            region = profile.region.trim(),
            postalCode = profile.postalCode.trim(),
            country = profile.country.trim(),
            email = profile.email.trim(),
            phone = profile.phone.trim(),
            resumeFileName = profile.resumeFileName.trim(),
            minimumPayAmount = profile.minimumPayAmount.trim(),
            minimumPayCurrency = profile.minimumPayCurrency.trim().uppercase().ifBlank { "USD" },
            experienceLevel = profile.experienceLevel.trim(),
            highestDegree = profile.highestDegree.trim(),
            skills = profile.skills.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            specialInterests = profile.specialInterests.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            hobbies = profile.hobbies.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            industries = profile.industries.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
        )
        if (clean.experienceLevel.isNotEmpty() && clean.experienceLevel !in Catalog.experienceLevels) {
            throw RequestError(400, "Choose a level of experience from the list.")
        }
        if (clean.highestDegree.isNotEmpty() && clean.highestDegree !in Catalog.degrees) {
            throw RequestError(400, "Choose a highest degree from the list.")
        }
        if (Profiles.selectAll().where { Profiles.userId eq userId }.count() == 0L) {
            insertProfile(userId, clean)
        } else {
            Profiles.update({ Profiles.userId eq userId }) {
                it[fullName] = clean.fullName
                it[addressLine] = clean.addressLine
                it[city] = clean.city
                it[region] = clean.region
                it[postalCode] = clean.postalCode
                it[country] = clean.country
                it[email] = clean.email
                it[phone] = clean.phone
                it[isPublic] = clean.isPublic
                it[resumeFileName] = clean.resumeFileName
                it[minimumPayAmount] = clean.minimumPayAmount
                it[minimumPayCurrency] = clean.minimumPayCurrency
                it[experienceLevel] = clean.experienceLevel
                it[highestDegree] = clean.highestDegree
            }
            replaceExperiences(userId, clean.experiences)
            replaceEducation(userId, clean.education)
            replaceSkills(userId, clean.skills)
            replaceInterests(userId, clean.specialInterests)
            replaceHobbies(userId, clean.hobbies)
            replaceCertificates(userId, clean.certificates)
            replaceIndustries(userId, clean.industries)
        }
        profileRow(userId)
    }

    fun search(userId: String, query: ProjectQuery): List<Project> = transaction {
        val links = linksFor(userId)
        val cutoff = query.postedWithinDays?.let { timestamp(it.toLong()) }
        Projects.selectAll().map { it.toProject(links) }
            .filter { project -> matches(project, query, cutoff) }
            .sortedByDescending { it.postedAt }
    }

    fun project(userId: String, projectId: String): Project = transaction {
        val links = linksFor(userId)
        Projects.selectAll().where { Projects.id eq projectId }.singleOrNull()?.toProject(links)
            ?: throw RequestError(404, "That project is no longer listed.")
    }

    fun setSaved(userId: String, projectId: String, saved: Boolean): Project = transaction {
        requireProject(projectId)
        val existing = UserProjects.selectAll().where {
            (UserProjects.userId eq userId) and (UserProjects.projectId eq projectId)
        }.singleOrNull()
        if (existing == null) {
            UserProjects.insert {
                it[UserProjects.userId] = userId
                it[UserProjects.projectId] = projectId
                it[UserProjects.saved] = saved
                it[status] = null
                it[updatedAt] = timestamp()
            }
        } else {
            UserProjects.update({
                (UserProjects.userId eq userId) and (UserProjects.projectId eq projectId)
            }) {
                it[UserProjects.saved] = saved
                it[updatedAt] = timestamp()
            }
        }
        project(userId, projectId)
    }

    fun setStatus(userId: String, projectId: String, status: String): Project = transaction {
        requireProject(projectId)
        val existing = UserProjects.selectAll().where {
            (UserProjects.userId eq userId) and (UserProjects.projectId eq projectId)
        }.singleOrNull()
        if (existing == null) {
            UserProjects.insert {
                it[UserProjects.userId] = userId
                it[UserProjects.projectId] = projectId
                it[saved] = false
                it[UserProjects.status] = status
                it[updatedAt] = timestamp()
            }
        } else {
            val next = when {
                status == "APPLIED" && existing[UserProjects.status] == "IN_PROGRESS" -> "IN_PROGRESS"
                else -> status
            }
            UserProjects.update({
                (UserProjects.userId eq userId) and (UserProjects.projectId eq projectId)
            }) {
                it[UserProjects.status] = next
                if (next == "ARCHIVED") it[saved] = false
                it[updatedAt] = timestamp()
            }
        }
        project(userId, projectId)
    }

    fun projectsFor(userId: String, bucket: String): List<Project> = transaction {
        val links = linksFor(userId)
        val ids = links.filter { (id, link) ->
            when (bucket) {
                "applied" -> link.status == "APPLIED"
                "in_progress" -> link.status == "IN_PROGRESS"
                "saved" -> link.saved && link.status != "ARCHIVED"
                "archived" -> link.status == "ARCHIVED"
                else -> throw RequestError(400, "Unknown project list.")
            } && id.isNotEmpty()
        }.keys
        if (ids.isEmpty()) return@transaction emptyList()
        Projects.selectAll().map { it.toProject(links) }
            .filter { it.id in ids }
            .sortedByDescending { it.postedAt }
    }

    fun threads(userId: String): List<ThreadSummary> = transaction {
        MessageThreads.selectAll().where { MessageThreads.userId eq userId }
            .map { it.toThread() }
            .sortedByDescending { it.updatedAt }
    }

    fun thread(userId: String, threadId: String): ThreadDetail = transaction {
        val row = MessageThreads.selectAll().where {
            (MessageThreads.id eq threadId) and (MessageThreads.userId eq userId)
        }.singleOrNull() ?: throw RequestError(404, "That conversation was not found.")
        val messages = Messages.selectAll().where { Messages.threadId eq threadId }
            .map { it.toMessage() }
            .sortedBy { it.sentAt }
        ThreadDetail(row.toThread(), messages)
    }

    fun reply(userId: String, threadId: String, body: String): ThreadDetail = transaction {
        val text = body.trim()
        if (text.isEmpty()) throw RequestError(400, "Write a message before sending.")
        val row = MessageThreads.selectAll().where {
            (MessageThreads.id eq threadId) and (MessageThreads.userId eq userId)
        }.singleOrNull() ?: throw RequestError(404, "That conversation was not found.")
        val now = timestamp()
        Messages.insert {
            it[id] = newId()
            it[Messages.threadId] = threadId
            it[fromBusiness] = false
            it[Messages.body] = text
            it[sentAt] = now
        }
        MessageThreads.update({ MessageThreads.id eq row[MessageThreads.id] }) {
            it[lastMessage] = text.take(500)
            it[updatedAt] = now
        }
        thread(userId, threadId)
    }
}

private fun insertProfile(userId: String, profile: Profile) {
    Profiles.insert {
        it[Profiles.userId] = userId
        it[fullName] = profile.fullName
        it[addressLine] = profile.addressLine
        it[city] = profile.city
        it[region] = profile.region
        it[postalCode] = profile.postalCode
        it[country] = profile.country
        it[email] = profile.email
        it[phone] = profile.phone
        it[isPublic] = profile.isPublic
        it[resumeFileName] = profile.resumeFileName
        it[minimumPayAmount] = profile.minimumPayAmount
        it[minimumPayCurrency] = profile.minimumPayCurrency.ifBlank { "USD" }
        it[experienceLevel] = profile.experienceLevel
        it[highestDegree] = profile.highestDegree
    }
    replaceExperiences(userId, profile.experiences)
    replaceEducation(userId, profile.education)
    replaceSkills(userId, profile.skills)
    replaceInterests(userId, profile.specialInterests)
    replaceHobbies(userId, profile.hobbies)
    replaceCertificates(userId, profile.certificates)
    replaceIndustries(userId, profile.industries)
}

private fun profileRow(userId: String): Profile {
    val row = Profiles.selectAll().where { Profiles.userId eq userId }.single()
    return Profile(
        fullName = row[Profiles.fullName],
        addressLine = row[Profiles.addressLine],
        city = row[Profiles.city],
        region = row[Profiles.region],
        postalCode = row[Profiles.postalCode],
        country = row[Profiles.country],
        email = row[Profiles.email],
        phone = row[Profiles.phone],
        isPublic = row[Profiles.isPublic],
        resumeFileName = row[Profiles.resumeFileName],
        experiences = WorkExperiences.selectAll().where { WorkExperiences.userId eq userId }.map { it.toExperience() },
        education = Educations.selectAll().where { Educations.userId eq userId }.map { it.toEducation() },
        skills = skillNames(userId),
        specialInterests = interestNames(userId),
        hobbies = hobbyNames(userId),
        certificates = Certificates.selectAll().where { Certificates.userId eq userId }.map { it.toCertificate() },
        minimumPayAmount = row[Profiles.minimumPayAmount],
        minimumPayCurrency = row[Profiles.minimumPayCurrency],
        experienceLevel = row[Profiles.experienceLevel],
        highestDegree = row[Profiles.highestDegree],
        industries = industryNames(userId),
    )
}

private fun skillNames(userId: String) =
    Skills.selectAll().where { Skills.userId eq userId }.sortedBy { it[Skills.position] }.map { it[Skills.name] }

private fun interestNames(userId: String) =
    SpecialInterests.selectAll().where { SpecialInterests.userId eq userId }
        .sortedBy { it[SpecialInterests.position] }.map { it[SpecialInterests.name] }

private fun hobbyNames(userId: String) =
    Hobbies.selectAll().where { Hobbies.userId eq userId }.sortedBy { it[Hobbies.position] }.map { it[Hobbies.name] }

private fun industryNames(userId: String) =
    ProfileIndustries.selectAll().where { ProfileIndustries.userId eq userId }
        .sortedBy { it[ProfileIndustries.position] }.map { it[ProfileIndustries.name] }

private fun replaceExperiences(userId: String, items: List<WorkExperience>) {
    WorkExperiences.deleteWhere { WorkExperiences.userId eq userId }
    items.forEach { item ->
        WorkExperiences.insert {
            it[id] = item.id.ifBlank { newId() }
            it[WorkExperiences.userId] = userId
            it[jobTitle] = item.jobTitle.trim()
            it[company] = item.company.trim()
            it[startMonth] = item.startMonth
            it[startYear] = item.startYear
            it[endMonth] = if (item.currentlyWorkHere) null else item.endMonth
            it[endYear] = if (item.currentlyWorkHere) null else item.endYear
            it[currentlyWorkHere] = item.currentlyWorkHere
            it[unemployed] = item.unemployed
            it[retired] = item.retired
            it[description] = item.description.trim()
        }
    }
}

private fun replaceEducation(userId: String, items: List<Education>) {
    Educations.deleteWhere { Educations.userId eq userId }
    items.forEach { item ->
        Educations.insert {
            it[id] = item.id.ifBlank { newId() }
            it[Educations.userId] = userId
            it[school] = item.school.trim()
            it[college] = item.college.trim()
            it[degree] = item.degree.trim()
            it[major] = item.major.trim()
            it[startYear] = item.startYear
            it[endYear] = if (item.currentlyAttend) null else item.endYear
            it[currentlyAttend] = item.currentlyAttend
            it[description] = item.description.trim()
        }
    }
}

private fun replaceCertificates(userId: String, items: List<Certificate>) {
    Certificates.deleteWhere { Certificates.userId eq userId }
    items.forEach { item ->
        Certificates.insert {
            it[id] = item.id.ifBlank { newId() }
            it[Certificates.userId] = userId
            it[name] = item.name.trim()
            it[issuer] = item.issuer.trim()
            it[issueYear] = item.issueYear
        }
    }
}

private fun linksFor(userId: String): Map<String, Link> =
    UserProjects.selectAll().where { UserProjects.userId eq userId }.associate { row ->
        row[UserProjects.projectId] to Link(row[UserProjects.saved], row[UserProjects.status])
    }

private fun requireProject(projectId: String) {
    if (Projects.selectAll().where { Projects.id eq projectId }.count() == 0L) {
        throw RequestError(404, "That project is no longer listed.")
    }
}

private fun matches(project: Project, query: ProjectQuery, cutoff: String?): Boolean {
    val text = query.query?.trim()?.lowercase().orEmpty()
    if (text.isNotEmpty()) {
        val haystack = listOf(
            project.title,
            project.summary,
            project.description,
            project.posterName,
            project.niche,
            project.city,
            project.country,
            project.employmentType,
        ).joinToString(" ").lowercase()
        if (!haystack.contains(text)) return false
    }
    if (query.posterType != null && project.posterType != query.posterType) return false
    if (query.niches.isNotEmpty() && project.niche !in query.niches) return false
    if (cutoff != null && project.postedAt < cutoff) return false
    if (query.remote != null && project.remote != query.remote) return false
    val country = query.country?.trim().orEmpty()
    if (country.isNotEmpty() && !project.country.equals(country, ignoreCase = true)) return false
    if (query.payTypes.isNotEmpty() && project.payType !in query.payTypes) return false
    if (query.employmentTypes.isNotEmpty() && project.employmentType !in query.employmentTypes) return false
    return true
}

private fun ResultRow.toProject(links: Map<String, Link>): Project {
    val link = links[this[Projects.id]]
    return Project(
        id = this[Projects.id],
        title = this[Projects.title],
        summary = this[Projects.summary],
        description = this[Projects.description],
        posterName = this[Projects.posterName],
        posterType = this[Projects.posterType],
        niche = this[Projects.niche],
        city = this[Projects.city],
        country = this[Projects.country],
        remote = this[Projects.remote],
        payType = this[Projects.payType],
        payLabel = this[Projects.payLabel],
        employmentType = this[Projects.employmentType],
        postedAt = this[Projects.postedAt],
        saved = link?.saved ?: false,
        applicationStatus = link?.status,
    )
}

private fun ResultRow.toExperience() = WorkExperience(
    id = this[WorkExperiences.id],
    jobTitle = this[WorkExperiences.jobTitle],
    company = this[WorkExperiences.company],
    startMonth = this[WorkExperiences.startMonth],
    startYear = this[WorkExperiences.startYear],
    endMonth = this[WorkExperiences.endMonth],
    endYear = this[WorkExperiences.endYear],
    currentlyWorkHere = this[WorkExperiences.currentlyWorkHere],
    unemployed = this[WorkExperiences.unemployed],
    retired = this[WorkExperiences.retired],
    description = this[WorkExperiences.description],
)

private fun ResultRow.toEducation() = Education(
    id = this[Educations.id],
    school = this[Educations.school],
    college = this[Educations.college],
    degree = this[Educations.degree],
    major = this[Educations.major],
    startYear = this[Educations.startYear],
    endYear = this[Educations.endYear],
    currentlyAttend = this[Educations.currentlyAttend],
    description = this[Educations.description],
)

private fun ResultRow.toCertificate() = Certificate(
    id = this[Certificates.id],
    name = this[Certificates.name],
    issuer = this[Certificates.issuer],
    issueYear = this[Certificates.issueYear],
)

private fun ResultRow.toThread() = ThreadSummary(
    id = this[MessageThreads.id],
    businessName = this[MessageThreads.businessName],
    projectTitle = this[MessageThreads.projectTitle],
    lastMessage = this[MessageThreads.lastMessage],
    updatedAt = this[MessageThreads.updatedAt],
)

private fun ResultRow.toMessage() = ChatMessage(
    id = this[Messages.id],
    fromBusiness = this[Messages.fromBusiness],
    body = this[Messages.body],
    sentAt = this[Messages.sentAt],
)

private fun replaceSkills(userId: String, values: List<String>) {
    Skills.deleteWhere { Skills.userId eq userId }
    values.forEachIndexed { index, value ->
        Skills.insert {
            it[id] = newId()
            it[Skills.userId] = userId
            it[name] = value
            it[position] = index
        }
    }
}

private fun replaceInterests(userId: String, values: List<String>) {
    SpecialInterests.deleteWhere { SpecialInterests.userId eq userId }
    values.forEachIndexed { index, value ->
        SpecialInterests.insert {
            it[id] = newId()
            it[SpecialInterests.userId] = userId
            it[name] = value
            it[position] = index
        }
    }
}

private fun replaceHobbies(userId: String, values: List<String>) {
    Hobbies.deleteWhere { Hobbies.userId eq userId }
    values.forEachIndexed { index, value ->
        Hobbies.insert {
            it[id] = newId()
            it[Hobbies.userId] = userId
            it[name] = value
            it[position] = index
        }
    }
}

private fun replaceIndustries(userId: String, values: List<String>) {
    ProfileIndustries.deleteWhere { ProfileIndustries.userId eq userId }
    values.forEachIndexed { index, value ->
        ProfileIndustries.insert {
            it[id] = newId()
            it[ProfileIndustries.userId] = userId
            it[name] = value
            it[position] = index
        }
    }
}

internal fun newId(): String = UUID.randomUUID().toString()
