package com.lateinlabs.andora.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lateinlabs.andora.data.model.DeviceStatus
import com.lateinlabs.andora.data.model.NetworkDevice
import com.lateinlabs.andora.ui.theme.AsymmetricCardShape
import com.lateinlabs.andora.ui.theme.AsymmetricCompactShape
import com.lateinlabs.andora.ui.theme.DmSans
import com.lateinlabs.andora.ui.theme.ExpressiveAmber
import com.lateinlabs.andora.ui.theme.ExpressiveBlue
import com.lateinlabs.andora.ui.theme.ExpressiveEmerald
import com.lateinlabs.andora.ui.theme.ExpressiveGreen
import com.lateinlabs.andora.ui.theme.ExpressivePurple
import com.lateinlabs.andora.ui.theme.ExpressiveRed
import com.lateinlabs.andora.ui.theme.JetBrainsMono
import com.lateinlabs.andora.ui.theme.andoraColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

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
            t.contains("raspberry") -> ExpressiveEmerald
            t.contains("iot") || t.contains("smart home") -> ExpressiveAmber
            t.contains("tv") || t.contains("streamer") || t.contains("audio") -> ExpressivePurple
            t.contains("printer") || t.contains("drucker") -> ExpressiveBlue
            else -> MaterialTheme.colorScheme.secondary
        }
    }
}

/**
 * Material 3 Expressive morphing polygon loading indicator.
 *
 * Smoothly morphs between organic rounded polygons (SoftBurst, Clover, Cookie,
 * Pill-Scallop) while rotating with expressive elastic timing. Supports both
 * filled and outlined (DESIGN.md §6.3) styles.
 */
@Composable
fun AndoraLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    outlined: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "m3e_loader")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shape_phase"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val shapeProfiles = remember {
        arrayOf(
            // (lobes, depth)
            4f to 0.24f,  // Clover
            6f to 0.16f,  // Scallop / Cookie
            8f to 0.13f,  // SoftBurst
            2f to 0.20f   // Expressive Pill-Oval
        )
    }
    val path = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val radius = (this.size.minDimension / 2f) * 0.84f * breathe
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f

        val idxA = phase.toInt() % shapeProfiles.size
        val idxB = (idxA + 1) % shapeProfiles.size
        val t = phase - phase.toInt()
        val smoothT = t * t * (3f - 2f * t) // smoothstep

        val lobesA = shapeProfiles[idxA].first
        val depthA = shapeProfiles[idxA].second
        val lobesB = shapeProfiles[idxB].first
        val depthB = shapeProfiles[idxB].second

        path.reset()
        val samples = 90
        for (i in 0..samples) {
            val theta = (i.toFloat() / samples) * 2f * PI.toFloat()
            val rA = 1f - depthA * (0.5f + 0.5f * cos(lobesA * theta))
            val rB = 1f - depthB * (0.5f + 0.5f * cos(lobesB * theta))
            val r = radius * (rA + (rB - rA) * smoothT)
            val x = cx + r * cos(theta)
            val y = cy + r * sin(theta)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        rotate(rotation, pivot = Offset(cx, cy)) {
            if (outlined) {
                drawPath(
                    path = path,
                    color = color.copy(alpha = 0.18f)
                )
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(
                        width = (this.size.minDimension * 0.105f).coerceAtLeast(2.2.dp.toPx()),
                        join = StrokeJoin.Round,
                        cap = StrokeCap.Round
                    )
                )
            } else {
                drawPath(path = path, color = color)
            }
        }
    }
}

/**
 * Material 3 Expressive wavy linear progress indicator with animated sinusoid
 * active wave, rounded track caps, and end stop-dot.
 */
@Composable
fun AndoraLinearProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f),
        label = "wavy_progress"
    )
    val transition = rememberInfiniteTransition(label = "wave")
    val waveShift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_shift"
    )
    val wavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val cy = size.height / 2f
        val strokePx = 4.5.dp.toPx()
        val activeEnd = (size.width * animatedProgress).coerceIn(0f, size.width)

        // Inactive flat track
        val trackStart = (activeEnd + 8.dp.toPx()).coerceAtMost(size.width)
        if (trackStart < size.width - strokePx) {
            drawLine(
                color = trackColor,
                start = Offset(trackStart, cy),
                end = Offset(size.width - strokePx, cy),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
            // M3E end stop-dot
            drawCircle(
                color = color.copy(alpha = 0.65f),
                radius = strokePx * 0.55f,
                center = Offset(size.width - strokePx, cy)
            )
        }

        // Active sinusoidal wavy stroke
        if (activeEnd > 2f) {
            val amplitude = if (animatedProgress in 0.02f..0.98f) 3.2.dp.toPx() else 0f
            val wavelength = 28.dp.toPx()
            wavePath.reset()
            val step = 3.dp.toPx()
            var x = strokePx / 2f
            var first = true
            while (x <= activeEnd) {
                val y = cy + amplitude * sin((x / wavelength) * 2f * PI.toFloat() - waveShift)
                if (first) {
                    wavePath.moveTo(x, y)
                    first = false
                } else {
                    wavePath.lineTo(x, y)
                }
                x += step
            }
            val endY = cy + amplitude * sin((activeEnd / wavelength) * 2f * PI.toFloat() - waveShift)
            wavePath.lineTo(activeEnd, endY)
            drawPath(
                path = wavePath,
                color = color,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun SectionEyebrow(
    title: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 7.dp, height = 15.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ExpressivePillBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val surfaceBg = color.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = surfaceBg
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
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
    val tint = DeviceIconHelper.tintFor(device.deviceType)
    val icon = DeviceIconHelper.iconFor(device.deviceType)
    val statusColor = if (isOnline) MaterialTheme.andoraColors.online else MaterialTheme.colorScheme.onSurfaceVariant
    val iconBg = tint.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surfaceContainerLow)
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource, pressedScale = 0.975f)
            .testTag("device_card_${device.ip}")
            .clip(AsymmetricCardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            ),
        shape = AsymmetricCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (device.hasVulnerabilities) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Surface(
                    shape = AsymmetricCompactShape,
                    color = iconBg,
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = device.deviceType ?: "Gerät",
                            tint = if (isOnline) tint else statusColor,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (device.discoveredBy.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        ExpressivePillBadge(
                            text = device.discoveredBy,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = device.ip,
                    fontFamily = DmSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                )
                val subMeta = buildList {
                    if (device.vendor != "Unbekannt" && device.vendor.isNotBlank()) add(device.vendor)
                    if (device.responseTimeMs > 0) add("${device.responseTimeMs} ms")
                    if (device.openPorts.isNotEmpty()) add("${device.openPorts.size} Ports")
                }.joinToString(" · ")
                if (subMeta.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subMeta,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(21.dp)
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
                        modifier = Modifier.size(21.dp)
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
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 220.dp, max = 380.dp),
        shape = AsymmetricCardShape,
        color = colors.terminalBg,
        border = BorderStroke(1.dp, colors.terminalBorder)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.terminalHeader)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(ExpressiveRed))
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(9.dp).clip(CircleShape).background(ExpressiveAmber))
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(9.dp).clip(CircleShape).background(ExpressiveGreen))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { clipboard.setText(AnnotatedString(lines.joinToString("\n"))) },
                    modifier = Modifier.testTag("terminal_copy_button")
                ) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "Ausgabe kopieren",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("terminal_clear_button")
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Ausgabe leeren",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (lines.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Bereit. Ziel eingeben und Befehl starten.",
                        fontFamily = JetBrainsMono,
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(lines) { line ->
                        val color = when {
                            line.contains("timeout", true) || line.contains("fehler", true) ||
                                line.contains("error", true) || line.contains("verlust", true) -> ExpressiveRed
                            line.contains("ok", true) || line.contains("ttl=", true) ||
                                (line.contains("ms", true) && !line.contains("*")) -> ExpressiveGreen
                            else -> ExpressiveBlue
                        }
                        Text(
                            text = line,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = color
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
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AsymmetricCompactShape,
        color = MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
 * M3 Expressive Segmented Pill Tabs with spring-animated sliding capsule indicator.
 */
@Composable
fun ExpressiveSegmentedTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(4.dp)
        ) {
            val count = tabs.size.coerceAtLeast(1)
            val tabWidth = maxWidth / count
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex.coerceIn(0, count - 1),
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                label = "tab_pill_offset"
            )

            // Sliding pill capsule
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    val selected = idx == selectedIndex
                    val textColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "tab_text_color"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable { onSelect(idx) }
                            .testTag("tab_${label.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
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
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(AsymmetricCompactShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, AsymmetricCompactShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
