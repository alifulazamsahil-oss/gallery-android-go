package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.PhotoItem
import com.example.ui.components.GalleryPhotoImage
import com.example.ui.components.LocalLowRamMode
import com.example.ui.components.WatercolorGlassCard
import com.example.ui.theme.WatercolorTheme
import java.util.Locale

@Composable
fun PhotosScreen(
    photos: List<PhotoItem>,
    preferredColumns: Int = 3,
    selectedIds: Set<String> = emptySet(),
    onStartSelection: (String) -> Unit = {},
    onToggleSelection: (String) -> Unit = {},
    onAddSelectionBatch: (Set<String>) -> Unit = {},
    onClearSelection: () -> Unit = {},
    onLockSelected: (Set<String>) -> Unit = {},
    onDeleteSelected: (Set<String>) -> Unit = {},
    onExportSelected: (PhotoItem) -> Unit = {},
    onOpenSandboxImport: () -> Unit = {},
    onPhotoClick: (PhotoItem) -> Unit,
    modifier: Modifier = Modifier,
    headerTitle: String? = null,
    headerSubtitle: String? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val tokens = WatercolorTheme.tokens
    val haptic = LocalHapticFeedback.current
    val isSelectionMode = selectedIds.isNotEmpty()
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    // Map of tile bounds in root coordinates for smooth drag-across multi-selection
    val tileBoundsInRoot = remember { mutableStateMapOf<String, Rect>() }
    var gridOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    val grouped = remember(photos) {
        photos
            .sortedByDescending { it.timestampMillis }
            .groupBy { it.dateLabel }
            .entries
            .toList()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 680.dp) {
            maxOf(preferredColumns, 4)
        } else {
            preferredColumns.coerceIn(2, 4)
        }

        if (photos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                WatercolorGlassCard(
                    shape = RoundedCornerShape(30.dp),
                    strong = true
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(tokens.primaryWash),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = tokens.primaryTextColor,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = "No photos indexed",
                            style = MaterialTheme.typography.headlineSmall,
                            color = tokens.inkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Gallery auto-scans device folders on Android builds. Open the ⋮ menu for Sandbox Test Import.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = onOpenSandboxImport,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, tokens.hairlineStroke),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Sandbox Test Import", color = tokens.inkPrimary)
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        gridOriginInRoot = coords.boundsInRoot().topLeft
                    }
                    // Drag-to-select runs ONLY when Multi-Select Mode is already active.
                    // Never interferes with normal scrolling or Private Folder header/bottom-bar swipe.
                    .pointerInput(isSelectionMode) {
                        if (!isSelectionMode) return@pointerInput
                        detectDragGestures(
                            onDrag = { change, _ ->
                                change.consume()
                                val rootPt = gridOriginInRoot + change.position
                                val hitIds = tileBoundsInRoot
                                    .filterValues { rect -> rect.contains(rootPt) }
                                    .keys
                                if (hitIds.isNotEmpty()) {
                                    onAddSelectionBatch(hitIds)
                                }
                            }
                        )
                    }
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    userScrollEnabled = !isSelectionMode,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("photos_grid"),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = contentPadding.calculateTopPadding() + 10.dp,
                        bottom = contentPadding.calculateBottomPadding() + (if (isSelectionMode) 112.dp else 24.dp)
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (columns == 2) 8.dp else 5.dp),
                    verticalArrangement = Arrangement.spacedBy(if (columns == 2) 8.dp else 5.dp)
                ) {
                    // Show header ONLY during active multi-select mode (no Timeline summary card above Today)
                    if (isSelectionMode) {
                        item(
                            key = "photos_selection_header_bar",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            WatercolorGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                shape = RoundedCornerShape(22.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${selectedIds.size} selected",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.inkPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Drag across photos to select more",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = onClearSelection,
                                        modifier = Modifier.testTag("selection_clear_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Exit selection mode",
                                            tint = tokens.inkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    grouped.forEach { (dateLabel, datePhotos) ->
                        item(
                            key = "header_$dateLabel",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.inkPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${datePhotos.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.inkSecondary
                                )
                            }
                        }

                        items(
                            items = datePhotos,
                            key = { it.id }
                        ) { photo ->
                            PhotoGridTile(
                                photo = photo,
                                cornerRadiusDp = if (columns == 2) 16 else 12,
                                isSelected = photo.id in selectedIds,
                                isSelectionMode = isSelectionMode,
                                onPositionedInRoot = { rect -> tileBoundsInRoot[photo.id] = rect },
                                onClick = {
                                    if (isSelectionMode) onToggleSelection(photo.id)
                                    else onPhotoClick(photo)
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isSelectionMode) onToggleSelection(photo.id)
                                    else onStartSelection(photo.id)
                                }
                            )
                        }
                    }
                }

                // Floating adaptive watercolor Batch Action Bar
                AnimatedVisibility(
                    visible = isSelectionMode,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = contentPadding.calculateBottomPadding() + 14.dp
                        )
                ) {
                    WatercolorGlassCard(
                        shape = RoundedCornerShape(28.dp),
                        strong = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_action_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BatchBarItem(
                                icon = Icons.Outlined.Lock,
                                label = "Lock (${selectedIds.size})",
                                tint = tokens.primaryTextColor,
                                onClick = { onLockSelected(selectedIds) },
                                testTag = "batch_lock_button"
                            )
                            BatchBarItem(
                                icon = Icons.Outlined.Compress,
                                label = "Export",
                                tint = tokens.inkPrimary,
                                onClick = {
                                    val first = photos.find { it.id in selectedIds }
                                    if (first != null) onExportSelected(first)
                                },
                                testTag = "batch_export_button"
                            )
                            BatchBarItem(
                                icon = Icons.Outlined.DeleteOutline,
                                label = "Delete",
                                tint = MaterialTheme.colorScheme.error,
                                onClick = { showBatchDeleteConfirm = true },
                                testTag = "batch_delete_button"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            containerColor = tokens.sheetSurface,
            titleContentColor = tokens.inkPrimary,
            textContentColor = tokens.inkSecondary,
            title = { Text("Delete ${selectedIds.size} ${if (selectedIds.size == 1) "photo" else "photos"}?") },
            text = { Text("Selected items will be removed from Gallery.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBatchDeleteConfirm = false
                        onDeleteSelected(selectedIds)
                    },
                    modifier = Modifier.testTag("batch_delete_confirm")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text("Cancel", color = tokens.inkSecondary)
                }
            }
        )
    }
}

@Composable
private fun BatchBarItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoGridTile(
    photo: PhotoItem,
    cornerRadiusDp: Int,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onPositionedInRoot: (Rect) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val tokens = WatercolorTheme.tokens
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .onGloballyPositioned { coords -> onPositionedInRoot(coords.boundsInRoot()) }
            .clip(shape)
            .background(tokens.primaryWash.copy(alpha = 0.28f))
            .border(
                width = if (isSelected) 2.5.dp else 0.75.dp,
                color = if (isSelected) tokens.primaryColor else tokens.glassStroke.copy(alpha = 0.65f),
                shape = shape
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("photo_tile_${photo.id}")
    ) {
        GalleryPhotoImage(
            photo = photo,
            contentDescription = photo.title,
            contentScale = ContentScale.Crop,
            thumbnailMaxPx = 380,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = if (isSelected) 0.90f else 1f
                    scaleX = s
                    scaleY = s
                }
        )
        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isSelected) tokens.primaryColor.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.08f))
            )
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = if (isSelected) "Selected" else "Not selected",
                tint = if (isSelected) tokens.primaryColor else Color.White.copy(alpha = 0.75f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .background(if (isSelected) Color.White else Color.Transparent, CircleShape)
            )
        } else if (photo.mediaKind == com.example.model.MediaKind.VIDEO) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.56f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "▶ ${com.example.media.AndroidMediaBridge.formatDuration(photo.durationMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        if (!isSelectionMode && photo.isFavorite) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = "Favorite",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

/**
 * Full-screen photo viewer with:
 * - Pinch-to-zoom (1x..4x), pan clamping, and double-tap zoom (1x <-> 2.5x) isolated ONLY to the image stage.
 * - Floating adaptive watercolor bottom action bar: Edit, Lock, Delete, Info/Compress.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoPreviewDialog(
    photo: PhotoItem,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onExportResize: () -> Unit,
    onTogglePrivate: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = WatercolorTheme.tokens
    var scale by remember(photo.id) { mutableFloatStateOf(1f) }
    var offset by remember(photo.id) { mutableStateOf(Offset.Zero) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    fun clampOffset(raw: Offset, currentScale: Float): Offset {
        if (currentScale <= 1f || stageSize == IntSize.Zero) return Offset.Zero
        val maxX = ((currentScale - 1f) * stageSize.width) / 2f
        val maxY = ((currentScale - 1f) * stageSize.height) / 2f
        return Offset(
            x = raw.x.coerceIn(-maxX, maxX),
            y = raw.y.coerceIn(-maxY, maxY)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF50B1018))
        ) {
            // Zoomable image stage ONLY — touch events stay isolated here
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { stageSize = it }
                    .pointerInput(photo.id) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                    offset = clampOffset(offset, 2.5f)
                                }
                            }
                        )
                    }
                    .pointerInput(photo.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            offset = if (newScale <= 1.01f) {
                                Offset.Zero
                            } else {
                                clampOffset(offset + pan, newScale)
                            }
                        }
                    }
                    .testTag("photo_zoom_stage"),
                contentAlignment = Alignment.Center
            ) {
                GalleryPhotoImage(
                    photo = photo,
                    contentDescription = photo.title,
                    contentScale = ContentScale.Fit,
                    thumbnailMaxPx = 1440,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            }

            val lowRam = LocalLowRamMode.current
            val isZoomed = scale > 1.02f

            // Adaptive floating top bar (metadata subtitle fades gently while zoomed)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(
                        text = photo.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AnimatedVisibility(
                        visible = !isZoomed,
                        enter = fadeIn(tween(if (lowRam) 90 else 150)),
                        exit = fadeOut(tween(if (lowRam) 80 else 120))
                    ) {
                        Text(
                            text = "${photo.dateLabel} • ${photo.width}×${photo.height} • ${photo.sizeLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.80f)
                        )
                    }
                }
                if (scale > 1.02f) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.sheetSurface)
                            .clickable {
                                scale = 1f
                                offset = Offset.Zero
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("viewer_zoom_badge")
                    ) {
                        Icon(Icons.Outlined.ZoomIn, null, tint = tokens.primaryTextColor, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.getDefault(), "%.1f×", scale),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("preview_favorite_button")
                ) {
                    Icon(
                        imageVector = if (photo.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (photo.isFavorite) "Remove favorite" else "Favorite",
                        tint = if (photo.isFavorite) tokens.accentColor else Color.White
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("preview_close_button")
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close viewer", tint = Color.White)
                }
            }

            // Floating adaptive watercolor bottom action bar — auto-hides smoothly when zoomed > 1.02x
            AnimatedVisibility(
                visible = !isZoomed,
                enter = if (lowRam) {
                    fadeIn(animationSpec = tween(durationMillis = 110))
                } else {
                    fadeIn(animationSpec = tween(durationMillis = 180)) +
                        slideInVertically(animationSpec = tween(durationMillis = 180)) { it / 2 }
                },
                exit = if (lowRam) {
                    fadeOut(animationSpec = tween(durationMillis = 90))
                } else {
                    fadeOut(animationSpec = tween(durationMillis = 140)) +
                        slideOutVertically(animationSpec = tween(durationMillis = 140)) { it / 2 }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .fillMaxWidth()
            ) {
                WatercolorGlassCard(
                    shape = RoundedCornerShape(30.dp),
                    strong = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("viewer_floating_action_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(tokens.sheetSurface.copy(alpha = 0.88f))
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ViewerBarButton(
                            icon = Icons.Outlined.Edit,
                            label = "Edit",
                            tint = tokens.inkPrimary,
                            onClick = onEdit,
                            testTag = "preview_edit_button"
                        )
                        ViewerBarButton(
                            icon = if (photo.isPrivate) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                            label = if (photo.isPrivate) "Unlock" else "Lock",
                            tint = tokens.primaryTextColor,
                            onClick = onTogglePrivate,
                            testTag = "preview_private_button"
                        )
                        ViewerBarButton(
                            icon = Icons.Outlined.DeleteOutline,
                            label = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            onClick = { showDeleteConfirm = true },
                            testTag = "preview_delete_button"
                        )
                        ViewerBarButton(
                            icon = Icons.Outlined.Info,
                            label = "Info",
                            tint = tokens.inkPrimary,
                            onClick = { showInfoSheet = true },
                            testTag = "preview_info_button"
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = tokens.sheetSurface,
            titleContentColor = tokens.inkPrimary,
            textContentColor = tokens.inkSecondary,
            title = { Text("Delete photo?") },
            text = { Text("\"${photo.title}\" will be removed from Gallery.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = tokens.inkSecondary)
                }
            }
        )
    }

    if (showInfoSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInfoSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = tokens.sheetSurface,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            modifier = Modifier.testTag("viewer_info_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Photo Info & Compress",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.inkPrimary
                )
                WatercolorGlassCard(shape = RoundedCornerShape(20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InfoMetaRow("Title", photo.title)
                        InfoMetaRow("Date", photo.dateLabel)
                        InfoMetaRow("Dimensions", "${photo.width} × ${photo.height} px")
                        InfoMetaRow("File Size", photo.sizeLabel)
                        InfoMetaRow("Privacy", if (photo.isPrivate) "Locked Folder" else "Public Timeline")
                        InfoMetaRow("Edits", if (photo.edits.hasEdits) "Non-destructive recipe saved" else "Original")
                    }
                }
                Button(
                    onClick = {
                        showInfoSheet = false
                        onExportResize()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primaryColor,
                        contentColor = tokens.onPrimaryColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("info_sheet_compress_button")
                ) {
                    Icon(Icons.Outlined.Download, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compress / Export Copy")
                }
            }
        }
    }
}

@Composable
private fun InfoMetaRow(label: String, value: String) {
    val tokens = WatercolorTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = tokens.inkSecondary)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.inkPrimary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ViewerBarButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.SemiBold
        )
    }
}
