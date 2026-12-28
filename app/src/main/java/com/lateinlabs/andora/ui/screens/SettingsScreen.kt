package com.lateinlabs.andora.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lateinlabs.andora.data.model.AppThemeMode
import com.lateinlabs.andora.data.model.ScanSpeed
import com.lateinlabs.andora.data.service.UpdateService
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.ExpressiveChipShape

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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { SectionEyebrow(title = "System, Updates & Diagnose") }
        item {
            SettingsGroupCard {
                SettingsListRow(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Root-Status & Kernel-Diagnose",
                    subtitle = when {
                        rootStatus.isRootGranted -> "Root aktiv (${rootStatus.rootManager ?: "su"}) · ARP, Routen & Sockets"
                        rootStatus.hasSuBinary -> "su gefunden, aber nicht freigegeben"
                        rootStatus.checked -> "Standard-Modus ohne Root"
                        else -> "Root-Verfügbarkeit prüfen & ARP-Tabelle öffnen"
                    },
                    testTag = "settings_open_root",
                    onClick = onOpenRootDiagnostics
                )
                SettingsDivider()
                SettingsListRow(
                    icon = Icons.Rounded.SystemUpdateAlt,
                    title = "App-Updates (GitHub)",
                    subtitle = if (pat.isNotBlank()) "PAT konfiguriert · ${UpdateService.REPO}" else "Token einrichten & nach Releases suchen",
                    testTag = "settings_open_updater",
                    onClick = onOpenUpdater
                )
                SettingsDivider()
                SettingsListRow(
                    icon = Icons.Rounded.Terminal,
                    title = "App-Debug-Logs",
                    subtitle = "Scan-, Port-, DNS-, Root- und Update-Protokolle",
                    testTag = "settings_open_logs",
                    onClick = onOpenLogs
                )
                SettingsDivider()
                SettingsListRow(
                    icon = Icons.Rounded.BugReport,
                    title = "Notizen & Bug-Report",
                    subtitle = "Eigene Beobachtungen lokal festhalten",
                    testTag = "settings_open_bugs",
                    onClick = onOpenBugReport
                )
            }
        }

        item { SectionEyebrow(title = "Scanner") }
        item {
            SettingsGroupCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ToggleRow(
                        title = "Hostnames auflösen",
                        subtitle = "Reverse-DNS während des Subnetz-Scans abfragen",
                        checked = settings.resolveHostnames,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(resolveHostnames = v) } }
                    )
                    ToggleRow(
                        title = "Offline-Geräte behalten",
                        subtitle = "Vorherige Geräte nach einem neuen Scan grau anzeigen",
                        checked = settings.showOfflineDevices,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(showOfflineDevices = v) } }
                    )
                    ToggleRow(
                        title = "Auto-Scan beim Start",
                        subtitle = "Startet automatisch einen LAN-Scan beim Öffnen",
                        checked = settings.autoScanOnLaunch,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(autoScanOnLaunch = v) } }
                    )
                    ToggleRow(
                        title = "Auto-Refresh",
                        subtitle = "Wiederholt den Scan alle ${settings.refreshIntervalSec}s",
                        checked = settings.autoRefresh,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(autoRefresh = v) } }
                    )
                }
                SettingsDivider()
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.refreshInterfaces()
                                ifaceMenuOpen = true
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Lan,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Netzwerk-Interface",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = settings.customInterfaceName.ifBlank { "Automatisch (Standard-Route)" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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

        item { SectionEyebrow(title = "Darstellung") }
        item {
            SettingsGroupCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ToggleRow(
                        title = "Dynamische Farben (Material You)",
                        subtitle = "Passt das Farbschema auf Android 12+ ans Hintergrundbild an",
                        checked = settings.dynamicColor,
                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(dynamicColor = v) } }
                    )
                }
            }
        }

        item { SectionEyebrow(title = "Über Andora") }
        item {
            SettingsGroupCard {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.DataObject,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            "Offline-OUI-Datenbank",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "$ouiCount Hersteller-Präfixe lokal eingebettet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                SettingsDivider()
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            "Andora v$version",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Native Android-App · Netzwerk-Analyse & Diagnose",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

@Composable
private fun SettingsListRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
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
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
