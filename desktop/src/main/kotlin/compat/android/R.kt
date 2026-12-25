// The few framework resources the app names (android.R.*).
package android

object R {
    object string {
        const val ok = 0x0104000a
        const val cancel = 0x01040000
        const val yes = 0x01040013
        const val no = 0x01040009
        const val copy = 0x01040001
    }
    object color {
        const val system_accent1_400 = 0x0106002b
        const val white = 0x0106000b
        const val black = 0x0106000c
        const val transparent = 0x0106000d
    }
    object drawable {
        const val stat_sys_download = 0x01080081
        const val stat_notify_sync = 0x01080074
        const val ic_media_play = 0x01080023
        const val ic_media_pause = 0x01080022
    }
}

object Manifest {
    object permission {
        const val READ_MEDIA_AUDIO = "android.permission.READ_MEDIA_AUDIO"
        const val READ_EXTERNAL_STORAGE = "android.permission.READ_EXTERNAL_STORAGE"
        const val POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"
        const val RECORD_AUDIO = "android.permission.RECORD_AUDIO"
        const val READ_MEDIA_VIDEO = "android.permission.READ_MEDIA_VIDEO"
        const val READ_MEDIA_IMAGES = "android.permission.READ_MEDIA_IMAGES"
        const val INTERNET = "android.permission.INTERNET"
    }
}
