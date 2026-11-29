package com.swordfish.lemuroid.app.shared.achievements

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RetroAchievementsLibraryProgressTest {
    @Test
    fun emptySessionDoesNotPublishInventedProgress() {
        assertNull(RetroAchievementsLibraryProgress.from(emptyList()))
    }

    @Test
    fun countsOnlyUnlockedRows() {
        val first = VerifiedAchievement(1, "First", "", 5, true)
        val second = first.copy(id = 2, unlocked = false, progressPercent = 90)
        assertEquals(
            RetroAchievementsLibraryProgress(1, 2),
            RetroAchievementsLibraryProgress.from(listOf(first, second)),
        )
    }
}
