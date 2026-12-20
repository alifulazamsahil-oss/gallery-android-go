package com.example.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AlbumItem
import com.example.model.PhotoItem
import com.example.ui.components.GalleryPhotoImage
import com.example.ui.components.WatercolorGlassCard
import com.example.ui.theme.WatercolorTheme

@Composable
fun AlbumsScreen(
    albums: List<AlbumItem>,
    photos: List<PhotoItem>,
    onAlbumClick: (AlbumItem) -> Unit,
    onCreateAlbum: (String, String) -> Unit,
    onRenameAlbum: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val tokens = WatercolorTheme.tokens
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<AlbumItem?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 680.dp) 3 else 2

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .testTag("albums_grid"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "albums_heading", span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Albums",
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = "${albums.size} curated spaces for public photos",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkSecondary
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.primaryColor,
                            contentColor = tokens.onPrimaryColor
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("create_album_button")
                    ) {
                        Icon(Icons.Outlined.CreateNewFolder, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New")
                    }
                }
            }

            items(items = albums, key = { it.id }) { album ->
                val albumPhotos = remember(photos, album.id) {
                    photos.filter { it.albumId == album.id && !it.isPrivate }
                }
                val cover = albumPhotos.firstOrNull()

                WatercolorGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAlbumClick(album) }
                        .testTag("album_card_${album.id}"),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.15f)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(tokens.primaryWash.copy(alpha = 0.4f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (cover != null) {
                                GalleryPhotoImage(
                                    photo = cover,
                                    contentDescription = album.name,
                                    contentScale = ContentScale.Crop,
                                    thumbnailMaxPx = 420,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoAlbum,
                                    contentDescription = null,
                                    tint = tokens.primaryTextColor,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 2.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = album.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${albumPhotos.size} ${if (albumPhotos.size == 1) "item" else "items"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.inkSecondary
                                )
                            }
                            IconButton(
                                onClick = { renameTarget = album },
                                modifier = Modifier.testTag("rename_album_${album.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Rename album",
                                    tint = tokens.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var subtitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = tokens.sheetSurface,
            titleContentColor = tokens.inkPrimary,
            textContentColor = tokens.inkSecondary,
            title = { Text("Create Album") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(32) },
                        label = { Text("Album name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it.take(48) },
                        label = { Text("Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreateAlbum(name, subtitle)
                        showCreateDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Create", color = tokens.primaryTextColor) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = tokens.inkSecondary)
                }
            }
        )
    }

    renameTarget?.let { target ->
        var updatedName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = tokens.sheetSurface,
            titleContentColor = tokens.inkPrimary,
            textContentColor = tokens.inkSecondary,
            title = { Text("Rename Album") },
            text = {
                OutlinedTextField(
                    value = updatedName,
                    onValueChange = { updatedName = it.take(32) },
                    label = { Text("New album name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameAlbum(target.id, updatedName)
                        renameTarget = null
                    },
                    enabled = updatedName.isNotBlank()
                ) { Text("Rename", color = tokens.primaryTextColor) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", color = tokens.inkSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailHeader(
    album: AlbumItem,
    count: Int,
    publicPhotos: List<PhotoItem>,
    onAssignPhotos: (Set<String>) -> Unit,
    onRenameAlbum: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WatercolorTheme.tokens
    var showAssignSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("album_detail_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back to albums",
                tint = tokens.inkPrimary
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album.name,
                style = MaterialTheme.typography.titleLarge,
                color = tokens.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (album.subtitle.isNotBlank()) "${album.subtitle}  •  $count items" else "$count items",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.inkSecondary
            )
        }
        IconButton(
            onClick = { showRenameDialog = true },
            modifier = Modifier.testTag("album_detail_rename_button")
        ) {
            Icon(Icons.Outlined.Edit, contentDescription = "Rename album", tint = tokens.primaryTextColor)
        }
        IconButton(
            onClick = { showAssignSheet = true },
            modifier = Modifier.testTag("album_detail_assign_button")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Assign photos", tint = tokens.primaryColor)
        }
    }

    if (showRenameDialog) {
        var newName by remember { mutableStateOf(album.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = tokens.sheetSurface,
            titleContentColor = tokens.inkPrimary,
            title = { Text("Rename Album") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(32) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameAlbum(newName)
                        showRenameDialog = false
                    },
                    enabled = newName.isNotBlank()
                ) { Text("Save", color = tokens.primaryTextColor) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = tokens.inkSecondary)
                }
            }
        )
    }

    if (showAssignSheet) {
        val candidates = remember(publicPhotos, album.id) {
            publicPhotos.filter { it.albumId != album.id && !it.isPrivate }
        }
        var chosen by remember { mutableStateOf<Set<String>>(emptySet()) }
        ModalBottomSheet(
            onDismissRequest = { showAssignSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
                    text = "Assign photos to \"${album.name}\"",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.inkPrimary
                )
                if (candidates.isEmpty()) {
                    Text(
                        text = "All public photos are already in this album.",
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
                            .height(240.dp)
                    ) {
                        items(items = candidates, key = { it.id }) { photo ->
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
                                            Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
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
                        onClick = { showAssignSheet = false },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Cancel", color = tokens.inkPrimary) }
                    Button(
                        onClick = {
                            onAssignPhotos(chosen)
                            showAssignSheet = false
                        },
                        enabled = chosen.isNotEmpty(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.primaryColor,
                            contentColor = tokens.onPrimaryColor
                        ),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Assign (${chosen.size})") }
                }
            }
        }
    }
}
