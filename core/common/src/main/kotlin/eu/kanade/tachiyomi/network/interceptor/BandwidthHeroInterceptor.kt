package eu.kanade.tachiyomi.network.interceptor

import okhttp3.HttpUrl.Companion.toHttpUrl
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
 */
class BandwidthHeroInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url

        if (!shouldRewrite(url)) {
            return chain.proceed(request)
        }

        val proxyUrl = PROXY_BASE.toHttpUrl().newBuilder()
            .addQueryParameter("url", url.toString())
            .addQueryParameter("jpeg", "0")
            .addQueryParameter("bw", "0")
            .addQueryParameter("l", QUALITY.toString())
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

    private fun shouldRewrite(url: okhttp3.HttpUrl): Boolean {
        if (url.scheme != "http" && url.scheme != "https") return false
        if (url.host == PROXY_HOST) return false
        if (url.toString().startsWith(PROXY_BASE)) return false
        val lastSegment = url.pathSegments.lastOrNull() ?: return false
        val extension = lastSegment.substringAfterLast('.', "").lowercase()
        return extension in IMAGE_EXTENSIONS
    }

    companion object {
        private const val PROXY_HOST =
            "bandwidth-hero-proxy-jitdk05hg-rokagaminegmailcoms-projects.vercel.app"
        private const val PROXY_BASE = "https://$PROXY_HOST/api/index"

        // Manga pages are mostly line art and text, so quality 10 (the
        // proxy default for photos) would blur them. 60 keeps text
        // readable while still saving a large share of the bytes.
        private const val QUALITY = 60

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
