package uz.muzaffariy.btstask.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import uz.muzaffariy.btstask.presentation.feature.orderlist.OrderListRoute
import uz.muzaffariy.btstask.resources.Res
import uz.muzaffariy.btstask.resources.create_order_title
import uz.muzaffariy.btstask.resources.order_details_title

/** Switches tabs without stacking them and restores each tab's saved state. */
internal fun NavController.navigateToTopLevel(tab: TopLevelDestination) {
    navigate(tab.destination) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
internal fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = OrderListDestination,
        modifier = modifier,
    ) {
        composable<OrderListDestination> {
            OrderListRoute(onOpenOrder = { navController.navigate(OrderDetailsDestination(it)) })
        }
        composable<CreateOrderDestination> { PlaceholderScreen(Res.string.create_order_title) }
        composable<OrderDetailsDestination> { PlaceholderScreen(Res.string.order_details_title) }
    }
}

// Placeholder: replaced by the real screens in later stages.
@Composable
private fun PlaceholderScreen(title: StringResource) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = stringResource(title), style = MaterialTheme.typography.titleLarge)
    }
}
