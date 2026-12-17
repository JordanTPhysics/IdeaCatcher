package com.ideacatcher.server

import org.jetbrains.exposed.v1.jdbc.insert

internal fun seed() {
    val lornaId = newId()
    Users.insert {
        it[id] = lornaId
        it[email] = "lorna@ideacatcher.app"
        it[passwordHash] = hashPassword("password")
        it[createdAt] = timestamp()
    }

    val projects = listOf(
        seedProject(
            title = "Brand refresh for a neighborhood bakery",
            summary = "A new look for packaging, the window, and a short menu.",
            description = "Hearth Bakery wants a designer who can refresh the mark, the paper bags, and a one-page menu without making the shop feel new and cold. The work is in person for two tasting mornings, then finished remotely. You would leave with a small brand kit and print-ready files.",
            posterName = "Hearth Bakery",
            posterType = "Business",
            niche = "Design",
            city = "Houston",
            country = "United States",
            remote = false,
            payType = "Fixed payment",
            payLabel = "USD 2,400 fixed",
            employmentType = "Contract",
            daysAgo = 2,
        ),
        seedProject(
            title = "Weekend farmers-market ordering page",
            summary = "A simple page where neighbors reserve a box before Saturday.",
            description = "Greenlane Market wants a one-off page where regulars reserve a produce box and pay a deposit. No account system. The market staff should be able to see the list on a phone. Remote is fine if you can join a short call with the stall leads.",
            posterName = "Greenlane Market",
            posterType = "Business",
            niche = "Technology",
            city = "Austin",
            country = "United States",
            remote = true,
            payType = "One-off payment",
            payLabel = "USD 1,800 one-off",
            employmentType = "Contract",
            daysAgo = 1,
        ),
        seedProject(
            title = "After-school reading circle",
            summary = "Two afternoons a week with elementary readers.",
            description = "Friends of Maple Street Library need someone to host a reading circle on Tuesday and Thursday afternoons. You bring a short plan, the library brings the books, and families agree a thank-you gift with you directly. A background check is part of starting.",
            posterName = "Maple Street Library Friends",
            posterType = "Business",
            niche = "Education",
            city = "Houston",
            country = "United States",
            remote = false,
            payType = "Gift of choice as agreed",
            payLabel = "Gift of choice as agreed",
            employmentType = "Part-time",
            daysAgo = 4,
        ),
        seedProject(
            title = "Clinic intake form cleanup",
            summary = "Make a paper intake packet shorter and clearer.",
            description = "Northwind Family Clinic wants the new-patient packet rewritten in plain language and laid out so staff can scan it. You would work from the current forms, interview one nurse by video, and deliver a revised packet. The clinic is in Toronto. The work is remote.",
            posterName = "Northwind Family Clinic",
            posterType = "Business",
            niche = "Healthcare",
            city = "Toronto",
            country = "Canada",
            remote = true,
            payType = "Fixed payment",
            payLabel = "CAD 3,200 fixed",
            employmentType = "Temporary",
            daysAgo = 6,
        ),
        seedProject(
            title = "Pop-up dinner series",
            summary = "Help plate, serve, and reset three ticketed dinners.",
            description = "Amira is hosting three pop-up dinners in a rented kitchen and needs a second pair of hands for prep, service, and the reset. The menus are already planned. This is a private project, paid once at the end of the series.",
            posterName = "Amira Cole",
            posterType = "Private individual",
            niche = "Food and Beverage",
            city = "Chicago",
            country = "United States",
            remote = false,
            payType = "One-off payment",
            payLabel = "USD 600 one-off",
            employmentType = "Temporary",
            daysAgo = 8,
        ),
        seedProject(
            title = "Community garden grant writing",
            summary = "Two funding applications for tools and a water line.",
            description = "Harbor Lots is a volunteer garden that needs someone to draft two short grant applications. Source notes are already collected. The writing can be done remotely, with one evening call for the committee in the United Kingdom.",
            posterName = "Harbor Lots",
            posterType = "Business",
            niche = "Nonprofit",
            city = "Bristol",
            country = "United Kingdom",
            remote = true,
            payType = "Gift of choice as agreed",
            payLabel = "Gift of choice as agreed",
            employmentType = "Contract",
            daysAgo = 12,
        ),
        seedProject(
            title = "Boutique hotel photography",
            summary = "A half day of rooms, the desk, and the street entrance.",
            description = "The Lantern House wants a half day of photographs for a new booking page. Natural light, no large crew. You would deliver a tight set of edited images and keep a credit on the page.",
            posterName = "The Lantern House",
            posterType = "Business",
            niche = "Media",
            city = "New York",
            country = "United States",
            remote = false,
            payType = "Fixed payment",
            payLabel = "USD 1,500 fixed",
            employmentType = "Contract",
            daysAgo = 3,
        ),
        seedProject(
            title = "Bookkeeping for a pottery studio",
            summary = "Monthly books for a six-person studio.",
            description = "Oak & Clay needs a part-time bookkeeper to reconcile sales, clay orders, and class fees once a month. The studio already uses a simple spreadsheet. Remote, with a standing hour on the first Monday.",
            posterName = "Oak & Clay",
            posterType = "Business",
            niche = "Finance",
            city = "Portland",
            country = "United States",
            remote = true,
            payType = "Fixed payment",
            payLabel = "USD 900 a month",
            employmentType = "Part-time",
            daysAgo = 18,
        ),
        seedProject(
            title = "Family archive sorting",
            summary = "A weekend helping a household turn boxes into an album.",
            description = "James wants help sorting three boxes of photographs and letters into a simple album his parents can keep. This is a private project in Houston. You agree the thank-you gift before the weekend.",
            posterName = "James Okonkwo",
            posterType = "Private individual",
            niche = "Arts",
            city = "Houston",
            country = "United States",
            remote = false,
            payType = "Gift of choice as agreed",
            payLabel = "Gift of choice as agreed",
            employmentType = "Other",
            daysAgo = 0,
        ),
        seedProject(
            title = "Junior product research internship",
            summary = "Talk to stall holders and write up what they actually use.",
            description = "Fieldnote is hiring an intern to interview ten market managers and write a short research memo. The calls are remote. You would be paired with a researcher for six weeks, paid by the hour.",
            posterName = "Fieldnote",
            posterType = "Business",
            niche = "Technology",
            city = "Denver",
            country = "United States",
            remote = true,
            payType = "Fixed payment",
            payLabel = "USD 22 an hour",
            employmentType = "Internship",
            daysAgo = 25,
        ),
    )

    fun link(projectId: String, saved: Boolean, status: String?) {
        UserProjects.insert {
            it[userId] = lornaId
            it[UserProjects.projectId] = projectId
            it[UserProjects.saved] = saved
            it[UserProjects.status] = status
            it[updatedAt] = timestamp()
        }
    }

    link(projects[0], saved = false, status = "APPLIED")
    link(projects[2], saved = false, status = "IN_PROGRESS")
    link(projects[6], saved = true, status = null)
    link(projects[4], saved = false, status = "ARCHIVED")

    Profiles.insert {
        it[userId] = lornaId
        it[fullName] = "Lorna S."
        it[addressLine] = "4410 Willowbend"
        it[city] = "Houston"
        it[region] = "TX"
        it[postalCode] = "77045"
        it[country] = "USA"
        it[email] = "lorna@ideacatcher.app"
        it[phone] = "713-555-0148"
        it[isPublic] = false
        it[resumeFileName] = "Lorna-S-Resume.pdf"
        it[minimumPayAmount] = "48000"
        it[minimumPayCurrency] = "USD"
        it[experienceLevel] = "Mid Level (3-6 years)"
        it[highestDegree] = "Associates Degree"
    }
    WorkExperiences.insert {
        it[id] = newId()
        it[userId] = lornaId
        it[jobTitle] = "Studio assistant"
        it[company] = "Oak & Clay"
        it[startMonth] = 3
        it[startYear] = 2022
        it[endMonth] = null
        it[endYear] = null
        it[currentlyWorkHere] = true
        it[unemployed] = false
        it[retired] = false
        it[description] = "Run the front desk for evening classes, photograph new work for the shop, and keep the clay order list honest."
    }
    Educations.insert {
        it[id] = newId()
        it[userId] = lornaId
        it[school] = "Westbury High School"
        it[college] = "Houston Community College"
        it[degree] = "Associates Degree"
        it[major] = "Graphic design"
        it[startYear] = 2018
        it[endYear] = 2020
        it[currentlyAttend] = false
        it[description] = "Learned layout, type, and how to talk a client through a first draft."
    }
    listOf("Illustration", "Customer research", "Adobe InDesign").forEachIndexed { index, name ->
        Skills.insert {
            it[id] = newId()
            it[userId] = lornaId
            it[Skills.name] = name
            it[position] = index
        }
    }
    listOf("Neighborhood businesses", "Food systems").forEachIndexed { index, name ->
        SpecialInterests.insert {
            it[id] = newId()
            it[userId] = lornaId
            it[SpecialInterests.name] = name
            it[position] = index
        }
    }
    listOf("Ceramics", "Community gardens").forEachIndexed { index, name ->
        Hobbies.insert {
            it[id] = newId()
            it[userId] = lornaId
            it[Hobbies.name] = name
            it[position] = index
        }
    }
    Certificates.insert {
        it[id] = newId()
        it[userId] = lornaId
        it[name] = "Food handler card"
        it[issuer] = "Harris County"
        it[issueYear] = 2024
    }
    listOf("Design", "Food and Beverage").forEachIndexed { index, name ->
        ProfileIndustries.insert {
            it[id] = newId()
            it[userId] = lornaId
            it[ProfileIndustries.name] = name
            it[position] = index
        }
    }

    val threadId = newId()
    val sentAt = timestamp(1)
    MessageThreads.insert {
        it[id] = threadId
        it[userId] = lornaId
        it[businessName] = "Hearth Bakery"
        it[projectTitle] = "Brand refresh for a neighborhood bakery"
        it[lastMessage] = "Could you bring two directions to the tasting on Thursday?"
        it[updatedAt] = sentAt
    }
    Messages.insert {
        it[id] = newId()
        it[Messages.threadId] = threadId
        it[fromBusiness] = true
        it[body] = "Lorna, we liked the note in your application about keeping the shop feeling familiar. Could you bring two directions to the tasting on Thursday?"
        it[Messages.sentAt] = sentAt
    }
}

private fun seedProject(
    title: String,
    summary: String,
    description: String,
    posterName: String,
    posterType: String,
    niche: String,
    city: String,
    country: String,
    remote: Boolean,
    payType: String,
    payLabel: String,
    employmentType: String,
    daysAgo: Long,
): String {
    val id = newId()
    val postedAt = timestamp(daysAgo)
    Projects.insert {
        it[Projects.id] = id
        it[Projects.title] = title
        it[Projects.summary] = summary
        it[Projects.description] = description
        it[Projects.posterName] = posterName
        it[Projects.posterType] = posterType
        it[Projects.niche] = niche
        it[Projects.city] = city
        it[Projects.country] = country
        it[Projects.remote] = remote
        it[Projects.payType] = payType
        it[Projects.payLabel] = payLabel
        it[Projects.employmentType] = employmentType
        it[Projects.postedAt] = postedAt
        it[searchText] = listOf(title, summary, posterName, niche, city, country, employmentType)
            .joinToString(" ")
            .lowercase()
    }
    return id
}
