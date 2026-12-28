package com.lateinlabs.andora.data.service

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.lateinlabs.andora.data.model.NetworkDevice
import com.lateinlabs.andora.data.model.ToolLogEntry
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

object ExportService {
    private val json = Json { prettyPrint = true }

    fun exportDevicesCsv(context: Context, devices: List<NetworkDevice>): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "andora_scan_${System.currentTimeMillis()}.csv")
        val sb = StringBuilder()
        sb.appendLine("IP,MAC,Hostname,Vendor,Type,Status,RTT_ms,OpenPorts,DiscoveredBy")
        for (d in devices) {
            val ports = d.openPorts.joinToString(";") { "${it.port}/${it.serviceName}" }
            sb.appendLine(
                listOf(
                    d.ip,
                    d.mac,
                    d.hostname.replace(',', ' '),
                    d.vendor.replace(',', ' '),
                    d.deviceType.orEmpty().replace(',', ' '),
                    d.status.name,
                    d.responseTimeMs.toString(),
                    ports,
                    d.discoveredBy
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString())
        return file
    }

    fun exportDevicesJson(context: Context, devices: List<NetworkDevice>): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "andora_scan_${System.currentTimeMillis()}.json")
        file.writeText(json.encodeToString(devices))
        return file
    }

    fun exportLogsJson(context: Context, logs: List<ToolLogEntry>): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "andora_logs_${System.currentTimeMillis()}.json")
        file.writeText(json.encodeToString(logs))
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Export teilen").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
