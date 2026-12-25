// android.media.MediaMetadataRetriever on Windows: a file's tags, length and
// picture, read by FFmpeg.
package android.media

import android.content.Context
import android.net.Uri
import dev.lelonio.square.desktop.compat.DesktopFiles
import org.bytedeco.ffmpeg.avformat.AVFormatContext
import org.bytedeco.ffmpeg.avutil.AVDictionary
import org.bytedeco.ffmpeg.global.avformat
import org.bytedeco.ffmpeg.global.avutil
import org.bytedeco.javacpp.BytePointer
import org.bytedeco.javacpp.PointerPointer

class MediaMetadataRetriever : AutoCloseable {
    private var tags: Map<String, String> = emptyMap()
    private var durationMs: Long? = null

    /** The picture in the file, as it is there (JPEG or PNG). */
    var embeddedPicture: ByteArray? = null
        private set

    fun setDataSource(context: Context, uri: Uri) {
        val file = DesktopFiles.fileOf(uri) ?: throw IllegalArgumentException("not a file: $uri")
        setDataSource(file.path)
    }

    fun setDataSource(path: String) {
        val format = AVFormatContext(null)
        val name = BytePointer(path, "UTF-8")
        try {
            // A failed open frees the context itself.
            if (avformat.avformat_open_input(format, name, null, null) < 0) throw IllegalArgumentException("cannot read $path")
            try {
                avformat.avformat_find_stream_info(format, null as PointerPointer<*>?)
                val found = HashMap<String, String>()
                read(format.metadata(), found)
                for (i in 0 until format.nb_streams()) {
                    val stream = format.streams(i)
                    val picture = stream.disposition() and avformat.AV_DISPOSITION_ATTACHED_PIC != 0
                    // Ogg and Opus keep their tags on the stream, not the file.
                    if (!picture && stream.codecpar().codec_type() == avutil.AVMEDIA_TYPE_AUDIO) read(stream.metadata(), found)
                    if (picture && embeddedPicture == null) {
                        val packet = stream.attached_pic()
                        if (packet.size() > 0) embeddedPicture = ByteArray(packet.size()).also { packet.data().get(it) }
                    }
                }
                tags = found
                durationMs = format.duration().takeIf { it > 0 }?.let { it / 1000 }
            } finally {
                avformat.avformat_close_input(format)
            }
        } finally {
            name.close()
        }
    }

    private fun read(from: AVDictionary?, into: MutableMap<String, String>) {
        if (from == null || from.isNull) return
        var entry = avutil.av_dict_iterate(from, null)
        while (entry != null && !entry.isNull) {
            into.putIfAbsent(entry.key().getString("UTF-8").lowercase(), entry.value().getString("UTF-8"))
            entry = avutil.av_dict_iterate(from, entry)
        }
    }

    fun extractMetadata(key: Int): String? = when (key) {
        METADATA_KEY_ALBUM -> tags["album"]
        METADATA_KEY_ARTIST -> tags["artist"]
        METADATA_KEY_TITLE -> tags["title"]
        METADATA_KEY_ALBUMARTIST -> tags["album_artist"] ?: tags["albumartist"]
        METADATA_KEY_DURATION -> durationMs?.toString()
        else -> null
    }

    fun release() {}
    override fun close() = release()

    companion object {
        const val METADATA_KEY_ALBUM = 1
        const val METADATA_KEY_ARTIST = 2
        const val METADATA_KEY_TITLE = 7
        const val METADATA_KEY_DURATION = 9
        const val METADATA_KEY_ALBUMARTIST = 13
    }
}
