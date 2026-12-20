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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.media.AndroidMediaBridge
import com.example.model.MediaKind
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
    val density = LocalDensity.current
    val gridState = rememberLazyGridState()
    val isSelectionMode = selectedIds.isNotEmpty()
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    // Map of tile bounds populated ONLY while Multi-Select Mode is active (zero per-frame overhead on scroll)
    val tileBoundsInRoot = remember { mutableStateMapOf<String, Rect>() }
    var gridOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(isSelectionMode) {
        if (!isSelectionMode && tileBoundsInRoot.isNotEmpty()) {
            tileBoundsInRoot.clear()
        }
    }

    // Group chronologically (input lists from ViewModel are already newest-first)
    val grouped = remember(photos) {
        photos.groupBy { it.dateLabel }.entries.toList()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 680.dp) {
            maxOf(preferredColumns, 4)
        } else {
            preferredColumns.coerceIn(2, 4)
        }
        val gapDp = if (columns == 2) 8.dp else 5.dp
        val cornerRadiusDp = if (columns == 2) 16 else 12
        val tileShape = remember(cornerRadiusDp) { RoundedCornerShape(cornerRadiusDp.dp) }
        val tileBorderColor = remember(tokens.glassStroke) { tokens.glassStroke.copy(alpha = 0.65f) }
        val tilePlaceholderColor = remember(tokens.primaryWash) { tokens.primaryWash.copy(alpha = 0.28f) }

        // Size decoded Coil thumbnails strictly to the visible grid cell width for buttery scroll performance
        val gridThumbPx = remember(maxWidth, columns, density) {
            val totalPadding = 24.dp + (gapDp * (columns - 1))
            val cellWidthDp = ((maxWidth - totalPadding) / columns).coerceAtLeast(64.dp)
            with(density) { (cellWidthDp.toPx() * 1.15f).toInt() }.coerceIn(180, 360)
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
            val containerModifier = if (isSelectionMode) {
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        gridOriginInRoot = coords.boundsInRoot().topLeft
                    }
                    .pointerInput(isSelectionMode) {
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
            } else {
                Modifier.fillMaxSize()
            }

            Box(modifier = containerModifier) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columns),
                    userScrollEnabled = !isSelectionMode,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("photos_grid"),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = contentPadding.calculateTopPadding() + 8.dp,
                        bottom = contentPadding.calculateBottomPadding() + (if (isSelectionMode) 112.dp else 24.dp)
                    ),
                    horizontalArrangement = Arrangement.spacedBy(gapDp),
                    verticalArrangement = Arrangement.spacedBy(gapDp)
                ) {
                    // Show header ONLY during active multi-select mode (no Timeline summary card above Today)
                    if (isSelectionMode) {
                        item(
                            key = "photos_selection_header_bar",
                            contentType = "selection_bar",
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
                            contentType = "date_header",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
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
                            key = { it.id },
                            contentType = { "photo_tile" }
                        ) { photo ->
                            val isSelected = photo.id in selectedIds
                            PhotoGridTile(
                                photo = photo,
                                shape = tileShape,
                                placeholderColor = tilePlaceholderColor,
                                idleBorderColor = tileBorderColor,
                                activeBorderColor = tokens.primaryColor,
                                thumbMaxPx = gridThumbPx,
                                isSelected = isSelected,
                                isSelectionMode = isSelectionMode,
                                onPositionedInRoot = if (isSelectionMode) {
                                    { rect -> tileBoundsInRoot[photo.id] = rect }
                                } else {
                                    null
                                },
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
    shape: Shape,
    placeholderColor: Color,
    idleBorderColor: Color,
    activeBorderColor: Color,
    thumbMaxPx: Int,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onPositionedInRoot: ((Rect) -> Unit)?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val baseModifier = Modifier
        .aspectRatio(1f)
        .let { m ->
            if (onPositionedInRoot != null) {
                m.onGloballyPositioned { coords -> onPositionedInRoot(coords.boundsInRoot()) }
            } else {
                m
            }
        }
        .clip(shape)
        .background(placeholderColor)
        .border(
            width = if (isSelected) 2.5.dp else 0.75.dp,
            color = if (isSelected) activeBorderColor else idleBorderColor,
            shape = shape
        )
        .combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
        .testTag("photo_tile_${photo.id}")

    Box(modifier = baseModifier) {
        val imgMod = if (isSelected) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 0.90f
                    scaleY = 0.90f
                }
        } else {
            Modifier.fillMaxSize()
        }

        GalleryPhotoImage(
            photo = photo,
            contentDescription = photo.title,
            contentScale = ContentScale.Crop,
            thumbnailMaxPx = thumbMaxPx,
            modifier = imgMod
        )

        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isSelected) activeBorderColor.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.08f))
            )
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = if (isSelected) "Selected" else "Not selected",
                tint = if (isSelected) activeBorderColor else Color.White.copy(alpha = 0.75f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .background(if (isSelected) Color.White else Color.Transparent, CircleShape)
            )
        } else if (photo.mediaKind == MediaKind.VIDEO) {
            val durLabel = remember(photo.durationMillis) {
                "▶ ${AndroidMediaBridge.formatDuration(photo.durationMillis)}"
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.56f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = durLabel,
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
 * Full-screen photo viewer backed by HorizontalPager:
 * - Swipe left/right smoothly between photos at 1x zoom (`scale <= 1.02f`).
 * - Pinch-to-zoom (1x..4x) & double-tap zoom (1x <-> 2.5x) isolated per page.
 * - When zoomed in (`scale > 1.02f`), pager scrolling locks so single-finger drag pans within the zoomed photo first.
 * - Floating adaptive watercolor bottom action bar auto-hides smoothly on zoom (respecting Low-RAM mode).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PhotoPreviewDialog(
    photos: List<PhotoItem>,
    initialPhotoId: String,
    onPhotoChanged: (String) -> Unit,
    onToggleFavorite: (PhotoItem) -> Unit,
    onEdit: (PhotoItem) -> Unit,
    onExportResize: (PhotoItem) -> Unit,
    onTogglePrivate: (PhotoItem) -> Unit,
    onDelete: (PhotoItem) -> Unit,
    onDismiss: () -> Unit
) {
    if (photos.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val tokens = WatercolorTheme.tokens
    val lowRam = LocalLowRamMode.current

    val initialIndex = remember(initialPhotoId) {
        photos.indexOfFirst { it.id == initialPhotoId }.coerceAtLeast(0)
    }.coerceIn(0, (photos.size - 1).coerceAtLeast(0))

    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { photos.size }
    )

    // Keep zoom/pan state bound to the currently active page
    var currentScale by remember { mutableFloatStateOf(1f) }
    var currentOffset by remember { mutableStateOf(Offset.Zero) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val safePage = pagerState.currentPage.coerceIn(0, photos.lastIndex)
    val activePhoto = photos[safePage]
    val isZoomed = currentScale > 1.02f

    // Reset zoom when switching to an adjacent photo & sync active photo ID upstream
    LaunchedEffect(pagerState.settledPage, photos) {
        val settled = pagerState.settledPage.coerceIn(0, photos.lastIndex)
        onPhotoChanged(photos[settled].id)
        currentScale = 1f
        currentOffset = Offset.Zero
    }

    fun clampOffset(raw: Offset, s: Float): Offset {
        if (s <= 1.01f || stageSize == IntSize.Zero) return Offset.Zero
        val maxX = ((s - 1f) * stageSize.width) / 2f
        val maxY = ((s - 1f) * stageSize.height) / 2f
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
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isZoomed,
                beyondViewportPageCount = 1,
                key = { idx -> photos[idx].id },
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { stageSize = it }
                    .testTag("photo_viewer_pager")
            ) { pageIndex ->
                val pagePhoto = photos[pageIndex]
                val isCurrentPage = pageIndex == safePage
                val renderScale = if (isCurrentPage) currentScale else 1f
                val renderOffset = if (isCurrentPage) currentOffset else Offset.Zero

                // Conflict-free zoom + pan stage:
                // - At 1x (`scale <= 1.02f`), single-finger horizontal drags pass UNCONSUMED straight to HorizontalPager!
                // - Two-finger pinch ALWAYS zooms smoothly into 1x..4x.
                // - Once zoomed (`scale > 1.02f`), HorizontalPager locks and single-finger drags pan inside the image.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(pagePhoto.id, isCurrentPage) {
                            if (!isCurrentPage) return@pointerInput
                            detectTapGestures(
                                onDoubleTap = {
                                    if (currentScale > 1.2f) {
                                        currentScale = 1f
                                        currentOffset = Offset.Zero
                                    } else {
                                        currentScale = 2.5f
                                        currentOffset = clampOffset(currentOffset, 2.5f)
                                    }
                                }
                            )
                        }
                        .pointerInput(pagePhoto.id, isCurrentPage) {
                            if (!isCurrentPage) return@pointerInput
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount >= 2) {
                                        // Multi-touch pinch zoom (and two-finger pan)
                                        val zoomFactor = event.calculateZoom()
                                        val panDelta = event.calculatePan()
                                        val nextScale = (currentScale * zoomFactor).coerceIn(1f, 4f)
                                        currentScale = nextScale
                                        currentOffset = if (nextScale <= 1.02f) {
                                            Offset.Zero
                                        } else {
                                            clampOffset(currentOffset + panDelta, nextScale)
                                        }
                                        event.changes.forEach { it.consume() }
                                    } else if (currentScale > 1.02f && pressedCount == 1) {
                                        // Single-finger pan while zoomed in
                                        val panDelta = event.calculatePan()
                                        if (panDelta != Offset.Zero) {
                                            currentOffset = clampOffset(currentOffset + panDelta, currentScale)
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                    // When currentScale <= 1.02f and pressedCount == 1, leave unconsumed so HorizontalPager swipes effortlessly!
                                } while (event.changes.any { it.pressed })
                            }
                        }
                        .testTag(if (isCurrentPage) "photo_zoom_stage" else "photo_page_$pageIndex"),
                    contentAlignment = Alignment.Center
                ) {
                    GalleryPhotoImage(
                        photo = pagePhoto,
                        contentDescription = pagePhoto.title,
                        contentScale = ContentScale.Fit,
                        thumbnailMaxPx = if (lowRam) 960 else 1440,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = renderScale
                                scaleY = renderScale
                                translationX = renderOffset.x
                                translationY = renderOffset.y
                            }
                    )
                }
            }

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
                        text = activePhoto.title,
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
                        val posPrefix = if (photos.size > 1) "${safePage + 1}/${photos.size} • " else ""
                        Text(
                            text = "$posPrefix${activePhoto.dateLabel} • ${activePhoto.width}×${activePhoto.height} • ${activePhoto.sizeLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (isZoomed) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(tokens.sheetSurface)
                            .clickable {
                                currentScale = 1f
                                currentOffset = Offset.Zero
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("viewer_zoom_badge")
                    ) {
                        Icon(Icons.Outlined.ZoomIn, null, tint = tokens.primaryTextColor, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.getDefault(), "%.1f×", currentScale),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                IconButton(
                    onClick = { onToggleFavorite(activePhoto) },
                    modifier = Modifier.testTag("preview_favorite_button")
                ) {
                    Icon(
                        imageVector = if (activePhoto.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (activePhoto.isFavorite) "Remove favorite" else "Favorite",
                        tint = if (activePhoto.isFavorite) tokens.accentColor else Color.White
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
                            onClick = { onEdit(activePhoto) },
                            testTag = "preview_edit_button"
                        )
                        ViewerBarButton(
                            icon = if (activePhoto.isPrivate) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                            label = if (activePhoto.isPrivate) "Unlock" else "Lock",
                            tint = tokens.primaryTextColor,
                            onClick = { onTogglePrivate(activePhoto) },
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
            text = { Text("\"${activePhoto.title}\" will be removed from Gallery.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(activePhoto)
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
                        InfoMetaRow("Title", activePhoto.title)
                        InfoMetaRow("Date", activePhoto.dateLabel)
                        InfoMetaRow("Dimensions", "${activePhoto.width} × ${activePhoto.height} px")
                        InfoMetaRow("File Size", activePhoto.sizeLabel)
                        InfoMetaRow("Privacy", if (activePhoto.isPrivate) "Locked Folder" else "Public Timeline")
                        InfoMetaRow("Edits", if (activePhoto.edits.hasEdits) "Non-destructive recipe saved" else "Original")
                    }
                }
                Button(
                    onClick = {
                        showInfoSheet = false
                        onExportResize(activePhoto)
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
