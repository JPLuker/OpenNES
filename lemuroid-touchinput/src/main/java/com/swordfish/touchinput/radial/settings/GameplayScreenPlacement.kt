package com.swordfish.touchinput.radial.settings

import androidx.compose.ui.geometry.Rect
import kotlinx.serialization.Serializable

/** Proportional offsets within this orientation's normal game area. */
@Serializable
data class GameplayScreenPlacement(
    val scale: Float = 1f,
    val horizontal: Float = 0f,
    val vertical: Float = 0f,
) {
    fun applyTo(area: Rect): Rect {
        val factor = scale.coerceIn(SCALE_RANGE)
        val dx = area.width * horizontal.coerceIn(OFFSET_RANGE)
        val dy = area.height * vertical.coerceIn(OFFSET_RANGE)
        val insetX = area.width * (1f - factor) / 2f
        val insetY = area.height * (1f - factor) / 2f
        return Rect(
            area.left + dx + insetX,
            area.top + dy + insetY,
            area.right + dx - insetX,
            area.bottom + dy - insetY,
        )
    }

    companion object {
        val SCALE_RANGE = 0.5f..1.5f
        val OFFSET_RANGE = -0.25f..0.25f
    }
}
