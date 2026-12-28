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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lateinlabs.andora.data.model.AppThemeMode
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.ExpressivePulseDot
import com.lateinlabs.andora.ui.components.M3EMotion
import com.lateinlabs.andora.ui.components.expressivePressScale
import com.lateinlabs.andora.ui.screens.BugReportScreen
import com.lateinlabs.andora.ui.screens.DeviceDetailScreen
import com.lateinlabs.andora.ui.screens.DiagnosticsScreen
import com.lateinlabs.andora.ui.screens.DiscoveryScreen
import com.lateinlabs.andora.ui.screens.MonitoringScreen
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
import com.lateinlabs.andora.ui.screens.UpdateScreen
import com.lateinlabs.andora.ui.screens.WifiScreen
import com.lateinlabs.andora.ui.screens.WolScreen
import com.lateinlabs.andora.ui.theme.AndoraTheme
import com.lateinlabs.andora.ui.theme.AsymmetricLogoShape
import com.lateinlabs.andora.ui.theme.ExpressivePillShape
import com.lateinlabs.andora.ui.theme.PlusJakartaSans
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

        val haptics = LocalHapticFeedback.current
        var selectedTab by remember { mutableIntStateOf(0) }
        var route by remember { mutableStateOf<AppRoute>(AppRoute.Main) }
        var isForwardNav by remember { mutableStateOf(true) }
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()

        fun navigateTo(target: AppRoute) {
            isForwardNav = target !is AppRoute.Main
            if (target !is AppRoute.Main) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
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
                NavTab("Tools", Icons.Rounded.Build, Icons.Outlined.Build, "nav_tools"),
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(AsymmetricLogoShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Radar,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        if (isScanning) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(3.dp)
                                            ) {
                                                ExpressivePulseDot(
                                                    color = MaterialTheme.colorScheme.primary,
                                                    isPulsing = true,
                                                    size = 6.dp
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(11.dp))
                                    Column {
                                        Text(
                                            text = "Andora",
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 20.sp,
                                            letterSpacing = 0.sp
                                        )
                                        Text(
                                            text = if (isScanning) "Scan läuft…" else "Netzwerk-Scanner",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isScanning) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            },
                            actions = {
                                if (alertDiff != null) {
                                    IconButton(
                                        onClick = { navigateTo(AppRoute.Monitoring) },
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
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleThemeMode()
                                    },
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
                        ExpressiveFloatingBottomBar(
                            tabs = tabs,
                            selectedIndex = selectedTab,
                            onSelect = { idx ->
                                if (selectedTab != idx) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedTab = idx
                                }
                            }
                        )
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
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Spacer(Modifier.weight(0.2f))
                            tabs.forEachIndexed { idx, tab ->
                                val selected = selectedTab == idx
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (selectedTab != idx) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedTab = idx
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            tab.label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary
                                    ),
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
                                                        onOpenPortScanner = { navigateTo(AppRoute.PortScanner()) },
                                                        onOpenSecurity = { navigateTo(AppRoute.Security) },
                                                        onOpenDiscovery = { navigateTo(AppRoute.Discovery) },
                                                        onOpenPassiveDiscovery = { navigateTo(AppRoute.PassiveDiscovery) },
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

@Composable
private fun ExpressiveFloatingBottomBar(
    tabs: List<NavTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(68.dp),
            shape = ExpressivePillShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                val itemWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * selectedIndex,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
                    label = "floating_nav_indicator"
                )

                // Sliding active pill capsule
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val selected = selectedIndex == idx
                        val interactionSource = remember { MutableInteractionSource() }
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(180),
                            label = "nav_item_color"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .expressivePressScale(interactionSource, pressedScale = 0.92f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = { onSelect(idx) }
                                )
                                .testTag(tab.testTag),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                color = contentColor,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
