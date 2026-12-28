package com.lateinlabs.andora.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lateinlabs.andora.data.model.AppThemeMode
import com.lateinlabs.andora.data.model.BugNote
import com.lateinlabs.andora.data.model.DeviceStatus
import com.lateinlabs.andora.data.model.DeviceVulnReport
import com.lateinlabs.andora.data.model.GuardAlert
import com.lateinlabs.andora.data.model.KnownNetwork
import com.lateinlabs.andora.data.model.MonitoredHost
import com.lateinlabs.andora.data.model.NetworkDevice
import com.lateinlabs.andora.data.model.NetworkDiff
import com.lateinlabs.andora.data.model.NetworkGuardBaseline
import com.lateinlabs.andora.data.model.NetworkSnapshot
import com.lateinlabs.andora.data.model.NsdDiscoveredService
import com.lateinlabs.andora.data.model.PortScanResult
import com.lateinlabs.andora.data.model.PortStatus
import com.lateinlabs.andora.data.model.ScanSpeed
import com.lateinlabs.andora.data.model.SsdpDevice
import com.lateinlabs.andora.data.model.ToolLogEntry
import com.lateinlabs.andora.data.model.TopologyTrace
import com.lateinlabs.andora.data.model.TracerouteHop
import com.lateinlabs.andora.data.model.UptimeRecord
import com.lateinlabs.andora.data.model.UserSettings
import com.lateinlabs.andora.data.model.WifiChannelOccupancy
import com.lateinlabs.andora.data.model.WifiDetails
import com.lateinlabs.andora.data.model.WolTarget
import com.lateinlabs.andora.data.service.ArpEntry
import com.lateinlabs.andora.data.service.DiagnosticsService
import com.lateinlabs.andora.data.service.ExportService
import com.lateinlabs.andora.data.service.GitHubRelease
import com.lateinlabs.andora.data.service.KnownNetworksService
import com.lateinlabs.andora.data.service.MacVendorService
import com.lateinlabs.andora.data.service.NetworkGuardService
import com.lateinlabs.andora.data.service.NetworkScannerService
import com.lateinlabs.andora.data.service.NsdDiscoveryService
import com.lateinlabs.andora.data.service.PatDiagnosticsReport
import com.lateinlabs.andora.data.service.PortScannerService
import com.lateinlabs.andora.data.service.PortSpec
import com.lateinlabs.andora.data.service.RootService
import com.lateinlabs.andora.data.service.RootStatus
import com.lateinlabs.andora.data.service.RouteEntry
import com.lateinlabs.andora.data.service.SecurityAuditService
import com.lateinlabs.andora.data.service.SocketEntry
import com.lateinlabs.andora.data.service.SsdpService
import com.lateinlabs.andora.data.service.UpdateCheckResult
import com.lateinlabs.andora.data.service.UpdateService
import com.lateinlabs.andora.data.service.WifiService
import com.lateinlabs.andora.data.service.WolService
import com.lateinlabs.andora.data.store.PreferencesStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

data class PortScannerSessionState(
    val targetIp: String = "",
    val portSpec: String = "21,22,23,53,80,139,443,445,3306,3389,5432,5900,8080,8443",
    val isScanning: Boolean = false,
    val isVerifying: Boolean = false,
    val progress: Float = 0f,
    val currentPort: Int = 0,
    val results: List<PortScanResult> = emptyList(),
    val inferredOs: String? = null,
    val showClosed: Boolean = false,
    val error: String? = null
)

data class UpdaterUiState(
    val isChecking: Boolean = false,
    val isDiagnosing: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val checkResult: UpdateCheckResult? = null,
    val diagnostics: PatDiagnosticsReport? = null,
    val downloadedApk: File? = null,
    val actionError: String? = null,
    val needsUnknownSourcesPermission: Boolean = false
)

class AndoraViewModel(application: Application) : AndroidViewModel(application) {
    private val store = PreferencesStore(application)
    val wifiService = WifiService(application)
    val macVendorService = MacVendorService(application)
    private val scannerService = NetworkScannerService(macVendorService)
    private val nsdService = NsdDiscoveryService(application)

    val settings: StateFlow<UserSettings> = store.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val aliases: StateFlow<Map<String, String>> = store.aliasesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val wolTargets: StateFlow<List<WolTarget>> = store.wolTargetsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val monitoredHosts: StateFlow<List<MonitoredHost>> = store.monitoredHostsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val snapshots: StateFlow<List<NetworkSnapshot>> = store.snapshotsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bugNotes: StateFlow<List<BugNote>> = store.bugNotesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val ignoredIps: StateFlow<Set<String>> = store.ignoredIpsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val githubPat: StateFlow<String> = store.githubPatFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val topologyTraces: StateFlow<List<TopologyTrace>> = store.topologyTracesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val knownNetworks: StateFlow<List<KnownNetwork>> = store.knownNetworksFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val guardBaselines: StateFlow<Map<String, NetworkGuardBaseline>> = store.guardBaselinesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val guardAlerts: StateFlow<List<GuardAlert>> = store.guardAlertsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _devices = MutableStateFlow<List<NetworkDevice>>(emptyList())
    val devices: StateFlow<List<NetworkDevice>> = _devices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanProgress = MutableStateFlow(0f)
    val scanProgress: StateFlow<Float> = _scanProgress.asStateFlow()

    private val _scanStatusLabel = MutableStateFlow("Bereit")
    val scanStatusLabel: StateFlow<String> = _scanStatusLabel.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    private val _wifiDetails = MutableStateFlow<WifiDetails?>(null)
    val wifiDetails: StateFlow<WifiDetails?> = _wifiDetails.asStateFlow()

    private val _channelOccupancy = MutableStateFlow<List<WifiChannelOccupancy>>(emptyList())
    val channelOccupancy: StateFlow<List<WifiChannelOccupancy>> = _channelOccupancy.asStateFlow()

    private val _availableInterfaces = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val availableInterfaces: StateFlow<List<Pair<String, String>>> = _availableInterfaces.asStateFlow()

    private val _ssdpDevices = MutableStateFlow<List<SsdpDevice>>(emptyList())
    val ssdpDevices: StateFlow<List<SsdpDevice>> = _ssdpDevices.asStateFlow()

    private val _isSsdpScanning = MutableStateFlow(false)
    val isSsdpScanning: StateFlow<Boolean> = _isSsdpScanning.asStateFlow()

    private val _nsdActive = MutableStateFlow(false)
    val nsdActive: StateFlow<Boolean> = _nsdActive.asStateFlow()

    private val _nsdServices = MutableStateFlow<List<NsdDiscoveredService>>(emptyList())
    val nsdServices: StateFlow<List<NsdDiscoveredService>> = _nsdServices.asStateFlow()

    private val _securityReports = MutableStateFlow<Map<String, DeviceVulnReport>>(emptyMap())
    val securityReports: StateFlow<Map<String, DeviceVulnReport>> = _securityReports.asStateFlow()

    private val _isAuditing = MutableStateFlow(false)
    val isAuditing: StateFlow<Boolean> = _isAuditing.asStateFlow()

    private val _portScannerState = MutableStateFlow(PortScannerSessionState())
    val portScannerState: StateFlow<PortScannerSessionState> = _portScannerState.asStateFlow()

    private val _updaterState = MutableStateFlow(UpdaterUiState())
    val updaterState: StateFlow<UpdaterUiState> = _updaterState.asStateFlow()

    private val _toolLogs = MutableStateFlow<List<ToolLogEntry>>(emptyList())
    val toolLogs: StateFlow<List<ToolLogEntry>> = _toolLogs.asStateFlow()

    private val _deviceLatencyHistory = MutableStateFlow<Map<String, List<Int>>>(emptyMap())
    val deviceLatencyHistory: StateFlow<Map<String, List<Int>>> = _deviceLatencyHistory.asStateFlow()

    private val _pendingAlertDiff = MutableStateFlow<NetworkDiff?>(null)
    val pendingAlertDiff: StateFlow<NetworkDiff?> = _pendingAlertDiff.asStateFlow()

    private val _ouiPrefixCount = MutableStateFlow(0)
    val ouiPrefixCount: StateFlow<Int> = _ouiPrefixCount.asStateFlow()

    private val _rootStatus = MutableStateFlow(RootStatus())
    val rootStatus: StateFlow<RootStatus> = _rootStatus.asStateFlow()

    private val _isCheckingRoot = MutableStateFlow(false)
    val isCheckingRoot: StateFlow<Boolean> = _isCheckingRoot.asStateFlow()

    private val _isLoadingRootDiag = MutableStateFlow(false)
    val isLoadingRootDiag: StateFlow<Boolean> = _isLoadingRootDiag.asStateFlow()

    private val _arpTable = MutableStateFlow<List<ArpEntry>>(emptyList())
    val arpTable: StateFlow<List<ArpEntry>> = _arpTable.asStateFlow()

    private val _routeTable = MutableStateFlow<List<RouteEntry>>(emptyList())
    val routeTable: StateFlow<List<RouteEntry>> = _routeTable.asStateFlow()

    private val _activeSockets = MutableStateFlow<List<SocketEntry>>(emptyList())
    val activeSockets: StateFlow<List<SocketEntry>> = _activeSockets.asStateFlow()

    private val _interfaceDump = MutableStateFlow("")
    val interfaceDump: StateFlow<String> = _interfaceDump.asStateFlow()

    private val _isTracingTopology = MutableStateFlow(false)
    val isTracingTopology: StateFlow<Boolean> = _isTracingTopology.asStateFlow()

    private val _topologyTraceStatus = MutableStateFlow("")
    val topologyTraceStatus: StateFlow<String> = _topologyTraceStatus.asStateFlow()

    private val _isCheckingGuard = MutableStateFlow(false)
    val isCheckingGuard: StateFlow<Boolean> = _isCheckingGuard.asStateFlow()

    private val _lastGuardCheckMs = MutableStateFlow<Long?>(null)
    val lastGuardCheckMs: StateFlow<Long?> = _lastGuardCheckMs.asStateFlow()

    private var scanJob: Job? = null
    private var portScanJob: Job? = null
    private var autoRefreshJob: Job? = null
    private var topologyJob: Job? = null
    private var initialLaunchScanDone = false
    private var initialUpdateCheckDone = false

    init {
        viewModelScope.launch {
            macVendorService.ensureLoaded()
            _ouiPrefixCount.value = macVendorService.prefixCount
            addLog("OUI", "INFO", "Herstellerdatenbank geladen (${macVendorService.prefixCount} Präfixe).")
        }
        refreshWifi()
        refreshInterfaces()
        viewModelScope.launch {
            settings.collect { s ->
                configureAutoRefresh(s)
                if (!initialLaunchScanDone && s.onboardingCompleted && s.autoScanOnLaunch) {
                    initialLaunchScanDone = true
                    startNetworkScan()
                }
                if (!initialUpdateCheckDone && s.onboardingCompleted && s.autoCheckUpdates && githubPat.value.isNotBlank()) {
                    initialUpdateCheckDone = true
                    checkForUpdate()
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        nsdService.stop()
        scanJob?.cancel()
        portScanJob?.cancel()
        autoRefreshJob?.cancel()
        topologyJob?.cancel()
    }

    private fun configureAutoRefresh(s: UserSettings) {
        autoRefreshJob?.cancel()
        if (s.autoRefresh && s.onboardingCompleted) {
            val intervalMs = (s.refreshIntervalSec.coerceAtLeast(10)) * 1000L
            autoRefreshJob = viewModelScope.launch {
                while (isActive) {
                    delay(intervalMs)
                    if (!_isScanning.value) startNetworkScan()
                }
            }
        }
    }

    fun addLog(source: String, level: String, message: String) {
        val entry = ToolLogEntry(
            timestampMs = System.currentTimeMillis(),
            source = source,
            level = level,
            message = message
        )
        _toolLogs.update { (listOf(entry) + it).take(300) }
    }

    fun clearLogs() {
        _toolLogs.value = emptyList()
    }

    // --- GitHub Updater ---
    fun saveGithubPat(raw: String) {
        val cleaned = UpdateService.sanitizeToken(raw)
        viewModelScope.launch {
            store.saveGithubPat(cleaned)
            _updaterState.update {
                it.copy(
                    checkResult = null,
                    diagnostics = null,
                    actionError = null,
                    downloadedApk = null
                )
            }
            addLog("UPDATE", "INFO", if (cleaned.isEmpty()) "GitHub-Token entfernt." else "GitHub-Token lokal gespeichert.")
        }
    }

    fun clearGithubPat() {
        viewModelScope.launch {
            store.saveGithubPat("")
            _updaterState.update { UpdaterUiState() }
            addLog("UPDATE", "INFO", "GitHub-Token gelöscht.")
        }
    }

    fun testGithubPat(rawOverride: String? = null) {
        val candidate = UpdateService.sanitizeToken(rawOverride ?: githubPat.value)
        viewModelScope.launch {
            _updaterState.update { it.copy(isDiagnosing = true, diagnostics = null, actionError = null) }
            val report = UpdateService.diagnoseToken(getApplication(), candidate)
            _updaterState.update { it.copy(isDiagnosing = false, diagnostics = report) }
            addLog("UPDATE", "INFO", "Token-Diagnose abgeschlossen.")
        }
    }

    fun checkForUpdate(rawOverride: String? = null) {
        val candidate = UpdateService.sanitizeToken(rawOverride ?: githubPat.value)
        viewModelScope.launch {
            _updaterState.update {
                it.copy(
                    isChecking = true,
                    checkResult = null,
                    actionError = null,
                    downloadedApk = null,
                    needsUnknownSourcesPermission = false
                )
            }
            val result = UpdateService.checkForUpdate(getApplication(), candidate)
            _updaterState.update { it.copy(isChecking = false, checkResult = result) }
            if (result.error != null) {
                addLog("UPDATE", "WARN", result.error)
            } else if (result.latest != null) {
                addLog("UPDATE", "INFO", "Neuestes Release: ${result.latest.tagName} (Update: ${result.hasUpdate})")
            }
        }
    }

    fun downloadUpdate(release: GitHubRelease) {
        val token = githubPat.value
        viewModelScope.launch {
            _updaterState.update {
                it.copy(
                    isDownloading = true,
                    downloadProgress = 0f,
                    actionError = null,
                    downloadedApk = null,
                    needsUnknownSourcesPermission = false
                )
            }
            val res = UpdateService.downloadApk(
                context = getApplication(),
                rawToken = token,
                release = release,
                onProgress = { p -> _updaterState.update { it.copy(downloadProgress = p) } }
            )
            res.onSuccess { file ->
                _updaterState.update { it.copy(isDownloading = false, downloadProgress = 1f, downloadedApk = file) }
                addLog("UPDATE", "INFO", "APK heruntergeladen (${file.length() / 1024} KB).")
            }.onFailure { err ->
                _updaterState.update { it.copy(isDownloading = false, actionError = err.message ?: "Download fehlgeschlagen.") }
                addLog("UPDATE", "ERROR", "APK-Download fehlgeschlagen: ${err.message}")
            }
        }
    }

    fun installDownloadedUpdate() {
        val file = _updaterState.value.downloadedApk ?: return
        val ctx = getApplication<Application>()
        if (!UpdateService.canRequestPackageInstalls(ctx)) {
            _updaterState.update { it.copy(needsUnknownSourcesPermission = true) }
            return
        }
        val res = UpdateService.installApk(ctx, file)
        res.onSuccess {
            _updaterState.update { it.copy(needsUnknownSourcesPermission = false, actionError = null) }
        }.onFailure { err ->
            _updaterState.update { it.copy(actionError = err.message ?: "Installation fehlgeschlagen.") }
        }
    }

    fun openUnknownSourcesSettings() {
        UpdateService.openUnknownAppSources(getApplication())
        _updaterState.update { it.copy(needsUnknownSourcesPermission = false) }
    }

    fun openReleaseAssetInBrowser(url: String) {
        if (!UpdateService.openReleaseInBrowser(getApplication(), url)) {
            _updaterState.update { it.copy(actionError = "Browser konnte nicht geöffnet werden.") }
        }
    }

    // --- Wi-Fi & Interfaces ---
    fun refreshWifi() {
        viewModelScope.launch(Dispatchers.IO) {
            val details = wifiService.getWifiDetails(settings.value.customInterfaceName)
            val occ = wifiService.getChannelOccupancy()
            _wifiDetails.value = details
            _channelOccupancy.value = occ
            if (details != null && _portScannerState.value.targetIp.isBlank()) {
                val defaultTarget = details.gatewayIp.takeIf { PortScannerService.isValidIpv4(it) } ?: details.localIp
                _portScannerState.update { it.copy(targetIp = defaultTarget) }
            }
        }
    }

    fun refreshInterfaces() {
        viewModelScope.launch(Dispatchers.IO) {
            _availableInterfaces.value = wifiService.listNetworkInterfaces()
        }
    }

    // --- Defensive Root Diagnostics ---
    fun checkRootStatus(refreshDiagnosticsAfter: Boolean = false) {
        if (_isCheckingRoot.value) return
        viewModelScope.launch {
            _isCheckingRoot.value = true
            val status = RootService.checkRootStatus()
            _rootStatus.value = status
            _isCheckingRoot.value = false
            addLog(
                "ROOT",
                if (status.isRootGranted) "INFO" else "WARN",
                if (status.isRootGranted) "Root aktiv (${status.rootManager ?: "su"})"
                else status.details
            )
            if (refreshDiagnosticsAfter) {
                refreshRootDiagnostics()
            }
        }
    }

    fun refreshRootDiagnostics() {
        if (_isLoadingRootDiag.value) return
        viewModelScope.launch {
            _isLoadingRootDiag.value = true
            val useRoot = _rootStatus.value.isRootGranted
            val arp = RootService.readArpTable(useRoot, macVendorService)
            val routes = RootService.readRoutingTable(useRoot)
            val sockets = RootService.readActiveSockets(useRoot)
            val ifaces = RootService.readInterfaceDump(useRoot)
            _arpTable.value = arp
            _routeTable.value = routes
            _activeSockets.value = sockets
            _interfaceDump.value = ifaces
            _isLoadingRootDiag.value = false
            addLog("ROOT", "INFO", "Diagnose aktualisiert: ${arp.size} ARP, ${routes.size} Routen, ${sockets.size} Sockets.")
        }
    }

    fun clearInterfaceDump() {
        _interfaceDump.value = ""
    }

    fun enrichDevicesFromArp(onDone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val useRoot = _rootStatus.value.isRootGranted
            val arp = RootService.readArpTable(useRoot, macVendorService)
            _arpTable.value = arp
            if (arp.isEmpty()) {
                onDone(0)
                return@launch
            }
            val arpByIp = arp.associateBy { it.ip }
            var enriched = 0
            _devices.update { list ->
                list.map { dev ->
                    val entry = arpByIp[dev.ip] ?: return@map dev
                    if (!dev.hasMac || dev.vendor == "Unbekannt") {
                        enriched++
                        dev.copy(
                            mac = if (dev.hasMac) dev.mac else entry.mac,
                            vendor = if (dev.vendor != "Unbekannt") dev.vendor else entry.vendor
                        )
                    } else dev
                }
            }
            if (enriched > 0) {
                addLog("ROOT", "INFO", "$enriched Geräte mit MAC/Hersteller aus ARP-Tabelle ergänzt.")
            }
            onDone(enriched)
        }
    }

    // --- Subnet Scanner ---
    fun startNetworkScan() {
        if (_isScanning.value) return
        val details = wifiService.getWifiDetails(settings.value.customInterfaceName)
        _wifiDetails.value = details
        if (details == null || details.localIp.isBlank()) {
            _scanError.value = "Keine aktive WLAN- oder Netzwerkverbindung gefunden."
            addLog("SCAN", "WARN", "Scan abgebrochen: keine Netzwerkverbindung.")
            return
        }

        val prefix = NetworkScannerService.subnetPrefixOf(details.localIp)
        _scanError.value = null
        _isScanning.value = true
        _scanProgress.value = 0f
        _scanStatusLabel.value = "Initialisiere Scan in $prefix.0/24…"
        addLog("SCAN", "INFO", "Starte Subnetz-Scan ($prefix.0/24, Profil: ${settings.value.scanSpeed.name})")

        val previousOnline = _devices.value.associateBy { it.ip }
        val discoveredMap = java.util.concurrent.ConcurrentHashMap<String, NetworkDevice>()

        scanJob = viewModelScope.launch {
            try {
                val found = scannerService.scanSubnet(
                    subnetPrefix = prefix,
                    selfIp = details.localIp,
                    gatewayIp = details.gatewayIp,
                    speed = settings.value.scanSpeed,
                    resolveHostnames = settings.value.resolveHostnames,
                    onProgress = { progress, label ->
                        _scanProgress.value = progress
                        _scanStatusLabel.value = label
                    },
                    onDeviceFound = { dev ->
                        val prev = previousOnline[dev.ip]
                        val merged = if (prev != null) {
                            dev.copy(
                                mac = if (dev.hasMac) dev.mac else prev.mac,
                                vendor = if (dev.vendor != "Unbekannt") dev.vendor else prev.vendor,
                                openPorts = prev.openPorts,
                                deviceType = dev.deviceType ?: prev.deviceType,
                                osFingerprint = prev.osFingerprint
                            )
                        } else dev
                        discoveredMap[merged.ip] = merged
                        updateDeviceListFromScan(discoveredMap, previousOnline)
                        recordLatency(merged.ip, merged.responseTimeMs)
                    }
                )
                found.forEach { d ->
                    val prev = previousOnline[d.ip]
                    discoveredMap[d.ip] = if (prev != null) {
                        d.copy(
                            mac = if (d.hasMac) d.mac else prev.mac,
                            vendor = if (d.vendor != "Unbekannt") d.vendor else prev.vendor,
                            openPorts = prev.openPorts,
                            deviceType = d.deviceType ?: prev.deviceType,
                            osFingerprint = prev.osFingerprint
                        )
                    } else d
                }
                updateDeviceListFromScan(discoveredMap, previousOnline)
                // Enrich discovered hosts with real MAC/vendor data from kernel ARP table when available
                val arpEntries = RootService.readArpTable(_rootStatus.value.isRootGranted, macVendorService)
                if (arpEntries.isNotEmpty()) {
                    _arpTable.value = arpEntries
                    val arpByIp = arpEntries.associateBy { it.ip }
                    discoveredMap.keys.toList().forEach { ip ->
                        val entry = arpByIp[ip] ?: return@forEach
                        val cur = discoveredMap[ip] ?: return@forEach
                        if (!cur.hasMac || cur.vendor == "Unbekannt") {
                            discoveredMap[ip] = cur.copy(
                                mac = if (cur.hasMac) cur.mac else entry.mac,
                                vendor = if (cur.vendor != "Unbekannt") cur.vendor else entry.vendor
                            )
                        }
                    }
                    updateDeviceListFromScan(discoveredMap, previousOnline)
                }
                computeRogueDiff(prefix, discoveredMap.values.toList())
                updateKnownNetworksFromScan(details, prefix, discoveredMap.values.toList())
                evaluateGuardWithArp(details, prefix, arpEntries, silent = true)
                _scanStatusLabel.value = "Fertig · ${discoveredMap.size} Geräte online"
                _scanProgress.value = 1f
                addLog("SCAN", "INFO", "Scan abgeschlossen: ${discoveredMap.size} Geräte gefunden.")
            } catch (_: CancellationException) {
                _scanStatusLabel.value = "Scan abgebrochen"
                addLog("SCAN", "INFO", "Scan manuell abgebrochen.")
            } catch (e: Exception) {
                _scanError.value = "Scan-Fehler: ${e.message ?: "Unbekannt"}"
                addLog("SCAN", "ERROR", "Fehler: ${e.message}")
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun cancelNetworkScan() {
        scanJob?.cancel()
        _isScanning.value = false
        _scanStatusLabel.value = "Abgebrochen"
    }

    private fun updateDeviceListFromScan(
        discoveredMap: Map<String, NetworkDevice>,
        previous: Map<String, NetworkDevice>
    ) {
        val merged = linkedMapOf<String, NetworkDevice>()
        merged.putAll(discoveredMap)
        if (settings.value.showOfflineDevices) {
            for ((ip, prev) in previous) {
                if (!merged.containsKey(ip)) {
                    merged[ip] = prev.copy(status = DeviceStatus.OFFLINE)
                }
            }
        }
        _devices.value = merged.values.sortedWith(
            compareBy({ it.status != DeviceStatus.ONLINE }, { NetworkScannerService.ipSortKey(it.ip) })
        )
    }

    private fun recordLatency(ip: String, rttMs: Int) {
        if (rttMs <= 0) return
        _deviceLatencyHistory.update { map ->
            val current = map[ip].orEmpty()
            map + (ip to (current + rttMs).takeLast(20))
        }
    }

    private fun computeRogueDiff(prefix: String, current: List<NetworkDevice>) {
        val latest = snapshots.value.firstOrNull { it.subnetPrefix == prefix } ?: return
        val knownIps = latest.devices.map { it.ip }.toSet()
        val ignored = ignoredIps.value
        val newOnes = current.filter { it.ip !in knownIps && it.ip !in ignored }
        val currentIps = current.map { it.ip }.toSet()
        val missing = latest.devices.filter { it.ip !in currentIps }
        if (newOnes.isNotEmpty() || missing.isNotEmpty()) {
            _pendingAlertDiff.value = NetworkDiff(newOnes, missing)
        }
    }

    fun acknowledgeAlertDiff() {
        _pendingAlertDiff.value = null
    }

    fun ignoreIp(ip: String) {
        viewModelScope.launch {
            store.saveIgnoredIps(ignoredIps.value + ip)
            _pendingAlertDiff.update { diff ->
                diff?.copy(newDevices = diff.newDevices.filterNot { it.ip == ip })
                    ?.takeIf { it.newDevices.isNotEmpty() || it.missingDevices.isNotEmpty() }
            }
            addLog("MONITOR", "INFO", "IP $ip ignoriert.")
        }
    }

    fun unignoreIp(ip: String) {
        viewModelScope.launch {
            store.saveIgnoredIps(ignoredIps.value - ip)
        }
    }

    fun aliasFor(device: NetworkDevice): String? {
        if (device.hasMac) aliases.value[device.mac.uppercase()]?.let { return it }
        return aliases.value[device.ip]
    }

    fun displayNameFor(device: NetworkDevice): String =
        aliasFor(device)?.takeIf { it.isNotBlank() } ?: device.displayName

    fun saveAlias(device: NetworkDevice, alias: String) {
        viewModelScope.launch {
            val key = if (device.hasMac) device.mac.uppercase() else device.ip
            val updated = aliases.value.toMutableMap()
            if (alias.isBlank()) updated.remove(key) else updated[key] = alias.trim()
            store.saveAliases(updated)
        }
    }

    fun scanDevicePorts(ip: String, onDone: ((List<PortScanResult>) -> Unit)? = null) {
        val defaultPorts = listOf(21, 22, 23, 25, 53, 80, 110, 135, 139, 161, 443, 445, 548, 554, 631, 1400, 1433, 1883, 1900, 3306, 3389, 5000, 5432, 5900, 6379, 8000, 8008, 8080, 8443, 9100, 27017, 62078)
        viewModelScope.launch {
            addLog("PORT", "INFO", "Scanne Standard-Ports auf $ip…")
            val results = PortScannerService.scanPorts(ip = ip, ports = defaultPorts, timeoutMs = 320)
            val open = results.filter { it.status == PortStatus.OPEN }
            val osHint = PortScannerService.inferOsFromPorts(open)
            _devices.update { list ->
                list.map {
                    if (it.ip == ip) it.copy(openPorts = open, osFingerprint = osHint ?: it.osFingerprint)
                    else it
                }
            }
            val dev = _devices.value.firstOrNull { it.ip == ip }
            val report = SecurityAuditService.auditDevice(
                ip = ip,
                deviceLabel = dev?.let { displayNameFor(it) } ?: ip,
                openPorts = open
            )
            _securityReports.update { it + (ip to report) }
            addLog("PORT", "INFO", "$ip: ${open.size} offene Ports gefunden.")
            onDone?.invoke(open)
        }
    }

    // --- Port Scanner Screen ---
    fun updatePortScannerTarget(ip: String) {
        _portScannerState.update { it.copy(targetIp = ip, error = null) }
    }

    fun updatePortScannerSpec(spec: String) {
        _portScannerState.update { it.copy(portSpec = spec, error = null) }
    }

    fun togglePortScannerShowClosed() {
        _portScannerState.update { it.copy(showClosed = !it.showClosed) }
    }

    fun startPortScan() {
        val state = _portScannerState.value
        val ip = state.targetIp.trim()
        if (!PortScannerService.isValidIpv4(ip)) {
            _portScannerState.update { it.copy(error = "Bitte eine gültige IPv4-Adresse eingeben.") }
            return
        }
        val spec = PortSpec.parse(state.portSpec).getOrElse { err ->
            _portScannerState.update { it.copy(error = err.message) }
            return
        }
        portScanJob?.cancel()
        _portScannerState.update {
            it.copy(isScanning = true, isVerifying = false, progress = 0f, results = emptyList(), inferredOs = null, error = null)
        }
        addLog("PORT", "INFO", "Port-Scan gestartet: $ip (${spec.ports.size} Ports)")

        val collected = java.util.concurrent.ConcurrentHashMap<Int, PortScanResult>()
        portScanJob = viewModelScope.launch {
            try {
                val final = PortScannerService.scanPorts(
                    ip = ip,
                    ports = spec.ports,
                    timeoutMs = 320,
                    includeClosed = true,
                    onProgress = { progress, current, verifying ->
                        _portScannerState.update {
                            it.copy(progress = progress, currentPort = current, isVerifying = verifying)
                        }
                    },
                    onResult = { res ->
                        collected[res.port] = res
                        _portScannerState.update {
                            it.copy(results = collected.values.sortedBy { r -> r.port })
                        }
                    }
                )
                val open = final.filter { it.status == PortStatus.OPEN }
                val osHint = PortScannerService.inferOsFromPorts(open)
                _portScannerState.update {
                    it.copy(
                        isScanning = false,
                        isVerifying = false,
                        progress = 1f,
                        results = final.sortedBy { r -> r.port },
                        inferredOs = osHint
                    )
                }
                _devices.update { list ->
                    list.map {
                        if (it.ip == ip) it.copy(openPorts = open, osFingerprint = osHint ?: it.osFingerprint)
                        else it
                    }
                }
                addLog("PORT", "INFO", "Port-Scan fertig: ${open.size} offen / ${final.size} geprüft.")
            } catch (_: CancellationException) {
                _portScannerState.update { it.copy(isScanning = false, isVerifying = false) }
            }
        }
    }

    fun cancelPortScan() {
        portScanJob?.cancel()
        _portScannerState.update { it.copy(isScanning = false, isVerifying = false) }
    }

    // --- Security Audit ---
    fun auditDevice(device: NetworkDevice) {
        viewModelScope.launch {
            _isAuditing.value = true
            try {
                val openPorts = device.openPorts.ifEmpty {
                    val ports = listOf(21, 22, 23, 25, 53, 80, 110, 135, 139, 161, 443, 445, 1433, 1883, 1900, 3306, 3389, 5432, 5900, 6379, 8080, 8443, 27017)
                    PortScannerService.scanPorts(device.ip, ports, timeoutMs = 280).filter { it.isOpen }
                }
                val osHint = PortScannerService.inferOsFromPorts(openPorts)
                _devices.update { list ->
                    list.map {
                        if (it.ip == device.ip) it.copy(openPorts = openPorts, osFingerprint = osHint ?: it.osFingerprint)
                        else it
                    }
                }
                val report = SecurityAuditService.auditDevice(device.ip, displayNameFor(device), openPorts)
                _securityReports.update { it + (device.ip to report) }
                addLog("SECURITY", "INFO", "Audit ${device.ip}: ${report.totalIssues} Hinweise (Risiko ${report.riskScore}/100).")
            } finally {
                _isAuditing.value = false
            }
        }
    }

    fun auditAllDevices() {
        val list = _devices.value.filter { it.status == DeviceStatus.ONLINE }
        if (list.isEmpty()) return
        viewModelScope.launch {
            _isAuditing.value = true
            addLog("SECURITY", "INFO", "Starte Sicherheits-Audit für ${list.size} Geräte…")
            try {
                val scanPortsList = listOf(21, 22, 23, 25, 53, 80, 139, 161, 443, 445, 1900, 3306, 3389, 5900, 6379, 8080, 27017)
                for (device in list) {
                    val openPorts = device.openPorts.ifEmpty {
                        PortScannerService.scanPorts(device.ip, scanPortsList, timeoutMs = 240).filter { it.isOpen }
                    }
                    _devices.update { devs ->
                        devs.map { if (it.ip == device.ip) it.copy(openPorts = openPorts) else it }
                    }
                    val report = SecurityAuditService.auditDevice(device.ip, displayNameFor(device), openPorts)
                    _securityReports.update { it + (device.ip to report) }
                }
                addLog("SECURITY", "INFO", "Sicherheits-Audit abgeschlossen.")
            } finally {
                _isAuditing.value = false
            }
        }
    }

    // --- SSDP / UPnP Discovery ---
    fun runSsdpDiscovery() {
        if (_isSsdpScanning.value) return
        viewModelScope.launch {
            _isSsdpScanning.value = true
            addLog("SSDP", "INFO", "Starte UPnP/SSDP M-SEARCH…")
            try {
                val found = SsdpService.discover()
                _ssdpDevices.value = found
                addLog("SSDP", "INFO", "${found.size} UPnP-Geräte gefunden.")
            } finally {
                _isSsdpScanning.value = false
            }
        }
    }

    // --- Passive NSD / mDNS Discovery ---
    fun toggleNsdDiscovery() {
        if (_nsdActive.value) {
            nsdService.stop()
            _nsdActive.value = false
            addLog("NSD", "INFO", "Passive mDNS/DNS-SD Erkennung gestoppt.")
        } else {
            _nsdActive.value = true
            addLog("NSD", "INFO", "Passive mDNS/DNS-SD Erkennung gestartet.")
            nsdService.start { service ->
                _nsdServices.update { list ->
                    val key = "${service.ip}:${service.port}:${service.type}:${service.name}"
                    if (list.any { "${it.ip}:${it.port}:${it.type}:${it.name}" == key }) list
                    else (listOf(service) + list).take(120)
                }
                mergePassiveServiceIntoDevices(service)
            }
        }
    }

    private fun mergePassiveServiceIntoDevices(service: NsdDiscoveredService) {
        if (!PortScannerService.isValidIpv4(service.ip)) return
        _devices.update { list ->
            val existing = list.firstOrNull { it.ip == service.ip }
            if (existing != null) {
                if (existing.hostname.isBlank() && service.name.isNotBlank()) {
                    list.map { if (it.ip == service.ip) it.copy(hostname = service.name) else it }
                } else list
            } else {
                val dev = NetworkDevice(
                    ip = service.ip,
                    hostname = service.name,
                    status = DeviceStatus.ONLINE,
                    deviceType = MacVendorService.inferDeviceType("", service.name),
                    discoveredBy = "mDNS"
                )
                (list + dev).sortedBy { NetworkScannerService.ipSortKey(it.ip) }
            }
        }
    }

    // --- Monitoring & Snapshots (TCP connect first + ICMP fallback) ---
    fun addMonitoredHost(ip: String, label: String, mac: String = "") {
        val cleanIp = ip.trim()
        if (!PortScannerService.isValidIpv4(cleanIp)) return
        viewModelScope.launch {
            val current = monitoredHosts.value
            if (current.any { it.ip == cleanIp }) return@launch
            val host = MonitoredHost(ip = cleanIp, label = label.ifBlank { cleanIp }, mac = mac)
            store.saveMonitoredHosts(current + host)
            addLog("MONITOR", "INFO", "Host hinzugefügt: ${host.label} ($cleanIp)")
        }
    }

    fun removeMonitoredHost(ip: String) {
        viewModelScope.launch {
            store.saveMonitoredHosts(monitoredHosts.value.filterNot { it.ip == ip })
        }
    }

    fun refreshMonitoredHosts(onComplete: (() -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = monitoredHosts.value
            if (current.isEmpty()) {
                withContext(Dispatchers.Main) { onComplete?.invoke() }
                return@launch
            }
            val updated = current.map { host ->
                val (isOnline, rtt) = probeHostReachability(host.ip)
                val rec = UptimeRecord(System.currentTimeMillis(), isOnline, rtt)
                host.copy(recentHistory = (host.recentHistory + rec).takeLast(288))
            }
            store.saveMonitoredHosts(updated)
            withContext(Dispatchers.Main) { onComplete?.invoke() }
        }
    }

    private fun probeHostReachability(ip: String): Pair<Boolean, Int> {
        for (port in intArrayOf(80, 443, 22, 8080, 53)) {
            val t0 = System.nanoTime()
            val ok = runCatching {
                Socket().use { s -> s.connect(InetSocketAddress(ip, port), 750) }
                true
            }.getOrDefault(false)
            if (ok) {
                val rtt = ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1)
                return true to rtt
            }
        }
        val t0 = System.nanoTime()
        val ok = runCatching { InetAddress.getByName(ip).isReachable(1100) }.getOrDefault(false)
        val rtt = if (ok) ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1) else 0
        return ok to rtt
    }

    fun createSnapshot(label: String? = null) {
        val currentDevices = _devices.value
        if (currentDevices.isEmpty()) return
        val ip = _wifiDetails.value?.localIp ?: currentDevices.first().ip
        val prefix = NetworkScannerService.subnetPrefixOf(ip)
        viewModelScope.launch {
            val snap = NetworkSnapshot(
                id = UUID.randomUUID().toString(),
                timestampMs = System.currentTimeMillis(),
                subnetPrefix = prefix,
                label = label?.trim()?.takeIf { it.isNotEmpty() },
                devices = currentDevices
            )
            store.saveSnapshots((listOf(snap) + snapshots.value).take(25))
            addLog("SNAPSHOT", "INFO", "Snapshot erstellt (${currentDevices.size} Geräte).")
        }
    }

    fun deleteSnapshot(id: String) {
        viewModelScope.launch {
            store.saveSnapshots(snapshots.value.filterNot { it.id == id })
        }
    }

    // --- Wake-on-LAN ---
    fun addWolTarget(ip: String, mac: String, label: String) {
        val cleanMac = mac.trim().uppercase()
        if (!WolService.isValidMac(cleanMac)) return
        viewModelScope.launch {
            val current = wolTargets.value.filterNot { it.mac.equals(cleanMac, ignoreCase = true) }
            val target = WolTarget(ip = ip.trim(), mac = cleanMac, label = label.ifBlank { cleanMac })
            store.saveWolTargets(listOf(target) + current)
        }
    }

    fun removeWolTarget(mac: String) {
        viewModelScope.launch {
            store.saveWolTargets(wolTargets.value.filterNot { it.mac.equals(mac, ignoreCase = true) })
        }
    }

    fun sendWol(mac: String, broadcastIp: String = "255.255.255.255", port: Int = 9, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = WolService.sendMagicPacket(mac, broadcastIp, port)
            addLog(
                "WOL",
                if (res.isSuccess) "INFO" else "ERROR",
                if (res.isSuccess) "Magic Packet an $mac gesendet ($broadcastIp:$port)"
                else "WoL-Fehler: ${res.exceptionOrNull()?.message}"
            )
            onResult(res)
        }
    }

    // --- Bug Notes ---
    fun addBugNote(title: String, body: String, tag: String) {
        if (title.isBlank() && body.isBlank()) return
        viewModelScope.launch {
            val note = BugNote(
                id = UUID.randomUUID().toString(),
                timestampMs = System.currentTimeMillis(),
                title = title.trim().ifBlank { "Notiz" },
                body = body.trim(),
                tag = tag
            )
            store.saveBugNotes(listOf(note) + bugNotes.value)
        }
    }

    fun deleteBugNote(id: String) {
        viewModelScope.launch {
            store.saveBugNotes(bugNotes.value.filterNot { it.id == id })
        }
    }

    // --- Settings ---
    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            store.saveSettings(transform(settings.value))
        }
    }

    fun toggleThemeMode() {
        val next = when (settings.value.themeMode) {
            AppThemeMode.DARK -> AppThemeMode.LIGHT
            AppThemeMode.LIGHT -> AppThemeMode.DARK
            AppThemeMode.SYSTEM -> AppThemeMode.LIGHT
        }
        updateSettings { it.copy(themeMode = next) }
    }

    fun setScanSpeed(speed: ScanSpeed) {
        updateSettings { it.copy(scanSpeed = speed) }
    }

    // --- Exports ---
    fun exportDevicesCsv() {
        val list = _devices.value
        if (list.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val file = ExportService.exportDevicesCsv(getApplication(), list)
                ExportService.shareFile(getApplication(), file, "text/csv")
                addLog("EXPORT", "INFO", "CSV-Export erstellt (${list.size} Geräte).")
            }.onFailure { e ->
                addLog("EXPORT", "ERROR", "CSV-Export fehlgeschlagen: ${e.message}")
            }
        }
    }

    fun exportDevicesJson() {
        val list = _devices.value
        if (list.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val file = ExportService.exportDevicesJson(getApplication(), list)
                ExportService.shareFile(getApplication(), file, "application/json")
                addLog("EXPORT", "INFO", "JSON-Export erstellt (${list.size} Geräte).")
            }.onFailure { e ->
                addLog("EXPORT", "ERROR", "JSON-Export fehlgeschlagen: ${e.message}")
            }
        }
    }

    fun exportLogsJson() {
        val logs = _toolLogs.value
        if (logs.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val file = ExportService.exportLogsJson(getApplication(), logs)
                ExportService.shareFile(getApplication(), file, "application/json")
            }
        }
    }

    // --- Traceroute Network Topology ---
    fun runTopologyTrace(target: String, onDone: (Boolean) -> Unit = {}) {
        val clean = target.trim()
        if (!DiagnosticsService.isValidTarget(clean)) {
            _topologyTraceStatus.value = "Ungültiges Ziel."
            onDone(false)
            return
        }
        topologyJob?.cancel()
        topologyJob = viewModelScope.launch {
            _isTracingTopology.value = true
            _topologyTraceStatus.value = "Starte Traceroute zu $clean…"
            val hops = mutableListOf<TracerouteHop>()
            try {
                val resolvedIp = withContext(Dispatchers.IO) {
                    runCatching { InetAddress.getByName(clean).hostAddress }.getOrNull().orEmpty()
                }.ifBlank { clean }

                DiagnosticsService.traceroute(clean, maxHops = 16).collect { hop ->
                    hops.add(hop)
                    _topologyTraceStatus.value = "Hop ${hop.hop} → ${if (hop.ip == "*") "Timeout" else hop.ip}"
                }

                val trace = TopologyTrace(
                    target = clean,
                    targetIp = resolvedIp,
                    hops = hops.toList(),
                    tracedAtMs = System.currentTimeMillis()
                )
                val updated = (listOf(trace) + topologyTraces.value.filterNot { it.target.equals(clean, ignoreCase = true) }).take(15)
                store.saveTopologyTraces(updated)
                _topologyTraceStatus.value = "Fertig · ${hops.size} Hops nach $clean"
                addLog("TOPOLOGY", "INFO", "Traceroute nach $clean gespeichert (${hops.size} Hops).")
                onDone(true)
            } catch (_: CancellationException) {
                _topologyTraceStatus.value = "Traceroute abgebrochen."
                onDone(false)
            } catch (e: Exception) {
                _topologyTraceStatus.value = "Fehler: ${e.message ?: "Unbekannt"}"
                addLog("TOPOLOGY", "ERROR", "Traceroute fehlgeschlagen: ${e.message}")
                onDone(false)
            } finally {
                _isTracingTopology.value = false
            }
        }
    }

    fun runQuickTopologyTraces(onDone: (Int) -> Unit = {}) {
        val targets = buildList {
            _wifiDetails.value?.gatewayIp?.takeIf { it.isNotBlank() }?.let { add(it) }
            add("1.1.1.1")
            add("8.8.8.8")
        }.distinct()
        topologyJob?.cancel()
        topologyJob = viewModelScope.launch {
            _isTracingTopology.value = true
            var completed = 0
            try {
                for (target in targets) {
                    _topologyTraceStatus.value = "Pfad ${completed + 1}/${targets.size}: $target…"
                    val resolvedIp = withContext(Dispatchers.IO) {
                        runCatching { InetAddress.getByName(target).hostAddress }.getOrNull().orEmpty()
                    }.ifBlank { target }
                    val hops = mutableListOf<TracerouteHop>()
                    DiagnosticsService.traceroute(target, maxHops = 14).collect { hop ->
                        hops.add(hop)
                        _topologyTraceStatus.value = "$target · Hop ${hop.hop} (${if (hop.ip == "*") "*" else hop.ip})"
                    }
                    val trace = TopologyTrace(target = target, targetIp = resolvedIp, hops = hops.toList())
                    val updated = (listOf(trace) + topologyTraces.value.filterNot { it.target.equals(target, ignoreCase = true) }).take(15)
                    store.saveTopologyTraces(updated)
                    completed++
                }
                _topologyTraceStatus.value = "$completed Pfade aktualisiert."
                addLog("TOPOLOGY", "INFO", "Schnell-Topologie abgeschlossen ($completed Ziele).")
                onDone(completed)
            } catch (_: CancellationException) {
                _topologyTraceStatus.value = "Abgebrochen."
            } finally {
                _isTracingTopology.value = false
            }
        }
    }

    fun cancelTopologyTrace() {
        topologyJob?.cancel()
        _isTracingTopology.value = false
        _topologyTraceStatus.value = "Abgebrochen."
    }

    fun deleteTopologyTrace(target: String) {
        viewModelScope.launch {
            store.saveTopologyTraces(topologyTraces.value.filterNot { it.target == target })
        }
    }

    fun clearTopologyTraces() {
        viewModelScope.launch {
            store.saveTopologyTraces(emptyList())
            _topologyTraceStatus.value = ""
        }
    }

    // --- Known Networks History & Device Merging ---
    private suspend fun updateKnownNetworksFromScan(
        wifi: WifiDetails?,
        prefix: String,
        devices: List<NetworkDevice>
    ) {
        val updated = KnownNetworksService.upsertNetworkScan(
            existingNetworks = knownNetworks.value,
            wifi = wifi,
            subnetPrefix = prefix,
            scannedDevices = devices,
            nsdServices = _nsdServices.value,
            aliases = aliases.value
        )
        store.saveKnownNetworks(updated)
    }

    fun mergeKnownDevices(networkId: String, primaryId: String, secondaryId: String) {
        viewModelScope.launch {
            val updated = knownNetworks.value.map { net ->
                if (net.id == networkId) KnownNetworksService.mergeTwoRecords(net, primaryId, secondaryId) else net
            }
            store.saveKnownNetworks(updated)
            addLog("NETWORKS", "INFO", "Zwei Geräteeinträge manuell zusammengeführt.")
        }
    }

    fun deleteKnownNetwork(networkId: String) {
        viewModelScope.launch {
            store.saveKnownNetworks(knownNetworks.value.filterNot { it.id == networkId })
        }
    }

    fun clearKnownNetworks() {
        viewModelScope.launch {
            store.saveKnownNetworks(emptyList())
        }
    }

    // --- Defensive ARP-Change & Rogue-DHCP Guard ---
    fun runNetworkGuardCheck(silent: Boolean = false, onDone: (Int) -> Unit = {}) {
        if (_isCheckingGuard.value) return
        viewModelScope.launch {
            _isCheckingGuard.value = true
            val details = withContext(Dispatchers.IO) { wifiService.getWifiDetails(settings.value.customInterfaceName) }
            _wifiDetails.value = details
            val arp = RootService.readArpTable(_rootStatus.value.isRootGranted, macVendorService)
            _arpTable.value = arp
            val prefix = details?.localIp?.let { NetworkScannerService.subnetPrefixOf(it) }.orEmpty()
            val foundCount = evaluateGuardWithArp(details, prefix, arp, silent)
            _isCheckingGuard.value = false
            onDone(foundCount)
        }
    }

    private suspend fun evaluateGuardWithArp(
        details: WifiDetails?,
        subnetPrefix: String,
        arpEntries: List<ArpEntry>,
        silent: Boolean
    ): Int {
        val netId = if (details != null && subnetPrefix.isNotBlank()) {
            KnownNetworksService.networkIdFor(details, subnetPrefix)
        } else {
            ""
        }
        val baseline = if (netId.isNotBlank()) guardBaselines.value[netId] else null
        val freshAlerts = NetworkGuardService.analyze(details, arpEntries, baseline)
        val existingAckIds = guardAlerts.value.filter { it.acknowledged }.map { it.id }.toSet()
        val merged = freshAlerts.map { alert ->
            if (alert.id in existingAckIds) alert.copy(acknowledged = true) else alert
        }
        store.saveGuardAlerts(merged)
        _lastGuardCheckMs.value = System.currentTimeMillis()
        if (!silent) {
            addLog(
                "GUARD",
                if (merged.any { !it.acknowledged }) "WARN" else "INFO",
                "Sicherheitsprüfung abgeschlossen: ${merged.count { !it.acknowledged }} aktive Hinweise (${arpEntries.size} ARP-Einträge)."
            )
        } else if (merged.any { !it.acknowledged }) {
            addLog("GUARD", "WARN", "LAN-Wächter meldet ${merged.count { !it.acknowledged }} Auffälligkeiten.")
        }
        return merged.count { !it.acknowledged }
    }

    fun saveCurrentGuardBaseline(onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            _isCheckingGuard.value = true
            val details = withContext(Dispatchers.IO) { wifiService.getWifiDetails(settings.value.customInterfaceName) }
            _wifiDetails.value = details
            if (details == null || details.localIp.isBlank()) {
                _isCheckingGuard.value = false
                onResult(false, "Keine aktive Netzwerkverbindung.")
                return@launch
            }
            val arp = RootService.readArpTable(_rootStatus.value.isRootGranted, macVendorService)
            _arpTable.value = arp
            val prefix = NetworkScannerService.subnetPrefixOf(details.localIp)
            val netId = KnownNetworksService.networkIdFor(details, prefix)
            val baseline = NetworkGuardService.createBaseline(netId, details, arp)
            store.saveGuardBaselines(guardBaselines.value + (netId to baseline))
            store.saveGuardAlerts(emptyList())
            _lastGuardCheckMs.value = System.currentTimeMillis()
            _isCheckingGuard.value = false
            addLog(
                "GUARD",
                "INFO",
                "Basislinie für ${details.ssid} gespeichert (${arp.size} ARP-Einträge, Gateway-MAC: ${baseline.gatewayMac.ifBlank { "nicht lesbar" }})."
            )
            onResult(true, "Basislinie für ${details.ssid} gespeichert.")
        }
    }

    fun acknowledgeGuardAlert(alertId: String) {
        viewModelScope.launch {
            store.saveGuardAlerts(
                guardAlerts.value.map { if (it.id == alertId) it.copy(acknowledged = true) else it }
            )
        }
    }

    fun clearGuardAlerts() {
        viewModelScope.launch {
            store.saveGuardAlerts(emptyList())
        }
    }

    fun deleteGuardBaseline(networkId: String) {
        viewModelScope.launch {
            store.saveGuardBaselines(guardBaselines.value - networkId)
        }
    }
}
