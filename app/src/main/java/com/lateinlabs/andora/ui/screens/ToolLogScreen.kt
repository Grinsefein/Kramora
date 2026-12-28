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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Terminal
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.theme.AsymmetricCompactShape
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressiveRed
import com.lateinlabs.andora.ui.theme.JetBrainsMono
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ToolLogScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val logs by viewModel.toolLogs.collectAsState()
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.GERMANY) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("logs_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Text("App-Debug-Logs", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { viewModel.exportLogsJson() },
                    enabled = logs.isNotEmpty(),
                    modifier = Modifier.testTag("logs_export_button")
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = "Logs exportieren")
                }
                IconButton(
                    onClick = { viewModel.clearLogs() },
                    enabled = logs.isNotEmpty(),
                    modifier = Modifier.testTag("logs_clear_button")
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Logs leeren")
                }
            }
        }

        if (logs.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Terminal,
                    title = "Keine Logs vorhanden",
                    subtitle = "Scan-, Port-, DNS- und Update-Ereignisse erscheinen hier live."
                )
            }
        } else {
            items(logs, key = { "${it.timestampMs}_${it.source}_${it.message.hashCode()}" }) { entry ->
                val badgeColor = when (entry.level) {
                    "ERROR" -> ExpressiveRed
                    "WARN" -> ExpressiveAmber
                    else -> ExpressiveEmerald
                }
                Surface(
                    shape = AsymmetricCompactShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ExpressivePillBadge(text = entry.source, color = badgeColor)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = fmt.format(Date(entry.timestampMs)),
                                fontFamily = JetBrainsMono,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = entry.message,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
