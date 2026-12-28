package com.lateinlabs.andora

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lateinlabs.andora.data.model.AppThemeMode
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.M3EMotion
import com.lateinlabs.andora.ui.screens.BugReportScreen
import com.lateinlabs.andora.ui.screens.DeviceDetailScreen
import com.lateinlabs.andora.ui.screens.DiagnosticsScreen
import com.lateinlabs.andora.ui.screens.DiscoveryScreen
import com.lateinlabs.andora.ui.screens.KnownNetworksScreen
import com.lateinlabs.andora.ui.screens.MonitoringScreen
import com.lateinlabs.andora.ui.screens.NetworkGuardScreen
import com.lateinlabs.andora.ui.screens.OnboardingScreen
import com.lateinlabs.andora.ui.screens.PassiveDiscoveryScreen
import com.lateinlabs.andora.ui.screens.PortScannerScreen
import com.lateinlabs.andora.ui.screens.RootDiagnosticsScreen
import com.lateinlabs.andora.ui.screens.ScanScreen
import com.lateinlabs.andora.ui.screens.SecurityScreen
import com.lateinlabs.andora.ui.screens.SettingsScreen
import com.lateinlabs.andora.ui.screens.SignalStrengthScreen
import com.lateinlabs.andora.ui.screens.ToolLogScreen
import com.lateinlabs.andora.ui.screens.ToolsScreen
import com.lateinlabs.andora.ui.screens.TopologyScreen
import com.lateinlabs.andora.ui.screens.UpdateScreen
import com.lateinlabs.andora.ui.screens.WifiScreen
import com.lateinlabs.andora.ui.screens.WolScreen
import com.lateinlabs.andora.ui.theme.AndoraTheme
import com.lateinlabs.andora.ui.theme.andoraColors
import kotlinx.coroutines.launch

private sealed interface AppRoute {
    data object Main : AppRoute
    data class DeviceDetail(val ip: String) : AppRoute
    data object SignalStrength : AppRoute
    data class PortScanner(val initialIp: String? = null) : AppRoute
    data object Security : AppRoute
    data object Discovery : AppRoute
    data object PassiveDiscovery : AppRoute
    data object Monitoring : AppRoute
    data class Wol(val mac: String = "", val label: String = "") : AppRoute
    data object Diagnostics : AppRoute
    data object Updater : AppRoute
    data object ToolLogs : AppRoute
    data object BugReport : AppRoute
    data object RootDiagnostics : AppRoute
    data object Topology : AppRoute
    data object KnownNetworks : AppRoute
    data object NetworkGuard : AppRoute
}

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AndoraViewModel = viewModel()
            AndoraApp(viewModel = vm)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AndoraApp(viewModel: AndoraViewModel) {
    val settings by viewModel.settings.collectAsState()
    val alertDiff by viewModel.pendingAlertDiff.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val rootStatus by viewModel.rootStatus.collectAsState()
    val knownNetworks by viewModel.knownNetworks.collectAsState()
    val guardAlerts by viewModel.guardAlerts.collectAsState()
    val activeGuardAlerts = remember(guardAlerts) { guardAlerts.count { !it.acknowledged } }
    val isDark = when (settings.themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshWifi()
    }

    fun requestAppPermissions() {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permLauncher.launch(perms)
    }

    AndoraTheme(darkTheme = isDark, useDynamicColor = settings.dynamicColor) {
        if (!settings.onboardingCompleted) {
            OnboardingScreen(
                onRequestPermissions = ::requestAppPermissions,
                onFinish = {
                    viewModel.updateSettings { it.copy(onboardingCompleted = true) }
                    viewModel.refreshWifi()
                }
            )
            return@AndoraTheme
        }

        var selectedTab by remember { mutableIntStateOf(0) }
        var route by remember { mutableStateOf<AppRoute>(AppRoute.Main) }
        var isForwardNav by remember { mutableStateOf(true) }
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()

        fun navigateTo(target: AppRoute) {
            isForwardNav = target !is AppRoute.Main
            route = target
        }

        fun goHome() {
            isForwardNav = false
            route = AppRoute.Main
        }

        fun showMessage(msg: String) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(msg)
            }
        }

        val tabs = remember {
            listOf(
                NavTab("Scan", Icons.Rounded.Radar, Icons.Outlined.Radar, "nav_scan"),
                NavTab("WLAN", Icons.Rounded.Wifi, Icons.Outlined.Wifi, "nav_wifi"),
                NavTab("Werkzeuge", Icons.Rounded.Build, Icons.Outlined.Build, "nav_tools"),
                NavTab("Optionen", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = if (!useRail && route is AppRoute.Main) {
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                } else {
                    WindowInsets.safeDrawing
                },
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (route is AppRoute.Main) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            ),
                            title = {
                                Column {
                                    Text(
                                        text = when (selectedTab) {
                                            0 -> "Andora"
                                            1 -> "WLAN"
                                            2 -> "Werkzeuge"
                                            else -> "Einstellungen"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (selectedTab == 0 && isScanning) {
                                        Text(
                                            text = "Netzwerk wird durchsucht…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            actions = {
                                if (alertDiff != null || activeGuardAlerts > 0) {
                                    IconButton(
                                        onClick = {
                                            if (activeGuardAlerts > 0) navigateTo(AppRoute.NetworkGuard)
                                            else navigateTo(AppRoute.Monitoring)
                                        },
                                        modifier = Modifier.testTag("topbar_alert_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Warning,
                                            contentDescription = "Netzwerkänderung anzeigen",
                                            tint = MaterialTheme.andoraColors.warning
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.toggleThemeMode() },
                                    modifier = Modifier.testTag("topbar_theme_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = "Design umschalten"
                                    )
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    if (!useRail && route is AppRoute.Main) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 0.dp
                        ) {
                            tabs.forEachIndexed { idx, tab ->
                                val selected = selectedTab == idx
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { selectedTab = idx },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && route is AppRoute.Main) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Spacer(Modifier.weight(0.2f))
                            tabs.forEachIndexed { idx, tab ->
                                val selected = selectedTab == idx
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { selectedTab = idx },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 840.dp)
                            ) {
                                AnimatedContent(
                                    targetState = route,
                                    transitionSpec = { M3EMotion.fadeForwards(isForwardNav) },
                                    label = "route_transition"
                                ) { current ->
                                    when (current) {
                                        AppRoute.Main -> {
                                            AnimatedContent(
                                                targetState = selectedTab,
                                                transitionSpec = { M3EMotion.tabFadeThrough() },
                                                label = "tab_transition"
                                            ) { tabIdx ->
                                                when (tabIdx) {
                                                    0 -> ScanScreen(
                                                        viewModel = viewModel,
                                                        onOpenDevice = { dev -> navigateTo(AppRoute.DeviceDetail(dev.ip)) },
                                                        onOpenPortScanner = { ip ->
                                                            viewModel.updatePortScannerTarget(ip)
                                                            navigateTo(AppRoute.PortScanner(ip))
                                                        },
                                                        onOpenWol = { mac, label -> navigateTo(AppRoute.Wol(mac, label)) },
                                                        onOpenMonitoring = { navigateTo(AppRoute.Monitoring) },
                                                        onShowMessage = ::showMessage
                                                    )
                                                    1 -> WifiScreen(
                                                        viewModel = viewModel,
                                                        onOpenSignalStrength = { navigateTo(AppRoute.SignalStrength) },
                                                        onShowMessage = ::showMessage
                                                    )
                                                    2 -> ToolsScreen(
                                                        rootStatus = rootStatus,
                                                        knownNetworkCount = knownNetworks.size,
                                                        activeGuardAlerts = activeGuardAlerts,
                                                        onOpenPortScanner = { navigateTo(AppRoute.PortScanner()) },
                                                        onOpenSecurity = { navigateTo(AppRoute.Security) },
                                                        onOpenDiscovery = { navigateTo(AppRoute.Discovery) },
                                                        onOpenPassiveDiscovery = { navigateTo(AppRoute.PassiveDiscovery) },
                                                        onOpenTopology = { navigateTo(AppRoute.Topology) },
                                                        onOpenKnownNetworks = { navigateTo(AppRoute.KnownNetworks) },
                                                        onOpenNetworkGuard = { navigateTo(AppRoute.NetworkGuard) },
                                                        onOpenMonitoring = { navigateTo(AppRoute.Monitoring) },
                                                        onOpenWol = { navigateTo(AppRoute.Wol()) },
                                                        onOpenDiagnostics = { navigateTo(AppRoute.Diagnostics) },
                                                        onOpenRootDiagnostics = { navigateTo(AppRoute.RootDiagnostics) }
                                                    )
                                                    else -> SettingsScreen(
                                                        viewModel = viewModel,
                                                        onOpenUpdater = { navigateTo(AppRoute.Updater) },
                                                        onOpenLogs = { navigateTo(AppRoute.ToolLogs) },
                                                        onOpenBugReport = { navigateTo(AppRoute.BugReport) },
                                                        onOpenRootDiagnostics = { navigateTo(AppRoute.RootDiagnostics) }
                                                    )
                                                }
                                            }
                                        }
                                        is AppRoute.DeviceDetail -> DeviceDetailScreen(
                                            deviceIp = current.ip,
                                            viewModel = viewModel,
                                            onBack = ::goHome,
                                            onOpenPortScanner = { ip ->
                                                viewModel.updatePortScannerTarget(ip)
                                                navigateTo(AppRoute.PortScanner(ip))
                                            },
                                            onShowMessage = ::showMessage
                                        )
                                        AppRoute.SignalStrength -> SignalStrengthScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome
                                        )
                                        is AppRoute.PortScanner -> PortScannerScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome
                                        )
                                        AppRoute.Security -> SecurityScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome
                                        )
                                        AppRoute.Discovery -> DiscoveryScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome
                                        )
                                        AppRoute.PassiveDiscovery -> PassiveDiscoveryScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome,
                                            onShowMessage = ::showMessage
                                        )
                                        AppRoute.Monitoring -> MonitoringScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome,
                                            onShowMessage = ::showMessage
                                        )
                                        is AppRoute.Wol -> WolScreen(
                                            viewModel = viewModel,
                                            initialMac = current.mac,
                                            initialLabel = current.label,
                                            onBack = ::goHome,
                                            onShowMessage = ::showMessage
                                        )
                                        AppRoute.Diagnostics -> DiagnosticsScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome
                                        )
                                        AppRoute.Updater -> UpdateScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome,
                                            onShowMessage = ::showMessage
                                        )
                                        AppRoute.ToolLogs -> ToolLogScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome
                                        )
                                        AppRoute.BugReport -> BugReportScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome
                                        )
                                        AppRoute.RootDiagnostics -> RootDiagnosticsScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome,
                                            onShowMessage = ::showMessage
                                        )
                                        AppRoute.Topology -> TopologyScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome,
                                            onOpenPortScanner = { ip ->
                                                viewModel.updatePortScannerTarget(ip)
                                                navigateTo(AppRoute.PortScanner(ip))
                                            },
                                            onShowMessage = ::showMessage
                                        )
                                        AppRoute.KnownNetworks -> KnownNetworksScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome,
                                            onOpenPortScanner = { ip ->
                                                viewModel.updatePortScannerTarget(ip)
                                                navigateTo(AppRoute.PortScanner(ip))
                                            },
                                            onShowMessage = ::showMessage
                                        )
                                        AppRoute.NetworkGuard -> NetworkGuardScreen(
                                            viewModel = viewModel,
                                            onBack = ::goHome,
                                            onShowMessage = ::showMessage
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
