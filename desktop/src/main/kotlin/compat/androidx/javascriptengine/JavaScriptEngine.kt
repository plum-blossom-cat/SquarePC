// androidx.javascriptengine on the desktop: each isolate is a QuickJS engine of
// its own, run on one thread (quickjs-kt), answering with the result as a string
// as the WebView sandbox does.
package androidx.javascriptengine

import android.content.Context
import com.dokar.quickjs.QuickJs
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.concurrent.Executors

class IsolateStartupParameters {
    var maxHeapSizeBytes: Long = 0
    var maxEvaluationReturnSizeBytes: Int = 0
}

class JavaScriptSandbox private constructor() : AutoCloseable {
    fun isFeatureSupported(feature: String): Boolean = true
    fun createIsolate(): JavaScriptIsolate = JavaScriptIsolate(IsolateStartupParameters())
    fun createIsolate(parameters: IsolateStartupParameters): JavaScriptIsolate = JavaScriptIsolate(parameters)
    override fun close() {}

    companion object {
        const val JS_FEATURE_ISOLATE_TERMINATION = "JS_FEATURE_ISOLATE_TERMINATION"
        const val JS_FEATURE_PROMISE_RETURN = "JS_FEATURE_PROMISE_RETURN"
        const val JS_FEATURE_PROVIDE_CONSUME_ARRAY_BUFFER = "JS_FEATURE_PROVIDE_CONSUME_ARRAY_BUFFER"
        const val JS_FEATURE_WASM_COMPILATION = "JS_FEATURE_WASM_COMPILATION"
        const val JS_FEATURE_ISOLATE_MAX_HEAP_SIZE = "JS_FEATURE_ISOLATE_MAX_HEAP_SIZE"
        const val JS_FEATURE_EVALUATE_WITHOUT_TRANSACTION_LIMIT = "JS_FEATURE_EVALUATE_WITHOUT_TRANSACTION_LIMIT"
        const val JS_FEATURE_CONSOLE_MESSAGING = "JS_FEATURE_CONSOLE_MESSAGING"
        const val JS_FEATURE_ISOLATE_CLIENT = "JS_FEATURE_ISOLATE_CLIENT"
        const val JS_FEATURE_EVALUATE_FROM_FD = "JS_FEATURE_EVALUATE_FROM_FD"
        @JvmStatic fun isSupported(): Boolean = true
        @JvmStatic fun createConnectedInstanceAsync(context: Context): ListenableFuture<JavaScriptSandbox> =
            Futures.immediateFuture(JavaScriptSandbox())
    }
}

class JavaScriptIsolate internal constructor(parameters: IsolateStartupParameters) : AutoCloseable {
    private val executor = Executors.newSingleThreadExecutor { Thread(it, "quickjs").apply { isDaemon = true } }
    private val dispatcher = executor.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val js: QuickJs = runBlocking(dispatcher) { QuickJs.create(dispatcher) }

    init {
        if (parameters.maxHeapSizeBytes > 0) runCatching { js.memoryLimit = parameters.maxHeapSizeBytes }
    }

    fun evaluateJavaScriptAsync(code: String): ListenableFuture<String> {
        val out = SettableFuture.create<String>()
        scope.launch {
            runCatching { js.evaluate<Any?>(code) }
                .onSuccess { out.set(it?.toString() ?: "") }
                .onFailure { out.setException(JavaScriptException(it.message ?: it.toString())) }
        }
        return out
    }

    fun setConsoleCallback(cb: Any?) {}
    fun clearConsoleCallback() {}

    override fun close() {
        scope.launch { runCatching { js.close() } }.invokeOnCompletion { executor.shutdown() }
    }
}

open class JavaScriptException(message: String) : Exception(message)
class EvaluationFailedException(message: String) : JavaScriptException(message)
class IsolateTerminatedException(message: String = "isolate terminated") : JavaScriptException(message)
class SandboxDeadException(message: String = "sandbox dead") : JavaScriptException(message)
class MemoryLimitExceededException(message: String = "memory limit") : JavaScriptException(message)
