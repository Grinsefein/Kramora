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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.ExpressiveBlue
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.DmSans

@Composable
fun PassiveDiscoveryScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val active by viewModel.nsdActive.collectAsState()
    val services by viewModel.nsdServices.collectAsState()
    val ignored by viewModel.ignoredIps.collectAsState()

    val visible = services.filterNot { it.ip in ignored }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("passive_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Text("Passive Erkennung (mDNS)", style = MaterialTheme.typography.headlineSmall)
            }
        }

        item {
            Surface(
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (active) ExpressiveEmerald
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Hearing,
                        contentDescription = null,
                        tint = if (active) ExpressiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (active) "Listener aktiv" else "Listener pausiert",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "Lauscht auf SSH, HTTP/S, IPP, Chromecast, AirPlay & SMB über Android NsdManager.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = active,
                        onCheckedChange = { viewModel.toggleNsdDiscovery() },
                        modifier = Modifier.testTag("passive_toggle_switch")
                    )
                }
            }
        }

        item {
            SectionEyebrow(title = "Entdeckte Dienste (${visible.size})", accentColor = ExpressiveBlue)
        }

        if (visible.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Hearing,
                    title = if (active) "Warte auf mDNS-Pakete…" else "Keine Dienste erfasst",
                    subtitle = "Aktiviere den Listener, um Geräte passiv im lokalen WLAN zu erkennen."
                )
            }
        } else {
            items(visible, key = { "${it.ip}:${it.port}:${it.type}:${it.name}" }) { svc ->
                Surface(
                    shape = AsymmetricCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(svc.name.ifBlank { svc.ip }, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f, fill = false))
                                Spacer(Modifier.width(8.dp))
                                ExpressivePillBadge(text = svc.displayType, color = ExpressiveBlue)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${svc.ip}:${svc.port}",
                                fontFamily = DmSans,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.ignoreIp(svc.ip)
                                onShowMessage("${svc.ip} wird ignoriert")
                            },
                            modifier = Modifier.testTag("passive_ignore_${svc.ip}")
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = "Host ignorieren", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
