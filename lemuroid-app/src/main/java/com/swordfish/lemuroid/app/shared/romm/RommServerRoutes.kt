package com.swordfish.lemuroid.app.shared.romm

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * One RomM server can be reachable at more than one address, for example a
 * home-network address and a remote one. The first address stays the
 * server's identity: sync history, device ID and catalogue are keyed to it,
 * so switching address never looks like a different server. Requests are
 * built against that address and moved to whichever address answers.
 *
 * Only a failure to connect moves a request to the next address. Nothing has
 * reached the server then, so retrying an upload cannot send it twice.
 */
internal object RommServerRoutes {
    const val MAX_EXTRA_ADDRESSES = 3
    private const val SWITCH_CONNECT_TIMEOUT_SECONDS = 5

    private class Routes(val primary: String, val extras: List<String>)

    @Volatile
    private var routes: Routes? = null

    @Volatile
    private var preferred: String? = null

    /** [primary] and [extras] must already be validated RomM base URLs. */
    fun configure(
        primary: String?,
        extras: List<String>,
    ) {
        if (primary == null) {
            routes = null
            preferred = null
            return
        }
        val clean = cleanExtras(primary, extras)
        val current = routes
        if (current != null && current.primary == primary && current.extras == clean) return
        routes = Routes(primary, clean)
        val last = preferred
        if (last != null && last != primary && last !in clean) preferred = null
    }

    /** The address that answered last, or the first address if none has yet. */
    fun activeAddress(): String? = preferred ?: routes?.primary

    fun cleanExtras(
        primary: String,
        extras: List<String>,
    ): List<String> = extras.filter { it != primary }.distinct().take(MAX_EXTRA_ADDRESSES)

    /** The address that answered last goes first, then the rest in the order given. */
    fun order(
        primary: String,
        extras: List<String>,
        preferred: String?,
    ): List<String> = (listOfNotNull(preferred) + primary + extras).distinct()

    fun rewrite(
        url: String,
        fromBase: String,
        toBase: String,
    ): String? = if (url.startsWith(fromBase)) toBase + url.removePrefix(fromBase) else null

    /** True only when the request never reached a server. */
    fun isConnectFailure(error: IOException): Boolean =
        error is ConnectException ||
            error is NoRouteToHostException ||
            error is UnknownHostException ||
            (error is SocketTimeoutException && error.message.orEmpty().contains("connect", ignoreCase = true))

    val interceptor =
        Interceptor { chain ->
            val current = routes
            val original = chain.request()
            if (current == null || current.extras.isEmpty()) return@Interceptor chain.proceed(original)
            val url = original.url.toString()
            val base =
                (listOf(current.primary) + current.extras).firstOrNull { url.startsWith(it) }
                    ?: return@Interceptor chain.proceed(original)
            var lastError: IOException? = null
            for (candidate in order(current.primary, current.extras, preferred)) {
                val target = rewrite(url, base, candidate)?.toHttpUrlOrNull() ?: continue
                val response: Response =
                    try {
                        chain.withConnectTimeout(SWITCH_CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                            .proceed(original.newBuilder().url(target).build())
                    } catch (e: IOException) {
                        if (!isConnectFailure(e)) throw e
                        lastError = e
                        continue
                    }
                preferred = candidate
                return@Interceptor response
            }
            throw lastError ?: IOException("RomM is not reachable at any saved address")
        }
}
