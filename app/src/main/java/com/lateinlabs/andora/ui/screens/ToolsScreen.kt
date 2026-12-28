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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lateinlabs.andora.data.service.RootStatus
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.ExpressiveStaggeredEntrance
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.components.expressivePressScale
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.AsymmetricCompactShape
import com.lateinlabs.andora.ui.theme.AsymmetricHeroShape
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressivePillShape
import com.lateinlabs.andora.ui.theme.andoraColors

@Composable
fun ToolsScreen(
    rootStatus: RootStatus,
    onOpenPortScanner: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenDiscovery: () -> Unit,
    onOpenPassiveDiscovery: () -> Unit,
    onOpenMonitoring: () -> Unit,
    onOpenWol: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenRootDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MaterialTheme.andoraColors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExpressiveStaggeredEntrance(0) {
                Column {
                    Text(
                        text = "Werkzeuge",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Übersichtlich gegliedert in Erkennung, Überwachung, Sicherheit und Root-Diagnose.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 1. Schnellzugriff
        item {
            ExpressiveStaggeredEntrance(1) {
                FeaturedToolHeroCard(
                    icon = Icons.Rounded.Radar,
                    badge = "Schnellzugriff",
                    title = "Port Scanner",
                    subtitle = "Zweistufiger TCP-Connect-Scan mit Banner-Erkennung, OS-Hinweis und flexibler Port-Syntax.",
                    accent = MaterialTheme.colorScheme.primary,
                    testTag = "tool_port_scanner",
                    onClick = onOpenPortScanner
                )
            }
        }

        // 2. Geräte & Erkennung
        item {
            SectionEyebrow(title = "Geräte & Erkennung", accentColor = semantic.accentViolet)
        }
        item {
            ExpressiveStaggeredEntrance(2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoToolTile(
                        icon = Icons.Rounded.Cast,
                        title = "UPnP / SSDP",
                        subtitle = "Router, TVs & Drucker via M-SEARCH",
                        accent = semantic.accentViolet,
                        testTag = "tool_ssdp",
                        onClick = onOpenDiscovery,
                        modifier = Modifier.weight(1f)
                    )
                    BentoToolTile(
                        icon = Icons.Rounded.Hearing,
                        title = "Passive mDNS",
                        subtitle = "Dienste via Android NsdManager",
                        accent = semantic.accentBlue,
                        testTag = "tool_passive",
                        onClick = onOpenPassiveDiscovery,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Überwachung & Steuerung
        item {
            SectionEyebrow(title = "Überwachung & Steuerung", accentColor = semantic.online)
        }
        item {
            ExpressiveStaggeredEntrance(3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoToolTile(
                        icon = Icons.Rounded.MonitorHeart,
                        title = "Monitoring",
                        subtitle = "Uptime, Latenz & Snapshot-Diffs",
                        accent = semantic.online,
                        testTag = "tool_monitoring",
                        onClick = onOpenMonitoring,
                        modifier = Modifier.weight(1f)
                    )
                    BentoToolTile(
                        icon = Icons.Rounded.PowerSettingsNew,
                        title = "Wake-on-LAN",
                        subtitle = "Magic Packets & gespeicherte Ziele",
                        accent = semantic.warning,
                        testTag = "tool_wol",
                        onClick = onOpenWol,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Sicherheit & Diagnose
        item {
            SectionEyebrow(title = "Sicherheit & Diagnose", accentColor = MaterialTheme.colorScheme.primary)
        }
        item {
            ExpressiveStaggeredEntrance(4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoToolTile(
                        icon = Icons.Rounded.Security,
                        title = "Sicherheits-Audit",
                        subtitle = "Offene Dienste & Banner prüfen",
                        accent = semantic.online,
                        testTag = "tool_security",
                        onClick = onOpenSecurity,
                        modifier = Modifier.weight(1f)
                    )
                    BentoToolTile(
                        icon = Icons.Rounded.Terminal,
                        title = "Diagnose-Konsole",
                        subtitle = "Ping, Traceroute & RFC-1035 DNS",
                        accent = MaterialTheme.colorScheme.primary,
                        testTag = "tool_diagnostics",
                        onClick = onOpenDiagnostics,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 5. Erweitert (Root-Diagnose)
        item {
            SectionEyebrow(title = "Erweitert · Root-Diagnose", accentColor = ExpressiveAmber)
        }
        item {
            ExpressiveStaggeredEntrance(5) {
                val badgeText = when {
                    rootStatus.isRootGranted -> "Root aktiv"
                    rootStatus.hasSuBinary -> "Nicht freigegeben"
                    rootStatus.checked -> "Standard"
                    else -> "Prüfen"
                }
                val badgeColor = when {
                    rootStatus.isRootGranted -> ExpressiveEmerald
                    rootStatus.hasSuBinary -> ExpressiveAmber
                    else -> MaterialTheme.colorScheme.primary
                }
                WideStatusToolCard(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Root & Kernel-Diagnose",
                    subtitle = "Schreibgeschützte ARP/Nachbartabelle (MAC & Hersteller), Routing-Tabelle, aktive Sockets und Interfaces.",
                    badgeText = badgeText,
                    accent = badgeColor,
                    testTag = "tool_root_diagnostics",
                    onClick = onOpenRootDiagnostics
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun FeaturedToolHeroCard(
    icon: ImageVector,
    badge: String,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val badgeBg = accent.copy(alpha = 0.16f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .testTag(testTag)
            .clip(AsymmetricHeroShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = AsymmetricHeroShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = ExpressivePillShape,
                    color = badgeBg
                ) {
                    Text(
                        text = badge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = accent,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Öffnen",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(AsymmetricCompactShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoToolTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val iconBg = accent.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)

    Surface(
        modifier = modifier
            .height(158.dp)
            .expressivePressScale(interactionSource)
            .testTag(testTag)
            .clip(AsymmetricCardShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = AsymmetricCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(AsymmetricCompactShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                }
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun WideStatusToolCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val iconBg = accent.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource)
            .testTag(testTag)
            .clip(AsymmetricCardShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = AsymmetricCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(AsymmetricCompactShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    ExpressivePillBadge(text = badgeText, color = accent)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Öffnen",
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
