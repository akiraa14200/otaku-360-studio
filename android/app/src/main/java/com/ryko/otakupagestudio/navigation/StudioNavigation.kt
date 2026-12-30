package com.ryko.otakupagestudio.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ryko.otakupagestudio.ui.screens.StudioHomeScreen

private data class StudioDestination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val destinations = listOf(
    StudioDestination("daily", "Daily", Icons.Default.EditNote),
    StudioDestination("weekly", "Weekly", Icons.Default.ViewWeek),
    StudioDestination("cover", "Cover", Icons.Default.MenuBook),
    StudioDestination("source", "Source", Icons.Default.Explore),
    StudioDestination("assets", "Assets", Icons.Default.Collections),
    StudioDestination("settings", "Settings", Icons.Default.Settings)
)

@Composable
fun StudioNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                destinations.forEach { destination ->
                    val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "daily",
            modifier = Modifier.padding(padding)
        ) {
            destinations.forEach { destination ->
                composable(destination.route) {
                    StudioHomeScreen(
                        title = when (destination.route) {
                            "daily" -> "Daily Studio"
                            "weekly" -> "Weekly Studio"
                            "cover" -> "Cover Studio"
                            "source" -> "Source"
                            "assets" -> "Assets"
                            else -> "Settings"
                        },
                        section = destination.route
                    )
                }
            }
        }
    }
}
