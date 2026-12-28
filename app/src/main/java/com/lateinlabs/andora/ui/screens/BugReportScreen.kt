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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressiveRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BugReportScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val notes by viewModel.bugNotes.collectAsState()
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("Hinweis") }
    val fmt = remember { SimpleDateFormat("dd.MM.yyyy · HH:mm", Locale.GERMANY) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("bugs_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Text("Notizen & Bug-Report", style = MaterialTheme.typography.headlineSmall)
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
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Titel") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("bugs_title_input")
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Beschreibung") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("bugs_body_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Bug", "Idee", "Hinweis").forEach { t ->
                            FilterChip(
                                selected = tag == t,
                                onClick = { tag = t },
                                label = { Text(t) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.addBugNote(title, body, tag)
                            title = ""
                            body = ""
                        },
                        enabled = title.isNotBlank() || body.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bugs_save_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Notiz speichern", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (notes.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.BugReport,
                    title = "Noch keine Notizen",
                    subtitle = "Dokumentiere Auffälligkeiten im Netzwerk oder Fehlerideen lokal."
                )
            }
        } else {
            items(notes, key = { it.id }) { note ->
                val color = when (note.tag) {
                    "Bug" -> ExpressiveRed
                    "Idee" -> ExpressiveEmerald
                    else -> ExpressiveAmber
                }
                Surface(
                    shape = AsymmetricCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ExpressivePillBadge(text = note.tag, color = color)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    fmt.format(Date(note.timestampMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(note.title, style = MaterialTheme.typography.titleSmall)
                            if (note.body.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(note.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { viewModel.deleteBugNote(note.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Notiz löschen")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
