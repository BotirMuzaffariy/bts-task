package uz.muzaffariy.btstask.presentation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import uz.muzaffariy.btstask.presentation.feature.createorder.CreateOrderRoute
import uz.muzaffariy.btstask.presentation.feature.orderdetails.OrderDetailsRoute
import uz.muzaffariy.btstask.presentation.feature.orderlist.OrderListRoute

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
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
        predictivePopEnterTransition = { EnterTransition.None },
        predictivePopExitTransition = { ExitTransition.None },
    ) {
        composable<OrderListDestination> {
            OrderListRoute(onOpenOrder = { navController.navigate(OrderDetailsDestination(it)) })
        }
        composable<CreateOrderDestination> {
            CreateOrderRoute(onNavigateToOrderList = { navController.navigateToTopLevel(TopLevelDestination.HOME) })
        }
        composable<OrderDetailsDestination> { backStackEntry ->
            val orderId = backStackEntry.toRoute<OrderDetailsDestination>().orderId
            OrderDetailsRoute(
                onNavigateBack = { navController.popBackStack() },
                viewModel = koinViewModel { parametersOf(orderId) },
            )
        }
    }
}
