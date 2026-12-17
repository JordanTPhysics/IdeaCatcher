package com.ideacatcher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(model: AppModel) {
    val first = model.fullName.substringBefore(" ").ifBlank { "there" }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val bannerText = MaterialTheme.colorScheme.onPrimary
            Text(
                "Idea Catcher",
                color = bannerText,
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
            )
            Text("Hello, $first", color = bannerText, style = MaterialTheme.typography.titleLarge)
            Text(
                "Find a project. Be found for the right one.",
                color = bannerText.copy(alpha = 0.88f),
            )
        }
        Box(Modifier.fillMaxWidth().height(8.dp).background(Coral))
        Box(Modifier.fillMaxWidth().height(8.dp).background(Apricot))
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HubCard(Icons.Filled.Search, "Search", "Find a project by place, pay, and niche.") {
                model.selectTab(MainTab.Search)
            }
            HubCard(Icons.Filled.Work, "My Projects", "Applied, saved, in progress, and archived.") {
                model.selectTab(MainTab.MyProjects)
            }
            HubCard(Icons.Filled.Email, "Messages", "When an Idea Catcher business reaches out.") {
                model.selectTab(MainTab.Messages)
            }
            HubCard(Icons.Filled.Person, "Profile", "How businesses see you when you apply.") {
                model.selectTab(MainTab.Profile)
            }
        }
    }
}
