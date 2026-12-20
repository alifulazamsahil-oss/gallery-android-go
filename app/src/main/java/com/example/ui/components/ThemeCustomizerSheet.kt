package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.TransparencyMode
import com.example.model.WatercolorPreset
import com.example.model.WatercolorThemeConfig
import com.example.ui.theme.WatercolorTheme
import kotlin.math.roundToInt

/**
 * Modern Theme & Transparency Customizer sheet.
 * Includes Light vs Deep Transparency toggle, live WCAG contrast preview badge,
 * watercolor presets, hue spectrum sliders, wash opacity (0.08..0.35), and Reset to Default.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeCustomizerSheet(
    config: WatercolorThemeConfig,
    onSelectTransparencyMode: (TransparencyMode) -> Unit,
    onSelectPreset: (WatercolorPreset) -> Unit,
    onPrimaryHueChange: (Float) -> Unit,
    onAccentHueChange: (Float) -> Unit,
    onWashOpacityChange: (Float) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tokens = WatercolorTheme.tokens

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.sheetSurface,
        scrimColor = Color.Black.copy(alpha = if (tokens.isDeepMode) 0.48f else 0.24f),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        modifier = Modifier.testTag("theme_customizer_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Theme & Transparency",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = "Auto-calibrated text contrast for every wash depth",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("theme_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close theme customizer",
                        tint = tokens.inkSecondary
                    )
                }
            }

            // Live adaptive contrast preview card
            WatercolorGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp),
                shape = RoundedCornerShape(24.dp),
                strong = true
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(106.dp)
                    ) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tokens.primaryWash, Color.Transparent),
                                center = Offset(size.width * 0.2f, size.height * 0.3f),
                                radius = size.width * 0.48f
                            ),
                            radius = size.width * 0.48f,
                            center = Offset(size.width * 0.2f, size.height * 0.3f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(tokens.accentWash, Color.Transparent),
                                center = Offset(size.width * 0.84f, size.height * 0.72f),
                                radius = size.width * 0.44f
                            ),
                            radius = size.width * 0.44f,
                            center = Offset(size.width * 0.84f, size.height * 0.72f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(106.dp)
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        WatercolorApertureLogo(
                            modifier = Modifier.size(48.dp),
                            contentDescriptionText = null
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${config.preset.displayName} • ${if (tokens.isDeepMode) "Deep" else "Light"}",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.inkPrimary
                            )
                            Text(
                                text = "Wash ${String.format("%.2f", config.washOpacity)}  •  Hue ${config.primaryHue.roundToInt()}° / ${config.accentHue.roundToInt()}°",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.inkSecondary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Contrast,
                                    contentDescription = null,
                                    tint = tokens.primaryTextColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Text contrast ${tokens.contrastBadge}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.primaryTextColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(tokens.primaryColor)
                                    .border(1.5.dp, tokens.glassStroke, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accentColor)
                                    .border(1.5.dp, tokens.glassStroke, CircleShape)
                            )
                        }
                    }
                }
            }

            // Light vs Deep Transparency toggle
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Transparency Mode",
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.inkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TransparencyModeCard(
                        mode = TransparencyMode.LIGHT,
                        selected = config.transparencyMode == TransparencyMode.LIGHT,
                        onClick = { onSelectTransparencyMode(TransparencyMode.LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                    TransparencyModeCard(
                        mode = TransparencyMode.DEEP,
                        selected = config.transparencyMode == TransparencyMode.DEEP,
                        onClick = { onSelectTransparencyMode(TransparencyMode.DEEP) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Preset selector (2x2 clean grid)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Watercolor Presets",
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.inkPrimary
                )
                val presets = WatercolorPreset.entries
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PresetCard(
                            preset = presets[0],
                            selected = config.preset == presets[0],
                            onClick = { onSelectPreset(presets[0]) },
                            modifier = Modifier.weight(1f)
                        )
                        PresetCard(
                            preset = presets[1],
                            selected = config.preset == presets[1],
                            onClick = { onSelectPreset(presets[1]) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PresetCard(
                            preset = presets[2],
                            selected = config.preset == presets[2],
                            onClick = { onSelectPreset(presets[2]) },
                            modifier = Modifier.weight(1f)
                        )
                        PresetCard(
                            preset = presets[3],
                            selected = config.preset == presets[3],
                            onClick = { onSelectPreset(presets[3]) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Hue spectrum sliders
            HueSliderControl(
                label = "Primary Wash Hue",
                value = config.primaryHue,
                onValueChange = onPrimaryHueChange,
                testTag = "slider_primary_hue"
            )
            HueSliderControl(
                label = "Accent Wash Hue",
                value = config.accentHue,
                onValueChange = onAccentHueChange,
                testTag = "slider_accent_hue"
            )

            // Wash opacity slider (0.08..0.35)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Wash Opacity",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = String.format("%.2f", config.washOpacity),
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.primaryTextColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Slider(
                    value = config.washOpacity.coerceIn(0.08f, 0.35f),
                    onValueChange = onWashOpacityChange,
                    valueRange = 0.08f..0.35f,
                    colors = SliderDefaults.colors(
                        thumbColor = tokens.primaryColor,
                        activeTrackColor = tokens.primaryColor,
                        inactiveTrackColor = tokens.primaryColor.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier.testTag("slider_wash_opacity")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("0.08 Sheer", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                    Text("0.35 Rich", style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                }
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, tokens.hairlineStroke),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("theme_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = tokens.inkPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Reset Default",
                        color = tokens.inkPrimary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primaryColor,
                        contentColor = tokens.onPrimaryColor
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("theme_done_button")
                ) {
                    Text("Done", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun TransparencyModeCard(
    mode: TransparencyMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WatercolorTheme.tokens
    val shape = RoundedCornerShape(20.dp)
    val isDeepOption = mode == TransparencyMode.DEEP
    val previewBg = if (isDeepOption) Color(0xFF1A2636) else Color(0xFFF3F7FC)
    val previewFg = if (isDeepOption) Color(0xFFF4F7FC) else Color(0xFF111827)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) tokens.primaryColor.copy(alpha = if (tokens.isDeepMode) 0.22f else 0.12f)
                else tokens.glassSurface
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) tokens.primaryColor else tokens.hairlineStroke,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("transparency_mode_${mode.name.lowercase()}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(previewBg)
                        .border(1.dp, tokens.hairlineStroke, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDeepOption) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                        contentDescription = null,
                        tint = previewFg,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(tokens.primaryColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Selected",
                            tint = tokens.onPrimaryColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isDeepOption) "Deep" else "Light",
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.inkPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (isDeepOption) "Richer frosted glass" else "Airy translucent wash",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PresetCard(
    preset: WatercolorPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WatercolorTheme.tokens
    val isPaperInk = preset == WatercolorPreset.PAPER_INK
    val swatchA = remember(preset) {
        Color.hsl(preset.primaryHue, if (isPaperInk) 0.18f else 0.56f, 0.56f)
    }
    val swatchB = remember(preset) {
        Color.hsl(preset.accentHue, if (isPaperInk) 0.24f else 0.56f, 0.66f)
    }
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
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
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("preset_${preset.name.lowercase()}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(swatchA.copy(alpha = 0.88f))
                            .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(swatchB.copy(alpha = 0.88f))
                            .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(tokens.primaryColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Selected",
                            tint = tokens.onPrimaryColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            Column {
                Text(
                    text = preset.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.inkPrimary,
                    maxLines = 1
                )
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HueSliderControl(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    val tokens = WatercolorTheme.tokens
    val spectrumColors = remember {
        (0..12).map { step -> Color.hsl(step * 30f % 360f, 0.62f, 0.62f) }
    }
    val thumbColor = remember(value, tokens.isDeepMode) {
        Color.hsl(((value % 360f) + 360f) % 360f, 0.62f, if (tokens.isDeepMode) 0.64f else 0.44f)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = tokens.inkPrimary
            )
            Text(
                text = "${value.roundToInt()}°",
                style = MaterialTheme.typography.labelMedium,
                color = thumbColor,
                fontWeight = FontWeight.SemiBold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(10.dp)
            ) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(spectrumColors),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
            Slider(
                value = value.coerceIn(0f, 360f),
                onValueChange = onValueChange,
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(
                    thumbColor = thumbColor,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
