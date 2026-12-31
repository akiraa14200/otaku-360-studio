package com.ryko.otakupagestudio.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ryko.otakupagestudio.data.LayerEntity
import com.ryko.otakupagestudio.data.PageEntity
import com.ryko.otakupagestudio.data.StudioDatabase
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt

private val dailyPresets = listOf("Breaking", "Minimal", "Editorial", "Darkroom", "Pastel", "Manga Focus", "Anime Update", "Spotlight", "Timeline", "Poster", "Typography", "Archive")
private val dailyGradients = listOf(
    "Midnight" to listOf(Color(0xFF111827), Color(0xFF374151)),
    "Sakura" to listOf(Color(0xFF4C1D3D), Color(0xFFE9A6B8)),
    "Ocean" to listOf(Color(0xFF082F49), Color(0xFF0E7490)),
    "Sunset" to listOf(Color(0xFF7C2D12), Color(0xFFEA580C)),
    "Violet" to listOf(Color(0xFF312E81), Color(0xFF9333EA)),
    "Paper" to listOf(Color(0xFFF1E8D7), Color(0xFFB9A88D))
)
private data class LayerDraft(val x: Float, val y: Float, val scale: Float, val rotation: Float, val value: String)
private fun readDraft(raw: String): LayerDraft = try {
    val j = JSONObject(raw)
    LayerDraft(j.optDouble("x", .08).toFloat(), j.optDouble("y", .1).toFloat(), j.optDouble("scale", 1.0).toFloat(), j.optDouble("rotation", 0.0).toFloat(), j.optString("value", raw))
} catch (_: Exception) { LayerDraft(.08f, .1f, 1f, 0f, raw) }
private fun writeDraft(d: LayerDraft): String = JSONObject().put("x", d.x).put("y", d.y).put("scale", d.scale).put("rotation", d.rotation).put("value", d.value).toString()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyEditorScreen(projectId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember(context) { StudioDatabase.get(context).projectDao() }
    val scope = rememberCoroutineScope()
    val pages by dao.observePages(projectId).collectAsState(initial = emptyList())
    var pageId by remember { mutableStateOf<String?>(null) }
    var selectedPreset by remember { mutableStateOf("Editorial") }
    var selectedLayerId by remember { mutableStateOf<String?>(null) }
    var headline by remember { mutableStateOf("Your headline here") }
    var textDialog by remember { mutableStateOf(false) }
    var editTextDialog by remember { mutableStateOf(false) }
    var editedText by remember { mutableStateOf("") }
    var presetDialog by remember { mutableStateOf(false) }
    var ratioDialog by remember { mutableStateOf(false) }
    var gradientDialog by remember { mutableStateOf(false) }
    var gradientIndex by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val page = pages.firstOrNull { it.id == pageId }
    LaunchedEffect(pages) { if (pageId == null || pages.none { it.id == pageId }) pageId = pages.firstOrNull()?.id }
    val layers by if (page != null) dao.observeLayers(page.id).collectAsState(initial = emptyList()) else remember { mutableStateOf(emptyList()) }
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
                    Box(Modifier.width(canvasWidth).height(canvasHeight).background(Brush.linearGradient(dailyGradients[gradientIndex].second), RoundedCornerShape(8.dp))) {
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
                                    AsyncImage(model = draft.value, contentDescription = layer.name, modifier = Modifier.width((canvasWidth * .42f * draft.scale).coerceIn(64.dp, canvasWidth * .82f)).height((canvasWidth * .5f * draft.scale).coerceIn(72.dp, canvasWidth)))
                                } else {
                                    Text(draft.value, color = if (gradientIndex == 5) Color(0xFF28231D) else Color.White, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.width(canvasWidth * .78f))
                                }
                            }
                        }
                        if (layers.none { it.layerType != "background" && it.isVisible }) {
                            Text("YOUR STORY STARTS HERE", color = Color.White, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.align(Alignment.Center).padding(24.dp))
                        }
                    }
                }
                Text((page?.width ?: 1080).toString() + " × " + (page?.height ?: 1350) + " px · " + layers.size + " layers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Text("Scale: " + (selectedDraft.scale * 100).roundToInt() + "%")
                    Text("Scale: " + (selectedDraft.scale * 100).roundToInt() + "%")
                    Slider(value = selectedDraft.scale.coerceIn(.5f, 2.5f), onValueChange = { value -> scope.launch { dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(scale = value)))) } }, valueRange = .5f..2.5f)
                    Text("Rotation: " + selectedDraft.rotation.roundToInt() + "°")
                    Slider(value = selectedDraft.rotation.coerceIn(-180f, 180f), onValueChange = { value -> scope.launch { dao.upsertLayer(selected.copy(payload = writeDraft(selectedDraft.copy(rotation = value)))) } }, valueRange = -180f..180f)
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
    if (presetDialog) AlertDialog(onDismissRequest = { presetDialog = false }, title = { Text("Daily presets") }, text = { LazyColumn { items(dailyPresets) { p -> TextButton(onClick = { selectedPreset = p; presetDialog = false }, modifier = Modifier.fillMaxWidth()) { Text(p) } } } }, confirmButton = { TextButton(onClick = { presetDialog = false }) { Text("Close") } })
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
