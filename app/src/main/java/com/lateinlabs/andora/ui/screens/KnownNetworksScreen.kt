package com.lateinlabs.andora.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lateinlabs.andora.data.model.KnownDeviceRecord
import com.lateinlabs.andora.data.model.KnownNetwork
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.DeviceIconHelper
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.andoraColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KnownNetworksScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    onOpenPortScanner: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val networks by viewModel.knownNetworks.collectAsState()
    var selectedNetworkId by remember(networks) {
        mutableStateOf(networks.firstOrNull()?.id)
    }
    var mergeSource by remember { mutableStateOf<KnownDeviceRecord?>(null) }

    val selectedNetwork = remember(networks, selectedNetworkId) {
        networks.firstOrNull { it.id == selectedNetworkId } ?: networks.firstOrNull()
    }
    val totalUniqueDevices = remember(networks) { networks.sumOf { it.devices.size } }
    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("known_networks_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bekannte Netzwerke", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Verlauf, IP-Historie & automatische Geräte-Zusammenführung",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (networks.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            viewModel.clearKnownNetworks()
                            onShowMessage("Verlauf bekannter Netzwerke geleert.")
                        },
                        modifier = Modifier.testTag("known_networks_clear")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Verlauf leeren")
                    }
                }
            }
        }

        // Overview stats card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    NetworkStatBlock("Netzwerke", networks.size.toString())
                    NetworkStatBlock("Geräte gesamt", totalUniqueDevices.toString())
                    NetworkStatBlock(
                        "Zusammengeführt",
                        networks.sumOf { n -> n.devices.count { it.mergeReasons.isNotEmpty() } }.toString()
                    )
                }
            }
        }

        if (networks.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.History,
                    title = "Noch keine Netzwerke gespeichert",
                    subtitle = "Nach jedem Netzwerk-Scan speichert Andora automatisch BSSID, Subnetz, IP-Verlauf und erkannte Geräte lokal auf dem Gerät."
                )
            }
            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Button(
                        onClick = {
                            viewModel.startNetworkScan()
                            onShowMessage("Netzwerk-Scan gestartet…")
                        },
                        modifier = Modifier.testTag("known_networks_scan_now")
                    ) {
                        Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Jetzt scannen")
                    }
                }
            }
        } else {
            item {
                SectionEyebrow("Gespeicherte Netzwerke (${networks.size})")
            }
            items(networks, key = { it.id }) { net ->
                KnownNetworkCard(
                    network = net,
                    selected = net.id == selectedNetwork?.id,
                    dateFmt = dateFmt,
                    onClick = { selectedNetworkId = net.id },
                    onDelete = {
                        viewModel.deleteKnownNetwork(net.id)
                        onShowMessage("Netzwerk entfernt.")
                    }
                )
            }

            if (selectedNetwork != null) {
                item {
                    SectionEyebrow("Geräte in ${selectedNetwork.ssid} (${selectedNetwork.devices.size})")
                }
                if (selectedNetwork.devices.isEmpty()) {
                    item {
                        Text(
                            "In diesem Netzwerk wurden noch keine Geräte erfasst.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                } else {
                    items(selectedNetwork.devices, key = { "${selectedNetwork.id}:${it.id}" }) { record ->
                        KnownDeviceCard(
                            record = record,
                            dateFmt = dateFmt,
                            canMerge = selectedNetwork.devices.size >= 2,
                            onMergeClick = { mergeSource = record },
                            onPortScan = { onOpenPortScanner(record.primaryIp) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    val activeMergeSource = mergeSource
    val activeNet = selectedNetwork
    if (activeMergeSource != null && activeNet != null) {
        val candidates = activeNet.devices.filterNot { it.id == activeMergeSource.id }
        AlertDialog(
            onDismissRequest = { mergeSource = null },
            title = { Text("Gerät zusammenführen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Wähle ein zweites Gerät aus, das mit „${activeMergeSource.displayName}“ zusammengeführt werden soll:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    candidates.take(8).forEach { cand ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.mergeKnownDevices(activeNet.id, activeMergeSource.id, cand.id)
                                    mergeSource = null
                                    onShowMessage("Geräte zusammengeführt.")
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(cand.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "${cand.primaryIp}${if (cand.hasMac) " · ${cand.mac}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mergeSource = null }) { Text("Abbrechen") }
            }
        )
    }
}

@Composable
private fun NetworkStatBlock(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun KnownNetworkCard(
    network: KnownNetwork,
    selected: Boolean,
    dateFmt: SimpleDateFormat,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subtleColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("known_network_card_${network.subnetPrefix}"),
        shape = RoundedCornerShape(16.dp),
        color = bg
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (network.bssid != "—") Icons.Rounded.Wifi else Icons.Rounded.Lan,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(network.ssid, style = MaterialTheme.typography.titleMedium, color = contentColor)
                    Text(
                        "${network.subnetPrefix}.0/24 · BSSID: ${network.bssid}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = subtleColor
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Netzwerk entfernen", tint = subtleColor)
                }
            }
            Text(
                "Erste Sichtung: ${dateFmt.format(Date(network.firstSeenMs))} · Zuletzt: ${dateFmt.format(Date(network.lastSeenMs))} · ${network.visitCount}× gescannt",
                style = MaterialTheme.typography.bodySmall,
                color = subtleColor
            )
            if (network.localIpHistory.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Eigene IP:", style = MaterialTheme.typography.labelSmall, color = subtleColor, modifier = Modifier.align(Alignment.CenterVertically))
                    network.localIpHistory.forEach { ip ->
                        ExpressivePillBadge(
                            text = ip,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KnownDeviceCard(
    record: KnownDeviceRecord,
    dateFmt: SimpleDateFormat,
    canMerge: Boolean,
    onMergeClick: () -> Unit,
    onPortScan: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            DeviceIconHelper.iconFor(record.deviceType),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(record.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${record.primaryIp} · ${if (record.hasMac) record.mac else "MAC unbekannt"}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onPortScan) {
                    Icon(Icons.Rounded.Radar, contentDescription = "Ports scannen")
                }
                if (canMerge) {
                    IconButton(onClick = onMergeClick, modifier = Modifier.testTag("merge_device_${record.primaryIp}")) {
                        Icon(Icons.AutoMirrored.Rounded.MergeType, contentDescription = "Zusammenführen")
                    }
                }
            }

            // IP history & merge reasons
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExpressivePillBadge(text = "${record.seenCount}× gesehen", color = MaterialTheme.colorScheme.primary)
                record.mergeReasons.forEach { reason ->
                    ExpressivePillBadge(text = "Match: $reason", color = MaterialTheme.andoraColors.online)
                }
                if (record.ipHistory.size > 1) {
                    record.ipHistory.forEach { ip ->
                        ExpressivePillBadge(text = ip, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            val metaParts = buildList {
                if (record.vendor != "Unbekannt") add(record.vendor)
                record.osFingerprint?.takeIf { it.isNotBlank() }?.let { add(it) }
                if (record.mdnsNames.isNotEmpty()) add("mDNS: ${record.mdnsNames.joinToString(", ")}")
                if (record.openPortNumbers.isNotEmpty()) add("Ports: ${record.openPortNumbers.take(8).joinToString(",")}")
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                "Erstmals: ${dateFmt.format(Date(record.firstSeenMs))} · Zuletzt: ${dateFmt.format(Date(record.lastSeenMs))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
