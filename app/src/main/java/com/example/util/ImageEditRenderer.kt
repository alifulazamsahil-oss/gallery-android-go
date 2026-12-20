package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import com.example.model.CropAspect
import com.example.model.PhotoEditState
import com.example.model.PhotoFilter
import com.example.model.PhotoSource
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Lightweight image color matrix & bitmap export renderer.
 * Preview uses hardware ColorMatrix (zero allocations on drag);
 * Export bakes crop, rotate, flip, color, vignette, strokes, and text into a fresh JPEG bitmap.
 */
object ImageEditRenderer {

    fun buildAndroidColorMatrix(edits: PhotoEditState): ColorMatrix {
        val result = ColorMatrix()

        // 1. Filter preset base matrix
        when (edits.filter) {
            PhotoFilter.ORIGINAL -> Unit
            PhotoFilter.MORNING -> {
                result.postConcat(ColorMatrix().apply { setSaturation(1.08f) })
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.02f, 0f, 0f, 0f, 6f,
                            0f, 1.04f, 0f, 0f, 8f,
                            0f, 0f, 1.09f, 0f, 14f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            PhotoFilter.SAKURA -> {
                result.postConcat(ColorMatrix().apply { setSaturation(0.95f) })
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.10f, 0f, 0f, 0f, 12f,
                            0f, 0.98f, 0f, 0f, 2f,
                            0f, 0f, 1.06f, 0f, 8f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            PhotoFilter.LAGOON -> {
                result.postConcat(ColorMatrix().apply { setSaturation(1.12f) })
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            0.94f, 0f, 0f, 0f, -4f,
                            0f, 1.06f, 0f, 0f, 6f,
                            0f, 0f, 1.12f, 0f, 12f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            PhotoFilter.VINTAGE -> {
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            0.393f, 0.769f, 0.189f, 0f, 0f,
                            0.349f, 0.686f, 0.168f, 0f, 0f,
                            0.272f, 0.534f, 0.131f, 0f, 0f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            0.92f, 0f, 0f, 0f, 14f,
                            0f, 0.90f, 0f, 0f, 10f,
                            0f, 0f, 0.86f, 0f, 4f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            PhotoFilter.CRISP -> {
                val c = 1.16f
                val t = (-0.5f * c + 0.5f) * 255f
                result.postConcat(ColorMatrix().apply { setSaturation(1.15f) })
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            c, 0f, 0f, 0f, t,
                            0f, c, 0f, 0f, t,
                            0f, 0f, c, 0f, t,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            PhotoFilter.INK_BW -> {
                result.postConcat(ColorMatrix().apply { setSaturation(0f) })
                val c = 1.18f
                val t = (-0.5f * c + 0.5f) * 255f
                result.postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            c, 0f, 0f, 0f, t,
                            0f, c, 0f, 0f, t,
                            0f, 0f, c, 0f, t,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        }

        // 2. Saturation
        if (edits.saturation != 1f) {
            result.postConcat(ColorMatrix().apply { setSaturation(edits.saturation.coerceIn(0f, 2f)) })
        }

        // 3. Contrast & Brightness
        val contrast = edits.contrast.coerceIn(0.5f, 1.6f)
        val brightnessOffset = edits.brightness.coerceIn(-1f, 1f) * 90f
        val contrastTranslate = (-0.5f * contrast + 0.5f) * 255f + brightnessOffset
        if (contrast != 1f || brightnessOffset != 0f) {
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, contrastTranslate,
                        0f, contrast, 0f, 0f, contrastTranslate,
                        0f, 0f, contrast, 0f, contrastTranslate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        // 4. Warmth (amber ↔ cool slate shift)
        if (edits.warmth != 0f) {
            val w = edits.warmth.coerceIn(-1f, 1f)
            val rShift = w * 28f
            val gShift = w * 6f
            val bShift = -w * 28f
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, rShift,
                        0f, 1f, 0f, 0f, gShift,
                        0f, 0f, 1f, 0f, bShift,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        return result
    }

    fun buildComposeColorMatrix(edits: PhotoEditState): ComposeColorMatrix {
        return ComposeColorMatrix(buildAndroidColorMatrix(edits).array)
    }

    /**
     * Decodes a source safely with a max dimension cap so Android Go devices never hit OOM.
     */
    fun decodeSampledBitmap(
        context: Context,
        source: PhotoSource,
        maxDimension: Int = 1600
    ): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            when (source) {
                is PhotoSource.BundledDrawable -> {
                    val resId = context.resources.getIdentifier(
                        source.drawableName, "drawable", context.packageName
                    )
                    if (resId == 0) return null
                    BitmapFactory.decodeResource(context.resources, resId, boundsOpts)
                    val sample = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimension)
                    val decodeOpts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
                }
                is PhotoSource.LocalFile -> {
                    BitmapFactory.decodeFile(source.path, boundsOpts)
                    val sample = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimension)
                    val decodeOpts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    BitmapFactory.decodeFile(source.path, decodeOpts)
                }
                is PhotoSource.MediaStoreUri -> {
                    val uri = android.net.Uri.parse(source.uriString)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, boundsOpts)
                    }
                    val sample = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimension)
                    val decodeOpts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOpts)
                    }
                }
            }
        }.getOrNull()
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while ((width / inSampleSize) > maxDim || (height / inSampleSize) > maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    /**
     * Renders non-destructive edit state into a brand-new ARGB_8888 Bitmap for export.
     */
    fun renderEditedBitmap(sourceBitmap: Bitmap, edits: PhotoEditState): Bitmap {
        // 1. Rotate & Flip
        val transformMatrix = Matrix().apply {
            val sx = if (edits.flipHorizontal) -1f else 1f
            val sy = if (edits.flipVertical) -1f else 1f
            postScale(sx, sy, sourceBitmap.width / 2f, sourceBitmap.height / 2f)
            if (edits.rotationDegrees != 0) {
                postRotate(edits.rotationDegrees.toFloat())
            }
        }
        val transformed = Bitmap.createBitmap(
            sourceBitmap, 0, 0, sourceBitmap.width, sourceBitmap.height, transformMatrix, true
        )

        // 2. Apply freehand CropRect first (with safe clamping), or fallback to aspect center-crop
        val cropped = if (!edits.cropRect.isFullFrame) {
            val safe = edits.cropRect.clamped(minSize = 0.08f)
            val x = (safe.left * transformed.width).roundToInt().coerceIn(0, (transformed.width - 1).coerceAtLeast(0))
            val y = (safe.top * transformed.height).roundToInt().coerceIn(0, (transformed.height - 1).coerceAtLeast(0))
            val w = (safe.width * transformed.width).roundToInt().coerceIn(1, (transformed.width - x).coerceAtLeast(1))
            val h = (safe.height * transformed.height).roundToInt().coerceIn(1, (transformed.height - y).coerceAtLeast(1))
            Bitmap.createBitmap(transformed, x, y, w, h)
        } else {
            cropToAspect(transformed, edits.cropAspect)
        }
        if (cropped !== transformed && transformed !== sourceBitmap) {
            transformed.recycle()
        }

        // 3. Apply color matrix into mutable canvas bitmap
        val out = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(edits))
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)
        if (cropped !== sourceBitmap && cropped !== out) {
            cropped.recycle()
        }

        // 4. Radial Vignette
        if (edits.vignette > 0.01f) {
            val cx = out.width / 2f
            val cy = out.height / 2f
            val radius = maxOf(out.width, out.height) * 0.72f
            val alpha = (edits.vignette.coerceIn(0f, 1f) * 185).roundToInt()
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(0x00000000, (alpha shl 24)),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), vignettePaint)
        }

        // 5. Freehand draw strokes (normalized 0..1 coordinates)
        val minSide = min(out.width, out.height).toFloat()
        edits.strokes.forEach { stroke ->
            if (stroke.points.size >= 2) {
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = stroke.colorArgb.toInt()
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = (stroke.strokeWidthRatio * minSide).coerceAtLeast(3f)
                }
                val path = Path().apply {
                    val first = stroke.points.first()
                    moveTo(first.x * out.width, first.y * out.height)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        lineTo(pt.x * out.width, pt.y * out.height)
                    }
                }
                canvas.drawPath(path, strokePaint)
            }
        }

        // 6. Text stamps
        edits.textStamps.forEach { stamp ->
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stamp.colorArgb.toInt()
                textSize = (stamp.sizeRatio * minSide).coerceAtLeast(18f)
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setShadowLayer(textPaintShadowRadius(minSide), 0f, 2f, 0x66000000)
            }
            val yOffset = (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(
                stamp.text,
                stamp.x * out.width,
                stamp.y * out.height - yOffset,
                textPaint
            )
        }

        return out
    }

    private fun textPaintShadowRadius(minSide: Float): Float = (minSide * 0.012f).coerceIn(3f, 14f)

    private fun cropToAspect(bitmap: Bitmap, aspect: CropAspect): Bitmap {
        val targetRatio = aspect.ratio ?: return bitmap
        val w = bitmap.width
        val h = bitmap.height
        val currentRatio = w.toFloat() / h.toFloat()
        return if (currentRatio > targetRatio) {
            val newW = (h * targetRatio).roundToInt().coerceIn(1, w)
            val x = (w - newW) / 2
            Bitmap.createBitmap(bitmap, x, 0, newW, h)
        } else {
            val newH = (w / targetRatio).roundToInt().coerceIn(1, h)
            val y = (h - newH) / 2
            Bitmap.createBitmap(bitmap, 0, y, w, newH)
        }
    }
}
