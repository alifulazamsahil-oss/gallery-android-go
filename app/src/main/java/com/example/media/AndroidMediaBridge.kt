package com.example.media

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.example.model.MediaKind
import com.example.model.PhotoItem
import com.example.model.PhotoSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Rich runtime permission + auto-scan status snapshot exposed to onboarding & Settings.
 */
data class MediaBridgeStatus(
    val requiredPermissions: List<String>,
    val isPermissionDeclaredInManifest: Boolean,
    val hasFullAccess: Boolean,
    val hasPartialAccess: Boolean,
    val hasVideoAccess: Boolean,
    val bridgeModeLabel: String,
    val statusDetail: String,
    val imageCount: Int = 0,
    val videoCount: Int = 0
) {
    val hasAnyPermission: Boolean
        get() = hasFullAccess || hasPartialAccess
    val requiredPermission: String
        get() = requiredPermissions.firstOrNull() ?: "READ_MEDIA_IMAGES"
}

/**
 * Result of lightweight on-device duplicate & low-sharpness ("blurry") scan.
 */
data class QualityScanReport(
    val duplicateCount: Int,
    val blurryPhotoIds: Set<String>,
    val scannedAtMillis: Long,
    val summary: String
)

/**
 * Real Android MediaStore scanner for Images & Videos, supporting:
 * - Android 14+ full and selected-photos (`READ_MEDIA_VISUAL_USER_SELECTED`) access
 * - Android 13 (`READ_MEDIA_IMAGES` + `READ_MEDIA_VIDEO`)
 * - Android 12 and below (`READ_EXTERNAL_STORAGE`)
 * - Live `ContentObserver` registration for new camera photos & screenshots
 * - On-device duplicate & blur candidate scan
 */
object AndroidMediaBridge {

    fun requiredRuntimePermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO
        )
        else -> arrayOf(
            @Suppress("DEPRECATION")
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
    }

    fun inspectStatus(context: Context): MediaBridgeStatus {
        val perms = requiredRuntimePermissions().toList()
        val declaredPerms = runCatching {
            val pkgInfo = context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_PERMISSIONS
            )
            pkgInfo.requestedPermissions?.toSet() ?: emptySet()
        }.getOrDefault(emptySet())

        val isDeclared = perms.any { it in declaredPerms }

        fun granted(perm: String): Boolean =
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

        val hasFull: Boolean
        val hasPartial: Boolean
        val hasVideo: Boolean

        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                val imgGranted = granted(Manifest.permission.READ_MEDIA_IMAGES)
                val vidGranted = granted(Manifest.permission.READ_MEDIA_VIDEO)
                val selectedGranted = granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                hasFull = imgGranted
                hasVideo = vidGranted
                hasPartial = !imgGranted && !vidGranted && selectedGranted
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                val imgGranted = granted(Manifest.permission.READ_MEDIA_IMAGES)
                val vidGranted = granted(Manifest.permission.READ_MEDIA_VIDEO)
                hasFull = imgGranted
                hasVideo = vidGranted
                hasPartial = false
            }
            else -> {
                @Suppress("DEPRECATION")
                val legacy = granted(Manifest.permission.READ_EXTERNAL_STORAGE)
                hasFull = legacy
                hasVideo = legacy
                hasPartial = false
            }
        }

        return when {
            hasFull -> MediaBridgeStatus(
                requiredPermissions = perms,
                isPermissionDeclaredInManifest = isDeclared,
                hasFullAccess = true,
                hasPartialAccess = false,
                hasVideoAccess = hasVideo,
                bridgeModeLabel = if (hasVideo) "Full Access (Photos & Videos)" else "Photos Access Granted",
                statusDetail = "MediaStore auto-scans new photos, screenshots, and videos automatically."
            )
            hasPartial -> MediaBridgeStatus(
                requiredPermissions = perms,
                isPermissionDeclaredInManifest = isDeclared,
                hasFullAccess = false,
                hasPartialAccess = true,
                hasVideoAccess = false,
                bridgeModeLabel = "Selected Media Access",
                statusDetail = "Android 14+ limited access is active. Grant full Photos & Videos access in Settings to auto-scan all folders."
            )
            isDeclared -> MediaBridgeStatus(
                requiredPermissions = perms,
                isPermissionDeclaredInManifest = true,
                hasFullAccess = false,
                hasPartialAccess = false,
                hasVideoAccess = false,
                bridgeModeLabel = "Permission Required",
                statusDetail = "Grant Photos & Videos permission so Gallery can auto-index device folders and watch for new captures."
            )
            else -> MediaBridgeStatus(
                requiredPermissions = perms,
                isPermissionDeclaredInManifest = false,
                hasFullAccess = false,
                hasPartialAccess = false,
                hasVideoAccess = false,
                bridgeModeLabel = "Sandbox Mode (Photo Picker)",
                statusDetail = "Storage permission is not declared. Use Sandbox Test Import in the ⋮ menu."
            )
        }
    }

    /**
     * Scans device Images & Videos via MediaStore sorted chronologically (newest first)
     * with scoped-storage-safe `ContentUris.withAppendedId`.
     */
    suspend fun scanDeviceMediaIfPermitted(
        context: Context,
        limit: Int = 180
    ): List<PhotoItem> = withContext(Dispatchers.IO) {
        val status = inspectStatus(context)
        if (!status.hasAnyPermission) return@withContext emptyList()

        val images = scanImages(context, limit = limit)
        val videos = if (status.hasVideoAccess || status.hasPartialAccess) {
            scanVideos(context, limit = (limit / 3).coerceAtLeast(24))
        } else {
            emptyList()
        }

        (images + videos)
            .sortedByDescending { it.timestampMillis }
            .take(limit)
    }

    private fun scanImages(context: Context, limit: Int): List<PhotoItem> = runCatching {
        val results = mutableListOf<PhotoItem>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME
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
            val takenCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val wCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val hCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val bucketCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)

            while (cursor.moveToNext() && results.size < limit) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                val rawTaken = if (takenCol >= 0) cursor.getLong(takenCol) else 0L
                val rawAdded = cursor.getLong(addedCol) * 1000L
                val ts = if (rawTaken > 0L) rawTaken else rawAdded
                val kb = (cursor.getLong(sizeCol) / 1024L).coerceAtLeast(1L)
                val displayName = cursor.getString(nameCol) ?: "IMG_$id"
                val bucket = if (bucketCol >= 0) cursor.getString(bucketCol) else null
                val title = if (bucket.equals("Screenshots", ignoreCase = true) && !displayName.contains("screen", true)) {
                    "Screenshot $displayName"
                } else {
                    displayName
                }

                results.add(
                    PhotoItem(
                        id = "ms_img_$id",
                        title = title,
                        dateLabel = formatDateBucket(ts),
                        timestampMillis = ts,
                        width = cursor.getInt(wCol).coerceAtLeast(1),
                        height = cursor.getInt(hCol).coerceAtLeast(1),
                        source = PhotoSource.MediaStoreUri(uri.toString(), isVideo = false),
                        sizeLabel = formatSizeKb(kb),
                        mediaKind = MediaKind.IMAGE
                    )
                )
            }
        }
        results
    }.getOrDefault(emptyList())

    private fun scanVideos(context: Context, limit: Int): List<PhotoItem> = runCatching {
        val results = mutableListOf<PhotoItem>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATE_TAKEN,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val takenCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_TAKEN)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val wCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val hCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)

            while (cursor.moveToNext() && results.size < limit) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                val rawTaken = if (takenCol >= 0) cursor.getLong(takenCol) else 0L
                val rawAdded = cursor.getLong(addedCol) * 1000L
                val ts = if (rawTaken > 0L) rawTaken else rawAdded
                val kb = (cursor.getLong(sizeCol) / 1024L).coerceAtLeast(1L)
                val duration = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                results.add(
                    PhotoItem(
                        id = "ms_vid_$id",
                        title = cursor.getString(nameCol) ?: "VID_$id",
                        dateLabel = formatDateBucket(ts),
                        timestampMillis = ts,
                        width = cursor.getInt(wCol).coerceAtLeast(1),
                        height = cursor.getInt(hCol).coerceAtLeast(1),
                        source = PhotoSource.MediaStoreUri(uri.toString(), isVideo = true),
                        sizeLabel = formatSizeKb(kb),
                        mediaKind = MediaKind.VIDEO,
                        durationMillis = duration
                    )
                )
            }
        }
        results
    }.getOrDefault(emptyList())

    /**
     * Registers a live ContentObserver on MediaStore Images & Videos URIs.
     * Returns an unregister callback safe to invoke from `DisposableEffect.onDispose`.
     */
    fun registerMediaObserver(
        context: Context,
        onMediaChanged: () -> Unit
    ): () -> Unit {
        val handler = Handler(Looper.getMainLooper())
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                onMediaChanged()
            }

            override fun onChange(selfChange: Boolean, uri: Uri?) {
                onMediaChanged()
            }
        }
        val resolver = context.contentResolver
        runCatching {
            resolver.registerContentObserver(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, observer)
            resolver.registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, observer)
        }
        return {
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }

    /**
     * Fast on-device scan for duplicate names and potentially blurry (low edge-variance) photos.
     * Runs on tiny 64px sampled bitmaps to stay Android Go memory-safe.
     */
    suspend fun runQualityScan(
        context: Context,
        photos: List<PhotoItem>
    ): QualityScanReport = withContext(Dispatchers.IO) {
        val publicPhotos = photos.filter { !it.isPrivate }
        val dupCount = publicPhotos
            .groupBy { photo ->
                photo.title.lowercase()
                    .replace(Regex("\\s*\\(edit\\)\\s*"), "")
                    .replace(Regex("[^a-z0-9]+"), " ")
                    .trim()
            }
            .count { (k, list) -> k.isNotBlank() && list.size > 1 }

        val blurryIds = mutableSetOf<String>()
        publicPhotos
            .filter { it.mediaKind == MediaKind.IMAGE }
            .take(40)
            .forEach { photo ->
                val sharpness = estimateSharpnessScore(context, photo.source)
                if (sharpness != null && sharpness < 18.0) {
                    blurryIds.add(photo.id)
                }
            }

        val summary = when {
            dupCount == 0 && blurryIds.isEmpty() -> "No duplicates or blurry shots detected."
            else -> buildString {
                if (dupCount > 0) append("$dupCount duplicate ${if (dupCount == 1) "group" else "groups"}")
                if (dupCount > 0 && blurryIds.isNotEmpty()) append(" • ")
                if (blurryIds.isNotEmpty()) append("${blurryIds.size} soft/blurry ${if (blurryIds.size == 1) "candidate" else "candidates"}")
            }
        }
        QualityScanReport(
            duplicateCount = dupCount,
            blurryPhotoIds = blurryIds,
            scannedAtMillis = System.currentTimeMillis(),
            summary = summary
        )
    }

    private fun estimateSharpnessScore(context: Context, source: PhotoSource): Double? {
        val bmp = runCatching {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = 16
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            when (source) {
                is PhotoSource.BundledDrawable -> {
                    val id = context.resources.getIdentifier(source.drawableName, "drawable", context.packageName)
                    if (id == 0) null else BitmapFactory.decodeResource(context.resources, id, opts)
                }
                is PhotoSource.LocalFile -> BitmapFactory.decodeFile(source.path, opts)
                is PhotoSource.MediaStoreUri -> {
                    if (source.isVideo) null
                    else context.contentResolver.openInputStream(Uri.parse(source.uriString))?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                }
            }
        }.getOrNull() ?: return null

        return try {
            val scaled = Bitmap.createScaledBitmap(bmp, 48, 48, false)
            if (scaled !== bmp) bmp.recycle()
            val pixels = IntArray(48 * 48)
            scaled.getPixels(pixels, 0, 48, 0, 0, 48, 48)
            scaled.recycle()

            var diffSum = 0.0
            var count = 0
            for (y in 1 until 47) {
                for (x in 1 until 47) {
                    val c = luma(pixels[y * 48 + x])
                    val r = luma(pixels[y * 48 + x + 1])
                    val d = luma(pixels[(y + 1) * 48 + x])
                    diffSum += abs(c - r) + abs(c - d)
                    count += 2
                }
            }
            if (count == 0) null else diffSum / count
        } catch (_: Throwable) {
            null
        }
    }

    private fun luma(argb: Int): Double {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return 0.299 * r + 0.587 * g + 0.114 * b
    }

    fun formatDateBucket(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return "Earlier"
        val nowCal = Calendar.getInstance()
        val targetCal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val sameYear = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR)
        val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - targetCal.get(Calendar.DAY_OF_YEAR)

        return when {
            sameYear && dayDiff == 0 -> "Today"
            sameYear && dayDiff == 1 -> "Yesterday"
            sameYear && dayDiff in 2..6 -> "This week"
            sameYear -> SimpleDateFormat("MMMM", Locale.getDefault()).format(Date(timestampMillis))
            else -> SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(timestampMillis))
        }
    }

    fun formatDuration(durationMillis: Long): String {
        val totalSec = (durationMillis / 1000L).coerceAtLeast(0L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return if (mins >= 60L) {
            val hrs = mins / 60L
            String.format(Locale.getDefault(), "%d:%02d:%02d", hrs, mins % 60L, secs)
        } else {
            String.format(Locale.getDefault(), "%d:%02d", mins, secs)
        }
    }

    private fun formatSizeKb(kb: Long): String = if (kb >= 1024L) {
        String.format(Locale.getDefault(), "%.1f MB", kb / 1024f)
    } else {
        "$kb KB"
    }
}
