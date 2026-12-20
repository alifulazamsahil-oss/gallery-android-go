package com.example

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.media.AndroidMediaBridge
import com.example.model.CropRect
import com.example.model.ExportPreset
import com.example.model.VaultAutoLockTimeout
import com.example.ui.GalleryViewModel
import com.example.ui.SecuritySheetMode
import com.example.ui.screens.CropHandle
import com.example.ui.screens.applyCropDrag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GalleryUpgradeTest {

    private val mainDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun manifestDeclaresAndroid14MediaPermissions() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pkgInfo = app.packageManager.getPackageInfo(
            app.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(perms.contains(Manifest.permission.READ_MEDIA_IMAGES))
        assertTrue(perms.contains(Manifest.permission.READ_MEDIA_VIDEO))
        assertTrue(perms.contains(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED))
    }

    @Test
    @Config(sdk = [32])
    fun manifestDeclaresLegacyStoragePermissionOnSdk32() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val pkgInfo = app.packageManager.getPackageInfo(
            app.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        @Suppress("DEPRECATION")
        assertTrue(perms.contains(Manifest.permission.READ_EXTERNAL_STORAGE))
    }

    @Test
    fun cropDragClampsAndPreservesLockedAspect() {
        val freeDragged = applyCropDrag(
            rect = CropRect.FULL,
            handle = CropHandle.TOP_LEFT,
            dx = 0.2f,
            dy = 0.25f,
            lockedRatio = null,
            frameAspect = 1.5f
        )
        assertEquals(0.2f, freeDragged.left, 0.001f)
        assertEquals(0.25f, freeDragged.top, 0.001f)
        assertEquals(1f, freeDragged.right, 0.001f)
        assertEquals(1f, freeDragged.bottom, 0.001f)

        // Clamp prevents shrinking below minimum size or escaping [0, 1]
        val clamped = applyCropDrag(
            rect = CropRect(0.2f, 0.2f, 0.5f, 0.5f),
            handle = CropHandle.BOTTOM_RIGHT,
            dx = -0.9f,
            dy = -0.9f,
            lockedRatio = null,
            frameAspect = 1f,
            minSize = 0.15f
        )
        assertTrue(clamped.width >= 0.149f)
        assertTrue(clamped.height >= 0.149f)
        assertTrue(clamped.left >= 0f && clamped.right <= 1f)
        assertTrue(clamped.top >= 0f && clamped.bottom <= 1f)

        // Moving inside preserves dimensions
        val moved = applyCropDrag(
            rect = CropRect(0.1f, 0.1f, 0.5f, 0.5f),
            handle = CropHandle.MOVE_INSIDE,
            dx = 0.9f,
            dy = 0.9f,
            lockedRatio = null,
            frameAspect = 1f
        )
        assertEquals(0.4f, moved.width, 0.001f)
        assertEquals(0.4f, moved.height, 0.001f)
        assertEquals(1f, moved.right, 0.001f)
        assertEquals(1f, moved.bottom, 0.001f)

        // Preset ratio centered helper
        val squareInWide = CropRect.centeredForRatio(targetRatio = 1f, frameAspect = 2f)
        assertEquals(0.5f, squareInWide.width, 0.001f)
        assertEquals(1f, squareInWide.height, 0.001f)
    }

    @Test
    fun formatDurationFormatsMinutesAndHours() {
        assertEquals("0:09", AndroidMediaBridge.formatDuration(9_000L))
        assertEquals("2:15", AndroidMediaBridge.formatDuration(135_000L))
        assertEquals("1:02:03", AndroidMediaBridge.formatDuration(3_723_000L))
    }

    @Test
    fun batchLockAfterPinSetupMovesAllSelectedAndAutoLocks() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = GalleryViewModel(app)
        // Wait for Dispatchers.IO seed load
        var waitTicks = 0
        while (vm.uiState.value.isLoading && waitTicks < 100) {
            Thread.sleep(20)
            waitTicks++
        }

        val initialVisible = vm.uiState.value.visiblePhotos.take(3).map { it.id }.toSet()
        assertTrue(initialVisible.size >= 2)

        // Trigger multi-select lock with no PIN yet -> should prompt setup & stash ids
        vm.lockSelectedPhotos(initialVisible)
        assertEquals(SecuritySheetMode.SETUP_FOR_PRIVATE_FOLDER, vm.uiState.value.securitySheetMode)
        assertEquals(initialVisible, vm.uiState.value.pendingLockPhotoIds)

        // Setting PIN moves ALL stashed photos into Vault and auto-locks immediately
        vm.saveNewPin("4829")
        waitTicks = 0
        while (vm.uiState.value.privatePhotos.size < initialVisible.size && waitTicks < 100) {
            Thread.sleep(20)
            waitTicks++
        }

        val state = vm.uiState.value
        assertTrue(state.hasPinConfigured)
        assertTrue(state.isAppLocked)
        assertFalse(state.isPrivateFolderOpen)
        assertTrue(state.selectedPhotoIds.isEmpty())
        assertTrue(state.pendingLockPhotoIds.isEmpty())
        assertEquals(initialVisible.size, state.privatePhotos.count { it.id in initialVisible })
        assertEquals(0, state.visiblePhotos.count { it.id in initialVisible })

        // Verify Vault auto-lock on background when Immediate
        vm.setVaultAutoLockTimeout(VaultAutoLockTimeout.IMMEDIATE)
        vm.setDefaultExportPreset(ExportPreset.BALANCED)
        vm.verifyPin("4829")
        vm.requestPrivateFolderAccess()
        vm.onAppBackgrounded()
        assertTrue(vm.uiState.value.isAppLocked)
        assertFalse(vm.uiState.value.isPrivateFolderOpen)
        assertEquals(ExportPreset.BALANCED, vm.uiState.value.defaultExportPreset)
    }
}
