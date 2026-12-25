package dev.lelonio.square.desktop.playback

import android.content.Context
import androidx.media3.common.MediaItem
import dev.lelonio.square.backend.youtube.SignedInStreams
import dev.lelonio.square.backend.youtube.SongCounterparts
import dev.lelonio.square.backend.youtube.YouTubeBackend
import dev.lelonio.square.backend.youtube.YouTubeStreams
import okhttp3.OkHttpClient
import okhttp3.Request
import org.bytedeco.javacv.FFmpegFrameGrabber
import java.io.File
import java.io.InputStream
import java.util.concurrent.TimeUnit

/** Where an item's sound comes from. */
sealed interface Source {
    fun grabber(): FFmpegFrameGrabber

    class FileSource(val file: File) : Source {
        override fun grabber() = FFmpegFrameGrabber(file)
    }

    class Stream(val url: String) : Source {
        // maximumSize 0: the stream seeks itself (see RangeStream), nothing is buffered twice.
        override fun grabber() = FFmpegFrameGrabber(Sources.RangeStream(url), 0)
    }
}

object Sources {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun open(context: Context, item: MediaItem): Source {
        val uri = item.localConfiguration?.uri?.toString() ?: item.mediaId
        return when {
            uri.startsWith(YouTubeBackend.TRACK_PREFIX) || uri.startsWith(YouTubeBackend.VIDEO_PREFIX) -> youtube(context, uri)
            uri.startsWith("file:") -> Source.FileSource(File(java.net.URI(uri)))
            File(uri).isFile -> Source.FileSource(File(uri))
            uri.startsWith("spotify:") -> throw UnsupportedOperationException(
                context.getString(dev.lelonio.square.R.string.app_name) + ": Spotify playback is not available on Windows yet",
            )
            else -> throw IllegalArgumentException("nothing plays $uri")
        }
    }

    /**
     * The same choice the Android resolver makes (YouTubePlayerFactory's
     * YouTubeStreamResolver): a kept file first, a video's song where one is
     * known, the best AAC stream, and the account where YouTube wants one.
     */
    private fun youtube(context: Context, uri: String): Source {
        val base = uri.substringBefore('#')
        dev.lelonio.square.download.YouTubeDownloads.fileFor(context, base)?.let { return Source.FileSource(it) }
        YouTubeStreams.ensureNewPipe()
        val songId = YouTubeBackend.videoIdOfUri(base)
        val heard = if (base.startsWith(YouTubeBackend.TRACK_PREFIX) && SongCounterparts.wanted(songId)) {
            runCatching { SongCounterparts.findBlocking(songId) }.getOrNull()?.id
        } else null
        val id = heard ?: songId
        val low = (context.applicationContext as? dev.lelonio.square.SquareApplication)
            ?.preferences?.youtubeQuality?.value == dev.lelonio.square.data.PreferencesStore.YouTubeQuality.LOW
        return try {
            val info = YouTubeStreams.info(id)
            val url = info.audioStreams
                .filter { !it.content.isNullOrEmpty() }
                .sortedWith(
                    compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                        it.format == org.schabi.newpipe.extractor.MediaFormat.M4A
                    }.thenBy { if (low) it.averageBitrate else -it.averageBitrate },
                )
                .firstOrNull()?.content
                ?: error("no audio stream for $id")
            Source.Stream(url)
        } catch (e: Exception) {
            if (!SignedInStreams.needsAccount(e)) throw e
            Source.Stream(SignedInStreams.url(context, id, SignedInStreams.Kind.AUDIO, low))
        }
    }

    /**
     * A YouTube stream read a piece at a time, as the Android app's
     * ChunkedDataSource does: one long request is held back after a few seconds,
     * short ones are not. Seeks move the next request; FFmpeg seeks through
     * mark/reset/skip.
     */
    internal class RangeStream(private val url: String) : InputStream() {
        private var pos = 0L
        private var mark = 0L
        private var total = -1L
        private var body: InputStream? = null
        private var pieceLeft = 0L

        private fun openPiece(): Boolean {
            if (total in 0..pos) return false
            val end = pos + CHUNK - 1
            val req = Request.Builder().url(url).header("Range", "bytes=$pos-$end").build()
            val resp = http.newCall(req).execute()
            if (resp.code == 416) { resp.close(); total = pos; return false }
            if (!resp.isSuccessful) { val c = resp.code; resp.close(); throw java.io.IOException("HTTP $c") }
            resp.header("Content-Range")?.substringAfter('/')?.toLongOrNull()?.let { total = it }
            val length = resp.body?.contentLength()?.takeIf { it >= 0 } ?: CHUNK
            if (resp.code == 200) total = length
            body = resp.body!!.byteStream()
            pieceLeft = length
            return true
        }

        override fun read(): Int {
            val one = ByteArray(1)
            return if (read(one, 0, 1) <= 0) -1 else one[0].toInt() and 0xff
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            while (true) {
                if (body == null || pieceLeft <= 0) {
                    closeBody()
                    if (!openPiece()) return -1
                }
                val n = body!!.read(b, off, minOf(len.toLong(), pieceLeft).toInt())
                if (n < 0) { pieceLeft = 0; continue }
                pos += n; pieceLeft -= n
                return n
            }
        }

        override fun skip(n: Long): Long { if (n <= 0) return 0; pos += n; closeBody(); return n }
        override fun markSupported() = true
        override fun mark(readlimit: Int) { mark = pos }
        override fun reset() { pos = mark; closeBody() }
        override fun available(): Int = 0
        override fun close() = closeBody()
        private fun closeBody() { runCatching { body?.close() }; body = null; pieceLeft = 0 }

        companion object { const val CHUNK = 512L * 1024 }
    }
}
