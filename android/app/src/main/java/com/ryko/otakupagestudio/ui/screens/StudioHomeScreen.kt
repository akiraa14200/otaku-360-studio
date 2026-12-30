package com.ryko.otakupagestudio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ryko.otakupagestudio.data.ProjectEntity
import com.ryko.otakupagestudio.data.ProjectRepository
import com.ryko.otakupagestudio.data.StudioDatabase
import java.text.DateFormat
import java.util.Date

@Composable
fun StudioHomeScreen(title: String, section: String) {
    val context = LocalContext.current
    val repository = remember(context) { ProjectRepository(StudioDatabase.get(context).projectDao()) }
    val vm: StudioViewModel = viewModel(key = "studio-projects", factory = StudioViewModel.Factory(repository))
    val allProjects by vm.projects.collectAsStateWithLifecycle()
    val projects = allProjects.filter { it.projectType == section }
    var createOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ProjectEntity?>(null) }
    var deleting by remember { mutableStateOf<ProjectEntity?>(null) }
    var name by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("OTAKU PAGE STUDIO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.headlineLarge)
                Text("Create and manage your editorial projects.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (section in listOf("daily", "weekly", "cover")) {
            item { Button(onClick = { name = ""; createOpen = true }) { Icon(Icons.Default.Add, null); Text("  New project") } }
            if (projects.isEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("No projects yet", style = MaterialTheme.typography.titleMedium)
                            Text("Create your first project to start building.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(onClick = { name = ""; createOpen = true }) { Text("Create project") }
                        }
                    }
                }
            } else {
                items(projects, key = { it.id }) { project ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(project.name, style = MaterialTheme.typography.titleMedium)
                            Text("Updated " + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(project.updatedAt)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalIconButton(onClick = { editing = project; name = project.name }) { Icon(Icons.Default.Edit, "Rename project") }
                                FilledTonalIconButton(onClick = { vm.duplicateProject(project) }) { Icon(Icons.Default.ContentCopy, "Duplicate project") }
                                FilledTonalIconButton(onClick = { deleting = project }) { Icon(Icons.Default.DeleteOutline, "Delete project") }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Text("This section will receive its dedicated native workflow and shared storage.", Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (createOpen) AlertDialog(onDismissRequest = { createOpen = false }, title = { Text("Create project") }, text = {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project name") }, singleLine = true)
    }, confirmButton = { TextButton(onClick = { vm.createProject(name, section); createOpen = false }, enabled = name.isNotBlank()) { Text("Create") } }, dismissButton = { TextButton(onClick = { createOpen = false }) { Text("Cancel") } })

    editing?.let { project ->
        AlertDialog(onDismissRequest = { editing = null }, title = { Text("Rename project") }, text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project name") }, singleLine = true)
        }, confirmButton = { TextButton(onClick = { vm.renameProject(project, name); editing = null }, enabled = name.isNotBlank()) { Text("Save") } }, dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } })
    }
    deleting?.let { project ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete project?") }, text = { Text("\"${project.name}\" and its pages will be deleted.") }, confirmButton = {
            TextButton(onClick = { vm.deleteProject(project); deleting = null }) { Text("Delete") }
        }, dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } })
    }
}
