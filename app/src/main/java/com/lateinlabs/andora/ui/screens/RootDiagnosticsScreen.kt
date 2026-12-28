package com.lateinlabs.andora.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.AndoraLoadingIndicator
import com.lateinlabs.andora.ui.components.DiagnosticTerminal
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.ExpressiveSegmentedTabs
import com.lateinlabs.andora.ui.components.ExpressiveStaggeredEntrance
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.AsymmetricCompactShape
import com.lateinlabs.andora.ui.theme.AsymmetricHeroShape
import com.lateinlabs.andora.ui.theme.DmSans
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveBlue
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressivePillShape
import com.lateinlabs.andora.ui.theme.ExpressivePurple

@Composable
fun RootDiagnosticsScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val rootStatus by viewModel.rootStatus.collectAsState()
    val isChecking by viewModel.isCheckingRoot.collectAsState()
    val isLoadingDiag by viewModel.isLoadingRootDiag.collectAsState()
    val arpEntries by viewModel.arpTable.collectAsState()
    val routes by viewModel.routeTable.collectAsState()
    val sockets by viewModel.activeSockets.collectAsState()
    val ifaceDump by viewModel.interfaceDump.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        if (!rootStatus.checked) {
            viewModel.checkRootStatus(refreshDiagnosticsAfter = true)
        } else if (arpEntries.isEmpty() && routes.isEmpty()) {
            viewModel.refreshRootDiagnostics()
        }
    }

    val statusColor = when {
        rootStatus.isRootGranted -> ExpressiveEmerald
        rootStatus.hasSuBinary -> ExpressiveAmber
        else -> MaterialTheme.colorScheme.primary
    }
    val statusBg = statusColor.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("root_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Root & Kernel-Diagnose",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Schreibgeschützte System- und Netzwerktabellen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { viewModel.refreshRootDiagnostics() },
                    enabled = !isLoadingDiag && !isChecking,
                    modifier = Modifier.testTag("root_refresh_button")
                ) {
                    if (isLoadingDiag) {
                        AndoraLoadingIndicator(size = 22.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Diagnose aktualisieren")
                    }
                }
            }
        }

        // Solid Root Status Hero Card
        item {
            ExpressiveStaggeredEntrance(0) {
                Surface(
                    shape = AsymmetricHeroShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 2.dp,
                    border = BorderStroke(
                        1.dp,
                        if (rootStatus.isRootGranted) ExpressiveEmerald else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = statusBg,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (rootStatus.isRootGranted) {
                                            Icons.Rounded.AdminPanelSettings
                                        } else {
                                            Icons.Rounded.Lock
                                        },
                                        contentDescription = null,
                                        tint = statusColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = when {
                                            rootStatus.isRootGranted -> "Root-Zugriff aktiv"
                                            rootStatus.hasSuBinary -> "su gefunden (nicht freigegeben)"
                                            rootStatus.checked -> "Standard-Modus (ohne Root)"
                                            else -> "Root-Status wird geprüft"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                rootStatus.rootManager?.let { mgr ->
                                    Text(
                                        text = "Manager: $mgr",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = statusColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = rootStatus.details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.checkRootStatus(refreshDiagnosticsAfter = true)
                                    onShowMessage("Root-Status wird geprüft…")
                                },
                                enabled = !isChecking,
                                shape = ExpressivePillShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("root_check_button")
                            ) {
                                if (isChecking) {
                                    AndoraLoadingIndicator(size = 18.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Prüfe…")
                                } else {
                                    Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Root prüfen")
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    viewModel.enrichDevicesFromArp { count ->
                                        onShowMessage(
                                            if (count > 0) "$count Geräte mit MAC/Hersteller ergänzt"
                                            else "Keine neuen MAC-Einträge in der ARP-Tabelle"
                                        )
                                    }
                                },
                                enabled = !isLoadingDiag,
                                shape = ExpressivePillShape,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("root_enrich_macs_button")
                            ) {
                                Text("MACs abgleichen")
                            }
                        }
                    }
                }
            }
        }

        // Capabilities Overview
        item {
            SectionEyebrow(title = "Funktionen & Modi", accentColor = ExpressiveEmerald)
        }
        item {
            Surface(
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CapabilityRow("Subnetz-Scan, Port-Scanner & DNS", "Ohne Root", true)
                    CapabilityRow("UPnP / SSDP, mDNS & Wake-on-LAN", "Ohne Root", true)
                    CapabilityRow(
                        "Kernel-ARP-Tabelle (MAC & Hersteller)",
                        if (rootStatus.isRootGranted) "Aktiv (Root)" else "Eingeschränkt",
                        rootStatus.isRootGranted
                    )
                    CapabilityRow(
                        "Vollständige Routing- & Socket-Einsicht",
                        if (rootStatus.isRootGranted) "Aktiv (Root)" else "Fallback-Modus",
                        rootStatus.isRootGranted
                    )
                }
            }
        }

        // Tabs for live kernel read-only tables
        item {
            ExpressiveSegmentedTabs(
                tabs = listOf("ARP (${arpEntries.size})", "Routen", "Sockets", "Interfaces"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )
        }

        when (selectedTab) {
            0 -> {
                if (arpEntries.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Lan,
                            title = if (isLoadingDiag) "Lese Nachbartabelle…" else "Keine ARP-Einträge lesbar",
                            subtitle = "Android 10+ sperrt den Zugriff auf die Kernel-ARP-Tabelle ohne Root-Freigabe. Mit Root oder einem vorherigen LAN-Scan erscheinen hier MAC-Adressen."
                        )
                    }
                } else {
                    items(arpEntries, key = { "${it.ip}_${it.mac}" }) { entry ->
                        Surface(
                            shape = AsymmetricCompactShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.ip, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${entry.mac} · ${entry.vendor}",
                                        fontFamily = DmSans,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Interface ${entry.iface} · ${entry.source}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                ExpressivePillBadge(
                                    text = entry.state,
                                    color = if (entry.state in setOf("REACHABLE", "COMPLETE")) ExpressiveEmerald else ExpressiveBlue
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                if (routes.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.AltRoute,
                            title = if (isLoadingDiag) "Lese Routing-Tabelle…" else "Keine Routen verfügbar",
                            subtitle = "Tippe oben auf Aktualisieren oder aktiviere den Root-Zugriff für die vollständige Haupttabelle."
                        )
                    }
                } else {
                    items(routes, key = { it.raw }) { route ->
                        Surface(
                            shape = AsymmetricCompactShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (route.isDefault) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (route.isDefault) "Standard-Route (Default Gateway)" else "Subnetz-Route",
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    route.iface?.let { iface ->
                                        ExpressivePillBadge(text = iface, color = ExpressivePurple)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = route.raw,
                                    fontFamily = DmSans,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            2 -> {
                if (sockets.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Hub,
                            title = if (isLoadingDiag) "Lese aktive Sockets…" else "Keine Socket-Daten verfügbar",
                            subtitle = "Android beschränkt /proc/net/tcp und ss -tunap auf modernen Versionen; mit Root sind alle aktiven Verbindungen sichtbar."
                        )
                    }
                } else {
                    items(sockets, key = { "${it.protocol}_${it.localAddress}_${it.remoteAddress}_${it.state}" }) { s ->
                        Surface(
                            shape = AsymmetricCompactShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ExpressivePillBadge(
                                        text = s.protocol,
                                        color = if (s.protocol.startsWith("TCP")) ExpressiveBlue else ExpressivePurple
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    ExpressivePillBadge(
                                        text = s.state,
                                        color = if (s.state == "ESTABLISHED" || s.state == "LISTEN") ExpressiveEmerald else ExpressiveAmber
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${s.localAddress}  →  ${s.remoteAddress}",
                                    fontFamily = DmSans,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                s.process?.takeIf { it.isNotBlank() }?.let { proc ->
                                    Text(
                                        text = proc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    DiagnosticTerminal(
                        lines = if (ifaceDump.isBlank()) emptyList() else ifaceDump.lines(),
                        title = "IP ADDR SHOW",
                        onClear = { viewModel.clearInterfaceDump() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun CapabilityRow(
    title: String,
    badge: String,
    available: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (available) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
            contentDescription = null,
            tint = if (available) ExpressiveEmerald else ExpressiveAmber,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        ExpressivePillBadge(
            text = badge,
            color = if (available) ExpressiveEmerald else ExpressiveAmber
        )
    }
}
