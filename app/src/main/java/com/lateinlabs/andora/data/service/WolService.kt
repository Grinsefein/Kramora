package com.lateinlabs.andora.data.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

object WolService {
    fun isValidMac(mac: String): Boolean {
        val hex = mac.replace(Regex("[:\\-.]"), "")
        return hex.length == 12 && hex.all { it.digitToIntOrNull(16) != null }
    }

    suspend fun sendMagicPacket(
        macAddress: String,
        broadcastIp: String = "255.255.255.255",
        port: Int = 9
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanHex = macAddress.replace(Regex("[:\\-.]"), "")
            require(cleanHex.length == 12) { "Ungültige MAC-Adresse" }
            val macBytes = ByteArray(6) { i ->
                cleanHex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
            val packetBytes = ByteArray(6 + 16 * 6)
            for (i in 0 until 6) packetBytes[i] = 0xFF.toByte()
            for (rep in 0 until 16) {
                System.arraycopy(macBytes, 0, packetBytes, 6 + rep * 6, 6)
            }
            val address = InetAddress.getByName(broadcastIp.ifBlank { "255.255.255.255" })
            val targetPort = port.coerceIn(1, 65535)
            DatagramSocket().use { socket ->
                socket.broadcast = true
                val packet = DatagramPacket(packetBytes, packetBytes.size, address, targetPort)
                repeat(3) { socket.send(packet) }
            }
        }
    }
}
