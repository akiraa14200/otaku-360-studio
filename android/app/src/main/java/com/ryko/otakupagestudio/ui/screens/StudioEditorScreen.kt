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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextOverflow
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

private data class StudioTemplate(
 val name:String,val category:String,val colors:List<Color>,val kicker:String,val headline:String,val footer:String,
 val layout:String,val palette:Int
)
private val dailyPalette=listOf(Color(0xFF0B1014),Color(0xFF24C7DF))
private val paperPalette=listOf(Color(0xFFF2F0E9),Color(0xFF191919))
private val weeklyPalette=listOf(Color(0xFFEDEAE2),Color(0xFF191919))
private val coverPalette=listOf(Color(0xFF10131B),Color(0xFFFFC629))
private val studioTemplates=listOf(
 StudioTemplate("Blue Hour","Daily",dailyPalette,"THIRD SEASON CONFIRMED","BLUE BOX RETURNS FOR SEASON 3","PRODUCTION CONFIRMED · PREMIERE DATE TBA","daily_hero",0),
 StudioTemplate("Split Bulletin","Daily",listOf(Color(0xFF101820),Color(0xFF48C8DC)),"OTAKU 360 / BREAKING","THE NEXT ARC BEGINS","LATEST ANIME NEWS · RYKO","daily_split",0),
 StudioTemplate("Manga Panel","Daily",listOf(Color(0xFF171717),Color(0xFFFFD166)),"MANGA UPDATE","A NEW CHAPTER CHANGES EVERYTHING","MANGA · MANHWA · MANHUA","daily_panel",0),
 StudioTemplate("Paper Feature","Daily",paperPalette,"OTAKU 360 / ANIME NEWS","A STORY WORTH REMEMBERING","CULTURE · INDUSTRY · COMMUNITY","daily_paper",3),
 StudioTemplate("Signal Flash","Daily",listOf(Color(0xFF080D1C),Color(0xFF00D4FF)),"JUST ANNOUNCED","THE WAIT IS FINALLY OVER","OFFICIAL UPDATE · DETAILS INSIDE","daily_signal",6),
 StudioTemplate("Milestone Impact","Daily",listOf(Color(0xFF070B12),Color(0xFF26B9E8)),"OTAKU 360 · MILESTONE REPORT","38 SOULMATES AND COUNTING","A SEVEN-YEAR JOURNEY · THE NEXT MILESTONE AWAITS","daily_milestone",6),
 StudioTemplate("Creator Spotlight","Daily",listOf(Color(0xFF050505),Color(0xFF249EDB)),"HAPPY BIRTHDAY","EIICHIRO ODA","THE LEGENDARY MIND BEHIND ONE PIECE","daily_creator",6),
 StudioTemplate("Dual Feature","Daily",listOf(Color(0xFF071522),Color(0xFF32B9E8)),"ANIME NEWS · INDUSTRY","TWO SIDES OF THE STORY","CREATORS · CHARACTERS · CULTURE","daily_dual",6),
 StudioTemplate("The Weekly","Weekly",weeklyPalette,"OTAKU 360 · WEEKLY EDITION","THIS WEEK IN ANIME","NEWS · RELEASES · INDUSTRY","weekly_newspaper",3),
 StudioTemplate("Double Spread","Weekly",listOf(Color(0xFF101820),Color(0xFF36C5D8)),"THE OTAKU WEEKLY","FIVE STORIES THAT MATTER","WEEKLY ROUNDUP · RYKO","weekly_spread",0),
 StudioTemplate("Manga Ledger","Weekly",paperPalette,"MANGA DESK / WEEKLY","THE BIGGEST MANGA STORIES","MANGA · MANHWA · MANHUA","weekly_grid",3),
 StudioTemplate("Night Edition","Weekly",listOf(Color(0xFF090D18),Color(0xFF5B6EA6)),"WEEKLY SPECIAL REPORT","INSIDE THE ANIME INDUSTRY","ISSUE 01 · OTAKU 360","weekly_night",6),
 StudioTemplate("Culture Digest","Weekly",listOf(Color(0xFF34233B),Color(0xFFE2A7B8)),"CULTURE DIGEST","WHAT THE COMMUNITY IS READING","THE OTAKU EDIT","weekly_digest",1),
 StudioTemplate("Nia Liston","Cover",coverPalette,"@OTAKU360 · NEW VISUAL","NIA LISTON: THE MERCILESS MAIDEN","PART 2 · PREMIERE UPDATE","cover_hero",5),
 StudioTemplate("Cinematic Cover","Cover",listOf(Color(0xFF0A0D12),Color(0xFFB7C8D9)),"SPECIAL FEATURE","THE WORLD IS ABOUT TO CHANGE","OTAKU 360 · COVER STORY","cover_cinematic",0),
 StudioTemplate("Minimal Portrait","Cover",paperPalette,"OTAKU 360 / COVER STORY","A NEW ERA BEGINS","THE ANIME EDITION","cover_portrait",3),
 StudioTemplate("Neon Impact","Cover",listOf(Color(0xFF090914),Color(0xFF7C3AED)),"EXCLUSIVE / 2027","THE NEXT BIG THING","COVER FEATURE · RYKO","cover_neon",4),
 StudioTemplate("Manga Noir","Cover",listOf(Color(0xFF111111),Color(0xFF777777)),"MANGA SPOTLIGHT","BEYOND THE FINAL PANEL","THE ART · THE STORY · THE LEGACY","cover_noir",0)
)
private data class TextPlacement(val role:String,val x:Float,val y:Float,val width:Float,val size:Float,val color:Long,val weight:Int,val align:String="left",val panX:Float=0f,val panY:Float=0f)
private data class ImagePlacement(val x:Float,val y:Float,val width:Float,val height:Float)
private fun roleOf(layer:LayerEntity):String=when {
 layer.name.contains("headline",true)||layer.name.contains("title",true)->"headline"
 layer.name.contains("highlight",true)||layer.name.contains("subheading",true)||layer.name.contains("kicker",true)->"highlight"
 layer.name.contains("body",true)||layer.name.contains("summary",true)->"body"
 layer.name.contains("source",true)||layer.name.contains("footer",true)->"footer"
 else->"other"
}
private fun textPlacements(t:StudioTemplate,light:Boolean):List<TextPlacement>{
 val ink=if(light)0xFF171717 else 0xFFFFFFFF
 val accent=when(t.layout){"daily_hero","daily_split","daily_signal","weekly_spread"->0xFF25C9E0;"cover_hero","cover_neon"->0xFFFFC629;else->if(light)0xFF315A78 else 0xFFFFD166}
 fun p(r:String,x:Float,y:Float,w:Float,s:Float,c:Long=ink,b:Int=800,a:String="left")=TextPlacement(r,x,y,w,s,c,b,a)
 return when(t.layout){
 "daily_hero"->listOf(p("highlight",.065f,.685f,.87f,12f,accent,900),p("headline",.065f,.735f,.88f,39f,ink,900),p("body",.07f,.875f,.85f,14f,0xFFB8C5CE,500),p("footer",.065f,.955f,.87f,9f,0xFFE9EEF2,700))
 "daily_split"->listOf(p("highlight",.54f,.12f,.40f,11f,accent,900),p("headline",.54f,.19f,.40f,27f,ink,900),p("body",.54f,.48f,.39f,14f,0xFFCDD5DC,500),p("footer",.07f,.92f,.86f,10f,accent,800))
 "daily_panel"->listOf(p("highlight",.07f,.59f,.86f,12f,accent,900),p("headline",.07f,.65f,.86f,35f,ink,900),p("body",.07f,.81f,.85f,14f,0xFFD1D1D1,500),p("footer",.07f,.95f,.86f,9f,accent,800))
 "daily_paper"->listOf(p("highlight",.07f,.055f,.86f,11f,accent,900),p("headline",.07f,.60f,.86f,34f,ink,900),p("body",.07f,.77f,.85f,15f,0xFF555555,500),p("footer",.07f,.95f,.86f,9f,0xFF444444,800))
 "daily_signal"->listOf(p("highlight",.07f,.67f,.86f,12f,accent,900),p("headline",.07f,.72f,.86f,38f,ink,900),p("body",.07f,.87f,.84f,13f,0xFFB7C4D2,500),p("footer",.07f,.96f,.86f,9f,accent,800))
 "daily_milestone"->listOf(p("highlight",.07f,.70f,.86f,12f,accent,900),p("headline",.06f,.75f,.88f,36f,ink,900),p("body",.09f,.89f,.82f,13f,0xFFE4EAF0,600),p("footer",.07f,.97f,.86f,9f,accent,800))
 "daily_creator"->listOf(p("highlight",.07f,.70f,.86f,12f,accent,900,"center"),p("headline",.05f,.75f,.90f,44f,accent,900,"center"),p("body",.07f,.86f,.86f,16f,ink,800,"center"),p("footer",.07f,.96f,.86f,10f,ink,700,"center"))
 "daily_dual"->listOf(p("highlight",.07f,.64f,.86f,12f,accent,900),p("headline",.07f,.70f,.86f,36f,ink,900),p("body",.07f,.85f,.86f,14f,0xFFD5E2EA,500),p("footer",.07f,.96f,.86f,9f,accent,800))
 "weekly_newspaper"->listOf(p("highlight",.06f,.045f,.88f,10f,accent,900),p("headline",.06f,.105f,.88f,32f,ink,900),p("body",.55f,.30f,.38f,14f,0xFF555555,500),p("footer",.06f,.94f,.88f,9f,0xFF444444,800))
 "weekly_spread"->listOf(p("highlight",.06f,.06f,.88f,11f,accent,900),p("headline",.06f,.13f,.88f,34f,ink,900),p("body",.06f,.89f,.88f,12f,0xFFD0D7DF,500),p("footer",.06f,.97f,.88f,8f,accent,800))
 "weekly_grid"->listOf(p("highlight",.06f,.05f,.88f,10f,accent,900),p("headline",.06f,.12f,.88f,30f,ink,900),p("body",.06f,.77f,.88f,13f,0xFF555555,500),p("footer",.06f,.95f,.88f,9f,0xFF444444,800))
 "weekly_night"->listOf(p("highlight",.06f,.06f,.88f,11f,accent,900),p("headline",.06f,.14f,.88f,34f,ink,900),p("body",.06f,.76f,.88f,14f,0xFFD0D7DF,500),p("footer",.06f,.95f,.88f,9f,accent,800))
 "weekly_digest"->listOf(p("highlight",.06f,.06f,.88f,11f,accent,900),p("headline",.06f,.14f,.88f,32f,ink,900),p("body",.06f,.76f,.88f,14f,0xFFF0DDE5,500),p("footer",.06f,.95f,.88f,9f,accent,800))
 "cover_hero"->listOf(p("highlight",.07f,.68f,.86f,12f,accent,900,"center"),p("headline",.06f,.74f,.88f,37f,ink,900,"center"),p("body",.09f,.89f,.82f,13f,ink,700,"center"),p("footer",.07f,.96f,.86f,9f,ink,800,"center"))
 "cover_cinematic"->listOf(p("highlight",.07f,.69f,.86f,12f,accent,900),p("headline",.07f,.75f,.86f,38f,ink,900),p("body",.07f,.89f,.86f,13f,ink,600),p("footer",.07f,.96f,.86f,9f,accent,800))
 "cover_portrait"->listOf(p("highlight",.07f,.07f,.86f,11f,accent,900),p("headline",.07f,.69f,.86f,34f,ink,900),p("body",.07f,.84f,.86f,13f,0xFF555555,500),p("footer",.07f,.95f,.86f,9f,0xFF444444,800))
 "cover_neon"->listOf(p("highlight",.07f,.67f,.86f,12f,accent,900),p("headline",.07f,.73f,.86f,39f,ink,900),p("body",.07f,.88f,.86f,13f,0xFFD9D5F5,500),p("footer",.07f,.96f,.86f,9f,accent,800))
 else->listOf(p("highlight",.07f,.67f,.86f,12f,accent,900),p("headline",.07f,.74f,.86f,36f,ink,900),p("body",.07f,.88f,.86f,13f,ink,500),p("footer",.07f,.96f,.86f,9f,accent,800))
 }
}
private fun imagePlacements(layout:String,index:Int,count:Int):ImagePlacement=when(layout){
 "daily_hero","cover_hero","cover_cinematic","cover_neon","cover_noir"->ImagePlacement(0f,0f,1f,.68f)
 "daily_milestone"->ImagePlacement(0f,0f,1f,1f)
 "daily_creator"->when(index){0->ImagePlacement(.16f,.08f,.68f,.72f);1->ImagePlacement(.03f,.12f,.25f,.25f);2->ImagePlacement(.72f,.12f,.25f,.25f);3->ImagePlacement(.03f,.42f,.25f,.25f);else->ImagePlacement(.72f,.42f,.25f,.25f)}
 "daily_dual"->if(index%2==0)ImagePlacement(0f,0f,.5f,.60f)else ImagePlacement(.5f,0f,.5f,.60f)
 "daily_split"->if(index==0)ImagePlacement(.07f,.12f,.42f,.70f)else ImagePlacement(.07f,.78f,.42f,.12f)
 "daily_panel"->ImagePlacement(.07f,.07f,.86f,.48f)
 "daily_paper"->ImagePlacement(.07f,.12f,.86f,.43f)
 "daily_signal"->ImagePlacement(.07f,.08f,.86f,.52f)
 "weekly_newspaper"->if(index==0)ImagePlacement(.06f,.25f,.44f,.54f)else ImagePlacement(.06f+(index-1)*.30f,.76f,.27f,.15f)
 "weekly_spread"->if(index==0)ImagePlacement(.06f,.28f,.88f,.38f)else ImagePlacement(.06f+(index-1)*.30f,.70f,.27f,.18f)
 "weekly_grid"->ImagePlacement(if(index%2==0).06f else .52f,.27f+(index/2)*.22f,.42f,.20f)
 "weekly_night"->if(index==0)ImagePlacement(.06f,.28f,.88f,.42f)else ImagePlacement(.06f+(index-1)*.30f,.73f,.27f,.16f)
 "weekly_digest"->ImagePlacement(if(index%2==0).06f else .52f,.28f+(index/2)*.22f,.42f,.20f)
 "cover_portrait"->ImagePlacement(.10f,.12f,.80f,.53f)
 else->ImagePlacement(.07f,.10f,.86f,.52f)
}
private data class EditorLayer(val x:Float,val y:Float,val scale:Float,val text:String,val size:Float,val color:Long,val weight:Int=800,val family:String="sans",val letterSpacing:Float=0f,val lineSpacing:Float=1.08f,val width:Float=.84f,val height:Float=.30f,val align:String="left",val panX:Float=0f,val panY:Float=0f)
private fun encodeLayer(x:Float,y:Float,scale:Float,text:String,size:Float,color:Long,weight:Int=800,family:String="sans",letterSpacing:Float=0f,lineSpacing:Float=1.08f,width:Float=.84f,height:Float=.30f,align:String="left",panX:Float=0f,panY:Float=0f)=JSONObject().put("x",x).put("y",y).put("scale",scale).put("rotation",0).put("value",text).put("fontSize",size).put("fontWeight",weight).put("fontFamily",family).put("letterSpacing",letterSpacing).put("lineSpacing",lineSpacing).put("textColor",color).put("width",width).put("height",height).put("textAlign",align).put("panX",panX).put("panY",panY).toString()
private fun decodeLayer(raw:String):EditorLayer=try{val j=JSONObject(raw);EditorLayer(j.optDouble("x",.08).toFloat(),j.optDouble("y",.1).toFloat(),j.optDouble("scale",1.0).toFloat(),j.optString("value",raw),j.optDouble("fontSize",32.0).toFloat(),j.optLong("textColor",0xFFFFFFFF),j.optInt("fontWeight",800),j.optString("fontFamily","sans"),j.optDouble("letterSpacing",0.0).toFloat(),j.optDouble("lineSpacing",1.08).toFloat(),j.optDouble("width",.84).toFloat(),j.optDouble("height",.30).toFloat(),j.optString("textAlign","left"),j.optDouble("panX",0.0).toFloat(),j.optDouble("panY",0.0).toFloat())}catch(_:Exception){EditorLayer(.08f,.1f,1f,raw,32f,0xFFFFFFFF)}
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
 var projectType by remember{mutableStateOf("daily")}
 val selected=layers.firstOrNull{it.id==selectedId}
 val imagePicker= rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->uri?.let{u->try{context.contentResolver.takePersistableUriPermission(u,android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){};scope.launch{page?.let{p->val l=LayerEntity(UUID.randomUUID().toString(),p.id,"image","Image",encodeLayer(.12f,.2f,1f,u.toString(),32f,0xFFFFFFFF),layers.size);dao.upsertLayer(l);selectedId=l.id}}}}
 LaunchedEffect(projectId){val project=dao.getProject(projectId);projectName=project?.name ?: "Studio project";projectType=project?.projectType ?: "daily"}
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
     val palettes=listOf(listOf(Color(0xFF111827),Color(0xFF374151)),listOf(Color(0xFF4C1D3D),Color(0xFFE9A6B8)),listOf(Color(0xFF082F49),Color(0xFF0E7490)),listOf(Color(0xFFF1E8D7),Color(0xFFB9A88D)),listOf(Color(0xFF241044),Color(0xFF8B5CF6)),listOf(Color(0xFF05080D),Color(0xFF202A35)),listOf(Color(0xFF07172B),Color(0xFF24527A)))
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
         if (!layer.isLocked) {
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
             dao.upsertLayer(layer.copy(payload = encodeLayer(final.first, final.second, d.scale, d.text, d.size, d.color, d.weight, d.family, d.letterSpacing, d.lineSpacing, d.width, d.height, d.align)))
             dragPositions = dragPositions - layer.id
            }
           },
           onDragCancel = {
            val final = dragPositions[layer.id] ?: (startX to startY)
            scope.launch {
             dao.upsertLayer(layer.copy(payload = encodeLayer(final.first, final.second, d.scale, d.text, d.size, d.color, d.weight, d.family, d.letterSpacing, d.lineSpacing, d.width, d.height, d.align)))
             dragPositions = dragPositions - layer.id
            }
           }
          )
         }
        }
      ){
       if(layer.layerType=="image")ZoomableStudioImage(url=d.text,contentDescription=layer.name,modifier=Modifier.width((w*d.width).coerceAtLeast(48.dp)).height((h*d.height).coerceAtLeast(48.dp)),zoom=d.scale,panX=d.panX,panY=d.panY,circular=layer.name.contains("circle",true),bottomGradient=layer.name.contains("hero-gradient",true),onTransform={zoom,x,y->scope.launch{dao.upsertLayer(layer.copy(payload=encodeLayer(d.x,d.y,zoom,d.text,d.size,d.color,d.weight,d.family,d.letterSpacing,d.lineSpacing,d.width,d.height,d.align,x,y)))}})
       else Text(d.text,color=Color(d.color),fontSize=(d.size*d.scale).sp,fontWeight=FontWeight(d.weight.coerceIn(100,900)),fontFamily=when(d.family){"serif"->FontFamily.Serif;"mono"->FontFamily.Monospace;"cursive"->FontFamily.Cursive;else->FontFamily.SansSerif},letterSpacing=d.letterSpacing.sp,lineHeight=(d.size*d.lineSpacing).sp,textAlign=when(d.align){"center"->TextAlign.Center;"right"->TextAlign.Right;else->TextAlign.Left},modifier=Modifier.width(w*d.width),maxLines=if(d.size>=28f)3 else 5,overflow=TextOverflow.Ellipsis)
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
     if(active.layerType=="image") {
      val imageDraft=decodeLayer(active.payload)
      TextButton(onClick={scope.launch{dao.upsertLayer(active.copy(payload=encodeLayer(imageDraft.x,imageDraft.y,(imageDraft.scale/1.25f).coerceAtLeast(1f),imageDraft.text,imageDraft.size,imageDraft.color,imageDraft.weight,imageDraft.family,imageDraft.letterSpacing,imageDraft.lineSpacing,imageDraft.width,imageDraft.height,imageDraft.align,imageDraft.panX,imageDraft.panY)))}}){Text("−")}
      TextButton(onClick={scope.launch{dao.upsertLayer(active.copy(payload=encodeLayer(imageDraft.x,imageDraft.y,(imageDraft.scale*1.25f).coerceAtMost(5f),imageDraft.text,imageDraft.size,imageDraft.color,imageDraft.weight,imageDraft.family,imageDraft.letterSpacing,imageDraft.lineSpacing,imageDraft.width,imageDraft.height,imageDraft.align,imageDraft.panX,imageDraft.panY)))}}){Text("+")}
      TextButton(onClick={scope.launch{dao.upsertLayer(active.copy(payload=encodeLayer(imageDraft.x,imageDraft.y,1f,imageDraft.text,imageDraft.size,imageDraft.color,imageDraft.weight,imageDraft.family,imageDraft.letterSpacing,imageDraft.lineSpacing,imageDraft.width,imageDraft.height,imageDraft.align,0f,0f)))}}){Text("Fit")}
     }
     TextButton(onClick={scope.launch { dao.upsertLayer(active.copy(isLocked=!active.isLocked)) }}) { Text(if(active.isLocked) "Unlock" else "Lock") }
     TextButton(onClick={scope.launch { dao.deleteLayer(active.id); selectedId=null }}) { Text("Delete") }
     TextButton(onClick={selectedId=null}) { Text("Done") }
    }
   }
  }
 }
 
if(showTemplates) {
   val availableTemplates=studioTemplates.filter{it.category.equals(projectType,true)}
   AlertDialog(onDismissRequest={showTemplates=false},title={Text("Choose layout")},text={
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
     Text("Original layouts · story content and images are preserved",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
     LazyVerticalGrid(columns=GridCells.Fixed(2),modifier=Modifier.heightIn(max=490.dp),verticalArrangement=Arrangement.spacedBy(9.dp),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
      items(availableTemplates) { template ->
       Card(onClick={
        scope.launch {
         val currentPage=page
         if(currentPage!=null) {
          val currentLayers=dao.getLayersOnce(currentPage.id)
          val light=template.colors.first().red+template.colors.first().green+template.colors.first().blue>1.7f
          dao.upsertLayer(LayerEntity("background-"+currentPage.id,currentPage.id,"background","Background",template.palette.toString(),-1))
          val placements=textPlacements(template,light)
          val textLayers=currentLayers.filter{it.layerType=="text"}
          val imageLayers=currentLayers.filter{it.layerType=="image"}
          val defaults=mapOf("highlight" to template.kicker,"headline" to template.headline,"body" to "Add the story summary and key details here.","footer" to template.footer)
          placements.forEachIndexed { index,spec ->
           val existing=textLayers.firstOrNull{roleOf(it)==spec.role} ?: textLayers.getOrNull(index)?.takeIf{roleOf(it)=="other"}
           val value=existing?.let{decodeLayer(it.payload).text} ?: defaults[spec.role].orEmpty()
           val encoded=encodeLayer(spec.x,spec.y,1f,value,spec.size,spec.color,spec.weight,"sans",0f,1.08f,spec.width,.20f,spec.align)
           val label=when(spec.role){"highlight"->"Highlight";"headline"->"Headline";"body"->"Body";else->"Footer"}
           if(existing!=null) dao.upsertLayer(existing.copy(name=label,payload=encoded))
           else dao.upsertLayer(LayerEntity(UUID.randomUUID().toString(),currentPage.id,"text",label,encoded,currentLayers.size+index))
          }
          imageLayers.forEachIndexed { index,layer ->
           val place=imagePlacements(template.layout,index,imageLayers.size)
           val oldDraft=decodeLayer(layer.payload)
           val encoded=encodeLayer(place.x,place.y,1f,oldDraft.text,oldDraft.size,oldDraft.color,oldDraft.weight,oldDraft.family,oldDraft.letterSpacing,oldDraft.lineSpacing,place.width,place.height,oldDraft.align,0f,0f)
           val imageName=when{template.layout=="daily_creator"&&index>0->"Circle image "+index;template.layout=="daily_milestone"->"Hero gradient image";else->"Image "+(index+1)}
           dao.upsertLayer(layer.copy(name=imageName,payload=encoded))
          }
          dragPositions=emptyMap()
          selectedId=null
          dao.upsertPage(currentPage.copy(title=if(projectType=="weekly")"Weekly edition" else if(projectType=="cover")"Cover" else "Daily edition"))
         }
        }
        showTemplates=false
       },modifier=Modifier.fillMaxWidth()) {
        Column {
         Box(Modifier.fillMaxWidth().height(128.dp).background(Brush.linearGradient(template.colors)).padding(10.dp)) {
          Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(5.dp)) {
           Text(template.kicker,style=MaterialTheme.typography.labelSmall,color=template.colors.last(),fontWeight=FontWeight.Bold,maxLines=1)
           Spacer(Modifier.weight(1f))
           Text(template.headline,style=MaterialTheme.typography.titleMedium,color=if(template.palette==3)Color(0xFF171717) else Color.White,fontWeight=FontWeight.Black,maxLines=3)
           Box(Modifier.fillMaxWidth().height(3.dp).background(template.colors.last()))
          }
         }
         Text(template.name,Modifier.padding(horizontal=9.dp,vertical=7.dp),fontWeight=FontWeight.SemiBold,style=MaterialTheme.typography.bodyMedium)
        }
       }
      }
     }
    }
   },confirmButton={TextButton(onClick={showTemplates=false}){Text("Close")}})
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
    modifier: Modifier = Modifier,
    zoom: Float = 1f,
    panX: Float = 0f,
    panY: Float = 0f,
    circular: Boolean = false,
    bottomGradient: Boolean = false,
    onTransform: (Float, Float, Float) -> Unit = { _, _, _ -> }
) {
    var liveZoom by remember(url) { mutableStateOf(zoom.coerceIn(1f, 5f)) }
    var livePanX by remember(url) { mutableStateOf(panX) }
    var livePanY by remember(url) { mutableStateOf(panY) }
    LaunchedEffect(zoom, panX, panY) {
        liveZoom = zoom.coerceIn(1f, 5f)
        livePanX = panX
        livePanY = panY
    }
    Box(
        modifier
            .clip(if (circular) CircleShape else RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.12f))
            .pointerInput(url) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    liveZoom = (liveZoom * zoomChange).coerceIn(1f, 5f)
                    livePanX = (livePanX + pan.x).coerceIn(-size.width.toFloat() * 2f, size.width.toFloat() * 2f)
                    livePanY = (livePanY + pan.y).coerceIn(-size.height.toFloat() * 2f, size.height.toFloat() * 2f)
                    onTransform(liveZoom, livePanX, livePanY)
                }
            }
    ) {
        StudioNetworkImage(
            url = url,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            imageScale = liveZoom,
            translationX = livePanX,
            translationY = livePanY,
            circular = circular
        )
        if (bottomGradient) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        .42f to Color.Black.copy(alpha = .10f),
                        1f to Color.Black.copy(alpha = .96f)
                    )
                )
            )
        }
    }
}
