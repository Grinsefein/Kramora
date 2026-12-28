package com.lateinlabs.andora.data.service

import com.lateinlabs.andora.data.model.DeviceStatus
import com.lateinlabs.andora.data.model.NetworkDevice
import com.lateinlabs.andora.data.model.ScanSpeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class NetworkScannerService(
    private val macVendorService: MacVendorService
) {
    private val sweepPorts = listOf(80, 443, 22, 445, 8080, 53, 8008, 62078, 9100, 1900)

    suspend fun scanSubnet(
        subnetPrefix: String,
        selfIp: String,
        gatewayIp: String,
        speed: ScanSpeed,
        resolveHostnames: Boolean,
        onProgress: (progress: Float, label: String) -> Unit,
        onDeviceFound: (NetworkDevice) -> Unit
    ): List<NetworkDevice> = withContext(Dispatchers.IO) {
        macVendorService.ensureLoaded()
        val (timeoutMs, concurrency, portsToProbe) = when (speed) {
            ScanSpeed.FAST -> Triple(130, 56, listOf(80, 443, 22, 445, 53))
            ScanSpeed.AUTO -> Triple(200, 40, listOf(80, 443, 22, 445, 8080, 53, 62078))
            ScanSpeed.EXACT -> Triple(320, 28, sweepPorts)
        }

        val completed = AtomicInteger(0)
        val lastEmitMs = AtomicLong(0L)
        val semaphore = Semaphore(concurrency)
        val discovered = ConcurrentHashMap<String, NetworkDevice>()

        fun emitProgress(done: Int, ip: String) {
            val now = System.currentTimeMillis()
            val prev = lastEmitMs.get()
            if (done == 254 || now - prev >= 80L) {
                if (lastEmitMs.compareAndSet(prev, now) || done == 254) {
                    onProgress(done / 254f, "TCP-Scan · $ip")
                }
            }
        }

        // Emit self immediately
        if (selfIp.isNotBlank() && PortScannerService.isValidIpv4(selfIp)) {
            val host = if (resolveHostnames) {
                runCatching { InetAddress.getByName(selfIp).hostName }.getOrDefault("")
            } else ""
            val selfDev = NetworkDevice(
                ip = selfIp,
                hostname = host.takeIf { it != selfIp } ?: "Dieses Gerät",
                status = DeviceStatus.ONLINE,
                responseTimeMs = 1,
                deviceType = "Smartphone",
                discoveredBy = "Lokal"
            )
            discovered[selfIp] = selfDev
            onDeviceFound(selfDev)
        }

        // Order scan so gateway is probed first
        val gatewayOctet = gatewayIp.substringAfterLast('.').toIntOrNull()
        val octets = (1..254).sortedBy { if (it == gatewayOctet) 0 else it }

        coroutineScope {
            octets.map { lastOctet ->
                val ip = "$subnetPrefix.$lastOctet"
                async {
                    semaphore.withPermit {
                        if (ip == selfIp) {
                            val done = completed.incrementAndGet()
                            emitProgress(done, ip)
                            return@withPermit
                        }
                        val t0 = System.nanoTime()
                        val alive = isHostReachable(ip, timeoutMs, portsToProbe) || ip == gatewayIp
                        val done = completed.incrementAndGet()
                        emitProgress(done, ip)

                        if (alive) {
                            val rtt = ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1)
                            val hostname = if (resolveHostnames) {
                                runCatching {
                                    val name = InetAddress.getByName(ip).canonicalHostName
                                    if (name == ip) "" else name
                                }.getOrDefault("")
                            } else ""
                            val inferredType = when {
                                ip == gatewayIp -> "Router / Access Point"
                                hostname.isNotBlank() -> MacVendorService.inferDeviceType("", hostname)
                                else -> "Netzwerkgerät"
                            }
                            val dev = NetworkDevice(
                                ip = ip,
                                hostname = hostname,
                                status = DeviceStatus.ONLINE,
                                responseTimeMs = rtt,
                                deviceType = inferredType,
                                discoveredBy = if (ip == gatewayIp) "Gateway" else "TCP"
                            )
                            discovered[ip] = dev
                            onDeviceFound(dev)
                        }
                    }
                }
            }.awaitAll()
        }

        discovered.values.sortedBy { ipSortKey(it.ip) }
    }

    private fun isHostReachable(ip: String, timeoutMs: Int, ports: List<Int>): Boolean {
        val reachableIcmp = runCatching {
            InetAddress.getByName(ip).isReachable(timeoutMs)
        }.getOrDefault(false)
        if (reachableIcmp) return true

        val probeTimeout = timeoutMs / 2 + 55
        for (port in ports) {
            val connected = runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(ip, port), probeTimeout)
                    true
                }
            }.getOrDefault(false)
            if (connected) return true
        }
        return false
    }

    companion object {
        fun subnetPrefixOf(ip: String): String {
            val parts = ip.trim().split('.')
            return if (parts.size == 4) "${parts[0]}.${parts[1]}.${parts[2]}" else "192.168.1"
        }

        fun ipSortKey(ip: String): Long {
            val parts = ip.split('.').mapNotNull { it.toLongOrNull() }
            if (parts.size != 4) return Long.MAX_VALUE
            return (parts[0] shl 24) + (parts[1] shl 16) + (parts[2] shl 8) + parts[3]
        }
    }
}
