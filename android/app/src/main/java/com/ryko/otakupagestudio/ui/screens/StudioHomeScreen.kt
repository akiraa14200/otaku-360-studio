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

@Composable
fun StudioHomeScreen(title: String, section: String) {
    val context = LocalContext.current
    val repository = remember(context) {
        ProjectRepository(StudioDatabase.get(context).projectDao())
    }
    val studioViewModel: StudioViewModel = viewModel(
        key = "studio-projects",
        factory = StudioViewModel.Factory(repository)
    )
    val allProjects by studioViewModel.projects.collectAsStateWithLifecycle()
    val projects = allProjects.filter { it.projectType == section }
    var showCreate by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var deletingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var projectName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("OTAKU PAGE STUDIO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.headlineLarge)
                Text(
                    when (section) {
                        "daily" -> "Create and manage daily editorial pages."
                        "weekly" -> "Build multi-page magazine publications."
                        "cover" -> "Design standalone magazine covers."
                        "source" -> "News provider connections will appear here."
                        "assets" -> "Your reusable image and design library."
                        else -> "Studio preferences and export defaults."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (section in listOf("daily", "weekly", "cover")) {
            item {
                Button(onClick = { projectName = ""; showCreate = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("  New project")
                }
            }
            if (projects.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("No projects yet", style = MaterialTheme.typography.titleMedium)
                            Text("Create your first project to start building this publication.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(onClick = { projectName = ""; showCreate = true }) { Text("Create project") }
                        }
                    }
                }
            } else {
                items(projects, key = { it.id }) { project ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(project.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Updated " + java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(project.updatedAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalIconButton(onClick = { editingProject = project; projectName = project.name }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Rename project")
                                }
                                FilledTonalIconButton(onClick = { studioViewModel.duplicateProject(project) }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate project")
                                }
                                FilledTonalIconButton(onClick = { deletingProject = project }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete project")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Text(
                        "This section is reserved for its dedicated native workflow. It will be connected to the same project and asset storage.",
                        Modifier.padding(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create project") },
            text = {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    label = { Text("Project name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    studioViewModel.createProject(projectName, section)
                    showCreate = false
                }, enabled = projectName.isNotBlank()) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    editingProject?.let { project ->
        AlertDialog(
            onDismissRequest = { editingProject = null },
            title = { Text("Rename project") },
            text = {
                OutlinedTextField(value = projectName, onValueChange = { projectName = it }, singleLine = true, label = { Text("Project name") })
            },
            confirmButton = {
                TextButton(onClick = {
                    studioViewModel.renameProject(project, projectName)
                    editingProject = null
                }, enabled = projectName.isNotBlank()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingProject = null }) { Text("Cancel") } }
        )
    }

    deletingProject?.let { project ->
        AlertDialog(
            onDismissRequest = { deletingProject = null },
            title = { Text("Delete project?") },
            text = { Text("“${project.name}” and its pages will be deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    studioViewModel.deleteProject(project)
                    deletingProject = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deletingProject = null }) { Text("Cancel") } }
        )
    }
}
