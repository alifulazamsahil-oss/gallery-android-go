package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CropAspect
import com.example.model.DrawStroke
import com.example.model.NormalizedPoint
import com.example.model.PhotoEditState
import com.example.model.PhotoFilter
import com.example.model.PhotoItem
import com.example.model.TextStamp
import com.example.ui.components.GalleryPhotoImage
import com.example.ui.theme.EditorPalette
import com.example.ui.theme.WatercolorTheme
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt

private enum class EditorTool(val label: String) {
    ADJUST("Adjust"),
    FILTERS("Filters"),
    CROP("Crop"),
    DRAW("Draw"),
    TEXT("Text")
}

private enum class AdjustParam(val label: String, val range: ClosedFloatingPointRange<Float>) {
    BRIGHTNESS("Brightness", -1f..1f),
    CONTRAST("Contrast", 0.5f..1.6f),
    SATURATION("Saturation", 0f..2f),
    WARMTH("Warmth", -1f..1f),
    VIGNETTE("Vignette", 0f..1f)
}

/**
 * Lightweight non-destructive photo editor modal.
 * Preview runs purely with GPU ColorMatrix + Compose Canvas overlays;
 * original image stays untouched until the user chooses "Export Copy".
 */
@Composable
fun PhotoEditorScreen(
    photo: PhotoItem,
    isExporting: Boolean,
    onSaveRecipe: (PhotoEditState) -> Unit,
    onExportCopy: (PhotoEditState) -> Unit,
    onClose: () -> Unit
) {
    val tokens = WatercolorTheme.tokens
    var draft by remember(photo.id) { mutableStateOf(photo.edits) }
    var activeTool by remember { mutableStateOf(EditorTool.ADJUST) }
    var activeParam by remember { mutableStateOf(AdjustParam.BRIGHTNESS) }
    var brushColor by remember { mutableStateOf(EditorPalette[2]) }
    var brushRatio by remember { mutableFloatStateOf(0.012f) }
    var activeStrokePoints by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    var showTextDialog by remember { mutableStateOf(false) }

    val baseAspect = remember(photo.width, photo.height, draft.rotationDegrees) {
        val raw = (photo.width.toFloat() / photo.height.toFloat()).coerceIn(0.55f, 1.85f)
        val rotated = draft.rotationDegrees % 180 != 0
        if (rotated) 1f / raw else raw
    }
    val displayAspect = draft.cropAspect.ratio ?: baseAspect

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E131B))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("editor_close_button")
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close editor", tint = Color.White)
                }
                Text(
                    text = "Edit",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = { draft = PhotoEditState() },
                    enabled = draft.hasEdits,
                    modifier = Modifier.testTag("editor_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        tint = if (draft.hasEdits) Color.White else Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Reset",
                        color = if (draft.hasEdits) Color.White else Color.White.copy(alpha = 0.35f)
                    )
                }
                Button(
                    onClick = { onSaveRecipe(draft) },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryColor),
                    modifier = Modifier
                        .height(48.dp)
                        .padding(end = 6.dp)
                        .testTag("editor_save_button")
                ) {
                    Text("Save", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Live non-destructive canvas stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(displayAspect.coerceIn(0.6f, 1.8f))
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1A222E))
                        .pointerInput(activeTool, brushColor, brushRatio) {
                            if (activeTool != EditorTool.DRAW) return@pointerInput
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val pt = NormalizedPoint(
                                        (offset.x / size.width).coerceIn(0f, 1f),
                                        (offset.y / size.height).coerceIn(0f, 1f)
                                    )
                                    activeStrokePoints = listOf(pt)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val pt = NormalizedPoint(
                                        (change.position.x / size.width).coerceIn(0f, 1f),
                                        (change.position.y / size.height).coerceIn(0f, 1f)
                                    )
                                    activeStrokePoints = activeStrokePoints + pt
                                },
                                onDragEnd = {
                                    if (activeStrokePoints.size >= 2) {
                                        val newStroke = DrawStroke(
                                            points = activeStrokePoints,
                                            colorArgb = brushColor.toArgb().toLong() and 0xFFFFFFFFL,
                                            strokeWidthRatio = brushRatio
                                        )
                                        draft = draft.copy(strokes = draft.strokes + newStroke)
                                    }
                                    activeStrokePoints = emptyList()
                                },
                                onDragCancel = {
                                    activeStrokePoints = emptyList()
                                }
                            )
                        }
                ) {
                    GalleryPhotoImage(
                        photo = photo,
                        contentDescription = photo.title,
                        contentScale = ContentScale.Crop,
                        thumbnailMaxPx = 1200,
                        editsOverride = draft,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Vignette preview overlay
                    if (draft.vignette > 0.01f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = (draft.vignette * 0.72f).coerceIn(0f, 0.75f))
                                    ),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = maxOf(size.width, size.height) * 0.72f
                                )
                            )
                        }
                    }

                    // Draw strokes preview overlay
                    if (draft.strokes.isNotEmpty() || activeStrokePoints.isNotEmpty()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val minSide = min(size.width, size.height)
                            val allStrokes = if (activeStrokePoints.size >= 2) {
                                draft.strokes + DrawStroke(
                                    points = activeStrokePoints,
                                    colorArgb = brushColor.toArgb().toLong() and 0xFFFFFFFFL,
                                    strokeWidthRatio = brushRatio
                                )
                            } else {
                                draft.strokes
                            }
                            allStrokes.forEach { stroke ->
                                if (stroke.points.size >= 2) {
                                    val p = Path().apply {
                                        val first = stroke.points.first()
                                        moveTo(first.x * size.width, first.y * size.height)
                                        for (i in 1 until stroke.points.size) {
                                            val pt = stroke.points[i]
                                            lineTo(pt.x * size.width, pt.y * size.height)
                                        }
                                    }
                                    drawPath(
                                        path = p,
                                        color = Color(stroke.colorArgb.toInt()),
                                        style = Stroke(
                                            width = (stroke.strokeWidthRatio * minSide).coerceAtLeast(3f),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Text stamps preview overlay
                    draft.textStamps.forEach { stamp ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stamp.text,
                                color = Color(stamp.colorArgb.toInt()),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .background(Color.Black.copy(alpha = 0.24f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Bottom tool panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF161D28))
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Tool-specific controls
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(106.dp)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (activeTool) {
                        EditorTool.ADJUST -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AdjustParam.entries.forEach { param ->
                                        val selected = param == activeParam
                                        Box(
                                            modifier = Modifier
                                                .height(36.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(
                                                    if (selected) tokens.primaryColor else Color.White.copy(alpha = 0.08f)
                                                )
                                                .clickable { activeParam = param }
                                                .padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = param.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                val currentValue = when (activeParam) {
                                    AdjustParam.BRIGHTNESS -> draft.brightness
                                    AdjustParam.CONTRAST -> draft.contrast
                                    AdjustParam.SATURATION -> draft.saturation
                                    AdjustParam.WARMTH -> draft.warmth
                                    AdjustParam.VIGNETTE -> draft.vignette
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Slider(
                                        value = currentValue,
                                        onValueChange = { v ->
                                            draft = when (activeParam) {
                                                AdjustParam.BRIGHTNESS -> draft.copy(brightness = v)
                                                AdjustParam.CONTRAST -> draft.copy(contrast = v)
                                                AdjustParam.SATURATION -> draft.copy(saturation = v)
                                                AdjustParam.WARMTH -> draft.copy(warmth = v)
                                                AdjustParam.VIGNETTE -> draft.copy(vignette = v)
                                            }
                                        },
                                        valueRange = activeParam.range,
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color.White,
                                            activeTrackColor = tokens.primaryColor,
                                            inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = String.format("%.2f", currentValue),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.width(38.dp)
                                    )
                                }
                            }
                        }

                        EditorTool.FILTERS -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PhotoFilter.entries.forEach { filter ->
                                    val selected = draft.filter == filter
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clickable { draft = draft.copy(filter = filter) }
                                            .testTag("filter_${filter.name.lowercase()}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) tokens.primaryColor else Color.White.copy(alpha = 0.25f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                        ) {
                                            GalleryPhotoImage(
                                                photo = photo,
                                                contentDescription = filter.displayName,
                                                contentScale = ContentScale.Crop,
                                                thumbnailMaxPx = 140,
                                                editsOverride = PhotoEditState(filter = filter),
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Text(
                                            text = filter.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.65f)
                                        )
                                    }
                                }
                            }
                        }

                        EditorTool.CROP -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CropAspect.entries.forEach { aspect ->
                                        val selected = draft.cropAspect == aspect
                                        OutlinedButton(
                                            onClick = { draft = draft.copy(cropAspect = aspect) },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) tokens.primaryColor else Color.White.copy(alpha = 0.22f)
                                            ),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = if (selected) tokens.primaryColor.copy(alpha = 0.25f) else Color.Transparent,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier.height(40.dp)
                                        ) {
                                            Text(aspect.displayName, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            draft = draft.copy(rotationDegrees = (draft.rotationDegrees + 90) % 360)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        modifier = Modifier.weight(1f).height(44.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.RotateRight, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("90°")
                                    }
                                    OutlinedButton(
                                        onClick = { draft = draft.copy(flipHorizontal = !draft.flipHorizontal) },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        modifier = Modifier.weight(1f).height(44.dp)
                                    ) {
                                        Icon(Icons.Outlined.Flip, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Flip H")
                                    }
                                    OutlinedButton(
                                        onClick = { draft = draft.copy(flipVertical = !draft.flipVertical) },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        modifier = Modifier.weight(1f).height(44.dp)
                                    ) {
                                        Text("Flip V")
                                    }
                                }
                            }
                        }

                        EditorTool.DRAW -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        EditorPalette.take(6).forEach { swatch ->
                                            val selected = swatch == brushColor
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch)
                                                    .border(
                                                        width = if (selected) 2.5.dp else 1.dp,
                                                        color = if (selected) tokens.primaryColor else Color.White.copy(alpha = 0.5f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable { brushColor = swatch }
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                if (draft.strokes.isNotEmpty()) {
                                                    draft = draft.copy(strokes = draft.strokes.dropLast(1))
                                                }
                                            },
                                            enabled = draft.strokes.isNotEmpty()
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Outlined.Undo,
                                                contentDescription = "Undo stroke",
                                                tint = Color.White
                                            )
                                        }
                                        IconButton(
                                            onClick = { draft = draft.copy(strokes = emptyList()) },
                                            enabled = draft.strokes.isNotEmpty()
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Clear strokes",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Drag across the photo above to annotate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            }
                        }

                        EditorTool.TEXT -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { showTextDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = tokens.primaryColor),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("editor_add_text_button")
                                ) {
                                    Icon(Icons.Outlined.TextFields, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Text Stamp")
                                }
                                if (draft.textStamps.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { draft = draft.copy(textStamps = emptyList()) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Clear (${draft.textStamps.size})")
                                    }
                                }
                            }
                        }
                    }
                }

                // Tool bar tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    EditorTool.entries.forEach { tool ->
                        val selected = tool == activeTool
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) tokens.primaryColor.copy(alpha = 0.25f) else Color.Transparent)
                                .clickable { activeTool = tool }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("editor_tool_${tool.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = when (tool) {
                                    EditorTool.ADJUST -> Icons.Outlined.Tune
                                    EditorTool.FILTERS -> Icons.Outlined.AutoFixHigh
                                    EditorTool.CROP -> Icons.Outlined.Crop
                                    EditorTool.DRAW -> Icons.Outlined.Draw
                                    EditorTool.TEXT -> Icons.Outlined.TextFields
                                },
                                contentDescription = tool.label,
                                tint = if (selected) Color.White else Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = tool.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }
                }

                // Export Copy bar
                OutlinedButton(
                    onClick = { onExportCopy(draft) },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(48.dp)
                        .testTag("editor_export_copy_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Exporting copy…")
                    } else {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export Copy to Gallery")
                    }
                }
            }
        }
    }

    if (showTextDialog) {
        var textValue by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            title = { Text("Add Text Annotation") },
            text = {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it.take(40) },
                    label = { Text("Caption text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = textValue.trim()
                        if (trimmed.isNotEmpty()) {
                            draft = draft.copy(
                                textStamps = draft.textStamps + TextStamp(
                                    id = UUID.randomUUID().toString(),
                                    text = trimmed,
                                    x = 0.5f,
                                    y = 0.5f,
                                    colorArgb = brushColor.toArgb().toLong() and 0xFFFFFFFFL
                                )
                            )
                        }
                        showTextDialog = false
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTextDialog = false }) { Text("Cancel") }
            }
        )
    }
}
