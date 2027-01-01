package ir.sanway.app.feature.restaurant

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.sanway.app.feature.restaurant.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FoodStorageTest {
    @Test fun staleResponseCannotOverwriteNewMenuAndHistoryIsAccountScoped() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, FoodDatabase::class.java).build()
        try {
            val dao = db.foodDao()
            val current = MenuCacheEntity("a","r","owner",5,"new")
            dao.saveIfNewer(current)
            val returned = dao.saveIfNewer(current.copy(version=3,json="old"))
            assertEquals(5L, returned.version)
            assertEquals("new", returned.json)
            assertNull(dao.menu("b","r"))
            dao.remember(HistoryEntity("a","pizza","FOOD","Pizza",1))
            dao.remember(HistoryEntity("b","kebab","FOOD","Kebab",2))
            assertEquals(listOf("Pizza"), dao.history("a").first().map { it.query })
            assertEquals(listOf("Kebab"), dao.history("b").first().map { it.query })
            dao.clearHistory("a")
            assertTrue(dao.history("a").first().isEmpty())
            assertEquals(1, dao.history("b").first().size)
        } finally { db.close() }
    }
}
