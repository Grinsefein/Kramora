package com.lateinlabs.andora.data.service

import com.lateinlabs.andora.data.model.CommonPort
import com.lateinlabs.andora.data.model.PortScanResult
import com.lateinlabs.andora.data.model.PortStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class PortSpec(val ports: List<Int>, val normalized: String) {
    companion object {
        fun parse(raw: String): Result<PortSpec> {
            val cleaned = raw.replace("\\s+".toRegex(), "")
            if (cleaned.isEmpty()) {
                return Result.failure(IllegalArgumentException("Bitte mindestens einen Port oder Bereich angeben."))
            }
            val result = sortedSetOf<Int>()
            val tokens = cleaned.split(',')
            for (token in tokens) {
                if (token.isEmpty()) {
                    return Result.failure(IllegalArgumentException("Leerer Eintrag — prüfe Kommas."))
                }
                if (token.contains('-')) {
                    val parts = token.split('-')
                    if (parts.size != 2 || parts.any { it.isEmpty() }) {
                        return Result.failure(IllegalArgumentException("Ungültiger Bereich: „$token“."))
                    }
                    val start = parts[0].toIntOrNull()
                    val end = parts[1].toIntOrNull()
                    if (start == null || end == null || start !in 1..65535 || end !in 1..65535) {
                        return Result.failure(IllegalArgumentException("Ports müssen zwischen 1 und 65535 liegen."))
                    }
                    if (start > end) {
                        return Result.failure(IllegalArgumentException("Bereich „$token“ ist umgekehrt (Start > Ende)."))
                    }
                    for (p in start..end) result.add(p)
                } else {
                    val port = token.toIntOrNull()
                        ?: return Result.failure(IllegalArgumentException("Ungültiger Port: „$token“."))
                    if (port !in 1..65535) {
                        return Result.failure(IllegalArgumentException("Port $port liegt außerhalb von 1–65535."))
                    }
                    result.add(port)
                }
            }
            if (result.isEmpty()) {
                return Result.failure(IllegalArgumentException("Keine gültigen Ports gefunden."))
            }
            return Result.success(PortSpec(result.toList(), cleaned))
        }
    }
}

object PortScannerService {

    private val extendedServiceNames = CommonPort.nameMap + mapOf(
        53 to "DNS", 67 to "DHCP", 68 to "DHCP", 69 to "TFTP", 119 to "NNTP",
        123 to "NTP", 137 to "NetBIOS-NS", 138 to "NetBIOS-DGM", 179 to "BGP",
        389 to "LDAP", 514 to "Syslog", 515 to "LPD", 631 to "IPP", 636 to "LDAPS",
        873 to "rsync", 1080 to "SOCKS", 1194 to "OpenVPN", 1400 to "Sonos",
        1723 to "PPTP", 2049 to "NFS", 2082 to "cPanel", 2083 to "cPanel-SSL",
        3000 to "Dev-HTTP", 3689 to "DAAP", 4444 to "Alt-TCP", 5000 to "UPnP",
        5037 to "ADB-Server", 554 to "RTSP", 5555 to "ADB", 5901 to "VNC-1",
        7000 to "AirPlay", 8060 to "Roku", 8061 to "Roku-TLS", 8883 to "MQTT-TLS",
        8888 to "HTTP-Dev", 9200 to "Elasticsearch", 9300 to "Elastic-Cluster"
    )

    fun serviceName(port: Int): String = extendedServiceNames[port] ?: "Port $port"

    /**
     * Two-pass TCP connect scan with throttled progress updates.
     *
     * Pass 1 sweeps quickly with bounded concurrency. Any port that times out
     * (ambiguous / dropped SYN during the burst) is queued and re-probed in a
     * quiet verification pass with a longer timeout and gentle concurrency.
     */
    suspend fun scanPorts(
        ip: String,
        ports: List<Int>,
        timeoutMs: Int = 350,
        maxConcurrency: Int = 44,
        includeClosed: Boolean = false,
        onProgress: (progress: Float, currentPort: Int, verifying: Boolean) -> Unit = { _, _, _ -> },
        onResult: (PortScanResult) -> Unit = {}
    ): List<PortScanResult> = withContext(Dispatchers.IO) {
        val total = ports.size.coerceAtLeast(1)
        val completed = AtomicInteger(0)
        val lastEmitMs = AtomicLong(0L)
        val semaphore = Semaphore(maxConcurrency.coerceIn(1, 64))
        val deferred = ConcurrentLinkedQueue<Int>()
        val results = ConcurrentLinkedQueue<PortScanResult>()

        fun emitThrottled(done: Int, port: Int, verifying: Boolean) {
            val now = System.currentTimeMillis()
            val prev = lastEmitMs.get()
            if (done == total || now - prev >= 80L) {
                if (lastEmitMs.compareAndSet(prev, now) || done == total) {
                    val baseProgress = if (verifying) 0.85f + 0.15f * (done.toFloat() / total)
                    else 0.85f * (done.toFloat() / total)
                    onProgress(baseProgress.coerceIn(0f, 1f), port, verifying)
                }
            }
        }

        // Pass 1: Concurrent burst sweep
        coroutineScope {
            ports.map { port ->
                async {
                    semaphore.withPermit {
                        val status = checkPortStatus(ip, port, timeoutMs)
                        val done = completed.incrementAndGet()
                        emitThrottled(done, port, verifying = false)

                        if (status == PortStatus.FILTERED && ports.size <= 2048) {
                            deferred.add(port)
                        } else {
                            val result = buildResult(ip, port, status)
                            results.add(result)
                            if (includeClosed || result.status != PortStatus.CLOSED) {
                                onResult(result)
                            }
                        }
                    }
                }
            }.awaitAll()
        }

        // Pass 2: Quiet verification for ambiguous/filtered ports
        val toVerify = deferred.toList()
        if (toVerify.isNotEmpty()) {
            val verifySemaphore = Semaphore(4)
            val verifyTotal = toVerify.size
            val verifyDone = AtomicInteger(0)
            val verifyTimeout = (timeoutMs * 3).coerceIn(1000, 2500)

            coroutineScope {
                toVerify.map { port ->
                    async {
                        verifySemaphore.withPermit {
                            val status = checkPortStatus(ip, port, verifyTimeout)
                            val result = buildResult(ip, port, status)
                            results.add(result)
                            if (includeClosed || result.status != PortStatus.CLOSED) {
                                onResult(result)
                            }
                            val vd = verifyDone.incrementAndGet()
                            val pct = 0.85f + 0.15f * (vd.toFloat() / verifyTotal)
                            onProgress(pct.coerceIn(0f, 1f), port, true)
                        }
                    }
                }.awaitAll()
            }
        }

        onProgress(1f, ports.lastOrNull() ?: 0, false)

        val finalList = if (includeClosed) results.toList()
        else results.filter { it.status != PortStatus.CLOSED }
        finalList.sortedBy { it.port }
    }

    private fun buildResult(ip: String, port: Int, status: PortStatus): PortScanResult {
        val banner = if (status == PortStatus.OPEN) grabBanner(ip, port) else null
        return PortScanResult(
            port = port,
            serviceName = serviceName(port),
            status = status,
            banner = banner,
            version = PortScanResult.parseVersion(banner)
        )
    }

    private fun checkPortStatus(ip: String, port: Int, timeoutMs: Int): PortStatus {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
            }
            PortStatus.OPEN
        } catch (_: ConnectException) {
            // Hard RST (ECONNREFUSED) proves the port is closed
            PortStatus.CLOSED
        } catch (_: SocketTimeoutException) {
            PortStatus.FILTERED
        } catch (_: Exception) {
            PortStatus.FILTERED
        }
    }

    fun checkPort(ip: String, port: Int, timeoutMs: Int = 350): PortScanResult =
        buildResult(ip, port, checkPortStatus(ip, port, timeoutMs))

    private fun grabBanner(ip: String, port: Int): String? {
        if (port in setOf(443, 8443, 465, 993, 995, 636, 8883)) return "TLS/SSL"
        return runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), 650)
                socket.soTimeout = 500
                if (port in setOf(80, 8080, 8000, 8008, 3000, 8888)) {
                    val req = "HEAD / HTTP/1.0\r\nHost: $ip\r\n\r\n"
                    socket.getOutputStream().write(req.toByteArray(Charsets.US_ASCII))
                    socket.getOutputStream().flush()
                }
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                val lines = mutableListOf<String>()
                repeat(4) {
                    val line = reader.readLine() ?: return@repeat
                    val cleaned = line.replace(Regex("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]"), "").trim()
                    if (cleaned.isNotEmpty()) lines.add(cleaned)
                    if (cleaned.startsWith("server:", ignoreCase = true)) return@repeat
                }
                lines.joinToString(" · ").take(180).ifBlank { null }
            }
        }.getOrNull()
    }

    fun inferOsFromPorts(openPorts: List<PortScanResult>): String? {
        if (openPorts.isEmpty()) return null
        val portNums = openPorts.map { it.port }.toSet()
        val banners = openPorts.joinToString(" ") { it.banner.orEmpty().lowercase() }

        return when {
            portNums.containsAll(listOf(135, 139, 445)) -> "Windows (SMB aktiv)"
            3389 in portNums -> "Windows (RDP aktiv)"
            62078 in portNums -> "iPhone / iPad (Apple Sync)"
            portNums.containsAll(listOf(3689, 7000)) -> "Apple Gerät (AirPlay)"
            portNums.containsAll(listOf(5900, 548)) -> "macOS (VNC + AFP)"
            22 in portNums && banners.contains("ubuntu") -> "Linux Ubuntu"
            22 in portNums && banners.contains("debian") -> "Linux Debian"
            22 in portNums && banners.contains("openssh") -> "Linux / Unix (OpenSSH)"
            9100 in portNums -> "Drucker (JetDirect)"
            631 in portNums -> "Drucker (IPP)"
            portNums.containsAll(listOf(554, 80)) -> "IP-Kamera / NVR (RTSP)"
            portNums.containsAll(listOf(5000, 2049)) -> "NAS / Storage (NFS)"
            8008 in portNums -> "Chromecast / Smart-TV"
            1400 in portNums -> "Sonos Lautsprecher"
            portNums.containsAll(listOf(22, 53, 80)) -> "Router / Access Point"
            portNums.containsAll(listOf(23, 80)) -> "Router / Embedded (Telnet)"
            1883 in portNums -> "IoT-Gerät (MQTT)"
            8883 in portNums -> "IoT-Gerät (MQTT-TLS)"
            22 in portNums -> "Linux / Unix"
            portNums.containsAll(listOf(80, 443)) && portNums.size <= 3 -> "Embedded Web-Gerät"
            else -> null
        }
    }

    fun isValidIpv4(ip: String): Boolean {
        val parts = ip.trim().split('.')
        if (parts.size != 4) return false
        return parts.all { p ->
            val n = p.toIntOrNull()
            n != null && n in 0..255 && p.all { it.isDigit() }
        }
    }
}
