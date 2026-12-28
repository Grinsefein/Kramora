package com.lateinlabs.andora.data.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetAddress
import java.util.concurrent.TimeUnit

data class RootStatus(
    val checked: Boolean = false,
    val hasSuBinary: Boolean = false,
    val isRootGranted: Boolean = false,
    val rootManager: String? = null,
    val uidOutput: String? = null,
    val details: String = "Noch nicht geprüft."
)

data class ArpEntry(
    val ip: String,
    val mac: String,
    val iface: String,
    val state: String,
    val vendor: String = "Unbekannt",
    val source: String = "ip neigh"
)

data class RouteEntry(
    val raw: String,
    val isDefault: Boolean,
    val gateway: String?,
    val iface: String?
)

data class SocketEntry(
    val protocol: String,
    val state: String,
    val localAddress: String,
    val remoteAddress: String,
    val process: String? = null
)

/**
 * Strictly read-only, defensive root diagnostics service.
 *
 * Uses optional `su` access solely to inspect kernel network tables restricted
 * on Android 10+ (neighbor/ARP table for MAC/vendor resolution, routing table,
 * active local sockets, and interface details). Never modifies system state or
 * sends offensive traffic.
 */
object RootService {

    private val commonSuPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/magisk/.core/bin/su",
        "/data/adb/ksu/bin/su",
        "/data/adb/ap/bin/su"
    )

    private val macRegex = Regex("""([0-9a-fA-F]{2}[:-]){5}[0-9a-fA-F]{2}""")
    private val ipv4Regex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    private data class CommandResult(
        val exitCode: Int,
        val output: String,
        val timedOut: Boolean = false
    )

    private fun findSuPath(): String? =
        commonSuPaths.firstOrNull { path ->
            runCatching { File(path).exists() }.getOrDefault(false)
        }

    private fun detectManagerHint(): String? = when {
        runCatching { File("/data/adb/ksu").exists() }.getOrDefault(false) -> "KernelSU"
        runCatching { File("/data/adb/ap").exists() }.getOrDefault(false) -> "APatch"
        runCatching { File("/data/adb/magisk").exists() || File("/sbin/.magisk").exists() }.getOrDefault(false) -> "Magisk"
        else -> null
    }

    private fun runCommand(command: List<String>, timeoutSec: Long = 5L): CommandResult = runCatching {
        val process = ProcessBuilder(command)
            .redirectErrorStream(true)
            .start()

        val outputBuilder = StringBuilder()
        val readerThread = Thread {
            runCatching {
                process.inputStream.bufferedReader().use { reader ->
                    val buf = CharArray(1024)
                    var read: Int
                    var total = 0
                    while (reader.read(buf).also { read = it } != -1 && total < 65_536) {
                        val take = minOf(read, 65_536 - total)
                        outputBuilder.append(buf, 0, take)
                        total += take
                    }
                }
            }
        }
        readerThread.start()

        val finished = process.waitFor(timeoutSec, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            readerThread.join(500)
            return CommandResult(-1, outputBuilder.toString().trim(), timedOut = true)
        }
        readerThread.join(500)
        CommandResult(process.exitValue(), outputBuilder.toString().trim(), timedOut = false)
    }.getOrElse { e ->
        CommandResult(-1, e.message.orEmpty())
    }

    private fun runShell(cmd: String, asRoot: Boolean, timeoutSec: Long = 5L): CommandResult {
        val argv = if (asRoot) listOf("su", "-c", cmd) else listOf("sh", "-c", cmd)
        return runCommand(argv, timeoutSec)
    }

    suspend fun checkRootStatus(): RootStatus = withContext(Dispatchers.IO) {
        val suPath = findSuPath()
        val managerHint = detectManagerHint()
        val idResult = runShell("id", asRoot = true, timeoutSec = 6L)

        if (idResult.exitCode == 0 && idResult.output.contains("uid=0")) {
            val manager = managerHint ?: run {
                val ver = runShell("su -v", asRoot = false, timeoutSec = 3L).output
                when {
                    ver.contains("MAGISK", ignoreCase = true) -> "Magisk"
                    ver.contains("KSU", ignoreCase = true) || ver.contains("KernelSU", ignoreCase = true) -> "KernelSU"
                    ver.contains("APatch", ignoreCase = true) -> "APatch"
                    else -> "Root (su)"
                }
            }
            RootStatus(
                checked = true,
                hasSuBinary = true,
                isRootGranted = true,
                rootManager = manager,
                uidOutput = idResult.output.lines().firstOrNull(),
                details = "Root-Zugriff aktiv ($manager). Erweiterte Lese-Diagnose ist verfügbar."
            )
        } else if (idResult.timedOut) {
            RootStatus(
                checked = true,
                hasSuBinary = suPath != null,
                isRootGranted = false,
                rootManager = managerHint,
                details = "Zeitüberschreitung bei Root-Abfrage. Prüfe die Superuser-Freigabe in Magisk/KernelSU."
            )
        } else if (suPath != null) {
            RootStatus(
                checked = true,
                hasSuBinary = true,
                isRootGranted = false,
                rootManager = managerHint,
                details = "su-Binary gefunden ($suPath), aber Zugriff wurde nicht erteilt."
            )
        } else {
            RootStatus(
                checked = true,
                hasSuBinary = false,
                isRootGranted = false,
                rootManager = null,
                details = "Kein Root-Zugriff erkannt. Standard-Diagnose (TCP-Scan, WLAN, DNS, SSDP, mDNS) läuft ohne Root."
            )
        }
    }

    suspend fun readArpTable(
        useRoot: Boolean,
        macVendorService: MacVendorService
    ): List<ArpEntry> = withContext(Dispatchers.IO) {
        macVendorService.ensureLoaded()
        val entries = LinkedHashMap<String, ArpEntry>()

        // 1. Try `ip neigh show` (root first if enabled, then unprivileged)
        val neighResult = if (useRoot) {
            runShell("ip neigh show", asRoot = true).takeIf { it.exitCode == 0 && it.output.isNotBlank() }
                ?: runShell("ip neigh show", asRoot = false)
        } else {
            runShell("ip neigh show", asRoot = false)
        }

        if (neighResult.exitCode == 0 && neighResult.output.isNotBlank()) {
            parseIpNeigh(neighResult.output, if (useRoot) "ip neigh (Root)" else "ip neigh").forEach { entry ->
                val vendor = macVendorService.getVendor(entry.mac)
                entries[entry.ip] = entry.copy(vendor = vendor)
            }
        }

        // 2. Supplement/fallback from `/proc/net/arp`
        if (entries.isEmpty()) {
            val procText = runCatching { File("/proc/net/arp").readText() }.getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: if (useRoot) runShell("cat /proc/net/arp", asRoot = true).takeIf { it.exitCode == 0 }?.output else null
            if (!procText.isNullOrBlank()) {
                parseProcArp(procText).forEach { entry ->
                    val vendor = macVendorService.getVendor(entry.mac)
                    entries.putIfAbsent(entry.ip, entry.copy(vendor = vendor))
                }
            }
        }

        entries.values.sortedBy { NetworkScannerService.ipSortKey(it.ip) }
    }

    private fun parseIpNeigh(output: String, source: String): List<ArpEntry> {
        val result = mutableListOf<ArpEntry>()
        for (rawLine in output.lineSequence()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            val parts = line.split(Regex("\\s+"))
            val ip = parts.firstOrNull() ?: continue
            if (!ipv4Regex.matches(ip)) continue
            val devIdx = parts.indexOf("dev")
            val iface = if (devIdx in 0 until parts.lastIndex) parts[devIdx + 1] else "—"
            val lladdrIdx = parts.indexOf("lladdr")
            val macRaw = if (lladdrIdx in 0 until parts.lastIndex) parts[lladdrIdx + 1] else ""
            if (!macRegex.matches(macRaw)) continue
            val mac = macRaw.uppercase().replace('-', ':')
            if (mac == "00:00:00:00:00:00") continue
            val state = parts.lastOrNull()?.uppercase().orEmpty().ifBlank { "UNKNOWN" }
            result.add(
                ArpEntry(
                    ip = ip,
                    mac = mac,
                    iface = iface,
                    state = state,
                    source = source
                )
            )
        }
        return result
    }

    private fun parseProcArp(output: String): List<ArpEntry> {
        val result = mutableListOf<ArpEntry>()
        for (rawLine in output.lineSequence().drop(1)) {
            val parts = rawLine.trim().split(Regex("\\s+"))
            if (parts.size < 6) continue
            val ip = parts[0]
            if (!ipv4Regex.matches(ip)) continue
            val flags = parts[2]
            val mac = parts[3].uppercase().replace('-', ':')
            if (!macRegex.matches(mac) || mac == "00:00:00:00:00:00") continue
            val iface = parts[5]
            val state = if (flags == "0x2") "COMPLETE" else "INCOMPLETE"
            result.add(
                ArpEntry(
                    ip = ip,
                    mac = mac,
                    iface = iface,
                    state = state,
                    source = "/proc/net/arp"
                )
            )
        }
        return result
    }

    suspend fun readRoutingTable(useRoot: Boolean): List<RouteEntry> = withContext(Dispatchers.IO) {
        val res = if (useRoot) {
            runShell("ip route show table main", asRoot = true).takeIf { it.exitCode == 0 && it.output.isNotBlank() }
                ?: runShell("ip route show", asRoot = false)
        } else {
            runShell("ip route show", asRoot = false)
        }
        if (res.exitCode != 0 || res.output.isBlank()) return@withContext emptyList()

        res.output.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { line ->
                val parts = line.split(Regex("\\s+"))
                val viaIdx = parts.indexOf("via")
                val devIdx = parts.indexOf("dev")
                RouteEntry(
                    raw = line,
                    isDefault = line.startsWith("default "),
                    gateway = if (viaIdx in 0 until parts.lastIndex) parts[viaIdx + 1] else null,
                    iface = if (devIdx in 0 until parts.lastIndex) parts[devIdx + 1] else null
                )
            }
            .toList()
    }

    suspend fun readActiveSockets(useRoot: Boolean): List<SocketEntry> = withContext(Dispatchers.IO) {
        val ssRes = if (useRoot) {
            runShell("ss -tunap", asRoot = true).takeIf { it.exitCode == 0 && it.output.isNotBlank() }
                ?: runShell("ss -tuna", asRoot = false)
        } else {
            runShell("ss -tuna", asRoot = false)
        }
        if (ssRes.exitCode == 0 && ssRes.output.isNotBlank() && ssRes.output.contains("Local Address", ignoreCase = true)) {
            val parsed = parseSsOutput(ssRes.output)
            if (parsed.isNotEmpty()) return@withContext parsed
        }

        // Fallback: parse /proc/net/tcp and /proc/net/udp directly
        val fallback = mutableListOf<SocketEntry>()
        listOf("tcp" to "/proc/net/tcp", "udp" to "/proc/net/udp").forEach { (proto, path) ->
            val raw = runCatching { File(path).readText() }.getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: if (useRoot) runShell("cat $path", asRoot = true).takeIf { it.exitCode == 0 }?.output else null
            if (!raw.isNullOrBlank()) {
                fallback += parseProcSockets(proto.uppercase(), raw)
            }
        }
        fallback.take(120)
    }

    private fun parseSsOutput(output: String): List<SocketEntry> {
        val list = mutableListOf<SocketEntry>()
        for (line in output.lineSequence().drop(1)) {
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size < 6) continue
            val proto = parts[0].uppercase()
            val state = parts[1].uppercase()
            val local = parts[4]
            val remote = parts[5]
            val proc = if (parts.size > 6) parts.subList(6, parts.size).joinToString(" ") else null
            list.add(SocketEntry(proto, state, local, remote, proc))
        }
        return list.take(150)
    }

    private fun parseProcSockets(proto: String, output: String): List<SocketEntry> {
        val tcpStates = mapOf(
            "01" to "ESTABLISHED",
            "02" to "SYN_SENT",
            "03" to "SYN_RECV",
            "04" to "FIN_WAIT1",
            "05" to "FIN_WAIT2",
            "06" to "TIME_WAIT",
            "07" to "CLOSE",
            "08" to "CLOSE_WAIT",
            "09" to "LAST_ACK",
            "0A" to "LISTEN",
            "0B" to "CLOSING"
        )
        return output.lineSequence().drop(1).mapNotNull { line ->
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size < 4) return@mapNotNull null
            val local = decodeProcEndpoint(parts[1]) ?: return@mapNotNull null
            val remote = decodeProcEndpoint(parts[2]) ?: return@mapNotNull null
            val state = if (proto == "TCP") tcpStates[parts[3].uppercase()] ?: parts[3] else "STATELESS"
            SocketEntry(proto, state, local, remote, null)
        }.toList()
    }

    private fun decodeProcEndpoint(hex: String): String? {
        val colon = hex.indexOf(':')
        if (colon <= 0) return null
        val ipHex = hex.substring(0, colon)
        val portHex = hex.substring(colon + 1)
        val port = portHex.toIntOrNull(16) ?: return null
        if (ipHex.length != 8) return "$ipHex:$port"
        val bytes = ByteArray(4) { i ->
            ipHex.substring((3 - i) * 2, (3 - i) * 2 + 2).toInt(16).toByte()
        }
        val addr = runCatching { InetAddress.getByAddress(bytes).hostAddress }.getOrNull() ?: return null
        return "$addr:$port"
    }

    suspend fun readInterfaceDump(useRoot: Boolean): String = withContext(Dispatchers.IO) {
        val res = if (useRoot) {
            runShell("ip addr show", asRoot = true).takeIf { it.exitCode == 0 && it.output.isNotBlank() }
                ?: runShell("ip addr show", asRoot = false)
        } else {
            runShell("ip addr show", asRoot = false)
        }
        if (res.exitCode == 0 && res.output.isNotBlank()) {
            res.output
        } else {
            "Keine Interface-Ausgabe verfügbar (${res.output.ifBlank { "eingeschränkt" }})."
        }
    }
}
