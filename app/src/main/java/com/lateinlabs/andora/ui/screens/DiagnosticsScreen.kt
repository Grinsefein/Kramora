package com.lateinlabs.andora.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lateinlabs.andora.data.service.DiagnosticsService
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.DiagnosticTerminal
import com.lateinlabs.andora.ui.components.ExpressiveSegmentedTabs
import com.lateinlabs.andora.ui.components.expressivePressScale
import com.lateinlabs.andora.ui.theme.ExpressiveChipShape
import com.lateinlabs.andora.ui.theme.ExpressiveInputShape
import com.lateinlabs.andora.ui.theme.ExpressivePillShape
import com.lateinlabs.andora.ui.theme.ExpressiveRed
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun DiagnosticsScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val wifi by viewModel.wifiDetails.collectAsState()
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var target by remember { mutableStateOf(wifi?.gatewayIp?.takeIf { it != "—" } ?: "1.1.1.1") }
    var runningJob by remember { mutableStateOf<Job?>(null) }
    val outputLines = remember { mutableStateListOf<String>() }

    val isRunning = runningJob?.isActive == true
    val tabLabels = listOf("PING", "TRACE", "DNS")

    fun runCommand() {
        val clean = target.trim()
        if (!DiagnosticsService.isValidTarget(clean)) {
            outputLines.add("Fehler: Ungültiger Hostname oder ungültige IP-Adresse.")
            return
        }
        runningJob?.cancel()
        outputLines.clear()

        runningJob = scope.launch {
            when (selectedTab) {
                0 -> {
                    outputLines.add("$ ping -c 10 $clean")
                    viewModel.addLog("PING", "INFO", "Starte Ping auf $clean")
                    var okCount = 0
                    DiagnosticsService.pingHost(clean, count = 10).collect { pkt ->
                        if (pkt.success) {
                            okCount++
                            outputLines.add("seq=${pkt.sequence} · ok · ttl=${pkt.ttl} · ${pkt.responseTimeMs} ms")
                        } else {
                            outputLines.add("seq=${pkt.sequence} · timeout / Verlust")
                        }
                    }
                    outputLines.add("--- Ergebnis: $okCount/10 Antworten empfangen ---")
                }
                1 -> {
                    outputLines.add("$ traceroute $clean (max 20 Hops)")
                    viewModel.addLog("TRACE", "INFO", "Starte Traceroute auf $clean")
                    DiagnosticsService.traceroute(clean, maxHops = 20).collect { hop ->
                        if (hop.ip == "*") {
                            outputLines.add("${hop.hop.toString().padStart(2)}  *  timeout")
                        } else {
                            outputLines.add("${hop.hop.toString().padStart(2)}  ${hop.ip}  ${hop.rttMs} ms")
                        }
                    }
                    outputLines.add("--- Traceroute abgeschlossen ---")
                }
                else -> {
                    outputLines.add("$ dns lookup $clean (A/AAAA/PTR/MX/NS/TXT/CNAME)")
                    viewModel.addLog("DNS", "INFO", "DNS-Lookup für $clean")
                    val records = DiagnosticsService.dnsLookup(clean)
                    if (records.isEmpty()) {
                        outputLines.add("Keine DNS-Einträge gefunden (Fehler oder Timeout).")
                    } else {
                        records.forEach { rec ->
                            outputLines.add("${rec.recordType.padEnd(6)} ${rec.value} (TTL ${rec.ttl}s)")
                        }
                        outputLines.add("--- OK: ${records.size} Einträge ---")
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("diag_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Text("Diagnose-Terminal", style = MaterialTheme.typography.headlineSmall)
            }
        }

        item {
            ExpressiveSegmentedTabs(
                tabs = tabLabels,
                selectedIndex = selectedTab,
                onSelect = {
                    runningJob?.cancel()
                    selectedTab = it
                }
            )
        }

        item {
            OutlinedTextField(
                value = target,
                onValueChange = { target = it },
                label = { Text(if (selectedTab == 2) "Domain oder Hostname" else "Ziel-IP oder Hostname") },
                singleLine = true,
                shape = ExpressiveInputShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diag_target_input")
            )
        }

        item {
            val presets = buildList {
                wifi?.gatewayIp?.takeIf { it != "—" }?.let { add("Router" to it) }
                add("Cloudflare" to "1.1.1.1")
                add("Google DNS" to "8.8.8.8")
                add("google.com" to "google.com")
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { (label, value) ->
                    FilterChip(
                        selected = target == value,
                        onClick = { target = value },
                        shape = ExpressiveChipShape,
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            val runInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    if (isRunning) runningJob?.cancel() else runCommand()
                },
                interactionSource = runInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .expressivePressScale(runInteraction)
                    .testTag("diag_run_button"),
                shape = ExpressivePillShape,
                colors = if (isRunning) {
                    ButtonDefaults.buttonColors(containerColor = ExpressiveRed, contentColor = Color.White)
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) {
                Icon(
                    if (isRunning) Icons.Rounded.Close else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isRunning) "Stoppen" else "${tabLabels[selectedTab]} starten",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item {
            DiagnosticTerminal(
                lines = outputLines,
                title = "${tabLabels[selectedTab]} · $target",
                onClear = { outputLines.clear() }
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
