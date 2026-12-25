// Network service discovery (mDNS). Not yet on the desktop: registering and
// discovering report failure, which the app already handles.
package android.net.nsd


class NsdManager {
    interface RegistrationListener {
        fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int)
        fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int)
        fun onServiceRegistered(info: NsdServiceInfo)
        fun onServiceUnregistered(info: NsdServiceInfo)
    }
    interface DiscoveryListener {
        fun onStartDiscoveryFailed(serviceType: String, errorCode: Int)
        fun onStopDiscoveryFailed(serviceType: String, errorCode: Int)
        fun onDiscoveryStarted(serviceType: String)
        fun onDiscoveryStopped(serviceType: String)
        fun onServiceFound(info: NsdServiceInfo)
        fun onServiceLost(info: NsdServiceInfo)
    }
    interface ResolveListener {
        fun onResolveFailed(info: NsdServiceInfo, errorCode: Int)
        fun onServiceResolved(info: NsdServiceInfo)
    }
    fun registerService(info: NsdServiceInfo, protocol: Int, l: RegistrationListener) { l.onRegistrationFailed(info, FAILURE_INTERNAL_ERROR) }
    fun unregisterService(l: RegistrationListener) {}
    fun discoverServices(type: String, protocol: Int, l: DiscoveryListener) { l.onStartDiscoveryFailed(type, FAILURE_INTERNAL_ERROR) }
    fun stopServiceDiscovery(l: DiscoveryListener) {}
    fun resolveService(info: NsdServiceInfo, l: ResolveListener) { l.onResolveFailed(info, FAILURE_INTERNAL_ERROR) }
    companion object {
        const val PROTOCOL_DNS_SD = 1
        const val FAILURE_INTERNAL_ERROR = 0
        const val FAILURE_ALREADY_ACTIVE = 3
        const val FAILURE_MAX_LIMIT = 4
    }
}
