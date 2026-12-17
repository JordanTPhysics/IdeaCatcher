package com.ideacatcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppModel : CoroutineScope by CoroutineScope(SupervisorJob() + Dispatchers.Main) {
    private val session = sessionStore()
    private val api = IdeaCatcherApi(createHttpClient())

    var serverUrl by mutableStateOf(session.get("server") ?: defaultServerUrl())
    var token by mutableStateOf(session.get("token"))
    var fullName by mutableStateOf(session.get("name").orEmpty())
    var tab by mutableStateOf(MainTab.Home)
    val stack = mutableStateListOf<Overlay>()
    var busy by mutableStateOf(false)
    var notice by mutableStateOf<Notice?>(null)
    var profile by mutableStateOf<Profile?>(null)
    var projects by mutableStateOf<List<Project>>(emptyList())
    var projectDetail by mutableStateOf<Project?>(null)
    var myProjects by mutableStateOf<List<Project>>(emptyList())
    var bucket by mutableStateOf(ProjectBucket.Applied)
    var threads by mutableStateOf<List<ThreadSummary>>(emptyList())
    var messages by mutableStateOf<List<ChatMessage>>(emptyList())
    var activeThread by mutableStateOf<ThreadSummary?>(null)
    var filters by mutableStateOf(SearchFilters())
    var industries by mutableStateOf(Catalog.industries)

    private var noticeId = 0

    init {
        if (!token.isNullOrBlank()) {
            refreshProfile()
        }
    }

    fun updateServer(url: String) {
        serverUrl = url.trim().ifBlank { defaultServerUrl() }
        session.put("server", serverUrl)
    }

    fun checkServer() = launchRequest {
        api.health(serverUrl)
        notify("Server is reachable.")
    }

    fun login(email: String, password: String) = launchRequest {
        val result = api.login(serverUrl, email.trim(), password)
        persist(result)
        profile = api.profile(serverUrl, result.token)
        fullName = profile?.fullName ?: result.fullName
        session.put("name", fullName)
        loadIndustries()
    }

    fun register(name: String, email: String, password: String) = launchRequest {
        val result = api.register(serverUrl, name.trim(), email.trim(), password)
        persist(result)
        profile = api.profile(serverUrl, result.token)
        fullName = profile?.fullName ?: result.fullName
        session.put("name", fullName)
        loadIndustries()
    }

    fun logout() {
        token = null
        profile = null
        projects = emptyList()
        myProjects = emptyList()
        threads = emptyList()
        messages = emptyList()
        stack.clear()
        tab = MainTab.Home
        session.put("token", null)
        session.put("name", null)
    }

    fun selectTab(next: MainTab) {
        tab = next
        stack.clear()
        when (next) {
            MainTab.Home -> Unit
            MainTab.Search -> refreshProjects()
            MainTab.MyProjects -> refreshMine()
            MainTab.Messages -> refreshThreads()
            MainTab.Profile -> refreshProfile()
        }
    }

    fun push(overlay: Overlay) {
        stack.add(overlay)
    }

    fun pop() {
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
    }

    fun refreshProjects() {
        val auth = token ?: return
        launchRequest {
            projects = api.search(serverUrl, auth, filters)
            loadIndustries()
        }
    }

    fun search(text: String) {
        filters = filters.copy(query = text)
        refreshProjects()
    }

    fun applyFilters(next: SearchFilters) {
        filters = next
        pop()
        refreshProjects()
    }

    fun clearFilters() {
        filters = SearchFilters(query = filters.query)
    }

    fun openProject(id: String) {
        projectDetail = projects.firstOrNull { it.id == id } ?: myProjects.firstOrNull { it.id == id }
        push(Overlay.Project(id))
        val auth = token ?: return
        launchRequest {
            projectDetail = api.project(serverUrl, auth, id)
        }
    }

    fun toggleSave(project: Project) {
        val auth = token ?: return
        launchRequest {
            val updated = if (project.saved) api.unsave(serverUrl, auth, project.id) else api.save(serverUrl, auth, project.id)
            adopt(updated)
            notify(if (updated.saved) "Project saved." else "Removed from saved.")
        }
    }

    fun applyTo(id: String) {
        val auth = token ?: return
        launchRequest {
            adopt(api.apply(serverUrl, auth, id))
            notify("Application sent.")
        }
    }

    fun archive(id: String) {
        val auth = token ?: return
        launchRequest {
            adopt(api.archive(serverUrl, auth, id))
            notify("Project archived.")
        }
    }

    fun showBucket(next: ProjectBucket) {
        bucket = next
        refreshMine()
    }

    fun refreshMine() {
        val auth = token ?: return
        launchRequest {
            myProjects = api.myProjects(serverUrl, auth, bucket)
        }
    }

    fun refreshThreads() {
        val auth = token ?: return
        launchRequest {
            threads = api.threads(serverUrl, auth)
        }
    }

    fun openThread(id: String) {
        activeThread = threads.firstOrNull { it.id == id }
        messages = emptyList()
        push(Overlay.Thread(id))
        val auth = token ?: return
        launchRequest {
            val detail = api.thread(serverUrl, auth, id)
            activeThread = detail.thread
            messages = detail.messages
        }
    }

    fun sendMessage(body: String) {
        val overlay = stack.lastOrNull() as? Overlay.Thread ?: return
        val auth = token ?: return
        launchRequest {
            val detail = api.reply(serverUrl, auth, overlay.id, body)
            activeThread = detail.thread
            messages = detail.messages
            threads = api.threads(serverUrl, auth)
        }
    }

    fun refreshProfile() {
        val auth = token ?: return
        launchRequest {
            profile = api.profile(serverUrl, auth)
            fullName = profile?.fullName ?: fullName
            session.put("name", fullName)
            loadIndustries()
        }
    }

    fun saveProfile(updated: Profile, pop: Boolean) {
        val auth = token ?: return
        launchRequest {
            profile = api.updateProfile(serverUrl, auth, updated)
            fullName = profile?.fullName ?: fullName
            session.put("name", fullName)
            if (pop) pop()
            notify("Profile saved.")
        }
    }

    private suspend fun loadIndustries() {
        industries = runCatching { api.industries(serverUrl) }.getOrDefault(industries)
    }

    private fun adopt(updated: Project) {
        if (projectDetail?.id == updated.id) projectDetail = updated
        projects = projects.map { if (it.id == updated.id) updated else it }
        myProjects = myProjects.map { if (it.id == updated.id) updated else it }
    }

    private fun persist(result: AuthResponse) {
        token = result.token
        fullName = result.fullName
        session.put("token", result.token)
        session.put("name", result.fullName)
        session.put("server", serverUrl)
    }

    private fun notify(text: String) {
        notice = Notice(++noticeId, text)
    }

    private fun launchRequest(block: suspend () -> Unit) = launch {
        busy = true
        try {
            block()
        } catch (error: Throwable) {
            notify(error.friendly(serverUrl))
        } finally {
            busy = false
        }
    }
}

data class Notice(val id: Int, val text: String)
