package com.swordfish.lemuroid.app.shared.covers

import com.swordfish.lemuroid.lib.library.db.entity.Game

/**
 * Shared image candidates for the game shelf and Android launcher shortcuts.
 * The No-Intro filename fallback must match what the visible game shelf uses.
 */
object NesBoxArtUrls {
    fun romFilenameFallback(game: Game): String? {
        if (game.systemId != "nes" || !game.customCoverUri.isNullOrBlank()) return null

        val fileTitle =
            game.fileName.substringAfterLast('/')
                .replace(Regex("""\.(?:nes|zip|7z)$""", RegexOption.IGNORE_CASE), "")
        val region = Regex("""\((?:USA|Europe|Japan|World)(?:[,)]|\s)""", RegexOption.IGNORE_CASE)
        // No region in the file name: try the catalogue's US name for the title.
        val stem =
            if (region.containsMatchIn(fileTitle)) {
                fileTitle
            } else {
                NesBoxArtNameGuess.usaStem(game.displayName()) ?: return null
            }

        return "https://thumbnails.libretro.com/" +
            "Nintendo%20-%20Nintendo%20Entertainment%20System/Named_Boxarts/" +
            encode(stem) + ".png"
    }

    /** Same result as android.net.Uri.encode, without needing Android (unit tests). */
    private fun encode(text: String): String =
        java.net.URLEncoder.encode(text, "UTF-8")
            .replace("+", "%20")
            .replace("%21", "!")
            .replace("%27", "'")
            .replace("%28", "(")
            .replace("%29", ")")
            .replace("%7E", "~")

    private const val BOXARTS =
        "https://thumbnails.libretro.com/Nintendo%20-%20Nintendo%20Entertainment%20System/Named_Boxarts/"

    /**
     * Every cover address worth trying for a game with no working cover:
     * what the library shows now, the file-name match, then the catalogue's
     * regional names for the title. Empty for custom covers.
     */
    private const val CATALOGUE =
        "https://raw.githubusercontent.com/libretro-thumbnails/Nintendo_-_Nintendo_Entertainment_System/" +
            "29607117d7dd3a0d42273dc5599ad5982cf5eb91/Named_Boxarts/"

    private fun titleKey(title: String): String =
        title.lowercase().removePrefix("2-in-1 ").replace(" + ", " & ").trim()

    private val catalogue by lazy {
        NesBoxArtUrls::class.java.getResourceAsStream("/opennes-nes-boxart.txt")?.bufferedReader()?.useLines { lines ->
            lines.associateBy { titleKey(it.substringBeforeLast(" (")) }
        }.orEmpty()
    }

    fun searchCandidates(game: Game): List<String> {
        if (game.systemId != "nes" || !game.customCoverUri.isNullOrBlank()) return emptyList()
        val title = NesBoxArtNameGuess.usaStem(game.displayName())?.removeSuffix(" (USA)")
        val mirror = title?.let { catalogue[titleKey(it)] }?.let { CATALOGUE + encode(it) + ".png" }
        return (
            listOfNotNull(game.displayCoverUrl(), mirror) + remoteCandidates(game) +
                NesBoxArtNameGuess.stems(game.displayName()).map { BOXARTS + encode(it) + ".png" }
        ).distinct()
    }

    fun remoteCandidates(game: Game): List<String> {
        // A custom cover is authoritative. Do not fetch unrelated catalogue
        // artwork in the background when the player has supplied their own.
        if (game.systemId != "nes" || !game.customCoverUri.isNullOrBlank()) return emptyList()
        return listOfNotNull(
            game.coverFrontUrl?.replace(
                "http://thumbnails.libretro.com/",
                "https://thumbnails.libretro.com/",
            ),
            romFilenameFallback(game),
        ).distinct()
    }
}
