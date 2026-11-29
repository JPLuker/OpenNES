package com.swordfish.lemuroid.app.shared.achievements

import android.content.Context
import com.swordfish.lemuroid.common.kotlin.readTextAtomic
import com.swordfish.lemuroid.common.kotlin.writeTextAtomic
import java.io.File
import java.util.Locale

internal data class RetroAchievementsLibraryProgress(val earned: Int, val total: Int) {
    fun store(
        context: Context,
        username: String,
        md5: String,
    ) {
        file(context, username, md5).writeTextAtomic("$earned/$total")
    }

    companion object {
        fun from(rows: List<VerifiedAchievement>): RetroAchievementsLibraryProgress? =
            rows.takeIf { it.isNotEmpty() }?.let { list ->
                RetroAchievementsLibraryProgress(list.count { it.unlocked }, list.size)
            }

        fun read(
            context: Context,
            username: String,
            md5: String,
        ): RetroAchievementsLibraryProgress? =
            runCatching {
                val parts = file(context, username, md5).readTextAtomic().split('/')
                val earned = parts[0].toInt()
                val total = parts[1].toInt()
                require(parts.size == 2 && total > 0 && earned in 0..total)
                RetroAchievementsLibraryProgress(earned, total)
            }.getOrNull()

        private fun file(
            context: Context,
            username: String,
            md5: String,
        ): File {
            require(RetroAchievementsNativeAccountStore.validUsername(username) && md5.matches(Regex("[0-9a-f]{32}")))
            return File(context.cacheDir, "ra-progress-${username.lowercase(Locale.ROOT)}-$md5")
        }
    }
}
