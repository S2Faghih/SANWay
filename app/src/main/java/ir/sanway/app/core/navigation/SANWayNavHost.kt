package ir.sanway.app.core.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ir.sanway.app.R
import ir.sanway.app.core.design.ComponentSize
import ir.sanway.app.core.design.Spacing
import ir.sanway.app.feature.restaurant.ui.FoodDemoButton
import ir.sanway.app.feature.restaurant.ui.foodDemoGraph
import ir.sanway.app.feature.ride.ui.RideRequestRoute
import ir.sanway.app.feature.settings.ui.SettingsRoute
import ir.sanway.app.feature.wallet.ui.WalletDemoButton
import ir.sanway.app.feature.wallet.ui.walletDemoGraph

const val FOUNDATION_ROUTE = "foundation"
const val SETTINGS_ROUTE = "settings"
const val RIDE_REQUEST_ROUTE = "ride-request"

@Composable
fun SANWayNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = FOUNDATION_ROUTE) {
        composable(FOUNDATION_ROUTE) {
            FoundationScreen(
                onOpenSettings = { navController.navigate(SETTINGS_ROUTE) },
                onOpenRide = { navController.navigate(RIDE_REQUEST_ROUTE) },
                navController = navController
            )
        }
        composable(SETTINGS_ROUTE) { SettingsRoute() }
        composable(RIDE_REQUEST_ROUTE) {
            RideRequestRoute(onExit = { navController.popBackStack() })
        }
        foodDemoGraph(navController)
        walletDemoGraph(navController)
    }
}

@Composable
private fun FoundationScreen(
    onOpenSettings: () -> Unit,
    onOpenRide: () -> Unit,
    navController: NavHostController
) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(Spacing.xl),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.sanway_brand_mark),
                contentDescription = null,
                modifier = Modifier.size(ComponentSize.brandIcon)
            )
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.brand_tagline),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = stringResource(R.string.foundation_message),
                modifier = Modifier.padding(top = Spacing.md),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onOpenSettings,
                modifier = Modifier.padding(top = Spacing.xl)
            ) {
                Text(stringResource(R.string.foundation_open_settings))
            }
            Button(onClick = onOpenRide) {
                Text(stringResource(R.string.foundation_open_ride))
            }
            FoodDemoButton(navController)
            WalletDemoButton(navController)
        }
    }
}
