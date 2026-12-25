// Desktop twin of VocalNet (and of VocalModel): the same two models, run by
// ONNX Runtime on the processor. Android runs its own conversions of them with
// LiteRT, which has no Windows build. The blocks, the layouts and the masks are
// the Android app's; see its comments for why each is as it is.
package dev.lelonio.square.playback.stems

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.FloatBuffer

/** Frames go in and come out as four planes of [bins]: left real, left imaginary, right real, right imaginary. */
internal interface VocalNet {
    val nFft: Int
    val hop: Int
    val bins: Int
    val core: Int
    val context: Int
    val block: Int get() = core + 2 * context

    /** The vocals in [frames], laid out the same; null if the model failed. */
    fun vocals(frames: FloatArray): FloatArray?

    fun close() {}
}

/** One ONNX model, with its time axis set to the block it is to be run on. */
internal class OnnxModel(file: File, block: Int, timeAxis: Int) {
    private val session: OrtSession
    private val input: String
    private var closed = false

    init {
        val options = OrtSession.SessionOptions().apply {
            // Some of the processor, not all: the window and the decoder share it.
            setIntraOpNumThreads((Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4))
            // Blocks come seconds apart; the threads sleep in between.
            addConfigEntry("session.intra_op.allow_spinning", "0")
        }
        session = OrtEnvironment.getEnvironment()
            .createSession(OnnxShape.withTime(file.readBytes(), block, timeAxis), options)
        input = session.inputNames.first()
    }

    @Synchronized
    fun run(values: FloatArray, vararg shape: Long): FloatArray {
        check(!closed) { "model closed" }
        OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), FloatBuffer.wrap(values), shape).use { tensor ->
            session.run(mapOf(input to tensor)).use { result ->
                val out = (result[0] as OnnxTensor).floatBuffer
                return FloatArray(out.remaining()).also(out::get)
            }
        }
    }

    @Synchronized
    fun close() {
        if (!closed) session.close()
        closed = true
    }
}

/**
 * Both models were published for stretches of 512 frames, twelve seconds of
 * music at a time, which is how far behind the song the sound would run. Nothing
 * in them depends on it (they are convolutional in time): it is only written in
 * the shapes the file declares, and is rewritten there, in place, to the block.
 */
internal object OnnxShape {
    private const val PUBLISHED = 512L

    fun withTime(model: ByteArray, frames: Int, axis: Int): ByteArray {
        require(frames in 1 until (1 shl 14))
        val out = model.copyOf()
        var changed = 0
        // ModelProto.graph, then its input, output and value_info.
        each(out, 0, out.size, 7) { graph, graphEnd ->
            for (field in intArrayOf(11, 12, 13)) each(out, graph, graphEnd, field) { info, infoEnd ->
                // ValueInfo.type, .tensor_type, .shape, then its dims in order.
                each(out, info, infoEnd, 2) { type, typeEnd ->
                    each(out, type, typeEnd, 1) { tensor, tensorEnd ->
                        each(out, tensor, tensorEnd, 2) { shape, shapeEnd ->
                            var at = 0
                            each(out, shape, shapeEnd, 1) { dim, dimEnd ->
                                // dim_value 512 is two bytes, and stays two.
                                if (at++ == axis && dimEnd - dim == 3 && out[dim].toInt() == 0x08 &&
                                    varint(out, dim + 1).first == PUBLISHED
                                ) {
                                    out[dim + 1] = (0x80 or (frames and 0x7f)).toByte()
                                    out[dim + 2] = (frames shr 7).toByte()
                                    changed++
                                }
                            }
                        }
                    }
                }
            }
        }
        check(changed >= 2) { "not the model expected: its time axis was not found" }
        return out
    }

    /** Every length-delimited [field] of the message in [from, until). */
    private inline fun each(b: ByteArray, from: Int, until: Int, field: Int, body: (Int, Int) -> Unit) {
        var i = from
        while (i < until) {
            val (key, afterKey) = varint(b, i)
            i = afterKey
            when ((key and 7).toInt()) {
                0 -> i = varint(b, i).second
                1 -> i += 8
                5 -> i += 4
                2 -> {
                    val (length, start) = varint(b, i)
                    i = start + length.toInt()
                    if ((key ushr 3).toInt() == field) body(start, i)
                }
                else -> error("not an ONNX model")
            }
        }
    }

    private fun varint(b: ByteArray, from: Int): Pair<Long, Int> {
        var value = 0L
        var shift = 0
        var i = from
        while (true) {
            val byte = b[i++].toInt()
            value = value or ((byte and 0x7f).toLong() shl shift)
            if (byte and 0x80 == 0) return value to i
            shift += 7
        }
    }
}

/** KUIELab's MDX-Net: the better separation. */
internal class MdxNet(file: File) : VocalNet {
    override val nFft = 6144
    override val hop = 1024
    override val bins = 2048
    override val core = 88
    override val context = 4

    private val model = OnnxModel(file, block, timeAxis = 3)
    private val packed = FloatArray(4 * bins * block)
    private val planar = FloatArray(4 * bins * block)

    override fun vocals(frames: FloatArray): FloatArray? = try {
        // The model's layout: the four parts, then bin, then frame.
        for (c in 0 until 4) for (t in 0 until block) {
            val from = (t * 4 + c) * bins
            for (f in 0 until bins) packed[(c * bins + f) * block + t] = frames[from + f]
        }
        val out = model.run(packed, 1, 4, bins.toLong(), block.toLong())
        for (c in 0 until 4) for (t in 0 until block) {
            val to = (t * 4 + c) * bins
            for (f in 0 until bins) planar[to + f] = out[(c * bins + f) * block + t]
        }
        planar
    } catch (e: Throwable) {
        android.util.Log.w("SquareStems", "mdx-net failed: $e")
        null
    }

    override fun close() = model.close()
}

/** Deezer's Spleeter, two stems: a fraction of the work, and more of the band left in the voice. */
internal class SpleeterNet(voiceFile: File, bandFile: File) : VocalNet {
    override val nFft = 4096
    override val hop = 1024
    override val bins = 2048
    override val core = 96
    override val context = 16

    private val voice = OnnxModel(voiceFile, block, timeAxis = 2)
    private val band = OnnxModel(bandFile, block, timeAxis = 2)

    /** Channel, then frame, then bin, as both models take and give it. */
    private val magnitude = FloatArray(2 * block * MODEL_BINS)
    private val planar = FloatArray(4 * bins * block)

    override fun vocals(frames: FloatArray): FloatArray? = try {
        for (c in 0 until 2) for (t in 0 until block) {
            val re = (t * 4 + 2 * c) * bins
            val im = re + bins
            val to = (c * block + t) * MODEL_BINS
            for (f in 0 until MODEL_BINS) {
                val a = frames[re + f]
                val b = frames[im + f]
                magnitude[to + f] = kotlin.math.sqrt(a * a + b * b)
            }
        }
        val v = voice.run(magnitude, 2, 1, block.toLong(), MODEL_BINS.toLong())
        val a = band.run(magnitude, 2, 1, block.toLong(), MODEL_BINS.toLong())
        for (c in 0 until 2) for (t in 0 until block) {
            val re = (t * 4 + 2 * c) * bins
            val im = re + bins
            val from = (c * block + t) * MODEL_BINS
            var top = 0f
            for (f in 0 until MODEL_BINS) {
                val vv = v[from + f] * v[from + f]
                val aa = a[from + f] * a[from + f]
                val mask = (vv + EPSILON / 2) / (vv + aa + EPSILON)
                if (f >= MODEL_BINS - TOP_BINS) top += mask
                planar[re + f] = frames[re + f] * mask
                planar[im + f] = frames[im + f] * mask
            }
            top /= TOP_BINS
            for (f in MODEL_BINS until bins) {
                planar[re + f] = frames[re + f] * top
                planar[im + f] = frames[im + f] * top
            }
        }
        planar
    } catch (e: Throwable) {
        android.util.Log.w("SquareStems", "spleeter failed: $e")
        null
    }

    override fun close() {
        voice.close()
        band.close()
    }

    private companion object {
        const val EPSILON = 1e-10f
        const val MODEL_BINS = 1024
        const val TOP_BINS = 128
    }
}
