package com.ideacatcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

@Composable
fun App() {
    val model = remember { AppModel() }
    IdeaTheme {
        if (model.token.isNullOrBlank()) {
            AuthScreen(model)
        } else {
            MainScreen(model)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreen(model: AppModel) {
    val overlay = model.stack.lastOrNull()
    val snackbar = remember { SnackbarHostState() }
    val notice = model.notice
    LaunchedEffect(notice?.id) {
        notice?.let { snackbar.showSnackbar(it.text) }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (overlay != null || model.tab != MainTab.Home) {
                TopAppBar(
                    title = {
                        Text(if (overlay != null) overlayTitle(overlay) else model.tab.label)
                    },
                    navigationIcon = {
                        if (overlay != null) {
                            IconButton(onClick = model::pop) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                )
            }
        },
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TabItem(MainTab.Home, Icons.Filled.Home, model)
                TabItem(MainTab.Search, Icons.Filled.Search, model)
                TabItem(MainTab.MyProjects, Icons.Filled.Work, model)
                TabItem(MainTab.Messages, Icons.Filled.Email, model)
                TabItem(MainTab.Profile, Icons.Filled.Person, model)
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (model.busy) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (overlay) {
                    null -> when (model.tab) {
                        MainTab.Home -> HomeScreen(model)
                        MainTab.Search -> SearchScreen(model)
                        MainTab.MyProjects -> MyProjectsScreen(model)
                        MainTab.Messages -> MessagesScreen(model)
                        MainTab.Profile -> ProfileScreen(model)
                    }
                    Overlay.Filters -> FilterScreen(model)
                    is Overlay.Project -> ProjectScreen(model, overlay.id)
                    is Overlay.Thread -> ThreadScreen(model, overlay.id)
                    Overlay.Preview -> PreviewScreen(model)
                    Overlay.Contact -> ContactScreen(model)
                    Overlay.ExperienceList -> ExperienceListScreen(model)
                    is Overlay.ExperienceEditor -> ExperienceEditorScreen(model, overlay.id)
                    Overlay.EducationList -> EducationListScreen(model)
                    is Overlay.EducationEditor -> EducationEditorScreen(model, overlay.id)
                    Overlay.Skills -> TagScreen(model, "Add a skill", model.profile?.skills.orEmpty()) { values ->
                        model.profile?.let { model.saveProfile(it.copy(skills = values), pop = true) }
                    }
                    Overlay.Interests -> TagScreen(model, "Add a special interest", model.profile?.specialInterests.orEmpty()) { values ->
                        model.profile?.let { model.saveProfile(it.copy(specialInterests = values), pop = true) }
                    }
                    Overlay.Hobbies -> TagScreen(model, "Add a hobby", model.profile?.hobbies.orEmpty()) { values ->
                        model.profile?.let { model.saveProfile(it.copy(hobbies = values), pop = true) }
                    }
                    Overlay.CertificateList -> CertificateListScreen(model)
                    is Overlay.CertificateEditor -> CertificateEditorScreen(model, overlay.id)
                    Overlay.Additional -> AdditionalScreen(model)
                }
            }
        }
    }
}

@Composable
private fun TabItem(tab: MainTab, icon: ImageVector, model: AppModel) {
    val selected = model.tab == tab && model.stack.isEmpty()
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier.clickable { model.selectTab(tab) }.padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = tab.label, tint = tint)
        Text(tab.label, color = tint, style = MaterialTheme.typography.labelSmall)
    }
}
