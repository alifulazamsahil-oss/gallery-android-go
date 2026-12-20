package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.PhotoItem
import com.example.ui.components.GalleryPhotoImage
import com.example.ui.components.WatercolorApertureLogo
import com.example.ui.components.WatercolorGlassCard
import com.example.ui.components.WatercolorWashBackground
import com.example.ui.theme.WatercolorTheme

/**
 * Protected Private / Locked Folder vault view with adaptive contrast in Light & Deep modes.
 */
@Composable
fun PrivateFolderScreen(
    privatePhotos: List<PhotoItem>,
    publicPhotos: List<PhotoItem>,
    preferredColumns: Int = 3,
    onPhotoClick: (PhotoItem) -> Unit,
    onMoveToPrivate: (Set<String>) -> Unit,
    onRestoreToPublic: (Set<String>) -> Unit,
    onLockAndExit: () -> Unit,
    onBack: () -> Unit
) {
    val tokens = WatercolorTheme.tokens
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAddSheet by remember { mutableStateOf(false) }

    WatercolorWashBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            // Adaptive frosted header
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
                        modifier = Modifier.testTag("private_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back to Gallery",
                            tint = tokens.inkPrimary
                        )
                    }
                    WatercolorApertureLogo(
                        modifier = Modifier.size(32.dp),
                        contentDescriptionText = null
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedIds.isNotEmpty()) "${selectedIds.size} selected" else "Locked Folder",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = "Hidden from Photos & Albums",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.inkSecondary
                        )
                    }
                    if (selectedIds.isNotEmpty()) {
                        IconButton(
                            onClick = { selectedIds = emptySet() },
                            modifier = Modifier.testTag("private_clear_selection")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear selection", tint = tokens.inkPrimary)
                        }
                    } else {
                        IconButton(
                            onClick = onLockAndExit,
                            modifier = Modifier.testTag("private_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Lock Folder",
                                tint = tokens.primaryColor
                            )
                        }
                    }
                }
            }

            // Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (privatePhotos.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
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
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .background(tokens.primaryWash),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.VisibilityOff,
                                        contentDescription = null,
                                        tint = tokens.primaryTextColor,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = "Locked Folder is empty",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = tokens.inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Move photos here to hide them from Photos, Albums, and Collections.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { showAddSheet = true },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tokens.primaryColor,
                                        contentColor = tokens.onPrimaryColor
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("private_empty_add_button")
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Move Photos In")
                                }
                            }
                        }
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val columns = if (maxWidth >= 680.dp) maxOf(preferredColumns, 4) else preferredColumns.coerceIn(2, 4)
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 12.dp,
                                bottom = 96.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(if (columns == 2) 8.dp else 5.dp),
                            verticalArrangement = Arrangement.spacedBy(if (columns == 2) 8.dp else 5.dp),
                            modifier = Modifier.testTag("private_photos_grid")
                        ) {
                            item(key = "private_toolbar", contentType = "toolbar", span = { GridItemSpan(maxLineSpan) }) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { showAddSheet = true },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = tokens.primaryColor,
                                            contentColor = tokens.onPrimaryColor
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("private_add_photos_button")
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Move In")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val targets = if (selectedIds.isNotEmpty()) {
                                                selectedIds
                                            } else {
                                                privatePhotos.map { it.id }.toSet()
                                            }
                                            onRestoreToPublic(targets)
                                            selectedIds = emptySet()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, tokens.hairlineStroke),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("private_restore_button")
                                    ) {
                                        Icon(
                                            Icons.Outlined.LockOpen,
                                            contentDescription = null,
                                            tint = tokens.inkPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (selectedIds.isNotEmpty()) "Restore (${selectedIds.size})" else "Restore All",
                                            color = tokens.inkPrimary
                                        )
                                    }
                                }
                            }

                            items(
                                items = privatePhotos,
                                key = { it.id },
                                contentType = { "private_tile" }
                            ) { photo ->
                                val isSelected = photo.id in selectedIds
                                val shape = RoundedCornerShape(12.dp)
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(shape)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 0.75.dp,
                                            color = if (isSelected) tokens.primaryColor else tokens.glassStroke,
                                            shape = shape
                                        )
                                        .clickable {
                                            if (selectedIds.isNotEmpty()) {
                                                selectedIds = if (isSelected) selectedIds - photo.id else selectedIds + photo.id
                                            } else {
                                                onPhotoClick(photo)
                                            }
                                        }
                                        .testTag("private_tile_${photo.id}")
                                ) {
                                    GalleryPhotoImage(
                                        photo = photo,
                                        contentDescription = photo.title,
                                        contentScale = ContentScale.Crop,
                                        thumbnailMaxPx = 280,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = if (isSelected) 0.65f else 0.30f))
                                            .clickable {
                                                selectedIds = if (isSelected) selectedIds - photo.id else selectedIds + photo.id
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Select",
                                            tint = if (isSelected) tokens.accentColor else Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom safe-area bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.navBarSurface)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .border(width = 0.75.dp, color = tokens.hairlineStroke)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Swipe right from Photos or use ⋮ menu anytime • Tap Lock to re-lock",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showAddSheet) {
        MoveToPrivateSheet(
            publicPhotos = publicPhotos,
            onConfirmMove = { ids ->
                onMoveToPrivate(ids)
                showAddSheet = false
            },
            onDismiss = { showAddSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoveToPrivateSheet(
    publicPhotos: List<PhotoItem>,
    onConfirmMove: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tokens = WatercolorTheme.tokens
    var chosen by remember { mutableStateOf<Set<String>>(emptySet()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.sheetSurface,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Move photos to Locked Folder",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.inkPrimary
            )
            if (publicPhotos.isEmpty()) {
                Text(
                    text = "No public photos available to move.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.inkSecondary
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                ) {
                    items(items = publicPhotos, key = { it.id }) { photo ->
                        val selected = photo.id in chosen
                        val shape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(shape)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) tokens.primaryColor else tokens.glassStroke,
                                    shape = shape
                                )
                                .clickable {
                                    chosen = if (selected) chosen - photo.id else chosen + photo.id
                                }
                        ) {
                            GalleryPhotoImage(
                                photo = photo,
                                contentDescription = photo.title,
                                contentScale = ContentScale.Crop,
                                thumbnailMaxPx = 280,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(tokens.primaryColor.copy(alpha = 0.28f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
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
                    onClick = { onConfirmMove(chosen) },
                    enabled = chosen.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primaryColor,
                        contentColor = tokens.onPrimaryColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("confirm_move_private_button")
                ) {
                    Text("Hide (${chosen.size})")
                }
            }
        }
    }
}
