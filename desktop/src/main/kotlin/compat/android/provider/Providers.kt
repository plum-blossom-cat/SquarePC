package android.provider

import android.content.ContentResolver
import android.net.Uri

object MediaStore {
    const val VOLUME_EXTERNAL = "external"
    const val VOLUME_EXTERNAL_PRIMARY = "external_primary"
    const val UNKNOWN_STRING = "<unknown>"
    const val AUTHORITY = "media"
    object Audio {
        object Media {
            @JvmField val EXTERNAL_CONTENT_URI: Uri = Uri.parse("content://media/external/audio/media")
            @JvmField val INTERNAL_CONTENT_URI: Uri = Uri.parse("content://media/internal/audio/media")
            @JvmStatic fun getContentUri(volume: String): Uri = Uri.parse("content://media/$volume/audio/media")
            const val _ID = "_id"
            const val TITLE = "title"
            const val ARTIST = "artist"
            const val ALBUM = "album"
            const val ALBUM_ID = "album_id"
            const val ALBUM_ARTIST = "album_artist"
            const val DURATION = "duration"
            const val DATA = "_data"
            const val DATE_ADDED = "date_added"
            const val DATE_MODIFIED = "date_modified"
            const val DISPLAY_NAME = "_display_name"
            const val MIME_TYPE = "mime_type"
            const val SIZE = "_size"
            const val TRACK = "track"
            const val YEAR = "year"
            const val IS_MUSIC = "is_music"
            const val IS_PODCAST = "is_podcast"
            const val IS_RECORDING = "is_recording"
            const val IS_ALARM = "is_alarm"
            const val IS_NOTIFICATION = "is_notification"
            const val IS_RINGTONE = "is_ringtone"
            const val IS_AUDIOBOOK = "is_audiobook"
            const val IS_PENDING = "is_pending"
            const val RELATIVE_PATH = "relative_path"
            const val BUCKET_DISPLAY_NAME = "bucket_display_name"
        }
    }
    object Images { object Media { @JvmField val EXTERNAL_CONTENT_URI: Uri = Uri.parse("content://media/external/images/media") } }
    object MediaColumns {
        const val _ID = "_id"
        const val DISPLAY_NAME = "_display_name"
        const val RELATIVE_PATH = "relative_path"
        const val MIME_TYPE = "mime_type"
        const val IS_PENDING = "is_pending"
        const val DATA = "_data"
    }
    object Downloads { @JvmField val EXTERNAL_CONTENT_URI: Uri = Uri.parse("content://media/external/downloads") }
}

object Settings {
    const val ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS = "android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS"
    const val ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS = "android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"
    const val ACTION_APPLICATION_DETAILS_SETTINGS = "android.settings.APPLICATION_DETAILS_SETTINGS"
    const val ACTION_APP_NOTIFICATION_SETTINGS = "android.settings.APP_NOTIFICATION_SETTINGS"
    const val ACTION_MANAGE_UNKNOWN_APP_SOURCES = "android.settings.MANAGE_UNKNOWN_APP_SOURCES"
    const val ACTION_SOUND_SETTINGS = "android.settings.SOUND_SETTINGS"
    const val ACTION_APP_OPEN_BY_DEFAULT_SETTINGS = "android.settings.APP_OPEN_BY_DEFAULT_SETTINGS"
    const val ACTION_APP_LOCALE_SETTINGS = "android.settings.APP_LOCALE_SETTINGS"
    const val ACTION_WIFI_SETTINGS = "android.settings.WIFI_SETTINGS"
    const val EXTRA_APP_PACKAGE = "android.provider.extra.APP_PACKAGE"
    object Global {
        const val DEVICE_NAME = "device_name"
        @JvmStatic fun getString(r: ContentResolver?, name: String): String? = if (name == DEVICE_NAME) deviceName() else null
        @JvmStatic fun getInt(r: ContentResolver?, name: String, def: Int): Int = def
        @JvmStatic fun getFloat(r: ContentResolver?, name: String, def: Float): Float = def
    }
    object Secure {
        const val ANDROID_ID = "android_id"
        @JvmStatic fun getString(r: ContentResolver?, name: String): String? = if (name == ANDROID_ID) machineId() else null
    }
    object System {
        @JvmStatic fun getString(r: ContentResolver?, name: String): String? = if (name == "device_name") deviceName() else null
        @JvmStatic fun getInt(r: ContentResolver?, name: String, def: Int): Int = def
        @JvmStatic fun getFloat(r: ContentResolver?, name: String, def: Float): Float = def
    }
    internal fun deviceName(): String = java.lang.System.getenv("COMPUTERNAME") ?: runCatching { java.net.InetAddress.getLocalHost().hostName }.getOrDefault("Windows PC")
    internal fun machineId(): String = java.util.UUID.nameUUIDFromBytes((deviceName() + java.lang.System.getProperty("user.name")).toByteArray()).toString().replace("-", "").take(16)
}

object DocumentsContract {
    const val EXTRA_INITIAL_URI = "android.provider.extra.INITIAL_URI"
    @JvmStatic fun getTreeDocumentId(uri: Uri): String = uri.path ?: ""
    @JvmStatic fun getDocumentId(uri: Uri): String = uri.path ?: ""
    @JvmStatic fun buildDocumentUriUsingTree(tree: Uri, documentId: String): Uri = tree
    @JvmStatic fun buildChildDocumentsUriUsingTree(tree: Uri, parentDocumentId: String): Uri = tree
    object Document {
        const val COLUMN_DOCUMENT_ID = "document_id"
        const val COLUMN_DISPLAY_NAME = "_display_name"
        const val COLUMN_MIME_TYPE = "mime_type"
        const val COLUMN_SIZE = "_size"
        const val COLUMN_LAST_MODIFIED = "last_modified"
        const val MIME_TYPE_DIR = "vnd.android.document/directory"
    }
}

object OpenableColumns {
    const val DISPLAY_NAME = "_display_name"
    const val SIZE = "_size"
}
