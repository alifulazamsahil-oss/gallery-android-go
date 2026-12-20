package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ExportPreset
import com.example.model.VaultAutoLockTimeout
import com.example.ui.GalleryUiState
import com.example.ui.components.WatercolorApertureLogo
import com.example.ui.components.WatercolorGlassCard
import com.example.ui.components.WatercolorWashBackground
import com.example.ui.theme.WatercolorTheme

/**
 * Modern categorized Settings screen built for Android Go:
 * - Adaptive Light/Deep watercolor glass cards with WCAG-safe contrast
 * - Subtle GPU-light fade/slide entrance (simplifies automatically in Low-RAM Mode)
 * - Real MediaStore permissions, App Settings shortcut, Live Camera Watcher,
 *   Vault Auto-Lock timer, Thumbnail Cache cap, Default Export Preset,
 *   and on-device Duplicate / Blurry Photo scan trigger.
 */
@Composable
fun SettingsScreen(
    uiState: GalleryUiState,
    onBack: () -> Unit,
    onRequestMediaPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onScanNow: () -> Unit,
    onSandboxImport: () -> Unit,
    onToggleAutoScanResume: (Boolean) -> Unit,
    onToggleLiveWatcher: (Boolean) -> Unit,
    onSelectAutoLockTimeout: (VaultAutoLockTimeout) -> Unit,
    onOpenChangePin: () -> Unit,
    onLockNow: () -> Unit,
    onOpenTheme: () -> Unit,
    onSelectGridColumns: (Int) -> Unit,
    onToggleLowRam: (Boolean) -> Unit,
    onSelectCacheSizeMb: (Int) -> Unit,
    onClearCache: () -> Unit,
    onSelectExportPreset: (ExportPreset) -> Unit,
    onRunQualityScan: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val tokens = WatercolorTheme.tokens
    val bridge = uiState.mediaBridgeStatus
    val lowRam = uiState.lowRamMode
    var revealed by remember { mutableStateOf(lowRam) }
    LaunchedEffect(Unit) { revealed = true }

    @Composable
    fun SettingsCardWrapper(index: Int, content: @Composable () -> Unit) {
        if (lowRam) {
            content()
        } else {
            val dur = 160 + (index * 20).coerceAtMost(80)
            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(animationSpec = tween(dur)) +
                    slideInVertically(animationSpec = tween(dur)) { it / 14 }
            ) {
                content()
            }
        }
    }

    WatercolorWashBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.topBarSurface)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .border(width = 0.75.dp, color = tokens.hairlineStroke)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = tokens.inkPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = "Permissions, Vault, Android Go & Cleanup",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkSecondary
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("settings_list"),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 14.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Media Permissions & Auto-Scan
                item(key = "sec_media") {
                    SettingsCardWrapper(index = 0) {
                        SettingsSectionCard(
                            icon = Icons.Outlined.PermMedia,
                            title = "Media Access & Auto-Scan"
                        ) {
                            val permGranted = bridge?.hasFullAccess == true
                            val permPartial = bridge?.hasPartialAccess == true
                            val badgeText = when {
                                permGranted -> "Granted"
                                permPartial -> "Limited"
                                else -> "Denied"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bridge?.bridgeModeLabel ?: "Permission Required",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokens.inkPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (bridge != null && bridge.hasAnyPermission) {
                                            "Indexed ${bridge.imageCount} photos • ${bridge.videoCount} videos"
                                        } else {
                                            bridge?.statusDetail ?: "Grant Photos & Videos access to auto-scan device folders."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.inkSecondary
                                    )
                                }
                                StatusPill(
                                    label = badgeText,
                                    highlight = permGranted || permPartial
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = if (permGranted) onScanNow else onRequestMediaPermission,
                                    enabled = !uiState.isScanningMedia,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tokens.primaryColor,
                                        contentColor = tokens.onPrimaryColor
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_grant_or_scan_button")
                                ) {
                                    if (uiState.isScanningMedia) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = tokens.onPrimaryColor
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (permGranted) Icons.Outlined.Refresh else Icons.Outlined.PermMedia,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (permGranted) "Scan Now" else "Grant Access", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onOpenAppSettings,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, tokens.hairlineStroke),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_open_app_settings_button")
                                ) {
                                    Icon(Icons.Outlined.Settings, null, tint = tokens.inkPrimary, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("App Settings", color = tokens.inkPrimary, maxLines = 1)
                                }
                            }

                            HorizontalDivider(color = tokens.hairlineStroke)

                            SettingsSwitchRow(
                                title = "Auto-Scan on Resume",
                                subtitle = "Refresh MediaStore when returning to Gallery",
                                checked = uiState.autoScanOnResume,
                                onCheckedChange = onToggleAutoScanResume,
                                testTag = "settings_switch_auto_scan"
                            )
                            SettingsSwitchRow(
                                title = "Live Camera Watcher",
                                subtitle = "Use ContentObserver for new photos & screenshots",
                                checked = uiState.liveCameraWatcher,
                                onCheckedChange = onToggleLiveWatcher,
                                testTag = "settings_switch_live_watcher"
                            )
                            OutlinedButton(
                                onClick = onSandboxImport,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, tokens.hairlineStroke),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_fallback_import_button")
                            ) {
                                Icon(Icons.Outlined.AddPhotoAlternate, null, tint = tokens.inkPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Fallback: Pick Files Manually", color = tokens.inkPrimary)
                            }
                        }
                    }
                }

                // 2. Vault & Security
                item(key = "sec_vault") {
                    SettingsCardWrapper(index = 1) {
                        SettingsSectionCard(
                            icon = Icons.Outlined.Security,
                            title = "Vault & Auto-Lock"
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Timer, null, tint = tokens.primaryTextColor, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Auto-Lock Timer",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.inkPrimary
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VaultAutoLockTimeout.entries.forEach { timeout ->
                                    SelectionChip(
                                        label = timeout.shortLabel,
                                        selected = uiState.vaultAutoLockTimeout == timeout,
                                        onClick = { onSelectAutoLockTimeout(timeout) },
                                        testTag = "autolock_${timeout.name.lowercase()}"
                                    )
                                }
                            }
                            Text(
                                text = "Vault also auto-locks whenever photos are moved in from the grid or when Gallery goes to the background.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.inkSecondary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenChangePin,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, tokens.hairlineStroke),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_change_pin_button")
                                ) {
                                    Icon(Icons.Outlined.Password, null, tint = tokens.inkPrimary, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (uiState.hasPinConfigured) "Change PIN" else "Set PIN",
                                        color = tokens.inkPrimary
                                    )
                                }
                                Button(
                                    onClick = onLockNow,
                                    enabled = uiState.hasPinConfigured,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tokens.primaryColor,
                                        contentColor = tokens.onPrimaryColor
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_lock_now_button")
                                ) {
                                    Icon(Icons.Outlined.Lock, null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Lock Now")
                                }
                            }
                        }
                    }
                }

                // 3. Appearance & Grid
                item(key = "sec_appearance") {
                    SettingsCardWrapper(index = 2) {
                        SettingsSectionCard(
                            icon = Icons.Outlined.Palette,
                            title = "Appearance & Grid"
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.glassSurface)
                                    .border(1.dp, tokens.hairlineStroke, RoundedCornerShape(16.dp))
                                    .clickable(onClick = onOpenTheme)
                                    .padding(14.dp)
                                    .testTag("settings_open_theme_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Watercolor Theme & Transparency",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokens.inkPrimary
                                    )
                                    Text(
                                        text = "${uiState.themeConfig.preset.displayName} • ${uiState.themeConfig.transparencyMode.displayName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.inkSecondary
                                    )
                                }
                                StatusPill(label = tokens.contrastBadge, highlight = true)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.GridView, null, tint = tokens.primaryTextColor, modifier = Modifier.size(18.dp))
                                Text("Grid Density", style = MaterialTheme.typography.titleSmall, color = tokens.inkPrimary)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(2 to "2 cols", 3 to "3 cols", 4 to "4 cols").forEach { (cols, label) ->
                                    SelectionChip(
                                        label = label,
                                        selected = uiState.gridColumns == cols,
                                        onClick = { onSelectGridColumns(cols) },
                                        modifier = Modifier.weight(1f),
                                        testTag = "settings_grid_$cols"
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Storage & Android Go Performance
                item(key = "sec_storage") {
                    SettingsCardWrapper(index = 3) {
                        SettingsSectionCard(
                            icon = Icons.Outlined.Storage,
                            title = "Storage & Performance"
                        ) {
                            SettingsSwitchRow(
                                title = "Low-RAM Thumbnail Mode",
                                subtitle = "240px thumbnails & reduced motion for Android Go",
                                checked = uiState.lowRamMode,
                                onCheckedChange = onToggleLowRam,
                                testTag = "settings_switch_low_ram"
                            )
                            HorizontalDivider(color = tokens.hairlineStroke)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Memory, null, tint = tokens.primaryTextColor, modifier = Modifier.size(18.dp))
                                Text("Thumbnail Cache Limit", style = MaterialTheme.typography.titleSmall, color = tokens.inkPrimary)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(16, 32, 64).forEach { mb ->
                                    SelectionChip(
                                        label = "$mb MB",
                                        selected = uiState.thumbnailCacheSizeMb == mb,
                                        onClick = { onSelectCacheSizeMb(mb) },
                                        modifier = Modifier.weight(1f),
                                        testTag = "settings_cache_${mb}mb"
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "App Media: ${uiState.storageFootprintLabel} • Cache: ${uiState.cacheFootprintLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.inkSecondary
                                )
                            }
                            OutlinedButton(
                                onClick = onClearCache,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, tokens.hairlineStroke),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_clear_cache_button")
                            ) {
                                Icon(Icons.Outlined.CleaningServices, null, tint = tokens.inkPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear Thumbnail Cache", color = tokens.inkPrimary)
                            }
                        }
                    }
                }

                // 5. Default Export Preset & Quality Cleanup
                item(key = "sec_export_cleanup") {
                    SettingsCardWrapper(index = 4) {
                        SettingsSectionCard(
                            icon = Icons.Outlined.Tune,
                            title = "Export & Smart Cleanup"
                        ) {
                            Text(
                                text = "Default Export Quality",
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.inkPrimary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ExportPreset.entries.forEach { preset ->
                                    val selected = uiState.defaultExportPreset == preset
                                    val shape = RoundedCornerShape(14.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(shape)
                                            .background(
                                                if (selected) tokens.primaryColor.copy(alpha = if (tokens.isDeepMode) 0.24f else 0.12f)
                                                else tokens.glassSurface
                                            )
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) tokens.primaryColor else tokens.hairlineStroke,
                                                shape = shape
                                            )
                                            .clickable { onSelectExportPreset(preset) }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                            .testTag("settings_export_${preset.name.lowercase()}"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(preset.label, style = MaterialTheme.typography.titleSmall, color = tokens.inkPrimary)
                                            Text(preset.detail, style = MaterialTheme.typography.labelSmall, color = tokens.inkSecondary)
                                        }
                                        Text(
                                            text = "${preset.defaultQuality}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) tokens.primaryTextColor else tokens.inkSecondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = tokens.hairlineStroke)

                            Button(
                                onClick = onRunQualityScan,
                                enabled = !uiState.isQualityScanning,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.primaryColor,
                                    contentColor = tokens.onPrimaryColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_quality_scan_button")
                            ) {
                                if (uiState.isQualityScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = tokens.onPrimaryColor
                                    )
                                } else {
                                    Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (uiState.isQualityScanning) "Scanning on device…" else "Scan Duplicates & Blurry Photos")
                            }

                            uiState.qualityScanReport?.let { report ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tokens.primaryWash.copy(alpha = 0.5f))
                                        .padding(12.dp)
                                        .testTag("settings_quality_scan_result")
                                ) {
                                    Text(
                                        text = report.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.inkPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. About card
                item(key = "sec_about") {
                    SettingsCardWrapper(index = 5) {
                        WatercolorGlassCard(
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenAbout)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                WatercolorApertureLogo(
                                    modifier = Modifier.size(40.dp),
                                    contentDescriptionText = null
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Gallery", style = MaterialTheme.typography.titleMedium, color = tokens.inkPrimary)
                                    Text(
                                        "Android Go Watercolor Edition • Tap for info",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.inkSecondary
                                    )
                                }
                                Icon(Icons.Outlined.Info, null, tint = tokens.inkSecondary)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    val tokens = WatercolorTheme.tokens
    WatercolorGlassCard(
        shape = RoundedCornerShape(24.dp),
        strong = true,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(tokens.primaryWash),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tokens.primaryTextColor, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.inkPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val tokens = WatercolorTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.inkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.onPrimaryColor,
                checkedTrackColor = tokens.primaryColor
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SelectionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val tokens = WatercolorTheme.tokens
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(
                if (selected) tokens.primaryColor.copy(alpha = if (tokens.isDeepMode) 0.28f else 0.14f)
                else tokens.glassSurface
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) tokens.primaryColor else tokens.hairlineStroke,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) tokens.primaryTextColor else tokens.inkPrimary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun StatusPill(label: String, highlight: Boolean) {
    val tokens = WatercolorTheme.tokens
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (highlight) tokens.primaryColor.copy(alpha = if (tokens.isDeepMode) 0.28f else 0.14f)
                else tokens.accentWash.copy(alpha = 0.7f)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) tokens.primaryTextColor else tokens.inkPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}
