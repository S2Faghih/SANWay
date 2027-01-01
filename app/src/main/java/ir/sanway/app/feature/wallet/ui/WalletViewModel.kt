package ir.sanway.app.feature.wallet.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import ir.sanway.app.feature.wallet.domain.WalletSession
import ir.sanway.app.feature.wallet.domain.PendingTopUp
import ir.sanway.app.feature.wallet.domain.WalletException
import ir.sanway.app.feature.wallet.domain.WalletProblem
import ir.sanway.app.feature.wallet.domain.WalletSnapshot
import ir.sanway.app.feature.wallet.domain.WalletTransaction
import ir.sanway.app.feature.wallet.domain.WalletUseCases
import ir.sanway.app.feature.wallet.domain.parseTopUpAmount
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class WalletUiState(
    val accountId: String,
    val amountInput: String = "",
    val snapshot: WalletSnapshot? = null,
    val pending: PendingTopUp? = null,
    val loading: Boolean = true,
    val submitting: Boolean = false,
    val offline: Boolean = false,
    val error: WalletProblem? = null,
    val historyGeneration: Long = 0
)

sealed interface WalletEvent {
    data class AmountChanged(val value: String) : WalletEvent
    data object TopUp : WalletEvent
    data object Retry : WalletEvent
}

sealed interface WalletEffect {
    data object Completed : WalletEffect
    data class Failed(val problem: WalletProblem) : WalletEffect
}

class WalletViewModel(
    private val session: WalletSession,
    private val wallet: WalletUseCases,
    private val newRequestId: () -> String = { UUID.randomUUID().toString() }
) : ViewModel() {
    private val _uiState = MutableStateFlow(WalletUiState(accountId = session.accountId))
    val uiState = _uiState.asStateFlow()
    private val _effects = MutableSharedFlow<WalletEffect>(extraBufferCapacity = 4)
    val effects = _effects.asSharedFlow()
    private var submitJob: Job? = null
    private var started = false
    private var storedPending: PendingTopUp? = null

    init {
        wallet.observePending(session.accountId)
            .onEach { pending ->
                storedPending = pending
                _uiState.update { it.copy(pending = pending) }
                if (pending != null && !started) resolve(pending)
            }
            .launchIn(viewModelScope)
        refresh()
    }

    fun history(): Flow<PagingData<WalletTransaction>> = wallet.history(session)

    fun onEvent(event: WalletEvent) {
        when (event) {
            is WalletEvent.AmountChanged -> _uiState.update {
                if (it.submitting || it.pending != null) it else it.copy(amountInput = event.value.take(12))
            }
            WalletEvent.TopUp -> startNewTopUp()
            WalletEvent.Retry -> {
                val pending = storedPending
                if (pending != null) resolve(pending) else refresh()
            }
        }
    }

    private fun startNewTopUp() {
        val state = _uiState.value
        if (state.submitting || state.pending != null || submitJob?.isActive == true) return
        val amount = try {
            parseTopUpAmount(state.amountInput)
        } catch (error: WalletException) {
            _uiState.update { it.copy(error = error.problem) }
            _effects.tryEmit(WalletEffect.Failed(error.problem))
            return
        }
        resolve(PendingTopUp(session.accountId, newRequestId(), amount))
    }

    private fun resolve(pending: PendingTopUp) {
        if (pending.accountId != session.accountId || submitJob?.isActive == true) return
        started = true
        val operation = Job(viewModelScope.coroutineContext[Job])
        submitJob = operation
        viewModelScope.launch(operation) {
            _uiState.update { it.copy(submitting = true, error = null, offline = false) }
            try {
                wallet.savePending(pending)
                val result = wallet.topUp(session, pending.requestId, pending.amount)
                wallet.clearPending(session.accountId, pending.requestId)
                _uiState.update {
                    it.copy(
                        snapshot = WalletSnapshot(result.transaction.accountId, result.balance, result.dataVersion, result.serverTime),
                        amountInput = "",
                        submitting = false,
                        offline = false,
                        error = null,
                        historyGeneration = it.historyGeneration + 1
                    )
                }
                _effects.tryEmit(WalletEffect.Completed)
            } catch (error: WalletException) {
                val definitive = error.problem != WalletProblem.OFFLINE && error.problem != WalletProblem.CONFLICT_RETRY
                if (definitive) wallet.clearPending(session.accountId, pending.requestId)
                _uiState.update { it.copy(submitting = false, offline = error.problem == WalletProblem.OFFLINE, error = error.problem) }
                _effects.tryEmit(WalletEffect.Failed(error.problem))
            } finally {
                if (submitJob === operation) submitJob = null
            }
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null, offline = false) }
            try {
                val snapshot = wallet.wallet(session)
                if (snapshot.accountId != session.accountId) throw WalletException(WalletProblem.FORBIDDEN)
                _uiState.update { it.copy(snapshot = snapshot, loading = false, offline = false, error = null) }
            } catch (error: WalletException) {
                _uiState.update {
                    it.copy(loading = false, offline = error.problem == WalletProblem.OFFLINE, error = error.problem)
                }
            }
        }
    }
}
