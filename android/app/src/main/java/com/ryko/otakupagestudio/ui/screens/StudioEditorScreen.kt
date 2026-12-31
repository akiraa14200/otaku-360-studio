package com.ryko.otakupagestudio.ui.screens

import android.net.Uri
import android.content.ContentValues
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.view.drawToBitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ryko.otakupagestudio.data.LayerEntity
import com.ryko.otakupagestudio.data.PageEntity
import com.ryko.otakupagestudio.data.StudioDatabase
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt

private data class StudioTemplate(val name:String,val category:String,val colors:List<Color>,val kicker:String,val headline:String,val footer:String,val alignment:String="left")
private val studioTemplates=listOf(
 StudioTemplate("Breaking bulletin","News",listOf(Color(0xFF111827),Color(0xFFB91C1C)),"OTAKU • BREAKING","THE NEXT BIG\nANIME UPDATE","LATEST NEWS · RYKO"),
 StudioTemplate("Clean editorial","News",listOf(Color(0xFFF4EFE6),Color(0xFFD8C9B5)),"THE ANIME JOURNAL","A NEW CHAPTER\nBEGINS TODAY","CULTURE · INDUSTRY", "left"),
 StudioTemplate("Midnight report","News",listOf(Color(0xFF080D1C),Color(0xFF263B68)),"SPECIAL REPORT","INSIDE THE\nNEW SEASON","ISSUE 01 / RYKO"),
 StudioTemplate("Sakura notes","Lifestyle",listOf(Color(0xFF54243F),Color(0xFFE7A6B9)),"SPRING EDITION","A STORY WORTH\nREMEMBERING","ANIME CULTURE"),
 StudioTemplate("Manga focus","Manga",listOf(Color(0xFF171717),Color(0xFF555555)),"MANGA SPOTLIGHT","THE ART OF\nTHE PANEL","READ · DISCOVER · REPEAT"),
 StudioTemplate("Ocean minimal","Minimal",listOf(Color(0xFF082F49),Color(0xFF0E7490)),"WEEKLY BRIEF","WHAT TO WATCH\nTHIS WEEK","THE OTAKU EDIT"),
 StudioTemplate("Violet spotlight","Feature",listOf(Color(0xFF241044),Color(0xFF8B5CF6)),"CHARACTER FILE","THE ONE WHO\nCHANGED IT ALL","FEATURED CHARACTER"),
 StudioTemplate("Warm archive","Feature",listOf(Color(0xFF3D2B24),Color(0xFFB7794B)),"FROM THE ARCHIVE","A CLASSIC THAT\nSTILL MATTERS","RETROSPECTIVE"),
 StudioTemplate("Neon signal","News",listOf(Color(0xFF09090B),Color(0xFF164E63)),"SIGNAL / 001","NEW PROJECT\nCONFIRMED","INDUSTRY WATCH"),
 StudioTemplate("Pastel pages","Manga",listOf(Color(0xFFE8DDF5),Color(0xFFB9D9D0)),"MANGA & MORE","A WORLD OF\nNEW STORIES","WEEKLY DISCOVERY"),
 StudioTemplate("Cinematic frame","Feature",listOf(Color(0xFF101010),Color(0xFF4B5563)),"COMING INTO FOCUS","THE MOMENT\nEVERYTHING CHANGED","ANIME FEATURE"),
 StudioTemplate("Typography issue","Minimal",listOf(Color(0xFFEEE8DA),Color(0xFFB5A58A)),"VOL. 01 · EDITION","OTAKU\nCULTURE","RYKO PAGE STUDIO")
)
private data class EditorLayer(val x:Float,val y:Float,val scale:Float,val text:String,val size:Float,val color:Long,val weight:Int=800,val family:String="sans",val letterSpacing:Float=0f,val lineSpacing:Float=1.08f)
private fun encodeLayer(x:Float,y:Float,scale:Float,text:String,size:Float,color:Long,weight:Int=800,family:String="sans",letterSpacing:Float=0f,lineSpacing:Float=1.08f)=JSONObject().put("x",x).put("y",y).put("scale",scale).put("rotation",0).put("value",text).put("fontSize",size).put("fontWeight",weight).put("fontFamily",family).put("letterSpacing",letterSpacing).put("lineSpacing",lineSpacing).put("textColor",color).toString()
private fun decodeLayer(raw:String):EditorLayer=try{val j=JSONObject(raw);EditorLayer(j.optDouble("x",.08).toFloat(),j.optDouble("y",.1).toFloat(),j.optDouble("scale",1.0).toFloat(),j.optString("value",raw),j.optDouble("fontSize",32.0).toFloat(),j.optLong("textColor",0xFFFFFFFF),j.optInt("fontWeight",800),j.optString("fontFamily","sans"),j.optDouble("letterSpacing",0.0).toFloat(),j.optDouble("lineSpacing",1.08).toFloat())}catch(_:Exception){EditorLayer(.08f,.1f,1f,raw,32f,0xFFFFFFFF)}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioEditorScreen(projectId:String,onBack:()->Unit){
 val context= LocalContext.current
 val hostView=LocalView.current
 var canvasBounds by remember{mutableStateOf<IntRect?>(null)}
 val dao= remember(context){StudioDatabase.get(context).projectDao()}
 val scope= rememberCoroutineScope()
 val pages by dao.observePages(projectId).collectAsState(initial=emptyList())
 var pageId by remember{mutableStateOf<String?>(null)}
 val page=pages.firstOrNull{it.id==pageId} ?: pages.firstOrNull()
 LaunchedEffect(pages){if(pageId==null&&pages.isNotEmpty())pageId=pages.first().id}
 val layers by if(page!=null) dao.observeLayers(page.id).collectAsState(initial=emptyList()) else remember{mutableStateOf(emptyList())}
 var selectedId by remember{mutableStateOf<String?>(null)}
 var dragPositions by remember{mutableStateOf(mapOf<String,Pair<Float,Float>>())}
 var panel by remember{mutableStateOf("none")}
 var showTemplates by remember{mutableStateOf(false)}
 var showText by remember{mutableStateOf(false)}
 var textValue by remember{mutableStateOf("")}
 var editingLayerId by remember{mutableStateOf<String?>(null)}
 var fontSizeValue by remember{mutableStateOf("34")}
 var colorValue by remember{mutableStateOf("#FFFFFF")}
 var fontWeightValue by remember{mutableStateOf("800")}
 var fontFamilyValue by remember{mutableStateOf("sans")}
 var letterSpacingValue by remember{mutableStateOf("0")}
 var lineSpacingValue by remember{mutableStateOf("1.08")}
 var showRatio by remember{mutableStateOf(false)}
 var showBackground by remember{mutableStateOf(false)}
 var pageTitle by remember{mutableStateOf("")}
 var projectName by remember{mutableStateOf("Studio project")}
 val selected=layers.firstOrNull{it.id==selectedId}
 val imagePicker= rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->uri?.let{u->try{context.contentResolver.takePersistableUriPermission(u,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){};scope.launch{page?.let{p->val l=LayerEntity(UUID.randomUUID().toString(),p.id,"image","Image",encodeLayer(.12f,.2f,1f,u.toString(),32f,0xFFFFFFFF),layers.size);dao.upsertLayer(l);selectedId=l.id}}}}
 LaunchedEffect(projectId){projectName=dao.getProject(projectId)?.name ?: "Studio project"}
 Scaffold(topBar={TopAppBar(title={Column{Text(projectName,maxLines=1);Text(page?.title ?: "Editor",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}},navigationIcon={IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Back")}},actions={IconButton(onClick={showTemplates=true}){Icon(Icons.Default.DashboardCustomize,"Templates")};IconButton(onClick={showBackground=true}){Icon(Icons.Default.Palette,"Background")};IconButton(onClick={panel="layers"}){Icon(Icons.Default.Layers,"Layers")};IconButton(onClick={
  try{
   val bounds=canvasBounds
   if(bounds==null){Toast.makeText(context,"Canvas is not ready",Toast.LENGTH_SHORT).show()}
   else{
    val full=hostView.drawToBitmap()
    val left=bounds.left.coerceIn(0,full.width-1);val top=bounds.top.coerceIn(0,full.height-1)
    val width=bounds.width.coerceAtMost(full.width-left);val height=bounds.height.coerceAtMost(full.height-top)
    val bitmap=android.graphics.Bitmap.createBitmap(full,left,top,width,height)
    val values=ContentValues().apply{put(MediaStore.Images.Media.DISPLAY_NAME,"OtakuStudio-${System.currentTimeMillis()}.png");put(MediaStore.Images.Media.MIME_TYPE,"image/png");if(Build.VERSION.SDK_INT>=29)put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/OTAKU PAGE STUDIO")}
    val uri=context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)
    if(uri!=null){context.contentResolver.openOutputStream(uri)?.use{bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};if(Build.VERSION.SDK_INT>=29){values.clear();values.put(MediaStore.Images.Media.IS_PENDING,0);context.contentResolver.update(uri,values,null,null)};Toast.makeText(context,"PNG exported to Pictures/OTAKU PAGE STUDIO",Toast.LENGTH_LONG).show()}else Toast.makeText(context,"Export failed",Toast.LENGTH_SHORT).show()
    bitmap.recycle();full.recycle()
   }
  }catch(e:Exception){Toast.makeText(context,"Export failed: ${e.message}",Toast.LENGTH_LONG).show()}
}){Icon(Icons.Default.FileDownload,"Export PNG")}})},bottomBar={NavigationBar{NavigationBarItem(selected=panel=="none",onClick={panel="none"},icon={Icon(Icons.Default.TouchApp,null)},label={Text("Select")});NavigationBarItem(selected=showText,onClick={textValue="";editingLayerId=null;fontSizeValue="34";colorValue="#FFFFFF";fontWeightValue="800";fontFamilyValue="sans";letterSpacingValue="0";lineSpacingValue="1.08";showText=true},icon={Icon(Icons.Default.TextFields,null)},label={Text("Text")});NavigationBarItem(selected=false,onClick={imagePicker.launch(arrayOf("image/*"))},icon={Icon(Icons.Default.Image,null)},label={Text("Image")});NavigationBarItem(selected=panel=="pages",onClick={panel="pages"},icon={Icon(Icons.Default.Description,null)},label={Text("Pages")});NavigationBarItem(selected=panel=="layers",onClick={panel="layers"},icon={Icon(Icons.Default.Layers,null)},label={Text("Layers")})}}){padding->
 Column(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.45f))){
  Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=6.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("CANVAS",style=MaterialTheme.typography.labelLarge);Text("${page?.width?:1080} × ${page?.height?:1350} px",style=MaterialTheme.typography.labelSmall);TextButton(onClick={showRatio=true}){Text("Ratio")}}
  Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal=14.dp,vertical=8.dp),contentAlignment=Alignment.Center){
   BoxWithConstraints(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){
    val w=maxWidth.coerceAtMost(420.dp)
    val h=(w*((page?.height?:1350).toFloat()/(page?.width?:1080).toFloat())).coerceAtMost(maxHeight)
    Box(Modifier.width(w).height(h).onGloballyPositioned{val p=it.positionInRoot();canvasBounds=IntRect(p.x.toInt(),p.y.toInt(),p.x.toInt()+it.size.width,p.y.toInt()+it.size.height)}.background(Brush.linearGradient(listOf(Color(0xFF111827),Color(0xFF374151))),RoundedCornerShape(5.dp))){
     val bg=layers.firstOrNull{it.layerType=="background"}?.payload?.toIntOrNull()?:0
     val palettes=listOf(listOf(Color(0xFF111827),Color(0xFF374151)),listOf(Color(0xFF4C1D3D),Color(0xFFE9A6B8)),listOf(Color(0xFF082F49),Color(0xFF0E7490)),listOf(Color(0xFFF1E8D7),Color(0xFFB9A88D)),listOf(Color(0xFF241044),Color(0xFF8B5CF6)))
     Box(Modifier.fillMaxSize().background(Brush.linearGradient(palettes[bg.coerceIn(0,palettes.lastIndex)])))
     layers.filter{it.isVisible&&it.layerType!="background"}.forEach{layer->
      val d=decodeLayer(layer.payload);val chosen=layer.id==selectedId
      val pos=dragPositions[layer.id]?: (d.x to d.y)
      Box(
       modifier = Modifier
        .offset { IntOffset((pos.first * w.toPx()).roundToInt(), (pos.second * h.toPx()).roundToInt()) }
        .clickable { selectedId = layer.id }
        .then(if (chosen) Modifier.border(1.dp, Color(0xFFFFC857), RoundedCornerShape(3.dp)) else Modifier)
        .padding(5.dp)
        .pointerInput(layer.id, d.x, d.y) {
         if (!layer.isLocked && layer.layerType != "image") {
          var startX = d.x
          var startY = d.y
          detectDragGestures(
           onDragStart = {
            startX = dragPositions[layer.id]?.first ?: d.x
            startY = dragPositions[layer.id]?.second ?: d.y
           },
           onDrag = { change, drag ->
            change.consume()
            val current = dragPositions[layer.id] ?: (startX to startY)
            val nx = (current.first + drag.x / w.toPx()).coerceIn(0f, .85f)
            val ny = (current.second + drag.y / h.toPx()).coerceIn(0f, .9f)
            dragPositions = dragPositions + (layer.id to (nx to ny))
           },
           onDragEnd = {
            val final = dragPositions[layer.id] ?: (startX to startY)
            scope.launch {
             dao.upsertLayer(layer.copy(payload = encodeLayer(final.first, final.second, d.scale, d.text, d.size, d.color, d.weight, d.family, d.letterSpacing, d.lineSpacing)))
             dragPositions = dragPositions - layer.id
            }
           },
           onDragCancel = {
            val final = dragPositions[layer.id] ?: (startX to startY)
            scope.launch {
             dao.upsertLayer(layer.copy(payload = encodeLayer(final.first, final.second, d.scale, d.text, d.size, d.color, d.weight, d.family, d.letterSpacing, d.lineSpacing)))
             dragPositions = dragPositions - layer.id
            }
           }
          )
         }
        }
      ){
       if(layer.layerType=="image")ZoomableStudioImage(url=d.text,contentDescription=layer.name,modifier=Modifier.width((w*.58f).coerceAtLeast(80.dp)).height((h*.3f).coerceAtLeast(90.dp)))
       else Text(d.text,color=Color(d.color),fontSize=(d.size*d.scale).sp,fontWeight=FontWeight(d.weight.coerceIn(100,900)),fontFamily=when(d.family){"serif"->FontFamily.Serif;"mono"->FontFamily.Monospace;"cursive"->FontFamily.Cursive;else->FontFamily.SansSerif},letterSpacing=d.letterSpacing.sp,lineHeight=(d.size*d.lineSpacing).sp,modifier=Modifier.width(w*.84f))
      }
     }
     if(layers.none{it.layerType!="background"&&it.isVisible})Text("Choose a template to start",Modifier.align(Alignment.Center),color=Color.White,fontWeight=FontWeight.Bold)
    }
   }
  }
  if(panel=="pages")Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){Text("Pages",Modifier.weight(1f),fontWeight=FontWeight.Bold);pages.forEach{p->FilterChip(selected=p.id==page?.id,onClick={pageId=p.id;selectedId=null},label={Text((p.position+1).toString())})};IconButton(onClick={scope.launch{val n=(pages.maxOfOrNull{it.position}?:-1)+1;val p=PageEntity(UUID.randomUUID().toString(),projectId,"Page ${n+1}",page?.width?:1080,page?.height?:1350,n);dao.upsertPage(p);pageId=p.id}}){Icon(Icons.Default.Add,"Add page")}}
  if(panel=="layers")Row(Modifier.fillMaxWidth().padding(10.dp),verticalAlignment=Alignment.CenterVertically){Text("Layers · ${layers.size}",Modifier.weight(1f),fontWeight=FontWeight.Bold);layers.filter{it.layerType!="background"}.forEach{l->AssistChip(onClick={selectedId=l.id},label={Text(l.name.take(12))})}}
  selected?.let { active ->
    Row(Modifier.fillMaxWidth().padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically) {
     Text(active.name,Modifier.weight(1f),maxLines=1)
     if(active.layerType=="text") TextButton(onClick={val d=decodeLayer(active.payload);editingLayerId=active.id;textValue=d.text;fontSizeValue=d.size.toString();colorValue="#"+java.lang.Long.toHexString(d.color).takeLast(6).uppercase();showText=true}){Text("Edit text")}
     TextButton(onClick={scope.launch { dao.upsertLayer(active.copy(isLocked=!active.isLocked)) }}) { Text(if(active.isLocked) "Unlock" else "Lock") }
     TextButton(onClick={scope.launch { dao.deleteLayer(active.id); selectedId=null }}) { Text("Delete") }
     TextButton(onClick={selectedId=null}) { Text("Done") }
    }
   }
  }
 }
 if(showTemplates) {
  AlertDialog(onDismissRequest={showTemplates=false},title={Text("Choose a layout")},
   text={
    Column {
     Text("12 editable editorial starting points",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
     LazyVerticalGrid(columns=GridCells.Fixed(2),modifier=Modifier.heightIn(max=470.dp),verticalArrangement=Arrangement.spacedBy(8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      items(studioTemplates) { template ->
       Card(onClick={
        scope.launch {
         val currentPage=page
         if(currentPage!=null) {
          dao.getLayersOnce(currentPage.id).forEach { dao.deleteLayer(it.id) }
          val templateIndex=studioTemplates.indexOf(template)
          dao.upsertLayer(LayerEntity("background-"+currentPage.id,currentPage.id,"background","Background",(templateIndex%5).toString(),-1))
          val first=template.colors.first()
          val light=first.red+first.green+first.blue>1.7f
          val foreground=if(light) 0xFF171717 else 0xFFFFFFFF
          val specs=listOf(Triple(.07f,.08f,template.kicker),Triple(.07f,.32f,template.headline),Triple(.07f,.84f,template.footer))
          specs.forEachIndexed { index,spec ->
           val size=when(index) { 0->11f; 1->if(template.headline.length>22)29f else 36f; else->10f }
           val color=if(index==1) foreground else if(light) 0xFF51463B else 0xFFFFD166
           dao.upsertLayer(LayerEntity(UUID.randomUUID().toString(),currentPage.id,"text",listOf("Eyebrow","Headline","Footer")[index],encodeLayer(spec.first,spec.second,1f,spec.third,size,color),index))
          }
          selectedId=null
         }
        }
        showTemplates=false
       },modifier=Modifier.fillMaxWidth()) {
        Column {
         Box(Modifier.fillMaxWidth().height(100.dp).background(Brush.linearGradient(template.colors)).padding(9.dp),contentAlignment=Alignment.BottomStart) {
          Text(template.headline,color=if(template.colors.first().red+template.colors.first().green+template.colors.first().blue>1.7f) Color.Black else Color.White,fontSize=13.sp,fontWeight=FontWeight.Black)
         }
         Text(template.name,Modifier.padding(8.dp),fontWeight=FontWeight.SemiBold)
         Text(template.category,Modifier.padding(start=8.dp,bottom=8.dp),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
       }
      }
     }
    }
   },
   confirmButton={TextButton(onClick={showTemplates=false}) { Text("Close") }}
  )
 }
 if(showText) {
  AlertDialog(onDismissRequest={showText=false;editingLayerId=null},title={Text(if(editingLayerId==null)"Add text" else "Edit text layer")},text={
   Column(Modifier.fillMaxWidth().heightIn(max=520.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
    OutlinedTextField(value=textValue,onValueChange={textValue=it},label={Text("Text content")},minLines=2,modifier=Modifier.fillMaxWidth())
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(fontSizeValue,{fontSizeValue=it.filter{ch->ch.isDigit()||ch=='.'}},Modifier.weight(1f),label={Text("Size")},singleLine=true);OutlinedTextField(fontWeightValue,{fontWeightValue=it.filter{ch->ch.isDigit()}},Modifier.weight(1f),label={Text("Weight")},singleLine=true)}
    OutlinedTextField(colorValue,{colorValue=it},Modifier.fillMaxWidth(),label={Text("Colour HEX (#RRGGBB)")},singleLine=true)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedTextField(fontFamilyValue,{fontFamilyValue=it},Modifier.weight(1f),label={Text("Font: sans/serif/mono/cursive")},singleLine=true);OutlinedTextField(letterSpacingValue,{letterSpacingValue=it},Modifier.weight(1f),label={Text("Letter spacing")},singleLine=true)}
    OutlinedTextField(lineSpacingValue,{lineSpacingValue=it},Modifier.fillMaxWidth(),label={Text("Line height (0.8–2.5)")},singleLine=true)
   }
  },confirmButton={Button(onClick={
   val parsedColor=try{android.graphics.Color.parseColor(colorValue).toLong() and 0xFFFFFFFFL}catch(_:Exception){0xFFFFFFFF}
   val size=fontSizeValue.toFloatOrNull()?.coerceIn(6f,160f)?:34f
   val weight=fontWeightValue.toIntOrNull()?.coerceIn(100,900)?:800
   val spacing=letterSpacingValue.toFloatOrNull()?:0f
   val line=lineSpacingValue.toFloatOrNull()?.coerceIn(.8f,2.5f)?:1.08f
   scope.launch{
    val existing=editingLayerId?.let{id->layers.firstOrNull{it.id==id}}
    if(existing!=null){val json=JSONObject(existing.payload).put("value",textValue).put("fontSize",size).put("fontWeight",weight).put("fontFamily",fontFamilyValue).put("letterSpacing",spacing).put("lineSpacing",line).put("textColor",parsedColor);dao.upsertLayer(existing.copy(payload=json.toString()))}
    else page?.let{currentPage->val layer=LayerEntity(UUID.randomUUID().toString(),currentPage.id,"text","Text",JSONObject().put("x",.08).put("y",.12).put("scale",1).put("rotation",0).put("value",textValue).put("fontSize",size).put("fontWeight",weight).put("fontFamily",fontFamilyValue).put("letterSpacing",spacing).put("lineSpacing",line).put("textColor",parsedColor).toString(),layers.size);dao.upsertLayer(layer);selectedId=layer.id}
   }
   editingLayerId=null;showText=false
  }){Text("Save text")}},dismissButton={TextButton(onClick={showText=false;editingLayerId=null}){Text("Cancel")}})
 }
 if(showRatio) {
  AlertDialog(onDismissRequest={showRatio=false},title={Text("Page dimensions")},
   text={Column { listOf("3:4" to (1080 to 1440),"4:5" to (1080 to 1350),"1:1" to (1080 to 1080),"9:16" to (1080 to 1920),"16:9" to (1920 to 1080)).forEach { (label,size) ->
    TextButton(onClick={scope.launch { page?.let { dao.upsertPage(it.copy(width=size.first,height=size.second)) } };showRatio=false}) { Text(label+" · "+size.first+" × "+size.second) }
   } }},
   confirmButton={TextButton(onClick={showRatio=false}) { Text("Close") }}
  )
 }
 if(showBackground) {
  AlertDialog(onDismissRequest={showBackground=false},title={Text("Background")},
   text={Column { listOf("Midnight","Sakura","Ocean","Paper","Violet").forEachIndexed { index,name ->
    TextButton(onClick={scope.launch { page?.let { currentPage -> dao.upsertLayer(LayerEntity("background-"+currentPage.id,currentPage.id,"background","Background",index.toString(),-1)) } };showBackground=false}) { Text(name) }
   } }},
   confirmButton={TextButton(onClick={showBackground=false}) { Text("Close") }}
  )
 }
}

@Composable
private fun ZoomableStudioImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    var zoom by remember(url) { mutableStateOf(1f) }
    var panX by remember(url) { mutableStateOf(0f) }
    var panY by remember(url) { mutableStateOf(0f) }
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.12f))
            .pointerInput(url) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    zoom = (zoom * zoomChange).coerceIn(1f, 5f)
                    panX += pan.x
                    panY += pan.y
                }
            }
            .graphicsLayer {
                scaleX = zoom
                scaleY = zoom
                translationX = panX
                translationY = panY
            }
    ) {
        StudioNetworkImage(
            url = url,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit
        )
    }
}
