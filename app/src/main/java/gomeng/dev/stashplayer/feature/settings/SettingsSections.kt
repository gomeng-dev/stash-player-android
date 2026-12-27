package gomeng.dev.stashplayer.feature.settings

import androidx.annotation.StringRes
import gomeng.dev.stashplayer.R

object SettingsDestinations {
    const val Root = "settings"
    const val Server = "settings/server"
    const val Security = "settings/security"
    const val Playback = "settings/playback"
    const val Shorts = "settings/shorts"
    const val About = "settings/about"
    const val Appearance = "settings/appearance"
    const val Interface = "settings/interface"
    const val Development = "settings/development"
    const val Support = "settings/support"

    fun isSettingsRoute(route: String?): Boolean = route == Root || route?.startsWith("$Root/") == true
}

enum class SettingsSection(
    val route: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
) {
    Server(
        SettingsDestinations.Server,
        R.string.settings_category_server_title,
        R.string.settings_category_server_description,
    ),
    Security(
        SettingsDestinations.Security,
        R.string.settings_category_security_title,
        R.string.settings_category_security_description,
    ),
    Playback(
        SettingsDestinations.Playback,
        R.string.settings_category_playback_title,
        R.string.settings_category_playback_description,
    ),
    Shorts(
        SettingsDestinations.Shorts,
        R.string.settings_category_shorts_title,
        R.string.settings_category_shorts_description,
    ),
    Appearance(
        SettingsDestinations.Appearance,
        R.string.settings_category_appearance_title,
        R.string.settings_category_appearance_description,
    ),
    Interface(
        SettingsDestinations.Interface,
        R.string.settings_category_interface_title,
        R.string.settings_category_interface_description,
    ),
    Support(
        SettingsDestinations.Support,
        R.string.settings_category_support_title,
        R.string.settings_category_support_description,
    ),
    Development(
        SettingsDestinations.Development,
        R.string.settings_category_development_title,
        R.string.settings_category_development_description,
    ),
    About(
        SettingsDestinations.About,
        R.string.settings_category_about_title,
        R.string.settings_category_about_description,
    );
}

object SettingsListCopy {
    val sections: List<SettingsSection> = SettingsSection.entries
}
