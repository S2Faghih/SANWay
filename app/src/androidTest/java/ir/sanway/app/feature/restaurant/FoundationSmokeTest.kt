package ir.sanway.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class FoundationSmokeTest {
    @get:Rule val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun foundationScreenStarts() {
        val name = composeRule.activity.getString(R.string.app_name)
        composeRule.onNodeWithText(name).assertIsDisplayed()
    }

    @Test
    fun mainActivityLaunchesWithoutCrashing() {
        composeRule.activityRule.scenario.onActivity { activity ->
            check(activity.application is SANWayApplication)
        }
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.app_name))
            .assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.foundation_open_settings))
            .assertIsDisplayed()
    }

    @Test
    fun foundationScreenOpensSettings() {
        val open = composeRule.activity.getString(R.string.foundation_open_settings)
        val title = composeRule.activity.getString(R.string.settings_title)
        composeRule.onNodeWithText(open).performClick()
        composeRule.onNodeWithText(title).assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.settings_language))
            .assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.settings_theme))
            .assertIsDisplayed()
    }
}
