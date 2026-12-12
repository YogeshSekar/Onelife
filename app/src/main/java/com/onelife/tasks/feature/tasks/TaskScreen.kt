package com.onelife.tasks.feature.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@Composable
fun TaskScreen(model: TasksViewModel) {
    val uiState by model.uiState.collectAsStateWithLifecycle()
    val tasks = (uiState as? TasksUiState.Ready)?.tasks.orEmpty()
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Task?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Task?>(null) }
    val remaining = tasks.count { !it.done }

    Scaffold(
        floatingActionButton = {
            if (uiState is TasksUiState.Ready) {
                ExtendedFloatingActionButton(onClick = { editing = null; showEditor = true }) { Text("Add task") }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(28.dp))
            Text("one life", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text("Make room for what matters.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(28.dp))
            if (uiState is TasksUiState.Ready) {
                Text("$remaining remaining · ${tasks.count { it.done }} completed", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            if (uiState is TasksUiState.Loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (uiState is TasksUiState.Error) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text((uiState as TasksUiState.Error).message)
                    TextButton(onClick = model::retry) { Text("Retry") }
                }
            } else if (tasks.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("A fresh start. Add your first task.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(tasks.sortedBy { it.done }, key = { it.id }) { task ->
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = task.done, onCheckedChange = { checked -> scope.launch { model.setDone(task.id, checked) } })
                                Column(Modifier.weight(1f).clickable { editing = task; showEditor = true }.padding(start = 8.dp)) {
                                    Text(task.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if (task.notes.isNotBlank()) Text(task.notes, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(onClick = { editing = task; showEditor = true }) { Text("Edit") }
                                TextButton(onClick = { deleting = task }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        TaskEditorDialog(
            original = editing,
            onDismiss = { showEditor = false },
            onSave = { task -> scope.launch { model.save(task) }; showEditor = false }
        )
    }
    deleting?.let { task ->
        DeleteTaskDialog(
            task = task,
            onDismiss = { deleting = null },
            onDelete = { scope.launch { model.delete(task.id) }; deleting = null }
        )
    }
}
