package com.lateinlabs.andora.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class DeviceStatus { ONLINE, OFFLINE, SCANNING, UNREACHABLE }

@Serializable
enum class PortStatus { OPEN, CLOSED, FILTERED }

@Serializable
data class PortScanResult(
    val port: Int,
    val serviceName: String,
    val status: PortStatus,
    val banner: String? = null,
    val version: String? = null
) {
    val isOpen: Boolean get() = status == PortStatus.OPEN

    companion object {
        fun parseVersion(banner: String?): String? {
            if (banner.isNullOrBlank()) return null
            Regex("""OpenSSH[\s_]([\d.]+)""").find(banner)?.let { return "OpenSSH ${it.groupValues[1]}" }
            Regex("""nginx/([\d.]+)""").find(banner)?.let { return "nginx ${it.groupValues[1]}" }
            Regex("""Apache/([\d.]+)""").find(banner)?.let { return "Apache ${it.groupValues[1]}" }
            Regex("""vsftpd\s+([\d.]+)""").find(banner)?.let { return "vsftpd ${it.groupValues[1]}" }
            Regex("""ProFTPD\s+([\d.]+)""").find(banner)?.let { return "ProFTPD ${it.groupValues[1]}" }
            return null
        }
    }
}

data class CommonPort(val port: Int, val name: String, val description: String) {
    companion object {
        val defaults = listOf(
            CommonPort(21, "FTP", "File Transfer Protocol"),
            CommonPort(22, "SSH", "Secure Shell"),
            CommonPort(23, "Telnet", "Unencrypted Text Comm"),
            CommonPort(25, "SMTP", "Simple Mail Transfer"),
            CommonPort(53, "DNS", "Domain Name System"),
            CommonPort(80, "HTTP", "Web Server"),
            CommonPort(110, "POP3", "Post Office Protocol"),
            CommonPort(135, "RPC", "Remote Procedure Call"),
            CommonPort(139, "NetBIOS", "NetBIOS Session Service"),
            CommonPort(161, "SNMP", "Network Management"),
            CommonPort(443, "HTTPS", "Encrypted Web Server"),
            CommonPort(445, "SMB", "Microsoft Network Sharing"),
            CommonPort(548, "AFP", "Apple Filing Protocol"),
            CommonPort(1433, "MSSQL", "Microsoft SQL Server"),
            CommonPort(1883, "MQTT", "IoT Messaging"),
            CommonPort(3306, "MySQL", "MySQL Database"),
            CommonPort(3389, "RDP", "Remote Desktop Protocol"),
            CommonPort(5432, "PostgreSQL", "Postgres Database Server"),
            CommonPort(5900, "VNC", "Virtual Network Computing"),
            CommonPort(6379, "Redis", "Redis Cache Server"),
            CommonPort(8080, "HTTP-Proxy", "Alternative Web Port"),
            CommonPort(8443, "HTTPS-Alt", "Alternative Secure Web Port"),
            CommonPort(27017, "MongoDB", "MongoDB Database")
        )

        val nameMap: Map<Int, String> = defaults.associate { it.port to it.name } + mapOf(
            143 to "IMAP",
            465 to "SMTPS",
            587 to "SMTP-Sub",
            993 to "IMAPS",
            995 to "POP3S",
            1521 to "Oracle",
            1900 to "UPnP/SSDP",
            5000 to "UPnP/HTTP",
            5353 to "mDNS",
            5985 to "WinRM",
            8000 to "HTTP-Alt",
            8008 to "Cast",
            8009 to "Cast-TLS",
            9100 to "IPP/JetDirect",
            62078 to "Apple-Sync"
        )
    }
}

@Serializable
data class NetworkDevice(
    val ip: String,
    val mac: String = "00:00:00:00:00:00",
    val vendor: String = "Unbekannt",
    val hostname: String = "",
    val status: DeviceStatus = DeviceStatus.ONLINE,
    val responseTimeMs: Int = 0,
    val openPorts: List<PortScanResult> = emptyList(),
    val lastSeenMs: Long = System.currentTimeMillis(),
    val deviceType: String? = null,
    val osFingerprint: String? = null,
    val ipv6Addresses: List<String> = emptyList(),
    val isKnown: Boolean = true,
    val discoveredBy: String = "TCP"
) {
    val displayName: String
        get() = when {
            hostname.isNotBlank() -> hostname
            vendor.isNotBlank() && vendor != "Unbekannt" -> "$vendor Device"
            else -> ip
        }

    val hasMac: Boolean
        get() = mac.isNotBlank() && mac != "00:00:00:00:00:00"

    val insecurePorts: List<PortScanResult>
        get() = openPorts.filter { it.port in setOf(21, 23, 69, 161) }

    val remoteAccessPorts: List<PortScanResult>
        get() = openPorts.filter { it.port in setOf(22, 23, 3389, 5900, 5901, 5985) }

    val hasVulnerabilities: Boolean get() = insecurePorts.isNotEmpty()
}

data class WifiDetails(
    val ssid: String,
    val bssid: String,
    val rssi: Int,
    val frequencyGhz: Double,
    val channel: Int,
    val securityType: String,
    val localIp: String,
    val gatewayIp: String,
    val subnetMask: String,
    val dns1: String,
    val dns2: String,
    val linkSpeedMbps: Int = 0,
    val interfaceName: String = "wlan0",
    val dhcpServerIp: String = ""
) {
    val signalPercentage: Int
        get() = when {
            rssi >= -50 -> 100
            rssi <= -100 -> 0
            else -> (2 * (rssi + 100)).coerceIn(0, 100)
        }

    val signalQuality: String
        get() = when {
            signalPercentage >= 80 -> "Ausgezeichnet"
            signalPercentage >= 60 -> "Gut"
            signalPercentage >= 40 -> "Mäßig"
            else -> "Schwach"
        }

    val is5GHz: Boolean get() = frequencyGhz >= 4.9
}

data class WifiApInfo(
    val ssid: String,
    val bssid: String,
    val frequencyMhz: Int,
    val channel: Int,
    val level: Int
) {
    val frequencyGhz: Double get() = Math.round(frequencyMhz / 100.0) / 10.0
    val displaySsid: String get() = ssid.ifBlank { "Verstecktes Netzwerk" }
}

data class WifiChannelOccupancy(
    val channel: Int,
    val frequencyGhz: Double,
    val deviceCount: Int,
    val avgRssi: Int,
    val aps: List<WifiApInfo> = emptyList()
)

data class SignalSample(val rssi: Int, val timestampMs: Long)

@Serializable
enum class VulnSeverity { CRITICAL, HIGH, MEDIUM, LOW, INFO }

@Serializable
enum class VulnCategory { INSECURE_PROTOCOL, OPEN_SERVICE, WEAK_CONFIG, EXPIRED_CERT }

@Serializable
data class VulnerabilityResult(
    val id: String,
    val title: String,
    val description: String,
    val severity: VulnSeverity,
    val category: VulnCategory,
    val relatedPort: Int? = null,
    val serviceName: String? = null,
    val recommendation: String,
    val confirmed: Boolean = false
) {
    val severityLabel: String
        get() = when (severity) {
            VulnSeverity.CRITICAL -> "KRITISCH"
            VulnSeverity.HIGH -> "HOCH"
            VulnSeverity.MEDIUM -> "MITTEL"
            VulnSeverity.LOW -> "NIEDRIG"
            VulnSeverity.INFO -> "INFO"
        }

    companion object {
        fun order(s: VulnSeverity): Int = when (s) {
            VulnSeverity.CRITICAL -> 0
            VulnSeverity.HIGH -> 1
            VulnSeverity.MEDIUM -> 2
            VulnSeverity.LOW -> 3
            VulnSeverity.INFO -> 4
        }
    }
}

@Serializable
data class DeviceVulnReport(
    val deviceIp: String,
    val deviceLabel: String,
    val vulnerabilities: List<VulnerabilityResult>,
    val scannedAtMs: Long = System.currentTimeMillis()
) {
    val criticalCount: Int get() = vulnerabilities.count { it.severity == VulnSeverity.CRITICAL }
    val highCount: Int get() = vulnerabilities.count { it.severity == VulnSeverity.HIGH }
    val totalIssues: Int get() = vulnerabilities.size

    val overallRisk: VulnSeverity
        get() = when {
            criticalCount > 0 -> VulnSeverity.CRITICAL
            highCount > 0 -> VulnSeverity.HIGH
            vulnerabilities.any { it.severity == VulnSeverity.MEDIUM } -> VulnSeverity.MEDIUM
            vulnerabilities.any { it.severity == VulnSeverity.LOW } -> VulnSeverity.LOW
            else -> VulnSeverity.INFO
        }

    val riskScore: Int
        get() {
            var score = when (overallRisk) {
                VulnSeverity.CRITICAL -> 90
                VulnSeverity.HIGH -> 65
                VulnSeverity.MEDIUM -> 40
                VulnSeverity.LOW -> 20
                VulnSeverity.INFO -> 5
            }
            if (criticalCount > 1) score += 10
            if (highCount > 2) score += 5
            if (totalIssues >= 5) score += 5
            return score.coerceIn(0, 100)
        }
}

data class SsdpDevice(
    val ip: String,
    val st: String,
    val usn: String,
    val sts: List<String> = listOf(st),
    val server: String? = null,
    val location: String? = null,
    val friendlyName: String? = null,
    val manufacturer: String? = null,
    val modelName: String? = null,
    val modelNumber: String? = null
) {
    val displayName: String
        get() = when {
            !friendlyName.isNullOrBlank() -> friendlyName
            !modelName.isNullOrBlank() -> listOfNotNull(manufacturer, modelName).joinToString(" ")
            !server.isNullOrBlank() -> server.substringBefore(' ').take(40)
            else -> ip
        }

    val deviceCategory: String
        get() {
            val all = (sts + st).joinToString(" ").lowercase()
            return when {
                all.contains("internetgateway") || all.contains("wandevice") -> "Router / Gateway"
                all.contains("mediaserver") -> "Media Server"
                all.contains("mediarenderer") -> "Media Renderer"
                all.contains("printer") -> "Drucker"
                all.contains("tv") || all.contains("roku") || all.contains("dial") -> "Smart TV"
                else -> "UPnP-Gerät"
            }
        }
}

data class NsdDiscoveredService(
    val name: String,
    val type: String,
    val ip: String,
    val port: Int,
    val discoveredAtMs: Long = System.currentTimeMillis()
) {
    val displayType: String
        get() = when {
            type.contains("_ssh") -> "SSH"
            type.contains("_https") -> "HTTPS"
            type.contains("_http") -> "HTTP"
            type.contains("_ipp") -> "Drucker (IPP)"
            type.contains("_googlecast") -> "Chromecast"
            type.contains("_airplay") -> "AirPlay"
            type.contains("_smb") -> "SMB / Freigabe"
            type.contains("_sftp") -> "SFTP"
            else -> type.trimEnd('.')
        }
}

@Serializable
data class UptimeRecord(
    val timestampMs: Long,
    val isOnline: Boolean,
    val responseTimeMs: Int
)

@Serializable
data class MonitoredHost(
    val ip: String,
    val label: String,
    val mac: String = "",
    val recentHistory: List<UptimeRecord> = emptyList()
) {
    val isCurrentlyOnline: Boolean get() = recentHistory.lastOrNull()?.isOnline ?: false

    val uptimePercentage: Double
        get() {
            if (recentHistory.isEmpty()) return 0.0
            return (recentHistory.count { it.isOnline }.toDouble() / recentHistory.size) * 100.0
        }

    val avgResponseTimeMs: Double
        get() {
            val online = recentHistory.filter { it.isOnline && it.responseTimeMs > 0 }
            if (online.isEmpty()) return 0.0
            return online.map { it.responseTimeMs }.average()
        }
}

@Serializable
data class NetworkSnapshot(
    val id: String,
    val timestampMs: Long,
    val subnetPrefix: String,
    val label: String? = null,
    val devices: List<NetworkDevice>
) {
    val deviceCount: Int get() = devices.size
}

data class NetworkDiff(
    val newDevices: List<NetworkDevice>,
    val missingDevices: List<NetworkDevice>
)

@Serializable
data class WolTarget(
    val ip: String,
    val mac: String,
    val label: String
)

data class PingPacket(
    val sequence: Int,
    val success: Boolean,
    val responseTimeMs: Int,
    val ttl: Int = 64
)

@Serializable
data class TracerouteHop(
    val hop: Int,
    val ip: String,
    val rttMs: Int
)

data class DnsRecord(
    val recordType: String,
    val value: String,
    val ttl: Int = 0
)

@Serializable
data class ToolLogEntry(
    val timestampMs: Long,
    val source: String,
    val level: String,
    val message: String
)

@Serializable
data class BugNote(
    val id: String,
    val timestampMs: Long,
    val title: String,
    val body: String,
    val tag: String = "Hinweis"
)

@Serializable
enum class ScanSpeed { FAST, AUTO, EXACT }

@Serializable
enum class AppThemeMode { SYSTEM, DARK, LIGHT }

@Serializable
data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val scanSpeed: ScanSpeed = ScanSpeed.AUTO,
    val autoScanOnLaunch: Boolean = false,
    val showOfflineDevices: Boolean = true,
    val resolveHostnames: Boolean = true,
    val autoRefresh: Boolean = false,
    val refreshIntervalSec: Int = 30,
    val customInterfaceName: String = "",
    val showScanNotifications: Boolean = true,
    val preferExactSource: Boolean = true,
    val autoCheckUpdates: Boolean = false,
    val onboardingCompleted: Boolean = false
)

// --- Traceroute Network Topology ---
@Serializable
data class TopologyTrace(
    val target: String,
    val targetIp: String,
    val hops: List<TracerouteHop>,
    val tracedAtMs: Long = System.currentTimeMillis()
)

enum class TopologyNodeKind { LOCAL_DEVICE, GATEWAY, ROUTER_HOP, TARGET }

data class TopologyNode(
    val id: String,
    val label: String,
    val ip: String,
    val kind: TopologyNodeKind,
    val depth: Int,
    val rttMs: Int,
    val subtitle: String = ""
)

data class TopologyEdge(
    val fromId: String,
    val toId: String,
    val rttMs: Int,
    val isTimeout: Boolean = false
)

data class TopologyGraph(
    val nodes: List<TopologyNode> = emptyList(),
    val edges: List<TopologyEdge> = emptyList(),
    val maxDepth: Int = 0
)

// --- Known Networks & Device Merging ---
@Serializable
data class KnownDeviceRecord(
    val id: String,
    val primaryIp: String,
    val ipHistory: List<String> = emptyList(),
    val mac: String = "00:00:00:00:00:00",
    val vendor: String = "Unbekannt",
    val hostnames: List<String> = emptyList(),
    val mdnsNames: List<String> = emptyList(),
    val deviceType: String? = null,
    val osFingerprint: String? = null,
    val openPortNumbers: List<Int> = emptyList(),
    val customAlias: String? = null,
    val firstSeenMs: Long = System.currentTimeMillis(),
    val lastSeenMs: Long = System.currentTimeMillis(),
    val seenCount: Int = 1,
    val mergeReasons: List<String> = emptyList()
) {
    val hasMac: Boolean get() = mac.isNotBlank() && mac != "00:00:00:00:00:00"

    val displayName: String
        get() = when {
            !customAlias.isNullOrBlank() -> customAlias
            hostnames.isNotEmpty() -> hostnames.first()
            mdnsNames.isNotEmpty() -> mdnsNames.first()
            vendor.isNotBlank() && vendor != "Unbekannt" -> "$vendor Gerät"
            else -> primaryIp
        }
}

@Serializable
data class KnownNetwork(
    val id: String,
    val ssid: String,
    val bssid: String,
    val subnetPrefix: String,
    val gatewayIp: String,
    val localIpHistory: List<String> = emptyList(),
    val firstSeenMs: Long = System.currentTimeMillis(),
    val lastSeenMs: Long = System.currentTimeMillis(),
    val visitCount: Int = 1,
    val devices: List<KnownDeviceRecord> = emptyList()
)

// --- Defensive ARP-Change & Rogue-DHCP Guard ---
@Serializable
enum class GuardSeverity { CRITICAL, WARNING, INFO }

@Serializable
enum class GuardAlertType {
    GATEWAY_MAC_CHANGED,
    ARP_MAC_FLIP,
    DUPLICATE_MAC_IP,
    ROGUE_DHCP_CANDIDATE,
    DNS_SERVER_CHANGED
}

@Serializable
data class GuardAlert(
    val id: String,
    val type: GuardAlertType,
    val severity: GuardSeverity,
    val title: String,
    val description: String,
    val targetIp: String,
    val previousValue: String? = null,
    val currentValue: String? = null,
    val recommendation: String,
    val detectedAtMs: Long = System.currentTimeMillis(),
    val acknowledged: Boolean = false
)

@Serializable
data class NetworkGuardBaseline(
    val networkId: String,
    val networkLabel: String,
    val gatewayIp: String,
    val gatewayMac: String,
    val dhcpServerIp: String,
    val dnsServers: List<String> = emptyList(),
    val ipToMac: Map<String, String> = emptyMap(),
    val savedAtMs: Long = System.currentTimeMillis()
)

