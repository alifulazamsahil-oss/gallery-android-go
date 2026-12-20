package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileDownloadDone
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.WatercolorThemeConfig
import com.example.ui.DuplicateGroup
import com.example.ui.QuickCollectionFilter
import com.example.ui.components.WatercolorGlassCard
import com.example.ui.theme.WatercolorTheme

@Composable
fun CollectionsScreen(
    favoriteCount: Int,
    exportedCount: Int,
    screenshotCount: Int,
    duplicateGroups: List<DuplicateGroup>,
    hasPinConfigured: Boolean,
    isAppLocked: Boolean,
    themeConfig: WatercolorThemeConfig,
    onSelectQuickFilter: (QuickCollectionFilter) -> Unit,
    onOpenPrivateFolder: () -> Unit,
    onOpenThemeCustomizer: () -> Unit,
    onSetOrChangePin: () -> Unit,
    onToggleLock: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val tokens = WatercolorTheme.tokens

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 28.dp
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(modifier = Modifier.padding(bottom = 2.dp)) {
            Text(
                text = "Collections",
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.inkPrimary
            )
            Text(
                text = "Quick filters, utilities, theme & security",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
        }

        // Quick filter tiles (2x2 including Locked Folder shortcut)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CollectionSummaryCard(
                title = "Favorites",
                subtitle = "$favoriteCount ${if (favoriteCount == 1) "photo" else "photos"}",
                icon = Icons.Outlined.FavoriteBorder,
                tint = tokens.accentTextColor,
                onClick = { onSelectQuickFilter(QuickCollectionFilter.FAVORITES) },
                modifier = Modifier.weight(1f),
                testTag = "collection_favorites"
            )
            CollectionSummaryCard(
                title = "Exports",
                subtitle = "$exportedCount ${if (exportedCount == 1) "copy" else "copies"}",
                icon = Icons.Outlined.FileDownloadDone,
                tint = tokens.primaryTextColor,
                onClick = { onSelectQuickFilter(QuickCollectionFilter.EXPORTS) },
                modifier = Modifier.weight(1f),
                testTag = "collection_exports"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CollectionSummaryCard(
                title = "Screenshots",
                subtitle = "$screenshotCount ${if (screenshotCount == 1) "item" else "items"}",
                icon = Icons.Outlined.Screenshot,
                tint = tokens.primaryTextColor,
                onClick = { onSelectQuickFilter(QuickCollectionFilter.SCREENSHOTS) },
                modifier = Modifier.weight(1f),
                testTag = "collection_screenshots"
            )
            CollectionSummaryCard(
                title = "Locked Folder",
                subtitle = if (!hasPinConfigured) "Setup PIN" else if (isAppLocked) "Locked" else "Unlocked",
                icon = if (isAppLocked || !hasPinConfigured) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                tint = tokens.accentTextColor,
                onClick = onOpenPrivateFolder,
                modifier = Modifier.weight(1f),
                testTag = "collection_private_shortcut"
            )
        }

        // Similar-name detector (public photos only)
        WatercolorGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("duplicate_detector_card"),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.accentWash.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        tint = tokens.accentTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Similar-Name Detector",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.inkPrimary
                    )
                    if (duplicateGroups.isEmpty()) {
                        Text(
                            text = "No duplicate or similar photo names found in your public timeline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    } else {
                        Text(
                            text = "${duplicateGroups.size} similar-name ${if (duplicateGroups.size == 1) "group" else "groups"} detected:",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                        duplicateGroups.take(3).forEach { group ->
                            Text(
                                text = "• \"${group.key}\" (${group.photos.size} items)",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.primaryTextColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Security & PIN Settings Card
        WatercolorGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("security_settings_card"),
            shape = RoundedCornerShape(24.dp),
            strong = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(tokens.primaryWash),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = null,
                            tint = tokens.primaryTextColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Security & PIN",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = when {
                                !hasPinConfigured -> "No PIN set yet"
                                isAppLocked -> "Protected & locked (SHA-256 salted)"
                                else -> "Protected & unlocked"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSetOrChangePin,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, tokens.hairlineStroke),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_change_pin_button")
                    ) {
                        Text(
                            text = if (hasPinConfigured) "Change PIN" else "Set PIN",
                            color = tokens.inkPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    if (hasPinConfigured) {
                        Button(
                            onClick = onToggleLock,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.primaryColor,
                                contentColor = tokens.onPrimaryColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_lock_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isAppLocked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isAppLocked) "Unlock" else "Lock Now")
                        }
                    }
                }
                Text(
                    text = "Tip: swipe left-to-right on Photos or across the bottom bar to open Locked Folder.",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
            }
        }

        // Theme & Transparency entry card
        WatercolorGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenThemeCustomizer)
                .testTag("collections_theme_card"),
            shape = RoundedCornerShape(24.dp),
            strong = true
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(tokens.primaryWash),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = null,
                        tint = tokens.primaryTextColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Theme & Transparency",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = "${themeConfig.preset.displayName} • ${if (tokens.isDeepMode) "Deep" else "Light"} • ${tokens.contrastBadge}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy((-6).dp),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(tokens.primaryColor)
                            .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(tokens.accentColor)
                            .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = "Open Theme & Transparency",
                    tint = tokens.inkSecondary
                )
            }
        }

        // Performance note
        WatercolorGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(tokens.accentWash.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = tokens.accentTextColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Android Go Performance Mode",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = "Toggle Low-RAM thumbnails and clear cache anytime from the top-right ⋮ menu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectionSummaryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val tokens = WatercolorTheme.tokens
    WatercolorGlassCard(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = if (tokens.isDeepMode) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.inkPrimary,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
