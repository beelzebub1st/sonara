package com.boostofsound.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.boostofsound.app.ui.BoostViewModel
import com.boostofsound.app.ui.UiState
import com.boostofsound.app.ui.screens.EqualizerScreen
import com.boostofsound.app.ui.screens.HomeScreen
import com.boostofsound.app.ui.screens.SettingsScreen
import com.boostofsound.app.ui.screens.SupportScreen
import com.boostofsound.app.ui.theme.BoostOfSoundTheme
import com.boostofsound.app.ui.theme.Brass
import com.boostofsound.app.ui.theme.CreamMuted
import com.boostofsound.app.ui.theme.InkElevated
import com.boostofsound.app.ui.theme.ScreenGradient

class MainActivity : ComponentActivity() {
    private val viewModel: BoostViewModel by viewModels()

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Defer permission prompt so first frame paints immediately
        window.decorView.post { requestNotifIfNeeded() }

        setContent {
            BoostOfSoundTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                SonaraApp(state = state, viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun requestNotifIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

private sealed class Tab(val route: String, val label: String, val icon: ImageVector) {
    data object Home : Tab("home", "Boost", Icons.Default.Home)
    data object Tone : Tab("tone", "Tone", Icons.Default.GraphicEq)
    data object Support : Tab("support", "Support", Icons.Default.Favorite)
    data object Settings : Tab("settings", "Settings", Icons.Default.Settings)
}

@Composable
private fun SonaraApp(
    state: UiState,
    viewModel: BoostViewModel
) {
    val navController = rememberNavController()
    val tabs = listOf(Tab.Home, Tab.Tone, Tab.Support, Tab.Settings)
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination?.route

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenGradient)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(
                    containerColor = InkElevated.copy(alpha = 0.97f),
                    tonalElevation = 0.dp
                ) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(Tab.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Brass,
                                selectedTextColor = Brass,
                                unselectedIconColor = CreamMuted,
                                unselectedTextColor = CreamMuted,
                                indicatorColor = Brass.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Tab.Home.route,
                modifier = Modifier.padding(padding)
            ) {
                composable(Tab.Home.route) {
                    HomeScreen(
                        state = state,
                        onToggleBoost = viewModel::setBoostEnabled,
                        onSelectPercent = viewModel::setBoostPercent,
                        onAcceptSafety = viewModel::acceptSafety
                    )
                }
                composable(Tab.Tone.route) {
                    EqualizerScreen(
                        state = state,
                        onToggleEq = viewModel::setEqEnabled,
                        onBandChange = viewModel::setCustomBand,
                        onBassChange = viewModel::setBass,
                        onVirtualizerChange = viewModel::setVirtualizer,
                        onSelectPreset = viewModel::selectPreset
                    )
                }
                composable(Tab.Support.route) {
                    SupportScreen()
                }
                composable(Tab.Settings.route) {
                    val ctx = LocalContext.current
                    SettingsScreen(
                        state = state,
                        onStartOnBoot = viewModel::setStartOnBoot,
                        onMaxBoost = viewModel::setMaxBoost,
                        onClassicEngine = viewModel::setClassicEngine,
                        onOpenAccessibility = { viewModel.openAccessibilitySettings(ctx) },
                        onOpenBattery = { viewModel.openBatterySettings(ctx) },
                        batteryOptimized = viewModel.isIgnoringBatteryOptimizations(ctx)
                    )
                }
            }
        }
    }
}
