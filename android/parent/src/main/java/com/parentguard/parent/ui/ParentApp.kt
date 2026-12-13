package com.parentguard.parent.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.parentguard.parent.ui.screens.ActivityStatsScreen
import com.parentguard.parent.ui.screens.AlertsAndCommsScreen
import com.parentguard.parent.ui.screens.FamilyPairingScreen
import com.parentguard.parent.ui.screens.LiveMapScreen
import com.parentguard.shared.R as SharedR
import com.parentguard.shared.theme.BlueAccent
import com.parentguard.shared.theme.NavyBackground
import com.parentguard.shared.theme.NavyCard
import com.parentguard.shared.theme.NavySurface
import com.parentguard.shared.theme.TextPrimary
import com.parentguard.shared.theme.TextSecondary

private enum class ParentTab(val route: String, val labelRes: Int) {
    MAP("map", SharedR.string.nav_map),
    ACTIVITY("activity", SharedR.string.nav_activity),
    ALERTS("alerts", SharedR.string.nav_alerts),
    FAMILY("family", SharedR.string.nav_family)
}

@Composable
fun ParentApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = NavyBackground,
        bottomBar = {
            NavigationBar(containerColor = NavySurface) {
                ParentTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        ParentTab.MAP -> Icons.Rounded.Map
                        ParentTab.ACTIVITY -> Icons.Rounded.BarChart
                        ParentTab.ALERTS -> Icons.Rounded.NotificationsActive
                        ParentTab.FAMILY -> Icons.Rounded.FamilyRestroom
                    }
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(ParentTab.MAP.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(icon, contentDescription = null) },
                        label = { Text(stringResource(tab.labelRes)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BlueAccent,
                            selectedTextColor = TextPrimary,
                            indicatorColor = NavyCard,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ParentTab.MAP.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(ParentTab.MAP.route) { LiveMapScreen() }
            composable(ParentTab.ACTIVITY.route) { ActivityStatsScreen() }
            composable(ParentTab.ALERTS.route) { AlertsAndCommsScreen() }
            composable(ParentTab.FAMILY.route) { FamilyPairingScreen() }
        }
    }
}
