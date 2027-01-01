package ir.sanway.app.feature.wallet.ui

import androidx.paging.PagingData
import ir.sanway.app.feature.wallet.domain.PendingTopUp
import ir.sanway.app.feature.wallet.domain.WalletException
import ir.sanway.app.feature.wallet.domain.WalletMutation
import ir.sanway.app.feature.wallet.domain.WalletProblem
import ir.sanway.app.feature.wallet.domain.WalletRepository
import ir.sanway.app.feature.wallet.domain.WalletRole
import ir.sanway.app.feature.wallet.domain.WalletSession
import ir.sanway.app.feature.wallet.domain.WalletSnapshot
import ir.sanway.app.feature.wallet.domain.WalletTransaction
import ir.sanway.app.feature.wallet.domain.WalletTransactionStatus
import ir.sanway.app.feature.wallet.domain.WalletTransactionType
import ir.sanway.app.feature.wallet.domain.WalletUseCases
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WalletViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val scope = TestScope(dispatcher)

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun retryReusesTheSavedRequestAndAmountAndANewTopUpGetsANewId() = scope.runTest {
        val repository = FakeWalletRepository()
        repository.failures += WalletProblem.OFFLINE
        val ids = ArrayDeque(listOf("request-1", "request-2"))
        val viewModel = viewModel(repository, ids)
        advanceUntilIdle()

        viewModel.onEvent(WalletEvent.AmountChanged("25000"))
        viewModel.onEvent(WalletEvent.TopUp)
        advanceUntilIdle()
        val pending = viewModel.uiState.value.pending
        assertEquals(PendingTopUp("account-a", "request-1", 25_000L), pending)
        assertEquals(1, repository.topUps.size)

        viewModel.onEvent(WalletEvent.Retry)
        advanceUntilIdle()
        assertEquals(25_000L, viewModel.uiState.value.snapshot?.balance)
        assertEquals(listOf("request-1" to 25_000L, "request-1" to 25_000L), repository.topUps)
        assertNull(repository.pending.value)

        viewModel.onEvent(WalletEvent.AmountChanged("4000"))
        viewModel.onEvent(WalletEvent.TopUp)
        advanceUntilIdle()
        assertEquals(29_000L, viewModel.uiState.value.snapshot?.balance)
        assertEquals("request-2" to 4_000L, repository.topUps.last())
    }

    @Test
    fun aSecondTapDoesNotStartAnotherTopUp() = scope.runTest {
        val repository = FakeWalletRepository()
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val viewModel = viewModel(repository, ArrayDeque(listOf("request-1", "request-2")))
        advanceUntilIdle()
        viewModel.uiState.first { !it.loading }

        viewModel.onEvent(WalletEvent.AmountChanged("1000"))
        viewModel.onEvent(WalletEvent.TopUp)
        advanceUntilIdle()
        viewModel.onEvent(WalletEvent.TopUp)
        assertEquals(listOf("request-1" to 1_000L), repository.topUps)
        gate.complete(Unit)
        advanceUntilIdle()
        viewModel.uiState.first { it.snapshot?.balance == 1_000L }
    }

    @Test
    fun switchingAccountsDoesNotExposeThePreviousPendingTopUpOrBalance() = scope.runTest {
        val repository = FakeWalletRepository()
        repository.pending.value = PendingTopUp("account-b", "other-request", 80_000L)
        repository.snapshot = WalletSnapshot("account-a", 12_000L, 3, "2026-01-01T00:00:00Z")
        val viewModel = viewModel(repository, ArrayDeque(listOf("request-a")))
        advanceUntilIdle()

        val state = viewModel.uiState.first { !it.loading }
        assertEquals("account-a", state.accountId)
        assertEquals(12_000L, state.snapshot?.balance)
        assertNull(state.pending)
        assertEquals(0, repository.topUps.size)
    }

    private fun viewModel(repository: FakeWalletRepository, ids: ArrayDeque<String>) = WalletViewModel(
        session = WalletSession("account-a", WalletRole.CUSTOMER, "token-a", "http://127.0.0.1/"),
        wallet = WalletUseCases(repository),
        newRequestId = { ids.removeFirst() }
    )

    private class FakeWalletRepository : WalletRepository {
        var snapshot = WalletSnapshot("account-a", 0L, 0, "2026-01-01T00:00:00Z")
        val pending = MutableStateFlow<PendingTopUp?>(null)
        val pendingByAccount = mutableMapOf<String, PendingTopUp>()
        val topUps = mutableListOf<Pair<String, Long>>()
        val failures = ArrayDeque<WalletProblem>()
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun wallet(session: WalletSession): WalletSnapshot {
            check(session.accountId == "account-a")
            return snapshot.copy(accountId = session.accountId)
        }

        override fun history(session: WalletSession) = kotlinx.coroutines.flow.flowOf(PagingData.empty<WalletTransaction>())

        override suspend fun topUp(session: WalletSession, requestId: String, amount: Long): WalletMutation {
            check(session.accountId == "account-a")
            topUps += requestId to amount
            gate?.await()
            val failure = failures.removeFirstOrNull()
            if (failure != null) throw WalletException(failure)
            snapshot = snapshot.copy(balance = snapshot.balance + amount, dataVersion = snapshot.dataVersion + 1)
            return WalletMutation(
                requestId,
                snapshot.serverTime,
                snapshot.dataVersion,
                snapshot.balance,
                WalletTransaction("tx-${topUps.size}", session.accountId, requestId, amount, WalletTransactionType.TOP_UP, WalletTransactionStatus.SUCCEEDED, snapshot.serverTime)
            )
        }

        override fun observePending(accountId: String): Flow<PendingTopUp?> =
            pending.filter { it == null || it.accountId == accountId }
        override suspend fun savePending(pendingTopUp: PendingTopUp) {
            pendingByAccount[pendingTopUp.accountId] = pendingTopUp
            if (pendingTopUp.accountId == "account-a") pending.value = pendingTopUp
        }
        override suspend fun clearPending(accountId: String, requestId: String) {
            if (pendingByAccount[accountId]?.requestId == requestId) pendingByAccount.remove(accountId)
            if (accountId == "account-a" && pending.value?.requestId == requestId) pending.value = null
        }
    }
}
