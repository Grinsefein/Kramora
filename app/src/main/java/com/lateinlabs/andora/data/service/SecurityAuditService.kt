package com.lateinlabs.andora.data.service

import com.lateinlabs.andora.data.model.DeviceVulnReport
import com.lateinlabs.andora.data.model.PortScanResult
import com.lateinlabs.andora.data.model.VulnCategory
import com.lateinlabs.andora.data.model.VulnSeverity
import com.lateinlabs.andora.data.model.VulnerabilityResult

object SecurityAuditService {
    fun auditDevice(
        ip: String,
        deviceLabel: String,
        openPorts: List<PortScanResult>
    ): DeviceVulnReport {
        val vulns = mutableListOf<VulnerabilityResult>()
        val portNums = openPorts.map { it.port }.toSet()

        if (23 in portNums) {
            vulns.add(
                VulnerabilityResult(
                    id = "TELNET_OPEN",
                    title = "Telnet offen (Port 23)",
                    description = "Telnet überträgt alle Daten im Klartext, inkl. Passwörter.",
                    severity = VulnSeverity.CRITICAL,
                    category = VulnCategory.INSECURE_PROTOCOL,
                    relatedPort = 23,
                    serviceName = "Telnet",
                    recommendation = "Telnet deaktivieren, SSH (Port 22) verwenden.",
                    confirmed = true
                )
            )
        }
        if (21 in portNums) {
            vulns.add(
                VulnerabilityResult(
                    id = "FTP_OPEN",
                    title = "FTP offen (Port 21)",
                    description = "FTP überträgt Dateien und Zugangsdaten unverschlüsselt.",
                    severity = VulnSeverity.HIGH,
                    category = VulnCategory.INSECURE_PROTOCOL,
                    relatedPort = 21,
                    serviceName = "FTP",
                    recommendation = "FTP durch SFTP oder FTPS ersetzen.",
                    confirmed = true
                )
            )
        }
        if (80 in portNums && 443 !in portNums) {
            vulns.add(
                VulnerabilityResult(
                    id = "HTTP_NO_TLS",
                    title = "Nur HTTP, kein HTTPS (Port 80)",
                    description = "Webdienst ohne TLS — Zugangsdaten können abgefangen werden.",
                    severity = VulnSeverity.MEDIUM,
                    category = VulnCategory.INSECURE_PROTOCOL,
                    relatedPort = 80,
                    serviceName = "HTTP",
                    recommendation = "HTTPS aktivieren und HTTP zu HTTPS umleiten.",
                    confirmed = true
                )
            )
        }
        if (161 in portNums) {
            vulns.add(
                VulnerabilityResult(
                    id = "SNMP_OPEN",
                    title = "SNMP offen (Port 161)",
                    description = "SNMP ist oft mit Standard-Community-String \"public\" konfiguriert.",
                    severity = VulnSeverity.HIGH,
                    category = VulnCategory.WEAK_CONFIG,
                    relatedPort = 161,
                    serviceName = "SNMP",
                    recommendation = "SNMPv1/v2 deaktivieren, SNMPv3 mit Auth nutzen.",
                    confirmed = false
                )
            )
        }
        if (3389 in portNums) {
            vulns.add(
                VulnerabilityResult(
                    id = "RDP_EXPOSED",
                    title = "RDP exponiert (Port 3389)",
                    description = "RDP ist LAN-erreichbar. Bekannte Risiken: Brute-Force & ältere Exploits.",
                    severity = VulnSeverity.HIGH,
                    category = VulnCategory.OPEN_SERVICE,
                    relatedPort = 3389,
                    serviceName = "RDP",
                    recommendation = "RDP hinter VPN stellen und NLA erzwingen.",
                    confirmed = true
                )
            )
        }
        if (5900 in portNums) {
            vulns.add(
                VulnerabilityResult(
                    id = "VNC_OPEN",
                    title = "VNC offen (Port 5900)",
                    description = "VNC erlaubt Fernzugriff. Oft schwache oder keine Authentifizierung.",
                    severity = VulnSeverity.HIGH,
                    category = VulnCategory.OPEN_SERVICE,
                    relatedPort = 5900,
                    serviceName = "VNC",
                    recommendation = "Starkes VNC-Passwort setzen, SSH-Tunnel verwenden.",
                    confirmed = false
                )
            )
        }
        if (6379 in portNums) {
            vulns.add(
                VulnerabilityResult(
                    id = "REDIS_OPEN",
                    title = "Redis erreichbar (Port 6379)",
                    description = "Redis ohne Auth erlaubt vollen Datenzugriff im LAN.",
                    severity = VulnSeverity.CRITICAL,
                    category = VulnCategory.WEAK_CONFIG,
                    relatedPort = 6379,
                    serviceName = "Redis",
                    recommendation = "requirepass setzen und auf Loopback binden.",
                    confirmed = false
                )
            )
        }
        if (27017 in portNums) {
            vulns.add(
                VulnerabilityResult(
                    id = "MONGODB_OPEN",
                    title = "MongoDB im Netzwerk (Port 27017)",
                    description = "MongoDB ohne Auth — alle Datenbanken lesbar und schreibbar.",
                    severity = VulnSeverity.CRITICAL,
                    category = VulnCategory.WEAK_CONFIG,
                    relatedPort = 27017,
                    serviceName = "MongoDB",
                    recommendation = "Authentifizierung aktivieren, bindIp auf localhost setzen.",
                    confirmed = false
                )
            )
        }
        if (445 in portNums) {
            vulns.add(
                VulnerabilityResult(
                    id = "SMB_OPEN",
                    title = "SMB-Dateifreigabe aktiv (Port 445)",
                    description = "SMB sollte nur in vertrauenswürdigen Netzen und mit SMBv3 aktiv sein.",
                    severity = VulnSeverity.MEDIUM,
                    category = VulnCategory.OPEN_SERVICE,
                    relatedPort = 445,
                    serviceName = "SMB",
                    recommendation = "SMBv1 deaktivieren und Zugriffsrechte prüfen.",
                    confirmed = true
                )
            )
        }
        if (1900 in portNums) {
            vulns.add(
                VulnerabilityResult(
                    id = "UPNP_OPEN",
                    title = "UPnP aktiv (Port 1900)",
                    description = "UPnP kann automatische Portweiterleitungen öffnen.",
                    severity = VulnSeverity.MEDIUM,
                    category = VulnCategory.OPEN_SERVICE,
                    relatedPort = 1900,
                    serviceName = "UPnP",
                    recommendation = "UPnP am Router deaktivieren, sofern nicht benötigt.",
                    confirmed = true
                )
            )
        }
        for (port in openPorts) {
            val banner = port.banner?.lowercase().orEmpty()
            if (banner.contains("vsftpd 2.3.4")) {
                vulns.add(
                    VulnerabilityResult(
                        id = "VSFTPD_234",
                        title = "vsftpd 2.3.4 Backdoor (CVE-2011-2523)",
                        description = "Kritische Backdoor in vsftpd 2.3.4. Banner: ${port.banner}",
                        severity = VulnSeverity.CRITICAL,
                        category = VulnCategory.OPEN_SERVICE,
                        relatedPort = port.port,
                        serviceName = "FTP",
                        recommendation = "Sofort aktualisieren.",
                        confirmed = true
                    )
                )
            }
        }
        if (443 in portNums) {
            vulns.add(
                VulnerabilityResult(
                    id = "HTTPS_ACTIVE",
                    title = "HTTPS aktiv (Port 443)",
                    description = "Verschlüsselter Webdienst gefunden. Zertifikat prüfen.",
                    severity = VulnSeverity.INFO,
                    category = VulnCategory.OPEN_SERVICE,
                    relatedPort = 443,
                    serviceName = "HTTPS",
                    recommendation = "TLS 1.2+ erzwingen, Zertifikat regelmäßig erneuern.",
                    confirmed = true
                )
            )
        }

        val sorted = vulns.sortedBy { VulnerabilityResult.order(it.severity) }
        return DeviceVulnReport(
            deviceIp = ip,
            deviceLabel = deviceLabel,
            vulnerabilities = sorted
        )
    }
}
