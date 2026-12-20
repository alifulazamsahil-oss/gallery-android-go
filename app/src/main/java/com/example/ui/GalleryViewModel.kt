package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.Coil
import com.example.data.GalleryRepository
import com.example.data.SecurityManager
import com.example.media.AndroidMediaBridge
import com.example.media.MediaBridgeStatus
import com.example.media.QualityScanReport
import com.example.model.AlbumItem
import com.example.model.ExportPreset
import com.example.model.GalleryTab
import com.example.model.PhotoEditState
import com.example.model.PhotoItem
import com.example.model.TransparencyMode
import com.example.model.VaultAutoLockTimeout
import com.example.model.WatercolorPreset
import com.example.model.WatercolorThemeConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class QuickCollectionFilter(val label: String) {
    FAVORITES("Favorites"),
    EXPORTS("Exports"),
    SCREENSHOTS("Screenshots")
}

@Immutable
data class DuplicateGroup(
    val key: String,
    val photos: List<PhotoItem>
)

@Immutable
data class ResizeExportRequest(
    val photoId: String,
    val edits: PhotoEditState
)

enum class SecuritySheetMode {
    NONE,
    FIRST_LAUNCH_SETUP,
    SETUP_FOR_PRIVATE_FOLDER,
    VERIFY_FOR_PRIVATE_FOLDER,
    VERIFY_FOR_CHANGE_PIN,
    VERIFY_TO_UNLOCK_APP,
    CHANGE_PIN_INPUT
}

@Immutable
data class GalleryUiState(
    val isLoading: Boolean = true,
    val isImporting: Boolean = false,
    val isScanningMedia: Boolean = false,
    val isExporting: Boolean = false,
    val isQualityScanning: Boolean = false,
    val selectedTab: GalleryTab = GalleryTab.PHOTOS,
    val photos: List<PhotoItem> = emptyList(),
    val albums: List<AlbumItem> = emptyList(),
    val themeConfig: WatercolorThemeConfig = WatercolorThemeConfig(),
    val isThemeSheetOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val gridColumns: Int = 3,
    val lowRamMode: Boolean = false,
    val vaultAutoLockTimeout: VaultAutoLockTimeout = VaultAutoLockTimeout.IMMEDIATE,
    val autoScanOnResume: Boolean = true,
    val liveCameraWatcher: Boolean = true,
    val defaultExportPreset: ExportPreset = ExportPreset.WHATSAPP,
    val thumbnailCacheSizeMb: Int = 32,
    val storageFootprintLabel: String = "0 KB",
    val cacheFootprintLabel: String = "0 KB",
    val isGridLayoutSheetOpen: Boolean = false,
    val isStorageSheetOpen: Boolean = false,
    val isSecurityMenuSheetOpen: Boolean = false,
    val isMediaBridgeSheetOpen: Boolean = false,
    val showMediaPermissionPrompt: Boolean = false,
    val isAboutDialogOpen: Boolean = false,
    val mediaBridgeStatus: MediaBridgeStatus? = null,
    val qualityScanReport: QualityScanReport? = null,
    val selectedPhotoIds: Set<String> = emptySet(),
    val pendingLockPhotoIds: Set<String> = emptySet(),
    val activeAlbumId: String? = null,
    val activeQuickFilter: QuickCollectionFilter? = null,
    val previewPhotoId: String? = null,
    val editingPhotoId: String? = null,
    val resizeExportRequest: ResizeExportRequest? = null,
    val isPrivateFolderOpen: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val isAppLocked: Boolean = false,
    val securitySheetMode: SecuritySheetMode = SecuritySheetMode.NONE,
    val securityError: String? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null
) {
    val previewPhoto: PhotoItem?
        get() = previewPhotoId?.let { id -> photos.find { it.id == id } }

    val editingPhoto: PhotoItem?
        get() = editingPhotoId?.let { id -> photos.find { it.id == id } }

    val resizeExportPhoto: PhotoItem?
        get() = resizeExportRequest?.let { req -> photos.find { it.id == req.photoId } }

    val activeAlbum: AlbumItem?
        get() = activeAlbumId?.let { id -> albums.find { it.id == id } }

    val visiblePhotos: List<PhotoItem>
        get() = photos
            .filter { !it.isPrivate }
            .sortedByDescending { it.timestampMillis }

    val privatePhotos: List<PhotoItem>
        get() = photos
            .filter { it.isPrivate }
            .sortedByDescending { it.timestampMillis }

    val favoritePhotos: List<PhotoItem>
        get() = visiblePhotos.filter { it.isFavorite }

    val exportedPhotos: List<PhotoItem>
        get() = visiblePhotos.filter { it.isEditedCopy || it.edits.hasEdits }

    val screenshotPhotos: List<PhotoItem>
        get() = visiblePhotos.filter {
            val lower = it.title.lowercase()
            lower.contains("screen") || lower.contains("shot")
        }

    /** Public-only duplicate / similar-name groups (never leaks Private Folder photos). */
    val duplicateGroups: List<DuplicateGroup>
        get() = visiblePhotos
            .groupBy { photo ->
                photo.title.lowercase()
                    .replace(Regex("\\s*\\(edit\\)\\s*"), "")
                    .replace(Regex("[^a-z0-9]+"), " ")
                    .trim()
            }
            .filter { (key, list) -> key.isNotBlank() && list.size > 1 }
            .map { (key, list) -> DuplicateGroup(key = key, photos = list) }

    val favoriteCount: Int
        get() = favoritePhotos.size

    val recentCount: Int
        get() = visiblePhotos.count { it.dateLabel == "Today" }

    val editedCount: Int
        get() = exportedPhotos.size

    val screenshotCount: Int
        get() = screenshotPhotos.size
}

/**
 * Clean MVVM state store for Gallery:
 * - Real MediaStore Images + Videos auto-scan & ContentObserver refresh
 * - Live persisted watercolor theme config & Android Go settings
 * - Multi-select batch lock to Vault + lifecycle/timeout auto-lock
 * - Non-destructive edit recipes (including freehand CropRect) & safe export
 */
class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GalleryRepository(application.applicationContext)
    private val security = SecurityManager(application.applicationContext)

    private val _uiState = MutableStateFlow(GalleryUiState())
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    private var vaultAutoLockJob: Job? = null
    private var mediaRefreshJob: Job? = null
    private var backgroundedAtMillis: Long = 0L
    private var vaultLeftAtMillis: Long = 0L

    init {
        loadCatalog()
    }

    fun loadCatalog() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val snapshot = repository.loadInitialData()
                val hasPin = security.hasPin()
                val showFirstLaunch = security.shouldShowFirstLaunchSetup()
                val savedCols = repository.loadGridColumns()
                val savedLowRam = repository.loadLowRamMode()
                val savedAutoLock = repository.loadVaultAutoLockTimeout()
                val savedAutoScan = repository.loadAutoScanOnResume()
                val savedLiveWatcher = repository.loadLiveCameraWatcher()
                val savedExportPreset = repository.loadDefaultExportPreset()
                val savedCacheMb = repository.loadThumbnailCacheSizeMb()
                val footprint = repository.computeStorageFootprintLabel()
                val cacheFootprint = repository.computeCacheFootprintLabel()
                val bridgeStatus = AndroidMediaBridge.inspectStatus(getApplication())
                val shouldPromptPermission = bridgeStatus.isPermissionDeclaredInManifest &&
                    !bridgeStatus.hasAnyPermission &&
                    !repository.hasPromptedMediaPermission()

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        photos = snapshot.photos,
                        albums = snapshot.albums,
                        themeConfig = snapshot.themeConfig,
                        gridColumns = savedCols,
                        lowRamMode = savedLowRam,
                        vaultAutoLockTimeout = savedAutoLock,
                        autoScanOnResume = savedAutoScan,
                        liveCameraWatcher = savedLiveWatcher,
                        defaultExportPreset = savedExportPreset,
                        thumbnailCacheSizeMb = savedCacheMb,
                        storageFootprintLabel = footprint,
                        cacheFootprintLabel = cacheFootprint,
                        mediaBridgeStatus = bridgeStatus,
                        showMediaPermissionPrompt = shouldPromptPermission,
                        hasPinConfigured = hasPin,
                        isAppLocked = hasPin,
                        securitySheetMode = if (showFirstLaunch && !shouldPromptPermission) {
                            SecuritySheetMode.FIRST_LAUNCH_SETUP
                        } else {
                            SecuritySheetMode.NONE
                        },
                        errorMessage = null
                    )
                }

                if (bridgeStatus.hasAnyPermission) {
                    refreshMediaStore(silent = true)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = t.localizedMessage ?: "Unable to load gallery items."
                    )
                }
            }
        }
    }

    // --- Real Media Permissions & Auto-Scan ---

    fun onMediaPermissionResult(showFeedback: Boolean = true) {
        repository.markMediaPermissionPrompted()
        val status = AndroidMediaBridge.inspectStatus(getApplication())
        val shouldShowPinOnboarding = security.shouldShowFirstLaunchSetup()
        _uiState.update {
            it.copy(
                mediaBridgeStatus = status,
                showMediaPermissionPrompt = false,
                securitySheetMode = if (it.securitySheetMode == SecuritySheetMode.NONE && shouldShowPinOnboarding) {
                    SecuritySheetMode.FIRST_LAUNCH_SETUP
                } else {
                    it.securitySheetMode
                },
                statusMessage = if (showFeedback) {
                    when {
                        status.hasFullAccess -> "Media access granted — scanning device folders"
                        status.hasPartialAccess -> "Selected media access granted"
                        else -> "Media permission denied. Grant anytime in Settings."
                    }
                } else {
                    it.statusMessage
                }
            )
        }
        if (status.hasAnyPermission) {
            refreshMediaStore(silent = false)
        }
    }

    fun openMediaPermissionPrompt() {
        val status = AndroidMediaBridge.inspectStatus(getApplication())
        _uiState.update {
            it.copy(
                mediaBridgeStatus = status,
                showMediaPermissionPrompt = true
            )
        }
    }

    fun dismissMediaPermissionPrompt() {
        repository.markMediaPermissionPrompted()
        val shouldShowPin = security.shouldShowFirstLaunchSetup()
        _uiState.update {
            it.copy(
                showMediaPermissionPrompt = false,
                securitySheetMode = if (it.securitySheetMode == SecuritySheetMode.NONE && shouldShowPin) {
                    SecuritySheetMode.FIRST_LAUNCH_SETUP
                } else {
                    it.securitySheetMode
                }
            )
        }
    }

    fun refreshMediaStore(silent: Boolean = false) {
        if (mediaRefreshJob?.isActive == true) return
        mediaRefreshJob = viewModelScope.launch {
            val status = AndroidMediaBridge.inspectStatus(getApplication())
            if (!status.hasAnyPermission) {
                _uiState.update { it.copy(mediaBridgeStatus = status, isScanningMedia = false) }
                return@launch
            }
            if (!silent) {
                _uiState.update { it.copy(isScanningMedia = true) }
            }
            try {
                val scanned = AndroidMediaBridge.scanDeviceMediaIfPermitted(getApplication(), limit = 200)
                val current = _uiState.value.photos
                val existingById = current.associateBy { it.id }

                // Merge scanned MediaStore items while preserving Vault/favorite/album/edit flags
                val mergedScanned = scanned.map { fresh ->
                    val existing = existingById[fresh.id]
                    if (existing != null) {
                        fresh.copy(
                            albumId = existing.albumId,
                            isFavorite = existing.isFavorite,
                            isPrivate = existing.isPrivate,
                            edits = existing.edits
                        )
                    } else {
                        fresh
                    }
                }
                val scannedIds = scanned.map { it.id }.toSet()
                val localOrBundled = current.filterNot { it.id in scannedIds }
                val combined = (mergedScanned + localOrBundled)
                    .distinctBy { it.id }
                    .sortedByDescending { it.timestampMillis }

                val updatedStatus = status.copy(
                    imageCount = scanned.count { it.mediaKind == com.example.model.MediaKind.IMAGE },
                    videoCount = scanned.count { it.mediaKind == com.example.model.MediaKind.VIDEO }
                )

                val newCount = scanned.count { it.id !in existingById }
                _uiState.update {
                    it.copy(
                        isScanningMedia = false,
                        photos = combined,
                        mediaBridgeStatus = updatedStatus,
                        statusMessage = when {
                            !silent && scanned.isEmpty() -> "No device photos or videos found"
                            !silent && newCount > 0 -> "Indexed $newCount new ${if (newCount == 1) "item" else "items"}"
                            !silent -> "Gallery is up to date (${scanned.size} device items)"
                            newCount > 0 -> "Detected $newCount new ${if (newCount == 1) "item" else "items"}"
                            else -> it.statusMessage
                        }
                    )
                }
                if (combined != current) {
                    repository.saveCatalog(combined, _uiState.value.albums)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _uiState.update { it.copy(isScanningMedia = false) }
            }
        }
    }

    fun runQualityScan() {
        if (_uiState.value.isQualityScanning) return
        viewModelScope.launch {
            _uiState.update { it.copy(isQualityScanning = true) }
            try {
                val report = AndroidMediaBridge.runQualityScan(getApplication(), _uiState.value.photos)
                _uiState.update {
                    it.copy(
                        isQualityScanning = false,
                        qualityScanReport = report,
                        statusMessage = report.summary
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        isQualityScanning = false,
                        errorMessage = "Could not finish duplicate & blur scan."
                    )
                }
            }
        }
    }

    // --- App Lifecycle & Vault Auto-Lock ---

    fun onAppBackgrounded() {
        backgroundedAtMillis = System.currentTimeMillis()
        val state = _uiState.value
        if (state.hasPinConfigured &&
            state.vaultAutoLockTimeout == VaultAutoLockTimeout.IMMEDIATE &&
            (!state.isAppLocked || state.isPrivateFolderOpen)
        ) {
            vaultAutoLockJob?.cancel()
            _uiState.update {
                it.copy(
                    isAppLocked = true,
                    isPrivateFolderOpen = false,
                    previewPhotoId = null
                )
            }
        }
    }

    fun onAppResumed() {
        val now = System.currentTimeMillis()
        val state = _uiState.value
        val status = AndroidMediaBridge.inspectStatus(getApplication())

        var shouldLock = false
        if (state.hasPinConfigured && (!state.isAppLocked || state.isPrivateFolderOpen)) {
            val timeoutMs = state.vaultAutoLockTimeout.timeoutMillis
            val lastExit = maxOf(backgroundedAtMillis, vaultLeftAtMillis)
            if (lastExit > 0L && (now - lastExit) >= timeoutMs) {
                shouldLock = true
            }
        }
        backgroundedAtMillis = 0L

        if (shouldLock) {
            vaultAutoLockJob?.cancel()
            vaultLeftAtMillis = 0L
            _uiState.update {
                it.copy(
                    isAppLocked = true,
                    isPrivateFolderOpen = false,
                    previewPhotoId = null,
                    mediaBridgeStatus = status,
                    statusMessage = "Vault auto-locked"
                )
            }
        } else {
            _uiState.update { it.copy(mediaBridgeStatus = status) }
        }

        if (state.autoScanOnResume && status.hasAnyPermission) {
            refreshMediaStore(silent = true)
        }
    }

    private fun scheduleVaultAutoLockIfNeeded() {
        vaultAutoLockJob?.cancel()
        val state = _uiState.value
        if (!state.hasPinConfigured || state.isAppLocked) return
        val timeout = state.vaultAutoLockTimeout
        if (timeout == VaultAutoLockTimeout.IMMEDIATE) {
            _uiState.update {
                it.copy(isAppLocked = true, isPrivateFolderOpen = false, previewPhotoId = null)
            }
        } else {
            vaultLeftAtMillis = System.currentTimeMillis()
            vaultAutoLockJob = viewModelScope.launch {
                delay(timeout.timeoutMillis)
                if (!_uiState.value.isPrivateFolderOpen && _uiState.value.hasPinConfigured) {
                    _uiState.update {
                        it.copy(
                            isAppLocked = true,
                            previewPhotoId = null,
                            statusMessage = "Vault auto-locked after ${timeout.shortLabel}"
                        )
                    }
                }
            }
        }
    }

    fun selectTab(tab: GalleryTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                selectedPhotoIds = emptySet(),
                activeAlbumId = if (tab != GalleryTab.ALBUMS) null else it.activeAlbumId,
                activeQuickFilter = if (tab != GalleryTab.COLLECTIONS) null else it.activeQuickFilter
            )
        }
    }

    // --- Multi-Select & Batch Actions ---

    fun startSelection(photoId: String) {
        _uiState.update { it.copy(selectedPhotoIds = setOf(photoId)) }
    }

    fun togglePhotoSelection(photoId: String) {
        _uiState.update { state ->
            val next = if (photoId in state.selectedPhotoIds) {
                state.selectedPhotoIds - photoId
            } else {
                state.selectedPhotoIds + photoId
            }
            state.copy(selectedPhotoIds = next)
        }
    }

    fun addPhotosToSelection(photoIds: Set<String>) {
        if (photoIds.isEmpty()) return
        _uiState.update { state ->
            if (state.selectedPhotoIds.containsAll(photoIds)) state
            else state.copy(selectedPhotoIds = state.selectedPhotoIds + photoIds)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedPhotoIds = emptySet()) }
    }

    /**
     * Moves ALL selected photos into the Private Folder/Vault in a single atomic operation.
     * - If no PIN exists yet, stashes [photoIds] and prompts PIN setup first; once saved,
     *   every stashed photo is moved into the Vault and locked automatically.
     * - Always clears selection and re-locks the Vault so newly hidden photos disappear immediately.
     */
    fun lockSelectedPhotos(photoIds: Set<String>) {
        if (photoIds.isEmpty()) return
        if (!security.hasPin()) {
            _uiState.update {
                it.copy(
                    pendingLockPhotoIds = photoIds,
                    securitySheetMode = SecuritySheetMode.SETUP_FOR_PRIVATE_FOLDER,
                    securityError = null
                )
            }
            return
        }
        movePhotosToVaultAndLock(photoIds)
    }

    private fun movePhotosToVaultAndLock(photoIds: Set<String>) {
        if (photoIds.isEmpty()) return
        viewModelScope.launch {
            try {
                val updated = _uiState.value.photos.map { photo ->
                    if (photo.id in photoIds) photo.copy(isPrivate = true) else photo
                }
                val movedCount = updated.count { it.id in photoIds && it.isPrivate }
                vaultAutoLockJob?.cancel()
                _uiState.update {
                    it.copy(
                        photos = updated,
                        selectedPhotoIds = emptySet(),
                        pendingLockPhotoIds = emptySet(),
                        previewPhotoId = if (it.previewPhotoId in photoIds) null else it.previewPhotoId,
                        isPrivateFolderOpen = false,
                        isAppLocked = true,
                        statusMessage = "Locked $movedCount ${if (movedCount == 1) "photo" else "photos"} in Vault"
                    )
                }
                repository.saveCatalog(updated, _uiState.value.albums)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _uiState.update { it.copy(errorMessage = "Could not move selected photos to Vault.") }
            }
        }
    }

    fun deletePhotos(photoIds: Set<String>) {
        if (photoIds.isEmpty()) return
        viewModelScope.launch {
            try {
                val removed = _uiState.value.photos.filter { it.id in photoIds }
                removed.forEach { repository.deleteLocalFileIfOwned(it) }
                val remaining = _uiState.value.photos.filterNot { it.id in photoIds }
                val footprint = repository.computeStorageFootprintLabel()
                _uiState.update {
                    it.copy(
                        photos = remaining,
                        selectedPhotoIds = emptySet(),
                        previewPhotoId = if (it.previewPhotoId in photoIds) null else it.previewPhotoId,
                        storageFootprintLabel = footprint,
                        statusMessage = "Deleted ${removed.size} ${if (removed.size == 1) "photo" else "photos"}"
                    )
                }
                repository.saveCatalog(remaining, _uiState.value.albums)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _uiState.update { it.copy(errorMessage = "Could not delete selected photos.") }
            }
        }
    }

    fun openMediaBridgeSheet() {
        val status = AndroidMediaBridge.inspectStatus(getApplication())
        _uiState.update { it.copy(isMediaBridgeSheetOpen = true, mediaBridgeStatus = status) }
    }

    fun closeMediaBridgeSheet() {
        _uiState.update { it.copy(isMediaBridgeSheetOpen = false) }
    }

    fun openSettings() {
        val status = AndroidMediaBridge.inspectStatus(getApplication())
        val footprint = repository.computeStorageFootprintLabel()
        val cacheSize = repository.computeCacheFootprintLabel()
        _uiState.update {
            it.copy(
                isSettingsOpen = true,
                mediaBridgeStatus = status,
                storageFootprintLabel = footprint,
                cacheFootprintLabel = cacheSize
            )
        }
    }

    fun closeSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun openQuickFilter(filter: QuickCollectionFilter) {
        _uiState.update { it.copy(selectedTab = GalleryTab.COLLECTIONS, activeQuickFilter = filter) }
    }

    fun closeQuickFilter() {
        _uiState.update { it.copy(activeQuickFilter = null) }
    }

    fun openAlbum(albumId: String) {
        _uiState.update { it.copy(selectedTab = GalleryTab.ALBUMS, activeAlbumId = albumId) }
    }

    fun closeAlbum() {
        _uiState.update { it.copy(activeAlbumId = null) }
    }

    fun createAlbum(name: String, subtitle: String = "") {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            try {
                val newAlbum = AlbumItem(
                    id = "album_${System.currentTimeMillis()}",
                    name = trimmed,
                    subtitle = subtitle.trim(),
                    isUserCreated = true
                )
                val updatedAlbums = _uiState.value.albums + newAlbum
                _uiState.update {
                    it.copy(
                        albums = updatedAlbums,
                        statusMessage = "Created album \"$trimmed\""
                    )
                }
                repository.saveCatalog(_uiState.value.photos, updatedAlbums)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _uiState.update { it.copy(errorMessage = "Could not create album.") }
            }
        }
    }

    fun renameAlbum(albumId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            try {
                val updatedAlbums = _uiState.value.albums.map { album ->
                    if (album.id == albumId) album.copy(name = trimmed) else album
                }
                _uiState.update {
                    it.copy(
                        albums = updatedAlbums,
                        statusMessage = "Renamed album to \"$trimmed\""
                    )
                }
                repository.saveCatalog(_uiState.value.photos, updatedAlbums)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _uiState.update { it.copy(errorMessage = "Could not rename album.") }
            }
        }
    }

    fun assignPhotosToAlbum(photoIds: Set<String>, albumId: String) {
        if (photoIds.isEmpty()) return
        viewModelScope.launch {
            try {
                val updatedPhotos = _uiState.value.photos.map { photo ->
                    if (photo.id in photoIds && !photo.isPrivate) {
                        photo.copy(albumId = albumId)
                    } else {
                        photo
                    }
                }
                _uiState.update {
                    it.copy(
                        photos = updatedPhotos,
                        statusMessage = "Assigned ${photoIds.size} ${if (photoIds.size == 1) "photo" else "photos"} to album"
                    )
                }
                repository.saveCatalog(updatedPhotos, _uiState.value.albums)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _uiState.update { it.copy(errorMessage = "Could not assign photos.") }
            }
        }
    }

    fun openResizeExport(photoId: String, edits: PhotoEditState) {
        _uiState.update { it.copy(resizeExportRequest = ResizeExportRequest(photoId, edits)) }
    }

    fun closeResizeExport() {
        _uiState.update { it.copy(resizeExportRequest = null) }
    }

    fun openPreview(photoId: String) {
        _uiState.update { it.copy(previewPhotoId = photoId) }
    }

    fun onPreviewPageChanged(photoId: String) {
        if (_uiState.value.previewPhotoId != photoId) {
            _uiState.update { it.copy(previewPhotoId = photoId) }
        }
    }

    fun closePreview() {
        _uiState.update { it.copy(previewPhotoId = null) }
    }

    fun openEditor(photoId: String) {
        _uiState.update {
            it.copy(
                previewPhotoId = null,
                editingPhotoId = photoId
            )
        }
    }

    fun closeEditor() {
        _uiState.update { it.copy(editingPhotoId = null) }
    }

    fun toggleFavorite(photoId: String) {
        viewModelScope.launch {
            try {
                val updated = _uiState.value.photos.map { photo ->
                    if (photo.id == photoId) photo.copy(isFavorite = !photo.isFavorite) else photo
                }
                _uiState.update { it.copy(photos = updated) }
                repository.saveCatalog(updated, _uiState.value.albums)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _uiState.update { it.copy(errorMessage = "Could not update favorite status.") }
            }
        }
    }

    fun importLocalImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, errorMessage = null) }
            try {
                val imported = mutableListOf<PhotoItem>()
                var failedCount = 0
                val targetAlbum = _uiState.value.activeAlbumId
                for (uri in uris) {
                    val item = repository.importFromUri(uri, targetAlbumId = targetAlbum)
                    if (item != null) imported.add(item) else failedCount++
                }
                if (imported.isNotEmpty()) {
                    val merged = imported + _uiState.value.photos
                    repository.saveCatalog(merged, _uiState.value.albums)
                    val footprint = repository.computeStorageFootprintLabel()
                    val msg = buildString {
                        append("Added ${imported.size} ")
                        append(if (imported.size == 1) "photo" else "photos")
                        if (failedCount > 0) append(" ($failedCount skipped)")
                    }
                    _uiState.update {
                        it.copy(
                            isImporting = false,
                            photos = merged,
                            storageFootprintLabel = footprint,
                            selectedTab = if (targetAlbum == null) GalleryTab.PHOTOS else it.selectedTab,
                            statusMessage = msg
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isImporting = false,
                            errorMessage = "No selected images could be read. Please try another file."
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorMessage = t.localizedMessage ?: "Failed to import local images."
                    )
                }
            }
        }
    }

    // --- Non-destructive Editor Actions ---

    fun savePhotoEdits(photoId: String, edits: PhotoEditState) {
        viewModelScope.launch {
            try {
                val updated = _uiState.value.photos.map { photo ->
                    if (photo.id == photoId) photo.copy(edits = edits) else photo
                }
                _uiState.update {
                    it.copy(
                        photos = updated,
                        editingPhotoId = null,
                        previewPhotoId = photoId,
                        statusMessage = if (edits.hasEdits) "Edits saved non-destructively" else "Original restored"
                    )
                }
                repository.saveCatalog(updated, _uiState.value.albums)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _uiState.update { it.copy(errorMessage = "Could not save edit recipe.") }
            }
        }
    }

    fun exportEditedCopy(
        photoId: String,
        edits: PhotoEditState,
        maxDimension: Int = _uiState.value.defaultExportPreset.maxDimension,
        jpegQuality: Int = _uiState.value.defaultExportPreset.defaultQuality
    ) {
        val target = _uiState.value.photos.find { it.id == photoId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, resizeExportRequest = null, errorMessage = null) }
            try {
                val copy = repository.exportEditedCopy(
                    photo = target,
                    edits = edits,
                    maxDimension = maxDimension,
                    jpegQuality = jpegQuality
                )
                if (copy != null) {
                    val updated = listOf(copy) + _uiState.value.photos
                    repository.saveCatalog(updated, _uiState.value.albums)
                    val footprint = repository.computeStorageFootprintLabel()
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            photos = updated,
                            storageFootprintLabel = footprint,
                            editingPhotoId = null,
                            previewPhotoId = copy.id,
                            statusMessage = "Exported copy (${copy.width}×${copy.height}, ${copy.sizeLabel})"
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            errorMessage = "Could not export edited image copy."
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = t.localizedMessage ?: "Export failed."
                    )
                }
            }
        }
    }

    // --- Secret Swipe Gesture & Private Folder Vault ---

    fun requestPrivateFolderAccess() {
        val hasPin = security.hasPin()
        when {
            !hasPin -> {
                _uiState.update {
                    it.copy(
                        securitySheetMode = SecuritySheetMode.SETUP_FOR_PRIVATE_FOLDER,
                        securityError = null
                    )
                }
            }
            _uiState.value.isAppLocked -> {
                _uiState.update {
                    it.copy(
                        securitySheetMode = SecuritySheetMode.VERIFY_FOR_PRIVATE_FOLDER,
                        securityError = null
                    )
                }
            }
            else -> {
                vaultAutoLockJob?.cancel()
                vaultLeftAtMillis = 0L
                _uiState.update { it.copy(isPrivateFolderOpen = true) }
            }
        }
    }

    fun closePrivateFolder() {
        _uiState.update { it.copy(isPrivateFolderOpen = false, previewPhotoId = null) }
        scheduleVaultAutoLockIfNeeded()
    }

    fun setPhotosPrivate(photoIds: Set<String>, makePrivate: Boolean) {
        if (photoIds.isEmpty()) return
        if (makePrivate && !security.hasPin()) {
            lockSelectedPhotos(photoIds)
            return
        }
        viewModelScope.launch {
            try {
                val updated = _uiState.value.photos.map { photo ->
                    if (photo.id in photoIds) photo.copy(isPrivate = makePrivate) else photo
                }
                val isCurrentlyInVault = _uiState.value.isPrivateFolderOpen
                val autoLockNow = makePrivate && !isCurrentlyInVault
                if (autoLockNow) vaultAutoLockJob?.cancel()
                _uiState.update {
                    it.copy(
                        photos = updated,
                        selectedPhotoIds = emptySet(),
                        previewPhotoId = if (it.previewPhotoId in photoIds) null else it.previewPhotoId,
                        isAppLocked = if (autoLockNow) true else it.isAppLocked,
                        statusMessage = if (makePrivate) {
                            "Locked ${photoIds.size} ${if (photoIds.size == 1) "photo" else "photos"} in Vault"
                        } else {
                            "Restored ${photoIds.size} ${if (photoIds.size == 1) "photo" else "photos"} to Photos"
                        }
                    )
                }
                repository.saveCatalog(updated, _uiState.value.albums)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _uiState.update { it.copy(errorMessage = "Could not update photo privacy.") }
            }
        }
    }

    // --- Security Onboarding & Auth State ---

    fun openSetupPinSheet() {
        _uiState.update {
            it.copy(
                securitySheetMode = SecuritySheetMode.FIRST_LAUNCH_SETUP,
                securityError = null
            )
        }
    }

    fun requestChangePin() {
        if (!security.hasPin()) {
            openSetupPinSheet()
        } else {
            _uiState.update {
                it.copy(
                    securitySheetMode = SecuritySheetMode.VERIFY_FOR_CHANGE_PIN,
                    securityError = null
                )
            }
        }
    }

    fun requestUnlockApp() {
        if (security.hasPin()) {
            _uiState.update {
                it.copy(
                    securitySheetMode = SecuritySheetMode.VERIFY_TO_UNLOCK_APP,
                    securityError = null
                )
            }
        }
    }

    fun lockNow() {
        if (!security.hasPin()) {
            openSetupPinSheet()
            return
        }
        vaultAutoLockJob?.cancel()
        vaultLeftAtMillis = 0L
        _uiState.update {
            it.copy(
                isAppLocked = true,
                isPrivateFolderOpen = false,
                previewPhotoId = null,
                statusMessage = "Vault locked"
            )
        }
    }

    fun saveNewPin(pin: String) {
        val currentMode = _uiState.value.securitySheetMode
        val pendingIds = _uiState.value.pendingLockPhotoIds
        try {
            security.setPin(pin)
            if (pendingIds.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        hasPinConfigured = true,
                        securitySheetMode = SecuritySheetMode.NONE,
                        securityError = null
                    )
                }
                movePhotosToVaultAndLock(pendingIds)
            } else {
                vaultAutoLockJob?.cancel()
                _uiState.update {
                    it.copy(
                        hasPinConfigured = true,
                        isAppLocked = false,
                        isPrivateFolderOpen = currentMode == SecuritySheetMode.SETUP_FOR_PRIVATE_FOLDER || it.isPrivateFolderOpen,
                        securitySheetMode = SecuritySheetMode.NONE,
                        securityError = null,
                        statusMessage = if (currentMode == SecuritySheetMode.CHANGE_PIN_INPUT) {
                            "PIN updated securely"
                        } else {
                            "PIN saved (salted SHA-256 hash)"
                        }
                    )
                }
            }
        } catch (t: Throwable) {
            _uiState.update {
                it.copy(securityError = t.localizedMessage ?: "Could not save PIN.")
            }
        }
    }

    fun verifyPin(input: String) {
        val mode = _uiState.value.securitySheetMode
        if (security.verifyPin(input)) {
            vaultAutoLockJob?.cancel()
            vaultLeftAtMillis = 0L
            when (mode) {
                SecuritySheetMode.VERIFY_FOR_PRIVATE_FOLDER -> {
                    _uiState.update {
                        it.copy(
                            isAppLocked = false,
                            isPrivateFolderOpen = true,
                            securitySheetMode = SecuritySheetMode.NONE,
                            securityError = null
                        )
                    }
                }
                SecuritySheetMode.VERIFY_FOR_CHANGE_PIN -> {
                    _uiState.update {
                        it.copy(
                            securitySheetMode = SecuritySheetMode.CHANGE_PIN_INPUT,
                            securityError = null
                        )
                    }
                }
                SecuritySheetMode.VERIFY_TO_UNLOCK_APP -> {
                    _uiState.update {
                        it.copy(
                            isAppLocked = false,
                            securitySheetMode = SecuritySheetMode.NONE,
                            securityError = null,
                            statusMessage = "Vault unlocked"
                        )
                    }
                }
                else -> _uiState.update {
                    it.copy(securitySheetMode = SecuritySheetMode.NONE, securityError = null)
                }
            }
        } else {
            _uiState.update {
                it.copy(securityError = "Incorrect PIN or password. Please try again.")
            }
        }
    }

    fun dismissSecuritySheet(markSkippedIfFirstLaunch: Boolean) {
        if (markSkippedIfFirstLaunch &&
            (_uiState.value.securitySheetMode == SecuritySheetMode.FIRST_LAUNCH_SETUP)
        ) {
            security.markSetupSkipped()
        }
        _uiState.update {
            it.copy(
                pendingLockPhotoIds = emptySet(),
                securitySheetMode = SecuritySheetMode.NONE,
                securityError = null
            )
        }
    }

    fun clearSecurityError() {
        _uiState.update { it.copy(securityError = null) }
    }

    // --- Editable Watercolor Theme & Transparency ---

    fun openThemeSheet() {
        _uiState.update { it.copy(isThemeSheetOpen = true) }
    }

    fun closeThemeSheet() {
        _uiState.update { it.copy(isThemeSheetOpen = false) }
    }

    fun selectPreset(preset: WatercolorPreset) {
        val currentMode = _uiState.value.themeConfig.transparencyMode
        val next = WatercolorThemeConfig(
            preset = preset,
            primaryHue = preset.primaryHue,
            accentHue = preset.accentHue,
            washOpacity = preset.washOpacity.coerceIn(0.08f, 0.35f),
            transparencyMode = currentMode
        )
        applyAndPersistTheme(next)
    }

    fun setTransparencyMode(mode: TransparencyMode) {
        val next = _uiState.value.themeConfig.copy(transparencyMode = mode)
        applyAndPersistTheme(next)
    }

    fun updatePrimaryHue(hue: Float) {
        val next = _uiState.value.themeConfig.copy(primaryHue = hue.coerceIn(0f, 360f))
        applyAndPersistTheme(next)
    }

    fun updateAccentHue(hue: Float) {
        val next = _uiState.value.themeConfig.copy(accentHue = hue.coerceIn(0f, 360f))
        applyAndPersistTheme(next)
    }

    fun updateWashOpacity(opacity: Float) {
        val next = _uiState.value.themeConfig.copy(washOpacity = opacity.coerceIn(0.08f, 0.35f))
        applyAndPersistTheme(next)
    }

    fun resetThemeToDefault() {
        val defaultConfig = WatercolorThemeConfig(
            preset = WatercolorPreset.MORNING_WASH,
            primaryHue = WatercolorPreset.MORNING_WASH.primaryHue,
            accentHue = WatercolorPreset.MORNING_WASH.accentHue,
            washOpacity = WatercolorPreset.MORNING_WASH.washOpacity.coerceIn(0.08f, 0.35f),
            transparencyMode = TransparencyMode.LIGHT
        )
        applyAndPersistTheme(defaultConfig)
        _uiState.update { it.copy(statusMessage = "Theme reset to Morning Wash (Light)") }
    }

    // --- Settings & Performance Controls ---

    fun setVaultAutoLockTimeout(timeout: VaultAutoLockTimeout) {
        repository.saveVaultAutoLockTimeout(timeout)
        _uiState.update {
            it.copy(
                vaultAutoLockTimeout = timeout,
                statusMessage = "Vault auto-lock: ${timeout.label}"
            )
        }
    }

    fun setAutoScanOnResume(enabled: Boolean) {
        repository.saveAutoScanOnResume(enabled)
        _uiState.update { it.copy(autoScanOnResume = enabled) }
    }

    fun setLiveCameraWatcher(enabled: Boolean) {
        repository.saveLiveCameraWatcher(enabled)
        _uiState.update {
            it.copy(
                liveCameraWatcher = enabled,
                statusMessage = if (enabled) "Live camera folder watcher enabled" else "Live camera watcher paused"
            )
        }
    }

    fun setDefaultExportPreset(preset: ExportPreset) {
        repository.saveDefaultExportPreset(preset)
        _uiState.update {
            it.copy(
                defaultExportPreset = preset,
                statusMessage = "Default export preset: ${preset.label}"
            )
        }
    }

    fun setThumbnailCacheSizeMb(sizeMb: Int) {
        val safe = sizeMb.coerceIn(16, 128)
        repository.saveThumbnailCacheSizeMb(safe)
        _uiState.update {
            it.copy(
                thumbnailCacheSizeMb = safe,
                statusMessage = "Thumbnail cache cap set to $safe MB"
            )
        }
    }

    fun openGridLayoutSheet() {
        _uiState.update { it.copy(isGridLayoutSheetOpen = true) }
    }

    fun closeGridLayoutSheet() {
        _uiState.update { it.copy(isGridLayoutSheetOpen = false) }
    }

    fun setGridColumns(columns: Int) {
        val safe = columns.coerceIn(2, 4)
        repository.saveGridColumns(safe)
        _uiState.update {
            it.copy(
                gridColumns = safe,
                statusMessage = "Grid layout set to $safe columns"
            )
        }
    }

    fun openStorageSheet() {
        val footprint = repository.computeStorageFootprintLabel()
        val cacheSize = repository.computeCacheFootprintLabel()
        _uiState.update {
            it.copy(
                isStorageSheetOpen = true,
                storageFootprintLabel = footprint,
                cacheFootprintLabel = cacheSize
            )
        }
    }

    fun closeStorageSheet() {
        _uiState.update { it.copy(isStorageSheetOpen = false) }
    }

    fun setLowRamMode(enabled: Boolean) {
        repository.saveLowRamMode(enabled)
        _uiState.update {
            it.copy(
                lowRamMode = enabled,
                statusMessage = if (enabled) "Low-RAM thumbnail mode enabled" else "Standard thumbnail quality enabled"
            )
        }
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun clearImageCache() {
        viewModelScope.launch {
            runCatching {
                val loader = Coil.imageLoader(getApplication())
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
            }
            val footprint = repository.computeStorageFootprintLabel()
            val cacheSize = repository.computeCacheFootprintLabel()
            _uiState.update {
                it.copy(
                    storageFootprintLabel = footprint,
                    cacheFootprintLabel = cacheSize,
                    statusMessage = "Thumbnail cache cleared"
                )
            }
        }
    }

    fun openSecurityMenuSheet() {
        _uiState.update { it.copy(isSecurityMenuSheetOpen = true) }
    }

    fun closeSecurityMenuSheet() {
        _uiState.update { it.copy(isSecurityMenuSheetOpen = false) }
    }

    fun openAboutDialog() {
        _uiState.update { it.copy(isAboutDialogOpen = true) }
    }

    fun closeAboutDialog() {
        _uiState.update { it.copy(isAboutDialogOpen = false) }
    }

    private fun applyAndPersistTheme(config: WatercolorThemeConfig) {
        _uiState.update { it.copy(themeConfig = config) }
        try {
            repository.saveThemeConfig(config)
        } catch (_: Throwable) {
            _uiState.update { it.copy(errorMessage = "Could not persist theme settings.") }
        }
    }

    fun reportError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    override fun onCleared() {
        vaultAutoLockJob?.cancel()
        mediaRefreshJob?.cancel()
        super.onCleared()
    }
}
