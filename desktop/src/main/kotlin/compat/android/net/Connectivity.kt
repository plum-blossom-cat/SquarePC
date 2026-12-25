// The network on the desktop: one wired connection that is up, unmetered and validated.
package android.net

class Network internal constructor() {
    fun bindSocket(s: java.net.Socket) {}
    fun getAllByName(host: String): Array<java.net.InetAddress> = java.net.InetAddress.getAllByName(host)
    fun getByName(host: String): java.net.InetAddress = java.net.InetAddress.getByName(host)
    val socketFactory: javax.net.SocketFactory get() = javax.net.SocketFactory.getDefault()
    fun openConnection(url: java.net.URL): java.net.URLConnection = url.openConnection()
    override fun toString(): String = "desktop-network"
    companion object { internal val default = Network() }
}

class NetworkCapabilities internal constructor() {
    fun hasTransport(t: Int): Boolean = t == TRANSPORT_ETHERNET
    fun hasCapability(c: Int): Boolean = c == NET_CAPABILITY_INTERNET || c == NET_CAPABILITY_VALIDATED ||
        c == NET_CAPABILITY_NOT_METERED || c == NET_CAPABILITY_NOT_ROAMING || c == NET_CAPABILITY_NOT_VPN
    val linkDownstreamBandwidthKbps: Int get() = 100_000
    val linkUpstreamBandwidthKbps: Int get() = 20_000
    val signalStrength: Int get() = Int.MIN_VALUE
    companion object {
        internal val default = NetworkCapabilities()
        const val TRANSPORT_CELLULAR = 0
        const val TRANSPORT_WIFI = 1
        const val TRANSPORT_BLUETOOTH = 2
        const val TRANSPORT_ETHERNET = 3
        const val TRANSPORT_VPN = 4
        const val TRANSPORT_USB = 8
        const val NET_CAPABILITY_INTERNET = 12
        const val NET_CAPABILITY_NOT_METERED = 11
        const val NET_CAPABILITY_NOT_ROAMING = 18
        const val NET_CAPABILITY_NOT_VPN = 15
        const val NET_CAPABILITY_VALIDATED = 16
        const val NET_CAPABILITY_NOT_SUSPENDED = 21
    }
}

class LinkProperties internal constructor() {
    val interfaceName: String? get() = "ethernet"
    val dnsServers: List<java.net.InetAddress> get() = emptyList()
    val isPrivateDnsActive: Boolean get() = false
}

class NetworkRequest private constructor() {
    class Builder {
        fun addCapability(c: Int): Builder = this
        fun addTransportType(t: Int): Builder = this
        fun removeCapability(c: Int): Builder = this
        fun build(): NetworkRequest = NetworkRequest()
    }
}

class ConnectivityManager {
    open class NetworkCallback {
        open fun onAvailable(network: Network) {}
        open fun onLost(network: Network) {}
        open fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {}
        open fun onLinkPropertiesChanged(network: Network, lp: LinkProperties) {}
        open fun onUnavailable() {}
        open fun onBlockedStatusChanged(network: Network, blocked: Boolean) {}
    }

    val activeNetwork: Network? get() = Network.default
    val isActiveNetworkMetered: Boolean get() = false
    val restrictBackgroundStatus: Int get() = RESTRICT_BACKGROUND_STATUS_DISABLED
    fun getNetworkCapabilities(n: Network?): NetworkCapabilities? = if (n != null) NetworkCapabilities.default else null
    fun getLinkProperties(n: Network?): LinkProperties? = if (n != null) LinkProperties() else null
    fun registerDefaultNetworkCallback(cb: NetworkCallback) { announce(cb) }
    fun registerDefaultNetworkCallback(cb: NetworkCallback, h: android.os.Handler) { announce(cb) }
    fun registerNetworkCallback(r: NetworkRequest, cb: NetworkCallback) { announce(cb) }
    fun registerNetworkCallback(r: NetworkRequest, cb: NetworkCallback, h: android.os.Handler) { announce(cb) }
    fun unregisterNetworkCallback(cb: NetworkCallback) {}
    fun bindProcessToNetwork(n: Network?): Boolean = true

    private fun announce(cb: NetworkCallback) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            cb.onAvailable(Network.default)
            cb.onCapabilitiesChanged(Network.default, NetworkCapabilities.default)
        }
    }

    companion object {
        const val RESTRICT_BACKGROUND_STATUS_DISABLED = 1
        const val CONNECTIVITY_ACTION = "android.net.conn.CONNECTIVITY_CHANGE"
    }
}
