package ir.sanway.app.feature.ride

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.sanway.app.R
import ir.sanway.app.core.design.SANWayTheme
import ir.sanway.app.feature.ride.ui.RideRequestScreen
import ir.sanway.app.feature.ride.ui.RideViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class RideRequestScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsStaticMapMarkerTitleAndConfirmButton() {
        composeRule.setContent {
            SANWayTheme(darkTheme = false) {
                RideRequestScreen()
            }
        }

        composeRule.onNodeWithText("Choose pickup location").assertIsDisplayed()
        composeRule.onNodeWithText("Confirm pickup").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Map preview").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Pickup point").assertIsDisplayed()
    }

    @Test
    fun darkThemeStillShowsThePickupScreen() {
        composeRule.setContent {
            SANWayTheme(darkTheme = true) {
                RideRequestScreen()
            }
        }
        composeRule.onNodeWithText("Choose pickup location").assertIsDisplayed()
        composeRule.onNodeWithText("Confirm pickup").assertIsDisplayed()
    }

    @Test
    fun persianLayoutIsRtlAndFitsASmallScreen() {
        var direction = LayoutDirection.Ltr
        composeRule.setContent {
            val localized = localizedContext(Locale.forLanguageTag("fa"))
            CompositionLocalProvider(LocalContext provides localized) {
                SANWayTheme(darkTheme = false) {
                    direction = LocalLayoutDirection.current
                    Box(Modifier.requiredSize(width = 320.dp, height = 480.dp)) {
                        RideRequestScreen()
                    }
                }
            }
        }
        composeRule.onNodeWithText("انتخاب محل سوار شدن").assertIsDisplayed()
        composeRule.onNodeWithText("تأیید مبدأ").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("نقطه سوار شدن").assertIsDisplayed()
        assertEquals(LayoutDirection.Rtl, direction)
    }

    @Test
    fun confirmingPickupThenDestinationShowsWaitingAndCancelExits() {
        var cancelled = false
        val viewModel = RideViewModel()
        composeRule.setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            SANWayTheme(darkTheme = false) {
                RideRequestScreen(
                    uiState = uiState,
                    onMarkerMoved = viewModel::onMarkerMoved,
                    onConfirm = viewModel::onConfirm,
                    onFareDeclined = viewModel::onFareDeclined,
                    onCancel = { cancelled = true }
                )
            }
        }

        composeRule.onNodeWithContentDescription("Pickup point").performTouchInput { swipeRight() }
        composeRule.onNodeWithText("Confirm pickup").performClick()
        composeRule.onNodeWithText("Pickup location confirmed").assertIsDisplayed()
        composeRule.onNodeWithText("Choose destination").assertIsDisplayed()
        composeRule.onNodeWithText("Confirm destination").performClick()
        composeRule.onNodeWithText("Trip cost").assertIsDisplayed()
        composeRule.onNodeWithText("Toman").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("Choose destination").assertIsDisplayed()
        composeRule.onNodeWithText("Confirm destination").performClick()
        composeRule.onNodeWithText("Confirm").performClick()
        composeRule.onNodeWithText("Waiting for driver confirmation").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(true, cancelled)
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
