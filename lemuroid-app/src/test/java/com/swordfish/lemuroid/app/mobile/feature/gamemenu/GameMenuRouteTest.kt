package com.swordfish.lemuroid.app.mobile.feature.gamemenu

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameMenuRouteTest {
    @Test
    fun settingsOffersDirectResumeWhileHomeHasItsOwnButton() {
        assertTrue(GameMenuRoute.OPTIONS.showsResumeFooter())
        assertTrue(GameMenuRoute.ACHIEVEMENTS.showsResumeFooter())
        assertTrue(GameMenuRoute.CHEATS.showsResumeFooter())
        assertFalse(GameMenuRoute.HOME.showsResumeFooter())
    }
}
