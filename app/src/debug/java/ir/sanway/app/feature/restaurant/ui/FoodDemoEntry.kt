package ir.sanway.app.feature.restaurant.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import ir.sanway.app.R
import ir.sanway.app.core.design.Spacing
import ir.sanway.app.feature.restaurant.domain.FoodRole
import ir.sanway.app.feature.restaurant.domain.FoodSession

private const val DEMO_ROUTE = "food-demo"
private const val BASE_URL = "http://127.0.0.1:8787/api/v1/"
private data class DemoAccount(val label: Int, val session: FoodSession)
private val demoAccounts = listOf(
    DemoAccount(R.string.food_demo_customer_a, FoodSession("10000000-0000-4000-8000-000000000001", FoodRole.CUSTOMER, "sanway-demo-customer-a", BASE_URL)),
    DemoAccount(R.string.food_demo_customer_b, FoodSession("10000000-0000-4000-8000-000000000002", FoodRole.CUSTOMER, "sanway-demo-customer-b", BASE_URL)),
    DemoAccount(R.string.food_demo_owner_a, FoodSession("20000000-0000-4000-8000-000000000001", FoodRole.RESTAURANT, "sanway-demo-owner-a", BASE_URL)),
    DemoAccount(R.string.food_demo_owner_b, FoodSession("20000000-0000-4000-8000-000000000002", FoodRole.RESTAURANT, "sanway-demo-owner-b", BASE_URL))
)

@Composable
fun FoodDemoButton(navController: NavHostController) {
    Button(modifier = Modifier.padding(top = Spacing.xl), onClick = { navController.navigate(DEMO_ROUTE) }) { Text(stringResource(R.string.food_demo)) }
}

fun NavGraphBuilder.foodDemoGraph(navController: NavHostController) {
    composable(DEMO_ROUTE) {
        Scaffold { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(stringResource(R.string.food_demo_title), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.food_demo_info), style = MaterialTheme.typography.bodyMedium)
                demoAccounts.forEachIndexed { index, account ->
                    Button(modifier = Modifier.fillMaxWidth(), onClick = { navController.navigate("$DEMO_ROUTE/$index") }) {
                        Text(stringResource(account.label))
                    }
                }
                TextButton(onClick = { navController.popBackStack() }) { Text(stringResource(R.string.food_back)) }
            }
        }
    }
    composable("$DEMO_ROUTE/{index}") { entry ->
        val account = demoAccounts.getOrNull(entry.arguments?.getString("index")?.toIntOrNull() ?: -1)
        if (account == null) {
            TextButton(onClick = { navController.popBackStack() }) { Text(stringResource(R.string.food_back)) }
        } else FoodFeatureScreen(account.session, onExit = { navController.popBackStack() })
    }
}
