package com.swordfish.touchinput.radial.settings

import androidx.compose.ui.geometry.Rect
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class GameplayScreenPlacementTest {
    private val area = Rect(100f, 20f, 500f, 320f)

    @Test
    fun oldOrientationLayoutsKeepTheirControllerGeometryAndOriginalViewport() {
        val old = """{"faceLayoutVersion":2,"leftScale":0.9,"aButton":{"dragX":70},"rewindButton":{"dragY":12}}"""
        val portrait = Json.decodeFromString(TouchControllerSettingsManager.Settings.serializer(), old)
        val landscape = portrait.copy(screen = GameplayScreenPlacement(0.5f, 0.25f, -0.25f))
        val serializer = TouchControllerSettingsManager.Settings.serializer()
        assertEquals(landscape, Json.decodeFromString(serializer, Json.encodeToString(serializer, landscape)))
        assertEquals(area, portrait.screen.applyTo(area))
        assertEquals(Rect(300f, 20f, 500f, 170f), landscape.screen.applyTo(area))
        assertEquals(portrait, landscape.copy(screen = GameplayScreenPlacement()))
        assertEquals(70f, landscape.aButton.dragX, 0f)
        assertEquals(12f, landscape.rewindButton.dragY, 0f)
    }

    @Test
    fun zoomAndPanClampIndependentlyAndPreserveAspectRatio() {
        val result = GameplayScreenPlacement(3f, -1f, 1f).applyTo(area)
        assertEquals(Rect(-100f, 20f, 500f, 470f), result)
        assertEquals(area.width / area.height, result.width / result.height, 0.0001f)
    }
}
