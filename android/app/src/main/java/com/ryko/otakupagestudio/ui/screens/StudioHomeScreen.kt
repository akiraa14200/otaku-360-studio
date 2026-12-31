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
 val repository=remember(context){ProjectRepository(StudioDatabase.get(context).projectDao())}
 val vm:StudioViewModel=viewModel(key="studio-projects",factory=StudioViewModel.Factory(repository))
 val all by vm.projects.collectAsStateWithLifecycle()
 val projects=all.filter{it.projectType==section}
 var create by remember{mutableStateOf(false)}
 var editing by remember{mutableStateOf<ProjectEntity?>(null)}
 var deleting by remember{mutableStateOf<ProjectEntity?>(null)}
 var name by remember{mutableStateOf("")}
 LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  item{Column{Text("OTAKU PAGE STUDIO",color=MaterialTheme.colorScheme.primary);Text(title,style=MaterialTheme.typography.headlineLarge);Text("Create and manage editorial projects.",color=MaterialTheme.colorScheme.onSurfaceVariant)}}
  if(section in listOf("daily","weekly","cover")){
   item{Button(onClick={name="";create=true}){Icon(Icons.Default.Add,null);Text(" New project")}}
   if(projects.isEmpty())item{Card(Modifier.fillMaxWidth()){Column(Modifier.padding(20.dp)){Text("No projects yet");OutlinedButton(onClick={name="";create=true}){Text("Create project")}}}}
   else items(projects,key={it.id}){p->Card(onClick={ { onOpenProject(p.id) } }, modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(p.name,style=MaterialTheme.typography.titleMedium);Text("Updated "+DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(Date(p.updatedAt)));Button(onClick={onOpenProject(p.id)},modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.Edit,null);Text(" Open in editor")};Row{IconButton(onClick={editing=p;name=p.name}){Icon(Icons.Default.Edit,"Rename")};IconButton(onClick={vm.duplicateProject(p)}){Icon(Icons.Default.ContentCopy,"Duplicate")};IconButton(onClick={deleting=p}){Icon(Icons.Default.DeleteOutline,"Delete")}}}}}
  }else item{Card{Text("Dedicated native workflow planned for this section.",Modifier.padding(20.dp))}}
 }
 if(create)AlertDialog(onDismissRequest={create=false},title={Text("Create project")},text={OutlinedTextField(value=name,onValueChange={name=it},label={Text("Project name")})},confirmButton={TextButton(onClick={vm.createProject(name,section);create=false},enabled=name.isNotBlank()){Text("Create")}},dismissButton={TextButton(onClick={create=false}){Text("Cancel")}})
 editing?.let{p->AlertDialog(onDismissRequest={editing=null},title={Text("Rename project")},text={OutlinedTextField(value=name,onValueChange={name=it})},confirmButton={TextButton(onClick={vm.renameProject(p,name);editing=null},enabled=name.isNotBlank()){Text("Save")}},dismissButton={TextButton(onClick={editing=null}){Text("Cancel")}})}
 deleting?.let{p->AlertDialog(onDismissRequest={deleting=null},title={Text("Delete project?")},text={Text("Delete project and its pages?")},confirmButton={TextButton(onClick={vm.deleteProject(p);deleting=null}){Text("Delete")}},dismissButton={TextButton(onClick={deleting=null}){Text("Cancel")}})}
}
