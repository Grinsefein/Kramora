package com.lateinlabs.andora.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.data.model.PortStatus
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.AndoraLinearProgressBar
import com.lateinlabs.andora.ui.components.AndoraLoadingIndicator
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.components.expressivePressScale
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.AsymmetricCompactShape
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveChipShape
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressiveInputShape
import com.lateinlabs.andora.ui.theme.ExpressivePillShape
import com.lateinlabs.andora.ui.theme.ExpressiveRed
import com.lateinlabs.andora.ui.theme.DmSans

@Composable
fun PortScannerScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val state by viewModel.portScannerState.collectAsState()
    val devices by viewModel.devices.collectAsState()

    val visibleResults = if (state.showClosed) state.results
    else state.results.filter { it.status != PortStatus.CLOSED }
    val openCount = state.results.count { it.status == PortStatus.OPEN }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("portscan_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Text("Port Scanner", style = MaterialTheme.typography.headlineSmall)
            }
        }

        item {
            Surface(
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.targetIp,
                        onValueChange = viewModel::updatePortScannerTarget,
                        label = { Text("Ziel-IP (IPv4)") },
                        placeholder = { Text("192.168.1.1") },
                        singleLine = true,
                        shape = ExpressiveInputShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("portscan_target_input")
                    )

                    if (devices.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            devices.take(8).forEach { dev ->
                                FilterChip(
                                    selected = state.targetIp == dev.ip,
                                    onClick = { viewModel.updatePortScannerTarget(dev.ip) },
                                    shape = ExpressiveChipShape,
                                    label = { Text(dev.ip, fontFamily = DmSans, fontSize = 11.5.sp) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.portSpec,
                        onValueChange = viewModel::updatePortScannerSpec,
                        label = { Text("Ports (z. B. 22,80,443,8000-8100)") },
                        singleLine = true,
                        shape = ExpressiveInputShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("portscan_spec_input")
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Standard" to "21,22,23,53,80,139,443,445,3306,3389,5432,5900,8080,8443",
                            "Web" to "80,443,8000,8008,8080,8443,8888",
                            "Top 1-1024" to "1-1024",
                            "DB & IoT" to "1433,1883,3306,5432,6379,8883,27017"
                        ).forEach { (label, spec) ->
                            FilterChip(
                                selected = state.portSpec == spec,
                                onClick = { viewModel.updatePortScannerSpec(spec) },
                                shape = ExpressiveChipShape,
                                label = { Text(label) }
                            )
                        }
                    }

                    state.error?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = ExpressiveRed)
                    }

                    val scanInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            if (state.isScanning) viewModel.cancelPortScan()
                            else viewModel.startPortScan()
                        },
                        interactionSource = scanInteraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .expressivePressScale(scanInteraction)
                            .testTag("portscan_start_button"),
                        shape = ExpressivePillShape,
                        colors = if (state.isScanning) {
                            ButtonDefaults.buttonColors(containerColor = ExpressiveRed, contentColor = Color.White)
                        } else {
                            ButtonDefaults.buttonColors()
                        }
                    ) {
                        Icon(
                            if (state.isScanning) Icons.Rounded.Close else Icons.Rounded.Radar,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (state.isScanning) "Stoppen" else "Ports scannen", fontWeight = FontWeight.Bold)
                    }

                    if (state.isScanning) {
                        AndoraLinearProgressBar(progress = state.progress)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AndoraLoadingIndicator(size = 20.dp, outlined = true)
                            Text(
                                text = if (state.isVerifying) {
                                    "Verifiziere gefilterte Ports · Port ${state.currentPort} · ${(state.progress * 100).toInt()}%"
                                } else {
                                    "Prüfe Port ${state.currentPort} · ${(state.progress * 100).toInt()}%"
                                },
                                fontFamily = DmSans,
                                fontSize = 11.sp,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    state.inferredOs?.let { os ->
                        ExpressivePillBadge(text = "OS: $os", color = ExpressiveEmerald)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionEyebrow(
                    title = "Ergebnisse ($openCount offen)",
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Geschlossene", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(6.dp))
                    Switch(
                        checked = state.showClosed,
                        onCheckedChange = { viewModel.togglePortScannerShowClosed() },
                        modifier = Modifier.testTag("portscan_show_closed_switch")
                    )
                }
            }
        }

        if (visibleResults.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Radar,
                    title = if (state.isScanning) "Scan läuft…" else "Keine Treffer",
                    subtitle = "Wähle ein Ziel und starte den TCP-Connect-Scan."
                )
            }
        } else {
            items(visibleResults, key = { it.port }) { res ->
                val badgeColor = when (res.status) {
                    PortStatus.OPEN -> ExpressiveEmerald
                    PortStatus.FILTERED -> ExpressiveAmber
                    PortStatus.CLOSED -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val statusText = when (res.status) {
                    PortStatus.OPEN -> "OFFEN"
                    PortStatus.FILTERED -> "GEFILTERT"
                    PortStatus.CLOSED -> "ZU"
                }
                Surface(
                    shape = AsymmetricCompactShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressivePillBadge(text = "${res.port}", color = badgeColor)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.serviceName, style = MaterialTheme.typography.titleSmall)
                            val detail = res.version ?: res.banner
                            if (!detail.isNullOrBlank()) {
                                Text(
                                    text = detail,
                                    fontFamily = DmSans,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                        ExpressivePillBadge(text = statusText, color = badgeColor)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
