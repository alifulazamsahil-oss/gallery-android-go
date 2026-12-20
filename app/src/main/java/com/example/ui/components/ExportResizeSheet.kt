package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ExportPreset
import com.example.model.PhotoEditState
import com.example.model.PhotoItem
import com.example.ui.theme.WatercolorTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportResizeSheet(
    photo: PhotoItem,
    edits: PhotoEditState,
    isExporting: Boolean,
    defaultPreset: ExportPreset = ExportPreset.WHATSAPP,
    onExport: (maxDimension: Int, jpegQuality: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tokens = WatercolorTheme.tokens
    var selectedPreset by remember(defaultPreset) { mutableStateOf(defaultPreset) }
    var quality by remember(defaultPreset) { mutableIntStateOf(defaultPreset.defaultQuality) }

    val (outW, outH) = remember(photo.width, photo.height, edits.rotationDegrees, edits.cropAspect, edits.cropRect, selectedPreset) {
        val rawW = if (edits.rotationDegrees % 180 != 0) photo.height else photo.width
        val rawH = if (edits.rotationDegrees % 180 != 0) photo.width else photo.height
        val effW = if (!edits.cropRect.isFullFrame) (rawW * edits.cropRect.width) else rawW.toFloat()
        val effH = if (!edits.cropRect.isFullFrame) (rawH * edits.cropRect.height) else rawH.toFloat()
        val targetAspect = if (!edits.cropRect.isFullFrame) {
            (effW / effH.coerceAtLeast(1f))
        } else {
            edits.cropAspect.ratio ?: (rawW.toFloat() / rawH.toFloat().coerceAtLeast(1f))
        }
        val maxD = selectedPreset.maxDimension
        if (targetAspect >= 1f) {
            val w = minOf(maxD, maxOf(effW.roundToInt(), 1))
            w to (w / targetAspect).roundToInt().coerceAtLeast(1)
        } else {
            val h = minOf(maxD, maxOf(effH.roundToInt(), 1))
            (h * targetAspect).roundToInt().coerceAtLeast(1) to h
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.sheetSurface,
        scrimColor = Color.Black.copy(alpha = if (tokens.isDeepMode) 0.48f else 0.24f),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        modifier = Modifier.testTag("export_resize_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "Share / Export Resize",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.inkPrimary
                )
                Text(
                    text = "Output: ${outW}×${outH} px (aspect ratio preserved)",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.primaryTextColor,
                    fontWeight = FontWeight.Medium
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportPreset.entries.forEach { preset ->
                    val selected = preset == selectedPreset
                    val shape = RoundedCornerShape(18.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(
                                if (selected) tokens.primaryColor.copy(alpha = if (tokens.isDeepMode) 0.22f else 0.12f)
                                else tokens.glassSurface
                            )
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) tokens.primaryColor else tokens.hairlineStroke,
                                shape = shape
                            )
                            .clickable {
                                selectedPreset = preset
                                quality = preset.defaultQuality
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.inkPrimary
                                )
                                Text(
                                    text = preset.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.inkSecondary
                                )
                            }
                            Text(
                                text = "${preset.defaultQuality}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) tokens.primaryTextColor else tokens.inkSecondary
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "JPEG Compression Quality",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = "$quality%",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.primaryTextColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = quality.toFloat(),
                    onValueChange = { quality = it.roundToInt() },
                    valueRange = 45f..95f,
                    colors = SliderDefaults.colors(
                        thumbColor = tokens.primaryColor,
                        activeTrackColor = tokens.primaryColor,
                        inactiveTrackColor = tokens.primaryColor.copy(alpha = 0.22f)
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, tokens.hairlineStroke),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Cancel", color = tokens.inkPrimary)
                }
                Button(
                    onClick = { onExport(selectedPreset.maxDimension, quality) },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primaryColor,
                        contentColor = tokens.onPrimaryColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_resize_confirm")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = tokens.onPrimaryColor
                        )
                    } else {
                        Icon(Icons.Outlined.Download, null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export Copy")
                }
            }
        }
    }
}
