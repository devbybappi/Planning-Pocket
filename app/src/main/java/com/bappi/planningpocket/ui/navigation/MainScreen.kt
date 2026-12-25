package com.bappi.planningpocket.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.ui.home.HomeScreen
import com.bappi.planningpocket.ui.calendar.CalendarScreen
import com.bappi.planningpocket.ui.goals.GoalsScreen
import com.bappi.planningpocket.ui.notes.NotesScreen
import com.bappi.planningpocket.ui.settings.SettingsScreen
import com.bappi.planningpocket.ui.theme.PlanningPocketTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainScreen(onAddTransaction: (TransactionType) -> Unit, onTransactionClick: (String) -> Unit, onHistoryClick: () -> Unit) {
    val tabController = rememberNavController()
    val backStackEntry by tabController.currentBackStackEntryAsState()
    val selectedTab = MainTab.entries.firstOrNull {
        it.route == backStackEntry?.destination?.route
    } ?: MainTab.HOME
    var quickAddOpen by rememberSaveable { mutableStateOf(false) }
    var createGoal by rememberSaveable { mutableStateOf(false) }
    var createNote by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            CurvedBottomBar(
                selected = selectedTab,
                onSelect = { tab ->
                    if (tab != selectedTab) {
                        tabController.navigate(tab.route) {
                            popUpTo(tabController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = selectedTab != MainTab.MORE,
                enter = fadeIn(tween(160)) + scaleIn(tween(200), initialScale = 0.84f),
                exit = fadeOut(tween(120)) + scaleOut(tween(140), targetScale = 0.84f),
            ) {
                FloatingActionButton(
                    onClick = {
                        when (selectedTab) {
                            MainTab.GOALS -> createGoal = true
                            MainTab.NOTES -> createNote = true
                            MainTab.MORE -> Unit
                            else -> quickAddOpen = true
                        }
                    },
                    shape = if (selectedTab == MainTab.GOALS) androidx.compose.foundation.shape.CircleShape else MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    val action = when (selectedTab) {
                        MainTab.GOALS -> R.string.goal_create
                        MainTab.NOTES -> R.string.note_create
                        else -> R.string.add_transaction
                    }
                    Icon(Icons.Filled.Add, contentDescription = stringResource(action))
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = tabController,
            startDestination = MainTab.HOME.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize(),
            enterTransition = { fadeIn(tween(210)) },
            exitTransition = { fadeOut(tween(130)) },
        ) {
            MainTab.entries.forEach { tab ->
                composable(tab.route) {
                    when (tab) {
                        MainTab.HOME -> HomeScreen(onHistoryClick = onHistoryClick, onTransactionClick = onTransactionClick)
                        MainTab.CALENDAR -> CalendarScreen(onTransactionClick = onTransactionClick)
                        MainTab.NOTES -> NotesScreen(createNote, onCreateHandled = { createNote = false })
                        MainTab.GOALS -> GoalsScreen(createGoal, onCreateHandled = { createGoal = false }, onNavigate = { destination ->
                            tabController.navigate(destination.route) {
                                popUpTo(tabController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        })
                        MainTab.MORE -> SettingsScreen(onHistory = onHistoryClick)
                    }
                }
            }
        }
    }

    if (quickAddOpen) {
        ModalBottomSheet(
            onDismissRequest = { quickAddOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = PlanningPocketTheme.extendedShapes.bottomSheet,
        ) {
            Text(
                text = stringResource(R.string.add_transaction),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Column(Modifier.padding(top = 8.dp, bottom = 16.dp)) {
                listOf(
                    TransactionType.EXPENSE to R.string.add_expense,
                    TransactionType.INCOME to R.string.add_income,
                ).forEach { (type, label) ->
                    ListItem(
                        headlineContent = { Text(stringResource(label)) },
                        trailingContent = { Icon(Icons.AutoMirrored.Outlined.ArrowForward, null) },
                        modifier = Modifier.fillMaxWidth().clickable {
                            quickAddOpen = false
                            onAddTransaction(type)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PendingTabScreen(tab: MainTab) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = stringResource(tab.label),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(16.dp),
        )
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.nav_feature_coming_soon),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
