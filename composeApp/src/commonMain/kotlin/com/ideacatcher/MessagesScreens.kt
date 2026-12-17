package com.ideacatcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun MessagesScreen(model: AppModel) {
    if (model.threads.isEmpty() && !model.busy) {
        Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                Icons.Outlined.Email,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            Text("No messages yet!", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(
                "Your messages will appear here when an Idea Catcher business reaches out to you.",
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(model.threads, key = { it.id }) { thread ->
            Card(
                onClick = { model.openThread(thread.id) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(thread.businessName, fontWeight = FontWeight.SemiBold)
                    Text(thread.projectTitle, color = MaterialTheme.colorScheme.primary)
                    Text(thread.lastMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatWhen(thread.updatedAt), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun ThreadScreen(model: AppModel, id: String) {
    val thread = model.activeThread?.takeIf { it.id == id }
    var draft by remember(id) { mutableStateOf("") }
    Column(Modifier.fillMaxSize().imePadding()) {
        if (thread != null) {
            Text(
                thread.projectTitle,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(model.messages, key = { it.id }) { message ->
                val mine = !message.fromBusiness
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (mine) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ),
                        modifier = Modifier.fillMaxWidth(0.86f),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(message.body)
                            Text(
                                formatWhen(message.sentAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Write a reply") },
            )
            TextButton(
                onClick = {
                    val text = draft.trim()
                    if (text.isNotEmpty()) {
                        model.sendMessage(text)
                        draft = ""
                    }
                },
                enabled = !model.busy && draft.isNotBlank(),
            ) {
                Text("Send")
            }
        }
    }
}
