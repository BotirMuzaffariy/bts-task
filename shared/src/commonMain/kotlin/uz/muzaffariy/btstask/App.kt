package uz.muzaffariy.btstask

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import uz.muzaffariy.btstask.presentation.designsystem.BtsTheme
import uz.muzaffariy.btstask.presentation.navigation.AppNavHost
import uz.muzaffariy.btstask.presentation.navigation.BtsBottomBar
import uz.muzaffariy.btstask.presentation.navigation.isTopLevel
import uz.muzaffariy.btstask.presentation.navigation.navigateToTopLevel

/** Root composable shared by Android and iOS: theme, bottom bar and navigation host. */
@Composable
fun App() {
    BtsTheme {
        val navController = rememberNavController()
        val currentDestination = navController.currentBackStackEntryAsState().value?.destination
        // Each screen handles the system bar insets itself (its own top bar or a full-screen map), so the
        // root Scaffold only reserves room for the bottom bar; otherwise nested Scaffolds pad twice.
        Scaffold(
            contentWindowInsets = WindowInsets(0),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (isTopLevel(currentDestination)) {
                    BtsBottomBar(
                        currentDestination = currentDestination,
                        onTabSelected = navController::navigateToTopLevel,
                    )
                }
            },
        ) { innerPadding ->
            // Consuming the bottom bar padding keeps imePadding below from adding the bar height twice.
            AppNavHost(
                navController = navController,
                modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
            )
        }
    }
}
