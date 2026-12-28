package com.lateinlabs.andora.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.lateinlabs.andora.data.model.DeviceStatus
import com.lateinlabs.andora.data.model.NetworkDevice
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.AndoraLinearProgressBar
import com.lateinlabs.andora.ui.components.AndoraLoadingIndicator
import com.lateinlabs.andora.ui.components.ConnectionWarningBanner
import com.lateinlabs.andora.ui.components.DeviceCard
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressiveAnimatedCounter
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.AsymmetricHeroShape
import com.lateinlabs.andora.ui.theme.ExpressiveInputShape
import com.lateinlabs.andora.ui.theme.andoraColors

@Composable
fun ScanScreen(
    viewModel: AndoraViewModel,
    onOpenDevice: (NetworkDevice) -> Unit,
    onOpenPortScanner: (String) -> Unit,
    onOpenWol: (String, String) -> Unit,
    onOpenMonitoring: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val devices by viewModel.devices.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val progress by viewModel.scanProgress.collectAsState()
    val statusLabel by viewModel.scanStatusLabel.collectAsState()
    val scanError by viewModel.scanError.collectAsState()
    val wifi by viewModel.wifiDetails.collectAsState()
    val alertDiff by viewModel.pendingAlertDiff.collectAsState()
    val aliases by viewModel.aliases.collectAsState()
    val semantic = MaterialTheme.andoraColors

    var query by remember { mutableStateOf("") }

    val filteredDevices = remember(devices, query, aliases) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) devices
        else devices.filter { d ->
            val alias = viewModel.displayNameFor(d).lowercase()
            alias.contains(q) || d.ip.contains(q) || d.mac.lowercase().contains(q) ||
                d.vendor.lowercase().contains(q) || d.hostname.lowercase().contains(q)
        }
    }

    val onlineCount by remember(devices) {
        derivedStateOf { devices.count { it.status == DeviceStatus.ONLINE } }
    }
    val riskCount by remember(devices) {
        derivedStateOf { devices.count { it.hasVulnerabilities } }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (wifi == null) {
            item {
                ConnectionWarningBanner(
                    message = "Keine aktive WLAN-Verbindung erkannt. Verbinde dich mit einem lokalen Netzwerk für den Subnetz-Scan."
                )
            }
        }

        if (scanError != null) {
            item {
                ConnectionWarningBanner(message = scanError.orEmpty())
            }
        }

        alertDiff?.let { diff ->
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Netzwerkänderung erkannt",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "${diff.newDevices.size} neu · ${diff.missingDevices.size} abwesend",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        FilledTonalButton(
                            onClick = onOpenMonitoring,
                            modifier = Modifier.testTag("alert_open_monitoring")
                        ) {
                            Text("Prüfen")
                        }
                    }
                }
            }
        }

        // Clean Material Design 3 network summary card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = AsymmetricHeroShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isScanning) {
                                    AndoraLoadingIndicator(
                                        size = 22.dp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Lan,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = wifi?.ssid ?: "Lokales Netzwerk",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = wifi?.let { "${it.localIp} · Gateway ${it.gatewayIp}" } ?: "Offline / Kein Netzwerk",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricTile(
                            label = "Online",
                            count = onlineCount,
                            valueColor = semantic.online,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Gesamt",
                            count = devices.size,
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Hinweise",
                            count = riskCount,
                            valueColor = if (riskCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (isScanning) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AndoraLinearProgressBar(progress = progress)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    } else if (statusLabel.isNotBlank()) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (isScanning) viewModel.cancelNetworkScan()
                                else viewModel.startNetworkScan()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scan_start_stop_button"),
                            colors = if (isScanning) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            }
                        ) {
                            Icon(
                                imageVector = if (isScanning) Icons.Rounded.Close else Icons.Rounded.Radar,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (isScanning) "Stoppen" else "Netzwerk scannen")
                        }
                        if (devices.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = {
                                    viewModel.createSnapshot()
                                    onShowMessage("Snapshot gespeichert (${devices.size} Geräte)")
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("scan_snapshot_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Snapshot")
                            }
                        }
                    }
                }
            }
        }

        if (devices.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scan_search_input"),
                    placeholder = { Text("IP, Hersteller oder Hostname filtern") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Filter löschen")
                            }
                        }
                    },
                    singleLine = true,
                    shape = ExpressiveInputShape
                )
            }
        }

        item {
            SectionEyebrow(title = "Gefundene Geräte (${filteredDevices.size})")
        }

        if (filteredDevices.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Security,
                    title = if (isScanning) "Suche läuft…" else "Noch keine Geräte",
                    subtitle = if (isScanning) {
                        "Das lokale Subnetz wird durchsucht."
                    } else {
                        "Tippe auf „Netzwerk scannen“, um aktive Geräte im WLAN zu finden."
                    }
                )
            }
        } else {
            itemsIndexed(
                items = filteredDevices,
                key = { _, dev -> dev.ip }
            ) { _, dev ->
                DeviceCard(
                    device = dev,
                    displayName = viewModel.displayNameFor(dev),
                    onClick = { onOpenDevice(dev) },
                    onPortScan = { onOpenPortScanner(dev.ip) },
                    onWol = if (dev.hasMac) {
                        {
                            val label = viewModel.displayNameFor(dev)
                            viewModel.sendWol(dev.mac) { res ->
                                onShowMessage(
                                    if (res.isSuccess) "Magic Packet an $label gesendet"
                                    else "WoL fehlgeschlagen: ${res.exceptionOrNull()?.message}"
                                )
                            }
                            onOpenWol(dev.mac, label)
                        }
                    } else null
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetricTile(
    label: String,
    count: Int,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            ExpressiveAnimatedCounter(count = count) { value ->
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                    color = valueColor
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
