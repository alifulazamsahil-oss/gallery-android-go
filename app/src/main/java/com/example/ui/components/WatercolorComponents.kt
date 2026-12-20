package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.PhotoEditState
import com.example.model.PhotoItem
import com.example.model.PhotoSource
import com.example.ui.theme.WatercolorTheme
import com.example.util.ImageEditRenderer
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LocalLowRamMode = staticCompositionLocalOf { false }

/**
 * Crisp inline vector "Watercolor Aperture" logo.
 * Adapts smoothly to both Light Transparency and Deep Transparency modes for high contrast.
 */
@Composable
fun WatercolorApertureLogo(
    modifier: Modifier = Modifier,
    rotationDegrees: Float = 0f,
    apertureScale: Float = 1f,
    contentDescriptionText: String? = "Gallery Watercolor Aperture logo"
) {
    val tokens = WatercolorTheme.tokens
    val primaryHue = tokens.config.primaryHue
    val accentHue = tokens.config.accentHue
    val isDeep = tokens.isDeepMode

    val bladeColors = remember(primaryHue, accentHue, isDeep) {
        val lit = if (isDeep) 0.66f else 0.58f
        val alpha = if (isDeep) 0.80f else 0.72f
        listOf(
            Color.hsl(((primaryHue + 0f) % 360f + 360f) % 360f, 0.66f, lit, alpha = alpha),
            Color.hsl(((primaryHue + 40f) % 360f + 360f) % 360f, 0.60f, lit + 0.04f, alpha = alpha - 0.04f),
            Color.hsl(((accentHue + 0f) % 360f + 360f) % 360f, 0.64f, lit + 0.06f, alpha = alpha),
            Color.hsl(((accentHue + 45f) % 360f + 360f) % 360f, 0.52f, lit + 0.05f, alpha = alpha - 0.06f),
            Color.hsl(((primaryHue - 42f) % 360f + 360f) % 360f, 0.56f, lit, alpha = alpha - 0.04f),
            Color.hsl(((primaryHue + 18f) % 360f + 360f) % 360f, 0.62f, lit - 0.04f, alpha = alpha)
        )
    }

    val semanticsModifier = if (contentDescriptionText != null) {
        modifier.semantics { contentDescription = contentDescriptionText }
    } else {
        modifier
    }

    Canvas(modifier = semanticsModifier) {
        val diameter = size.minDimension
        val radius = diameter / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Subtle atmospheric halo behind blades
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    if (isDeep) tokens.primaryColor.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.88f),
                    tokens.primaryWash.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        val bladeCount = 6
        val outerR = radius * 0.86f
        val innerR = (radius * 0.34f * apertureScale).coerceIn(radius * 0.20f, radius * 0.48f)

        rotate(degrees = rotationDegrees, pivot = center) {
            for (i in 0 until bladeCount) {
                val baseAngle = (i * 60.0) * (PI / 180.0)
                val nextAngle = ((i * 60.0) + 74.0) * (PI / 180.0)
                val midAngle = ((i * 60.0) + 28.0) * (PI / 180.0)
                val tipAngle = ((i * 60.0) + 52.0) * (PI / 180.0)

                val p0 = Offset(
                    center.x + (innerR * cos(baseAngle)).toFloat(),
                    center.y + (innerR * sin(baseAngle)).toFloat()
                )
                val pOuterCtrl = Offset(
                    center.x + (outerR * 1.06f * cos(midAngle)).toFloat(),
                    center.y + (outerR * 1.06f * sin(midAngle)).toFloat()
                )
                val pTip = Offset(
                    center.x + (outerR * cos(nextAngle)).toFloat(),
                    center.y + (outerR * sin(nextAngle)).toFloat()
                )
                val pInnerCtrl = Offset(
                    center.x + (innerR * 1.38f * cos(tipAngle)).toFloat(),
                    center.y + (innerR * 1.38f * sin(tipAngle)).toFloat()
                )

                val bladePath = Path().apply {
                    moveTo(p0.x, p0.y)
                    quadraticTo(pOuterCtrl.x, pOuterCtrl.y, pTip.x, pTip.y)
                    quadraticTo(pInnerCtrl.x, pInnerCtrl.y, p0.x, p0.y)
                    close()
                }

                val tint = bladeColors[i % bladeColors.size]
                drawPath(
                    path = bladePath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            tint.copy(alpha = 0.90f),
                            tint.copy(alpha = 0.36f)
                        ),
                        start = p0,
                        end = pTip
                    )
                )
                drawPath(
                    path = bladePath,
                    color = tint.copy(alpha = 0.50f),
                    style = Stroke(width = (diameter * 0.018f).coerceAtLeast(1f))
                )
            }
        }

        // Translucent frosted glass lens rim ring
        val rimRadius = radius * 0.57f
        val rimHighlight = if (isDeep) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.78f)
        val rimInk = if (isDeep) Color.White.copy(alpha = 0.25f) else tokens.primaryDeep.copy(alpha = 0.24f)
        drawCircle(
            color = rimHighlight,
            radius = rimRadius,
            center = center,
            style = Stroke(width = (diameter * 0.048f).coerceAtLeast(1.5f))
        )
        drawCircle(
            color = rimInk,
            radius = rimRadius + (diameter * 0.025f),
            center = center,
            style = Stroke(width = (diameter * 0.014f).coerceAtLeast(0.8f))
        )
        drawCircle(
            color = rimInk.copy(alpha = 0.16f),
            radius = rimRadius - (diameter * 0.025f),
            center = center,
            style = Stroke(width = (diameter * 0.012f).coerceAtLeast(0.7f))
        )
        // Clean luminous aperture center
        drawCircle(
            color = if (isDeep) tokens.paperBase.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.92f),
            radius = (innerR * 0.92f).coerceAtLeast(1f),
            center = center
        )
        drawCircle(
            color = rimInk.copy(alpha = 0.30f),
            radius = (innerR * 0.92f).coerceAtLeast(1f),
            center = center,
            style = Stroke(width = (diameter * 0.014f).coerceAtLeast(0.8f))
        )
    }
}

/**
 * Lightweight layered radial watercolor wash background (Android Go friendly — zero heavy GPU blur).
 * Smoothly switches between luminous Light Transparency and jewel-toned Deep Transparency.
 */
@Composable
fun WatercolorWashBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = WatercolorTheme.tokens
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.paperBase)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val maxSide = maxOf(w, h)

            // Top-left primary pigment wash
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.primaryWash, Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.07f),
                    radius = maxSide * 0.58f
                ),
                radius = maxSide * 0.58f,
                center = Offset(w * 0.14f, h * 0.07f)
            )
            // Upper-right accent bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.accentWash, Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.18f),
                    radius = maxSide * 0.50f
                ),
                radius = maxSide * 0.50f,
                center = Offset(w * 0.88f, h * 0.18f)
            )
            // Soft mid-left tertiary wash
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.tertiaryWash, Color.Transparent),
                    center = Offset(w * 0.06f, h * 0.66f),
                    radius = maxSide * 0.54f
                ),
                radius = maxSide * 0.54f,
                center = Offset(w * 0.06f, h * 0.66f)
            )
            // Bottom-right counter-wash
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.primaryWash.copy(alpha = tokens.primaryWash.alpha * 0.78f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.92f),
                    radius = maxSide * 0.48f
                ),
                radius = maxSide * 0.48f,
                center = Offset(w * 0.88f, h * 0.92f)
            )
        }
        content()
    }
}

/**
 * Modern frosted watercolor card with subtle specular top-edge highlight and crisp border.
 * Adapts automatically between Light Transparency and Deep Transparency modes.
 */
@Composable
fun WatercolorGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    strong: Boolean = false,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = WatercolorTheme.tokens
    val fill = if (strong) tokens.glassSurfaceStrong else tokens.glassSurface
    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .border(
                border = BorderStroke(
                    width = borderWidth,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            tokens.glassStroke,
                            tokens.hairlineStroke
                        )
                    )
                ),
                shape = shape
            ),
        content = content
    )
}

private val drawableResCache = java.util.concurrent.ConcurrentHashMap<String, Int>()

/**
 * Thumbnail-first Coil image loader respecting Low-RAM Mode for Android Go devices.
 * Uses RGB_565, INEXACT downsampling, cached resource lookups, and stable cache keys
 * so grid flings stay allocation-free and silky smooth.
 */
@Composable
fun GalleryPhotoImage(
    photo: PhotoItem,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    thumbnailMaxPx: Int = 360,
    editsOverride: PhotoEditState? = null
) {
    val context = LocalContext.current
    val lowRam = LocalLowRamMode.current
    val edits = editsOverride ?: photo.edits
    val isGridThumb = thumbnailMaxPx <= 500
    val effectiveMaxPx = when {
        lowRam && isGridThumb -> 220
        else -> thumbnailMaxPx
    }

    val modelData: Any? = remember(photo.source) {
        when (val src = photo.source) {
            is PhotoSource.BundledDrawable -> {
                val cached = drawableResCache.getOrPut(src.drawableName) {
                    context.resources.getIdentifier(
                        src.drawableName,
                        "drawable",
                        context.packageName
                    )
                }
                if (cached != 0) cached else null
            }
            is PhotoSource.LocalFile -> File(src.path)
            is PhotoSource.MediaStoreUri -> android.net.Uri.parse(src.uriString)
        }
    }

    val hasColorEdits = edits.brightness != 0f ||
        edits.contrast != 1f ||
        edits.saturation != 1f ||
        edits.warmth != 0f ||
        edits.filter != com.example.model.PhotoFilter.ORIGINAL

    val colorFilter: ColorFilter? = remember(
        hasColorEdits,
        edits.brightness,
        edits.contrast,
        edits.saturation,
        edits.warmth,
        edits.filter
    ) {
        if (!hasColorEdits) null
        else ColorFilter.colorMatrix(ImageEditRenderer.buildComposeColorMatrix(edits))
    }

    val cacheKey = remember(photo.id, effectiveMaxPx) {
        "${photo.id}_$effectiveMaxPx"
    }

    val request = remember(modelData, effectiveMaxPx, lowRam, isGridThumb, cacheKey) {
        ImageRequest.Builder(context)
            .data(modelData)
            .size(effectiveMaxPx)
            .precision(coil.size.Precision.INEXACT)
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .crossfade(if (lowRam || isGridThumb) 0 else 120)
            .allowRgb565(isGridThumb || lowRam)
            .allowHardware(true)
            .build()
    }

    val hasTransformEdits = edits.rotationDegrees != 0 || edits.flipHorizontal || edits.flipVertical
    val imageModifier = if (hasTransformEdits) {
        modifier.graphicsLayer {
            rotationZ = edits.rotationDegrees.toFloat()
            scaleX = if (edits.flipHorizontal) -1f else 1f
            scaleY = if (edits.flipVertical) -1f else 1f
        }
    } else {
        modifier
    }

    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        colorFilter = colorFilter,
        modifier = imageModifier
    )
}
