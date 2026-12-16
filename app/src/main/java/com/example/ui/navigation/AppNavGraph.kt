package com.example.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.range.RangeSelectScreen
import com.example.ui.range.RangeSelectViewModel
import com.example.ui.reminder.ReminderScreen
import com.example.ui.reminder.ReminderViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.training.TrainingScreen
import com.example.ui.training.TrainingViewModel

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Reminder : Screen("reminder")
    object Settings : Screen("settings")
    object RangeSelect : Screen("range_select?rangeId={rangeId}&pagesOnly={pagesOnly}") {
        fun createRoute(rangeId: Long? = null, pagesOnly: Boolean = false): String {
            val id = rangeId ?: -1L
            return "range_select?rangeId=$id&pagesOnly=$pagesOnly"
        }
    }
    object Training : Screen("training?mode={mode}&shuffle={shuffle}&surah={surah}&ayah={ayah}") {
        fun createRoute(
            mode: String = "ayahs",
            shuffle: Boolean = false,
            surah: Int = -1,
            ayah: Int = -1
        ) = "training?mode=$mode&shuffle=$shuffle&surah=$surah&ayah=$ayah"
    }
}

@Composable
fun AppNavGraph(
    settingsViewModel: SettingsViewModel,
    isDarkTheme: Boolean = false,
    notificationTarget: Pair<Int, Int>? = null,
    onNotificationConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(notificationTarget) {
        if (notificationTarget != null) {
            navController.navigate(
                Screen.Training.createRoute(
                    mode = "ayahs",
                    shuffle = false,
                    surah = notificationTarget.first,
                    ayah = notificationTarget.second
                )
            ) {
                popUpTo(Screen.Home.route)
            }
            onNotificationConsumed()
        }
    }

    // Focus mode: hide bottom navigation bar during training and range selection (FR-31)
    val showBottomBar = currentRoute == Screen.Home.route ||
        currentRoute == Screen.Reminder.route ||
        currentRoute == Screen.Settings.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = if (showBottomBar) ScaffoldDefaults.contentWindowInsets else WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 0.dp
                ) {
                    val isHome = currentRoute == Screen.Home.route
                    NavigationBarItem(
                        icon = {
                            Icon(
                                if (isHome) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                                contentDescription = "التدريب"
                            )
                        },
                        label = { Text("التدريب") },
                        selected = isHome,
                        onClick = {
                            if (!isHome) {
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(Screen.Home.route) { inclusive = true }
                                }
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_tab_training")
                    )

                    val isReminder = currentRoute == Screen.Reminder.route
                    NavigationBarItem(
                        icon = {
                            Icon(
                                if (isReminder) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                contentDescription = "التذكير"
                            )
                        },
                        label = { Text("التذكير") },
                        selected = isReminder,
                        onClick = {
                            if (!isReminder) {
                                navController.navigate(Screen.Reminder.route) {
                                    popUpTo(Screen.Home.route)
                                }
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_tab_reminder")
                    )

                    val isSettings = currentRoute == Screen.Settings.route
                    NavigationBarItem(
                        icon = {
                            Icon(
                                if (isSettings) Icons.Filled.Settings else Icons.Outlined.Settings,
                                contentDescription = "الإعدادات"
                            )
                        },
                        label = { Text("الإعدادات") },
                        selected = isSettings,
                        onClick = {
                            if (!isSettings) {
                                navController.navigate(Screen.Settings.route) {
                                    popUpTo(Screen.Home.route)
                                }
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_tab_settings")
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                val vm: HomeViewModel = viewModel()
                HomeScreen(
                    viewModel = vm,
                    onStartTraining = { mode, shuffle ->
                        navController.navigate(Screen.Training.createRoute(mode = mode, shuffle = shuffle))
                    },
                    onEditRange = { rangeId ->
                        navController.navigate(Screen.RangeSelect.createRoute(rangeId = rangeId, pagesOnly = false))
                    }
                )
            }

            composable(Screen.Reminder.route) {
                val vm: ReminderViewModel = viewModel()
                ReminderScreen(viewModel = vm)
            }

            composable(Screen.Settings.route) {
                SettingsScreen(viewModel = settingsViewModel)
            }

            composable(
                route = Screen.RangeSelect.route,
                arguments = listOf(
                    navArgument("rangeId") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("pagesOnly") { type = NavType.BoolType; defaultValue = false }
                )
            ) { backStackEntry ->
                val rangeIdArg = backStackEntry.arguments?.getLong("rangeId") ?: -1L
                val pagesOnly = backStackEntry.arguments?.getBoolean("pagesOnly") ?: false
                val rangeId = if (rangeIdArg == -1L) null else rangeIdArg
                val vm: RangeSelectViewModel = viewModel()
                RangeSelectScreen(
                    viewModel = vm,
                    rangeId = rangeId,
                    pagesOnlyMode = pagesOnly,
                    onBack = { switchToPages ->
                        if (pagesOnly && switchToPages) {
                            navController.navigate(Screen.Training.createRoute(mode = "pages", shuffle = false)) {
                                popUpTo(Screen.Home.route)
                            }
                        } else {
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(
                route = Screen.Training.route,
                arguments = listOf(
                    navArgument("mode") { type = NavType.StringType; defaultValue = "ayahs" },
                    navArgument("shuffle") { type = NavType.BoolType; defaultValue = false },
                    navArgument("surah") { type = NavType.IntType; defaultValue = -1 },
                    navArgument("ayah") { type = NavType.IntType; defaultValue = -1 }
                )
            ) { backStackEntry ->
                val mode = backStackEntry.arguments?.getString("mode") ?: "ayahs"
                val shuffle = backStackEntry.arguments?.getBoolean("shuffle") ?: false
                val surah = backStackEntry.arguments?.getInt("surah") ?: -1
                val ayah = backStackEntry.arguments?.getInt("ayah") ?: -1
                val specificVerse = if (surah > 0 && ayah > 0) Pair(surah, ayah) else null
                val vm: TrainingViewModel = viewModel()
                TrainingScreen(
                    viewModel = vm,
                    initialMode = mode,
                    startWithShuffle = shuffle,
                    specificVerse = specificVerse,
                    isDarkTheme = isDarkTheme,
                    onNavigateToPagesPicker = {
                        navController.navigate(Screen.RangeSelect.createRoute(rangeId = null, pagesOnly = true))
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
