package com.ryko.otakupagestudio.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ryko.otakupagestudio.data.LayerEntity
import com.ryko.otakupagestudio.data.PageEntity
import com.ryko.otakupagestudio.data.StudioDatabase
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt

private val dailyPresets = listOf("Breaking", "Minimal", "Editorial", "Darkroom", "Pastel", "Manga Focus", "Anime Update", "Spotlight", "Timeline", "Poster", "Typography", "Archive", "Nia Liston · Airship")
private val dailyGradients = listOf(
    "Midnight" to listOf(Color(0xFF111827), Color(0xFF374151)),
    "Sakura" to listOf(Color(0xFF4C1D3D), Color(0xFFE9A6B8)),
    "Ocean" to listOf(Color(0xFF082F49), Color(0xFF0E7490)),
    "Sunset" to listOf(Color(0xFF7C2D12), Color(0xFFEA580C)),
    "Violet" to listOf(Color(0xFF312E81), Color(0xFF9333EA)),
    "Paper" to listOf(Color(0xFFF1E8D7), Color(0xFFB9A88D))
)
private data class LayerDraft(
    val x: Float, val y: Float, val scale: Float, val rotation: Float, val value: String,
    val fontSize: Float = 34f, val fontWeight: Int = 700, val fontFamily: String = "sans",
    val textAlign: String = "left", val letterSpacing: Float = 0f, val lineHeight: Float = 1.12f,
    val textColor: Long = 0xFFFFFFFF, val outlineWidth: Float = 0f, val outlineColor: Long = 0xFF111111,
    val shadowEnabled: Boolean = false
)
private fun readDraft(raw: String): LayerDraft = try {
    val j = JSONObject(raw)
    LayerDraft(
        j.optDouble("x", .08).toFloat(), j.optDouble("y", .1).toFloat(),
        j.optDouble("scale", 1.0).toFloat(), j.optDouble("rotation", 0.0).toFloat(),
        j.optString("value", raw), j.optDouble("fontSize", 34.0).toFloat(),
        j.optInt("fontWeight", 700), j.optString("fontFamily", "sans"),
        j.optString("textAlign", "left"), j.optDouble("letterSpacing", 0.0).toFloat(),
        j.optDouble("lineHeight", 1.12).toFloat(), j.optLong("textColor", 0xFFFFFFFF),
        j.optDouble("outlineWidth", 0.0).toFloat(), j.optLong("outlineColor", 0xFF111111),
        j.optBoolean("shadowEnabled", false)
    )
} catch (_: Exception) { LayerDraft(.08f, .1f, 1f, 0f, raw) }
private fun writeDraft(d: LayerDraft): String = JSONObject()
    .put("x", d.x).put("y", d.y).put("scale", d.scale).put("rotation", d.rotation).put("value", d.value)
    .put("fontSize", d.fontSize).put("fontWeight", d.fontWeight).put("fontFamily", d.fontFamily)
    .put("textAlign", d.textAlign).put("letterSpacing", d.letterSpacing).put("lineHeight", d.lineHeight)
    .put("textColor", d.textColor).put("outlineWidth", d.outlineWidth).put("outlineColor", d.outlineColor)
    .put("shadowEnabled", d.shadowEnabled).toString()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyEditorScreen(projectId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(context) { StudioDatabase.get(context).projectDao() }
    val scope = rememberCoroutineScope()
    val pages by dao.observePages(projectId).collectAsState(initial = emptyList())
    var pageId by remember { mutableStateOf<String?>(null) }
    var selectedPreset by remember { mutableStateOf("Editorial") }
    var fullBleedTemplate by remember { mutableStateOf(false) }
    var selectedLayerId by remember { mutableStateOf<String?>(null) }
    var headline by remember { mutableStateOf("Your headline here") }
    var textDialog by remember { mutableStateOf(false) }
    var editTextDialog by remember { mutableStateOf(false) }
    var editedText by remember { mutableStateOf("") }
    var presetDialog by remember { mutableStateOf(false) }
    var ratioDialog by remember { mutableStateOf(false) }
    var gradientDialog by remember { mutableStateOf(false) }
    var gradientIndex by remember { mutableIntStateOf(0) }
    var viewportScale by remember { mutableFloatStateOf(1f) }
    var viewportX by remember { mutableFloatStateOf(0f) }
    var viewportY by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val page = pages.firstOrNull { it.id == pageId }
    LaunchedEffect(pages) { if (pageId == null || pages.none { it.id == pageId }) pageId = pages.firstOrNull()?.id }
    val layers by if (page != null) dao.observeLayers(page.id).collectAsState(initial = emptyList()) else remember { mutableStateOf(emptyList()) }
    val templatePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { selectedUri ->
            scope.launch {
                try {
                    val definition = withContext(Dispatchers.IO) { DailyTemplateXml.read(context, selectedUri) }
                    page?.let { dao.upsertPage(it.copy(width = definition.width, height = definition.height)) }
                    val currentLayers = page?.let { dao.getLayersOnce(it.id) }.orEmpty()
                    currentLayers.forEach { layer ->
                        if (layer.layerType == "image") {
                            val draft = readDraft(layer.payload)
                            dao.upsertLayer(layer.copy(payload = writeDraft(draft.copy(x = 0f, y = 0f))))
                        } else if (layer.layerType == "text") {
                            val role = when {
                                layer.name.contains("headline", true) || layer.name.contains("title", true) -> "headline"
                                layer.name.contains("highlight", true) || layer.name.contains("subheading", true) -> "highlight"
                                layer.name.contains("body", true) || layer.name.contains("summary", true) -> "body"
                                layer.name.contains("source", true) || layer.name.contains("footer", true) -> "footer"
                                else -> "other"
                            }
                            val spec = definition.texts.firstOrNull { it.role.equals(role, true) }
                            if (spec != null) {
                                val draft = readDraft(layer.payload)
                                dao.upsertLayer(layer.copy(payload = writeDraft(draft.copy(
                                    x = spec.x, y = spec.y, fontSize = spec.fontSize,
                                    textColor = spec.color, fontWeight = spec.weight
                                ))))
                            }
                        }
                    }
                    selectedPreset = definition.name
                    fullBleedTemplate = definition.fullBleed
                } catch (_: Exception) {
                    selectedPreset = "XML import failed"
                }
            }
        }
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { selected ->
            try { context.contentResolver.takePersistableUriPermission(selected, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            scope.launch { page?.let { p ->
                val layer = LayerEntity(UUID.randomUUID().toString(), p.id, "image", "Image " + (layers.count { it.layerType == "image" } + 1), writeDraft(LayerDraft(.08f, .18f, 1f, 0f, selected.toString())), layers.size)
                dao.upsertLayer(layer)
                selectedLayerId = layer.id
            } }
        }
    }
    LaunchedEffect(pageId, layers) { layers.firstOrNull { it.layerType == "background" }?.payload?.toIntOrNull()?.let { gradientIndex = it.coerceIn(0, dailyGradients.lastIndex) } }
    val selected = layers.firstOrNull { it.id == selectedLayerId }
    val selectedDraft = selected?.let { readDraft(it.payload) }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Daily Studio") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }, actions = {
            TextButton(onClick = { templatePicker.launch(arrayOf("text/xml", "application/xml", "application/octet-stream")) }) { Text("Import XML") }
            TextButton(onClick = { gradientDialog = true }) { Text("Background") }
        })
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { presetDialog = true }, modifier = Modifier.weight(1f)) { Text(selectedPreset) }
                OutlinedButton(onClick = { ratioDialog = true }, modifier = Modifier.weight(1f)) { Text("Page ratio") }
            } }
            item {
                Text("CANVAS · DRAG ELEMENTS TO POSITION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val canvasWidth = maxWidth.coerceAtMost(380.dp)
                    val canvasHeight = (canvasWidth * ((page?.height ?: 1350).toFloat() / (page?.width ?: 1080).toFloat())).coerceAtMost(500.dp)
                    val canvasWidthPx = with(density) { canvasWidth.toPx() }
                    val canvasHeightPx = with(density) { canvasHeight.toPx() }
                    Box(
                        Modifier.width(canvasWidth).height(canvasHeight)
                            .background(Brush.linearGradient(dailyGradients[gradientIndex].second), RoundedCornerShape(8.dp))
                            .pointerInput(selectedLayerId, pageId) {
                                detectTransformGestures { _, pan, zoom, rotation ->
                                    val current = layers.firstOrNull { it.id == selectedLayerId && it.layerType == "text" }
                                    if (current != null && !current.isLocked) {
                                        val d = readDraft(current.payload)
                                        val nx = (d.x + pan.x / (canvasWidthPx * viewportScale)).coerceIn(0f, .9f)
                                        val ny = (d.y + pan.y / (canvasHeightPx * viewportScale)).coerceIn(0f, .95f)
                                        scope.launch { dao.upsertLayer(current.copy(payload = writeDraft(d.copy(
                                            x = nx, y = ny, scale = (d.scale * zoom).coerceIn(.25f, 4f),
                                            rotation = (d.rotation + rotation).coerceIn(-360f, 360f)
                                        )))) }
                                    } else {
                                        viewportScale = (viewportScale * zoom).coerceIn(.5f, 3f)
                                        viewportX += pan.x
                                        viewportY += pan.y
                                    }
                                }
                            }
                    ) {
                      Box(Modifier.fillMaxSize().graphicsLayer {
                          scaleX = viewportScale; scaleY = viewportScale
                          translationX = viewportX; translationY = viewportY
                      }) {
                        layers.filter { it.isVisible && it.layerType != "background" }.forEach { layer ->
                            val draft = readDraft(layer.payload)
                            val isSelected = layer.id == selectedLayerId
                            Box(
                                Modifier.offset { IntOffset((draft.x * canvasWidth.toPx()).roundToInt(), (draft.y * canvasHeight.toPx()).roundToInt()) }
                                    .graphicsLayer { rotationZ = draft.rotation; scaleX = draft.scale; scaleY = draft.scale }
                                    .clickable { selectedLayerId = layer.id }
                                    .pointerInput(layer.id, draft, pageId, canvasWidthPx, canvasHeightPx) {
                                        if (!layer.isLocked) detectDragGestures { change, drag ->
                                            change.consume()
                                            selectedLayerId = layer.id
                                            val nextX = (draft.x + drag.x / canvasWidthPx).coerceIn(0f, .82f)
                                            val nextY = (draft.y + drag.y / canvasHeightPx).coerceIn(0f, .9f)
                                            scope.launch { dao.upsertLayer(layer.copy(payload = writeDraft(draft.copy(x = nextX, y = nextY)))) }
                                        }
                                    }
                                    .then(if (isSelected) Modifier.border(2.dp, Color(0xFFFFC857), RoundedCornerShape(4.dp)) else Modifier)
                                    .padding(4.dp)
                                    .then(Modifier)
                            ) {
                                if (layer.layerType == "image") {
                                    if (fullBleedTemplate) {
                                        Box(Modifier.width(canvasWidth).height(canvasHeight)) {
                                            StudioNetworkImage(draft.value, layer.name, Modifier.fillMaxSize(), androidx.compose.ui.layout.ContentScale.Crop)
                                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha=.15f), Color.Black.copy(alpha=.94f)))))
                                        }
                                    } else {
                                        StudioNetworkImage(draft.value, layer.name, Modifier.width((canvasWidth*.42f*draft.scale).coerceIn(64.dp,canvasWidth*.82f)).height((canvasWidth*.5f*draft.scale).coerceIn(72.dp,canvasWidth)), androidx.compose.ui.layout.ContentScale.Crop)
                                    }
                                } else {
                                    Text(
                                        draft.value,
                                        color = Color(draft.textColor),
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontSize = draft.fontSize.sp,
                                            fontWeight = FontWeight(draft.fontWeight.coerceIn(100, 900)),
                                            fontFamily = when (draft.fontFamily) {
                                                "serif" -> FontFamily.Serif
                                                "mono" -> FontFamily.Monospace
                                                else -> FontFamily.SansSerif
                                            },
                                            textAlign = when (draft.textAlign) {
                                                "center" -> TextAlign.Center
                                                "right" -> TextAlign.Right
                                                else -> TextAlign.Left
                                            },
                                            letterSpacing = draft.letterSpacing.sp,
                                            lineHeight = (draft.fontSize * draft.lineHeight).sp,
                                            shadow = if (draft.shadowEnabled) androidx.compose.ui.graphics.Shadow(
                                                color = Color.Black.copy(alpha = .65f),
                                                offset = androidx.compose.ui.geometry.Offset(2f, 3f),
                                                blurRadius = 8f
                                            ) else null
                                        ),
                                        modifier = Modifier.width(canvasWidth * .78f)
                                    )
                                }
                            }
                        }
                        if (layers.none { it.layerType != "background" && it.isVisible }) {
                            Text("YOUR STORY STARTS HERE", color = Color.White, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.align(Alignment.Center).padding(24.dp))
                        }
                      }
                    }
                }
                Text((page?.width ?: 1080).toString() + " × " + (page?.height ?: 1350) + " px · " + layers.size + " layers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewportScale = 1f; viewportX = 0f; viewportY = 0f }) { Text("Fit view") }
                Button(onClick = { textDialog = true }, modifier = Modifier.weight(1f)) { Text("+ Text") }
                Button(onClick = { imagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.weight(1f)) { Text("+ Image") }
                FilledTonalButton(onClick = { gradientDialog = true }, modifier = Modifier.weight(1f)) { Text("Gradient") }
            } }
            item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pages", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { scope.launch {
                    val pos = (pages.maxOfOrNull { it.position } ?: -1) + 1
                    val newPage = PageEntity(UUID.randomUUID().toString(), projectId, "Page " + (pos + 1), page?.width ?: 1080, page?.height ?: 1350, pos)
                    dao.upsertPage(newPage); pageId = newPage.id; selectedLayerId = null
                } }) { Text("+ Add page") }
            } }
            item { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { pages.forEach { p ->
                if (p.id == pageId) Button(onClick = { pageId = p.id; selectedLayerId = null }) { Text((p.position + 1).toString()) }
                else OutlinedButton(onClick = { pageId = p.id; selectedLayerId = null }) { Text((p.position + 1).toString()) }
            } } }
            item { Text("Layers", style = MaterialTheme.typography.titleMedium) }
            items(layers.filter { it.layerType != "background" }, key = { it.id }) { layer ->
                Card(colors = CardDefaults.cardColors(containerColor = if (layer.id == selectedLayerId) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(layer.name, Modifier.weight(1f))
                        TextButton(onClick = { selectedLayerId = layer.id }) { Text(if (layer.id == selectedLayerId) "Selected" else "Select") }
                        TextButton(onClick = { scope.launch { dao.deleteLayer(layer.id); if (selectedLayerId == layer.id) selectedLayerId = null } }) { Text("Delete") }
                    }
                }
            }
            if (selected != null && selectedDraft != null) {
                item { Card { Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Selected element", style = MaterialTheme.typography.titleSmall)
                    Text("Object scale: " + (selectedDraft.scale * 100).roundToInt() + "%")
                    Text("Canvas zoom: " + (viewportScale * 100).roundToInt() + "%")
                    Slider(value = selectedDraft.scale.coerceIn(.5f, 2.5f), onValueChange = { value -> scope.launch { dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(scale = value)))) } }, valueRange = .5f..2.5f)
                    Text("Rotation: " + selectedDraft.rotation.roundToInt() + "°")
                    Slider(value = selectedDraft.rotation.coerceIn(-180f, 180f), onValueChange = { value -> scope.launch { dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(rotation = value)))) } }, valueRange = -180f..180f)
                    if (selected.layerType == "text") {
                        Divider()
                        Text("Typography", style = MaterialTheme.typography.titleSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Font size", Modifier.weight(1f))
                            Text(selectedDraft.fontSize.roundToInt().toString() + " sp")
                        }
                        Slider(value = selectedDraft.fontSize.coerceIn(12f, 96f), onValueChange = { v -> scope.launch {
                            dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(fontSize = v))))
                        } }, valueRange = 12f..96f)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("sans", "serif", "mono").forEach { family ->
                                FilterChip(selected = selectedDraft.fontFamily == family, onClick = {
                                    scope.launch { dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(fontFamily = family)))) }
                                }, label = { Text(family.replaceFirstChar { it.uppercase() }) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(400, 500, 700, 900).forEach { weight ->
                                FilterChip(selected = selectedDraft.fontWeight == weight, onClick = {
                                    scope.launch { dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(fontWeight = weight)))) }
                                }, label = { Text(weight.toString()) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("left", "center", "right").forEach { alignment ->
                                FilterChip(selected = selectedDraft.textAlign == alignment, onClick = {
                                    scope.launch { dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(textAlign = alignment)))) }
                                }, label = { Text(alignment.replaceFirstChar { it.uppercase() }) })
                            }
                        }
                        Text("Letter spacing: " + selectedDraft.letterSpacing.roundToInt() + " sp")
                        Slider(value = selectedDraft.letterSpacing.coerceIn(-2f, 12f), onValueChange = { v -> scope.launch {
                            dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(letterSpacing = v))))
                        } }, valueRange = -2f..12f)
                        Text("Line height: " + (selectedDraft.lineHeight * 100).roundToInt() + "%")
                        Slider(value = selectedDraft.lineHeight.coerceIn(.8f, 2f), onValueChange = { v -> scope.launch {
                            dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(lineHeight = v))))
                        } }, valueRange = .8f..2f)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0xFFFFFFFF, 0xFFFFD166, 0xFFFF6B6B, 0xFF8ED1FC, 0xFF171717).forEach { color ->
                                FilterChip(selected = selectedDraft.textColor == color, onClick = {
                                    scope.launch { dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(textColor = color)))) }
                                }, label = { Box(Modifier.size(12.dp).background(Color(color), RoundedCornerShape(50))) })
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Shadow", Modifier.weight(1f))
                            Switch(checked = selectedDraft.shadowEnabled, onCheckedChange = { enabled ->
                                scope.launch { dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(shadowEnabled = enabled)))) }
                            })
                        }
                    }
                    Row {
                        if (selected.layerType == "text") TextButton(onClick = { editedText = selectedDraft.value; editTextDialog = true }) { Text("Edit text") }
                        TextButton(onClick = { scope.launch { dao.upsertLayer(selected.copy(isVisible = !selected.isVisible)) } }) { Text(if (selected.isVisible) "Hide" else "Show") }
                        TextButton(onClick = { scope.launch { dao.upsertLayer(selected.copy(isLocked = !selected.isLocked)) } }) { Text(if (selected.isLocked) "Lock" else "Unlock") }
                    }
                    Row {
                        TextButton(onClick = { scope.launch {
                            val ordered = layers.filter { it.layerType != "background" }.sortedBy { it.position }
                            val index = ordered.indexOfFirst { it.id == selected.id }
                            if (index > 0) {
                                val above = ordered[index - 1]
                                dao.upsertLayer(selected.copy(position = above.position))
                                dao.upsertLayer(above.copy(position = selected.position))
                            }
                        } }) { Text("Move backward") }
                        TextButton(onClick = { scope.launch {
                            val ordered = layers.filter { it.layerType != "background" }.sortedBy { it.position }
                            val index = ordered.indexOfFirst { it.id == selected.id }
                            if (index >= 0 && index < ordered.lastIndex) {
                                val below = ordered[index + 1]
                                dao.upsertLayer(selected.copy(position = below.position))
                                dao.upsertLayer(below.copy(position = selected.position))
                            }
                        } }) { Text("Move forward") }
                    }
                } } }
            }
        }
    }
    if (presetDialog) AlertDialog(
        onDismissRequest = { presetDialog = false },
        title = { Text("Daily layouts") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(dailyPresets) { preset ->
                    TextButton(
                        onClick = {
                            selectedPreset = preset
                            fullBleedTemplate = preset.startsWith("Nia Liston")
                            presetDialog = false
                            scope.launch {
                                val activePage = page ?: return@launch
                                val existing = dao.getLayersOnce(activePage.id)
                                val roles = existing.filter { it.layerType == "text" }.associateBy { layer ->
                                    when {
                                        layer.name.contains("headline", true) || layer.name.contains("title", true) -> "headline"
                                        layer.name.contains("highlight", true) || layer.name.contains("subheading", true) -> "highlight"
                                        layer.name.contains("body", true) || layer.name.contains("summary", true) -> "body"
                                        layer.name.contains("source", true) || layer.name.contains("footer", true) -> "footer"
                                        else -> "other"
                                    }
                                }
                                val presetIndex = dailyPresets.indexOf(preset).coerceAtLeast(0)
                                val gradientForPreset = when (preset) {
                                    "Pastel" -> 1
                                    "Manga Focus", "Darkroom", "Archive" -> 0
                                    "Anime Update", "Spotlight" -> 2
                                    "Timeline" -> 4
                                    "Poster" -> 3
                                    else -> presetIndex % dailyGradients.size
                                }
                                gradientIndex = gradientForPreset
                                dao.upsertLayer(LayerEntity("background-" + activePage.id, activePage.id, "background", "Background", gradientForPreset.toString(), -1))
                                val isFullBleed = preset.startsWith("Nia Liston")
                                val specs = if (isFullBleed) listOf(
                                    Triple("headline", .07f, .65f), Triple("highlight", .08f, .79f),
                                    Triple("body", .10f, .91f), Triple("footer", .32f, .59f)
                                ) else when (preset) {
                                    "Minimal" -> listOf(Triple("headline", .08f, .34f), Triple("highlight", .08f, .53f), Triple("body", .08f, .68f), Triple("footer", .08f, .91f))
                                    "Timeline" -> listOf(Triple("headline", .08f, .12f), Triple("highlight", .08f, .35f), Triple("body", .08f, .53f), Triple("footer", .08f, .88f))
                                    "Typography" -> listOf(Triple("headline", .07f, .30f), Triple("highlight", .07f, .56f), Triple("body", .07f, .72f), Triple("footer", .07f, .91f))
                                    "Manga Focus", "Poster", "Spotlight" -> listOf(Triple("headline", .08f, .58f), Triple("highlight", .08f, .74f), Triple("body", .08f, .84f), Triple("footer", .08f, .94f))
                                    else -> listOf(Triple("headline", .08f, .28f), Triple("highlight", .08f, .52f), Triple("body", .08f, .68f), Triple("footer", .08f, .90f))
                                }
                                val defaults = mapOf(
                                    "headline" to "YOUR HEADLINE HERE",
                                    "highlight" to "A STORY WORTH DISCOVERING",
                                    "body" to "Add your story summary and key details here.",
                                    "footer" to "OTAKU NEWSROOM  ·  RYKO"
                                )
                                specs.forEach { (role, x, y) ->
                                    val layer = roles[role]
                                    val size = when (role) { "headline" -> if (preset == "Typography" || preset == "Poster") 42f else 34f; "highlight" -> 21f; "body" -> 15f; else -> 10f }
                                    val color = if (role == "highlight") 0xFFFFD166 else 0xFFFFFFFF
                                    if (layer != null) {
                                        val draft = readDraft(layer.payload)
                                        val next = draft.copy(x = x, y = y, fontSize = size, fontWeight = if (role == "headline") 900 else draft.fontWeight, textColor = color, textAlign = if (preset == "Spotlight" || preset == "Poster" || isFullBleed) "center" else "left")
                                        dao.upsertLayer(layer.copy(payload = writeDraft(next)))
                                    } else {
                                        val draft = LayerDraft(x, y, 1f, 0f, defaults.getValue(role), size, if (role == "headline") 900 else 700, textColor = color, textAlign = if (preset == "Spotlight" || preset == "Poster" || isFullBleed) "center" else "left")
                                        dao.upsertLayer(LayerEntity(UUID.randomUUID().toString(), activePage.id, "text", role.replaceFirstChar { it.uppercase() }, writeDraft(draft), existing.size + specs.indexOfFirst { it.first == role }))
                                    }
                                }
                                existing.filter { it.layerType == "image" }.forEach { layer ->
                                    val draft = readDraft(layer.payload)
                                    if (isFullBleed) dao.upsertLayer(layer.copy(payload = writeDraft(draft.copy(x = 0f, y = 0f, scale = 1f))))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(preset) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { presetDialog = false }) { Text("Close") } }
    )
    if (ratioDialog) AlertDialog(onDismissRequest = { ratioDialog = false }, title = { Text("Page ratio") }, text = { Column { listOf("3:4" to (1080 to 1440), "4:5" to (1080 to 1350), "1:1" to (1080 to 1080), "9:16" to (1080 to 1920), "16:9" to (1920 to 1080)).forEach { (label, size) -> TextButton(onClick = { scope.launch { page?.let { dao.upsertPage(it.copy(width = size.first, height = size.second)) } }; ratioDialog = false }) { Text(label + " · " + size.first + " × " + size.second) } } } }, confirmButton = { TextButton(onClick = { ratioDialog = false }) { Text("Close") } })
    if (gradientDialog) AlertDialog(onDismissRequest = { gradientDialog = false }, title = { Text("Canvas gradients") }, text = { Column { dailyGradients.forEachIndexed { index, item -> TextButton(onClick = { gradientIndex = index; gradientDialog = false; scope.launch { page?.let { p -> dao.upsertLayer(LayerEntity("background-" + p.id, p.id, "background", "Background", index.toString(), -1)) } } }) { Box(Modifier.size(24.dp).background(Brush.linearGradient(item.second), RoundedCornerShape(5.dp))); Spacer(Modifier.width(10.dp)); Text(item.first) } } } }, confirmButton = { TextButton(onClick = { gradientDialog = false }) { Text("Close") } })
    if (editTextDialog && selected != null && selectedDraft != null) AlertDialog(
        onDismissRequest = { editTextDialog = false },
        title = { Text("Edit text layer") },
        text = { OutlinedTextField(value = editedText, onValueChange = { editedText = it }, label = { Text("Text") }) },
        confirmButton = { Button(onClick = { scope.launch { dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(value = editedText)))) }; editTextDialog = false }) { Text("Save") } },
        dismissButton = { TextButton(onClick = { editTextDialog = false }) { Text("Cancel") } }
    )
    if (textDialog) AlertDialog(onDismissRequest = { textDialog = false }, title = { Text("Add text layer") }, text = { OutlinedTextField(value = headline, onValueChange = { headline = it }, label = { Text("Text") }) }, confirmButton = { Button(onClick = { scope.launch { page?.let { p ->
        val layer = LayerEntity(UUID.randomUUID().toString(), p.id, "text", "Text " + (layers.count { it.layerType == "text" } + 1), writeDraft(LayerDraft(.08f, .1f, 1f, 0f, headline)), layers.size)
        dao.upsertLayer(layer); selectedLayerId = layer.id
    } }; textDialog = false }) { Text("Add") } }, dismissButton = { TextButton(onClick = { textDialog = false }) { Text("Cancel") } })
}
