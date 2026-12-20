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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.WatercolorTheme

/**
 * Grid Layout picker sheet (2, 3, or 4 columns) launched from the top-right three-dot menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GridLayoutSheet(
    currentColumns: Int,
    onSelectColumns: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = WatercolorTheme.tokens
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = tokens.sheetSurface,
        scrimColor = Color.Black.copy(alpha = if (tokens.isDeepMode) 0.48f else 0.24f),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        modifier = Modifier.testTag("grid_layout_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GridView,
                        contentDescription = null,
                        tint = tokens.primaryColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Grid Layout",
                            style = MaterialTheme.typography.headlineSmall,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = "Choose photo density for compact viewing",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = tokens.inkSecondary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(2 to "Cozy", 3 to "Balanced", 4 to "Compact").forEach { (cols, label) ->
                    val selected = cols == currentColumns
                    val shape = RoundedCornerShape(20.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(
                                if (selected) tokens.primaryColor.copy(alpha = if (tokens.isDeepMode) 0.24f else 0.12f)
                                else tokens.glassSurface
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) tokens.primaryColor else tokens.hairlineStroke,
                                shape = shape
                            )
                            .clickable {
                                onSelectColumns(cols)
                                onDismiss()
                            }
                            .padding(vertical = 16.dp, horizontal = 8.dp)
                            .testTag("grid_option_$cols"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Miniature grid graphic
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            repeat(2) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    repeat(cols) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (cols == 4) 10.dp else if (cols == 3) 13.dp else 18.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(
                                                    if (selected) tokens.primaryColor
                                                    else tokens.inkSecondary.copy(alpha = 0.35f)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$cols cols",
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.inkPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.inkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Storage & Performance sheet with Low-RAM thumbnail toggle and Coil cache clear control.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoragePerformanceSheet(
    photoCount: Int,
    storageFootprint: String,
    lowRamMode: Boolean,
    onToggleLowRam: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = WatercolorTheme.tokens
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = tokens.sheetSurface,
        scrimColor = Color.Black.copy(alpha = if (tokens.isDeepMode) 0.48f else 0.24f),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        modifier = Modifier.testTag("storage_performance_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Storage & Performance",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.inkPrimary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = tokens.inkSecondary)
                }
            }

            WatercolorGlassCard(shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(tokens.primaryWash),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Storage, null, tint = tokens.primaryTextColor, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "App Media Storage",
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = "$photoCount indexed items  •  $storageFootprint on device",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                }
            }

            WatercolorGlassCard(shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(tokens.accentWash.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Memory, null, tint = tokens.accentTextColor, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Low-RAM Thumbnail Mode",
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = "Caps grid thumbnails at 240px and skips crossfades for Android Go",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                    Switch(
                        checked = lowRamMode,
                        onCheckedChange = onToggleLowRam,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = tokens.onPrimaryColor,
                            checkedTrackColor = tokens.primaryColor
                        ),
                        modifier = Modifier.testTag("low_ram_mode_switch")
                    )
                }
            }

            Button(
                onClick = onClearCache,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.primaryColor,
                    contentColor = tokens.onPrimaryColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("clear_cache_button")
            ) {
                Icon(Icons.Outlined.CleaningServices, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Clear Thumbnail Cache")
            }
        }
    }
}

/**
 * Security quick-action sheet launched from the top-right three-dot menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityMenuSheet(
    hasPinConfigured: Boolean,
    isLocked: Boolean,
    onOpenLockedFolder: () -> Unit,
    onSetOrChangePin: () -> Unit,
    onToggleLock: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = WatercolorTheme.tokens
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = tokens.sheetSurface,
        scrimColor = Color.Black.copy(alpha = if (tokens.isDeepMode) 0.48f else 0.24f),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        modifier = Modifier.testTag("security_menu_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Security / Change PIN",
                style = MaterialTheme.typography.headlineSmall,
                color = tokens.inkPrimary
            )
            Text(
                text = when {
                    !hasPinConfigured -> "No PIN configured yet. Set one to protect your Locked Folder."
                    isLocked -> "Locked Folder is secured behind your salted SHA-256 PIN."
                    else -> "Locked Folder is currently unlocked."
                },
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSetOrChangePin()
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, tokens.hairlineStroke),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("security_sheet_change_pin")
            ) {
                Icon(Icons.Outlined.Password, null, tint = tokens.inkPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasPinConfigured) "Change PIN or Password" else "Set Up PIN or Password",
                    color = tokens.inkPrimary
                )
            }

            if (hasPinConfigured) {
                Button(
                    onClick = {
                        onDismiss()
                        onToggleLock()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primaryColor,
                        contentColor = tokens.onPrimaryColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("security_sheet_lock_toggle")
                ) {
                    Icon(
                        imageVector = if (isLocked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isLocked) "Unlock Vault Now" else "Re-Lock Private Folder")
                }
            }

            TextButton(
                onClick = {
                    onDismiss()
                    onOpenLockedFolder()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Locked Folder", color = tokens.primaryTextColor)
            }
        }
    }
}

/**
 * Clean frosted About Gallery dialog featuring the Watercolor Aperture logo.
 */
@Composable
fun AboutGalleryDialog(onDismiss: () -> Unit) {
    val tokens = WatercolorTheme.tokens
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.sheetSurface,
        titleContentColor = tokens.inkPrimary,
        textContentColor = tokens.inkSecondary,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WatercolorApertureLogo(
                    modifier = Modifier.size(64.dp),
                    contentDescriptionText = "Gallery Watercolor Aperture logo"
                )
                Text(
                    text = "Gallery",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.inkPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Version 1.0 • Android Go Watercolor Edition",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.primaryTextColor,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Lightweight translucent photo gallery featuring adaptive WCAG text contrast, non-destructive editing, and a swipe-activated Locked Folder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.primaryColor,
                    contentColor = tokens.onPrimaryColor
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("about_close_button")
            ) {
                Text("Close")
            }
        }
    )
}

/**
 * Permission onboarding sheet for the native AndroidMediaBridge MediaStore auto-scan hook.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaBridgeOnboardingSheet(
    status: com.example.media.MediaBridgeStatus?,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onSandboxImport: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = WatercolorTheme.tokens
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = tokens.sheetSurface,
        scrimColor = Color.Black.copy(alpha = if (tokens.isDeepMode) 0.48f else 0.24f),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        modifier = Modifier.testTag("media_bridge_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (status?.hasAnyPermission == true) "Auto-Scan Status" else "Grant Media Access",
                style = MaterialTheme.typography.headlineSmall,
                color = tokens.inkPrimary
            )
            WatercolorGlassCard(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = status?.bridgeModeLabel ?: "Permission Required",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.primaryTextColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = status?.statusDetail
                            ?: "Allow Photos & Videos access so Gallery automatically indexes your camera roll, screenshots, and videos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                    if (status != null && status.hasAnyPermission) {
                        Text(
                            text = "Indexed ${status.imageCount} photos • ${status.videoCount} videos",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.primaryTextColor,
                            fontWeight = FontWeight.Medium
                        )
                    } else if (status != null) {
                        Text(
                            text = "Permissions: ${status.requiredPermissions.joinToString(", ") { it.substringAfterLast('.') }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkSecondary
                        )
                    }
                }
            }
            if (status?.hasFullAccess != true) {
                Button(
                    onClick = {
                        onDismiss()
                        onRequestPermission()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primaryColor,
                        contentColor = tokens.onPrimaryColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("media_bridge_grant_button")
                ) {
                    Text("Grant Photos & Videos Access")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenAppSettings()
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, tokens.hairlineStroke),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("App Settings", color = tokens.inkPrimary)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSandboxImport()
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, tokens.hairlineStroke),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("media_bridge_sandbox_import_button")
                ) {
                    Text("Pick Manually", color = tokens.inkPrimary)
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Not Now", color = tokens.inkSecondary)
            }
        }
    }
}

