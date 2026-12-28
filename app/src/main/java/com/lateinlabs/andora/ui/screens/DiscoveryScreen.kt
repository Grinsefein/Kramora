package com.lateinlabs.andora.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.data.model.SsdpDevice
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.AndoraLoadingIndicator
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.ExpressivePurple
import com.lateinlabs.andora.ui.theme.DmSans

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoveryScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val devices by viewModel.ssdpDevices.collectAsState()
    val scanning by viewModel.isSsdpScanning.collectAsState()
    var selectedCategory by remember { mutableStateOf("Alle") }
    var selectedDevice by remember { mutableStateOf<SsdpDevice?>(null) }

    val categories = remember(devices) {
        listOf("Alle") + devices.map { it.deviceCategory }.distinct().sorted()
    }
    val filtered = remember(devices, selectedCategory) {
        if (selectedCategory == "Alle") devices
        else devices.filter { it.deviceCategory == selectedCategory }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ssdp_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Text("UPnP / SSDP Discovery", style = MaterialTheme.typography.headlineSmall)
            }
        }

        item {
            Button(
                onClick = { viewModel.runSsdpDiscovery() },
                enabled = !scanning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ssdp_scan_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (scanning) {
                    AndoraLoadingIndicator(size = 20.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Suche UPnP-Geräte…")
                } else {
                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("M-SEARCH starten", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (categories.size > 1) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Cast,
                    title = if (scanning) "Multicast-Suche läuft…" else "Keine UPnP-Geräte gefunden",
                    subtitle = "Tippe auf „M-SEARCH starten“, um Smart-TVs, Router und Media-Server zu finden."
                )
            }
        } else {
            items(filtered, key = { "${it.ip}_${it.usn}" }) { dev ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AsymmetricCardShape)
                        .clickable { selectedDevice = dev },
                    shape = AsymmetricCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                dev.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            ExpressivePillBadge(text = dev.deviceCategory, color = ExpressivePurple)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(dev.ip, fontFamily = DmSans, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        dev.server?.let {
                            Spacer(Modifier.height(2.dp))
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    selectedDevice?.let { dev ->
        ModalBottomSheet(onDismissRequest = { selectedDevice = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(dev.displayName, style = MaterialTheme.typography.titleLarge)
                Text("IP: ${dev.ip}", fontFamily = DmSans, fontSize = 12.5.sp)
                Text("Kategorie: ${dev.deviceCategory}", style = MaterialTheme.typography.bodyMedium)
                dev.manufacturer?.let { Text("Hersteller: $it", style = MaterialTheme.typography.bodyMedium) }
                dev.modelName?.let { Text("Modell: $it ${dev.modelNumber.orEmpty()}", style = MaterialTheme.typography.bodyMedium) }
                dev.server?.let { Text("Server: $it", fontFamily = DmSans, fontSize = 11.5.sp) }
                dev.location?.let { Text("Location: $it", fontFamily = DmSans, fontSize = 11.5.sp) }
                Text("USN: ${dev.usn}", fontFamily = DmSans, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
