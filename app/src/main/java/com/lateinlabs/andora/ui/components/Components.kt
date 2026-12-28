package com.lateinlabs.andora.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.data.model.DeviceStatus
import com.lateinlabs.andora.data.model.NetworkDevice
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.DmSans
import com.lateinlabs.andora.ui.theme.JetBrainsMono
import com.lateinlabs.andora.ui.theme.andoraColors

object DeviceIconHelper {
    fun iconFor(deviceType: String?): ImageVector {
        val t = deviceType.orEmpty().lowercase()
        return when {
            t.contains("router") || t.contains("gateway") || t.contains("access point") -> Icons.Rounded.Router
            t.contains("smartphone") || t.contains("mobile") -> Icons.Rounded.Smartphone
            t.contains("tablet") -> Icons.Rounded.Tablet
            t.contains("computer") || t.contains("pc") || t.contains("laptop") -> Icons.Rounded.Computer
            t.contains("raspberry") -> Icons.Rounded.Memory
            t.contains("printer") || t.contains("drucker") -> Icons.Rounded.Print
            t.contains("tv") || t.contains("display") -> Icons.Rounded.Tv
            t.contains("streamer") || t.contains("cast") -> Icons.Rounded.Cast
            t.contains("audio") -> Icons.Rounded.Speaker
            t.contains("iot") || t.contains("smart home") -> Icons.Rounded.Lightbulb
            else -> Icons.Rounded.Devices
        }
    }

    @Composable
    fun tintFor(deviceType: String?): Color {
        val t = deviceType.orEmpty().lowercase()
        return when {
            t.contains("router") || t.contains("gateway") || t.contains("access point") -> MaterialTheme.colorScheme.primary
            t.contains("iot") || t.contains("smart home") -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.secondary
        }
    }
}

/**
 * Standard Material Design 3 circular progress indicator.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun AndoraLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    outlined: Boolean = true
) {
    CircularProgressIndicator(
        modifier = modifier.size(size),
        color = color,
        strokeWidth = (size.value * 0.105f).coerceIn(2.2f, 4f).dp,
        strokeCap = StrokeCap.Round
    )
}

/**
 * Standard Material Design 3 linear progress indicator.
 */
@Composable
fun AndoraLinearProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape),
        color = color,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        strokeCap = StrokeCap.Round
    )
}

/**
 * Authentic Material Design 3 section title (clean sentence-case, no colored side bar).
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun SectionEyebrow(
    title: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 8.dp, bottom = 2.dp)
    )
}

@Composable
fun ExpressivePillBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val surfaceBg = color.copy(alpha = 0.12f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = surfaceBg
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DeviceCard(
    device: NetworkDevice,
    displayName: String,
    onClick: () -> Unit,
    onPortScan: () -> Unit,
    onWol: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val isOnline = device.status == DeviceStatus.ONLINE
    val statusColor = if (isOnline) MaterialTheme.andoraColors.online else MaterialTheme.colorScheme.onSurfaceVariant
    val isRouter = device.deviceType.orEmpty().lowercase().let {
        it.contains("router") || it.contains("gateway") || it.contains("access point")
    }
    val iconContainer = when {
        device.hasVulnerabilities -> MaterialTheme.colorScheme.errorContainer
        isRouter -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val iconTint = when {
        device.hasVulnerabilities -> MaterialTheme.colorScheme.onErrorContainer
        isRouter -> MaterialTheme.colorScheme.onPrimaryContainer
        isOnline -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("device_card_${device.ip}")
            .clip(AsymmetricCardShape)
            .clickable(onClick = onClick),
        shape = AsymmetricCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (device.hasVulnerabilities) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.error)
        } else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Surface(
                    shape = CircleShape,
                    color = iconContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = DeviceIconHelper.iconFor(device.deviceType),
                            contentDescription = device.deviceType ?: "Gerät",
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subMeta = buildList {
                    add(device.ip)
                    if (device.vendor != "Unbekannt" && device.vendor.isNotBlank()) add(device.vendor)
                    if (device.responseTimeMs > 0) add("${device.responseTimeMs} ms")
                    if (device.openPorts.isNotEmpty()) add("${device.openPorts.size} Ports")
                }.joinToString(" · ")
                Text(
                    text = subMeta,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onWol != null) {
                    IconButton(
                        onClick = onWol,
                        modifier = Modifier.testTag("device_wol_${device.ip}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Wake-on-LAN senden",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onPortScan,
                    modifier = Modifier.testTag("device_portscan_${device.ip}")
                ) {
                    Icon(
                        imageVector = if (device.hasVulnerabilities) Icons.Rounded.Security else Icons.Rounded.Radar,
                        contentDescription = "Ports scannen",
                        tint = if (device.hasVulnerabilities) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DiagnosticTerminal(
    lines: List<String>,
    title: String = "AUSGABE",
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val colors = MaterialTheme.andoraColors
    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            listState.animateScrollToItem(lines.lastIndex)
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.terminalBg,
        border = BorderStroke(1.dp, colors.terminalBorder)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.terminalHeader)
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFC4C6D0),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { clipboard.setText(AnnotatedString(lines.joinToString("\n"))) },
                    enabled = lines.isNotEmpty()
                ) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "Ausgabe kopieren",
                        tint = Color(0xFFC4C6D0),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onClear, enabled = lines.isNotEmpty()) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Ausgabe leeren",
                        tint = Color(0xFFC4C6D0),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (lines.isEmpty()) {
                Text(
                    text = "Noch keine Ausgabe.",
                    fontFamily = JetBrainsMono,
                    fontSize = 12.sp,
                    color = Color(0xFF8E9099),
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 320.dp),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(lines) { line ->
                        val lineColor = when {
                            line.startsWith("ERROR") || line.contains("Fehler", ignoreCase = true) -> Color(0xFFFFB4AB)
                            line.startsWith("OK") || line.contains("ttl=", ignoreCase = true) -> Color(0xFF81C995)
                            line.startsWith(">") -> Color(0xFFAAC7FF)
                            else -> Color(0xFFE2E2E9)
                        }
                        Text(
                            text = line,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = lineColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConnectionWarningBanner(
    message: String,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.weight(1f)
            )
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Schließen",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Official Material Design 3 SingleChoiceSegmentedButtonRow.
 */
@Composable
fun ExpressiveSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        tabs.forEachIndexed { index, label ->
            SegmentedButton(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    activeBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.testTag("tab_${label.lowercase()}")
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
