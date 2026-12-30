package com.ryko.otakupagestudio.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
fun StudioHomeScreen(title:String,section:String,onOpenProject:(String)->Unit){
 val context=LocalContext.current
 val repo=remember(context){ProjectRepository(StudioDatabase.get(context).projectDao())}
 val vm:StudioViewModel=viewModel(key="studio-projects",factory=StudioViewModel.Factory(repo))
 val all by vm.projects.collectAsStateWithLifecycle()
 val projects=all.filter{it.projectType==section}
 var create by remember{mutableStateOf(false)};var edit by remember{mutableStateOf<ProjectEntity?>(null)};var delete by remember{mutableStateOf<ProjectEntity?>(null)};var name by remember{mutableStateOf("")}
 LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  item{Column{Text("OTAKU PAGE STUDIO",color=MaterialTheme.colorScheme.primary);Text(title,style=MaterialTheme.typography.headlineLarge);Text("Create and manage editorial projects.")}}
  if(section in listOf("daily","weekly","cover")){item{Button(onClick={name="";create=true}){Icon(Icons.Default.Add,null);Text(" New project")}}
   if(projects.isEmpty())item{Card{Text("No projects yet. Create your first project.",Modifier.padding(20.dp))}}
   items(projects,key={it.id}){p->Card(Modifier.fillMaxWidth(),onClick={onOpenProject(p.id)}){Column(Modifier.padding(16.dp)){Text(p.name,style=MaterialTheme.typography.titleMedium);Text("Updated "+DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(Date(p.updatedAt)));Text("Open editor",color=MaterialTheme.colorScheme.primary);Row{IconButton(onClick={edit=p;name=p.name}){Icon(Icons.Default.Edit,"Rename")};IconButton(onClick={vm.duplicateProject(p)}){Icon(Icons.Default.ContentCopy,"Duplicate")};IconButton(onClick={delete=p}){Icon(Icons.Default.DeleteOutline,"Delete")}}}}}
  }else item{Card{Text("Dedicated native workflow planned for this section.",Modifier.padding(20.dp))}}
 }
 if(create)AlertDialog(onDismissRequest={create=false},title={Text("Create project")},text={OutlinedTextField(value=name,onValueChange={name=it},label={Text("Project name")})},confirmButton={TextButton(onClick={vm.createProject(name,section);create=false},enabled=name.isNotBlank()){Text("Create")}},dismissButton={TextButton(onClick={create=false}){Text("Cancel")}})
 edit?.let{p->AlertDialog(onDismissRequest={edit=null},title={Text("Rename project")},text={OutlinedTextField(value=name,onValueChange={name=it})},confirmButton={TextButton(onClick={vm.renameProject(p,name);edit=null},enabled=name.isNotBlank()){Text("Save")}},dismissButton={TextButton(onClick={edit=null}){Text("Cancel")}})}
 delete?.let{p->AlertDialog(onDismissRequest={delete=null},title={Text("Delete project?")},text={Text("Delete project and its pages?")},confirmButton={TextButton(onClick={vm.deleteProject(p);delete=null}){Text("Delete")}},dismissButton={TextButton(onClick={delete=null}){Text("Cancel")}})}
}
