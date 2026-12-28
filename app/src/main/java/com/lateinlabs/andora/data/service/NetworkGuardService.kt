package com.lateinlabs.andora.data.service

import com.lateinlabs.andora.data.model.GuardAlert
import com.lateinlabs.andora.data.model.GuardAlertType
import com.lateinlabs.andora.data.model.GuardSeverity
import com.lateinlabs.andora.data.model.NetworkGuardBaseline
import com.lateinlabs.andora.data.model.WifiDetails

/**
 * Strictly read-only, defensive anomaly detector for local LAN integrity.
 *
 * Compares the currently observed read-only ARP/neighbor table, gateway MAC,
 * DHCP server address (from Android LinkProperties / DhcpInfo), and DNS server
 * list against a user-saved trusted baseline to flag potential ARP spoofing,
 * duplicate MAC conflicts, or rogue DHCP/DNS server changes.
 *
 * Never crafts, injects, or spoofs network traffic.
 */
object NetworkGuardService {

    fun createBaseline(
        networkId: String,
        wifi: WifiDetails,
        arpEntries: List<ArpEntry>,
        nowMs: Long = System.currentTimeMillis()
    ): NetworkGuardBaseline {
        val ipToMac = arpEntries
            .filter { it.mac.isNotBlank() && it.mac != "00:00:00:00:00:00" }
            .associate { it.ip to it.mac.uppercase() }
        val gwMac = ipToMac[wifi.gatewayIp].orEmpty()
        val dnsList = listOf(wifi.dns1, wifi.dns2).filter { it.isNotBlank() && it != "—" }

        return NetworkGuardBaseline(
            networkId = networkId,
            networkLabel = wifi.ssid,
            gatewayIp = wifi.gatewayIp,
            gatewayMac = gwMac,
            dhcpServerIp = wifi.dhcpServerIp,
            dnsServers = dnsList,
            ipToMac = ipToMac,
            savedAtMs = nowMs
        )
    }

    fun analyze(
        wifi: WifiDetails?,
        arpEntries: List<ArpEntry>,
        baseline: NetworkGuardBaseline?,
        nowMs: Long = System.currentTimeMillis()
    ): List<GuardAlert> {
        val alerts = mutableListOf<GuardAlert>()
        val validArp = arpEntries.filter { it.mac.isNotBlank() && it.mac != "00:00:00:00:00:00" }
        val currentMap = validArp.associate { it.ip to it.mac.uppercase() }

        // 1. Duplicate MAC claiming multiple IPs (active even without a baseline)
        val ipsByMac = validArp.groupBy { it.mac.uppercase() }
            .filterValues { entries -> entries.map { it.ip }.distinct().size >= 2 }

        for ((mac, entries) in ipsByMac) {
            val ips = entries.map { it.ip }.distinct().sortedBy { NetworkScannerService.ipSortKey(it) }
            val includesGateway = wifi != null && wifi.gatewayIp in ips
            alerts.add(
                GuardAlert(
                    id = "dup-mac:$mac:${ips.joinToString(",")}",
                    type = GuardAlertType.DUPLICATE_MAC_IP,
                    severity = if (includesGateway) GuardSeverity.CRITICAL else GuardSeverity.WARNING,
                    title = if (includesGateway) {
                        "Gateway-MAC auf mehreren IPs erkannt"
                    } else {
                        "Doppelte MAC-Adresse im LAN"
                    },
                    description = "Die MAC-Adresse $mac beantwortet gleichzeitig ${ips.size} IP-Adressen (${ips.joinToString(", ")}). " +
                        "Dies kann auf ARP-Spoofing oder auf einen Proxy-ARP-/Mesh-Router hinweisen.",
                    targetIp = ips.first(),
                    previousValue = null,
                    currentValue = "$mac → ${ips.joinToString(", ")}",
                    recommendation = if (includesGateway) {
                        "Prüfe sofort die anderen Geräte im Netzwerk und nutze HTTPS/VPN bis geklärt ist, ob ein Proxy-ARP-Knoten legitim ist."
                    } else {
                        "Überprüfe, ob die genannten IPs zu einem VM-Host, Repeater oder Dual-IP-Gerät gehören."
                    },
                    detectedAtMs = nowMs
                )
            )
        }

        if (baseline == null || wifi == null) return alerts

        // 2. Gateway MAC change check (highest priority ARP-spoofing indicator)
        val currentGwMac = currentMap[wifi.gatewayIp].orEmpty()
        if (baseline.gatewayMac.isNotBlank() &&
            currentGwMac.isNotBlank() &&
            !baseline.gatewayMac.equals(currentGwMac, ignoreCase = true)
        ) {
            alerts.add(
                GuardAlert(
                    id = "gw-mac:${wifi.gatewayIp}:$currentGwMac",
                    type = GuardAlertType.GATEWAY_MAC_CHANGED,
                    severity = GuardSeverity.CRITICAL,
                    title = "Gateway-MAC-Adresse hat sich geändert",
                    description = "Das Standard-Gateway ${wifi.gatewayIp} meldet eine andere Hardware-Adresse als in der vertrauenswürdigen Basislinie.",
                    targetIp = wifi.gatewayIp,
                    previousValue = baseline.gatewayMac,
                    currentValue = currentGwMac,
                    recommendation = "Mögliches ARP-Spoofing oder Router-Tausch. Trenne bei Verdacht das WLAN, aktiviere ein VPN oder prüfe die Router-Oberfläche.",
                    detectedAtMs = nowMs
                )
            )
        }

        // 3. Individual LAN host ARP MAC-flip check
        for ((ip, currentMac) in currentMap) {
            if (ip == wifi.gatewayIp) continue
            val expectedMac = baseline.ipToMac[ip] ?: continue
            if (!expectedMac.equals(currentMac, ignoreCase = true)) {
                alerts.add(
                    GuardAlert(
                        id = "mac-flip:$ip:$currentMac",
                        type = GuardAlertType.ARP_MAC_FLIP,
                        severity = GuardSeverity.WARNING,
                        title = "ARP-Zuordnung geändert ($ip)",
                        description = "Für die IP-Adresse $ip wurde eine neue MAC-Adresse beobachtet (häufig durch DHCP-Neuvergabe, WLAN-MAC-Randomisierung oder Spoofing).",
                        targetIp = ip,
                        previousValue = expectedMac,
                        currentValue = currentMac,
                        recommendation = "Wenn das Gerät keine neue IP per DHCP erhalten hat, prüfe den Host im Netzwerk oder aktualisiere die Basislinie.",
                        detectedAtMs = nowMs
                    )
                )
            }
        }

        // 4. DHCP Server drift check (rogue DHCP candidate indicator)
        if (baseline.dhcpServerIp.isNotBlank() &&
            wifi.dhcpServerIp.isNotBlank() &&
            baseline.dhcpServerIp != wifi.dhcpServerIp
        ) {
            alerts.add(
                GuardAlert(
                    id = "dhcp-drift:${wifi.dhcpServerIp}",
                    type = GuardAlertType.ROGUE_DHCP_CANDIDATE,
                    severity = GuardSeverity.CRITICAL,
                    title = "Unerwarteter DHCP-Server erkannt",
                    description = "Die aktuelle IP-Zuweisung stammt von ${wifi.dhcpServerIp} statt vom vertrauenswürdigen Server ${baseline.dhcpServerIp}.",
                    targetIp = wifi.dhcpServerIp,
                    previousValue = baseline.dhcpServerIp,
                    currentValue = wifi.dhcpServerIp,
                    recommendation = "Ein fremder DHCP-Server kann DNS/Gateway umleiten. Deaktiviere unbekannte DHCP-Dienste im Router/Switch oder prüfe neue Netzwerkgeräte.",
                    detectedAtMs = nowMs
                )
            )
        }

        // 5. DNS server configuration drift check
        val currentDns = listOf(wifi.dns1, wifi.dns2).filter { it.isNotBlank() && it != "—" }.sorted()
        val baselineDns = baseline.dnsServers.filter { it.isNotBlank() && it != "—" }.sorted()
        if (baselineDns.isNotEmpty() && currentDns.isNotEmpty() && currentDns != baselineDns) {
            alerts.add(
                GuardAlert(
                    id = "dns-drift:${currentDns.joinToString(",")}",
                    type = GuardAlertType.DNS_SERVER_CHANGED,
                    severity = GuardSeverity.WARNING,
                    title = "DNS-Server haben sich geändert",
                    description = "Die über DHCP erhaltenen DNS-Server weichen von der gespeicherten Basislinie ab.",
                    targetIp = currentDns.first(),
                    previousValue = baselineDns.joinToString(", "),
                    currentValue = currentDns.joinToString(", "),
                    recommendation = "Prüfe, ob ein Router-Update oder Pi-hole/AdGuard die DNS-Einstellungen angepasst hat, andernfalls nutze privates DNS (DoT).",
                    detectedAtMs = nowMs
                )
            )
        }

        return alerts.sortedWith(compareBy<GuardAlert> { severityRank(it.severity) }.thenByDescending { it.detectedAtMs })
    }

    private fun severityRank(severity: GuardSeverity): Int = when (severity) {
        GuardSeverity.CRITICAL -> 0
        GuardSeverity.WARNING -> 1
        GuardSeverity.INFO -> 2
    }
}
