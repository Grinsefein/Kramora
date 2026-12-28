package com.lateinlabs.andora.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.data.model.DeviceStatus
import com.lateinlabs.andora.data.model.NetworkDevice
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.AndoraLinearProgressBar
import com.lateinlabs.andora.ui.components.AndoraLoadingIndicator
import com.lateinlabs.andora.ui.components.ConnectionWarningBanner
import com.lateinlabs.andora.ui.components.DeviceCard
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressiveAnimatedCounter
import com.lateinlabs.andora.ui.components.ExpressivePulseDot
import com.lateinlabs.andora.ui.components.ExpressiveStaggeredEntrance
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.components.expressivePressScale
import com.lateinlabs.andora.ui.theme.AsymmetricHeroShape
import com.lateinlabs.andora.ui.theme.DmSans
import com.lateinlabs.andora.ui.theme.ExpressiveInputShape
import com.lateinlabs.andora.ui.theme.ExpressivePillShape
import com.lateinlabs.andora.ui.theme.Nunito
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (wifi == null) {
            item {
                ExpressiveStaggeredEntrance(0) {
                    ConnectionWarningBanner(
                        message = "Keine aktive WLAN-Verbindung erkannt. Verbinde dich mit einem lokalen Netzwerk für den Subnetz-Scan."
                    )
                }
            }
        }

        if (scanError != null) {
            item {
                ExpressiveStaggeredEntrance(0) {
                    ConnectionWarningBanner(message = scanError.orEmpty())
                }
            }
        }

        alertDiff?.let { diff ->
            item {
                ExpressiveStaggeredEntrance(0) {
                    Surface(
                        shape = AsymmetricHeroShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Netzwerkänderung erkannt",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "${diff.newDevices.size} neu · ${diff.missingDevices.size} abwesend seit letztem Snapshot",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            FilledTonalButton(
                                onClick = onOpenMonitoring,
                                shape = ExpressivePillShape,
                                modifier = Modifier.testTag("alert_open_monitoring")
                            ) {
                                Text("Prüfen")
                            }
                        }
                    }
                }
            }
        }

        // Solid Material 3 Expressive Hero Card with live KPI strip & wavy progress
        item {
            ExpressiveStaggeredEntrance(0) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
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
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ExpressivePulseDot(
                                        color = when {
                                            isScanning -> MaterialTheme.colorScheme.primary
                                            wifi != null -> semantic.online
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        isPulsing = isScanning || wifi != null,
                                        size = 8.dp
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = wifi?.ssid ?: "Lokales Netzwerk",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = wifi?.let { "${it.localIp} · Gateway ${it.gatewayIp}" } ?: "Offline / Kein Netzwerk",
                                    fontFamily = DmSans,
                                    fontSize = 12.5.sp,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isScanning) {
                                AndoraLoadingIndicator(size = 44.dp, outlined = true)
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Lan,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                            Spacer(Modifier.height(16.dp))

                            // Expressive Rolling KPI Strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KpiStatTile(
                                    label = "Online",
                                    count = onlineCount,
                                    accent = semantic.online,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiStatTile(
                                    label = "Gesamt",
                                    count = devices.size,
                                    accent = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiStatTile(
                                    label = "Hinweise",
                                    count = riskCount,
                                    accent = if (riskCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (isScanning) {
                                Spacer(Modifier.height(16.dp))
                                AndoraLinearProgressBar(progress = progress)
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = statusLabel,
                                        fontFamily = DmSans,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${(progress * 100).toInt()}%",
                                        fontFamily = DmSans,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                val scanInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = {
                                        if (isScanning) viewModel.cancelNetworkScan()
                                        else viewModel.startNetworkScan()
                                    },
                                    interactionSource = scanInteraction,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .expressivePressScale(scanInteraction)
                                        .testTag("scan_start_stop_button"),
                                    shape = ExpressivePillShape,
                                    colors = if (isScanning) {
                                        ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError
                                        )
                                    } else {
                                        ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isScanning) Icons.Rounded.Close else Icons.Rounded.Radar,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isScanning) "Stoppen" else "Netzwerk scannen",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                if (devices.isNotEmpty()) {
                                    val snapInteraction = remember { MutableInteractionSource() }
                                    FilledTonalButton(
                                        onClick = {
                                            viewModel.createSnapshot()
                                            onShowMessage("Snapshot gespeichert (${devices.size} Geräte)")
                                        },
                                        interactionSource = snapInteraction,
                                        modifier = Modifier
                                            .height(52.dp)
                                            .expressivePressScale(snapInteraction)
                                            .testTag("scan_snapshot_button"),
                                        shape = ExpressivePillShape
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
            }

        if (devices.isNotEmpty()) {
            item {
                ExpressiveStaggeredEntrance(1) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_search_input"),
                        placeholder = { Text("IP, Hersteller, Hostname filtern…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Filter löschen")
                                }
                            }
                        },
                        singleLine = true,
                        shape = ExpressiveInputShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                }
            }
        }

        item {
            SectionEyebrow(
                title = "Gefundene Geräte (${filteredDevices.size})",
                accentColor = MaterialTheme.colorScheme.primary
            )
        }

        if (filteredDevices.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Security,
                    title = if (isScanning) "Suche läuft…" else "Noch keine Geräte",
                    subtitle = if (isScanning) {
                        "Das lokale Subnetz wird per TCP & Reachability durchsucht."
                    } else {
                        "Tippe auf „Netzwerk scannen“, um erreichbare Hosts im LAN zu entdecken."
                    }
                )
            }
        } else {
            itemsIndexed(filteredDevices, key = { _, dev -> dev.ip }) { index, device ->
                ExpressiveStaggeredEntrance(index = index.coerceAtMost(6)) {
                    DeviceCard(
                        device = device,
                        displayName = viewModel.displayNameFor(device),
                        onClick = { onOpenDevice(device) },
                        onPortScan = { onOpenPortScanner(device.ip) },
                        onWol = if (device.hasMac) {
                            {
                                viewModel.sendWol(device.mac) { res ->
                                    onShowMessage(
                                        if (res.isSuccess) "Magic Packet an ${device.mac} gesendet"
                                        else "WoL fehlgeschlagen"
                                    )
                                }
                            }
                        } else null
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun KpiStatTile(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            ExpressiveAnimatedCounter(count = count) { value ->
                Text(
                    text = value.toString(),
                    fontFamily = Nunito,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 28.sp,
                    lineHeight = 30.sp,
                    color = accent,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
