package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.media.AndroidMediaBridge
import com.example.model.GalleryTab
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.GalleryViewModel
import com.example.ui.QuickCollectionFilter
import com.example.ui.SecuritySheetMode
import com.example.ui.components.AboutGalleryDialog
import com.example.ui.components.ErrorBoundaryBanner
import com.example.ui.components.ErrorBoundaryFallback
import com.example.ui.components.ExportResizeSheet
import com.example.ui.components.GridLayoutSheet
import com.example.ui.components.LocalLowRamMode
import com.example.ui.components.MediaBridgeOnboardingSheet
import com.example.ui.components.SecurityMenuSheet
import com.example.ui.components.SecuritySetupSheet
import com.example.ui.components.SecurityVerifySheet
import com.example.ui.components.StoragePerformanceSheet
import com.example.ui.components.ThemeCustomizerSheet
import com.example.ui.components.WatercolorApertureLogo
import com.example.ui.components.WatercolorGlassCard
import com.example.ui.components.WatercolorWashBackground
import com.example.ui.screens.AlbumDetailHeader
import com.example.ui.screens.AlbumsScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.PhotoEditorScreen
import com.example.ui.screens.PhotoPreviewDialog
import com.example.ui.screens.PhotosScreen
import com.example.ui.screens.PrivateFolderScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.WatercolorGalleryTheme
import com.example.ui.theme.WatercolorTheme
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Configure lightweight Android Go-friendly Coil ImageLoader once at startup
        val loader = coil.ImageLoader.Builder(applicationContext)
            .memoryCache {
                coil.memory.MemoryCache.Builder(applicationContext)
                    .maxSizePercent(0.16)
                    .strongReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                coil.disk.DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(32L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(true)
            .respectCacheHeaders(false)
            .crossfade(false)
            .build()
        coil.Coil.setImageLoader(loader)

        setContent {
            GalleryApp()
        }
    }
}

/**
 * Reliable axis-locked left-to-right swipe detector supporting BOTH mobile touch and desktop mouse drag.
 *
 * Root cause of previous bug:
 * 1) The old pointerInput was only attached to the Photos content box, NOT the bottom navigation bar.
 * 2) Per-frame `scope.launch { animatable.snapTo(...) }` raced against `finally { animateTo(0f) }`.
 * 3) The threshold (132.dp + 26.dp slop) was too long for natural thumb/mouse swipes.
 *
 * Fix:
 * - Synchronous MutableFloatState updates during drag (zero coroutine races).
 * - Horizontal intent locks strictly when `dx > 14.dp && abs(dx) > abs(dy) * 1.5f`.
 * - Vertical scrolls (`abs(dy) > 18.dp && abs(dy) > abs(dx)`) immediately yield to LazyVerticalGrid.
 * - Normal taps (< 14.dp) pass through cleanly to NavigationBarItem & photo tiles.
 * - Attached to BOTH the bottom navigation bar and the Photos content view.
 */
fun Modifier.swipeToLockedFolder(
    enabled: Boolean,
    triggerDistanceDp: Float = 96f,
    onProgressChange: (Float) -> Unit,
    onTriggered: () -> Unit
): Modifier = composed {
    val density = LocalDensity.current
    val triggerPx = with(density) { triggerDistanceDp.dp.toPx() }
    val lockSlopPx = with(density) { 14.dp.toPx() }
    val verticalCancelPx = with(density) { 18.dp.toPx() }

    pointerInput(enabled, triggerPx) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial
            )
            val startX = down.position.x
            val startY = down.position.y
            var lockedHorizontal = false
            var cancelledVertical = false
            var currentProgress = 0f
            var shouldTrigger = false

            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (lockedHorizontal && currentProgress >= 1f) {
                            shouldTrigger = true
                        }
                        break
                    }

                    val dx = change.position.x - startX
                    val dy = change.position.y - startY

                    if (!lockedHorizontal && !cancelledVertical) {
                        if (abs(dy) > verticalCancelPx && abs(dy) > abs(dx)) {
                            cancelledVertical = true
                        } else if (dx > lockSlopPx && abs(dx) > abs(dy) * 1.5f) {
                            lockedHorizontal = true
                        }
                    }

                    if (lockedHorizontal) {
                        // Consume drag so child ripples/scroll don't steal or cancel mid-swipe
                        change.consume()
                        currentProgress = ((dx - lockSlopPx) / triggerPx).coerceIn(0f, 1.15f)
                        onProgressChange(currentProgress)
                    }
                }
            } finally {
                onProgressChange(0f)
                if (shouldTrigger) {
                    onTriggered()
                }
            }
        }
    }
}

@Composable
fun GalleryApp(
    viewModel: GalleryViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    // Synchronous float state for glitch-free 60fps swipe lock-ring updates
    var swipeProgress by remember { mutableFloatStateOf(0f) }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onMediaPermissionResult(showFeedback = true)
    }

    val requestMediaPermissions = {
        try {
            mediaPermissionLauncher.launch(AndroidMediaBridge.requiredRuntimePermissions())
        } catch (_: Throwable) {
            viewModel.reportError("Unable to open system permission dialog.")
        }
    }

    val openAppSettings: () -> Unit = {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.onFailure {
            viewModel.reportError("Unable to open App Settings.")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importLocalImages(uris)
        }
    }

    val launchPicker = {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (t: Throwable) {
            viewModel.reportError("Unable to open the device image picker.")
        }
    }

    // Lifecycle auto-lock for Vault + MediaStore auto-scan on resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Live ContentObserver watcher for newly captured camera photos & screenshots
    val hasMediaAccess = uiState.mediaBridgeStatus?.hasAnyPermission == true
    DisposableEffect(context, uiState.liveCameraWatcher, hasMediaAccess) {
        if (!uiState.liveCameraWatcher || !hasMediaAccess) {
            return@DisposableEffect onDispose {}
        }
        var debounceJob: Job? = null
        val unregister = AndroidMediaBridge.registerMediaObserver(context) {
            debounceJob?.cancel()
            debounceJob = coroutineScope.launch {
                delay(750L)
                viewModel.refreshMediaStore(silent = true)
            }
        }
        onDispose {
            debounceJob?.cancel()
            unregister()
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeStatusMessage()
        }
    }

    // Back navigation priority stack
    BackHandler(enabled = uiState.resizeExportRequest != null) {
        viewModel.closeResizeExport()
    }
    BackHandler(enabled = uiState.resizeExportRequest == null && uiState.editingPhoto != null) {
        viewModel.closeEditor()
    }
    BackHandler(
        enabled = uiState.resizeExportRequest == null &&
            uiState.editingPhoto == null &&
            uiState.previewPhoto != null
    ) {
        viewModel.closePreview()
    }
    BackHandler(
        enabled = uiState.resizeExportRequest == null &&
            uiState.editingPhoto == null &&
            uiState.previewPhoto == null &&
            uiState.isSettingsOpen
    ) {
        viewModel.closeSettings()
    }
    BackHandler(
        enabled = uiState.resizeExportRequest == null &&
            uiState.editingPhoto == null &&
            uiState.previewPhoto == null &&
            !uiState.isSettingsOpen &&
            uiState.isPrivateFolderOpen
    ) {
        viewModel.closePrivateFolder()
    }
    BackHandler(
        enabled = !uiState.isPrivateFolderOpen &&
            uiState.editingPhoto == null &&
            uiState.previewPhoto == null &&
            uiState.selectedPhotoIds.isNotEmpty()
    ) {
        viewModel.clearSelection()
    }
    BackHandler(
        enabled = !uiState.isPrivateFolderOpen &&
            uiState.editingPhoto == null &&
            uiState.previewPhoto == null &&
            uiState.selectedPhotoIds.isEmpty() &&
            uiState.activeQuickFilter != null
    ) {
        viewModel.closeQuickFilter()
    }
    BackHandler(
        enabled = !uiState.isPrivateFolderOpen &&
            uiState.editingPhoto == null &&
            uiState.previewPhoto == null &&
            uiState.selectedPhotoIds.isEmpty() &&
            uiState.activeAlbumId != null
    ) {
        viewModel.closeAlbum()
    }
    BackHandler(
        enabled = !uiState.isPrivateFolderOpen &&
            uiState.editingPhoto == null &&
            uiState.previewPhoto == null &&
            uiState.selectedPhotoIds.isEmpty() &&
            uiState.activeAlbumId == null &&
            uiState.activeQuickFilter == null &&
            uiState.selectedTab != GalleryTab.PHOTOS
    ) {
        viewModel.selectTab(GalleryTab.PHOTOS)
    }

    WatercolorGalleryTheme(config = uiState.themeConfig) {
        val tokens = WatercolorTheme.tokens

        CompositionLocalProvider(LocalLowRamMode provides uiState.lowRamMode) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    uiState.editingPhoto != null -> {
                        val photo = uiState.editingPhoto!!
                        PhotoEditorScreen(
                            photo = photo,
                            isExporting = uiState.isExporting,
                            onSaveRecipe = { edits -> viewModel.savePhotoEdits(photo.id, edits) },
                            onExportCopy = { edits -> viewModel.openResizeExport(photo.id, edits) },
                            onClose = viewModel::closeEditor
                        )
                    }

                    uiState.isSettingsOpen -> {
                        SettingsScreen(
                            uiState = uiState,
                            onBack = viewModel::closeSettings,
                            onRequestMediaPermission = requestMediaPermissions,
                            onOpenAppSettings = openAppSettings,
                            onScanNow = { viewModel.refreshMediaStore(silent = false) },
                            onSandboxImport = launchPicker,
                            onToggleAutoScanResume = viewModel::setAutoScanOnResume,
                            onToggleLiveWatcher = viewModel::setLiveCameraWatcher,
                            onSelectAutoLockTimeout = viewModel::setVaultAutoLockTimeout,
                            onOpenChangePin = viewModel::requestChangePin,
                            onLockNow = viewModel::lockNow,
                            onOpenTheme = viewModel::openThemeSheet,
                            onSelectGridColumns = viewModel::setGridColumns,
                            onToggleLowRam = viewModel::setLowRamMode,
                            onSelectCacheSizeMb = viewModel::setThumbnailCacheSizeMb,
                            onClearCache = viewModel::clearImageCache,
                            onSelectExportPreset = viewModel::setDefaultExportPreset,
                            onRunQualityScan = viewModel::runQualityScan,
                            onOpenAbout = viewModel::openAboutDialog
                        )
                    }

                    uiState.isPrivateFolderOpen -> {
                        PrivateFolderScreen(
                            privatePhotos = uiState.privatePhotos,
                            publicPhotos = uiState.visiblePhotos,
                            preferredColumns = uiState.gridColumns,
                            onPhotoClick = { viewModel.openPreview(it.id) },
                            onMoveToPrivate = { ids -> viewModel.setPhotosPrivate(ids, makePrivate = true) },
                            onRestoreToPublic = { ids -> viewModel.setPhotosPrivate(ids, makePrivate = false) },
                            onLockAndExit = viewModel::lockNow,
                            onBack = viewModel::closePrivateFolder
                        )
                    }

                    else -> {
                        WatercolorWashBackground {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val useRail = maxWidth >= 840.dp

                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (useRail) {
                                        GalleryNavigationRail(
                                            selectedTab = uiState.selectedTab,
                                            onSelectTab = viewModel::selectTab
                                        )
                                    }

                                    Scaffold(
                                        modifier = Modifier.weight(1f),
                                        containerColor = Color.Transparent,
                                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                                        topBar = {
                                            val canSwipeToLock = uiState.selectedPhotoIds.isEmpty()
                                            GalleryTopBar(
                                                hasPinConfigured = uiState.hasPinConfigured,
                                                isLocked = uiState.isAppLocked,
                                                gridColumns = uiState.gridColumns,
                                                isDeepMode = tokens.isDeepMode,
                                                onOpenSandboxImport = launchPicker,
                                                onOpenAutoScanStatus = viewModel::openMediaBridgeSheet,
                                                onOpenLockedFolder = viewModel::requestPrivateFolderAccess,
                                                onOpenSettings = viewModel::openSettings,
                                                onOpenTheme = viewModel::openThemeSheet,
                                                onOpenSecurity = viewModel::openSecurityMenuSheet,
                                                onOpenGridLayout = viewModel::openGridLayoutSheet,
                                                onOpenStorage = viewModel::openStorageSheet,
                                                onOpenAbout = viewModel::openAboutDialog,
                                                modifier = Modifier.swipeToLockedFolder(
                                                    enabled = canSwipeToLock,
                                                    triggerDistanceDp = 96f,
                                                    onProgressChange = { swipeProgress = it },
                                                    onTriggered = viewModel::requestPrivateFolderAccess
                                                )
                                            )
                                        },
                                        bottomBar = {
                                            if (!useRail) {
                                                // Restricted strictly to unobstructed horizontal swipe on bottom nav
                                                // ONLY when selectionCount == 0
                                                GalleryBottomNavBar(
                                                    selectedTab = uiState.selectedTab,
                                                    onSelectTab = viewModel::selectTab,
                                                    modifier = Modifier.swipeToLockedFolder(
                                                        enabled = uiState.selectedPhotoIds.isEmpty(),
                                                        triggerDistanceDp = 96f,
                                                        onProgressChange = { swipeProgress = it },
                                                        onTriggered = viewModel::requestPrivateFolderAccess
                                                    )
                                                )
                                            }
                                        }
                                    ) { innerPadding ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(top = innerPadding.calculateTopPadding())
                                        ) {
                                            AnimatedVisibility(
                                                visible = uiState.errorMessage != null && !uiState.isLoading,
                                                enter = fadeIn(),
                                                exit = fadeOut()
                                            ) {
                                                uiState.errorMessage?.let { err ->
                                                    ErrorBoundaryBanner(
                                                        message = err,
                                                        onRetry = viewModel::loadCatalog,
                                                        onDismiss = viewModel::clearError,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }

                                            // NO global/grid-level swipe-to-Private-Folder listener here so
                                            // long-press & drag multi-select never conflicts with Private Folder!
                                            Box(modifier = Modifier.weight(1f)) {
                                                when {
                                                    uiState.isLoading -> {
                                                        Box(
                                                            modifier = Modifier.fillMaxSize(),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            CircularProgressIndicator(
                                                                color = tokens.primaryColor,
                                                                strokeWidth = 2.5.dp
                                                            )
                                                        }
                                                    }

                                                    uiState.photos.isEmpty() && uiState.errorMessage != null -> {
                                                        ErrorBoundaryFallback(
                                                            message = uiState.errorMessage ?: "Unable to read gallery storage.",
                                                            onRetry = viewModel::loadCatalog
                                                        )
                                                    }

                                                    else -> {
                                                        val bottomPad = PaddingValues(
                                                            bottom = innerPadding.calculateBottomPadding()
                                                        )
                                                        Crossfade(
                                                            targetState = Triple(
                                                                uiState.selectedTab,
                                                                uiState.activeAlbum,
                                                                uiState.activeQuickFilter
                                                            ),
                                                            label = "gallery_tab_crossfade"
                                                        ) { (tab, activeAlbum, quickFilter) ->
                                                            when {
                                                                tab == GalleryTab.PHOTOS -> {
                                                                    PhotosScreen(
                                                                        photos = uiState.visiblePhotos,
                                                                        preferredColumns = uiState.gridColumns,
                                                                        selectedIds = uiState.selectedPhotoIds,
                                                                        onStartSelection = viewModel::startSelection,
                                                                        onToggleSelection = viewModel::togglePhotoSelection,
                                                                        onAddSelectionBatch = viewModel::addPhotosToSelection,
                                                                        onClearSelection = viewModel::clearSelection,
                                                                        onLockSelected = { ids ->
                                                                            viewModel.lockSelectedPhotos(ids)
                                                                        },
                                                                        onDeleteSelected = viewModel::deletePhotos,
                                                                        onExportSelected = { photo ->
                                                                            viewModel.clearSelection()
                                                                            viewModel.openResizeExport(photo.id, photo.edits)
                                                                        },
                                                                        onOpenSandboxImport = launchPicker,
                                                                        onPhotoClick = { viewModel.openPreview(it.id) },
                                                                        contentPadding = bottomPad
                                                                    )
                                                                }

                                                                tab == GalleryTab.ALBUMS && activeAlbum != null -> {
                                                                    val albumPhotos = remember(uiState.visiblePhotos, activeAlbum.id) {
                                                                        uiState.visiblePhotos.filter { it.albumId == activeAlbum.id }
                                                                    }
                                                                    Column(modifier = Modifier.fillMaxSize()) {
                                                                        AlbumDetailHeader(
                                                                            album = activeAlbum,
                                                                            count = albumPhotos.size,
                                                                            publicPhotos = uiState.visiblePhotos,
                                                                            onAssignPhotos = { ids ->
                                                                                viewModel.assignPhotosToAlbum(ids, activeAlbum.id)
                                                                            },
                                                                            onRenameAlbum = { name ->
                                                                                viewModel.renameAlbum(activeAlbum.id, name)
                                                                            },
                                                                            onBack = viewModel::closeAlbum
                                                                        )
                                                                        PhotosScreen(
                                                                            photos = albumPhotos,
                                                                            preferredColumns = uiState.gridColumns,
                                                                            selectedIds = uiState.selectedPhotoIds,
                                                                            onStartSelection = viewModel::startSelection,
                                                                            onToggleSelection = viewModel::togglePhotoSelection,
                                                                            onAddSelectionBatch = viewModel::addPhotosToSelection,
                                                                            onClearSelection = viewModel::clearSelection,
                                                                            onLockSelected = { ids ->
                                                                                viewModel.lockSelectedPhotos(ids)
                                                                            },
                                                                            onDeleteSelected = viewModel::deletePhotos,
                                                                            onExportSelected = { photo ->
                                                                                viewModel.clearSelection()
                                                                                viewModel.openResizeExport(photo.id, photo.edits)
                                                                            },
                                                                            onOpenSandboxImport = launchPicker,
                                                                            onPhotoClick = { viewModel.openPreview(it.id) },
                                                                            headerTitle = activeAlbum.name,
                                                                            headerSubtitle = "${albumPhotos.size} ${if (albumPhotos.size == 1) "photo" else "photos"} in album",
                                                                            contentPadding = bottomPad
                                                                        )
                                                                    }
                                                                }

                                                                tab == GalleryTab.ALBUMS -> {
                                                                    AlbumsScreen(
                                                                        albums = uiState.albums,
                                                                        photos = uiState.visiblePhotos,
                                                                        onAlbumClick = { viewModel.openAlbum(it.id) },
                                                                        onCreateAlbum = viewModel::createAlbum,
                                                                        onRenameAlbum = viewModel::renameAlbum,
                                                                        contentPadding = bottomPad
                                                                    )
                                                                }

                                                                tab == GalleryTab.COLLECTIONS && quickFilter != null -> {
                                                                    val filtered = remember(uiState.visiblePhotos, quickFilter) {
                                                                        when (quickFilter) {
                                                                            QuickCollectionFilter.FAVORITES -> uiState.favoritePhotos
                                                                            QuickCollectionFilter.EXPORTS -> uiState.exportedPhotos
                                                                            QuickCollectionFilter.SCREENSHOTS -> uiState.screenshotPhotos
                                                                        }
                                                                    }
                                                                    Column(modifier = Modifier.fillMaxSize()) {
                                                                        Row(
                                                                            modifier = Modifier
                                                                                .fillMaxWidth()
                                                                                .padding(horizontal = 6.dp, vertical = 6.dp),
                                                                            verticalAlignment = Alignment.CenterVertically
                                                                        ) {
                                                                            IconButton(onClick = viewModel::closeQuickFilter) {
                                                                                Icon(
                                                                                    Icons.AutoMirrored.Outlined.ArrowBack,
                                                                                    contentDescription = "Back to Collections",
                                                                                    tint = tokens.inkPrimary
                                                                                )
                                                                            }
                                                                            Text(
                                                                                text = quickFilter.label,
                                                                                style = MaterialTheme.typography.titleLarge,
                                                                                color = tokens.inkPrimary
                                                                            )
                                                                        }
                                                                        PhotosScreen(
                                                                            photos = filtered,
                                                                            preferredColumns = uiState.gridColumns,
                                                                            selectedIds = uiState.selectedPhotoIds,
                                                                            onStartSelection = viewModel::startSelection,
                                                                            onToggleSelection = viewModel::togglePhotoSelection,
                                                                            onAddSelectionBatch = viewModel::addPhotosToSelection,
                                                                            onClearSelection = viewModel::clearSelection,
                                                                            onLockSelected = { ids ->
                                                                                viewModel.lockSelectedPhotos(ids)
                                                                            },
                                                                            onDeleteSelected = viewModel::deletePhotos,
                                                                            onExportSelected = { photo ->
                                                                                viewModel.clearSelection()
                                                                                viewModel.openResizeExport(photo.id, photo.edits)
                                                                            },
                                                                            onOpenSandboxImport = launchPicker,
                                                                            onPhotoClick = { viewModel.openPreview(it.id) },
                                                                            headerTitle = quickFilter.label,
                                                                            headerSubtitle = "${filtered.size} matching public items",
                                                                            contentPadding = bottomPad
                                                                        )
                                                                    }
                                                                }

                                                                else -> {
                                                                    CollectionsScreen(
                                                                        favoriteCount = uiState.favoriteCount,
                                                                        exportedCount = uiState.editedCount,
                                                                        screenshotCount = uiState.screenshotCount,
                                                                        duplicateGroups = uiState.duplicateGroups,
                                                                        hasPinConfigured = uiState.hasPinConfigured,
                                                                        isAppLocked = uiState.isAppLocked,
                                                                        themeConfig = uiState.themeConfig,
                                                                        onSelectQuickFilter = viewModel::openQuickFilter,
                                                                        onOpenPrivateFolder = viewModel::requestPrivateFolderAccess,
                                                                        onOpenThemeCustomizer = viewModel::openThemeSheet,
                                                                        onSetOrChangePin = viewModel::requestChangePin,
                                                                        onToggleLock = {
                                                                            if (uiState.isAppLocked) viewModel.requestUnlockApp()
                                                                            else viewModel.lockNow()
                                                                        },
                                                                        contentPadding = bottomPad
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }

                                                // Live rotating Watercolor Aperture lock-ring + horizontal bar overlay
                                                if (swipeProgress > 0.03f) {
                                                    SwipeLockRingOverlay(
                                                        progress = swipeProgress.coerceIn(0f, 1f),
                                                        modifier = Modifier
                                                            .align(Alignment.BottomCenter)
                                                            .padding(
                                                                bottom = innerPadding.calculateBottomPadding() + 20.dp,
                                                                start = 24.dp,
                                                                end = 24.dp
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Theme & Transparency Sheet
                if (uiState.isThemeSheetOpen) {
                    ThemeCustomizerSheet(
                        config = uiState.themeConfig,
                        onSelectTransparencyMode = viewModel::setTransparencyMode,
                        onSelectPreset = viewModel::selectPreset,
                        onPrimaryHueChange = viewModel::updatePrimaryHue,
                        onAccentHueChange = viewModel::updateAccentHue,
                        onWashOpacityChange = viewModel::updateWashOpacity,
                        onReset = viewModel::resetThemeToDefault,
                        onDismiss = viewModel::closeThemeSheet
                    )
                }

                // Three-Dot Overflow Menu Sheets / Dialogs
                if (uiState.isGridLayoutSheetOpen) {
                    GridLayoutSheet(
                        currentColumns = uiState.gridColumns,
                        onSelectColumns = viewModel::setGridColumns,
                        onDismiss = viewModel::closeGridLayoutSheet
                    )
                }
                if (uiState.isStorageSheetOpen) {
                    StoragePerformanceSheet(
                        photoCount = uiState.photos.size,
                        storageFootprint = uiState.storageFootprintLabel,
                        lowRamMode = uiState.lowRamMode,
                        onToggleLowRam = viewModel::setLowRamMode,
                        onClearCache = viewModel::clearImageCache,
                        onDismiss = viewModel::closeStorageSheet
                    )
                }
                if (uiState.isSecurityMenuSheetOpen) {
                    SecurityMenuSheet(
                        hasPinConfigured = uiState.hasPinConfigured,
                        isLocked = uiState.isAppLocked,
                        onOpenLockedFolder = viewModel::requestPrivateFolderAccess,
                        onSetOrChangePin = viewModel::requestChangePin,
                        onToggleLock = {
                            if (uiState.isAppLocked) viewModel.requestUnlockApp() else viewModel.lockNow()
                        },
                        onDismiss = viewModel::closeSecurityMenuSheet
                    )
                }
                if (uiState.isAboutDialogOpen) {
                    AboutGalleryDialog(onDismiss = viewModel::closeAboutDialog)
                }
                if (uiState.isMediaBridgeSheetOpen || uiState.showMediaPermissionPrompt) {
                    MediaBridgeOnboardingSheet(
                        status = uiState.mediaBridgeStatus,
                        onRequestPermission = requestMediaPermissions,
                        onOpenAppSettings = openAppSettings,
                        onSandboxImport = launchPicker,
                        onDismiss = {
                            if (uiState.showMediaPermissionPrompt) viewModel.dismissMediaPermissionPrompt()
                            viewModel.closeMediaBridgeSheet()
                        }
                    )
                }

                // Photo Preview Dialog (HorizontalPager swipe + conflict-free pinch/double-tap zoom + auto-hide bar)
                uiState.previewPhoto?.let { photo ->
                    val viewerPhotos = remember(
                        uiState.isPrivateFolderOpen,
                        uiState.activeAlbumId,
                        uiState.activeQuickFilter,
                        uiState.photos
                    ) {
                        when {
                            uiState.isPrivateFolderOpen -> uiState.privatePhotos
                            uiState.activeAlbumId != null -> uiState.visiblePhotos.filter { it.albumId == uiState.activeAlbumId }
                            uiState.activeQuickFilter == QuickCollectionFilter.FAVORITES -> uiState.favoritePhotos
                            uiState.activeQuickFilter == QuickCollectionFilter.EXPORTS -> uiState.exportedPhotos
                            uiState.activeQuickFilter == QuickCollectionFilter.SCREENSHOTS -> uiState.screenshotPhotos
                            else -> uiState.visiblePhotos
                        }
                    }
                    PhotoPreviewDialog(
                        photos = viewerPhotos,
                        initialPhotoId = photo.id,
                        onPhotoChanged = viewModel::onPreviewPageChanged,
                        onToggleFavorite = { item -> viewModel.toggleFavorite(item.id) },
                        onEdit = { item -> viewModel.openEditor(item.id) },
                        onExportResize = { item -> viewModel.openResizeExport(item.id, item.edits) },
                        onTogglePrivate = { item ->
                            viewModel.setPhotosPrivate(setOf(item.id), makePrivate = !item.isPrivate)
                        },
                        onDelete = { item -> viewModel.deletePhotos(setOf(item.id)) },
                        onDismiss = viewModel::closePreview
                    )
                }

                // Share / Export Resize Sheet
                val resizeReq = uiState.resizeExportRequest
                val resizePhoto = uiState.resizeExportPhoto
                if (resizeReq != null && resizePhoto != null) {
                    ExportResizeSheet(
                        photo = resizePhoto,
                        edits = resizeReq.edits,
                        isExporting = uiState.isExporting,
                        defaultPreset = uiState.defaultExportPreset,
                        onExport = { maxDim, quality ->
                            viewModel.exportEditedCopy(
                                photoId = resizePhoto.id,
                                edits = resizeReq.edits,
                                maxDimension = maxDim,
                                jpegQuality = quality
                            )
                        },
                        onDismiss = viewModel::closeResizeExport
                    )
                }

                // Security Onboarding & Verification Bottom Sheets
                when (uiState.securitySheetMode) {
                    SecuritySheetMode.FIRST_LAUNCH_SETUP,
                    SecuritySheetMode.SETUP_FOR_PRIVATE_FOLDER,
                    SecuritySheetMode.CHANGE_PIN_INPUT -> {
                        SecuritySetupSheet(
                            isChangeMode = uiState.securitySheetMode == SecuritySheetMode.CHANGE_PIN_INPUT,
                            errorMessage = uiState.securityError,
                            onSave = viewModel::saveNewPin,
                            onSetLater = {
                                viewModel.dismissSecuritySheet(
                                    markSkippedIfFirstLaunch = uiState.securitySheetMode == SecuritySheetMode.FIRST_LAUNCH_SETUP
                                )
                            },
                            onClearError = viewModel::clearSecurityError
                        )
                    }

                    SecuritySheetMode.VERIFY_FOR_PRIVATE_FOLDER -> {
                        SecurityVerifySheet(
                            title = "Unlock Locked Folder",
                            subtitle = "Enter your PIN or password to access hidden photos.",
                            confirmLabel = "Unlock",
                            errorMessage = uiState.securityError,
                            onVerify = viewModel::verifyPin,
                            onDismiss = { viewModel.dismissSecuritySheet(false) },
                            onClearError = viewModel::clearSecurityError
                        )
                    }

                    SecuritySheetMode.VERIFY_FOR_CHANGE_PIN -> {
                        SecurityVerifySheet(
                            title = "Verify Current PIN",
                            subtitle = "Confirm your existing PIN or password before changing it.",
                            confirmLabel = "Continue",
                            errorMessage = uiState.securityError,
                            onVerify = viewModel::verifyPin,
                            onDismiss = { viewModel.dismissSecuritySheet(false) },
                            onClearError = viewModel::clearSecurityError
                        )
                    }

                    SecuritySheetMode.VERIFY_TO_UNLOCK_APP -> {
                        SecurityVerifySheet(
                            title = "Unlock Vault",
                            subtitle = "Enter your PIN or password to unlock Locked Folder access.",
                            confirmLabel = "Unlock",
                            errorMessage = uiState.securityError,
                            onVerify = viewModel::verifyPin,
                            onDismiss = { viewModel.dismissSecuritySheet(false) },
                            onClearError = viewModel::clearSecurityError
                        )
                    }

                    SecuritySheetMode.NONE -> Unit
                }
            }
        }
    }
}

@Composable
private fun SwipeLockRingOverlay(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val tokens = WatercolorTheme.tokens
    val ready = progress >= 1f
    WatercolorGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("swipe_lock_ring_indicator"),
        shape = RoundedCornerShape(26.dp),
        strong = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(46.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                            color = tokens.primaryColor.copy(alpha = 0.22f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = if (ready) tokens.accentColor else tokens.primaryColor,
                            startAngle = -90f,
                            sweepAngle = progress * 360f,
                            useCenter = false,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    WatercolorApertureLogo(
                        modifier = Modifier.size(28.dp),
                        rotationDegrees = progress * 120f,
                        contentDescriptionText = null
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (ready) "Release to open Locked Folder" else "Locked Folder",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.inkPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (ready) "PIN gate ready" else "Keep swiping right →",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ready) tokens.accentTextColor else tokens.inkSecondary
                    )
                }
                Icon(
                    imageVector = if (ready) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = if (ready) tokens.accentTextColor else tokens.primaryTextColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                color = if (ready) tokens.accentColor else tokens.primaryColor,
                trackColor = tokens.primaryColor.copy(alpha = 0.16f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
private fun GalleryTopBar(
    hasPinConfigured: Boolean,
    isLocked: Boolean,
    gridColumns: Int,
    isDeepMode: Boolean,
    onOpenSandboxImport: () -> Unit,
    onOpenAutoScanStatus: () -> Unit,
    onOpenLockedFolder: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenGridLayout: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WatercolorTheme.tokens
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        tokens.topBarSurface,
                        tokens.glassSurface.copy(alpha = tokens.glassSurface.alpha * 0.92f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .border(
                width = 0.75.dp,
                color = tokens.hairlineStroke,
                shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WatercolorApertureLogo(
                modifier = Modifier
                    .size(38.dp)
                    .testTag("header_watercolor_logo")
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Gallery",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.inkPrimary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("header_gallery_title")
            )
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("top_bar_more_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More options",
                        tint = tokens.inkPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = RoundedCornerShape(22.dp),
                    containerColor = tokens.sheetSurface,
                    modifier = Modifier
                        .border(1.dp, tokens.hairlineStroke, RoundedCornerShape(22.dp))
                        .testTag("overflow_dropdown_menu")
                ) {
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text("Locked Folder", color = tokens.inkPrimary, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (!hasPinConfigured) "Set up PIN" else if (isLocked) "PIN protected" else "Unlocked",
                                    color = tokens.inkSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        },
                        leadingIcon = {
                            Icon(
                                if (isLocked || !hasPinConfigured) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                contentDescription = null,
                                tint = tokens.primaryTextColor
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenLockedFolder()
                        },
                        modifier = Modifier.testTag("menu_item_locked_folder")
                    )
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text("Theme & Transparency", color = tokens.inkPrimary, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (isDeepMode) "Deep Transparency • ${tokens.contrastBadge}" else "Light Transparency • ${tokens.contrastBadge}",
                                    color = tokens.inkSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.Palette, contentDescription = null, tint = tokens.primaryTextColor)
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenTheme()
                        },
                        modifier = Modifier.testTag("menu_item_theme")
                    )
                    DropdownMenuItem(
                        text = { Text("Security / Change PIN", color = tokens.inkPrimary, style = MaterialTheme.typography.bodyLarge) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Security, contentDescription = null, tint = tokens.inkSecondary)
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenSecurity()
                        },
                        modifier = Modifier.testTag("menu_item_security")
                    )
                    HorizontalDivider(color = tokens.hairlineStroke, modifier = Modifier.padding(horizontal = 12.dp))
                    DropdownMenuItem(
                        text = {
                            Text("Grid Layout ($gridColumns cols)", color = tokens.inkPrimary, style = MaterialTheme.typography.bodyLarge)
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.GridView, contentDescription = null, tint = tokens.inkSecondary)
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenGridLayout()
                        },
                        modifier = Modifier.testTag("menu_item_grid_layout")
                    )
                    DropdownMenuItem(
                        text = { Text("Storage & Performance", color = tokens.inkPrimary, style = MaterialTheme.typography.bodyLarge) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Storage, contentDescription = null, tint = tokens.inkSecondary)
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenStorage()
                        },
                        modifier = Modifier.testTag("menu_item_storage")
                    )
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text("Sandbox Test Import", color = tokens.inkPrimary, style = MaterialTheme.typography.bodyLarge)
                                Text("Pick local images safely", color = tokens.inkSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = tokens.inkSecondary)
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenSandboxImport()
                        },
                        modifier = Modifier.testTag("menu_item_sandbox_import")
                    )
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text("Auto-Scan Status", color = tokens.inkPrimary, style = MaterialTheme.typography.bodyLarge)
                                Text("AndroidMediaBridge hook", color = tokens.inkSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = tokens.inkSecondary)
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenAutoScanStatus()
                        },
                        modifier = Modifier.testTag("menu_item_auto_scan")
                    )
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text("Settings", color = tokens.inkPrimary, style = MaterialTheme.typography.bodyLarge)
                                Text("Permissions, auto-lock & cleanup", color = tokens.inkSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.Settings, contentDescription = null, tint = tokens.primaryTextColor)
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenSettings()
                        },
                        modifier = Modifier.testTag("menu_item_settings")
                    )
                    DropdownMenuItem(
                        text = { Text("About Gallery", color = tokens.inkPrimary, style = MaterialTheme.typography.bodyLarge) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = tokens.inkSecondary)
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenAbout()
                        },
                        modifier = Modifier.testTag("menu_item_about")
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryBottomNavBar(
    selectedTab: GalleryTab,
    onSelectTab: (GalleryTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = WatercolorTheme.tokens
    NavigationBar(
        containerColor = tokens.navBarSurface,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.navigationBars,
        modifier = modifier
            .border(width = 0.75.dp, color = tokens.hairlineStroke)
            .testTag("gallery_bottom_nav")
    ) {
        GalleryTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = tokens.primaryTextColor,
                    selectedTextColor = tokens.primaryTextColor,
                    indicatorColor = tokens.primaryWash,
                    unselectedIconColor = tokens.inkSecondary,
                    unselectedTextColor = tokens.inkSecondary
                ),
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun GalleryNavigationRail(
    selectedTab: GalleryTab,
    onSelectTab: (GalleryTab) -> Unit
) {
    val tokens = WatercolorTheme.tokens
    NavigationRail(
        containerColor = tokens.navBarSurface,
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .border(width = 0.75.dp, color = tokens.hairlineStroke)
            .testTag("gallery_nav_rail")
    ) {
        Spacer(modifier = Modifier.weight(0.25f))
        GalleryTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = tokens.primaryTextColor,
                    selectedTextColor = tokens.primaryTextColor,
                    indicatorColor = tokens.primaryWash,
                    unselectedIconColor = tokens.inkSecondary,
                    unselectedTextColor = tokens.inkSecondary
                ),
                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}

private fun tabIcon(tab: GalleryTab, selected: Boolean) = when (tab) {
    GalleryTab.PHOTOS -> if (selected) Icons.Filled.PhotoLibrary else Icons.Outlined.PhotoLibrary
    GalleryTab.ALBUMS -> if (selected) Icons.Filled.PhotoAlbum else Icons.Outlined.PhotoAlbum
    GalleryTab.COLLECTIONS -> if (selected) Icons.Filled.CollectionsBookmark else Icons.Outlined.CollectionsBookmark
}
