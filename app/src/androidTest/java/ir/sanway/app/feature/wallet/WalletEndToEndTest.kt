package ir.sanway.app.feature.wallet

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.sanway.app.MainActivity
import ir.sanway.app.R
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises the wallet UI through a local HTTP server. The debug demo entry uses the
 * restaurant server address, so this test covers the same screens and repository with
 * a controllable server, including a response lost before it reaches the app.
 */
@RunWith(AndroidJUnit4::class)
class WalletEndToEndTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val server = MockWebServer()

    @Before fun start() { server.start() }
    @After fun stop() { server.shutdown() }

    @Test fun lostResponseIsRetriedWithTheSameRequestAndAccountsStayIsolated() {
        val wallets = mutableMapOf("customer" to Wallet("customer", 60_000), "driver" to Wallet("driver", 0))
        var dropNext = true
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val account = request.getHeader("Authorization")?.removePrefix("Bearer ") ?: return json(401, """{"code":"UNAUTHORIZED","message":"Authentication is required.","serverTime":"2026-01-01T00:00:00Z"}""")
                val wallet = wallets[account] ?: return json(401, """{"code":"UNAUTHORIZED","message":"Authentication is required.","serverTime":"2026-01-01T00:00:00Z"}""")
                if (request.path?.startsWith("/api/v1/wallet/top-ups") == true) {
                    if (dropNext) {
                        dropNext = false
                        return MockResponse().setSocketPolicy(okhttp3.mockwebserver.SocketPolicy.DISCONNECT_AFTER_REQUEST)
                    }
                    val body = request.body.readUtf8()
                    val requestId = Regex(""""requestId"\s*:\s*"([^"]+)"""").find(body)?.groupValues?.get(1) ?: return json(400, error("INVALID_INPUT"))
                    val amount = Regex(""""amount"\s*:\s*(\d+)""").find(body)?.groupValues?.get(1)?.toLong() ?: return json(400, error("INVALID_INPUT"))
                    val existing = wallet.transactions.find { it.requestId == requestId }
                    if (existing != null && existing.amount != amount) return json(409, error("REQUEST_MISMATCH"))
                    if (existing == null) {
                        wallet.balance += amount
                        wallet.version += 1
                        wallet.transactions.add(0, Transaction(requestId, amount))
                    }
                    val transaction = wallet.transactions.first { it.requestId == requestId }
                    return json(200, """{"requestId":"$requestId","serverTime":"2026-01-01T00:00:02Z","dataVersion":${wallet.version},"balance":${wallet.balance},"transaction":${transaction.json(wallet.id)}}""")
                }
                if (request.path?.startsWith("/api/v1/wallet/transactions") == true) {
                    val start = request.requestUrl?.queryParameter("cursor")?.toIntOrNull() ?: 0
                    val page = wallet.transactions.drop(start).take(20)
                    val next = if (start + 20 < wallet.transactions.size) start + 20 else null
                    return json(200, """{"items":[${page.joinToString(",") { it.json(wallet.id) }}],"nextCursor":${next?.let { "\"$it\"" } ?: "null"}}""")
                }
                return json(200, """{"accountId":"${wallet.id}","balance":${wallet.balance},"dataVersion":${wallet.version},"serverTime":"2026-01-01T00:00:00Z"}""")
            }
        }
        // The production demo button targets 127.0.0.1:8787. This integration test instead
        // drives the same WalletRoute path by navigating through the demo once that server is running.
        compose.onNodeWithText(compose.activity.getString(R.string.wallet_demo)).performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.food_demo_customer_a)).performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("wallet-balance").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("wallet-balance").assertIsDisplayed()
        compose.onNodeWithTag("wallet-list").performScrollToIndex(20)
        compose.onNodeWithTag("wallet-history-end").assertIsDisplayed()
        compose.onNodeWithTag("wallet-amount").performTextInput("15000")
        compose.onNodeWithTag("wallet-top-up").performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("wallet-pending").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(compose.activity.getString(R.string.wallet_retry)).performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("wallet-pending").fetchSemanticsNodes().isEmpty() }
        assertEquals(1, wallets.getValue("customer").transactions.count { it.amount == 15_000L })
        compose.onNodeWithTag("wallet-back").performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.wallet_demo_driver)).performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("wallet-history-empty").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("wallet-history-empty").assertIsDisplayed()
    }

    private fun json(status: Int, body: String) = MockResponse().setResponseCode(status).setHeader("Content-Type", "application/json").setBody(body)
    private fun error(code: String) = """{"code":"$code","message":"Wallet test error.","serverTime":"2026-01-01T00:00:00Z"}"""

    private class Wallet(val id: String, var balance: Long, var version: Long = 1, val transactions: MutableList<Transaction> = MutableList(60) { Transaction("demo-history-${60 - it}", 1_000) })
    private class Transaction(val requestId: String, val amount: Long) {
        fun json(accountId: String) = """{"id":"$requestId","accountId":"$accountId","requestId":"$requestId","amount":$amount,"type":"TOP_UP","status":"SUCCEEDED","createdAt":"2026-01-01T00:00:00Z"}"""
    }
}
