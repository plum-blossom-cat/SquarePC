// android.webkit names on the desktop. Sign-in pages that need a browser use the
// desktop sign-in flow instead; the cookie store is the one the app keeps itself.
package android.webkit

class CookieManager private constructor() {
    private val cookies = java.util.concurrent.ConcurrentHashMap<String, MutableMap<String, String>>()
    private fun host(url: String) = runCatching { java.net.URI(url).host?.removePrefix(".") }.getOrNull() ?: url
    fun getCookie(url: String): String? {
        val h = host(url)
        val parts = cookies.filterKeys { h == it || h.endsWith(".$it") }.values.flatMap { it.entries }
        return parts.takeIf { it.isNotEmpty() }?.joinToString("; ") { "${it.key}=${it.value}" }
    }
    fun setCookie(url: String, value: String) {
        val pair = value.substringBefore(';')
        val domain = Regex("(?i)domain=([^;]+)").find(value)?.groupValues?.get(1)?.trim()?.removePrefix(".") ?: host(url)
        cookies.getOrPut(domain) { java.util.concurrent.ConcurrentHashMap() }[pair.substringBefore('=').trim()] = pair.substringAfter('=', "").trim()
    }
    fun setCookie(url: String, value: String, callback: ValueCallback<Boolean>?) { setCookie(url, value); callback?.onReceiveValue(true) }
    fun removeAllCookies(callback: ValueCallback<Boolean>?) { cookies.clear(); callback?.onReceiveValue(true) }
    fun removeSessionCookies(callback: ValueCallback<Boolean>?) { callback?.onReceiveValue(true) }
    fun flush() {}
    fun setAcceptCookie(v: Boolean) {}
    fun setAcceptThirdPartyCookies(view: WebView?, v: Boolean) {}
    fun hasCookies(): Boolean = cookies.isNotEmpty()
    companion object {
        private val instance = CookieManager()
        @JvmStatic fun getInstance(): CookieManager = instance
    }
}

fun interface ValueCallback<T> { fun onReceiveValue(value: T) }

open class WebView(context: android.content.Context?) : android.view.View(context) {
    val settings = WebSettings()
    var webViewClient: WebViewClient = WebViewClient()
    var webChromeClient: WebChromeClient? = null
    val url: String? get() = null
    fun loadUrl(url: String) {}
    fun loadUrl(url: String, headers: Map<String, String>) {}
    fun loadDataWithBaseURL(base: String?, data: String, mime: String?, encoding: String?, history: String?) {}
    fun evaluateJavascript(script: String, cb: ValueCallback<String>?) {}
    fun addJavascriptInterface(obj: Any, name: String) {}
    fun removeJavascriptInterface(name: String) {}
    fun canGoBack(): Boolean = false
    fun goBack() {}
    fun reload() {}
    fun stopLoading() {}
    fun destroy() {}
    fun clearCache(includeDiskFiles: Boolean) {}
    fun clearHistory() {}
    fun onPause() {}
    fun onResume() {}
    override fun setBackgroundColor(color: Int) {}
    var layoutParams: android.view.ViewGroup.LayoutParams? = null
    companion object { @JvmStatic fun setWebContentsDebuggingEnabled(v: Boolean) {} }
}

class WebSettings {
    var javaScriptEnabled = false
    var domStorageEnabled = false
    var userAgentString: String? = null
    var mediaPlaybackRequiresUserGesture = true
    var databaseEnabled = false
    var loadWithOverviewMode = false
    var useWideViewPort = false
    var cacheMode = 0
    var javaScriptCanOpenWindowsAutomatically = false
    fun setSupportMultipleWindows(v: Boolean) {}
    fun setSupportZoom(v: Boolean) {}
    companion object { const val LOAD_DEFAULT = -1; const val LOAD_NO_CACHE = 2 }
}

open class WebViewClient {
    open fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = false
    open fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {}
    open fun onPageFinished(view: WebView, url: String?) {}
    open fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {}
}
open class WebChromeClient {
    open fun onProgressChanged(view: WebView, newProgress: Int) {}
    open fun onConsoleMessage(message: ConsoleMessage): Boolean = false
}
interface WebResourceRequest {
    val url: android.net.Uri
    val isForMainFrame: Boolean
    val method: String
    val requestHeaders: Map<String, String>
}
abstract class WebResourceError { abstract val description: CharSequence; abstract val errorCode: Int }
class ConsoleMessage(val message: String) { fun message(): String = message }
annotation class JavascriptInterface
