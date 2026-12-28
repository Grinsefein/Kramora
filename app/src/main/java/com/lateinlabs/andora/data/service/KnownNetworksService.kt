package com.lateinlabs.andora.data.service

import com.lateinlabs.andora.data.model.KnownDeviceRecord
import com.lateinlabs.andora.data.model.KnownNetwork
import com.lateinlabs.andora.data.model.NetworkDevice
import com.lateinlabs.andora.data.model.NsdDiscoveredService
import com.lateinlabs.andora.data.model.WifiDetails
import java.util.UUID

/**
 * Tracks known networks (by BSSID or subnet prefix) incrementally over time,
 * preserving IP history and first/last-seen timestamps while merging devices
 * across MAC address, mDNS service names, hostnames, and port/OS fingerprints.
 */
object KnownNetworksService {

    private const val MAX_NETWORKS = 30
    private const val MAX_IP_HISTORY = 20
    private const val MAX_DEVICES_PER_NETWORK = 150

    fun networkIdFor(wifi: WifiDetails?, subnetPrefix: String): String {
        val bssid = wifi?.bssid?.trim().orEmpty()
        return if (isUsableBssid(bssid)) {
            bssid.uppercase()
        } else {
            "subnet:$subnetPrefix"
        }
    }

    private fun isUsableBssid(bssid: String): Boolean =
        bssid.isNotBlank() && bssid != "—" && bssid != "02:00:00:00:00:00" && bssid != "00:00:00:00:00:00"

    fun upsertNetworkScan(
        existingNetworks: List<KnownNetwork>,
        wifi: WifiDetails?,
        subnetPrefix: String,
        scannedDevices: List<NetworkDevice>,
        nsdServices: List<NsdDiscoveredService>,
        aliases: Map<String, String>,
        nowMs: Long = System.currentTimeMillis()
    ): List<KnownNetwork> {
        val netId = networkIdFor(wifi, subnetPrefix)
        val existing = existingNetworks.find { it.id == netId }
        val localIp = wifi?.localIp?.takeIf { it.isNotBlank() }

        val updatedLocalHistory = buildList {
            if (localIp != null) add(localIp)
            existing?.localIpHistory?.forEach { if (it != localIp) add(it) }
        }.take(MAX_IP_HISTORY)

        val mdnsByIp = nsdServices
            .filter { it.ip.isNotBlank() && it.name.isNotBlank() }
            .groupBy { it.ip }
            .mapValues { (_, list) -> list.map { it.name.trim() }.distinct() }

        val records = existing?.devices?.toMutableList() ?: mutableListOf()

        for (dev in scannedDevices) {
            val mdnsForDev = mdnsByIp[dev.ip].orEmpty()
            val aliasForDev = aliases[dev.ip]?.takeIf { it.isNotBlank() }
                ?: if (dev.hasMac) aliases[dev.mac]?.takeIf { it.isNotBlank() } else null
            val openPorts = dev.openPorts.filter { it.isOpen }.map { it.port }.distinct().sorted()

            val match = findBestMatch(records, dev, mdnsForDev, openPorts)
            if (match != null) {
                val (idx, reason) = match
                val prev = records[idx]
                records[idx] = mergeIntoRecord(
                    prev = prev,
                    dev = dev,
                    mdnsNames = mdnsForDev,
                    openPorts = openPorts,
                    alias = aliasForDev,
                    reason = reason,
                    nowMs = nowMs
                )
            } else {
                records.add(
                    KnownDeviceRecord(
                        id = UUID.randomUUID().toString(),
                        primaryIp = dev.ip,
                        ipHistory = listOf(dev.ip),
                        mac = if (dev.hasMac) dev.mac.uppercase() else "00:00:00:00:00:00",
                        vendor = dev.vendor,
                        hostnames = listOfNotNull(cleanHostname(dev.hostname, dev.ip)),
                        mdnsNames = mdnsForDev,
                        deviceType = dev.deviceType,
                        osFingerprint = dev.osFingerprint,
                        openPortNumbers = openPorts,
                        customAlias = aliasForDev,
                        firstSeenMs = nowMs,
                        lastSeenMs = nowMs,
                        seenCount = 1,
                        mergeReasons = emptyList()
                    )
                )
            }
        }

        val sortedRecords = records
            .sortedWith(compareByDescending<KnownDeviceRecord> { it.lastSeenMs }.thenBy { NetworkScannerService.ipSortKey(it.primaryIp) })
            .take(MAX_DEVICES_PER_NETWORK)

        val updatedNet = KnownNetwork(
            id = netId,
            ssid = wifi?.ssid?.takeIf { it.isNotBlank() } ?: existing?.ssid ?: "Subnetz $subnetPrefix.0/24",
            bssid = wifi?.bssid?.takeIf { isUsableBssid(it) }?.uppercase() ?: existing?.bssid ?: "—",
            subnetPrefix = subnetPrefix,
            gatewayIp = wifi?.gatewayIp?.takeIf { it.isNotBlank() } ?: existing?.gatewayIp.orEmpty(),
            localIpHistory = updatedLocalHistory,
            firstSeenMs = existing?.firstSeenMs ?: nowMs,
            lastSeenMs = nowMs,
            visitCount = (existing?.visitCount ?: 0) + 1,
            devices = sortedRecords
        )

        return (listOf(updatedNet) + existingNetworks.filterNot { it.id == netId })
            .sortedByDescending { it.lastSeenMs }
            .take(MAX_NETWORKS)
    }

    /**
     * Merges two existing device records manually chosen by the user.
     */
    fun mergeTwoRecords(
        network: KnownNetwork,
        primaryId: String,
        secondaryId: String
    ): KnownNetwork {
        if (primaryId == secondaryId) return network
        val primary = network.devices.find { it.id == primaryId } ?: return network
        val secondary = network.devices.find { it.id == secondaryId } ?: return network

        val combined = KnownDeviceRecord(
            id = primary.id,
            primaryIp = if (primary.lastSeenMs >= secondary.lastSeenMs) primary.primaryIp else secondary.primaryIp,
            ipHistory = (primary.ipHistory + secondary.ipHistory).distinct().take(MAX_IP_HISTORY),
            mac = if (primary.hasMac) primary.mac else secondary.mac,
            vendor = if (primary.vendor != "Unbekannt") primary.vendor else secondary.vendor,
            hostnames = (primary.hostnames + secondary.hostnames).distinct().take(10),
            mdnsNames = (primary.mdnsNames + secondary.mdnsNames).distinct().take(12),
            deviceType = primary.deviceType ?: secondary.deviceType,
            osFingerprint = primary.osFingerprint ?: secondary.osFingerprint,
            openPortNumbers = (primary.openPortNumbers + secondary.openPortNumbers).distinct().sorted().take(32),
            customAlias = primary.customAlias ?: secondary.customAlias,
            firstSeenMs = minOf(primary.firstSeenMs, secondary.firstSeenMs),
            lastSeenMs = maxOf(primary.lastSeenMs, secondary.lastSeenMs),
            seenCount = primary.seenCount + secondary.seenCount,
            mergeReasons = (primary.mergeReasons + secondary.mergeReasons + "Manuell").distinct()
        )

        val remaining = network.devices
            .filterNot { it.id == secondaryId }
            .map { if (it.id == primaryId) combined else it }
            .sortedByDescending { it.lastSeenMs }

        return network.copy(devices = remaining)
    }

    private fun findBestMatch(
        records: List<KnownDeviceRecord>,
        dev: NetworkDevice,
        mdnsNames: List<String>,
        openPorts: List<Int>
    ): Pair<Int, String>? {
        val devMac = if (dev.hasMac) dev.mac.uppercase() else null
        val devHost = cleanHostname(dev.hostname, dev.ip)?.lowercase()
        val devMdnsLower = mdnsNames.map { it.lowercase() }.filter { it.length >= 3 }.toSet()

        // 1. Exact MAC address match
        if (devMac != null) {
            val idx = records.indexOfFirst { it.hasMac && it.mac.equals(devMac, ignoreCase = true) }
            if (idx >= 0) return idx to "MAC"
        }

        // 2. Exact mDNS service name match
        if (devMdnsLower.isNotEmpty()) {
            val idx = records.indexOfFirst { rec ->
                rec.mdnsNames.any { it.lowercase() in devMdnsLower }
            }
            if (idx >= 0) return idx to "mDNS"
        }

        // 3. Exact hostname match (case-insensitive, excluding bare IP)
        if (devHost != null) {
            val idx = records.indexOfFirst { rec ->
                rec.hostnames.any { it.equals(devHost, ignoreCase = true) }
            }
            if (idx >= 0) return idx to "Hostname"
        }

        // 4. Strong Port + OS Fingerprint match (>= 3 identical ports + matching OS or vendor)
        if (openPorts.size >= 3) {
            val portSet = openPorts.toSet()
            val idx = records.indexOfFirst { rec ->
                if (rec.openPortNumbers.size < 3) return@indexOfFirst false
                val overlap = rec.openPortNumbers.count { it in portSet }
                val osMatches = !dev.osFingerprint.isNullOrBlank() &&
                    dev.osFingerprint.equals(rec.osFingerprint, ignoreCase = true)
                val vendorMatches = dev.vendor != "Unbekannt" &&
                    dev.vendor.equals(rec.vendor, ignoreCase = true)
                overlap >= 3 && (osMatches || vendorMatches)
            }
            if (idx >= 0) return idx to "Port-Fingerprint"
        }

        // 5. Fallback: same IP if MAC is unavailable on either side
        val ipIdx = records.indexOfFirst { rec ->
            rec.primaryIp == dev.ip && (!dev.hasMac || !rec.hasMac)
        }
        if (ipIdx >= 0) return ipIdx to "IP"

        return null
    }

    private fun mergeIntoRecord(
        prev: KnownDeviceRecord,
        dev: NetworkDevice,
        mdnsNames: List<String>,
        openPorts: List<Int>,
        alias: String?,
        reason: String,
        nowMs: Long
    ): KnownDeviceRecord {
        val cleanedHost = cleanHostname(dev.hostname, dev.ip)
        val mergedIps = (listOf(dev.ip) + prev.ipHistory).distinct().take(MAX_IP_HISTORY)
        val mergedHosts = (listOfNotNull(cleanedHost) + prev.hostnames).distinct().take(10)
        val mergedMdns = (mdnsNames + prev.mdnsNames).distinct().take(12)
        val mergedPorts = (prev.openPortNumbers + openPorts).distinct().sorted().take(32)
        val reasons = if (prev.primaryIp != dev.ip || reason in listOf("MAC", "mDNS", "Hostname", "Port-Fingerprint")) {
            (prev.mergeReasons + reason).distinct()
        } else {
            prev.mergeReasons
        }

        return prev.copy(
            primaryIp = dev.ip,
            ipHistory = mergedIps,
            mac = if (prev.hasMac) prev.mac else if (dev.hasMac) dev.mac.uppercase() else prev.mac,
            vendor = if (dev.vendor != "Unbekannt") dev.vendor else prev.vendor,
            hostnames = mergedHosts,
            mdnsNames = mergedMdns,
            deviceType = dev.deviceType ?: prev.deviceType,
            osFingerprint = dev.osFingerprint ?: prev.osFingerprint,
            openPortNumbers = mergedPorts,
            customAlias = alias ?: prev.customAlias,
            lastSeenMs = nowMs,
            seenCount = prev.seenCount + 1,
            mergeReasons = reasons
        )
    }

    private fun cleanHostname(raw: String, ip: String): String? {
        val trimmed = raw.trim()
        return trimmed.takeIf { it.isNotBlank() && it != ip && it != "Unbekannt" }
    }
}
