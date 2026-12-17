package com.ideacatcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MyProjectsScreen(model: AppModel) {
    Column(Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = model.bucket.ordinal,
            edgePadding = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            ProjectBucket.entries.forEach { bucket ->
                Tab(
                    selected = model.bucket == bucket,
                    onClick = { model.showBucket(bucket) },
                    text = { Text(bucket.label) },
                )
            }
        }
        if (model.myProjects.isEmpty() && !model.busy) {
            EmptyState(
                title = model.bucket.emptyTitle,
                body = model.bucket.emptyBody,
                action = "Find project",
                onAction = { model.selectTab(MainTab.Search) },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(model.myProjects, key = { it.id }) { project ->
                    ProjectCard(project) { model.openProject(project.id) }
                }
            }
        }
    }
}
