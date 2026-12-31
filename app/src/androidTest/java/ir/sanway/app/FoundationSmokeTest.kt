package ir.sanway.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class FoundationSmokeTest {
    @get:Rule val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun foundationScreenStarts() {
        val name = composeRule.activity.getString(R.string.app_name)
        composeRule.onNodeWithText(name).assertIsDisplayed()
    }
}
