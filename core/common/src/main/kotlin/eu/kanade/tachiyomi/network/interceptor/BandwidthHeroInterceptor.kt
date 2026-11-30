package eu.kanade.tachiyomi.network.interceptor

import eu.kanade.tachiyomi.network.NetworkPreferences
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Rewrites image requests through the user's Bandwidth Hero proxy, so manga
 * pages and covers are downloaded compressed instead of at full size.
 *
 * Bandwidth Hero is not a standard HTTP proxy: the original image URL is
 * sent as a query parameter and the proxy returns the compressed image.
 * Only URLs that look like images are rewritten, everything else passes
 * through untouched, and a failed proxy response falls back to the
 * original URL instead of failing the page.
 *
 * The proxy URL, quality and black-and-white setting come from the
 * "Compression settings" screen (NetworkPreferences), so they can be
 * changed without rebuilding the app. They are read on every request,
 * so a change applies immediately.
 */
class BandwidthHeroInterceptor(
    private val preferences: NetworkPreferences,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url

        if (!preferences.bandwidthHeroEnabled.get() || !shouldRewrite(url)) {
            return chain.proceed(request)
        }

        val proxyBase = proxyBaseUrl() ?: return chain.proceed(request)
        val proxyUrl = proxyBase.newBuilder()
            .addQueryParameter("url", url.toString())
            .addQueryParameter("jpeg", "0")
            .addQueryParameter("bw", if (preferences.bandwidthHeroBlackWhite.get()) "1" else "0")
            .addQueryParameter("l", preferences.bandwidthHeroQuality.get().toString())
            .build()
        val proxyRequest = request.newBuilder().url(proxyUrl).build()

        try {
            val proxyResponse = chain.proceed(proxyRequest)
            if (proxyResponse.isSuccessful) {
                return proxyResponse
            }
            proxyResponse.close()
        } catch (_: Exception) {
            // Fall through to the original request below.
        }

        return chain.proceed(request)
    }

    /**
     * The proxy endpoint, from the user-configured base URL. Accepts the
     * base URL with or without the /api/index path, and ignores a blank
     * or malformed URL (the caller then loads the original image).
     */
    private fun proxyBaseUrl(): okhttp3.HttpUrl? {
        val configured = preferences.bandwidthHeroProxyUrl.get().trim().trimEnd('/')
        if (configured.isEmpty()) return null
        val withPath = if (configured.endsWith("/api/index")) configured else "$configured/api/index"
        return withPath.toHttpUrlOrNull()
    }

    private fun shouldRewrite(url: okhttp3.HttpUrl): Boolean {
        if (url.scheme != "http" && url.scheme != "https") return false
        val proxyBase = proxyBaseUrl() ?: return false
        if (url.host == proxyBase.host) return false
        if (url.toString().startsWith(proxyBase.toString())) return false
        val lastSegment = url.pathSegments.lastOrNull() ?: return false
        val extension = lastSegment.substringAfterLast('.', "").lowercase()
        return extension in IMAGE_EXTENSIONS
    }

    companion object {
        private val IMAGE_EXTENSIONS = setOf(
            "jpg",
            "jpeg",
            "png",
            "webp",
            "gif",
            "avif",
            "jxl",
        )
    }
}
