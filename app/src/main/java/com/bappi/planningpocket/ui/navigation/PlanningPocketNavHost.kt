package com.bappi.planningpocket.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bappi.planningpocket.data.auth.AuthProvider
import com.bappi.planningpocket.ui.auth.AuthScreen
import com.bappi.planningpocket.ui.auth.ForgotPasswordScreen
import com.bappi.planningpocket.ui.auth.VerifyEmailScreen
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
    const val AUTH = "auth"
    const val FORGOT_PASSWORD = "forgot_password"
    const val VERIFY_EMAIL = "verify_email"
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
    ) {
        composable(Routes.SPLASH) {
            SplashScreen(
                onSplashFinished = {
                    // Keep unverified accounts at verification and remember onboarding.
                    val user = AuthProvider.repository.currentUser
                    val destination =
                        when {
                            user?.isEmailVerified == true -> Routes.HOME
                            user != null -> Routes.VERIFY_EMAIL
                            onboarding.getBoolean("seen", false) -> Routes.AUTH
                            else -> Routes.ONBOARDING
                        }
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
                    navController.navigate(Routes.AUTH) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.AUTH) {
            AuthScreen(
                onAuthenticated = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.AUTH) { inclusive = true }
                    }
                },
                onNeedsEmailVerification = {
                    navController.navigate(Routes.VERIFY_EMAIL) {
                        popUpTo(Routes.AUTH) { inclusive = true }
                    }
                },
                onForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) },
            )
        }

        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.VERIFY_EMAIL) {
            VerifyEmailScreen(
                onVerified = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.VERIFY_EMAIL) { inclusive = true }
                    }
                },
                onUseDifferentEmail = {
                    navController.navigate(Routes.AUTH) {
                        popUpTo(Routes.VERIFY_EMAIL) { inclusive = true }
                    }
                },
            )
        }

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
}

// ---------------------------------------------------------------------------
// TODO (later):
//  - Remember that onboarding was already seen (DataStore flag) so returning,
//    signed-out users go straight to login.
//  - With Firebase, AuthProvider.repository.currentUser survives restarts, so
//    signed-in users will skip everything and land on Home automatically.
// ---------------------------------------------------------------------------
