package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.screens.*
import com.example.ui.viewmodel.HabitFlowViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: HabitFlowViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val isDark by viewModel.isDarkMode.collectAsStateWithLifecycle()
            val themeMode by viewModel.visualTheme.collectAsStateWithLifecycle()

            MyApplicationTheme(darkTheme = isDark, visualTheme = themeMode) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            NavigationBarItem(
                                selected = currentRoute == "dashboard",
                                onClick = {
                                    if (currentRoute != "dashboard") {
                                        navController.navigate("dashboard") {
                                            popUpTo("dashboard") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                label = { Text("Dashboard", fontSize = 10.sp) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.GridView,
                                        contentDescription = "Dashboard"
                                    )
                                },
                                modifier = Modifier.testTag("nav_dashboard")
                            )

                            NavigationBarItem(
                                selected = currentRoute == "habits",
                                onClick = {
                                    if (currentRoute != "habits") {
                                        navController.navigate("habits") {
                                            popUpTo("dashboard") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                label = { Text("Habits", fontSize = 10.sp) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Loop,
                                        contentDescription = "Habits"
                                    )
                                },
                                modifier = Modifier.testTag("nav_habits")
                            )

                            NavigationBarItem(
                                selected = currentRoute == "todos",
                                onClick = {
                                    if (currentRoute != "todos") {
                                        navController.navigate("todos") {
                                            popUpTo("dashboard") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                label = { Text("Tasks", fontSize = 10.sp) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.FormatListBulleted,
                                        contentDescription = "Tasks"
                                    )
                                },
                                modifier = Modifier.testTag("nav_todos")
                            )

                            NavigationBarItem(
                                selected = currentRoute == "statistics",
                                onClick = {
                                    if (currentRoute != "statistics") {
                                        navController.navigate("statistics") {
                                            popUpTo("dashboard") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                label = { Text("Analytics", fontSize = 10.sp) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Analytics,
                                        contentDescription = "Analytics"
                                    )
                                },
                                modifier = Modifier.testTag("nav_statistics")
                            )

                            NavigationBarItem(
                                selected = currentRoute == "settings",
                                onClick = {
                                    if (currentRoute != "settings") {
                                        navController.navigate("settings") {
                                            popUpTo("dashboard") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                label = { Text("Settings", fontSize = 10.sp) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Settings"
                                    )
                                },
                                modifier = Modifier.testTag("nav_settings")
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "dashboard",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable("dashboard") {
                            DashboardScreen(viewModel = viewModel)
                        }
                        composable("habits") {
                            HabitsScreen(viewModel = viewModel)
                        }
                        composable("todos") {
                            TodoScreen(viewModel = viewModel)
                        }
                        composable("statistics") {
                            StatisticsScreen(viewModel = viewModel)
                        }
                        composable("settings") {
                            SettingsScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}
