package ir.sanway.app.feature.settings.domain

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object SettingsApplier {
    fun apply(settings: AppSettings) {
        val locale = when (settings.language) {
            AppLanguage.English -> Locale.ENGLISH
            AppLanguage.Persian -> Locale.forLanguageTag("fa")
        }
        Locale.setDefault(locale)
        val locales = LocaleListCompat.forLanguageTags(settings.language.tag)
        if (AppCompatDelegate.getApplicationLocales() != locales) {
            AppCompatDelegate.setApplicationLocales(locales)
        }
        val mode = when (settings.themeMode) {
            ThemeMode.System -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            ThemeMode.Light -> AppCompatDelegate.MODE_NIGHT_NO
            ThemeMode.Dark -> AppCompatDelegate.MODE_NIGHT_YES
        }
        if (AppCompatDelegate.getDefaultNightMode() != mode) {
            AppCompatDelegate.setDefaultNightMode(mode)
        }
    }

    fun isDark(settings: AppSettings, systemDark: Boolean): Boolean = when (settings.themeMode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> systemDark
    }
}
