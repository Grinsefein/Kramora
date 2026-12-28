package com.lateinlabs.andora.data.service

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.InetAddress

class MacVendorService(private val context: Context) {
    private val seed = mapOf(
        "B8:27:EB" to "Raspberry Pi Foundation",
        "E4:5F:01" to "Raspberry Pi Trading Ltd",
        "28:CD:C1" to "Raspberry Pi Trading Ltd",
        "D8:3A:DD" to "Raspberry Pi Ltd",
        "00:04:0E" to "AVM GmbH (Fritz!Box)",
        "00:1C:4A" to "AVM GmbH (Fritz!Box)",
        "34:31:C4" to "AVM GmbH (Fritz!Box)",
        "70:4F:57" to "AVM GmbH (Fritz!Box)",
        "9C:C7:A6" to "AVM GmbH (Fritz!Box)",
        "C8:0E:14" to "AVM GmbH (Fritz!Box)",
        "50:B7:C3" to "Samsung Electronics",
        "84:25:DB" to "Samsung Electronics",
        "A0:0B:BA" to "Samsung Electronics",
        "00:00:0C" to "Cisco Systems",
        "00:1B:2B" to "Cisco Systems",
        "B0:48:7A" to "TP-Link Technologies",
        "C0:25:E9" to "TP-Link Technologies",
        "00:14:6C" to "NETGEAR, Inc.",
        "A0:04:60" to "NETGEAR, Inc.",
        "24:0A:C4" to "Espressif Inc (Smart Device)",
        "84:F3:EB" to "Espressif Inc (Smart Device)",
        "A4:CF:12" to "Espressif Inc (Smart Device)",
        "FC:65:DE" to "Amazon Technologies",
        "3C:5C:C4" to "Google, LLC",
        "54:60:09" to "Google, LLC",
        "A4:77:33" to "Google, LLC",
        "00:1B:21" to "Intel Corporation",
        "34:02:86" to "Intel Corporation",
        "00:17:88" to "Philips Lighting (Hue)",
        "70:B3:D5" to "Tuya Smart IoT"
    )

    @Volatile
    private var ouiMap: Map<String, String> = seed

    @Volatile
    private var loaded = false

    private val mutex = Mutex()

    val prefixCount: Int get() = ouiMap.size

    suspend fun ensureLoaded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            withContext(Dispatchers.IO) {
                try {
                    val raw = context.assets.open("data/oui.json").bufferedReader().use { it.readText() }
                    val root = Json.parseToJsonElement(raw).jsonObject
                    val vendors = root["v"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()
                    val mapped = root["m"]?.jsonObject
                    if (vendors.isNotEmpty() && mapped != null) {
                        val merged = HashMap<String, String>(seed.size + mapped.size)
                        merged.putAll(seed)
                        for ((prefix, idxEl) in mapped) {
                            val idx = idxEl.jsonPrimitive.int
                            if (idx in vendors.indices) {
                                merged[prefix.uppercase()] = vendors[idx]
                            }
                        }
                        ouiMap = merged
                    }
                } catch (_: Exception) {
                    ouiMap = seed
                }
                loaded = true
            }
        }
    }

    suspend fun getVendor(mac: String): String {
        if (mac.isBlank() || mac == "00:00:00:00:00:00") return "Unbekannt"
        ensureLoaded()
        val prefix = prefixOf(mac) ?: return "Unbekannt"
        return ouiMap[prefix] ?: "Unbekannt"
    }

    fun lookupLocal(mac: String): String? {
        val prefix = prefixOf(mac) ?: return null
        return ouiMap[prefix]
    }

    private fun prefixOf(mac: String): String? {
        val parts = mac.trim().uppercase()
            .replace('-', ':')
            .replace('.', ':')
            .split(':')
            .filter { it.isNotEmpty() }
        if (parts.size < 3) return null
        return "${parts[0]}:${parts[1]}:${parts[2]}"
    }

    companion object {
        fun inferDeviceType(vendor: String, hostname: String): String {
            val v = vendor.lowercase()
            val h = hostname.lowercase()
            return when {
                v.contains("avm") || h.contains("fritz") || h.contains("router") ||
                    v.contains("cisco") || v.contains("netgear") || v.contains("tp-link") ||
                    v.contains("synology") || v.contains("ubiquiti") || v.contains("mikrotik") ->
                    "Router / Access Point"
                v.contains("apple") -> when {
                    h.contains("iphone") -> "Smartphone"
                    h.contains("ipad") -> "Tablet"
                    h.contains("macbook") || h.contains("mac") -> "Computer"
                    else -> "Apple Gerät"
                }
                v.contains("raspberry") -> "Raspberry Pi"
                v.contains("amazon") || h.contains("echo") || h.contains("firetv") -> "Smart Home / Streamer"
                v.contains("google") || h.contains("chromecast") -> "Smart Display / Streamer"
                v.contains("espressif") || v.contains("tuya") || v.contains("philips") || v.contains("esp") ->
                    "IoT Smart Home"
                v.contains("sonos") -> "Smart Audio"
                v.contains("samsung") || v.contains("lg") || v.contains("sony") ||
                    v.contains("xiaomi") || v.contains("huawei") -> "Smart TV / Mobile"
                v.contains("intel") || v.contains("dell") || v.contains("lenovo") ||
                    v.contains("asus") || v.contains("acer") -> "PC / Laptop"
                v.contains("canon") || v.contains("epson") || v.contains("brother") ||
                    (v.contains("hp") && h.contains("print")) -> "Drucker"
                else -> "Netzwerkgerät"
            }
        }

        fun eui64ToMac(ipv6: String): String? = runCatching {
            val clean = ipv6.substringBefore('%')
            val bytes = InetAddress.getByName(clean).address
            if (bytes.size != 16) return null
            if ((bytes[11].toInt() and 0xFF) != 0xFF || (bytes[12].toInt() and 0xFF) != 0xFE) {
                return null
            }
            val mac = intArrayOf(
                (bytes[8].toInt() and 0xFF) xor 0x02,
                bytes[9].toInt() and 0xFF,
                bytes[10].toInt() and 0xFF,
                bytes[13].toInt() and 0xFF,
                bytes[14].toInt() and 0xFF,
                bytes[15].toInt() and 0xFF
            )
            mac.joinToString(":") { "%02X".format(it) }
        }.getOrNull()
    }
}
