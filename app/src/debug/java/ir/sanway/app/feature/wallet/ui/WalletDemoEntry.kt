package ir.sanway.app.feature.wallet.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import ir.sanway.app.R
import ir.sanway.app.core.design.Spacing
import ir.sanway.app.feature.wallet.domain.WalletRole
import ir.sanway.app.feature.wallet.domain.WalletSession

private const val DEMO_ROUTE = "wallet-demo"

/** Debug-only. Tests can point this at a local proxy before a session is opened. */
object WalletDemoConfig {
    const val DEFAULT_BASE_URL = "http://127.0.0.1:8787/api/v1/"
    @Volatile var baseUrl: String = DEFAULT_BASE_URL
}

private data class DemoAccount(val label: Int, val accountId: String, val role: WalletRole, val token: String)

private val demoAccounts = listOf(
    DemoAccount(R.string.food_demo_customer_a, "10000000-0000-4000-8000-000000000001", WalletRole.CUSTOMER, "sanway-demo-customer-a"),
    DemoAccount(R.string.wallet_demo_driver, "50000000-0000-4000-8000-000000000001", WalletRole.DRIVER, "sanway-demo-driver-a"),
    DemoAccount(R.string.food_demo_owner_a, "20000000-0000-4000-8000-000000000001", WalletRole.RESTAURANT, "sanway-demo-owner-a"),
    DemoAccount(R.string.wallet_demo_courier, "60000000-0000-4000-8000-000000000001", WalletRole.COURIER, "sanway-demo-courier-a")
)

@Composable
fun WalletDemoButton(navController: NavHostController) {
    Button(modifier = Modifier.padding(top = Spacing.md), onClick = { navController.navigate(DEMO_ROUTE) }) {
        Text(stringResource(R.string.wallet_demo))
    }
}

fun NavGraphBuilder.walletDemoGraph(navController: NavHostController) {
    composable(DEMO_ROUTE) {
        Scaffold { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Text(stringResource(R.string.wallet_demo_title), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.wallet_demo_info), style = MaterialTheme.typography.bodyMedium)
                demoAccounts.forEachIndexed { index, account ->
                    Button(modifier = Modifier.fillMaxWidth(), onClick = { navController.navigate("$DEMO_ROUTE/$index") }) {
                        Text(stringResource(account.label))
                    }
                }
                TextButton(onClick = { navController.popBackStack() }) { Text(stringResource(R.string.wallet_back)) }
            }
        }
    }
    composable("$DEMO_ROUTE/{index}") { entry ->
        val account = demoAccounts.getOrNull(entry.arguments?.getString("index")?.toIntOrNull() ?: -1)
        if (account == null) {
            TextButton(onClick = { navController.popBackStack() }) { Text(stringResource(R.string.wallet_back)) }
        } else {
            WalletRoute(
                WalletSession(account.accountId, account.role, account.token, WalletDemoConfig.baseUrl),
                onExit = { navController.popBackStack() }
            )
        }
    }
}
