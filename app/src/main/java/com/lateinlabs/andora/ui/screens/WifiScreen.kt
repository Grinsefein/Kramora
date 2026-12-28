package com.lateinlabs.andora.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.ExpressivePulseDot
import com.lateinlabs.andora.ui.components.ExpressiveStaggeredEntrance
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.components.SignalMeter
import com.lateinlabs.andora.ui.components.expressivePressScale
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.AsymmetricCompactShape
import com.lateinlabs.andora.ui.theme.AsymmetricHeroShape
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressivePillShape
import com.lateinlabs.andora.ui.theme.ExpressivePurple
import com.lateinlabs.andora.ui.theme.DmSans
import com.lateinlabs.andora.ui.theme.andoraColors

@Composable
fun WifiScreen(
    viewModel: AndoraViewModel,
    onOpenSignalStrength: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val wifi by viewModel.wifiDetails.collectAsState()
    val channels by viewModel.channelOccupancy.collectAsState()
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExpressiveStaggeredEntrance(0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WLAN-Analyse",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val refreshInteraction = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = { viewModel.refreshWifi() },
                        interactionSource = refreshInteraction,
                        shape = ExpressivePillShape,
                        modifier = Modifier
                            .height(48.dp)
                            .expressivePressScale(refreshInteraction)
                            .testTag("wifi_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Aktualisieren")
                    }
                }
            }
        }

        val details = wifi
        if (details == null) {
            item {
                ExpressiveStaggeredEntrance(1) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.WifiOff,
                        title = "Kein WLAN verbunden",
                        subtitle = "Verbinde dich mit einem Access Point, um Signalstärke, Kanalbelegung und IP-Parameter zu sehen."
                    )
                }
            }
        } else {
            // Connected Hero + Signal Gauge
            item {
                ExpressiveStaggeredEntrance(1) {
                    val heroInteraction = remember { MutableInteractionSource() }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .expressivePressScale(heroInteraction)
                            .clip(AsymmetricHeroShape)
                            .clickable(
                                interactionSource = heroInteraction,
                                indication = null,
                                onClick = onOpenSignalStrength
                            )
                            .testTag("wifi_signal_card"),
                        shape = AsymmetricHeroShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = AsymmetricCompactShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Wifi,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ExpressivePulseDot(
                                            color = MaterialTheme.andoraColors.online,
                                            isPulsing = true,
                                            size = 7.dp
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Text(
                                            text = details.ssid,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = details.bssid,
                                        fontFamily = DmSans,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val summary = buildString {
                                            appendLine("SSID: ${details.ssid}")
                                            appendLine("BSSID: ${details.bssid}")
                                            appendLine("IP: ${details.localIp}")
                                            appendLine("Gateway: ${details.gatewayIp}")
                                            appendLine("Subnetz: ${details.subnetMask}")
                                            appendLine("DNS: ${details.dns1} / ${details.dns2}")
                                            appendLine("RSSI: ${details.rssi} dBm (${details.signalPercentage}%)")
                                            appendLine("Kanal: ${details.channel} (${details.frequencyGhz} GHz)")
                                            appendLine("Sicherheit: ${details.securityType}")
                                        }
                                        clipboard.setText(AnnotatedString(summary))
                                        onShowMessage("WLAN-Details kopiert")
                                    },
                                    modifier = Modifier.testTag("wifi_copy_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "WLAN-Details kopieren")
                                }
                            }

                        Spacer(Modifier.height(10.dp))

                        SignalMeter(
                            rssi = details.rssi,
                            percentage = details.signalPercentage,
                            qualityLabel = details.signalQuality
                        )

                        Spacer(Modifier.height(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExpressivePillBadge(
                                text = "${details.frequencyGhz} GHz",
                                color = if (details.is5GHz) ExpressivePurple else ExpressiveAmber
                            )
                            ExpressivePillBadge(text = "Kanal ${details.channel}", color = MaterialTheme.colorScheme.primary)
                            ExpressivePillBadge(text = details.securityType, color = ExpressiveEmerald)
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Live-Signalverlauf öffnen",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        }
                    }
                }
            }

            // Network details grid
            item {
                SectionEyebrow(title = "Netzwerkparameter")
            }

            item {
                val rows = listOf(
                    "Lokale IP" to details.localIp,
                    "Gateway" to details.gatewayIp,
                    "Subnetzmaske" to details.subnetMask,
                    "DNS 1 / DNS 2" to "${details.dns1} · ${details.dns2}",
                    "Link-Speed" to if (details.linkSpeedMbps > 0) "${details.linkSpeedMbps} Mbit/s" else "—",
                    "Interface" to details.interfaceName
                )
                ExpressiveStaggeredEntrance(2) {
                    Surface(
                        shape = AsymmetricCardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { (label, value) ->
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = value,
                                            fontFamily = DmSans,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }

        // Channel Occupancy
        item {
            SectionEyebrow(
                title = "Kanalbelegung (${channels.size} Kanäle)",
                accentColor = MaterialTheme.colorScheme.secondary
            )
        }

        if (channels.isEmpty()) {
            item {
                Surface(
                    shape = AsymmetricCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "Keine Kanal-Scan-Ergebnisse verfügbar. Prüfe Standort-/WLAN-Berechtigung in den Einstellungen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            itemsIndexed(channels, key = { _, it -> "${it.frequencyGhz}_${it.channel}" }) { idx, ch ->
                val maxDevices = (channels.maxOfOrNull { it.deviceCount } ?: 1).coerceAtLeast(1)
                val targetRatio = (ch.deviceCount.toFloat() / maxDevices.toFloat()).coerceIn(0.08f, 1f)
                val animatedRatio by animateFloatAsState(
                    targetValue = targetRatio,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
                    label = "channel_bar_ratio"
                )
                ExpressiveStaggeredEntrance(index = idx.coerceAtMost(6)) {
                    Surface(
                        shape = AsymmetricCardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ExpressivePillBadge(
                                    text = "CH ${ch.channel}",
                                    color = if (ch.frequencyGhz >= 4.9) ExpressivePurple else MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${ch.frequencyGhz} GHz",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${ch.deviceCount} APs · Ø ${ch.avgRssi} dBm",
                                    fontFamily = DmSans,
                                    fontSize = 11.5.sp,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedRatio)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (ch.deviceCount >= 4) ExpressiveAmber else ExpressiveEmerald
                                        )
                                )
                            }
                            if (ch.aps.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                ch.aps.take(4).forEach { ap ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.Router,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = ap.displaySsid,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${ap.level} dBm",
                                            fontFamily = DmSans,
                                            fontSize = 11.sp,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
