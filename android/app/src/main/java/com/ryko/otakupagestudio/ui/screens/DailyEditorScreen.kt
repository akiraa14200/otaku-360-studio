package com.ryko.otakupagestudio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ryko.otakupagestudio.data.LayerEntity
import com.ryko.otakupagestudio.data.PageEntity
import com.ryko.otakupagestudio.data.StudioDatabase
import kotlinx.coroutines.launch
import java.util.UUID

private val presets=listOf("Breaking","Minimal","Editorial","Darkroom","Pastel","Manga Focus","Anime Update","Spotlight","Timeline","Poster","Typography","Archive")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyEditorScreen(projectId:String,onBack:()->Unit){
 val context= LocalContext.current
 val dao= remember(context){StudioDatabase.get(context).projectDao()}
 val scope= rememberCoroutineScope()
 val pages by dao.observePages(projectId).collectAsState(initial= emptyList())
 var pageId by remember{mutableStateOf<String?>(null)}
 var preset by remember{mutableStateOf("Editorial")}
 var presetOpen by remember{mutableStateOf(false)}
 var ratioOpen by remember{mutableStateOf(false)}
 var textOpen by remember{mutableStateOf(false)}
 var headline by remember{mutableStateOf("Your headline here")}
 LaunchedEffect(pages){if(pageId==null||pages.none{it.id==pageId})pageId=pages.firstOrNull()?.id}
 val page=pages.firstOrNull{it.id==pageId}
 val layers by if(page!=null) dao.observeLayers(page.id).collectAsState(initial=emptyList()) else remember{mutableStateOf(emptyList())}
 Scaffold(topBar={TopAppBar(title={Text("Daily editor")},navigationIcon={TextButton(onClick=onBack){Text("Back")}})}){pad->
  LazyColumn(Modifier.fillMaxSize().padding(pad).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onClick={presetOpen=true},modifier=Modifier.weight(1f)){Text("Preset: "+preset)};OutlinedButton(onClick={ratioOpen=true},modifier=Modifier.weight(1f)){Text("Page ratio")}}}
   item{Card(Modifier.fillMaxWidth()){Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){Text("CANVAS PREVIEW");Box(Modifier.padding(8.dp).width(220.dp).height(280.dp).background(Color(0xFF17191D)).padding(16.dp)){Column{Text(preset.uppercase(),color=Color(0xFFE5B66D));Text(layers.firstOrNull{it.layerType=="text"}?.payload?:"YOUR STORY STARTS HERE",color=Color.White,style=MaterialTheme.typography.headlineSmall)}};Text((page?.width?:1080).toString()+" × "+(page?.height?:1350)+" px")}}
   item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={textOpen=true},modifier=Modifier.weight(1f)){Text("Add text")};Button(onClick={scope.launch { val pos=(pages.maxOfOrNull{it.position}?:-1)+1;val p=PageEntity(UUID.randomUUID().toString(),projectId,"Page "+(pos+1),page?.width?:1080,page?.height?:1350,pos);dao.upsertPage(p);pageId=p.id }},modifier=Modifier.weight(1f)){Text("Add page")}}}
   item{Text("Pages",style=MaterialTheme.typography.titleMedium)}
   item{Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){pages.forEach{p->if(p.id==pageId)Button(onClick={pageId=p.id}){Text((p.position+1).toString())}else OutlinedButton(onClick={pageId=p.id}){Text((p.position+1).toString())}}}}
   item{Text("Layers",style=MaterialTheme.typography.titleMedium)}
   if(layers.isEmpty())item{Text("No layers yet. Add text to begin.")}
   items(layers,key={it.id}){layer->Card{Row(Modifier.fillMaxWidth().padding(10.dp),verticalAlignment=Alignment.CenterVertically){Text(layer.name,Modifier.weight(1f));TextButton(onClick={scope.launch{dao.deleteLayer(layer.id)}}){Text("Delete")}}}}
  }
 }
 if(presetOpen)AlertDialog(onDismissRequest={presetOpen=false},title={Text("Daily presets")},text={LazyColumn{items(presets){name->TextButton(onClick={preset=name;presetOpen=false}){Text(name)}}}},confirmButton={TextButton(onClick={presetOpen=false}){Text("Close")}})
 if(ratioOpen)AlertDialog(onDismissRequest={ratioOpen=false},title={Text("Page ratio")},text={Column{listOf("3:4" to (1080 to 1440),"4:5" to (1080 to 1350),"1:1" to (1080 to 1080),"9:16" to (1080 to 1920),"16:9" to (1920 to 1080)).forEach{(label,size)->TextButton(onClick={scope.launch{page?.let{dao.upsertPage(it.copy(width=size.first,height=size.second))}};ratioOpen=false}){Text(label+" · "+size.first+" × "+size.second)}}}},confirmButton={TextButton(onClick={ratioOpen=false}){Text("Close")}})
 if(textOpen)AlertDialog(onDismissRequest={textOpen=false},title={Text("Add text layer")},text={OutlinedTextField(value=headline,onValueChange={headline=it},label={Text("Text")})},confirmButton={Button(onClick={scope.launch{page?.let{dao.upsertLayer(LayerEntity(UUID.randomUUID().toString(),it.id,"text","Text layer "+(layers.size+1),headline,layers.size))}};textOpen=false}){Text("Add")}},dismissButton={TextButton(onClick={textOpen=false}){Text("Cancel")}})
}
