package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.AlbumItem
import com.example.model.CropAspect
import com.example.model.CropRect
import com.example.model.DrawStroke
import com.example.model.ExportPreset
import com.example.model.MediaKind
import com.example.model.NormalizedPoint
import com.example.model.PhotoEditState
import com.example.model.PhotoFilter
import com.example.model.PhotoItem
import com.example.model.PhotoSource
import com.example.model.TextStamp
import com.example.model.TransparencyMode
import com.example.model.VaultAutoLockTimeout
import com.example.model.WatercolorPreset
import com.example.model.WatercolorThemeConfig
import com.example.util.ImageEditRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class GallerySnapshot(
    val photos: List<PhotoItem>,
    val albums: List<AlbumItem>,
    val themeConfig: WatercolorThemeConfig
)

/**
 * Lightweight local repository backed by internal app storage + org.json index.
 * Zero heavy ORM overhead — tailored for fast startup on Android Go devices.
 */
class GalleryRepository(private val context: Context) {

    private val themePrefs: SharedPreferences =
        context.getSharedPreferences("gallery_theme_prefs", Context.MODE_PRIVATE)
    private val photosDir: File = File(context.filesDir, "photos").apply { mkdirs() }
    private val indexFile: File = File(context.filesDir, "gallery_index.json")

    suspend fun loadInitialData(): GallerySnapshot = withContext(Dispatchers.IO) {
        val theme = loadThemeConfig()
        val (photos, albums) = loadIndexOrSeed()
        GallerySnapshot(photos = photos, albums = albums, themeConfig = theme)
    }

    fun loadThemeConfig(): WatercolorThemeConfig {
        val presetName = themePrefs.getString(KEY_PRESET, WatercolorPreset.MORNING_WASH.name)
        val preset = runCatching { WatercolorPreset.valueOf(presetName ?: "") }
            .getOrDefault(WatercolorPreset.MORNING_WASH)
        val modeName = themePrefs.getString(KEY_TRANSPARENCY_MODE, TransparencyMode.LIGHT.name)
        val mode = runCatching { TransparencyMode.valueOf(modeName ?: "") }
            .getOrDefault(TransparencyMode.LIGHT)
        return WatercolorThemeConfig(
            preset = preset,
            primaryHue = themePrefs.getFloat(KEY_PRIMARY_HUE, preset.primaryHue),
            accentHue = themePrefs.getFloat(KEY_ACCENT_HUE, preset.accentHue),
            washOpacity = themePrefs.getFloat(KEY_WASH_OPACITY, preset.washOpacity).coerceIn(0.08f, 0.35f),
            transparencyMode = mode
        )
    }

    fun saveThemeConfig(config: WatercolorThemeConfig) {
        themePrefs.edit()
            .putString(KEY_PRESET, config.preset.name)
            .putFloat(KEY_PRIMARY_HUE, config.primaryHue)
            .putFloat(KEY_ACCENT_HUE, config.accentHue)
            .putFloat(KEY_WASH_OPACITY, config.washOpacity.coerceIn(0.08f, 0.35f))
            .putString(KEY_TRANSPARENCY_MODE, config.transparencyMode.name)
            .apply()
    }

    fun loadGridColumns(): Int = themePrefs.getInt(KEY_GRID_COLUMNS, 3).coerceIn(2, 4)

    fun saveGridColumns(columns: Int) {
        themePrefs.edit().putInt(KEY_GRID_COLUMNS, columns.coerceIn(2, 4)).apply()
    }

    fun loadLowRamMode(): Boolean = themePrefs.getBoolean(KEY_LOW_RAM_MODE, false)

    fun saveLowRamMode(enabled: Boolean) {
        themePrefs.edit().putBoolean(KEY_LOW_RAM_MODE, enabled).apply()
    }

    fun loadVaultAutoLockTimeout(): VaultAutoLockTimeout {
        val raw = themePrefs.getString(KEY_VAULT_AUTO_LOCK, VaultAutoLockTimeout.IMMEDIATE.name)
        return runCatching { VaultAutoLockTimeout.valueOf(raw ?: "") }
            .getOrDefault(VaultAutoLockTimeout.IMMEDIATE)
    }

    fun saveVaultAutoLockTimeout(timeout: VaultAutoLockTimeout) {
        themePrefs.edit().putString(KEY_VAULT_AUTO_LOCK, timeout.name).apply()
    }

    fun loadAutoScanOnResume(): Boolean = themePrefs.getBoolean(KEY_AUTO_SCAN_RESUME, true)

    fun saveAutoScanOnResume(enabled: Boolean) {
        themePrefs.edit().putBoolean(KEY_AUTO_SCAN_RESUME, enabled).apply()
    }

    fun loadLiveCameraWatcher(): Boolean = themePrefs.getBoolean(KEY_LIVE_WATCHER, true)

    fun saveLiveCameraWatcher(enabled: Boolean) {
        themePrefs.edit().putBoolean(KEY_LIVE_WATCHER, enabled).apply()
    }

    fun loadDefaultExportPreset(): ExportPreset {
        val raw = themePrefs.getString(KEY_DEFAULT_EXPORT_PRESET, ExportPreset.WHATSAPP.name)
        return runCatching { ExportPreset.valueOf(raw ?: "") }
            .getOrDefault(ExportPreset.WHATSAPP)
    }

    fun saveDefaultExportPreset(preset: ExportPreset) {
        themePrefs.edit().putString(KEY_DEFAULT_EXPORT_PRESET, preset.name).apply()
    }

    fun loadThumbnailCacheSizeMb(): Int = themePrefs.getInt(KEY_CACHE_SIZE_MB, 32).coerceIn(16, 128)

    fun saveThumbnailCacheSizeMb(sizeMb: Int) {
        themePrefs.edit().putInt(KEY_CACHE_SIZE_MB, sizeMb.coerceIn(16, 128)).apply()
    }

    fun hasPromptedMediaPermission(): Boolean = themePrefs.getBoolean(KEY_PROMPTED_MEDIA_PERM, false)

    fun markMediaPermissionPrompted() {
        themePrefs.edit().putBoolean(KEY_PROMPTED_MEDIA_PERM, true).apply()
    }

    fun computeStorageFootprintLabel(): String {
        val photosBytes = runCatching {
            photosDir.listFiles()?.sumOf { it.length() } ?: 0L
        }.getOrDefault(0L)
        return formatSizeKb((photosBytes / 1024L).coerceAtLeast(0L))
    }

    fun computeCacheFootprintLabel(): String {
        val cacheBytes = runCatching {
            context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
        return formatSizeKb((cacheBytes / 1024L).coerceAtLeast(0L))
    }

    suspend fun saveCatalog(photos: List<PhotoItem>, albums: List<AlbumItem>) = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject().apply {
                put("version", 1)
                put("albums", JSONArray().apply {
                    albums.forEach { put(it.toJson()) }
                })
                put("photos", JSONArray().apply {
                    photos.forEach { put(it.toJson()) }
                })
            }
            val tmp = File(context.filesDir, "gallery_index.json.tmp")
            tmp.writeText(root.toString())
            if (indexFile.exists()) indexFile.delete()
            tmp.renameTo(indexFile)
        }
    }

    /**
     * Copies a device Photo Picker URI into private app storage, downsampling safely
     * so imported images stay fast and never vanish when temporary URI grants expire.
     */
    suspend fun importFromUri(uri: Uri, targetAlbumId: String? = null): PhotoItem? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val sample = calculateSampleSize(bounds.outWidth, bounds.outHeight, 1800)
            val bitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(
                    stream,
                    null,
                    BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                )
            } ?: return@runCatching null

            val fileName = "imp_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            val destFile = File(photosDir, fileName)
            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            val width = bitmap.width
            val height = bitmap.height
            bitmap.recycle()

            val now = System.currentTimeMillis()
            val kb = (destFile.length() / 1024L).coerceAtLeast(1L)
            PhotoItem(
                id = "photo_${UUID.randomUUID().toString().take(10)}",
                title = "Photo ${SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(now))}",
                dateLabel = "Today",
                timestampMillis = now,
                width = width,
                height = height,
                source = PhotoSource.LocalFile(destFile.absolutePath),
                albumId = targetAlbumId,
                isFavorite = false,
                isPrivate = false,
                isEditedCopy = false,
                sizeLabel = formatSizeKb(kb)
            )
        }.getOrNull()
    }

    /**
     * Exports a photo's non-destructive edits as a brand-new JPEG copy in Gallery
     * and attempts to mirror it into device MediaStore (Pictures/Gallery) on Android 10+.
     */
    suspend fun exportEditedCopy(
        photo: PhotoItem,
        edits: PhotoEditState,
        maxDimension: Int = 1800,
        jpegQuality: Int = 90
    ): PhotoItem? = withContext(Dispatchers.IO) {
        runCatching {
            val safeMax = maxDimension.coerceIn(480, 2400)
            val safeQuality = jpegQuality.coerceIn(40, 95)
            val base = ImageEditRenderer.decodeSampledBitmap(context, photo.source, maxDimension = safeMax)
                ?: return@runCatching null
            val renderedRaw = ImageEditRenderer.renderEditedBitmap(base, edits)
            if (renderedRaw !== base) base.recycle()

            // Aspect-ratio-preserving downscale when target preset is smaller than decoded image
            val largestSide = maxOf(renderedRaw.width, renderedRaw.height)
            val rendered = if (largestSide > safeMax) {
                val scale = safeMax.toFloat() / largestSide.toFloat()
                val newW = (renderedRaw.width * scale).toInt().coerceAtLeast(1)
                val newH = (renderedRaw.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(renderedRaw, newW, newH, true)
                if (scaled !== renderedRaw) renderedRaw.recycle()
                scaled
            } else {
                renderedRaw
            }

            val fileName = "edit_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}.jpg"
            val destFile = File(photosDir, fileName)
            FileOutputStream(destFile).use { out ->
                rendered.compress(Bitmap.CompressFormat.JPEG, safeQuality, out)
            }

            // Best-effort zero-permission copy into public Pictures/Gallery on API 29+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Gallery")
                    }
                    val targetUri = context.contentResolver.insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        values
                    )
                    if (targetUri != null) {
                        context.contentResolver.openOutputStream(targetUri)?.use { os ->
                            rendered.compress(Bitmap.CompressFormat.JPEG, safeQuality, os)
                        }
                    }
                }
            }

            val width = rendered.width
            val height = rendered.height
            rendered.recycle()

            val now = System.currentTimeMillis()
            val kb = (destFile.length() / 1024L).coerceAtLeast(1L)
            PhotoItem(
                id = "edit_${UUID.randomUUID().toString().take(10)}",
                title = "${photo.title} (Edit)",
                dateLabel = "Today",
                timestampMillis = now,
                width = width,
                height = height,
                source = PhotoSource.LocalFile(destFile.absolutePath),
                albumId = photo.albumId,
                isFavorite = false,
                isPrivate = photo.isPrivate,
                isEditedCopy = true,
                sizeLabel = formatSizeKb(kb),
                edits = PhotoEditState()
            )
        }.getOrNull()
    }

    fun deleteLocalFileIfOwned(photo: PhotoItem) {
        val src = photo.source
        if (src is PhotoSource.LocalFile) {
            runCatching {
                val f = File(src.path)
                if (f.exists() && f.absolutePath.startsWith(photosDir.absolutePath)) {
                    f.delete()
                }
            }
        }
    }

    private fun loadIndexOrSeed(): Pair<List<PhotoItem>, List<AlbumItem>> {
        if (indexFile.exists()) {
            val parsed = runCatching {
                val root = JSONObject(indexFile.readText())
                val albumsJson = root.optJSONArray("albums") ?: JSONArray()
                val albums = buildList {
                    for (i in 0 until albumsJson.length()) {
                        add(albumsJson.getJSONObject(i).toAlbumItem())
                    }
                }
                val photosJson = root.optJSONArray("photos") ?: JSONArray()
                val photos = buildList {
                    for (i in 0 until photosJson.length()) {
                        val item = photosJson.getJSONObject(i).toPhotoItem()
                        when (item.source) {
                            is PhotoSource.BundledDrawable -> add(item)
                            is PhotoSource.LocalFile -> if (File(item.source.path).exists()) add(item)
                            is PhotoSource.MediaStoreUri -> add(item)
                        }
                    }
                }
                photos to albums
            }.getOrNull()
            if (parsed != null && parsed.second.isNotEmpty()) {
                return parsed
            }
        }

        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val seedAlbums = listOf(
            AlbumItem(id = "album_nature", name = "Coastal & Peaks", subtitle = "Open skies & quiet water"),
            AlbumItem(id = "album_morning", name = "Morning Light", subtitle = "Soft tones & petals"),
            AlbumItem(id = "album_studio", name = "Studio Desk", subtitle = "Calm creative rituals")
        )
        val seedPhotos = listOf(
            PhotoItem(
                id = "sample_coastal",
                title = "Dawn Cove",
                dateLabel = "Today",
                timestampMillis = now - 3_600_000L,
                width = 1600,
                height = 1200,
                source = PhotoSource.BundledDrawable("img_sample_coastal"),
                albumId = "album_nature",
                isFavorite = true,
                sizeLabel = "1.4 MB"
            ),
            PhotoItem(
                id = "sample_sakura",
                title = "Sakura Lane",
                dateLabel = "Today",
                timestampMillis = now - 7_200_000L,
                width = 1200,
                height = 1600,
                source = PhotoSource.BundledDrawable("img_sample_sakura"),
                albumId = "album_morning",
                isFavorite = true,
                sizeLabel = "1.8 MB"
            ),
            PhotoItem(
                id = "sample_mountain",
                title = "Alpine Mirror",
                dateLabel = "This week",
                timestampMillis = now - day * 2,
                width = 1600,
                height = 1200,
                source = PhotoSource.BundledDrawable("img_sample_mountain"),
                albumId = "album_nature",
                isFavorite = false,
                sizeLabel = "2.1 MB"
            ),
            PhotoItem(
                id = "sample_studio",
                title = "Tea & Sketchbook",
                dateLabel = "Earlier",
                timestampMillis = now - day * 6,
                width = 1200,
                height = 1600,
                source = PhotoSource.BundledDrawable("img_sample_studio"),
                albumId = "album_studio",
                isFavorite = false,
                sizeLabel = "1.3 MB"
            )
        )
        return seedPhotos to seedAlbums
    }

    private fun calculateSampleSize(w: Int, h: Int, maxDim: Int): Int {
        var sample = 1
        while ((w / sample) > maxDim || (h / sample) > maxDim) sample *= 2
        return sample
    }

    private fun formatSizeKb(kb: Long): String {
        return if (kb >= 1024L) {
            String.format(Locale.getDefault(), "%.1f MB", kb / 1024f)
        } else {
            "$kb KB"
        }
    }

    private fun AlbumItem.toJson() = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("subtitle", subtitle)
        put("isUserCreated", isUserCreated)
    }

    private fun JSONObject.toAlbumItem() = AlbumItem(
        id = getString("id"),
        name = getString("name"),
        subtitle = optString("subtitle", ""),
        isUserCreated = optBoolean("isUserCreated", false)
    )

    private fun PhotoItem.toJson() = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("dateLabel", dateLabel)
        put("timestampMillis", timestampMillis)
        put("width", width)
        put("height", height)
        put("albumId", albumId ?: JSONObject.NULL)
        put("isFavorite", isFavorite)
        put("isPrivate", isPrivate)
        put("isEditedCopy", isEditedCopy)
        put("sizeLabel", sizeLabel)
        put("mediaKind", mediaKind.name)
        put("durationMillis", durationMillis)
        when (val src = source) {
            is PhotoSource.BundledDrawable -> {
                put("sourceType", "drawable")
                put("sourceVal", src.drawableName)
            }
            is PhotoSource.LocalFile -> {
                put("sourceType", "file")
                put("sourceVal", src.path)
            }
            is PhotoSource.MediaStoreUri -> {
                put("sourceType", if (src.isVideo) "ms_video" else "ms_image")
                put("sourceVal", src.uriString)
            }
        }
        put("edits", edits.toJson())
    }

    private fun JSONObject.toPhotoItem(): PhotoItem {
        val src = when (optString("sourceType")) {
            "file" -> PhotoSource.LocalFile(getString("sourceVal"))
            "ms_image" -> PhotoSource.MediaStoreUri(getString("sourceVal"), isVideo = false)
            "ms_video" -> PhotoSource.MediaStoreUri(getString("sourceVal"), isVideo = true)
            else -> PhotoSource.BundledDrawable(getString("sourceVal"))
        }
        val kind = runCatching { MediaKind.valueOf(optString("mediaKind", MediaKind.IMAGE.name)) }
            .getOrDefault(MediaKind.IMAGE)
        val albumRaw = optString("albumId", "")
        return PhotoItem(
            id = getString("id"),
            title = optString("title", "Photo"),
            dateLabel = optString("dateLabel", "Earlier"),
            timestampMillis = optLong("timestampMillis", 0L),
            width = optInt("width", 1200),
            height = optInt("height", 1200),
            source = src,
            albumId = albumRaw.takeIf { it.isNotBlank() && it != "null" },
            isFavorite = optBoolean("isFavorite", false),
            isPrivate = optBoolean("isPrivate", false),
            isEditedCopy = optBoolean("isEditedCopy", false),
            sizeLabel = optString("sizeLabel", "—"),
            mediaKind = kind,
            durationMillis = optLong("durationMillis", 0L),
            edits = optJSONObject("edits")?.toEditState() ?: PhotoEditState()
        )
    }

    private fun PhotoEditState.toJson() = JSONObject().apply {
        put("rotation", rotationDegrees)
        put("flipH", flipHorizontal)
        put("flipV", flipVertical)
        put("crop", cropAspect.name)
        put("cropL", cropRect.left.toDouble())
        put("cropT", cropRect.top.toDouble())
        put("cropR", cropRect.right.toDouble())
        put("cropB", cropRect.bottom.toDouble())
        put("brightness", brightness.toDouble())
        put("contrast", contrast.toDouble())
        put("saturation", saturation.toDouble())
        put("warmth", warmth.toDouble())
        put("vignette", vignette.toDouble())
        put("filter", filter.name)
        put("strokes", JSONArray().apply {
            strokes.forEach { stroke ->
                put(JSONObject().apply {
                    put("color", stroke.colorArgb)
                    put("width", stroke.strokeWidthRatio.toDouble())
                    put("pts", JSONArray().apply {
                        stroke.points.forEach { pt ->
                            put(JSONArray().put(pt.x.toDouble()).put(pt.y.toDouble()))
                        }
                    })
                })
            }
        })
        put("texts", JSONArray().apply {
            textStamps.forEach { stamp ->
                put(JSONObject().apply {
                    put("id", stamp.id)
                    put("text", stamp.text)
                    put("x", stamp.x.toDouble())
                    put("y", stamp.y.toDouble())
                    put("color", stamp.colorArgb)
                    put("size", stamp.sizeRatio.toDouble())
                })
            }
        })
    }

    private fun JSONObject.toEditState(): PhotoEditState {
        val strokesArr = optJSONArray("strokes") ?: JSONArray()
        val strokes = buildList {
            for (i in 0 until strokesArr.length()) {
                val obj = strokesArr.getJSONObject(i)
                val ptsArr = obj.optJSONArray("pts") ?: JSONArray()
                val pts = buildList {
                    for (j in 0 until ptsArr.length()) {
                        val p = ptsArr.getJSONArray(j)
                        add(NormalizedPoint(p.getDouble(0).toFloat(), p.getDouble(1).toFloat()))
                    }
                }
                add(
                    DrawStroke(
                        points = pts,
                        colorArgb = obj.optLong("color", 0xFFFFFFFFL),
                        strokeWidthRatio = obj.optDouble("width", 0.01).toFloat()
                    )
                )
            }
        }
        val textsArr = optJSONArray("texts") ?: JSONArray()
        val texts = buildList {
            for (i in 0 until textsArr.length()) {
                val obj = textsArr.getJSONObject(i)
                add(
                    TextStamp(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        text = obj.optString("text", ""),
                        x = obj.optDouble("x", 0.5).toFloat(),
                        y = obj.optDouble("y", 0.5).toFloat(),
                        colorArgb = obj.optLong("color", 0xFFFFFFFFL),
                        sizeRatio = obj.optDouble("size", 0.065).toFloat()
                    )
                )
            }
        }
        val cropRect = CropRect(
            left = optDouble("cropL", 0.0).toFloat(),
            top = optDouble("cropT", 0.0).toFloat(),
            right = optDouble("cropR", 1.0).toFloat(),
            bottom = optDouble("cropB", 1.0).toFloat()
        ).clamped(minSize = 0.08f)
        return PhotoEditState(
            rotationDegrees = optInt("rotation", 0),
            flipHorizontal = optBoolean("flipH", false),
            flipVertical = optBoolean("flipV", false),
            cropAspect = runCatching { CropAspect.valueOf(optString("crop", "FREE")) }
                .getOrDefault(CropAspect.FREE),
            cropRect = cropRect,
            brightness = optDouble("brightness", 0.0).toFloat(),
            contrast = optDouble("contrast", 1.0).toFloat(),
            saturation = optDouble("saturation", 1.0).toFloat(),
            warmth = optDouble("warmth", 0.0).toFloat(),
            vignette = optDouble("vignette", 0.0).toFloat(),
            filter = runCatching { PhotoFilter.valueOf(optString("filter", "ORIGINAL")) }
                .getOrDefault(PhotoFilter.ORIGINAL),
            strokes = strokes,
            textStamps = texts
        )
    }

    private companion object {
        const val KEY_PRESET = "preset"
        const val KEY_PRIMARY_HUE = "primary_hue"
        const val KEY_ACCENT_HUE = "accent_hue"
        const val KEY_WASH_OPACITY = "wash_opacity"
        const val KEY_TRANSPARENCY_MODE = "transparency_mode"
        const val KEY_GRID_COLUMNS = "grid_columns"
        const val KEY_LOW_RAM_MODE = "low_ram_mode"
        const val KEY_VAULT_AUTO_LOCK = "vault_auto_lock"
        const val KEY_AUTO_SCAN_RESUME = "auto_scan_on_resume"
        const val KEY_LIVE_WATCHER = "live_camera_watcher"
        const val KEY_DEFAULT_EXPORT_PRESET = "default_export_preset"
        const val KEY_CACHE_SIZE_MB = "thumbnail_cache_size_mb"
        const val KEY_PROMPTED_MEDIA_PERM = "prompted_media_permission"
    }
}
