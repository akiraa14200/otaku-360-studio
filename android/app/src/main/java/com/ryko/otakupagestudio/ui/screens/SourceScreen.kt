package com.ryko.otakupagestudio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.ryko.otakupagestudio.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private data class NewsStory(val id:String,val title:String,val summary:String,val image:String,val link:String,val source:String,val category:String,val date:String)
private suspend fun requestJson(url:String,method:String="GET",body:String?=null):JSONObject=withContext(Dispatchers.IO){
 val c=URL(url).openConnection() as HttpURLConnection
 c.requestMethod=method;c.connectTimeout=12000;c.readTimeout=18000;c.setRequestProperty("Accept","application/json")
 if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write(body.toByteArray())}}
 val stream=if(c.responseCode in 200..299)c.inputStream else c.errorStream
 val raw=stream.bufferedReader().use{it.readText()};c.disconnect()
 if(raw.isBlank())JSONObject() else JSONObject(raw)
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceScreen(onOpenEditor:(String)->Unit){
 val context= LocalContext.current
 val dao= remember(context){StudioDatabase.get(context).projectDao()}
 val scope= rememberCoroutineScope()
 var stories by remember{mutableStateOf(emptyList<NewsStory>())}
 var providers by remember{mutableStateOf(emptyList<String>())}
 var loading by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf("")}
 var category by remember{mutableStateOf("All")}
 var query by remember{mutableStateOf("")}
 var selected by remember{mutableStateOf<NewsStory?>(null)}
 var rewritten by remember{mutableStateOf<JSONObject?>(null)}
 var rewriting by remember{mutableStateOf(false)}
 var importHeading by remember{mutableStateOf(true)}
 var importSubheading by remember{mutableStateOf(true)}
 var importBody by remember{mutableStateOf(true)}
 var importImage by remember{mutableStateOf(true)}
 var importSource by remember{mutableStateOf(true)}
 var destination by remember{mutableStateOf("Daily")}
 var customHeadline by remember{mutableStateOf("")}
 fun refresh(){scope.launch{loading=true;error="";try{val data=requestJson("https://otaku-360-studio.vercel.app/api/source/news");val arr=data.optJSONArray("items")?:JSONArray();val parsed=(0 until arr.length()).mapNotNull{i->arr.optJSONObject(i)?.let{o->NewsStory(o.optString("id"),o.optString("title"),o.optString("summary"),o.optString("image"),o.optString("link"),o.optString("source"),o.optString("category"),o.optString("date"))}};stories=parsed;val unresolved=parsed.filter{it.image.isBlank()&&it.link.startsWith("http")}.take(45);coroutineScope{unresolved.map{story->async(Dispatchers.IO){try{val encoded=java.net.URLEncoder.encode(story.link,"UTF-8");val image=requestJson("https://otaku-360-studio.vercel.app/api/source/image?url="+encoded).optString("image");story.id to image}catch(_:Exception){story.id to ""}}}.forEach{task->val(id,image)=task.await();if(image.isNotBlank())stories=stories.map{if(it.id==id)it.copy(image=image)else it}}};val p=data.optJSONArray("providers")?:JSONArray();providers=(0 until p.length()).mapNotNull{i->p.optJSONObject(i)?.let{o->"${o.optString("name")}: ${if(o.optBoolean("ok"))"online" else "unavailable"}"}}}catch(e:Exception){error=e.message?: "Could not load SOURCE";}finally{loading=false}}}
 LaunchedEffect(Unit){refresh()}
 val visible=stories.filter{(category=="All"||it.category.equals(category,true)|| (category=="Manhwa"&&it.category.equals("manga",true)))&&(query.isBlank()||it.title.contains(query,true)||it.summary.contains(query,true)||it.source.contains(query,true))}
 Scaffold(topBar={TopAppBar(title={Column{Text("SOURCE",fontWeight=FontWeight.Bold);Text("Anime · Manga · Manhwa newsroom",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}},actions={IconButton(onClick={refresh()}){Icon(Icons.Default.Refresh,"Refresh")}})}){padding->
 Column(Modifier.fillMaxSize().padding(padding)){
  OutlinedTextField(query,{query=it},Modifier.fillMaxWidth().padding(horizontal=16.dp, vertical=8.dp),placeholder={Text("Search stories, series or publisher")},leadingIcon={Icon(Icons.Default.Search,null)},singleLine=true)
  Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("All","Anime","Manga","Manhwa").forEach{FilterChip(selected=category==it,onClick={category=it},label={Text(it)})}}
  if(providers.isNotEmpty())Text("PROVIDERS  ·  "+providers.joinToString("   "),Modifier.padding(horizontal=16.dp,vertical=8.dp),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=2)
  when{loading&&stories.isEmpty()->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()};error.isNotEmpty()&&stories.isEmpty()->Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){Text("SOURCE could not connect");Text(error,style=MaterialTheme.typography.bodySmall);Button(onClick={refresh()}){Text("Retry")}};else->LazyColumn(contentPadding=PaddingValues(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){items(visible,key={it.id}){story->Card(onClick={selected=story;rewritten=null;customHeadline=story.title},modifier=Modifier.fillMaxWidth()){Row(Modifier.padding(10.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){if(story.image.isNotBlank())StudioNetworkImage(url=story.image,contentDescription=story.title,modifier=Modifier.size(104.dp,118.dp).clip(RoundedCornerShape(8.dp)),contentScale=androidx.compose.ui.layout.ContentScale.Crop)else Box(Modifier.size(104.dp,118.dp).background(MaterialTheme.colorScheme.surfaceVariant),contentAlignment=Alignment.Center){Icon(Icons.Default.Newspaper,null)};Column(Modifier.weight(1f)){Text(story.source.uppercase(),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary);Text(story.title,fontWeight=FontWeight.Bold,maxLines=3);Spacer(Modifier.height(5.dp));Text(story.summary,maxLines=3,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.height(6.dp));Text(story.date.take(10),style=MaterialTheme.typography.labelSmall)}}}}}
  }
 }
 }
 if(selected!=null){val story=selected!!;AlertDialog(onDismissRequest={selected=null},title={Text("Prepare for editor")},text={Column(Modifier.fillMaxWidth().heightIn(max=560.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(story.source+" · "+story.category,style=MaterialTheme.typography.labelSmall);Text(story.title,fontWeight=FontWeight.Bold);Text(story.summary,style=MaterialTheme.typography.bodySmall);OutlinedTextField(customHeadline,{customHeadline=it},label={Text("Editable headline")},modifier=Modifier.fillMaxWidth());Row(verticalAlignment=Alignment.CenterVertically){Text("Editorial rewrite",Modifier.weight(1f),fontWeight=FontWeight.SemiBold);TextButton(enabled=!rewriting,onClick={scope.launch{rewriting=true;try{val body=JSONObject().put("title",story.title).put("summary",story.summary).put("source",story.source).put("url",story.link);rewritten=requestJson("https://otaku-360-studio.vercel.app/api/source/rewrite","POST",body.toString());customHeadline=rewritten?.optString("headline",story.title)?:story.title}catch(e:Exception){error="Rewrite unavailable: ${e.message}"}finally{rewriting=false}}}){if(rewriting)CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp)else Text("Smart rewrite")}}
 rewritten?.let{Text("HIGHLIGHT  ·  "+it.optString("highlight"),style=MaterialTheme.typography.bodySmall);Text(it.optString("summary"),style=MaterialTheme.typography.bodySmall);Text(it.optString("factNotes"),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
 Text("IMPORT FIELDS",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
 Row(verticalAlignment=Alignment.CenterVertically){Checkbox(importHeading,{importHeading=it});Text("Heading",Modifier.weight(1f));Checkbox(importSubheading,{importSubheading=it});Text("Subheading")}
 Row(verticalAlignment=Alignment.CenterVertically){Checkbox(importBody,{importBody=it});Text("Body",Modifier.weight(1f));Checkbox(importImage,{importImage=it});Text("Image")}
 Row(verticalAlignment=Alignment.CenterVertically){Checkbox(importSource,{importSource=it});Text("Source + date")}
 Text("DESTINATION",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("Daily","Weekly","Cover").forEach{FilterChip(selected=destination==it,onClick={destination=it},label={Text(it)})}}
 Text("Imported content becomes separate editable layers. Source stories remain unchanged.",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
 }},confirmButton={Button(onClick={scope.launch{val headline=customHeadline.ifBlank{story.title};val rewrite=rewritten;val name=story.title.take(38);val projectId=UUID.randomUUID().toString();val pageId=UUID.randomUUID().toString();dao.upsertProject(ProjectEntity(projectId,name,destination.lowercase(),System.currentTimeMillis(),System.currentTimeMillis()));dao.upsertPage(PageEntity(pageId,projectId,"Page 1",1080,1350,0));var pos=0;dao.upsertLayer(LayerEntity("background-$pageId",pageId,"background","Background","0", -1));suspend fun add(label:String,value:String,size:Float,y:Float,color:Long=0xFFFFFFFF){if(value.isNotBlank())dao.upsertLayer(LayerEntity(UUID.randomUUID().toString(),pageId,"text",label,JSONObject().put("x",.07).put("y",y).put("scale",1).put("rotation",0).put("value",value).put("fontSize",size).put("fontWeight",800).put("fontFamily","sans").put("textColor",color).toString(),pos++))}
 if(importHeading)add("Headline",headline,34f,.27f)
 if(importSubheading)add("Subheading",rewrite?.optString("highlight")?.takeIf{it.isNotBlank()}?:story.summary.take(115),18f,.53f,0xFFFFD166)
 if(importBody)add("Body",rewrite?.optString("body")?.takeIf{it.isNotBlank()}?:story.summary,15f,.66f)
 if(importSource)add("Source",story.source+" · "+story.date.take(10),10f,.9f,0xFFFFD166)
 if(importImage&&story.image.isNotBlank())dao.upsertLayer(LayerEntity(UUID.randomUUID().toString(),pageId,"image","Article image",JSONObject().put("x",.08).put("y",.05).put("scale",1).put("rotation",0).put("value",story.image).put("fontSize",32).put("textColor",0xFFFFFFFF).toString(),-1))
 onOpenEditor(projectId);selected=null}}){Text("Create editable page")}},dismissButton={TextButton(onClick={selected=null}){Text("Cancel")}})}
}
