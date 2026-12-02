package eu.kanade.tachiyomi.network.interceptor

import eu.kanade.tachiyomi.network.NetworkPreferences
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.TimeUnit

/**
 * Rewrites image requests through the user's Bandwidth Hero proxy, so manga
 * pages and covers are downloaded compressed instead of at full size.
 *
 * Bandwidth Hero is not a standard HTTP proxy: the original image URL is
 * sent as a query parameter and the proxy returns the compressed image.
 *
 * This is deliberately universal: it does not keep a list of sources or
 * hosts. Every GET request is tried through the proxy, and the proxy
 * response itself decides — real images come back compressed (their
 * Content-Type starts with "image/") and are used, while anything else
 * (API answers, pages, errors) is discarded and the original URL is
 * loaded instead. So images compress from every source, including ones
 * whose URLs carry no file extension, without ever naming a source.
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

        if (request.method != "GET") {
            return chain.proceed(request)
        }
        if (!preferences.bandwidthHeroEnabled.get()) {
            return chain.proceed(request)
        }
        if (url.scheme != "http" && url.scheme != "https") {
            return chain.proceed(request)
        }
        val proxyBase = proxyBaseUrl() ?: return chain.proceed(request)
        // Never rewrite the proxy's own URL (would loop).
        if (url.host == proxyBase.host) {
            return chain.proceed(request)
        }
        if (url.toString().startsWith(proxyBase.toString())) {
            return chain.proceed(request)
        }

        val proxyUrl = proxyBase.newBuilder()
            .addQueryParameter("url", url.toString())
            .addQueryParameter("jpeg", "0")
            .addQueryParameter("bw", if (preferences.bandwidthHeroBlackWhite.get()) "1" else "0")
            .addQueryParameter("l", preferences.bandwidthHeroQuality.get().toString())
            .build()
        val proxyRequest = request.newBuilder().url(proxyUrl).build()

        try {
            // Bound the proxy attempt so a slow or dead proxy fails fast
            // and the original request is not held up for long.
            val proxyChain = chain
                .withConnectTimeout(5, TimeUnit.SECONDS)
                .withReadTimeout(15, TimeUnit.SECONDS)
            val proxyResponse = proxyChain.proceed(proxyRequest)
            val contentType = proxyResponse.header("Content-Type") ?: ""
            if (proxyResponse.isSuccessful && contentType.startsWith("image/")) {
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
}
