package com.openwatch.connect.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.openwatch.connect.data.AppContainer
import com.openwatch.connect.ui.screens.ConsoleScreen
import com.openwatch.connect.ui.screens.DashboardScreen
import com.openwatch.connect.ui.screens.DevicesScreen
import com.openwatch.connect.ui.screens.FeatureHubScreen
import com.openwatch.connect.ui.screens.HomeScreen
import com.openwatch.connect.ui.screens.MonitorScreen
import com.openwatch.connect.ui.screens.ScanScreen
import com.openwatch.connect.ui.screens.SettingsScreen
import com.openwatch.connect.viewmodel.ConsoleViewModel
import com.openwatch.connect.viewmodel.DashboardViewModel
import com.openwatch.connect.viewmodel.DeviceViewModel
import com.openwatch.connect.viewmodel.FeatureViewModel
import com.openwatch.connect.viewmodel.MonitorViewModel
import com.openwatch.connect.viewmodel.OpenWatchViewModelFactory
import com.openwatch.connect.viewmodel.ScanViewModel
import com.openwatch.connect.viewmodel.SettingsViewModel

@Composable
fun OpenWatchApp(container: AppContainer) {
    val navController = rememberNavController()
    val factory = remember {
        OpenWatchViewModelFactory(
            repository = container.repository,
            featureRepository = container.featureRepository
        )
    }
    val routes = listOf(
        NavItem("home", "Início", Icons.Rounded.Home),
        NavItem("scan", "Scan", Icons.Rounded.Bluetooth),
        NavItem("dashboard", "Dashboard", Icons.Rounded.Dashboard),
        NavItem("features", "Módulos", Icons.Rounded.Apps),
        NavItem("monitor", "Monitor", Icons.Rounded.Terminal),
        NavItem("settings", "Config", Icons.Rounded.Settings)
    )
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                routes.forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route,
                        onClick = { navController.navigate(item.route) { launchSingleTop = true } },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(
                    onScan = { navController.navigate("scan") },
                    onDevices = { navController.navigate("devices") },
                    onDashboard = { navController.navigate("dashboard") },
                    onFeatures = { navController.navigate("features") },
                    onMonitor = { navController.navigate("monitor") },
                    onSettings = { navController.navigate("settings") }
                )
            }
            composable("scan") {
                ScanScreen(viewModel(factory = factory), onOpenDevices = {
                    navController.navigate("devices")
                })
            }
            composable("devices") {
                DevicesScreen(viewModel<DeviceViewModel>(factory = factory), onConsole = {
                    navController.navigate("console")
                })
            }
            composable("console") {
                ConsoleScreen(viewModel<ConsoleViewModel>(factory = factory))
            }
            composable("dashboard") {
                DashboardScreen(viewModel<DashboardViewModel>(factory = factory))
            }
            composable("features") {
                FeatureHubScreen(viewModel<FeatureViewModel>(factory = factory))
            }
            composable("monitor") {
                MonitorScreen(viewModel<MonitorViewModel>(factory = factory))
            }
            composable("settings") {
                SettingsScreen(viewModel<SettingsViewModel>(factory = factory))
            }
        }
    }
}

private data class NavItem(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
