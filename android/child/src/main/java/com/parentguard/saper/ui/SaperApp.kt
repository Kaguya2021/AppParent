package com.parentguard.saper.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.parentguard.saper.ui.screens.FamilyNotesScreen
import com.parentguard.saper.ui.screens.OnboardingPairingScreen
import com.parentguard.saper.ui.screens.PermissionsWizardScreen
import com.parentguard.saper.ui.screens.TransparencyDashboardScreen
import com.parentguard.shared.R as SharedR
import com.parentguard.shared.theme.BlueAccent
import com.parentguard.shared.theme.NavyBackground
import com.parentguard.shared.theme.NavyCard
import com.parentguard.shared.theme.NavySurface
import com.parentguard.shared.theme.TextPrimary
import com.parentguard.shared.theme.TextSecondary

private enum class SaperTab(val route: String, val labelRes: Int) {
    CABINET("cabinet", SharedR.string.nav_cabinet),
    PERMISSIONS("permissions", SharedR.string.nav_permissions),
    NOTES("notes", SharedR.string.nav_notes)
}

@Composable
fun SaperApp() {
    var isPaired by remember { mutableStateOf(false) }

    if (!isPaired) {
        OnboardingPairingScreen(
            onPaired = { isPaired = true }
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = NavyBackground,
        bottomBar = {
            NavigationBar(containerColor = NavySurface) {
                SaperTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        SaperTab.CABINET -> Icons.Rounded.SpaceDashboard
                        SaperTab.PERMISSIONS -> Icons.Rounded.Security
                        SaperTab.NOTES -> Icons.Rounded.EditNote
                    }
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(SaperTab.CABINET.route) { saveState = true }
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
            startDestination = SaperTab.CABINET.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(SaperTab.CABINET.route) {
                TransparencyDashboardScreen(
                    onOpenPermissions = { navController.navigate(SaperTab.PERMISSIONS.route) },
                    onDisconnect = { isPaired = false }
                )
            }
            composable(SaperTab.PERMISSIONS.route) { PermissionsWizardScreen() }
            composable(SaperTab.NOTES.route) { FamilyNotesScreen() }
        }
    }
}
