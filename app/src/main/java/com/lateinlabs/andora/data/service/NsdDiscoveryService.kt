package com.lateinlabs.andora.data.service

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.lateinlabs.andora.data.model.NsdDiscoveredService
import java.util.concurrent.ConcurrentLinkedQueue

class NsdDiscoveryService(private val context: Context) {
    private val nsdManager: NsdManager?
        get() = context.getSystemService(Context.NSD_SERVICE) as? NsdManager

    private val wifiManager: WifiManager?
        get() = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private var multicastLock: WifiManager.MulticastLock? = null
    private val listeners = mutableListOf<NsdManager.DiscoveryListener>()
    private val resolveQueue = ConcurrentLinkedQueue<Pair<NsdServiceInfo, (NsdDiscoveredService) -> Unit>>()
    @Volatile
    private var resolving = false

    private val serviceTypes = listOf(
        "_ssh._tcp.",
        "_http._tcp.",
        "_https._tcp.",
        "_ipp._tcp.",
        "_googlecast._tcp.",
        "_airplay._tcp.",
        "_smb._tcp."
    )

    fun start(onFound: (NsdDiscoveredService) -> Unit) {
        stop()
        val mgr = nsdManager ?: return
        runCatching {
            multicastLock = wifiManager?.createMulticastLock("andora_mdns")?.apply {
                setReferenceCounted(true)
                acquire()
            }
        }

        for (serviceType in serviceTypes) {
            val listener = object : NsdManager.DiscoveryListener {
                override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {}
                override fun onDiscoveryStarted(serviceType: String?) {}
                override fun onDiscoveryStopped(serviceType: String?) {}
                override fun onServiceLost(serviceInfo: NsdServiceInfo?) {}
                override fun onServiceFound(serviceInfo: NsdServiceInfo?) {
                    serviceInfo ?: return
                    resolveQueue.add(serviceInfo to onFound)
                    drainQueue(mgr)
                }
            }
            val started = runCatching {
                mgr.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                true
            }.getOrDefault(false)
            if (started) listeners.add(listener)
        }
    }

    @Synchronized
    private fun drainQueue(mgr: NsdManager) {
        if (resolving) return
        val next = resolveQueue.poll() ?: return
        resolving = true
        val (info, onFound) = next
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val cb = object : NsdManager.ServiceInfoCallback {
                override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                    finishResolve(mgr)
                }

                override fun onServiceUpdated(serviceInfo: NsdServiceInfo) {
                    val host = serviceInfo.hostAddresses.firstOrNull()?.hostAddress ?: ""
                    if (host.isNotBlank()) {
                        onFound(
                            NsdDiscoveredService(
                                name = serviceInfo.serviceName.orEmpty(),
                                type = serviceInfo.serviceType.orEmpty(),
                                ip = host,
                                port = serviceInfo.port
                            )
                        )
                    }
                    runCatching { mgr.unregisterServiceInfoCallback(this) }
                    finishResolve(mgr)
                }

                override fun onServiceLost() {
                    runCatching { mgr.unregisterServiceInfoCallback(this) }
                    finishResolve(mgr)
                }

                override fun onServiceInfoCallbackUnregistered() {}
            }
            runCatching {
                mgr.registerServiceInfoCallback(info, context.mainExecutor, cb)
            }.onFailure { finishResolve(mgr) }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                mgr.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {
                        finishResolve(mgr)
                    }

                    override fun onServiceResolved(serviceInfo: NsdServiceInfo?) {
                        val host = serviceInfo?.host?.hostAddress ?: ""
                        if (host.isNotBlank()) {
                            onFound(
                                NsdDiscoveredService(
                                    name = serviceInfo?.serviceName.orEmpty(),
                                    type = serviceInfo?.serviceType.orEmpty(),
                                    ip = host,
                                    port = serviceInfo?.port ?: 0
                                )
                            )
                        }
                        finishResolve(mgr)
                    }
                })
            }.onFailure { finishResolve(mgr) }
        }
    }

    @Synchronized
    private fun finishResolve(mgr: NsdManager) {
        resolving = false
        drainQueue(mgr)
    }

    fun stop() {
        val mgr = nsdManager
        listeners.forEach { l -> runCatching { mgr?.stopServiceDiscovery(l) } }
        listeners.clear()
        resolveQueue.clear()
        resolving = false
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
    }
}
