// Android's message loop on the desktop: the main looper is the Swing event
// thread (Compose for Desktop's own UI thread); any other looper is a thread
// of its own with a scheduled executor.
package android.os

import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import javax.swing.SwingUtilities

class Looper private constructor(internal val executor: ScheduledExecutorService?, val thread: Thread) {
    internal fun post(delayMs: Long, r: Runnable) {
        if (executor == null) {
            if (delayMs <= 0) SwingUtilities.invokeLater(r)
            else MAIN_TIMER.schedule({ SwingUtilities.invokeLater(r) }, delayMs, TimeUnit.MILLISECONDS)
        } else {
            if (delayMs <= 0) executor.execute(r) else executor.schedule(r, delayMs, TimeUnit.MILLISECONDS)
        }
    }

    fun isCurrentThread(): Boolean = Thread.currentThread() === thread || (executor == null && SwingUtilities.isEventDispatchThread())
    fun quit() { executor?.shutdownNow() }
    fun quitSafely() { executor?.shutdown() }
    fun getQueue(): MessageQueue = MessageQueue()

    companion object {
        private val MAIN_TIMER = Executors.newSingleThreadScheduledExecutor { Thread(it, "main-looper-timer").apply { isDaemon = true } }
        private val main: Looper by lazy {
            var t: Thread? = null
            if (SwingUtilities.isEventDispatchThread()) t = Thread.currentThread()
            else SwingUtilities.invokeAndWait { t = Thread.currentThread() }
            Looper(null, t!!)
        }
        private val current = ThreadLocal<Looper?>()

        @JvmStatic fun getMainLooper(): Looper = main
        @JvmStatic fun myLooper(): Looper? = current.get() ?: if (SwingUtilities.isEventDispatchThread()) main else null
        @JvmStatic fun prepare() {}
        @JvmStatic fun loop() {}

        internal fun newThread(name: String): Looper {
            var looper: Looper? = null
            val latch = java.util.concurrent.CountDownLatch(1)
            val exec = Executors.newSingleThreadScheduledExecutor { r ->
                Thread(r, name).apply { isDaemon = true }
            }
            exec.execute {
                looper = Looper(exec, Thread.currentThread())
                current.set(looper)
                latch.countDown()
            }
            latch.await()
            return looper!!
        }
    }
}

class MessageQueue {
    fun interface IdleHandler { fun queueIdle(): Boolean }
    fun addIdleHandler(h: IdleHandler) {}
    fun removeIdleHandler(h: IdleHandler) {}
}

open class HandlerThread(name: String, priority: Int = 0) : Thread(name) {
    @Volatile private var started: Looper? = null
    override fun start() { started = Looper.newThread(name) }
    val looper: Looper get() = started ?: Looper.newThread(name).also { started = it }
    val threadId: Int get() = id.toInt()
    fun quit(): Boolean { started?.quit(); return true }
    fun quitSafely(): Boolean { started?.quitSafely(); return true }
}

class Message {
    @JvmField var what: Int = 0
    @JvmField var arg1: Int = 0
    @JvmField var arg2: Int = 0
    @JvmField var obj: Any? = null
    @JvmField internal var target: Handler? = null
    internal var callback: Runnable? = null
    fun sendToTarget() { target?.sendMessage(this) }
    fun getTarget(): Handler? = target
    fun recycle() {}
    companion object {
        @JvmStatic fun obtain(): Message = Message()
        @JvmStatic fun obtain(h: Handler?, what: Int): Message = Message().also { it.target = h; it.what = what }
        @JvmStatic fun obtain(h: Handler?, what: Int, obj: Any?): Message = obtain(h, what).also { it.obj = obj }
        @JvmStatic fun obtain(h: Handler?, what: Int, arg1: Int, arg2: Int): Message = obtain(h, what).also { it.arg1 = arg1; it.arg2 = arg2 }
        @JvmStatic fun obtain(h: Handler?, what: Int, arg1: Int, arg2: Int, obj: Any?): Message = obtain(h, what, arg1, arg2).also { it.obj = obj }
    }
}

open class Handler @JvmOverloads constructor(looper: Looper? = null, private val callback: Callback? = null) {
    fun interface Callback { fun handleMessage(msg: Message): Boolean }

    constructor(callback: Callback?) : this(null, callback)

    private val loop: Looper = looper ?: Looper.myLooper() ?: Looper.getMainLooper()
    /**
     * One per post, compared by identity. A Pair compared equal to a later post
     * of the same Runnable, so a timer left over from a removed post ran the new
     * one at the old time: the player's stall watch fired on every progress
     * report, and each false "buffer ran dry" lowered the streaming quality.
     */
    private class Pending(val first: Any?, val second: Runnable)
    private val pending = java.util.Collections.synchronizedList(mutableListOf<Pending>())

    val looper: Looper get() = loop

    open fun handleMessage(msg: Message) {}

    fun dispatchMessage(msg: Message) {
        val cb = msg.callback
        if (cb != null) { cb.run(); return }
        if (callback?.handleMessage(msg) == true) return
        handleMessage(msg)
    }

    private fun schedule(token: Any?, delay: Long, r: Runnable): Boolean {
        val entry = Pending(token, r)
        pending.add(entry)
        loop.post(delay) { if (pending.removeIf { it === entry }) r.run() }
        return true
    }

    fun post(r: Runnable): Boolean = schedule(r, 0, r)
    fun postDelayed(r: Runnable, delayMillis: Long): Boolean = schedule(r, delayMillis, r)
    fun postDelayed(r: Runnable, token: Any?, delayMillis: Long): Boolean = schedule(token, delayMillis, r)
    fun postAtFrontOfQueue(r: Runnable): Boolean = post(r)
    fun postAtTime(r: Runnable, uptimeMillis: Long): Boolean = postDelayed(r, uptimeMillis - SystemClock.uptimeMillis())
    fun postAtTime(r: Runnable, token: Any?, uptimeMillis: Long): Boolean = postDelayed(r, token, uptimeMillis - SystemClock.uptimeMillis())
    fun removeCallbacks(r: Runnable) { pending.removeAll { it.second === r } }
    fun removeCallbacks(r: Runnable, token: Any?) { pending.removeAll { it.second === r && (token == null || it.first === token) } }
    fun removeCallbacksAndMessages(token: Any?) { if (token == null) pending.clear() else pending.removeAll { it.first === token } }
    fun hasCallbacks(r: Runnable): Boolean = pending.any { it.second === r }

    fun obtainMessage(): Message = Message.obtain(this, 0)
    fun obtainMessage(what: Int): Message = Message.obtain(this, what)
    fun obtainMessage(what: Int, obj: Any?): Message = Message.obtain(this, what, obj)
    fun obtainMessage(what: Int, arg1: Int, arg2: Int): Message = Message.obtain(this, what, arg1, arg2)
    fun obtainMessage(what: Int, arg1: Int, arg2: Int, obj: Any?): Message = Message.obtain(this, what, arg1, arg2, obj)

    fun sendMessage(msg: Message): Boolean = sendMessageDelayed(msg, 0)
    fun sendMessageDelayed(msg: Message, delayMillis: Long): Boolean {
        msg.target = this
        return schedule(msg, delayMillis) { dispatchMessage(msg) }.also { whats.add(msg.what) }
    }
    fun sendMessageAtTime(msg: Message, uptimeMillis: Long): Boolean = sendMessageDelayed(msg, uptimeMillis - SystemClock.uptimeMillis())
    fun sendMessageAtFrontOfQueue(msg: Message): Boolean = sendMessage(msg)
    fun sendEmptyMessage(what: Int): Boolean = sendMessage(Message.obtain(this, what))
    fun sendEmptyMessageDelayed(what: Int, delayMillis: Long): Boolean = sendMessageDelayed(Message.obtain(this, what), delayMillis)
    fun sendEmptyMessageAtTime(what: Int, uptimeMillis: Long): Boolean = sendMessageAtTime(Message.obtain(this, what), uptimeMillis)
    private val whats = java.util.Collections.synchronizedList(mutableListOf<Int>())
    fun hasMessages(what: Int): Boolean = pending.any { (it.first as? Message)?.what == what }
    fun hasMessages(what: Int, obj: Any?): Boolean = pending.any { (it.first as? Message)?.let { m -> m.what == what && m.obj === obj } == true }
    fun removeMessages(what: Int) { pending.removeAll { (it.first as? Message)?.what == what } }
    fun removeMessages(what: Int, obj: Any?) { pending.removeAll { (it.first as? Message)?.let { m -> m.what == what && (obj == null || m.obj === obj) } == true } }

    companion object {
        @JvmStatic fun createAsync(looper: Looper): Handler = Handler(looper)
        @JvmStatic fun createAsync(looper: Looper, callback: Callback): Handler = Handler(looper, callback)
    }
}
