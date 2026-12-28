package com.lateinlabs.andora.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.ExpressiveSegmentedTabs
import com.lateinlabs.andora.ui.components.LatencySparkline
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressiveRed
import com.lateinlabs.andora.ui.theme.DmSans
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MonitoringScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val hosts by viewModel.monitoredHosts.collectAsState()
    val snapshots by viewModel.snapshots.collectAsState()
    val alertDiff by viewModel.pendingAlertDiff.collectAsState()
    val devices by viewModel.devices.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var newIp by remember { mutableStateOf("") }
    var newLabel by remember { mutableStateOf("") }
    var refreshing by remember { mutableStateOf(false) }
    val timeFmt = remember { SimpleDateFormat("dd.MM.yyyy · HH:mm", Locale.GERMANY) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("monitoring_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Text("Monitoring", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                if (selectedTab == 0) {
                    IconButton(
                        onClick = {
                            refreshing = true
                            viewModel.refreshMonitoredHosts { refreshing = false }
                        },
                        modifier = Modifier.testTag("monitoring_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Hosts jetzt prüfen")
                    }
                    IconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("monitoring_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Host hinzufügen")
                    }
                }
            }
        }

        item {
            ExpressiveSegmentedTabs(
                tabs = listOf("UPTIME", "SNAPSHOTS"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )
        }

        alertDiff?.let { diff ->
            item {
                Surface(
                    shape = AsymmetricCardShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Abweichung vom letzten Snapshot",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        if (diff.newDevices.isNotEmpty()) {
                            Text(
                                "Neu: ${diff.newDevices.joinToString { it.ip }}",
                                fontFamily = DmSans,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        if (diff.missingDevices.isNotEmpty()) {
                            Text(
                                "Abwesend: ${diff.missingDevices.joinToString { it.ip }}",
                                fontFamily = DmSans,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { viewModel.acknowledgeAlertDiff() }) { Text("Bestätigen") }
                            if (diff.newDevices.isNotEmpty()) {
                                TextButton(onClick = {
                                    diff.newDevices.forEach { viewModel.ignoreIp(it.ip) }
                                }) { Text("Neue ignorieren") }
                            }
                        }
                    }
                }
            }
        }

        if (selectedTab == 0) {
            if (hosts.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.MonitorHeart,
                        title = "Keine überwachten Hosts",
                        subtitle = "Füge Router, Server oder NAS hinzu, um Uptime und Latenz zu verfolgen."
                    )
                }
            } else {
                items(hosts, key = { it.ip }) { host ->
                    val statusColor = if (host.isCurrentlyOnline) ExpressiveEmerald else ExpressiveRed
                    val sparkValues = host.recentHistory.filter { it.isOnline && it.responseTimeMs > 0 }.map { it.responseTimeMs }
                    Surface(
                        shape = AsymmetricCardShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(host.label, style = MaterialTheme.typography.titleSmall)
                                    Text(host.ip, fontFamily = DmSans, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                }
                                ExpressivePillBadge(
                                    text = if (host.recentHistory.isEmpty()) "Neu" else "${"%.0f".format(host.uptimePercentage)}% UP",
                                    color = statusColor
                                )
                                IconButton(
                                    onClick = { viewModel.removeMonitoredHost(host.ip) },
                                    modifier = Modifier.testTag("monitoring_remove_${host.ip}")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Entfernen", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (host.recentHistory.isNotEmpty()) {
                                Text(
                                    text = "Prüfungen: ${host.recentHistory.size} · Ø ${host.avgResponseTimeMs.toInt()} ms" +
                                        (if (refreshing) " · aktualisiere…" else ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (sparkValues.size >= 2) {
                                LatencySparkline(valuesMs = sparkValues, color = statusColor)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                FilledTonalButton(
                    onClick = {
                        viewModel.createSnapshot()
                        onShowMessage(if (devices.isNotEmpty()) "Snapshot erstellt" else "Erst einen Scan starten")
                    },
                    enabled = devices.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("monitoring_create_snapshot"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Aktuellen Stand als Snapshot speichern")
                }
            }

            if (snapshots.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.History,
                        title = "Noch keine Snapshots",
                        subtitle = "Speichere nach einem Scan einen Referenz-Snapshot für Änderungs-Warnungen."
                    )
                }
            } else {
                items(snapshots, key = { it.id }) { snap ->
                    Surface(
                        shape = AsymmetricCardShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = snap.label ?: "Subnetz ${snap.subnetPrefix}.0/24",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${timeFmt.format(Date(snap.timestampMs))} · ${snap.deviceCount} Geräte",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteSnapshot(snap.id) },
                                modifier = Modifier.testTag("snapshot_delete_${snap.id}")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Snapshot löschen")
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Host überwachen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newIp,
                        onValueChange = { newIp = it },
                        label = { Text("IPv4-Adresse") },
                        singleLine = true,
                        modifier = Modifier.testTag("monitoring_ip_input")
                    )
                    OutlinedTextField(
                        value = newLabel,
                        onValueChange = { newLabel = it },
                        label = { Text("Bezeichnung") },
                        singleLine = true,
                        modifier = Modifier.testTag("monitoring_label_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addMonitoredHost(newIp, newLabel)
                        newIp = ""
                        newLabel = ""
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("monitoring_dialog_save")
                ) { Text("Hinzufügen") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Abbrechen") }
            }
        )
    }
}
