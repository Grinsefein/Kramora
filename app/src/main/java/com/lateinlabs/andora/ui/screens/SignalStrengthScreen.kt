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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.data.model.SignalSample
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.RssiLineChart
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressiveRed
import com.lateinlabs.andora.ui.theme.DmSans
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignalStrengthScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val wifi by viewModel.wifiDetails.collectAsState()
    val samples = remember { mutableStateListOf<SignalSample>() }
    var intervalMs by remember { mutableIntStateOf(1000) }
    var minDbm by remember { mutableIntStateOf(-100) }
    var maxDbm by remember { mutableIntStateOf(-30) }
    var showLabels by remember { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(intervalMs) {
        while (true) {
            val rssi = viewModel.wifiService.getCurrentRssi() ?: wifi?.rssi ?: -70
            samples.add(SignalSample(rssi = rssi, timestampMs = System.currentTimeMillis()))
            if (samples.size > 60) samples.removeAt(0)
            delay(intervalMs.toLong())
        }
    }

    val latest = samples.lastOrNull()?.rssi ?: wifi?.rssi ?: -70
    val minVal = samples.minOfOrNull { it.rssi } ?: latest
    val maxVal = samples.maxOfOrNull { it.rssi } ?: latest
    val avgVal = if (samples.isNotEmpty()) samples.map { it.rssi }.average().toInt() else latest

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("signal_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live-Signalstärke",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = wifi?.ssid ?: "WLAN",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { samples.clear() },
                    modifier = Modifier.testTag("signal_clear_button")
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Verlauf leeren")
                }
                IconButton(
                    onClick = { showSettings = true },
                    modifier = Modifier.testTag("signal_settings_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Diagramm-Einstellungen")
                }
            }
        }

        // Big RSSI readout
        item {
            Surface(
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "$latest dBm",
                                fontFamily = DmSans,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    latest >= -60 -> ExpressiveEmerald
                                    latest >= -75 -> ExpressiveAmber
                                    else -> ExpressiveRed
                                }
                            )
                            Text(
                                text = "${samples.size} Messpunkte · Intervall ${intervalMs} ms",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "MIN $minVal · Ø $avgVal · MAX $maxVal",
                                fontFamily = DmSans,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    RssiLineChart(
                        samples = samples,
                        minDbm = minDbm,
                        maxDbm = maxDbm,
                        showYAxisLabels = showLabels
                    )
                }
            }
        }

        // Reference table
        item {
            SectionEyebrow(title = "Referenzwerte")
        }
        item {
            Surface(
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple("-30 bis -50 dBm", "Ausgezeichnet", ExpressiveEmerald),
                        Triple("-51 bis -65 dBm", "Gut (stabil für Video/VoIP)", ExpressiveEmerald),
                        Triple("-66 bis -75 dBm", "Mäßig (gelegentliche Drops)", ExpressiveAmber),
                        Triple("-76 bis -100 dBm", "Schwach (Verbindungsabbrüche)", ExpressiveRed)
                    ).forEach { (range, desc, color) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(range, fontFamily = DmSans, fontSize = 12.sp, color = color)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        ModalBottomSheet(onDismissRequest = { showSettings = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Diagramm-Einstellungen", style = MaterialTheme.typography.titleLarge)
                Text("Abtastintervall: $intervalMs ms", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(500, 1000, 2000).forEach { ms ->
                        FilterChip(
                            selected = intervalMs == ms,
                            onClick = { intervalMs = ms },
                            label = { Text("${ms} ms") }
                        )
                    }
                }
                Text("Y-Achse Minimum: $minDbm dBm", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = minDbm.toFloat(),
                    onValueChange = { minDbm = it.toInt().coerceAtMost(maxDbm - 20) },
                    valueRange = -110f..-60f
                )
                Text("Y-Achse Maximum: $maxDbm dBm", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = maxDbm.toFloat(),
                    onValueChange = { maxDbm = it.toInt().coerceAtLeast(minDbm + 20) },
                    valueRange = -60f..-10f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Achsenbeschriftung anzeigen", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = showLabels, onCheckedChange = { showLabels = it })
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
