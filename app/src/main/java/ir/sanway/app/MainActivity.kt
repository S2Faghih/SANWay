package ir.sanway.app

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import ir.sanway.app.core.design.SANWayTheme
import ir.sanway.app.core.navigation.SANWayNavHost
import ir.sanway.app.feature.settings.domain.AppLanguage
import ir.sanway.app.feature.settings.domain.AppSettings
import ir.sanway.app.feature.settings.domain.SettingsApplier
import ir.sanway.app.feature.settings.domain.SettingsRepository
import ir.sanway.app.feature.settings.domain.ThemeMode
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private val settingsRepository: SettingsRepository by inject()
    private val app get() = application as SANWayApplication

    override fun attachBaseContext(newBase: Context) {
        val application = newBase.applicationContext as? SANWayApplication
        val base = if (application == null) {
            newBase
        } else {
            withSettings(newBase, application.currentSettings.value)
        }
        super.attachBaseContext(base)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(if (isDarkNow()) R.style.Theme_SANWay_Dark else R.style.Theme_SANWay)
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            settingsRepository.observe().collect { stored ->
                app.currentSettings.value = stored
                SettingsApplier.apply(stored)
            }
        }
        enableEdgeToEdge()
        setContent {
            val current by app.currentSettings.collectAsState()
            SANWayTheme(darkTheme = SettingsApplier.isDark(current, isSystemInDarkTheme())) {
                SANWayNavHost()
            }
        }
    }

    private fun isDarkNow(): Boolean =
        SettingsApplier.isDark(app.currentSettings.value, isSystemDark(this))

    private fun isSystemDark(context: Context): Boolean {
        val mask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return mask == Configuration.UI_MODE_NIGHT_YES
    }

    companion object {
        fun withSettings(base: Context, settings: AppSettings): Context {
            val locale = when (settings.language) {
                AppLanguage.English -> Locale.ENGLISH
                AppLanguage.Persian -> Locale.forLanguageTag("fa")
            }
            Locale.setDefault(locale)
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            val night = when (settings.themeMode) {
                ThemeMode.Dark -> Configuration.UI_MODE_NIGHT_YES
                ThemeMode.Light -> Configuration.UI_MODE_NIGHT_NO
                ThemeMode.System -> config.uiMode and Configuration.UI_MODE_NIGHT_MASK
            }
            config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
            return base.createConfigurationContext(config)
        }
    }
}
