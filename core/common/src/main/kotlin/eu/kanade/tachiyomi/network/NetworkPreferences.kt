package eu.kanade.tachiyomi.network

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import mihon.core.metro.IsDebugBuild
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore

@Inject
@SingleIn(AppScope::class)
class NetworkPreferences(
    preferenceStore: PreferenceStore,
    @IsDebugBuild isDebugBuild: Boolean,
) {

    val redactSensitiveHeaders: Preference<Boolean> = preferenceStore.getBoolean(
        "redact_sensitive_headers",
        true,
    )

    val verboseLogging: Preference<Boolean> = preferenceStore.getBoolean(
        "verbose_logging",
        isDebugBuild,
    )

    val dohProvider: Preference<Int> = preferenceStore.getInt("doh_provider", -1)

    val defaultUserAgent: Preference<String> = preferenceStore.getString(
        "default_user_agent",
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/149.0.0.0 Mobile Safari/537.36",
    )

    // Bandwidth Hero image compression (see BandwidthHeroInterceptor).
    // The proxy URL is the base URL of the user's own proxy, without
    // the /api/index path: it is appended by the interceptor. It is
    // empty by default on purpose, so nobody else's install can use
    // the owner's proxy: compression stays off until a URL is entered
    // in Compression settings.
    val bandwidthHeroEnabled: Preference<Boolean> = preferenceStore.getBoolean(
        "bandwidth_hero_enabled",
        true,
    )

    val bandwidthHeroProxyUrl: Preference<String> = preferenceStore.getString(
        "bandwidth_hero_proxy_url",
        "",
    )

    // WebP quality passed to the proxy as `l`: 80 low, 60 medium,
    // 40 high, 20 extreme compression, like the Bandwidth Hero
    // browser extension.
    val bandwidthHeroQuality: Preference<Int> = preferenceStore.getInt(
        "bandwidth_hero_quality",
        60,
    )

    val bandwidthHeroBlackWhite: Preference<Boolean> = preferenceStore.getBoolean(
        "bandwidth_hero_bw",
        false,
    )
}
