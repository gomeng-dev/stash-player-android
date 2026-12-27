package gomeng.dev.stashplayer.core.ui.i18n

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import android.view.ContextThemeWrapper
import java.util.Locale

fun Context.withStashAppLanguage(language: StashAppLanguage): Context {
    val localeTag = language.localeTag ?: return this
    val locale = Locale.forLanguageTag(localeTag)
    // A bare configuration context loses the host Activity that Compose uses to
    // register permission and document launchers. Override only the locale.
    return ContextThemeWrapper(this, theme).apply {
        applyOverrideConfiguration(Configuration().apply { setLocales(LocaleList(locale)) })
    }
}
