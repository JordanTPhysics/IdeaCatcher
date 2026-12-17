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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

@Composable
fun SearchScreen(model: AppModel) {
    var text by remember(model.filters.query) { mutableStateOf(model.filters.query) }
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Search projects") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { model.search(text) }),
            )
            IconButton(onClick = { model.push(Overlay.Filters) }) {
                Icon(Icons.Filled.Tune, contentDescription = "Filters")
            }
        }
        val countLabel = if (model.filters.activeCount == 0) {
            "${model.projects.size} projects"
        } else {
            "${model.projects.size} projects · ${model.filters.activeCount} filters"
        }
        Text(
            countLabel,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (model.projects.isEmpty() && !model.busy) {
            EmptyState(
                title = "No projects match",
                body = "Clear a filter or try another word.",
                action = "Clear filters",
                onAction = {
                    model.clearFilters()
                    model.refreshProjects()
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(model.projects, key = { it.id }) { project ->
                    ProjectCard(project) { model.openProject(project.id) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterScreen(model: AppModel) {
    var draft by remember { mutableStateOf(model.filters) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Who posted it", fontWeight = FontWeight.SemiBold)
        CheckRow("Businesses and their niches", draft.businesses) { draft = draft.copy(businesses = it) }
        CheckRow("Private individual", draft.privateIndividuals) { draft = draft.copy(privateIndividuals = it) }
        Text("Niche", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            model.industries.forEach { niche ->
                FilterChip(
                    selected = niche in draft.niches,
                    onClick = {
                        draft = draft.copy(
                            niches = if (niche in draft.niches) draft.niches - niche else draft.niches + niche,
                        )
                    },
                    label = { Text(niche) },
                )
            }
        }
        Text("Date posted", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        Catalog.postedOptions.forEach { (days, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = draft.postedWithinDays == days, onClick = { draft = draft.copy(postedWithinDays = days) })
                Text(label)
            }
        }
        Text("Where", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        CheckRow("Remote", draft.remote) { draft = draft.copy(remote = it) }
        CheckRow("In person", draft.inPerson) { draft = draft.copy(inPerson = it) }
        OutlinedTextField(
            value = draft.country,
            onValueChange = { draft = draft.copy(country = it) },
            label = { Text("Country") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Text("Salary range", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Catalog.payTypes.forEach { pay ->
                FilterChip(
                    selected = pay in draft.payTypes,
                    onClick = {
                        draft = draft.copy(payTypes = if (pay in draft.payTypes) draft.payTypes - pay else draft.payTypes + pay)
                    },
                    label = { Text(pay) },
                )
            }
        }
        Text("Employment type", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Catalog.employmentTypes.forEach { type ->
                FilterChip(
                    selected = type in draft.employmentTypes,
                    onClick = {
                        draft = draft.copy(
                            employmentTypes = if (type in draft.employmentTypes) draft.employmentTypes - type else draft.employmentTypes + type,
                        )
                    },
                    label = { Text(type) },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = {
                draft = SearchFilters(query = draft.query)
            }) { Text("Clear all") }
            TextButton(onClick = { model.applyFilters(draft) }) { Text("Apply filters") }
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Text(label)
    }
}

@Composable
fun ProjectScreen(model: AppModel, id: String) {
    val project = model.projectDetail?.takeIf { it.id == id }
    if (project == null) {
        EmptyState(title = "Loading project", body = "Fetching the listing.")
        return
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(project.niche, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        Text(project.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("${project.posterName} · ${project.posterType}")
        Text(project.place())
        Text("${project.payLabel} · ${project.employmentType}", fontWeight = FontWeight.Medium)
        Text("Posted ${formatWhen(project.postedAt)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        statusLabel(project.applicationStatus)?.let {
            Text(it, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
        Text(project.description)
        WideButton(
            text = if (project.applicationStatus == "APPLIED" || project.applicationStatus == "IN_PROGRESS") "Applied" else "Apply",
            enabled = !model.busy && project.applicationStatus != "APPLIED" && project.applicationStatus != "IN_PROGRESS",
        ) { model.applyTo(project.id) }
        WideOutlined(
            text = if (project.saved) "Saved" else "Save",
            enabled = !model.busy,
        ) { model.toggleSave(project) }
        if (project.applicationStatus != null && project.applicationStatus != "ARCHIVED") {
            TextButton(onClick = { model.archive(project.id) }, enabled = !model.busy) {
                Text("Archive")
            }
        }
    }
}
