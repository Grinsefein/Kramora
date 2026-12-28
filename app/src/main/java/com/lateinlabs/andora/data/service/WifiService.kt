package com.lateinlabs.andora.data.service

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.lateinlabs.andora.data.model.WifiApInfo
import com.lateinlabs.andora.data.model.WifiChannelOccupancy
import com.lateinlabs.andora.data.model.WifiDetails
import java.net.Inet4Address
import java.net.NetworkInterface

class WifiService(private val context: Context) {

    private val wifiManager: WifiManager?
        get() = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private val connectivityManager: ConnectivityManager?
        get() = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    fun isWifiEnabled(): Boolean = runCatching { wifiManager?.isWifiEnabled ?: false }.getOrDefault(false)

    fun isLocationEnabled(): Boolean = runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        lm?.isLocationEnabled ?: false
    }.getOrDefault(false)

    fun hasLocationOrNearbyPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val nearby = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            false
        }
        return fine || nearby
    }

    fun getCurrentRssi(): Int? {
        val info = getActiveWifiInfo() ?: return null
        val rssi = info.rssi
        return if (rssi in -126..-1) rssi else null
    }

    @Suppress("DEPRECATION")
    private fun getActiveWifiInfo(): WifiInfo? {
        val cm = connectivityManager
        if (cm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val net = cm.activeNetwork
            val caps = net?.let { cm.getNetworkCapabilities(it) }
            val transportInfo = caps?.transportInfo
            if (transportInfo is WifiInfo) return transportInfo
        }
        return runCatching { wifiManager?.connectionInfo }.getOrNull()
    }

    @Suppress("DEPRECATION")
    fun getWifiDetails(customInterface: String = ""): WifiDetails? {
        val cm = connectivityManager ?: return null
        val activeNetwork = cm.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }
        val hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val wifiInfo = if (hasWifi) getActiveWifiInfo() else null

        val localIp = resolveLocalIpv4(customInterface, linkProps?.linkAddresses?.mapNotNull { it.address })
        val gatewayIp = linkProps?.routes
            ?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway?.hostAddress
            ?: inferGateway(localIp)
        val dnsServers = linkProps?.dnsServers?.filterIsInstance<Inet4Address>()?.mapNotNull { it.hostAddress }.orEmpty()
        val prefixLen = linkProps?.linkAddresses
            ?.firstOrNull { it.address is Inet4Address }
            ?.prefixLength ?: 24
        val subnetMask = prefixLengthToMask(prefixLen)
        val ifaceName = customInterface.ifBlank { linkProps?.interfaceName ?: "wlan0" }

        if (wifiInfo == null && localIp.isBlank()) return null

        val rawSsid = wifiInfo?.ssid?.trim('"').orEmpty()
        val ssid = when {
            rawSsid.isBlank() || rawSsid == "<unknown ssid>" -> {
                if (hasWifi) "Verbundenes WLAN" else "Netzwerk ($ifaceName)"
            }
            else -> rawSsid
        }
        val bssid = wifiInfo?.bssid?.takeIf { it != "02:00:00:00:00:00" } ?: "—"
        val rssi = wifiInfo?.rssi?.takeIf { it in -126..-1 } ?: -65
        val freqMhz = wifiInfo?.frequency ?: 2412
        val freqGhz = Math.round(freqMhz / 100.0) / 10.0
        val channel = frequencyToChannel(freqMhz)
        val security = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && wifiInfo != null) {
            securityTypeLabel(wifiInfo.currentSecurityType)
        } else {
            if (hasWifi) "WPA2/WPA3" else "LAN"
        }
        val linkSpeed = wifiInfo?.linkSpeed ?: 0
        val dhcpServerIp = runCatching {
            val lpDhcp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                linkProps?.dhcpServerAddress?.hostAddress
            } else {
                null
            }
            lpDhcp?.takeIf { it.isNotBlank() && it != "0.0.0.0" } ?: run {
                val raw = wifiManager?.dhcpInfo?.serverAddress ?: 0
                if (raw == 0) "" else "${raw and 0xFF}.${(raw shr 8) and 0xFF}.${(raw shr 16) and 0xFF}.${(raw shr 24) and 0xFF}"
            }
        }.getOrDefault("")

        return WifiDetails(
            ssid = ssid,
            bssid = bssid,
            rssi = rssi,
            frequencyGhz = freqGhz,
            channel = channel,
            securityType = security,
            localIp = localIp,
            gatewayIp = gatewayIp,
            subnetMask = subnetMask,
            dns1 = dnsServers.getOrElse(0) { "—" },
            dns2 = dnsServers.getOrElse(1) { "—" },
            linkSpeedMbps = linkSpeed,
            interfaceName = ifaceName,
            dhcpServerIp = dhcpServerIp
        )
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun getChannelOccupancy(): List<WifiChannelOccupancy> {
        val wm = wifiManager ?: return emptyList()
        if (!hasLocationOrNearbyPermission()) return emptyList()
        return runCatching {
            val results = wm.scanResults.orEmpty()
            val aps = results.mapNotNull { sr ->
                val bssid = sr.BSSID ?: return@mapNotNull null
                val ssid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    sr.wifiSsid?.toString()?.trim('"').orEmpty()
                } else {
                    sr.SSID.orEmpty()
                }
                WifiApInfo(
                    ssid = ssid,
                    bssid = bssid,
                    frequencyMhz = sr.frequency,
                    channel = frequencyToChannel(sr.frequency),
                    level = sr.level
                )
            }
            aps.groupBy { it.channel }
                .map { (ch, list) ->
                    val avgFreq = Math.round((list.map { it.frequencyMhz }.average()) / 100.0) / 10.0
                    WifiChannelOccupancy(
                        channel = ch,
                        frequencyGhz = avgFreq,
                        deviceCount = list.size,
                        avgRssi = list.map { it.level }.average().toInt(),
                        aps = list.sortedByDescending { it.level }
                    )
                }
                .sortedWith(compareBy({ it.frequencyGhz >= 4.9 }, { it.channel }))
        }.getOrDefault(emptyList())
    }

    fun listNetworkInterfaces(): List<Pair<String, String>> = runCatching {
        NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            .mapNotNull { ni ->
                val ip = ni.inetAddresses.toList()
                    .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
                    ?.hostAddress
                if (ip != null) ni.name to ip else null
            }
            .sortedBy { it.first }
    }.getOrDefault(emptyList())

    private fun resolveLocalIpv4(
        preferredIface: String,
        linkAddresses: List<java.net.InetAddress>?
    ): String {
        if (preferredIface.isNotBlank()) {
            listNetworkInterfaces().firstOrNull { it.first == preferredIface }?.let { return it.second }
        }
        linkAddresses?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }?.hostAddress?.let { return it }
        return listNetworkInterfaces().firstOrNull { it.first.startsWith("wlan") }?.second
            ?: listNetworkInterfaces().firstOrNull()?.second
            ?: ""
    }

    private fun inferGateway(localIp: String): String {
        val parts = localIp.split('.')
        if (parts.size != 4) return "—"
        return "${parts[0]}.${parts[1]}.${parts[2]}.1"
    }

    private fun prefixLengthToMask(prefix: Int): String {
        val mask = if (prefix <= 0) 0 else (-1 shl (32 - prefix))
        return listOf(
            (mask ushr 24) and 0xFF,
            (mask ushr 16) and 0xFF,
            (mask ushr 8) and 0xFF,
            mask and 0xFF
        ).joinToString(".")
    }

    private fun frequencyToChannel(freqMhz: Int): Int = when {
        freqMhz == 2484 -> 14
        freqMhz in 2412..2472 -> (freqMhz - 2407) / 5
        freqMhz in 5170..5825 -> (freqMhz - 5000) / 5
        freqMhz in 5955..7115 -> (freqMhz - 5950) / 5
        else -> 0
    }

    private fun securityTypeLabel(type: Int): String = when (type) {
        WifiInfo.SECURITY_TYPE_OPEN -> "Offen"
        WifiInfo.SECURITY_TYPE_WEP -> "WEP (unsicher)"
        WifiInfo.SECURITY_TYPE_PSK -> "WPA2-PSK"
        WifiInfo.SECURITY_TYPE_EAP -> "WPA2-Enterprise"
        WifiInfo.SECURITY_TYPE_SAE -> "WPA3-SAE"
        WifiInfo.SECURITY_TYPE_OWE -> "Enhanced Open"
        else -> "WPA2/WPA3"
    }
}
