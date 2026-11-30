package eu.kanade.presentation.more.settings.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Bandwidth Hero image compression settings, reachable from
 * Settings > Advanced > Compression settings.
 *
 * Mirrors the Bandwidth Hero browser extension: a proxy URL, a
 * compression level (WebP quality 80/60/40/20) and a black-and-white
 * toggle. The values are stored in NetworkPreferences and read by
 * BandwidthHeroInterceptor on every image request, so changes apply
 * immediately without restarting the app.
 */
@Serializable
data object SettingsCompressionScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.pref_compression_settings

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val networkPreferences = remember { context.appGraph.networkPreferences }

        return listOf(
            Preference.PreferenceItem.SwitchPreference(
                preference = networkPreferences.bandwidthHeroEnabled,
                title = stringResource(MR.strings.pref_bandwidth_hero_enabled),
                subtitle = stringResource(MR.strings.pref_bandwidth_hero_enabled_summary),
            ),
            Preference.PreferenceItem.EditTextPreference(
                preference = networkPreferences.bandwidthHeroProxyUrl,
                title = stringResource(MR.strings.pref_bandwidth_hero_proxy_url),
                onValueChanged = {
                    val url = it.trim().trimEnd('/')
                    val withPath = if (url.endsWith("/api/index")) url else "$url/api/index"
                    if (withPath.toHttpUrlOrNull() == null) {
                        context.toast(MR.strings.error_bandwidth_hero_url_invalid)
                        return@EditTextPreference false
                    }
                    true
                },
            ),
            Preference.PreferenceItem.ListPreference(
                preference = networkPreferences.bandwidthHeroQuality,
                entries = mapOf(
                    80 to stringResource(MR.strings.pref_bandwidth_hero_quality_low),
                    60 to stringResource(MR.strings.pref_bandwidth_hero_quality_medium),
                    40 to stringResource(MR.strings.pref_bandwidth_hero_quality_high),
                    20 to stringResource(MR.strings.pref_bandwidth_hero_quality_extreme),
                ),
                title = stringResource(MR.strings.pref_bandwidth_hero_quality),
            ),
            Preference.PreferenceItem.SwitchPreference(
                preference = networkPreferences.bandwidthHeroBlackWhite,
                title = stringResource(MR.strings.pref_bandwidth_hero_black_white),
            ),
            Preference.PreferenceItem.InfoPreference(
                title = stringResource(MR.strings.pref_bandwidth_hero_info),
            ),
        )
    }
}
