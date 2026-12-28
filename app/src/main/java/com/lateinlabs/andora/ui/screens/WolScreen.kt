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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.data.service.WolService
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveRed
import com.lateinlabs.andora.ui.theme.DmSans

@Composable
fun WolScreen(
    viewModel: AndoraViewModel,
    initialMac: String = "",
    initialLabel: String = "",
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val targets by viewModel.wolTargets.collectAsState()
    var mac by remember(initialMac) { mutableStateOf(initialMac) }
    var label by remember(initialLabel) { mutableStateOf(initialLabel) }
    var broadcastIp by remember { mutableStateOf("255.255.255.255") }
    var portStr by remember { mutableStateOf("9") }
    var error by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("wol_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Text("Wake-on-LAN", style = MaterialTheme.typography.headlineSmall)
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
                        value = mac,
                        onValueChange = { mac = it; error = null },
                        label = { Text("MAC-Adresse") },
                        placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wol_mac_input")
                    )
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Gerätename (optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wol_label_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = broadcastIp,
                            onValueChange = { broadcastIp = it },
                            label = { Text("Broadcast") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = portStr,
                            onValueChange = { portStr = it.filter { c -> c.isDigit() } },
                            label = { Text("Port") },
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                    error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = ExpressiveRed) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (!WolService.isValidMac(mac)) {
                                    error = "Ungültige MAC-Adresse."
                                    return@Button
                                }
                                val port = portStr.toIntOrNull() ?: 9
                                viewModel.sendWol(mac, broadcastIp, port) { res ->
                                    onShowMessage(
                                        if (res.isSuccess) "Magic Packet an $mac gesendet"
                                        else "Fehler: ${res.exceptionOrNull()?.message}"
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wol_send_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Aufwecken", fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(
                            onClick = {
                                if (!WolService.isValidMac(mac)) {
                                    error = "Ungültige MAC-Adresse."
                                    return@FilledTonalButton
                                }
                                viewModel.addWolTarget("", mac, label)
                                onShowMessage("Ziel gespeichert")
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("wol_save_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Ziel speichern", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item {
            SectionEyebrow(title = "Gespeicherte Ziele (${targets.size})", accentColor = ExpressiveAmber)
        }

        if (targets.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = "Keine gespeicherten Ziele",
                    subtitle = "Speichere häufig genutzte PCs oder NAS-Geräte für schnelles Aufwecken."
                )
            }
        } else {
            items(targets, key = { it.mac }) { t ->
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
                            Text(t.label, style = MaterialTheme.typography.titleSmall)
                            Text(t.mac, fontFamily = DmSans, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = {
                                viewModel.sendWol(t.mac, broadcastIp, portStr.toIntOrNull() ?: 9) { res ->
                                    onShowMessage(if (res.isSuccess) "Magic Packet an ${t.label} gesendet" else "WoL fehlgeschlagen")
                                }
                            },
                            modifier = Modifier.testTag("wol_quick_${t.mac}")
                        ) {
                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Aufwecken", tint = ExpressiveAmber)
                        }
                        IconButton(
                            onClick = { viewModel.removeWolTarget(t.mac) },
                            modifier = Modifier.testTag("wol_delete_${t.mac}")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Entfernen")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
