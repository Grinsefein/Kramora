package com.lateinlabs.andora.data.service

import com.lateinlabs.andora.data.model.DnsRecord
import com.lateinlabs.andora.data.model.PingPacket
import com.lateinlabs.andora.data.model.TracerouteHop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.random.Random

object DiagnosticsService {
    private val safeTargetRegex = Regex("^[a-zA-Z0-9._:\\-]+$")
    private const val DNS_PORT = 53
    private const val TYPE_A = 1
    private const val TYPE_NS = 2
    private const val TYPE_CNAME = 5
    private const val TYPE_MX = 15
    private const val TYPE_TXT = 16
    private const val TYPE_AAAA = 28

    fun isValidTarget(target: String): Boolean =
        target.isNotBlank() && target.length <= 253 && safeTargetRegex.matches(target)

    fun pingHost(target: String, count: Int = 10): Flow<PingPacket> = flow {
        val clean = target.trim()
        if (!isValidTarget(clean)) return@flow
        for (seq in 1..count) {
            emit(runSinglePing(clean, seq))
            if (seq < count) delay(300)
        }
    }.flowOn(Dispatchers.IO)

    private fun runSinglePing(target: String, seq: Int): PingPacket {
        // 1. Try system ping (returns real ICMP TTL & RTT)
        val icmp = runCatching {
            val proc = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "2", target)
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader().use { it.readText() }
            val exit = proc.waitFor()
            if (exit == 0) {
                val timeMs = Regex("""time=([\d.]+)""").find(out)?.groupValues?.get(1)?.toDoubleOrNull()?.toInt() ?: 1
                val ttl = Regex("""ttl=(\d+)""", RegexOption.IGNORE_CASE).find(out)?.groupValues?.get(1)?.toIntOrNull() ?: 64
                PingPacket(sequence = seq, success = true, responseTimeMs = timeMs.coerceAtLeast(1), ttl = ttl)
            } else {
                null
            }
        }.getOrNull()
        if (icmp != null) return icmp

        // 2. TCP connect fallback (works when ICMP is blocked on consumer Wi-Fi / Android)
        for (port in intArrayOf(80, 443, 53)) {
            val t0 = System.nanoTime()
            val connected = runCatching {
                Socket().use { s ->
                    s.connect(InetSocketAddress(target, port), 1000)
                }
                true
            }.getOrDefault(false)
            if (connected) {
                val rtt = ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1)
                return PingPacket(sequence = seq, success = true, responseTimeMs = rtt, ttl = 64)
            }
        }

        // 3. Java isReachable fallback
        val t0 = System.nanoTime()
        val ok = runCatching { InetAddress.getByName(target).isReachable(1200) }.getOrDefault(false)
        val rtt = ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1)
        return PingPacket(sequence = seq, success = ok, responseTimeMs = if (ok) rtt else 0)
    }

    fun traceroute(target: String, maxHops: Int = 20): Flow<TracerouteHop> = flow {
        val clean = target.trim()
        if (!isValidTarget(clean)) return@flow
        val destIp = runCatching { InetAddress.getByName(clean).hostAddress }.getOrNull() ?: clean

        for (ttl in 1..maxHops) {
            val hop = runCatching {
                val t0 = System.nanoTime()
                val proc = ProcessBuilder("/system/bin/ping", "-c", "1", "-t", ttl.toString(), "-W", "2", clean)
                    .redirectErrorStream(true)
                    .start()
                val out = proc.inputStream.bufferedReader().use { it.readText() }
                proc.waitFor()
                val rtt = Regex("""time=([\d.]+)""").find(out)?.groupValues?.get(1)?.toDoubleOrNull()?.toInt()
                    ?: ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1)
                val fromIp = Regex("""From\s+([\d.a-fA-F:]+)""", RegexOption.IGNORE_CASE)
                    .find(out)?.groupValues?.get(1)
                    ?: Regex("""from\s+([\d.a-fA-F:]+):""")
                        .find(out)?.groupValues?.get(1)
                    ?: "*"
                TracerouteHop(hop = ttl, ip = fromIp, rttMs = if (fromIp == "*") 0 else rtt)
            }.getOrDefault(TracerouteHop(hop = ttl, ip = "*", rttMs = 0))

            emit(hop)
            if (hop.ip == destIp || hop.ip == clean) break
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Resolves A/AAAA/PTR via the OS resolver plus MX/NS/TXT/CNAME via a
     * minimal RFC 1035 UDP DNS query against [server] (default 8.8.8.8).
     */
    suspend fun dnsLookup(domain: String, server: String = "8.8.8.8"): List<DnsRecord> =
        withContext(Dispatchers.IO) {
            val clean = domain.trim()
            if (!isValidTarget(clean)) return@withContext emptyList()
            val records = mutableListOf<DnsRecord>()

            runCatching {
                val addresses = InetAddress.getAllByName(clean)
                for (addr in addresses) {
                    when (addr) {
                        is Inet4Address -> records.add(DnsRecord("A", addr.hostAddress.orEmpty(), 300))
                        is Inet6Address -> records.add(DnsRecord("AAAA", addr.hostAddress.orEmpty(), 300))
                    }
                }
                val canonical = addresses.firstOrNull()?.canonicalHostName
                if (!canonical.isNullOrBlank() &&
                    canonical != clean &&
                    canonical != addresses.firstOrNull()?.hostAddress
                ) {
                    records.add(DnsRecord("PTR", canonical, 300))
                }
            }

            // Query additional DNS record types over UDP (RFC 1035)
            val udpTypes = listOf(
                TYPE_MX to "MX",
                TYPE_NS to "NS",
                TYPE_TXT to "TXT",
                TYPE_CNAME to "CNAME"
            )
            for ((qtype, _) in udpTypes) {
                records.addAll(queryDnsUdp(clean, qtype, server))
            }

            val seen = mutableSetOf<String>()
            records.filter { it.value.isNotBlank() && seen.add("${it.recordType}:${it.value}") }
        }

    private fun queryDnsUdp(domain: String, qtype: Int, server: String): List<DnsRecord> = runCatching {
        val query = buildDnsQuery(domain, qtype)
        DatagramSocket().use { socket ->
            socket.soTimeout = 2000
            val dest = InetAddress.getByName(server)
            socket.send(DatagramPacket(query, query.size, dest, DNS_PORT))
            val buf = ByteArray(1500)
            val resp = DatagramPacket(buf, buf.size)
            socket.receive(resp)
            parseDnsResponse(buf.copyOf(resp.length))
        }
    }.getOrDefault(emptyList())

    private fun buildDnsQuery(domain: String, qtype: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val id = Random.nextInt(1, 0xFFFF)
        out.write((id shr 8) and 0xFF)
        out.write(id and 0xFF)
        // Flags: standard query, recursion desired (0x0100)
        out.write(0x01); out.write(0x00)
        // QDCOUNT = 1, ANCOUNT = 0, NSCOUNT = 0, ARCOUNT = 0
        out.write(0x00); out.write(0x01)
        repeat(6) { out.write(0x00) }
        for (label in domain.split('.').filter { it.isNotEmpty() }) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size.coerceAtMost(63))
            out.write(bytes, 0, bytes.size.coerceAtMost(63))
        }
        out.write(0x00)
        out.write((qtype shr 8) and 0xFF); out.write(qtype and 0xFF)
        // QCLASS = IN (1)
        out.write(0x00); out.write(0x01)
        return out.toByteArray()
    }

    private fun parseDnsResponse(data: ByteArray): List<DnsRecord> {
        if (data.size < 12) return emptyList()
        val anCount = u16(data, 6)
        var pos = skipName(data, 12)
        if (pos + 4 > data.size) return emptyList()
        pos += 4 // qtype + qclass

        val out = mutableListOf<DnsRecord>()
        for (i in 0 until anCount) {
            if (pos >= data.size) break
            pos = skipName(data, pos)
            if (pos + 10 > data.size) break
            val rtype = u16(data, pos); pos += 2
            pos += 2 // class
            val ttl = u32(data, pos); pos += 4
            val rdLength = u16(data, pos); pos += 2
            if (pos + rdLength > data.size) break
            val rdataStart = pos

            when (rtype) {
                TYPE_A -> if (rdLength == 4) {
                    val ip = "${data[pos].toInt() and 0xFF}.${data[pos + 1].toInt() and 0xFF}." +
                        "${data[pos + 2].toInt() and 0xFF}.${data[pos + 3].toInt() and 0xFF}"
                    out.add(DnsRecord("A", ip, ttl))
                }
                TYPE_AAAA -> if (rdLength == 16) {
                    val parts = (0 until 8).map { b -> "%x".format(u16(data, pos + b * 2)) }
                    out.add(DnsRecord("AAAA", parts.joinToString(":"), ttl))
                }
                TYPE_CNAME -> readName(data, pos).first.takeIf { it.isNotBlank() }?.let {
                    out.add(DnsRecord("CNAME", it, ttl))
                }
                TYPE_NS -> readName(data, pos).first.takeIf { it.isNotBlank() }?.let {
                    out.add(DnsRecord("NS", it, ttl))
                }
                TYPE_MX -> if (rdLength > 2) {
                    val pref = u16(data, pos)
                    val host = readName(data, pos + 2).first
                    if (host.isNotBlank()) out.add(DnsRecord("MX", "$pref $host", ttl))
                }
                TYPE_TXT -> if (rdLength > 1) {
                    val sb = StringBuilder()
                    var p = pos
                    val end = pos + rdLength
                    while (p < end) {
                        val len = data[p].toInt() and 0xFF
                        p++
                        if (p + len > end) break
                        sb.append(String(data, p, len, Charsets.UTF_8))
                        p += len
                    }
                    if (sb.isNotEmpty()) out.add(DnsRecord("TXT", sb.toString(), ttl))
                }
            }
            pos = rdataStart + rdLength
        }
        return out
    }

    private fun u16(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)

    private fun u32(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 24) or
            ((data[offset + 1].toInt() and 0xFF) shl 16) or
            ((data[offset + 2].toInt() and 0xFF) shl 8) or
            (data[offset + 3].toInt() and 0xFF)

    private fun skipName(data: ByteArray, start: Int): Int {
        var pos = start
        var steps = 0
        while (pos < data.size && steps < 64) {
            val len = data[pos].toInt() and 0xFF
            if (len == 0) return pos + 1
            if ((len and 0xC0) == 0xC0) return pos + 2
            pos += len + 1
            steps++
        }
        return pos
    }

    private fun readName(data: ByteArray, start: Int): Pair<String, Int> {
        val labels = mutableListOf<String>()
        var pos = start
        var jumped = false
        var endPos = start
        var steps = 0
        while (pos < data.size && steps < 64) {
            val len = data[pos].toInt() and 0xFF
            if (len == 0) {
                if (!jumped) endPos = pos + 1
                break
            }
            if ((len and 0xC0) == 0xC0) {
                if (pos + 1 >= data.size) break
                if (!jumped) endPos = pos + 2
                pos = ((len and 0x3F) shl 8) or (data[pos + 1].toInt() and 0xFF)
                jumped = true
                steps++
                continue
            }
            pos++
            if (pos + len > data.size) break
            labels.add(String(data, pos, len, Charsets.US_ASCII))
            pos += len
            if (!jumped) endPos = pos
            steps++
        }
        return labels.joinToString(".") to endPos
    }
}
