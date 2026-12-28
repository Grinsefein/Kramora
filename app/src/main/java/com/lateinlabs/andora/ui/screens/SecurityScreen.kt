package com.lateinlabs.andora.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.data.model.DeviceVulnReport
import com.lateinlabs.andora.data.model.VulnSeverity
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.AndoraLoadingIndicator
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.AsymmetricCompactShape
import com.lateinlabs.andora.ui.theme.AsymmetricHeroShape
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressiveRed
import com.lateinlabs.andora.ui.theme.DmSans

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val devices by viewModel.devices.collectAsState()
    val reports by viewModel.securityReports.collectAsState()
    val isAuditing by viewModel.isAuditing.collectAsState()
    var selectedReport by remember { mutableStateOf<DeviceVulnReport?>(null) }

    val totalCritical = reports.values.sumOf { it.criticalCount }
    val totalHigh = reports.values.sumOf { it.highCount }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("security_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Text("Sicherheits-Audit", style = MaterialTheme.typography.headlineSmall)
            }
        }

        item {
            Surface(
                shape = AsymmetricHeroShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = ExpressiveEmerald)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Defensive Port- & Banner-Prüfung", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${reports.size} geprüfte Geräte · $totalCritical kritisch · $totalHigh hoch",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isAuditing) AndoraLoadingIndicator(size = 28.dp)
                    }

                    Button(
                        onClick = { viewModel.auditAllDevices() },
                        enabled = !isAuditing && devices.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("security_audit_all_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(if (isAuditing) "Prüfung läuft…" else "Alle Geräte prüfen", fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = { viewModel.exportDevicesCsv() },
                            label = { Text("CSV Export") },
                            leadingIcon = { Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("security_export_csv")
                        )
                        AssistChip(
                            onClick = { viewModel.exportDevicesJson() },
                            label = { Text("JSON Export") },
                            leadingIcon = { Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("security_export_json")
                        )
                    }
                }
            }
        }

        item {
            SectionEyebrow(title = "Geräte (${devices.size})")
        }

        if (devices.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.VerifiedUser,
                    title = "Keine Geräte gescannt",
                    subtitle = "Führe zuerst einen Netzwerk-Scan auf dem Scan-Tab durch."
                )
            }
        } else {
            items(devices, key = { it.ip }) { device ->
                val report = reports[device.ip]
                val riskColor = when (report?.overallRisk) {
                    VulnSeverity.CRITICAL, VulnSeverity.HIGH -> ExpressiveRed
                    VulnSeverity.MEDIUM -> ExpressiveAmber
                    else -> ExpressiveEmerald
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AsymmetricCardShape)
                        .clickable {
                            if (report != null) selectedReport = report
                            else viewModel.auditDevice(device)
                        },
                    shape = AsymmetricCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (report != null) riskColor
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(viewModel.displayNameFor(device), style = MaterialTheme.typography.titleSmall)
                            Text(
                                device.ip,
                                fontFamily = DmSans,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = report?.let { "${it.totalIssues} Hinweise · ${device.openPorts.size} offene Ports" }
                                    ?: "Tippen zum Prüfen",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (report != null) {
                            ExpressivePillBadge(
                                text = "Score ${report.riskScore}",
                                color = riskColor
                            )
                        } else {
                            ExpressivePillBadge(text = "Audit", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    selectedReport?.let { rep ->
        ModalBottomSheet(onDismissRequest = { selectedReport = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${rep.deviceLabel} (${rep.deviceIp})", style = MaterialTheme.typography.titleLarge)
                if (rep.vulnerabilities.isEmpty()) {
                    Text("Keine bekannten Schwachstellen oder unsicheren Ports erkannt.", color = ExpressiveEmerald)
                } else {
                    rep.vulnerabilities.forEach { v ->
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
