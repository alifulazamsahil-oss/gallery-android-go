package com.example.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.example.model.PhotoItem
import com.example.model.PhotoSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Status snapshot exposed to the permission onboarding sheet and Collections diagnostics.
 */
data class MediaBridgeStatus(
    val requiredPermission: String,
    val isPermissionDeclaredInManifest: Boolean,
    val hasRuntimePermission: Boolean,
    val bridgeModeLabel: String,
    val statusDetail: String
)

/**
 * Native MediaStore auto-scan bridge for real Android Go builds.
 *
 * In sandboxed/Play-compliant preview builds (without broad READ_MEDIA_IMAGES manifest grants),
 * this bridge gracefully reports Sandbox Mode and directs test imports through the zero-permission
 * Android Photo Picker while keeping the MediaStore query pipeline ready for real device builds.
 */
object AndroidMediaBridge {

    val requiredReadPermission: String
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            @Suppress("DEPRECATION")
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun inspectStatus(context: Context): MediaBridgeStatus {
        val perm = requiredReadPermission
        val declared = runCatching {
            val pkgInfo = context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_PERMISSIONS
            )
            pkgInfo.requestedPermissions?.contains(perm) == true
        }.getOrDefault(false)

        val granted = ContextCompat.checkSelfPermission(
            context,
            perm
        ) == PackageManager.PERMISSION_GRANTED

        return when {
            declared && granted -> MediaBridgeStatus(
                requiredPermission = perm,
                isPermissionDeclaredInManifest = true,
                hasRuntimePermission = true,
                bridgeModeLabel = "Live MediaStore Auto-Scan",
                statusDetail = "Device media folders are automatically indexed via MediaStore."
            )
            declared -> MediaBridgeStatus(
                requiredPermission = perm,
                isPermissionDeclaredInManifest = true,
                hasRuntimePermission = false,
                bridgeModeLabel = "Permission Required",
                statusDetail = "Grant media access to enable automatic background folder scanning."
            )
            else -> MediaBridgeStatus(
                requiredPermission = perm,
                isPermissionDeclaredInManifest = false,
                hasRuntimePermission = false,
                bridgeModeLabel = "Sandbox Mode (Photo Picker)",
                statusDetail = "Prototype build omits broad storage permissions. Use Sandbox Test Import in the ⋮ menu to test local files safely."
            )
        }
    }

    /**
     * Queries device images from MediaStore when runtime permission is granted.
     * Returns an empty list safely if running in Sandbox Mode.
     */
    suspend fun scanDeviceImagesIfPermitted(
        context: Context,
        limit: Int = 60
    ): List<PhotoItem> = withContext(Dispatchers.IO) {
        val status = inspectStatus(context)
        if (!status.hasRuntimePermission) return@withContext emptyList()

        runCatching {
            val results = mutableListOf<PhotoItem>()
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.WIDTH,
                MediaStore.Images.Media.HEIGHT,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.DATA
            )
            val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val wCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val hCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val dataCol = cursor.getColumnIndex(MediaStore.Images.Media.DATA)

                while (cursor.moveToNext() && results.size < limit) {
                    val path = if (dataCol >= 0) cursor.getString(dataCol) else null
                    if (path.isNullOrBlank()) continue
                    val ts = cursor.getLong(dateCol) * 1000L
                    val kb = (cursor.getLong(sizeCol) / 1024L).coerceAtLeast(1L)
                    results.add(
                        PhotoItem(
                            id = "ms_${cursor.getLong(idCol)}",
                            title = cursor.getString(nameCol) ?: "Photo",
                            dateLabel = "Device",
                            timestampMillis = ts,
                            width = cursor.getInt(wCol).coerceAtLeast(1),
                            height = cursor.getInt(hCol).coerceAtLeast(1),
                            source = PhotoSource.LocalFile(path),
                            sizeLabel = if (kb >= 1024L) "${"%.1f".format(kb / 1024f)} MB" else "$kb KB"
                        )
                    )
                }
            }
            results
        }.getOrDefault(emptyList())
    }
}
