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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.data.service.DiagnosticStatus
import com.lateinlabs.andora.data.service.GitHubRelease
import com.lateinlabs.andora.data.service.UpdateService
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.AndoraLinearProgressBar
import com.lateinlabs.andora.ui.components.AndoraLoadingIndicator
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.AsymmetricCompactShape
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressiveInputShape
import com.lateinlabs.andora.ui.theme.ExpressivePillShape
import com.lateinlabs.andora.ui.theme.ExpressiveRed
import com.lateinlabs.andora.ui.theme.DmSans

@Composable
fun UpdateScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val ctx = LocalContext.current
    val savedPat by viewModel.githubPat.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val ui by viewModel.updaterState.collectAsState()
    val installedVersion = remember { UpdateService.installedVersion(ctx) }

    var patInput by remember(savedPat) { mutableStateOf(savedPat) }
    var obscurePat by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("updater_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("App-Updates", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${UpdateService.REPO} · v$installedVersion",
                        fontFamily = DmSans,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Token configuration card
        item {
            SectionEyebrow(title = "GitHub-Zugang (Privates Repo)")
        }
        item {
            Surface(
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = patInput,
                        onValueChange = { patInput = it },
                        label = { Text("Fine-grained Personal Access Token") },
                        placeholder = { Text("github_pat_…") },
                        leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                        trailingIcon = {
                            IconButton(
                                onClick = { obscurePat = !obscurePat },
                                modifier = Modifier.testTag("updater_toggle_visibility")
                            ) {
                                Icon(
                                    if (obscurePat) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (obscurePat) "Token anzeigen" else "Token verbergen"
                                )
                            }
                        },
                        visualTransformation = if (obscurePat) PasswordVisualTransformation() else VisualTransformation.None,
                        singleLine = true,
                        shape = ExpressiveInputShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("updater_pat_input")
                    )

                    Text(
                        text = "Erstelle unter github.com → Settings → Developer settings → Fine-grained tokens einen Token für „${UpdateService.REPO}“ mit „Metadata: Read“ und „Contents: Read“. Der Token bleibt ausschließlich lokal auf diesem Gerät.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                viewModel.saveGithubPat(patInput)
                                onShowMessage("Token lokal gespeichert")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("updater_save_pat_button"),
                            shape = ExpressivePillShape
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Speichern")
                        }
                        OutlinedButton(
                            onClick = { viewModel.testGithubPat(patInput) },
                            enabled = !ui.isDiagnosing,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("updater_test_pat_button"),
                            shape = ExpressivePillShape
                        ) {
                            if (ui.isDiagnosing) {
                                AndoraLoadingIndicator(size = 20.dp, outlined = true)
                            } else {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Token testen")
                            }
                        }
                    }

                    if (savedPat.isNotBlank()) {
                        TextButton(
                            onClick = {
                                patInput = ""
                                viewModel.clearGithubPat()
                                onShowMessage("Token entfernt")
                            },
                            modifier = Modifier.testTag("updater_clear_pat_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ExpressiveRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Token entfernen", color = ExpressiveRed)
                        }
                    }
                }
            }
        }

        // PAT Diagnostics Report
        ui.diagnostics?.let { report ->
            item {
                SectionEyebrow(title = "Token-Diagnose", accentColor = MaterialTheme.colorScheme.secondary)
            }
            item {
                Surface(
                    shape = AsymmetricCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        report.steps.forEach { step ->
                            val (icon, tint) = when (step.status) {
                                DiagnosticStatus.OK -> Icons.Rounded.CheckCircle to ExpressiveEmerald
                                DiagnosticStatus.WARN -> Icons.Rounded.Warning to ExpressiveAmber
                                DiagnosticStatus.ERROR -> Icons.Rounded.ErrorOutline to ExpressiveRed
                            }
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(step.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(step.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Surface(
                            shape = AsymmetricCompactShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = report.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Update check controls
        item {
            SectionEyebrow(title = "Update-Prüfung", accentColor = MaterialTheme.colorScheme.primary)
        }
        item {
            Surface(
                shape = AsymmetricCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Installierte Version", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("v$installedVersion", fontFamily = DmSans, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        Button(
                            onClick = { viewModel.checkForUpdate(patInput) },
                            enabled = !ui.isChecking,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("updater_check_button"),
                            shape = ExpressivePillShape
                        ) {
                            if (ui.isChecking) {
                                AndoraLoadingIndicator(size = 20.dp, color = MaterialTheme.colorScheme.onPrimary, outlined = true)
                                Spacer(Modifier.width(8.dp))
                                Text("Prüfe…")
                            } else {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Prüfen", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Automatisch beim Start prüfen", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Sucht beim Öffnen der App nach neuen Releases.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoCheckUpdates,
                            onCheckedChange = { enabled ->
                                viewModel.updateSettings { it.copy(autoCheckUpdates = enabled) }
                            },
                            modifier = Modifier.testTag("updater_auto_check_switch")
                        )
                    }
                }
            }
        }

        // Result card
        ui.checkResult?.let { result ->
            item {
                when {
                    !result.authenticated -> InfoBanner(
                        icon = Icons.Rounded.Key,
                        color = ExpressiveAmber,
                        text = "Kein GitHub-Token gespeichert. Gib oben deinen Fine-grained PAT ein, speichere ihn und starte die Prüfung."
                    )
                    result.error != null -> InfoBanner(
                        icon = Icons.Rounded.ErrorOutline,
                        color = ExpressiveRed,
                        text = result.error
                    )
                    result.latest != null && !result.hasUpdate -> InfoBanner(
                        icon = Icons.Rounded.CheckCircle,
                        color = ExpressiveEmerald,
                        text = "Du bist auf dem neuesten Stand (neuestes Release: ${result.latest.tagName})."
                    )
                    result.latest != null -> ReleaseUpdateCard(
                        release = result.latest,
                        installedVersion = installedVersion,
                        infoNote = result.infoMessage,
                        isDownloading = ui.isDownloading,
                        progress = ui.downloadProgress,
                        downloadedReady = ui.downloadedApk != null,
                        needsUnknownSources = ui.needsUnknownSourcesPermission,
                        onDownload = { viewModel.downloadUpdate(result.latest) },
                        onInstall = { viewModel.installDownloadedUpdate() },
                        onOpenSettings = { viewModel.openUnknownSourcesSettings() },
                        onOpenBrowser = { url -> viewModel.openReleaseAssetInBrowser(url) }
                    )
                }
            }
        }

        ui.actionError?.let { err ->
            item {
                InfoBanner(
                    icon = Icons.Rounded.ErrorOutline,
                    color = ExpressiveRed,
                    text = err
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ReleaseUpdateCard(
    release: GitHubRelease,
    installedVersion: String,
    infoNote: String?,
    isDownloading: Boolean,
    progress: Float,
    downloadedReady: Boolean,
    needsUnknownSources: Boolean,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBrowser: (String) -> Unit
) {
    val asset = remember(release) { UpdateService.pickAssetForDevice(release.assets) }

    Surface(
        shape = AsymmetricCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Neue Version ${release.version}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (release.isPrerelease) {
                    ExpressivePillBadge(text = "Prerelease", color = ExpressiveAmber)
                }
            }
            Text(
                text = "Installiert: v$installedVersion · Tag: ${release.tagName}",
                fontFamily = DmSans,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            infoNote?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = ExpressiveAmber)
            }
            if (release.body.isNotBlank()) {
                Surface(
                    shape = AsymmetricCompactShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = release.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 160.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            }
            if (asset != null) {
                val mb = "%.1f MB".format(asset.size / (1024f * 1024f))
                Text(
                    text = "Passendes APK: ${asset.name} ($mb)",
                    fontFamily = DmSans,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            when {
                isDownloading -> {
                    AndoraLinearProgressBar(progress = progress)
                    Text(
                        text = "Lade APK… ${(progress * 100).toInt()}%",
                        fontFamily = DmSans,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                needsUnknownSources -> {
                    Text(
                        text = "Bitte erlaube Andora in den Systemeinstellungen die Installation aus unbekannten Quellen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ExpressiveAmber
                    )
                    FilledTonalButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("updater_unknown_sources_button"),
                        shape = ExpressivePillShape
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Systemeinstellungen öffnen")
                    }
                }
                downloadedReady -> {
                    Button(
                        onClick = onInstall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("updater_install_button"),
                        shape = ExpressivePillShape
                    ) {
                        Icon(Icons.Rounded.SystemUpdateAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Jetzt installieren", fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    Button(
                        onClick = onDownload,
                        enabled = asset != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("updater_download_button"),
                        shape = ExpressivePillShape
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("APK herunterladen", fontWeight = FontWeight.Bold)
                    }
                    if (asset != null && asset.browserDownloadUrl.startsWith("https://")) {
                        OutlinedButton(
                            onClick = { onOpenBrowser(asset.browserDownloadUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("updater_browser_button"),
                            shape = ExpressivePillShape
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Im Browser öffnen")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    text: String
) {
    val bg = color.copy(alpha = 0.12f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
    Surface(
        shape = AsymmetricCardShape,
        color = bg,
        border = BorderStroke(1.dp, color)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
