package ir.sanway.app.feature.wallet.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import ir.sanway.app.R
import ir.sanway.app.core.design.Spacing
import ir.sanway.app.feature.wallet.domain.WalletSession
import ir.sanway.app.feature.wallet.domain.WalletProblem
import ir.sanway.app.feature.wallet.domain.WalletTransaction
import ir.sanway.app.feature.wallet.domain.WalletTransactionStatus
import ir.sanway.app.feature.wallet.domain.WalletTransactionType
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.text.DateFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@Composable
fun WalletRoute(
    session: WalletSession,
    onExit: () -> Unit,
    viewModel: WalletViewModel = koinViewModel(key = session.accountId) { parametersOf(session) }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val history = viewModel.history().collectAsLazyPagingItems()
    LaunchedEffect(state.historyGeneration) {
        if (state.historyGeneration > 0) history.refresh()
    }
    WalletScreen(
        state = state,
        history = history,
        onEvent = viewModel::onEvent,
        onExit = onExit
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    state: WalletUiState,
    history: androidx.paging.compose.LazyPagingItems<WalletTransaction>,
    onEvent: (WalletEvent) -> Unit,
    onExit: () -> Unit
) {
    val blocked = state.submitting || state.pending != null
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.wallet_title)) },
                navigationIcon = {
                    TextButton(onClick = onExit, modifier = Modifier.testTag("wallet-back")) {
                        Text(stringResource(R.string.wallet_back))
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).testTag("wallet-list"),
            contentPadding = PaddingValues(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            item {
                Text(stringResource(R.string.wallet_balance), style = MaterialTheme.typography.titleLarge)
                when {
                    state.loading && state.snapshot == null -> CircularProgressIndicator(Modifier.testTag("wallet-loading"))
                    state.snapshot == null -> WalletMessage(
                        text = stringResource(problemText(state.error)),
                        action = stringResource(R.string.wallet_retry),
                        onAction = { onEvent(WalletEvent.Retry) }
                    )
                    else -> Text(
                        text = stringResource(R.string.wallet_amount, formatToman(state.snapshot.balance)),
                        modifier = Modifier.testTag("wallet-balance"),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (state.pending != null) {
                item {
                    WalletMessage(
                        text = stringResource(R.string.wallet_pending, formatToman(state.pending.amount)),
                        action = stringResource(R.string.wallet_retry),
                        onAction = { onEvent(WalletEvent.Retry) },
                        tag = "wallet-pending"
                    )
                }
            }
            if (state.offline) {
                item { Text(stringResource(R.string.wallet_offline), color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("wallet-offline")) }
            } else if (state.error != null && state.snapshot != null && state.pending == null) {
                item { Text(stringResource(problemText(state.error)), color = MaterialTheme.colorScheme.error) }
            }
            item {
                OutlinedTextField(
                    value = state.amountInput,
                    onValueChange = { onEvent(WalletEvent.AmountChanged(it)) },
                    modifier = Modifier.fillMaxWidth().testTag("wallet-amount"),
                    enabled = !blocked,
                    label = { Text(stringResource(R.string.wallet_amount_label)) },
                    suffix = { Text(stringResource(R.string.wallet_unit)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Button(
                    onClick = { onEvent(WalletEvent.TopUp) },
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm).testTag("wallet-top-up"),
                    enabled = !blocked,
                    shape = MaterialTheme.shapes.large
                ) { Text(stringResource(R.string.wallet_top_up)) }
                if (state.submitting) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = Spacing.sm).testTag("wallet-submitting"))
            }
            item {
                HorizontalDivider()
                Text(stringResource(R.string.wallet_history), style = MaterialTheme.typography.titleLarge)
            }
            if (history.loadState.refresh is LoadState.Loading && history.itemCount == 0) {
                item { CircularProgressIndicator(Modifier.testTag("wallet-history-loading")) }
            }
            if (history.loadState.refresh is LoadState.Error && history.itemCount == 0) {
                item {
                    WalletMessage(
                        text = stringResource(R.string.wallet_history_error),
                        action = stringResource(R.string.wallet_retry),
                        onAction = history::retry
                    )
                }
            }
            if (history.loadState.refresh is LoadState.NotLoading && history.itemCount == 0) {
                item { Text(stringResource(R.string.wallet_history_empty), modifier = Modifier.testTag("wallet-history-empty")) }
            }
            items(count = history.itemCount, key = history.itemKey { it.id }) { index ->
                history[index]?.let { TransactionRow(it) }
            }
            if (history.loadState.append is LoadState.Loading) item { CircularProgressIndicator() }
            if (history.loadState.append is LoadState.Error) {
                item { OutlinedButton(onClick = history::retry, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.wallet_retry)) } }
            }
            if (history.loadState.append.endOfPaginationReached && history.itemCount > 0) {
                item { Text(stringResource(R.string.wallet_history_end), modifier = Modifier.testTag("wallet-history-end")) }
            }
        }
    }
}

@Composable
private fun TransactionRow(transaction: WalletTransaction) {
    Column(Modifier.fillMaxWidth().testTag("wallet-transaction"), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(typeText(transaction.type)), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.wallet_amount, formatToman(transaction.amount)), style = MaterialTheme.typography.bodyLarge)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(transaction.createdAt), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(statusText(transaction.status)), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun WalletMessage(text: String, action: String, onAction: () -> Unit, tag: String = "wallet-message") {
    Column(Modifier.testTag(tag), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(text)
        OutlinedButton(onClick = onAction) { Text(action) }
    }
}

private fun problemText(problem: WalletProblem?) = when (problem) {
    WalletProblem.OFFLINE -> R.string.wallet_offline
    WalletProblem.INVALID_INPUT -> R.string.wallet_invalid_amount
    WalletProblem.UNAUTHORIZED, WalletProblem.FORBIDDEN -> R.string.wallet_forbidden
    else -> R.string.wallet_error
}

private fun typeText(type: WalletTransactionType) = when (type) {
    WalletTransactionType.TOP_UP -> R.string.wallet_type_top_up
    WalletTransactionType.DEBIT -> R.string.wallet_type_debit
}

private fun statusText(status: WalletTransactionStatus) = when (status) {
    WalletTransactionStatus.SUCCEEDED -> R.string.wallet_status_succeeded
    WalletTransactionStatus.FAILED -> R.string.wallet_status_failed
}

private fun formatToman(amount: Long): String = NumberFormat.getIntegerInstance(Locale.getDefault()).format(amount)

private fun formatTime(value: String): String = runCatching {
    val normalized = if (value.endsWith("Z") && value.substringBefore('Z').contains('.')) value
        else value.removeSuffix("Z") + ".000Z"
    val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    val parsed = parser.parse(normalized) ?: return@runCatching value
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM, Locale.getDefault()).format(parsed)
}.getOrDefault(value)
