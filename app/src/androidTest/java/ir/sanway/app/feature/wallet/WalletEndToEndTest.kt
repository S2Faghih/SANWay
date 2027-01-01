package ir.sanway.app.feature.wallet

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.sanway.app.MainActivity
import ir.sanway.app.R
import ir.sanway.app.feature.wallet.ui.WalletDemoConfig
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.FileInputStream

/**
 * UI through the real debug wallet route. MockWebServer runs on the test host and is exposed
 * to the device as 127.0.0.1 through adb reverse. One top-up response is dropped after receipt.
 */
@RunWith(AndroidJUnit4::class)
class WalletEndToEndTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val server = MockWebServer()
    private val wallets = mutableMapOf(
        "sanway-demo-customer-a" to TestWallet("customer"),
        "sanway-demo-driver-a" to TestWallet("driver", balance = 0, transactions = mutableListOf())
    )
    private var dropNextTopUp = true

    @Before fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = dispatchRequest(request)
        }
        server.start()
        val port = server.port
        val reverse = InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("reverse tcp:$port tcp:$port")
        FileInputStream(reverse.fileDescriptor).bufferedReader().use { it.readText() }
        reverse.close()
        WalletDemoConfig.baseUrl = "http://127.0.0.1:$port/api/v1/"
    }

    @After fun stop() {
        WalletDemoConfig.baseUrl = WalletDemoConfig.DEFAULT_BASE_URL
        server.shutdown()
    }

    @Test fun lostResponseIsRetriedWithTheSameRequestAndAccountsStayIsolated() {
        val label = { id: Int -> compose.activity.getString(id) }
        compose.onNodeWithText(label(R.string.wallet_demo)).performClick()
        compose.onNodeWithText(label(R.string.food_demo_customer_a)).performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("wallet-balance").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("wallet-balance").assertIsDisplayed()
        compose.onNodeWithTag("wallet-list").performScrollToIndex(62)
        compose.onNodeWithTag("wallet-history-end").assertIsDisplayed()
        compose.onNodeWithTag("wallet-amount").performTextInput("15000")
        compose.onNodeWithTag("wallet-top-up").performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("wallet-pending").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("wallet-pending").assertIsDisplayed()
        compose.onNodeWithText(label(R.string.wallet_retry)).performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("wallet-pending").fetchSemanticsNodes().isEmpty() }
        val customer = wallets.getValue("sanway-demo-customer-a")
        assertEquals(1, customer.transactions.count { it.amount == 15_000L })
        assertEquals(75_000L, customer.balance)
        compose.onNodeWithTag("wallet-back").performClick()
        compose.onNodeWithText(label(R.string.wallet_demo_driver)).performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("wallet-history-empty").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("wallet-history-empty").assertIsDisplayed()
        assertEquals(0L, wallets.getValue("sanway-demo-driver-a").balance)
    }

    private fun dispatchRequest(request: RecordedRequest): MockResponse {
        val token = request.getHeader("Authorization")?.removePrefix("Bearer ")
        val wallet = wallets[token]
        val path = request.path.orEmpty().substringBefore('?')
        return when {
            wallet == null -> json(401, error("UNAUTHORIZED"))
            path == "/api/v1/wallet" -> json(200, """{"accountId":"${wallet.id}","balance":${wallet.balance},"dataVersion":${wallet.version},"serverTime":"2026-01-01T00:00:00.000Z"}""")
            path == "/api/v1/wallet/transactions" -> history(request, wallet)
            path == "/api/v1/wallet/top-ups" -> topUp(request, wallet)
            else -> json(404, error("NOT_FOUND"))
        }
    }

    private fun history(request: RecordedRequest, wallet: TestWallet): MockResponse {
        val cursor = request.requestUrl?.queryParameter("cursor")?.toIntOrNull() ?: 0
        val page = wallet.transactions.drop(cursor).take(20)
        val next = if (cursor + 20 < wallet.transactions.size) cursor + 20 else null
        return json(200, """{"items":[${page.joinToString(",") { it.json(wallet.id) }}],"nextCursor":${next?.let { "\"$it\"" } ?: "null"}}""")
    }

    private fun topUp(request: RecordedRequest, wallet: TestWallet): MockResponse {
        if (dropNextTopUp) {
            dropNextTopUp = false
            return MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST)
        }
        val body = request.body.readUtf8()
        val requestId = Regex(""""requestId"\s*:\s*"([^"]+)"""").find(body)?.groupValues?.get(1) ?: return json(400, error("INVALID_INPUT"))
        val amount = Regex(""""amount"\s*:\s*(\d+)""").find(body)?.groupValues?.get(1)?.toLong() ?: return json(400, error("INVALID_INPUT"))
        val existing = wallet.transactions.find { it.requestId == requestId }
        if (existing != null && existing.amount != amount) return json(409, error("REQUEST_MISMATCH"))
        if (existing == null) {
            wallet.balance += amount
            wallet.version += 1
            wallet.transactions.add(0, TestTransaction(requestId, amount))
        }
        val transaction = wallet.transactions.first { it.requestId == requestId }
        return json(200, """{"requestId":"$requestId","serverTime":"2026-01-01T00:00:02.000Z","dataVersion":${wallet.version},"balance":${wallet.balance},"transaction":${transaction.json(wallet.id)}}""")
    }

    private fun json(status: Int, body: String) = MockResponse().setResponseCode(status).setHeader("Content-Type", "application/json").setBody(body)
    private fun error(code: String) = """{"code":"$code","message":"Wallet test error.","serverTime":"2026-01-01T00:00:00.000Z"}"""

    private class TestWallet(
        val id: String,
        var balance: Long = 60_000,
        var version: Long = 1,
        val transactions: MutableList<TestTransaction> = MutableList(60) { TestTransaction("demo-history-${60 - it}", 1_000) }
    )
    private class TestTransaction(val requestId: String, val amount: Long) {
        fun json(accountId: String) = """{"id":"$requestId","accountId":"$accountId","requestId":"$requestId","amount":$amount,"type":"TOP_UP","status":"SUCCEEDED","createdAt":"2026-01-01T00:00:00.000Z"}"""
    }
}
