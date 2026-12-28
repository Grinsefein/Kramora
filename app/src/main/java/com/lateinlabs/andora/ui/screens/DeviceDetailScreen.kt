package com.lateinlabs.andora.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.data.model.DeviceStatus
import com.lateinlabs.andora.data.model.VulnSeverity
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.AndoraLoadingIndicator
import com.lateinlabs.andora.ui.components.DeviceIconHelper
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.ExpressivePulseDot
import com.lateinlabs.andora.ui.components.LatencySparkline
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.AsymmetricCompactShape
import com.lateinlabs.andora.ui.theme.AsymmetricHeroShape
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressiveInputShape
import com.lateinlabs.andora.ui.theme.ExpressivePillShape
import com.lateinlabs.andora.ui.theme.ExpressiveRed
import com.lateinlabs.andora.ui.theme.ExpressiveSheetShape
import com.lateinlabs.andora.ui.theme.DmSans

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceDetailScreen(
    deviceIp: String,
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    onOpenPortScanner: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val devices by viewModel.devices.collectAsState()
    val reports by viewModel.securityReports.collectAsState()
    val latencies by viewModel.deviceLatencyHistory.collectAsState()
    val isAuditing by viewModel.isAuditing.collectAsState()
    val ctx = LocalContext.current

    val device = devices.firstOrNull { it.ip == deviceIp }
    if (device == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
            }
            Text("Gerät nicht mehr im aktuellen Scan-Ergebnis vorhanden.")
        }
        return
    }

    val displayName = viewModel.displayNameFor(device)
    val report = reports[device.ip]
    val history = latencies[device.ip].orEmpty()
    var showAliasDialog by remember { mutableStateOf(false) }
    var aliasInput by remember { mutableStateOf(viewModel.aliasFor(device).orEmpty()) }
    var showReportSheet by remember { mutableStateOf(false) }
    var scanningPorts by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Text("Gerätedetails", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                IconButton(
                    onClick = {
                        aliasInput = viewModel.aliasFor(device).orEmpty()
                        showAliasDialog = true
                    },
                    modifier = Modifier.testTag("detail_alias_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Alias bearbeiten")
                }
            }
        }

        // Hero card
        item {
            val tint = DeviceIconHelper.tintFor(device.deviceType)
            val iconBg = tint.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
            Surface(
                shape = AsymmetricHeroShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(AsymmetricCompactShape)
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            DeviceIconHelper.iconFor(device.deviceType),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ExpressivePulseDot(
                                color = if (device.status == DeviceStatus.ONLINE) ExpressiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                isPulsing = device.status == DeviceStatus.ONLINE,
                                size = 7.dp
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(displayName, style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            device.ip,
                            fontFamily = DmSans,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExpressivePillBadge(
                                text = if (device.status == DeviceStatus.ONLINE) "Online" else "Offline",
                                color = if (device.status == DeviceStatus.ONLINE) ExpressiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ExpressivePillBadge(text = device.discoveredBy, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }

        // Quick Actions Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        viewModel.addMonitoredHost(device.ip, displayName, device.mac)
                        onShowMessage("$displayName zum Monitoring hinzugefügt")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_monitor_button"),
                    shape = ExpressivePillShape
                ) {
                    Icon(Icons.Rounded.MonitorHeart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Monitor", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = { onOpenPortScanner(device.ip) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_portscan_button"),
                    shape = ExpressivePillShape
                ) {
                    Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ports", maxLines = 1)
                }
                if (device.hasMac) {
                    FilledTonalButton(
                        onClick = {
                            viewModel.sendWol(device.mac) { res ->
                                onShowMessage(
                                    if (res.isSuccess) "Magic Packet gesendet" else "WoL fehlgeschlagen"
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_wol_button"),
                        shape = ExpressivePillShape
                    ) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Wake", maxLines = 1)
                    }
                }
            }
        }

        // Network details + latency sparkline
        item {
            SectionEyebrow(title = "Netzwerkdaten")
        }
        item {
            Surface(
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailRow("IPv4-Adresse", device.ip, mono = true)
                    DetailRow("MAC-Adresse", if (device.hasMac) device.mac else "Durch Android eingeschränkt", mono = true)
                    DetailRow("Hersteller (OUI)", device.vendor)
                    DetailRow("Hostname", device.hostname.ifBlank { "—" }, mono = true)
                    DetailRow("Gerätetyp", device.deviceType ?: "Netzwerkgerät")
                    device.osFingerprint?.takeIf { it.isNotBlank() }?.let { os ->
                        DetailRow("OS-Hinweis", os)
                    }
                    DetailRow("Latenz", if (device.responseTimeMs > 0) "${device.responseTimeMs} ms" else "—", mono = true)
                    if (history.size >= 2) {
                        Spacer(Modifier.height(6.dp))
                        Text("Latenzverlauf (ms)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LatencySparkline(valuesMs = history)
                    }
                }
            }
        }

        // Open Ports
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionEyebrow(title = "Offene Ports (${device.openPorts.size})", modifier = Modifier.weight(1f))
                if (scanningPorts) {
                    AndoraLoadingIndicator(size = 24.dp)
                } else {
                    TextButton(
                        onClick = {
                            scanningPorts = true
                            viewModel.scanDevicePorts(device.ip) {
                                scanningPorts = false
                            }
                        },
                        modifier = Modifier.testTag("detail_quick_portscan_button")
                    ) {
                        Text("Jetzt scannen")
                    }
                }
            }
        }

        if (device.openPorts.isEmpty()) {
            item {
                Surface(
                    shape = AsymmetricCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "Noch keine offenen Ports erfasst. Starte einen Port-Scan für diesen Host.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(device.openPorts, key = { it.port }) { p ->
                val isWeb = p.port in setOf(80, 443, 8080, 8443, 8000, 8008)
                Surface(
                    shape = AsymmetricCompactShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressivePillBadge(text = "${p.port}", color = ExpressiveEmerald)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.serviceName, style = MaterialTheme.typography.titleSmall)
                            val meta = p.version ?: p.banner
                            if (!meta.isNullOrBlank()) {
                                Text(
                                    text = meta,
                                    fontFamily = DmSans,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                        if (isWeb) {
                            IconButton(
                                onClick = {
                                    val scheme = if (p.port in setOf(443, 8443)) "https" else "http"
                                    val uri = Uri.parse("$scheme://${device.ip}:${p.port}")
                                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                },
                                modifier = Modifier.testTag("detail_open_web_${p.port}")
                            ) {
                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = "Im Browser öffnen")
                            }
                        }
                    }
                }
            }
        }

        // Security Audit Card
        item {
            SectionEyebrow(title = "Sicherheitsprüfung", accentColor = ExpressiveAmber)
        }
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AsymmetricCardShape)
                    .clickable {
                        if (report != null) showReportSheet = true
                        else viewModel.auditDevice(device)
                    }
                    .testTag("detail_security_card"),
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    when (report?.overallRisk) {
                        VulnSeverity.CRITICAL, VulnSeverity.HIGH -> ExpressiveRed
                        VulnSeverity.MEDIUM -> ExpressiveAmber
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Security,
                        contentDescription = null,
                        tint = when (report?.overallRisk) {
                            VulnSeverity.CRITICAL, VulnSeverity.HIGH -> ExpressiveRed
                            VulnSeverity.MEDIUM -> ExpressiveAmber
                            else -> ExpressiveEmerald
                        }
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (report == null) "Audit ausführen" else "Risiko-Score: ${report.riskScore}/100",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (report == null) "Prüft offene Ports und Banner auf bekannte Risiken."
                            else "${report.totalIssues} Hinweise · Tippen für Bericht",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isAuditing) {
                        AndoraLoadingIndicator(size = 24.dp)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAliasDialog) {
        AlertDialog(
            onDismissRequest = { showAliasDialog = false },
            title = { Text("Geräte-Alias") },
            text = {
                OutlinedTextField(
                    value = aliasInput,
                    onValueChange = { aliasInput = it },
                    label = { Text("Eigener Name") },
                    singleLine = true,
                    shape = ExpressiveInputShape,
                    modifier = Modifier.testTag("alias_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveAlias(device, aliasInput)
                        showAliasDialog = false
                    },
                    shape = ExpressivePillShape,
                    modifier = Modifier.testTag("alias_save_button")
                ) { Text("Speichern") }
            },
            dismissButton = {
                TextButton(onClick = { showAliasDialog = false }) { Text("Abbrechen") }
            }
        )
    }

    if (showReportSheet && report != null) {
        ModalBottomSheet(
            onDismissRequest = { showReportSheet = false },
            shape = ExpressiveSheetShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Sicherheitsbericht · ${report.deviceLabel}", style = MaterialTheme.typography.titleLarge)
                if (report.vulnerabilities.isEmpty()) {
                    Text("Keine Auffälligkeiten erkannt.", color = ExpressiveEmerald)
                } else {
                    report.vulnerabilities.forEach { v ->
                        val color = when (v.severity) {
                            VulnSeverity.CRITICAL, VulnSeverity.HIGH -> ExpressiveRed
                            VulnSeverity.MEDIUM -> ExpressiveAmber
                            else -> ExpressiveEmerald
                        }
                        Surface(
                            shape = AsymmetricCompactShape,
                            color = color.copy(alpha = 0.12f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, color)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ExpressivePillBadge(text = v.severityLabel, color = color)
                                    Spacer(Modifier.width(8.dp))
                                    Text(v.title, style = MaterialTheme.typography.titleSmall)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(v.description, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Empfehlung: ${v.recommendation}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = color
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            fontFamily = if (mono) DmSans else null,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
