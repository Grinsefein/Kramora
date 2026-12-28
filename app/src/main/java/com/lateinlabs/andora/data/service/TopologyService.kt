package com.lateinlabs.andora.data.service

import com.lateinlabs.andora.data.model.NetworkDevice
import com.lateinlabs.andora.data.model.TopologyEdge
import com.lateinlabs.andora.data.model.TopologyGraph
import com.lateinlabs.andora.data.model.TopologyNode
import com.lateinlabs.andora.data.model.TopologyNodeKind
import com.lateinlabs.andora.data.model.TopologyTrace

/**
 * Merges one or more traceroute paths into a layered network topology graph
 * suitable for Canvas rendering (depth 0 = local device, depth 1 = gateway,
 * deeper layers = intermediate router hops and final target hosts).
 */
object TopologyService {

    fun buildGraph(
        localIp: String?,
        gatewayIp: String?,
        traces: List<TopologyTrace>,
        devices: List<NetworkDevice>,
        aliases: Map<String, String> = emptyMap()
    ): TopologyGraph {
        val deviceByIp = devices.associateBy { it.ip }
        val nodes = LinkedHashMap<String, TopologyNode>()
        val edges = LinkedHashMap<String, TopologyEdge>()

        val selfIp = localIp?.takeIf { it.isNotBlank() } ?: "Dieses Gerät"
        val selfId = "local:$selfIp"
        nodes[selfId] = TopologyNode(
            id = selfId,
            label = "Dieses Gerät",
            ip = selfIp,
            kind = TopologyNodeKind.LOCAL_DEVICE,
            depth = 0,
            rttMs = 0,
            subtitle = "Android-Endgerät"
        )

        val gwIp = gatewayIp?.takeIf { it.isNotBlank() }
        val gwId = gwIp?.let { ip ->
            val id = "gw:$ip"
            val gwDev = deviceByIp[ip]
            val gwLabel = aliases[ip]?.takeIf { it.isNotBlank() }
                ?: gwDev?.hostname?.takeIf { it.isNotBlank() }
                ?: "Router / Gateway"
            val gwSub = gwDev?.vendor?.takeIf { it != "Unbekannt" } ?: "Standard-Gateway"
            nodes[id] = TopologyNode(
                id = id,
                label = gwLabel,
                ip = ip,
                kind = TopologyNodeKind.GATEWAY,
                depth = 1,
                rttMs = gwDev?.responseTimeMs ?: 0,
                subtitle = gwSub
            )
            edges["$selfId->$id"] = TopologyEdge(selfId, id, gwDev?.responseTimeMs ?: 0, isTimeout = false)
            id
        }

        if (traces.isEmpty()) {
            // Also include up to 6 discovered LAN devices directly off the gateway when no traces exist yet
            if (gwId != null) {
                devices
                    .filter { it.ip != selfIp && it.ip != gwIp }
                    .take(6)
                    .forEach { dev ->
                        val id = "lan:${dev.ip}"
                        val label = aliases[dev.ip]?.takeIf { it.isNotBlank() } ?: dev.displayName
                        nodes[id] = TopologyNode(
                            id = id,
                            label = label,
                            ip = dev.ip,
                            kind = TopologyNodeKind.TARGET,
                            depth = 2,
                            rttMs = dev.responseTimeMs,
                            subtitle = dev.deviceType ?: dev.vendor.takeIf { it != "Unbekannt" }.orEmpty()
                        )
                        edges["$gwId->$id"] = TopologyEdge(gwId, id, dev.responseTimeMs, isTimeout = false)
                    }
            }
            val maxDepth = nodes.values.maxOfOrNull { it.depth } ?: 0
            return TopologyGraph(nodes.values.toList(), edges.values.toList(), maxDepth)
        }

        for (trace in traces) {
            var prevNodeId = selfId
            val cleanedHops = trace.hops.sortedBy { it.hop }

            cleanedHops.forEachIndexed { idx, hop ->
                val isLast = idx == cleanedHops.lastIndex
                val isTimeout = hop.ip == "*" || hop.ip.isBlank()
                val depth = hop.hop.coerceAtLeast(1)

                val nodeId: String
                val node: TopologyNode

                if (gwIp != null && hop.ip == gwIp) {
                    nodeId = gwId!!
                    val existing = nodes[nodeId]!!
                    val bestRtt = when {
                        existing.rttMs <= 0 -> hop.rttMs
                        hop.rttMs <= 0 -> existing.rttMs
                        else -> minOf(existing.rttMs, hop.rttMs)
                    }
                    node = existing.copy(rttMs = bestRtt)
                } else if (isTimeout) {
                    nodeId = "timeout:${trace.target}:${hop.hop}"
                    node = TopologyNode(
                        id = nodeId,
                        label = "Hop ${hop.hop} (*)",
                        ip = "Keine Antwort",
                        kind = if (isLast) TopologyNodeKind.TARGET else TopologyNodeKind.ROUTER_HOP,
                        depth = depth,
                        rttMs = 0,
                        subtitle = "ICMP gefiltert"
                    )
                } else {
                    val isTargetNode = isLast || hop.ip == trace.targetIp || hop.ip == trace.target
                    nodeId = if (isTargetNode) "target:${hop.ip}" else "hop:${hop.ip}"
                    val dev = deviceByIp[hop.ip]
                    val existing = nodes[nodeId]
                    val label = when {
                        !aliases[hop.ip].isNullOrBlank() -> aliases[hop.ip]!!
                        isTargetNode && trace.target != hop.ip -> trace.target
                        dev != null && dev.hostname.isNotBlank() -> dev.hostname
                        else -> shortIpLabel(hop.ip)
                    }
                    val subtitle = when {
                        isTargetNode -> "Ziel · ${hop.ip}"
                        dev != null && dev.vendor != "Unbekannt" -> dev.vendor
                        else -> "Hop $depth"
                    }
                    val nextDepth = if (existing != null) minOf(existing.depth, depth) else depth
                    val bestRtt = when {
                        existing == null -> hop.rttMs
                        existing.rttMs <= 0 -> hop.rttMs
                        hop.rttMs <= 0 -> existing.rttMs
                        else -> minOf(existing.rttMs, hop.rttMs)
                    }
                    node = TopologyNode(
                        id = nodeId,
                        label = label,
                        ip = hop.ip,
                        kind = if (existing?.kind == TopologyNodeKind.TARGET || isTargetNode) {
                            TopologyNodeKind.TARGET
                        } else {
                            TopologyNodeKind.ROUTER_HOP
                        },
                        depth = nextDepth,
                        rttMs = bestRtt,
                        subtitle = subtitle
                    )
                }

                nodes[nodeId] = node

                if (prevNodeId != nodeId) {
                    val edgeKey = "$prevNodeId->$nodeId"
                    val prevEdge = edges[edgeKey]
                    if (prevEdge == null || (prevEdge.isTimeout && !isTimeout) ||
                        (!isTimeout && hop.rttMs > 0 && (prevEdge.rttMs <= 0 || hop.rttMs < prevEdge.rttMs))
                    ) {
                        edges[edgeKey] = TopologyEdge(
                            fromId = prevNodeId,
                            toId = nodeId,
                            rttMs = hop.rttMs,
                            isTimeout = isTimeout
                        )
                    }
                }
                prevNodeId = nodeId
            }

            // Ensure target node exists even if traceroute ended on timeouts before reaching it
            val lastHopIp = cleanedHops.lastOrNull()?.ip
            if (lastHopIp != trace.targetIp && lastHopIp != trace.target && trace.targetIp.isNotBlank()) {
                val targetId = "target:${trace.targetIp}"
                if (!nodes.containsKey(targetId)) {
                    val depth = (cleanedHops.maxOfOrNull { it.hop } ?: 1) + 1
                    nodes[targetId] = TopologyNode(
                        id = targetId,
                        label = trace.target,
                        ip = trace.targetIp,
                        kind = TopologyNodeKind.TARGET,
                        depth = depth,
                        rttMs = 0,
                        subtitle = "Ziel (nicht per ICMP erreicht)"
                    )
                    if (prevNodeId != targetId) {
                        edges["$prevNodeId->$targetId"] = TopologyEdge(
                            fromId = prevNodeId,
                            toId = targetId,
                            rttMs = 0,
                            isTimeout = true
                        )
                    }
                }
            }
        }

        // Normalize depths tightly so there are no huge empty columns when a hop times out
        val distinctDepths = nodes.values.map { it.depth }.distinct().sorted()
        val depthMap = distinctDepths.withIndex().associate { (index, original) -> original to index }
        val normalizedNodes = nodes.values.map { it.copy(depth = depthMap[it.depth] ?: it.depth) }
        val maxDepth = normalizedNodes.maxOfOrNull { it.depth } ?: 0

        return TopologyGraph(
            nodes = normalizedNodes,
            edges = edges.values.toList(),
            maxDepth = maxDepth
        )
    }

    private fun shortIpLabel(ip: String): String {
        val parts = ip.split('.')
        return if (parts.size == 4) "${parts[0]}.${parts[1]}.${parts[2]}.${parts[3]}" else ip.take(18)
    }
}
