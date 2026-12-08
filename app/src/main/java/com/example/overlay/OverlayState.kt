package com.example.overlay

import android.graphics.Bitmap
import android.graphics.drawable.Drawable

enum class RadialSector {
    SCREENSHOT,
    SELECTIVE,
    CONTROLS,
    APPS,
    CLOSE,
}

data class LaunchableApp(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
)

sealed interface OverlayState {
    data object Hidden : OverlayState

    data class RadialMenu(
        val anchorX: Float,
        val anchorY: Float,
        val hoveredSector: RadialSector? = null,
    ) : OverlayState

    data class SelectiveCrop(
        val screenshotBitmap: Bitmap,
    ) : OverlayState

    data class QuickControls(
        val anchorX: Float,
        val anchorY: Float,
        val brightness: Int,
        val maxBrightness: Int = 255,
        val canWriteBrightness: Boolean,
        val mediaVolume: Int,
        val maxMediaVolume: Int,
        val isMuted: Boolean,
    ) : OverlayState

    data class FavoriteAppsPicker(
        val anchorX: Float,
        val anchorY: Float,
        val apps: List<LaunchableApp>,
        val launchInSplitScreen: Boolean,
    ) : OverlayState
}
