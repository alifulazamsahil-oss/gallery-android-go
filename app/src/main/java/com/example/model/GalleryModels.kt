package com.example.model

import androidx.compose.runtime.Immutable

enum class GalleryTab(val label: String) {
    PHOTOS("Photos"),
    ALBUMS("Albums"),
    COLLECTIONS("Collections")
}

enum class WatercolorPreset(
    val displayName: String,
    val subtitle: String,
    val primaryHue: Float,
    val accentHue: Float,
    val washOpacity: Float,
    val isDark: Boolean = false
) {
    MORNING_WASH(
        displayName = "Morning Wash",
        subtitle = "Soft cerulean & warm mist",
        primaryHue = 208f,
        accentHue = 342f,
        washOpacity = 0.22f
    ),
    SAKURA_MIST(
        displayName = "Sakura Mist",
        subtitle = "Blush petal & pale sage",
        primaryHue = 340f,
        accentHue = 148f,
        washOpacity = 0.24f
    ),
    LAGOON_GLASS(
        displayName = "Lagoon Glass",
        subtitle = "Seafoam teal & apricot",
        primaryHue = 178f,
        accentHue = 28f,
        washOpacity = 0.22f
    ),
    PAPER_INK(
        displayName = "Paper Ink",
        subtitle = "Warm sumi & muted slate",
        primaryHue = 220f,
        accentHue = 32f,
        washOpacity = 0.14f
    )
}

enum class TransparencyMode(val displayName: String, val subtitle: String) {
    LIGHT(
        displayName = "Light Transparency",
        subtitle = "Airy translucent watercolor wash"
    ),
    DEEP(
        displayName = "Deep Transparency",
        subtitle = "Rich frosted depth with crisp light ink"
    )
}

@Immutable
data class WatercolorThemeConfig(
    val preset: WatercolorPreset = WatercolorPreset.MORNING_WASH,
    val primaryHue: Float = preset.primaryHue,
    val accentHue: Float = preset.accentHue,
    val washOpacity: Float = preset.washOpacity,
    val transparencyMode: TransparencyMode = TransparencyMode.LIGHT
)

enum class PhotoFilter(val displayName: String) {
    ORIGINAL("Original"),
    MORNING("Morning"),
    SAKURA("Sakura"),
    LAGOON("Lagoon"),
    VINTAGE("Vintage"),
    CRISP("Crisp"),
    INK_BW("Ink B&W")
}

enum class CropAspect(val displayName: String, val ratio: Float?) {
    FREE("Free", null),
    SQUARE("1:1", 1f),
    FOUR_THREE("4:3", 4f / 3f),
    THREE_FOUR("3:4", 3f / 4f),
    SIXTEEN_NINE("16:9", 16f / 9f)
}

@Immutable
data class NormalizedPoint(
    val x: Float,
    val y: Float
)

@Immutable
data class DrawStroke(
    val points: List<NormalizedPoint>,
    val colorArgb: Long,
    val strokeWidthRatio: Float = 0.01f
)

@Immutable
data class TextStamp(
    val id: String,
    val text: String,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val colorArgb: Long = 0xFFFFFFFFL,
    val sizeRatio: Float = 0.065f
)

@Immutable
data class PhotoEditState(
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropAspect: CropAspect = CropAspect.FREE,
    val brightness: Float = 0f,     // -1f..1f
    val contrast: Float = 1f,       // 0.5f..1.6f
    val saturation: Float = 1f,     // 0f..2f
    val warmth: Float = 0f,         // -1f..1f
    val vignette: Float = 0f,       // 0f..1f
    val filter: PhotoFilter = PhotoFilter.ORIGINAL,
    val strokes: List<DrawStroke> = emptyList(),
    val textStamps: List<TextStamp> = emptyList()
) {
    val hasEdits: Boolean
        get() = rotationDegrees != 0 ||
            flipHorizontal ||
            flipVertical ||
            cropAspect != CropAspect.FREE ||
            brightness != 0f ||
            contrast != 1f ||
            saturation != 1f ||
            warmth != 0f ||
            vignette != 0f ||
            filter != PhotoFilter.ORIGINAL ||
            strokes.isNotEmpty() ||
            textStamps.isNotEmpty()
}

sealed interface PhotoSource {
    data class BundledDrawable(val drawableName: String) : PhotoSource
    data class LocalFile(val path: String) : PhotoSource
}

@Immutable
data class PhotoItem(
    val id: String,
    val title: String,
    val dateLabel: String,
    val timestampMillis: Long,
    val width: Int,
    val height: Int,
    val source: PhotoSource,
    val albumId: String? = null,
    val isFavorite: Boolean = false,
    val isPrivate: Boolean = false,
    val isEditedCopy: Boolean = false,
    val sizeLabel: String = "—",
    val edits: PhotoEditState = PhotoEditState()
)

@Immutable
data class AlbumItem(
    val id: String,
    val name: String,
    val subtitle: String = "",
    val isUserCreated: Boolean = false
)

enum class CollectionFilter(val title: String, val subtitle: String) {
    FAVORITES("Favorites", "Hearted memories"),
    EDITED("Edited Copies", "Exported creations"),
    RECENT("Recent", "Latest additions"),
    ALL_PUBLIC("All Photos", "Your full timeline")
}

sealed interface OverlayDestination {
    data object None : OverlayDestination
    data object PrivateFolder : OverlayDestination
    data class AlbumDetail(val albumId: String) : OverlayDestination
    data class CollectionDetail(val filter: CollectionFilter) : OverlayDestination
    data class Viewer(val photoId: String, val fromPrivate: Boolean = false) : OverlayDestination
    data class Editor(val photoId: String, val fromPrivate: Boolean = false) : OverlayDestination
}
