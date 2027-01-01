package ir.sanway.app.feature.settings

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import ir.sanway.app.R
import ir.sanway.app.core.design.SANWayTheme
import ir.sanway.app.feature.settings.domain.AppLanguage
import ir.sanway.app.feature.settings.domain.ThemeMode
import ir.sanway.app.feature.settings.ui.SettingsScreen
import ir.sanway.app.feature.settings.ui.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun englishScreenSelectsPersianAndDark() {
        var language = AppLanguage.English
        var theme = ThemeMode.System
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        composeRule.setContent {
            SANWayTheme(darkTheme = false) {
                SettingsScreen(
                    uiState = SettingsUiState(
                        language = AppLanguage.English,
                        themeMode = ThemeMode.System,
                        isLoaded = true
                    ),
                    onLanguageSelected = { language = it },
                    onThemeSelected = { theme = it }
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.settings_language_english))
            .assertIsSelected()
        composeRule.onNodeWithText(context.getString(R.string.settings_language_persian))
            .performClick()
        composeRule.onNodeWithText(context.getString(R.string.settings_theme_dark))
            .performClick()

        assertEquals(AppLanguage.Persian, language)
        assertEquals(ThemeMode.Dark, theme)
    }

    @Test
    fun persianConfigurationLaysOutFromRightToLeft() {
        var direction = LayoutDirection.Ltr
        composeRule.setContent {
            val localized = localizedContext(Locale.forLanguageTag("fa"))
            CompositionLocalProvider(LocalContext provides localized) {
                SANWayTheme(darkTheme = true) {
                    direction = LocalLayoutDirection.current
                    SettingsScreen(
                        uiState = SettingsUiState(
                            language = AppLanguage.Persian,
                            themeMode = ThemeMode.Dark,
                            isLoaded = true
                        ),
                        onLanguageSelected = {},
                        onThemeSelected = {}
                    )
                }
            }
        }
        composeRule.onNodeWithText("فارسی").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithText("پوسته").assertIsDisplayed()
        composeRule.onNodeWithText("تاریک").assertIsDisplayed().assertIsSelected()
        assertEquals(LayoutDirection.Rtl, direction)
    }

    @Composable
    private fun localizedContext(locale: Locale): android.content.Context {
        val base = LocalContext.current
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
