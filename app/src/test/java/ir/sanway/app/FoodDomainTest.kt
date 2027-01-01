package ir.sanway.app.feature.restaurant

import ir.sanway.app.feature.cart.domain.*
import ir.sanway.app.feature.restaurant.domain.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class FoodDomainTest {
    @Test fun persianDigitsAndWhitespaceAreHandled() {
        val input = validateFood(FoodDraft("  Pizza  ", "Fresh", "۱۲۵۰۰۰"))
        assertEquals("Pizza", input.name)
        assertEquals(125000L, input.price)
    }
    @Test fun badPricesAndEmptyNamesAreRejected() {
        for (draft in listOf(FoodDraft("Pizza", price = "0"), FoodDraft("Pizza", price = "-1"), FoodDraft("Pizza", price = "2.5"), FoodDraft("", price = "100"))) {
            val error = runCatching { validateFood(draft) }.exceptionOrNull()
            assertEquals(FoodProblem.INVALID_INPUT, (error as? FoodException)?.problem)
        }
    }
    @Test fun unavailableLineCanDecreaseButCannotIncrease() {
        val food = Food("f","r","Pizza","",125000,null,false)
        val line = CartLine(food,"Cafe",true,2)
        assertFalse(line.canIncrease)
        assertEquals(250000L, line.subtotal)
        assertFalse(line.copy(food = food.copy(isAvailable = true), restaurantActive = false).canIncrease)
    }
    @Test fun cartQuantitiesAndTotalsAreCorrect() = runTest {
        val food = Food("f","r","Pizza","",125000,null,true)
        val fake = object : CartRepository {
            var count = 0
            override suspend fun get() = CartSnapshot(
                if (count > 0) listOf(CartLine(food,"Cafe",true,count)) else emptyList(), count * food.price)
            override suspend fun setQuantity(foodId: String, quantity: Int): CartSnapshot {
                count = quantity
                return get()
            }
        }
        val cart = CartUseCases(fake)
        assertEquals(125000L, cart.add("f").total)
        assertEquals(250000L, cart.add("f").total)
        assertEquals(375000L, cart.setQuantity("f",3).total)
        assertEquals(0L, cart.setQuantity("f",0).total)
        assertEquals(FoodProblem.INVALID_INPUT, (runCatching { cart.setQuantity("f",-1) }.exceptionOrNull() as FoodException).problem)
    }
}
