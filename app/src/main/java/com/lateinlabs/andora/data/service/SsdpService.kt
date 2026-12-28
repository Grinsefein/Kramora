package com.lateinlabs.andora.data.service

import com.lateinlabs.andora.data.model.SsdpDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL

object SsdpService {
    private const val SSDP_ADDR = "239.255.255.250"
    private const val SSDP_PORT = 1900

    suspend fun discover(
        timeoutMs: Int = 3500,
        st: String = "ssdp:all"
    ): List<SsdpDevice> = withContext(Dispatchers.IO) {
        val byIp = linkedMapOf<String, Accum>()
        val request = buildString {
            append("M-SEARCH * HTTP/1.1\r\n")
            append("HOST: $SSDP_ADDR:$SSDP_PORT\r\n")
            append("MAN: \"ssdp:discover\"\r\n")
            append("MX: 2\r\n")
            append("ST: $st\r\n\r\n")
        }.toByteArray(Charsets.US_ASCII)

        runCatching {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.soTimeout = 450
                val target = InetAddress.getByName(SSDP_ADDR)
                val packet = DatagramPacket(request, request.size, target, SSDP_PORT)
                socket.send(packet)
                Thread.sleep(100)
                socket.send(packet)

                val deadline = System.currentTimeMillis() + timeoutMs
                val buffer = ByteArray(4096)
                while (System.currentTimeMillis() < deadline) {
                    try {
                        val recv = DatagramPacket(buffer, buffer.size)
                        socket.receive(recv)
                        val body = String(recv.data, 0, recv.length, Charsets.UTF_8)
                        val ip = recv.address.hostAddress ?: continue
                        val parsed = parseResponse(body, ip) ?: continue
                        val acc = byIp.getOrPut(ip) { Accum(ip) }
                        acc.add(parsed)
                    } catch (_: SocketTimeoutException) {
                        // continue until deadline
                    }
                }
            }
        }

        byIp.values.map { acc ->
            val base = acc.toDevice()
            enrichDescription(base)
        }
    }

    private fun parseResponse(raw: String, ip: String): SsdpDevice? {
        if (!raw.startsWith("HTTP/1.1") && !raw.startsWith("NOTIFY")) return null
        val headers = mutableMapOf<String, String>()
        for (line in raw.split("\r\n", "\n")) {
            val idx = line.indexOf(':')
            if (idx > 0) {
                headers[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
            }
        }
        return SsdpDevice(
            ip = ip,
            st = headers["st"] ?: headers["nt"] ?: "upnp:rootdevice",
            usn = headers["usn"] ?: ip,
            server = headers["server"],
            location = headers["location"]
        )
    }

    private fun enrichDescription(device: SsdpDevice): SsdpDevice {
        val loc = device.location ?: return device
        return runCatching {
            val url = URL(loc)
            if (url.protocol !in setOf("http", "https")) return device
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 2000
                readTimeout = 2000
                requestMethod = "GET"
            }
            val xml = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            device.copy(
                friendlyName = xmlTag(xml, "friendlyName"),
                manufacturer = xmlTag(xml, "manufacturer"),
                modelName = xmlTag(xml, "modelName"),
                modelNumber = xmlTag(xml, "modelNumber")
            )
        }.getOrDefault(device)
    }

    private fun xmlTag(xml: String, tag: String): String? {
        val match = Regex("<$tag[^>]*>(.*?)</$tag>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(xml)
        return match?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
    }

    private class Accum(val ip: String) {
        val sts = linkedSetOf<String>()
        var server: String? = null
        var location: String? = null
        var usn: String? = null

        fun add(d: SsdpDevice) {
            sts.add(d.st)
            if (server == null) server = d.server
            if (location == null) location = d.location
            if (usn == null) usn = d.usn
        }

        fun toDevice(): SsdpDevice {
            val preferred = sts.firstOrNull {
                val l = it.lowercase()
                l.contains("mediarenderer") || l.contains("mediaserver") || l.contains("internetgateway")
            } ?: sts.first()
            return SsdpDevice(
                ip = ip,
                st = preferred,
                usn = usn ?: ip,
                sts = sts.toList(),
                server = server,
                location = location
            )
        }
    }
}
