package android.net

/** What Android counts of an app's network use; Windows is not asked. */
object TrafficStats {
    const val UNSUPPORTED = -1L
    @JvmStatic fun getUidRxBytes(uid: Int): Long = UNSUPPORTED
}
