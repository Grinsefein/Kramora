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
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lateinlabs.andora.data.service.RootStatus
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.andoraColors

@Composable
fun ToolsScreen(
    rootStatus: RootStatus,
    knownNetworkCount: Int = 0,
    activeGuardAlerts: Int = 0,
    onOpenPortScanner: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenDiscovery: () -> Unit,
    onOpenPassiveDiscovery: () -> Unit,
    onOpenTopology: () -> Unit,
    onOpenKnownNetworks: () -> Unit,
    onOpenNetworkGuard: () -> Unit,
    onOpenMonitoring: () -> Unit,
    onOpenWol: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenRootDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MaterialTheme.andoraColors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            SectionEyebrow(title = "Scannen & Erkennen")
        }
        item {
            ToolGroupCard {
                ToolListRow(
                    icon = Icons.Rounded.Radar,
                    title = "Port Scanner",
                    subtitle = "TCP-Connect-Scan mit Banner-Erkennung & OS-Hinweis",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    testTag = "tool_port_scanner",
                    onClick = onOpenPortScanner
                )
                GroupDivider()
                ToolListRow(
                    icon = Icons.Rounded.Cast,
                    title = "UPnP / SSDP",
                    subtitle = "Router, TVs und Drucker via M-SEARCH finden",
                    testTag = "tool_ssdp",
                    onClick = onOpenDiscovery
                )
                GroupDivider()
                ToolListRow(
                    icon = Icons.Rounded.Hearing,
                    title = "Passive mDNS-Erkennung",
                    subtitle = "Lokale Dienste über Android NsdManager",
                    testTag = "tool_passive",
                    onClick = onOpenPassiveDiscovery
                )
                GroupDivider()
                ToolListRow(
                    icon = Icons.Rounded.Hub,
                    title = "Netzwerktopologie",
                    subtitle = "Interaktive Karte aus Traceroute-Hops & LAN-Geräten",
                    testTag = "tool_topology",
                    onClick = onOpenTopology
                )
                GroupDivider()
                ToolListRow(
                    icon = Icons.Rounded.History,
                    title = "Bekannte Netzwerke",
                    subtitle = "IP-Verlauf, Sichtungen & Geräte-Zusammenführung",
                    badgeText = if (knownNetworkCount > 0) "$knownNetworkCount" else null,
                    badgeColor = MaterialTheme.colorScheme.primary,
                    testTag = "tool_known_networks",
                    onClick = onOpenKnownNetworks
                )
            }
        }

        item {
            SectionEyebrow(title = "Überwachung & Steuerung")
        }
        item {
            ToolGroupCard {
                ToolListRow(
                    icon = Icons.Rounded.MonitorHeart,
                    title = "Monitoring & Snapshots",
                    subtitle = "Uptime, Latenzverlauf und Netzwerk-Diffs",
                    testTag = "tool_monitoring",
                    onClick = onOpenMonitoring
                )
                GroupDivider()
                ToolListRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = "Wake-on-LAN",
                    subtitle = "Magic Packets und gespeicherte Ziele",
                    testTag = "tool_wol",
                    onClick = onOpenWol
                )
            }
        }

        item {
            SectionEyebrow(title = "Sicherheit & Diagnose")
        }
        item {
            ToolGroupCard {
                ToolListRow(
                    icon = Icons.Rounded.Shield,
                    title = "LAN-Wächter",
                    subtitle = "Erkennung von ARP-, DNS- & DHCP-Änderungen (defensiv)",
                    badgeText = if (activeGuardAlerts > 0) "$activeGuardAlerts Warn." else null,
                    badgeColor = if (activeGuardAlerts > 0) semantic.warning else semantic.online,
                    testTag = "tool_network_guard",
                    onClick = onOpenNetworkGuard
                )
                GroupDivider()
                ToolListRow(
                    icon = Icons.Rounded.Security,
                    title = "Sicherheits-Audit",
                    subtitle = "Offene Dienste und Banner auf Risiken prüfen",
                    testTag = "tool_security",
                    onClick = onOpenSecurity
                )
                GroupDivider()
                ToolListRow(
                    icon = Icons.Rounded.Terminal,
                    title = "Diagnose-Konsole",
                    subtitle = "Ping, Traceroute und DNS-Abfragen",
                    testTag = "tool_diagnostics",
                    onClick = onOpenDiagnostics
                )
            }
        }

        item {
            SectionEyebrow(title = "System & Root-Diagnose")
        }
        item {
            val badgeText = when {
                rootStatus.isRootGranted -> "Root aktiv"
                rootStatus.hasSuBinary -> "Nicht frei"
                rootStatus.checked -> "Standard"
                else -> "Prüfen"
            }
            val badgeColor = when {
                rootStatus.isRootGranted -> semantic.online
                rootStatus.hasSuBinary -> semantic.warning
                else -> MaterialTheme.colorScheme.primary
            }
            ToolGroupCard {
                ToolListRow(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Root & Kernel-Diagnose",
                    subtitle = "ARP/Nachbartabelle, Routen, Sockets & Interfaces (nur lesend)",
                    badgeText = badgeText,
                    badgeColor = badgeColor,
                    testTag = "tool_root_diagnostics",
                    onClick = onOpenRootDiagnostics
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ToolGroupCard(content: @Composable () -> Unit) {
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
private fun GroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

@Composable
private fun ToolListRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    badgeText: String? = null,
    badgeColor: Color = MaterialTheme.colorScheme.primary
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
            color = containerColor,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (badgeText != null) {
                    ExpressivePillBadge(text = badgeText, color = badgeColor)
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
}
