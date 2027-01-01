package ir.sanway.app.feature.restaurant

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.sanway.app.MainActivity
import ir.sanway.app.R
import ir.sanway.app.feature.restaurant.ui.FoodLoadedCountKey
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Requires the real demo HTTP server running and adb reverse tcp:8787 tcp:8787.
@RunWith(AndroidJUnit4::class)
class FoodEndToEndTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun label(id: Int) = compose.activity.getString(id)
    private fun clickText(id: Int) = compose.onNodeWithText(label(id)).performClick()
    private fun waitText(text: String, substring: Boolean = false) {
        compose.waitUntil(20_000) { compose.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty() }
    }
    @Test fun ownerCreatesDishAndCustomerFindsItThroughRealServer() {
        val name = "A Phase1 test " + System.currentTimeMillis()
        clickText(R.string.food_demo)
        clickText(R.string.food_demo_owner_b)
        waitText(label(R.string.food_add_dish))
        clickText(R.string.food_add_dish)
        compose.onNodeWithTag("food-field-${R.string.food_name}").performTextInput(name)
        compose.onNodeWithTag("food-field-${R.string.food_price}").performTextInput("180000")
        clickText(R.string.food_save)
        waitText(label(R.string.food_saved))
        compose.onNodeWithTag("food-back").performClick()
        clickText(R.string.food_demo_customer_b)
        clickText(R.string.food_dishes)
        compose.onNodeWithTag("food-search").performTextInput(name)
        compose.onNodeWithTag("food-search").performImeAction()
        // The editable search field also contains the same string. Match only
        // the actual result title, not the query input or a merged parent node.
        val result = hasTestTag("food-result-name") and hasText(name, substring = false)
        compose.waitUntil(20_000) {
            compose.onAllNodes(result, useUnmergedTree = true).fetchSemanticsNodes().size == 1
        }
        compose.onNode(result, useUnmergedTree = true).assertIsDisplayed()
        // The backend HTTP test also covers update, unavailable and delete; this test
        // deliberately verifies the owner -> customer UI-to-server flow.
    }
    @Test fun ownerCanToggleRestaurantActivityThroughRealServer() {
        clickText(R.string.food_demo)
        clickText(R.string.food_demo_owner_a)
        val toggle = hasTestTag("food-restaurant-activity")
        fun waitForSwitch(checked: Boolean) {
            val state = if (checked) isOn() else isOff()
            compose.waitUntil(20_000) {
                compose.onAllNodes(toggle and state and isEnabled()).fetchSemanticsNodes().size == 1
            }
        }
        compose.waitUntil(20_000) {
            compose.onAllNodes(toggle and isEnabled()).fetchSemanticsNodes().size == 1
        }
        // Preserve the owner's existing activity status (even if it starts closed).
        val initiallyOpen = compose.onAllNodes(toggle and isOn()).fetchSemanticsNodes().isNotEmpty()
        compose.onNode(toggle).performClick()
        try {
            waitForSwitch(!initiallyOpen)
            waitText(label(R.string.food_saved))
        } finally {
            if (compose.onAllNodes(toggle and (if (initiallyOpen) isOff() else isOn()) and isEnabled()).fetchSemanticsNodes().isNotEmpty()) {
                compose.onNode(toggle).performClick()
                waitForSwitch(initiallyOpen)
            }
        }
    }

    @Test fun restaurantSearchLoadsThreePagesOnScroll() {
        clickText(R.string.food_demo)
        clickText(R.string.food_demo_customer_a)
        fun waitCount(count: Int) {
            val match = hasTestTag("food-loaded-count") and SemanticsMatcher.expectValue(FoodLoadedCountKey, count)
            compose.waitUntil(20_000) {
                compose.onAllNodes(match, useUnmergedTree = true).fetchSemanticsNodes().size == 1
            }
        }
        waitCount(12)
        val list = compose.onNodeWithTag("food-search-list")
        list.performScrollToIndex(11)
        waitCount(24)
        list.performScrollToIndex(23)
        waitCount(32)
        list.performScrollToIndex(32)
        waitText(label(R.string.food_end_results))
    }
    @Test fun customerSearchThenCartThroughRealServer() {
        clickText(R.string.food_demo)
        clickText(R.string.food_demo_customer_b)
        clickText(R.string.food_dishes)
        val search = compose.onNodeWithTag("food-search")
        search.performClick()
        search.performTextInput("Pizza")
        waitText("Mushroom Pizza", substring = true)
        // Switch to another query quickly; wait for a matching result from its page.
        search.performTextReplacement("Kebab")
        waitText("Grilled Kebab", substring = true)
        assertTrue(compose.onAllNodesWithText("Mushroom Pizza", substring = true).fetchSemanticsNodes().isEmpty())
        search.performImeAction()
        val add = compose.onAllNodes(hasContentDescription(label(R.string.food_add_cart)) and isEnabled() and hasClickAction())
        compose.waitUntil(20_000) { add.fetchSemanticsNodes().isNotEmpty() }
        add.onFirst().performClick()
        waitText(label(R.string.food_cart_updated))
        compose.onNodeWithTag("food-cart").performClick()
        val remove = compose.onAllNodes(hasContentDescription(label(R.string.food_remove)) and isEnabled() and hasClickAction())
        compose.waitUntil(20_000) { remove.fetchSemanticsNodes().isNotEmpty() }
        remove.onFirst().performClick()
        waitText(label(R.string.food_cart_updated))
    }
}
