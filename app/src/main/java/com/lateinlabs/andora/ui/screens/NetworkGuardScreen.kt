package com.lateinlabs.andora.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lateinlabs.andora.data.model.GuardAlert
import com.lateinlabs.andora.data.model.GuardSeverity
import com.lateinlabs.andora.data.service.KnownNetworksService
import com.lateinlabs.andora.data.service.NetworkScannerService
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.AndoraLoadingIndicator
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.andoraColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NetworkGuardScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val wifi by viewModel.wifiDetails.collectAsState()
    val arpEntries by viewModel.arpTable.collectAsState()
    val baselines by viewModel.guardBaselines.collectAsState()
    val alerts by viewModel.guardAlerts.collectAsState()
    val isChecking by viewModel.isCheckingGuard.collectAsState()
    val lastCheckMs by viewModel.lastGuardCheckMs.collectAsState()

    val currentNetId = remember(wifi) {
        val local = wifi?.localIp.orEmpty()
        if (wifi != null && local.isNotBlank()) {
            KnownNetworksService.networkIdFor(wifi, NetworkScannerService.subnetPrefixOf(local))
        } else ""
    }
    val activeBaseline = baselines[currentNetId]
    val activeAlerts = remember(alerts) { alerts.filterNot { it.acknowledged } }
    val criticalCount = activeAlerts.count { it.severity == GuardSeverity.CRITICAL }
    val dateFmt = remember { SimpleDateFormat("dd.MM. HH:mm", Locale.GERMANY) }

    LaunchedEffect(Unit) {
        if (lastCheckMs == null) {
            viewModel.runNetworkGuardCheck(silent = true)
        }
    }

    val semantic = MaterialTheme.andoraColors
    val heroColor = when {
        criticalCount > 0 -> MaterialTheme.colorScheme.error
        activeAlerts.isNotEmpty() -> semantic.warning
        activeBaseline != null -> semantic.online
        else -> MaterialTheme.colorScheme.primary
    }
    val heroBg = heroColor.copy(alpha = 0.12f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("guard_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("LAN-Wächter", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Defensive Erkennung von ARP-, DNS- & DHCP-Änderungen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (alerts.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            viewModel.clearGuardAlerts()
                            onShowMessage("Hinweise zurückgesetzt.")
                        },
                        modifier = Modifier.testTag("guard_clear_alerts")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hinweise löschen")
                    }
                }
            }
        }

        // Status Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = heroBg
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = heroColor, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isChecking) {
                                    AndoraLoadingIndicator(size = 22.dp, color = MaterialTheme.colorScheme.surface)
                                } else {
                                    Icon(
                                        imageVector = when {
                                            criticalCount > 0 -> Icons.Rounded.GppMaybe
                                            activeAlerts.isNotEmpty() -> Icons.Rounded.Warning
                                            activeBaseline != null -> Icons.Rounded.GppGood
                                            else -> Icons.Rounded.Shield
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    criticalCount > 0 -> "$criticalCount kritische Warnung(en)"
                                    activeAlerts.isNotEmpty() -> "${activeAlerts.size} Änderungshinweis(e)"
                                    activeBaseline != null -> "Keine Abweichungen erkannt"
                                    else -> "Basislinie empfohlen"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = buildString {
                                    append(wifi?.ssid ?: "Kein WLAN")
                                    append(" · ${arpEntries.size} ARP-Einträge")
                                    lastCheckMs?.let { append(" · ${dateFmt.format(Date(it))}") }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                viewModel.runNetworkGuardCheck(silent = false) { count ->
                                    onShowMessage(
                                        if (count == 0) "Prüfung abgeschlossen: keine Auffälligkeiten."
                                        else "$count Auffälligkeit(en) erkannt."
                                    )
                                }
                            },
                            enabled = !isChecking,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("guard_check_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Jetzt prüfen")
                        }
                        FilledTonalButton(
                            onClick = {
                                viewModel.saveCurrentGuardBaseline { _, msg -> onShowMessage(msg) }
                            },
                            enabled = !isChecking && wifi != null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("guard_save_baseline_button")
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Basis speichern")
                        }
                    }
                }
            }
        }

        // Active Alerts
        item {
            SectionEyebrow("Aktive Warnungen (${activeAlerts.size})")
        }
        if (activeAlerts.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.CheckCircle,
                    title = "Alles ruhig im lokalen Netz",
                    subtitle = if (activeBaseline == null) {
                        "Speichere einmalig die Basislinie dieses Netzwerks, um künftige Gateway-MAC-, DNS- und DHCP-Änderungen zu erkennen."
                    } else {
                        "Alle überprüften ARP-, Gateway-, DNS- und DHCP-Werte stimmen mit deiner gespeicherten Basislinie überein."
                    }
                )
            }
        } else {
            items(activeAlerts, key = { it.id }) { alert ->
                GuardAlertCard(
                    alert = alert,
                    dateFmt = dateFmt,
                    onAcknowledge = { viewModel.acknowledgeGuardAlert(alert.id) }
                )
            }
        }

        // Current Network Baseline Inspector
        item {
            SectionEyebrow("Vertrauenswürdige Basislinie")
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activeBaseline == null) {
                        Text(
                            "Für das aktuelle Netzwerk ist noch keine Basislinie gespeichert.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        BaselineRow("Netzwerk", activeBaseline.networkLabel)
                        BaselineRow("Gateway-IP", activeBaseline.gatewayIp.ifBlank { "—" })
                        BaselineRow("Gateway-MAC", activeBaseline.gatewayMac.ifBlank { "Nicht lesbar (Android-Beschränkung)" })
                        BaselineRow("DHCP-Server", activeBaseline.dhcpServerIp.ifBlank { "Nicht gemeldet" })
                        BaselineRow("DNS-Server", activeBaseline.dnsServers.joinToString(", ").ifBlank { "—" })
                        BaselineRow("Überwachte ARP-Einträge", activeBaseline.ipToMac.size.toString())
                        BaselineRow("Gespeichert", dateFmt.format(Date(activeBaseline.savedAtMs)))
                        TextButton(
                            onClick = {
                                viewModel.deleteGuardBaseline(activeBaseline.networkId)
                                onShowMessage("Basislinie gelöscht.")
                            },
                            modifier = Modifier.testTag("guard_delete_baseline")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Basislinie entfernen")
                        }
                    }
                }
            }
        }

        // Defensive scope / OS notes
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Der LAN-Wächter arbeitet rein defensiv und lesend: Er vergleicht die ARP-Tabelle, " +
                            "Gateway-MAC, doppelte MAC-Zuordnungen sowie die vom System gemeldeten DHCP- und DNS-Server " +
                            "gegen deine Basislinie. Auf Android 10+ ohne Root sind ARP-Einträge und Roh-DHCP-Antworten " +
                            "teilweise systemseitig eingeschränkt.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun BaselineRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun GuardAlertCard(
    alert: GuardAlert,
    dateFmt: SimpleDateFormat,
    onAcknowledge: () -> Unit
) {
    val semantic = MaterialTheme.andoraColors
    val badgeColor = when (alert.severity) {
        GuardSeverity.CRITICAL -> MaterialTheme.colorScheme.error
        GuardSeverity.WARNING -> semantic.warning
        GuardSeverity.INFO -> MaterialTheme.colorScheme.primary
    }
    val badgeLabel = when (alert.severity) {
        GuardSeverity.CRITICAL -> "Kritisch"
        GuardSeverity.WARNING -> "Warnung"
        GuardSeverity.INFO -> "Info"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressivePillBadge(text = badgeLabel, color = badgeColor)
                Text(
                    dateFmt.format(Date(alert.detectedAtMs)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(alert.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(alert.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!alert.previousValue.isNullOrBlank() || !alert.currentValue.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (!alert.previousValue.isNullOrBlank()) {
                            Text(
                                "Vorher: ${alert.previousValue}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!alert.currentValue.isNullOrBlank()) {
                            Text(
                                "Jetzt: ${alert.currentValue}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = badgeColor
                            )
                        }
                    }
                }
            }
            Text(
                alert.recommendation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onAcknowledge, modifier = Modifier.testTag("guard_ack_${alert.type.name}")) {
                    Text("Bestätigen")
                }
            }
        }
    }
}
