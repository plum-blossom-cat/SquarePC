// Desktop twin of Stems: the same choice of two models, downloaded once when the
// karaoke or the a cappella is first wanted and checked against their hashes.
// Android downloads its own LiteRT conversions; these are the originals in ONNX.
package dev.lelonio.square.playback.stems

import android.content.Context
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object Stems {
    private const val TAG = "SquareStems"
    private const val KEY_CHOICE = "model"
    private const val SPLEETER = "https://huggingface.co/csukuangfj/sherpa-onnx-spleeter-2stems-fp16/resolve/main/"

    internal class Part(val fileName: String, val url: String, val size: Long, val sha256: String)

    /** The models to choose from, in the settings. */
    enum class Choice(internal vararg val parts: Part) {
        /** KUIELab's MDX-Net vocals model ("kuielab_a_vocals", MIT). */
        QUALITY(
            Part(
                "kuielab_a_vocals.onnx",
                "https://github.com/TRvlvr/model_repo/releases/download/all_public_uvr_models/kuielab_a_vocals.onnx",
                29_703_204L,
                "daba83c2ee1afee9139766ad64c9b6808d6b6f092fff04bed3338be50baac721",
            ),
        ),

        /** Deezer's Spleeter, two stems (MIT), in sherpa-onnx's export. */
        LIGHT(
            Part(
                "spleeter_vocals.fp16.onnx", SPLEETER + "vocals.fp16.onnx", 19_681_017L,
                "24cef84aedcd1fe87c0b743ef3370ad34dc1fabf6c9014d6128a75a538c7b668",
            ),
            Part(
                "spleeter_accompaniment.fp16.onnx", SPLEETER + "accompaniment.fp16.onnx", 19_681_024L,
                "d14cea55793cc531a5875f5f4da08207d1c5ab9292e8e0099a104eecb014fcc0",
            ),
        ),
    }

    enum class State { ABSENT, DOWNLOADING, LOADING, READY, FAILED }

    private val _state = MutableStateFlow(State.ABSENT)
    val state: StateFlow<State> = _state

    private val _progress = MutableStateFlow(0f)
    /** How much of the model is downloaded, 0 to 1. */
    val progress: StateFlow<Float> = _progress

    private val _choice = MutableStateFlow(Choice.QUALITY)
    val choice: StateFlow<Choice> = _choice

    @Volatile private var appContext: Context? = null
    @Volatile private var loaded: Pair<Choice, VocalNet>? = null
    private val lock = Object()
    private var loading: Choice? = null

    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app
        val saved = prefs(app).getString(KEY_CHOICE, null)
        _choice.value = Choice.entries.firstOrNull { it.name == saved } ?: Choice.QUALITY
        // Not loaded here: hundreds of megabytes held, on every start, for an
        // effect most starts never use. See [ready] and [want].
    }

    /**
     * The controls are on screen: a model already downloaded is loaded now, so
     * it is there when they are moved. Nothing is downloaded for looking.
     */
    fun ready() {
        val context = appContext ?: return
        if (_choice.value.parts.all { file(context, it).length() == it.size }) want()
    }

    private fun prefs(context: Context) = context.getSharedPreferences("stems", Context.MODE_PRIVATE)
    private fun file(context: Context, part: Part) = File(File(context.filesDir, "stems"), part.fileName)

    /** Another model chosen: the one in use let go, this one fetched when next wanted. */
    fun choose(choice: Choice) {
        val context = appContext ?: return
        if (choice == _choice.value) return
        prefs(context).edit().putString(KEY_CHOICE, choice.name).apply()
        _choice.value = choice
        val old = synchronized(lock) { loaded.also { loaded = null } }
        _state.value = State.ABSENT
        // Closed once whatever was separating with it has noticed and let go.
        old?.let { (_, net) ->
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ net.close() }, 10_000L)
        }
        // Fetched now only if something is waiting for it.
        if (dev.lelonio.square.playback.AudioEffects.vocalAmount() != 0f) want()
    }

    /** When the last try failed, so a song playing on does not ask again on every packet. */
    @Volatile private var failedAt = 0L

    /** Asked for: downloaded if need be, then loaded, off the caller's thread. */
    fun want() {
        val context = appContext ?: return
        val choice = _choice.value
        if (_state.value == State.FAILED && System.currentTimeMillis() - failedAt < RETRY_MS) return
        synchronized(lock) {
            if (loaded?.first == choice || loading == choice) return
            loading = choice
        }
        Thread({
            try {
                val missing = choice.parts.filter { file(context, it).length() != it.size }
                if (missing.isNotEmpty()) download(context, choice, missing)
                _state.value = State.LOADING
                val files = choice.parts.map { file(context, it) }
                val net: VocalNet = when (choice) {
                    Choice.QUALITY -> MdxNet(files[0])
                    Choice.LIGHT -> SpleeterNet(files[0], files[1])
                }
                synchronized(lock) {
                    if (_choice.value == choice) {
                        loaded = choice to net
                        _state.value = State.READY
                    } else {
                        net.close()
                    }
                }
                android.util.Log.i(TAG, "model ready: $choice")
            } catch (e: Throwable) {
                android.util.Log.w(TAG, "model unavailable: $choice, $e")
                failedAt = System.currentTimeMillis()
                if (_choice.value == choice) _state.value = State.FAILED
            } finally {
                synchronized(lock) { if (loading == choice) loading = null }
            }
        }, "stems-load").apply { isDaemon = true }.start()
    }

    private fun download(context: Context, choice: Choice, missing: List<Part>) {
        _state.value = State.DOWNLOADING
        _progress.value = 0f
        android.util.Log.i(TAG, "downloading $choice")
        val total = missing.sumOf { it.size }.toFloat()
        var got = 0L
        val client = okhttp3.OkHttpClient()
        for (part in missing) {
            val target = file(context, part)
            target.parentFile?.mkdirs()
            val partial = File(target.path + ".part")
            client.newCall(okhttp3.Request.Builder().url(part.url).build()).execute().use { response ->
                check(response.isSuccessful) { "download failed: ${response.code}" }
                val digest = MessageDigest.getInstance("SHA-256")
                response.body!!.byteStream().use { input ->
                    partial.outputStream().use { output ->
                        val buffer = ByteArray(1 shl 16)
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            got += n
                            _progress.value = (got / total).coerceAtMost(1f)
                            digest.update(buffer, 0, n)
                            output.write(buffer, 0, n)
                        }
                    }
                }
                val hash = digest.digest().joinToString("") { "%02x".format(it) }
                if (hash != part.sha256) {
                    partial.delete()
                    error("the model downloaded is not the one expected")
                }
            }
            target.delete()
            check(partial.renameTo(target)) { "could not keep the model" }
        }
    }

    /** The model in use, or null while it is not ready. */
    internal fun current(): VocalNet? = loaded?.second

    /** A separator for one output, or null while the model is not ready. */
    internal fun separator(): StemSeparator? = current()?.let { StemSeparator(it) }

    private const val RETRY_MS = 60_000L
}
