package com.lateinlabs.andora.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.data.model.AppThemeMode
import com.lateinlabs.andora.data.model.ScanSpeed
import com.lateinlabs.andora.data.service.UpdateService
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.ExpressiveStaggeredEntrance
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.components.expressivePressScale
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.AsymmetricCompactShape
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveChipShape
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressivePurple
import com.lateinlabs.andora.ui.theme.DmSans

@Composable
fun SettingsScreen(
    viewModel: AndoraViewModel,
    onOpenUpdater: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenBugReport: () -> Unit,
    onOpenRootDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val interfaces by viewModel.availableInterfaces.collectAsState()
    val ouiCount by viewModel.ouiPrefixCount.collectAsState()
    val pat by viewModel.githubPat.collectAsState()
    val rootStatus by viewModel.rootStatus.collectAsState()
    val version = remember { UpdateService.installedVersion(ctx) }
    var ifaceMenuOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExpressiveStaggeredEntrance(0) {
                Text("Einstellungen", style = MaterialTheme.typography.headlineLarge)
            }
        }

        // System, Updates & Diagnostics Quick Links
        item { SectionEyebrow(title = "System, Updates & Diagnose") }
        item {
            ExpressiveStaggeredEntrance(1) {
                SettingsLinkCard(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Root-Status & Kernel-Diagnose",
                    subtitle = when {
                        rootStatus.isRootGranted -> "Root aktiv (${rootStatus.rootManager ?: "su"}) · ARP, Routen & Sockets"
                        rootStatus.hasSuBinary -> "su gefunden, aber nicht freigegeben · Tippen zum Prüfen"
                        rootStatus.checked -> "Standard-Modus ohne Root · Tippen für Details"
                        else -> "Root-Verfügbarkeit prüfen & ARP-Tabelle öffnen"
                    },
                    accent = if (rootStatus.isRootGranted) ExpressiveEmerald else ExpressiveAmber,
                    testTag = "settings_open_root",
                    onClick = onOpenRootDiagnostics
                )
            }
        }
        item {
            ExpressiveStaggeredEntrance(2) {
                SettingsLinkCard(
                    icon = Icons.Rounded.SystemUpdateAlt,
                    title = "App-Updates (GitHub)",
                    subtitle = if (pat.isNotBlank()) "PAT konfiguriert · ${UpdateService.REPO}" else "Token einrichten & nach Releases suchen",
                    accent = MaterialTheme.colorScheme.primary,
                    testTag = "settings_open_updater",
                    onClick = onOpenUpdater
                )
            }
        }
        item {
            ExpressiveStaggeredEntrance(3) {
                SettingsLinkCard(
                    icon = Icons.Rounded.Terminal,
                    title = "App-Debug-Logs",
                    subtitle = "Scan-, Port-, DNS-, Root- und Update-Protokolle anzeigen & exportieren.",
                    accent = ExpressiveEmerald,
                    testTag = "settings_open_logs",
                    onClick = onOpenLogs
                )
            }
        }
        item {
            ExpressiveStaggeredEntrance(4) {
                SettingsLinkCard(
                    icon = Icons.Rounded.BugReport,
                    title = "Notizen & Bug-Report",
                    subtitle = "Eigene Beobachtungen oder Fehlermeldungen lokal festhalten.",
                    accent = ExpressiveAmber,
                    testTag = "settings_open_bugs",
                    onClick = onOpenBugReport
                )
            }
        }

        // Scan settings
        item { SectionEyebrow(title = "Scanner", accentColor = ExpressiveEmerald) }
        item {
            Surface(
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Scan-Profil", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ScanSpeed.FAST to "Schnell",
                            ScanSpeed.AUTO to "Auto",
                            ScanSpeed.EXACT to "Exakt"
                        ).forEach { (speed, label) ->
                            FilterChip(
                                selected = settings.scanSpeed == speed,
                                onClick = { viewModel.setScanSpeed(speed) },
                                shape = ExpressiveChipShape,
                                label = { Text(label) }
                            )
                        }
                    }
                    ToggleRow(
                        title = "Hostnames auflösen",
                        subtitle = "Reverse-DNS während des Subnetz-Scans abfragen.",
                        checked = settings.resolveHostnames,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(resolveHostnames = v) } }
                    )
                    ToggleRow(
                        title = "Offline-Geräte behalten",
                        subtitle = "Vorherige Geräte nach einem neuen Scan grau anzeigen.",
                        checked = settings.showOfflineDevices,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(showOfflineDevices = v) } }
                    )
                    ToggleRow(
                        title = "Auto-Scan beim Start",
                        subtitle = "Startet automatisch einen LAN-Scan beim Öffnen.",
                        checked = settings.autoScanOnLaunch,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(autoScanOnLaunch = v) } }
                    )
                    ToggleRow(
                        title = "Auto-Refresh",
                        subtitle = "Wiederholt den Scan alle ${settings.refreshIntervalSec}s.",
                        checked = settings.autoRefresh,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(autoRefresh = v) } }
                    )
                }
            }
        }

        // Interface selector
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AsymmetricCardShape)
                    .clickable {
                        viewModel.refreshInterfaces()
                        ifaceMenuOpen = true
                    },
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lan, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Netzwerk-Interface", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = settings.customInterfaceName.ifBlank { "Automatisch (Standard-Route)" },
                            fontFamily = DmSans,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(expanded = ifaceMenuOpen, onDismissRequest = { ifaceMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Automatisch") },
                            onClick = {
                                viewModel.updateSettings { it.copy(customInterfaceName = "") }
                                viewModel.refreshWifi()
                                ifaceMenuOpen = false
                            }
                        )
                        interfaces.forEach { (name, ip) ->
                            DropdownMenuItem(
                                text = { Text("$name ($ip)") },
                                onClick = {
                                    viewModel.updateSettings { it.copy(customInterfaceName = name) }
                                    viewModel.refreshWifi()
                                    ifaceMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Appearance
        item { SectionEyebrow(title = "Darstellung", accentColor = ExpressivePurple) }
        item {
            Surface(
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = ExpressivePurple)
                        Spacer(Modifier.width(8.dp))
                        Text("Farbschema", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AppThemeMode.DARK to "Dunkel",
                            AppThemeMode.LIGHT to "Hell",
                            AppThemeMode.SYSTEM to "System"
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.updateSettings { it.copy(themeMode = mode) } },
                                shape = ExpressiveChipShape,
                                label = { Text(label) }
                            )
                        }
                    }
                    ToggleRow(
                        title = "Material You (Dynamic Color)",
                        subtitle = "Passt Farben auf Android 12+ an das Hintergrundbild an.",
                        checked = settings.dynamicColor,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(dynamicColor = v) } }
                    )
                }
            }
        }

        // Data sources & About
        item { SectionEyebrow(title = "Daten & Info") }
        item {
            Surface(
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DataObject, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Offline-OUI-Datenbank", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "$ouiCount Hersteller-Präfixe lokal eingebettet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = ExpressiveEmerald)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Andora v$version", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Native Android-Edition (Kotlin & Jetpack Compose) · Defensive Netzwerk-Analyse & Diagnose.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsLinkCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .testTag(testTag)
            .clip(AsymmetricCardShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = AsymmetricCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconBg = accent.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(AsymmetricCompactShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
