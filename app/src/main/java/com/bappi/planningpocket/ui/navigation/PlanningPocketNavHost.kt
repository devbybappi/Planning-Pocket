package com.bappi.planningpocket.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bappi.planningpocket.ui.onboarding.OnboardingScreen
import com.bappi.planningpocket.ui.splash.SplashScreen
import com.bappi.planningpocket.ui.transaction.TransactionHistoryScreen
import com.bappi.planningpocket.ui.transaction.TransactionDetailScreen
import com.bappi.planningpocket.ui.transaction.TransactionFormScreen
import com.bappi.planningpocket.ui.transaction.TransactionTypeArgument

// Route constants — reference these everywhere instead of hardcoded strings.
object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val ADD_TRANSACTION = "add_transaction"
    const val TRANSACTION_DETAIL = "transaction_detail"
    const val EDIT_TRANSACTION = "edit_transaction"
    const val TRANSACTION_HISTORY = "transaction_history"
}

@Composable
fun PlanningPocketNavHost(
    navController: NavHostController = rememberNavController(),
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val onboarding = androidx.compose.runtime.remember(context) {
        context.getSharedPreferences("onboarding_state", android.content.Context.MODE_PRIVATE)
    }
    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
        enterTransition = { fadeIn(tween(220)) },
        exitTransition = { fadeOut(tween(150)) },
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(
                onSplashFinished = {
                    val destination = if (onboarding.getBoolean("seen", false)) Routes.HOME else Routes.ONBOARDING
                    navController.navigate(destination) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onFinished = {
                    onboarding.edit().putBoolean("seen", true).apply()
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        mainRoutes(navController)
    }
}

private fun androidx.navigation.NavGraphBuilder.mainRoutes(navController: NavHostController) {
    composable(Routes.HOME) {
        MainScreen(
            onHistoryClick = { navController.navigate(Routes.TRANSACTION_HISTORY) },
            onTransactionClick = { id -> navController.navigate("${Routes.TRANSACTION_DETAIL}/$id") },
            onAddTransaction = { type ->
                navController.navigate("${Routes.ADD_TRANSACTION}/${type.name}") {
                    launchSingleTop = true
                }
            },
        )
    }

    composable(Routes.TRANSACTION_HISTORY) {
        TransactionHistoryScreen(
            onBack = { navController.popBackStack() },
            onOpen = { id -> navController.navigate("${Routes.TRANSACTION_DETAIL}/$id") },
        )
    }
    composable(
        route = "${Routes.TRANSACTION_DETAIL}/{transactionId}",
        arguments = listOf(navArgument("transactionId") { type = NavType.StringType }),
    ) {
        TransactionDetailScreen(
            onBack = { navController.popBackStack() },
            onEdit = { id, type ->
                navController.navigate("${Routes.EDIT_TRANSACTION}/${type.name}/$id")
            },
        )
    }
    composable(
        route = "${Routes.EDIT_TRANSACTION}/{$TransactionTypeArgument}/{transactionId}",
        arguments = listOf(
            navArgument(TransactionTypeArgument) { type = NavType.StringType },
            navArgument("transactionId") { type = NavType.StringType },
        ),
    ) {
        TransactionFormScreen(onClosed = { navController.popBackStack() })
    }
    composable(
        route = "${Routes.ADD_TRANSACTION}/{$TransactionTypeArgument}",
        arguments = listOf(navArgument(TransactionTypeArgument) { type = NavType.StringType }),
    ) {
        TransactionFormScreen(onClosed = { navController.popBackStack() })
    }
}
