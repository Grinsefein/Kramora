package com.lateinlabs.andora.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lateinlabs.andora.data.model.TopologyGraph
import com.lateinlabs.andora.data.model.TopologyNode
import com.lateinlabs.andora.data.model.TopologyNodeKind
import com.lateinlabs.andora.data.model.TopologyTrace
import com.lateinlabs.andora.data.service.TopologyService
import com.lateinlabs.andora.ui.AndoraViewModel
import com.lateinlabs.andora.ui.components.AndoraLinearProgressBar
import com.lateinlabs.andora.ui.components.AndoraLoadingIndicator
import com.lateinlabs.andora.ui.components.EmptyStatePanel
import com.lateinlabs.andora.ui.components.ExpressivePillBadge
import com.lateinlabs.andora.ui.components.SectionEyebrow
import com.lateinlabs.andora.ui.theme.andoraColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot

@Composable
fun TopologyScreen(
    viewModel: AndoraViewModel,
    onBack: () -> Unit,
    onOpenPortScanner: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val wifi by viewModel.wifiDetails.collectAsState()
    val devices by viewModel.devices.collectAsState()
    val aliases by viewModel.aliases.collectAsState()
    val traces by viewModel.topologyTraces.collectAsState()
    val isTracing by viewModel.isTracingTopology.collectAsState()
    val traceStatus by viewModel.topologyTraceStatus.collectAsState()

    var targetInput by remember { mutableStateOf("1.1.1.1") }
    var selectedNodeId by remember { mutableStateOf<String?>(null) }

    val graph = remember(wifi?.localIp, wifi?.gatewayIp, traces, devices, aliases) {
        TopologyService.buildGraph(
            localIp = wifi?.localIp,
            gatewayIp = wifi?.gatewayIp,
            traces = traces,
            devices = devices,
            aliases = aliases
        )
    }
    val selectedNode = remember(selectedNodeId, graph) {
        graph.nodes.firstOrNull { it.id == selectedNodeId }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("topology_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Netzwerktopologie", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Interaktive Karte aus Traceroute-Hops & LAN-Geräten",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (traces.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            selectedNodeId = null
                            viewModel.clearTopologyTraces()
                            onShowMessage("Topologie-Pfade geleert.")
                        },
                        modifier = Modifier.testTag("topology_clear_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Pfade löschen")
                    }
                }
            }
        }

        // Control card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it },
                        label = { Text("Ziel-IP oder Hostname") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("topology_target_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = buildList {
                            wifi?.gatewayIp?.takeIf { it.isNotBlank() }?.let { add("Router" to it) }
                            add("1.1.1.1" to "1.1.1.1")
                            add("8.8.8.8" to "8.8.8.8")
                            add("google.com" to "google.com")
                        }
                        presets.forEach { (label, value) ->
                            FilterChip(
                                selected = targetInput == value,
                                onClick = { targetInput = value },
                                label = { Text(label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isTracing) {
                            FilledTonalButton(
                                onClick = { viewModel.cancelTopologyTrace() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("topology_cancel_button")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Stoppen")
                            }
                        } else {
                            Button(
                                onClick = { viewModel.runTopologyTrace(targetInput) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("topology_trace_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pfad tracen")
                            }
                            FilledTonalButton(
                                onClick = { viewModel.runQuickTopologyTraces() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("topology_quick_button")
                            ) {
                                Icon(Icons.Rounded.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Auto-Karte")
                            }
                        }
                    }

                    if (isTracing || traceStatus.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isTracing) {
                                AndoraLoadingIndicator(size = 20.dp)
                            }
                            Text(
                                text = traceStatus.ifBlank { "Trace läuft…" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isTracing) {
                            AndoraLinearProgressBar(progress = 0.5f)
                        }
                    }
                }
            }
        }

        // Interactive Graph Card
        item {
            SectionEyebrow("Topologie-Karte (${graph.nodes.size} Knoten)")
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    TopologyLegendRow()
                    Spacer(Modifier.height(8.dp))
                    TopologyGraphCanvas(
                        graph = graph,
                        selectedNodeId = selectedNodeId,
                        onSelectNode = { node -> selectedNodeId = node?.id },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Tippe auf einen Knoten für Details und Schnellaktionen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        // Node inspection card
        if (selectedNode != null) {
            item {
                NodeInspectionCard(
                    node = selectedNode,
                    onDismiss = { selectedNodeId = null },
                    onOpenPortScanner = onOpenPortScanner
                )
            }
        }

        // Saved traces list
        item {
            SectionEyebrow("Erfasste Traceroutes (${traces.size})")
        }
        if (traces.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Hub,
                    title = "Noch keine Traceroutes gespeichert",
                    subtitle = "Tippe auf „Auto-Karte“ oder gib ein Ziel ein, um Pfade und Latenzen als Karte zu zeichnen."
                )
            }
        } else {
            items(traces, key = { it.target }) { trace ->
                TraceSummaryCard(
                    trace = trace,
                    onRetrace = {
                        targetInput = trace.target
                        viewModel.runTopologyTrace(trace.target)
                    },
                    onDelete = { viewModel.deleteTopologyTrace(trace.target) }
                )
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun TopologyLegendRow() {
    val semantic = MaterialTheme.andoraColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendDot(color = MaterialTheme.colorScheme.primary, label = "Gerät / Gateway")
        LegendDot(color = MaterialTheme.colorScheme.tertiary, label = "Router-Hop")
        LegendDot(color = semantic.online, label = "< 25 ms")
        LegendDot(color = semantic.warning, label = "25–80 ms")
        LegendDot(color = MaterialTheme.colorScheme.error, label = "> 80 ms")
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Surface(modifier = Modifier.size(8.dp), shape = CircleShape, color = color) {}
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TopologyGraphCanvas(
    graph: TopologyGraph,
    selectedNodeId: String?,
    onSelectNode: (TopologyNode?) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MaterialTheme.andoraColors
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val tertiary = MaterialTheme.colorScheme.tertiary
    val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
    val secondary = MaterialTheme.colorScheme.secondary
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val errorColor = MaterialTheme.colorScheme.error
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    val positionsRef = remember { mutableMapOf<String, Offset>() }

    Canvas(
        modifier = modifier.pointerInput(graph) {
            detectTapGestures { tap ->
                val hit = graph.nodes.minByOrNull { node ->
                    val pos = positionsRef[node.id] ?: Offset(-9999f, -9999f)
                    hypot(pos.x - tap.x, pos.y - tap.y)
                }
                val hitDist = hit?.let { node ->
                    val pos = positionsRef[node.id] ?: Offset(-9999f, -9999f)
                    hypot(pos.x - tap.x, pos.y - tap.y)
                } ?: Float.MAX_VALUE
                onSelectNode(if (hitDist <= 72f) hit else null)
            }
        }
    ) {
        positionsRef.clear()
        val nodesByDepth = graph.nodes.groupBy { it.depth }.toSortedMap()
        val layers = nodesByDepth.size.coerceAtLeast(1)
        val topPad = 48f
        val bottomPad = 56f
        val sidePad = 60f
        val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val usableWidth = (size.width - sidePad * 2).coerceAtLeast(1f)

        nodesByDepth.entries.forEachIndexed { layerIdx, (_, layerNodes) ->
            val y = if (layers == 1) size.height / 2f else topPad + (usableHeight * layerIdx / (layers - 1).toFloat())
            val count = layerNodes.size
            layerNodes.forEachIndexed { colIdx, node ->
                val x = if (count == 1) {
                    size.width / 2f
                } else {
                    sidePad + usableWidth * colIdx / (count - 1).toFloat()
                }
                positionsRef[node.id] = Offset(x, y)
            }
        }

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

        // Draw edges
        for (edge in graph.edges) {
            val from = positionsRef[edge.fromId] ?: continue
            val to = positionsRef[edge.toId] ?: continue
            val edgeColor = when {
                edge.isTimeout -> outlineVariant
                edge.rttMs <= 0 -> outlineVariant
                edge.rttMs < 25 -> semantic.online
                edge.rttMs <= 80 -> semantic.warning
                else -> errorColor
            }
            drawLine(
                color = edgeColor,
                start = from,
                end = to,
                strokeWidth = if (edge.isTimeout) 3f else 4.5f,
                cap = StrokeCap.Round,
                pathEffect = if (edge.isTimeout) dashEffect else null
            )
            if (!edge.isTimeout && edge.rttMs > 0) {
                val midX = (from.x + to.x) / 2f
                val midY = (from.y + to.y) / 2f
                drawIntoCanvas { canvas ->
                    val paint = android.graphics.Paint().apply {
                        color = onSurfaceVariant.toArgb()
                        textSize = 24f
                        textAlign = android.graphics.Paint.Align.CENTER
                        isAntiAlias = true
                    }
                    canvas.nativeCanvas.drawText("${edge.rttMs} ms", midX, midY - 6f, paint)
                }
            }
        }

        // Draw nodes
        for (node in graph.nodes) {
            val center = positionsRef[node.id] ?: continue
            val isSelected = node.id == selectedNodeId
            val baseRadius = when (node.kind) {
                TopologyNodeKind.LOCAL_DEVICE, TopologyNodeKind.GATEWAY -> 28f
                TopologyNodeKind.TARGET -> 24f
                TopologyNodeKind.ROUTER_HOP -> 20f
            }
            val fill = when (node.kind) {
                TopologyNodeKind.LOCAL_DEVICE -> primaryContainer
                TopologyNodeKind.GATEWAY -> primary
                TopologyNodeKind.ROUTER_HOP -> tertiaryContainer
                TopologyNodeKind.TARGET -> secondaryContainer
            }
            val strokeColor = when (node.kind) {
                TopologyNodeKind.LOCAL_DEVICE, TopologyNodeKind.GATEWAY -> primary
                TopologyNodeKind.ROUTER_HOP -> tertiary
                TopologyNodeKind.TARGET -> secondary
            }

            if (isSelected) {
                drawCircle(
                    color = primary.copy(alpha = 0.25f),
                    radius = baseRadius + 12f,
                    center = center
                )
            }
            drawCircle(color = surfaceHigh, radius = baseRadius + 3f, center = center)
            drawCircle(color = fill, radius = baseRadius, center = center)
            drawCircle(
                color = if (isSelected) primary else strokeColor,
                radius = baseRadius,
                center = center,
                style = Stroke(width = if (isSelected) 5f else 3f)
            )

            // Label underneath
            val shortLabel = if (node.label.length > 16) node.label.take(15) + "…" else node.label
            drawIntoCanvas { canvas ->
                val paint = android.graphics.Paint().apply {
                    color = onSurface.toArgb()
                    textSize = 25f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = isSelected || node.kind == TopologyNodeKind.GATEWAY
                    isAntiAlias = true
                }
                canvas.nativeCanvas.drawText(shortLabel, center.x, center.y + baseRadius + 24f, paint)
            }
        }
    }
}

@Composable
private fun NodeInspectionCard(
    node: TopologyNode,
    onDismiss: () -> Unit,
    onOpenPortScanner: (String) -> Unit
) {
    val icon = when (node.kind) {
        TopologyNodeKind.LOCAL_DEVICE -> Icons.Rounded.Smartphone
        TopologyNodeKind.GATEWAY -> Icons.Rounded.Router
        TopologyNodeKind.ROUTER_HOP -> Icons.Rounded.Hub
        TopologyNodeKind.TARGET -> Icons.Rounded.Public
    }
    val isScannable = node.ip.matches(Regex("""^\d{1,3}(\.\d{1,3}){3}$"""))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(node.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${node.ip}${if (node.subtitle.isNotBlank()) " · ${node.subtitle}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Schließen")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressivePillBadge(text = "Ebene ${node.depth}", color = MaterialTheme.colorScheme.primary)
                if (node.rttMs > 0) {
                    ExpressivePillBadge(text = "${node.rttMs} ms", color = MaterialTheme.andoraColors.online)
                }
            }
            if (isScannable && node.kind != TopologyNodeKind.LOCAL_DEVICE) {
                TextButton(
                    onClick = { onOpenPortScanner(node.ip) },
                    modifier = Modifier.testTag("topology_node_portscan")
                ) {
                    Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ports scannen")
                }
            }
        }
    }
}

@Composable
private fun TraceSummaryCard(
    trace: TopologyTrace,
    onRetrace: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd.MM. HH:mm", Locale.GERMANY) }
    val reached = trace.hops.lastOrNull()?.ip?.let { it != "*" } ?: false

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(trace.target, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${trace.targetIp} · ${trace.hops.size} Hops · ${dateFmt.format(Date(trace.tracedAtMs))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ExpressivePillBadge(
                    text = if (reached) "Erreicht" else "Teilpfad",
                    color = if (reached) MaterialTheme.andoraColors.online else MaterialTheme.andoraColors.warning
                )
                IconButton(onClick = onRetrace) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Erneut tracen")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Löschen")
                }
            }
            val hopSummary = trace.hops.joinToString(" → ") { if (it.ip == "*") "*" else it.ip }
            Text(
                text = hopSummary.ifBlank { "Keine Hops erfasst." },
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
