package com.swordfish.lemuroid.app.shared.romm

// The real RommApiClient needs Android and OkHttp. The pure sync code only
// reads these constants and the URL form from it, so the contract test supplies them here.
// run.sh checks that they still match RommApiClient.kt.
internal class RommApiClient {
    companion object {
        const val MAX_SYNC_SAVE_BYTES = 4 * 1024 * 1024
        const val SYNC_SLOT = "autosave"
        const val SYNC_EMULATOR = "fceumm"

        // The app's version also enforces HTTPS or a private LAN address via
        // OkHttp. The test server is on localhost, so only the trailing-slash
        // form that feeds the server fingerprint is kept here.
        fun validatedServerUrl(raw: String): String = raw.trim().trimEnd('/') + "/"
    }
}
