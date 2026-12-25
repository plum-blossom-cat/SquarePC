package android.view

/** Copying a video frame off a surface: there are no surfaces on the desktop yet. */
object PixelCopy {
    const val SUCCESS = 0
    const val ERROR_UNKNOWN = 1
    const val ERROR_SOURCE_NO_DATA = 3
    fun interface OnPixelCopyFinishedListener { fun onPixelCopyFinished(result: Int) }
    @JvmStatic fun request(source: Surface, dest: android.graphics.Bitmap, listener: OnPixelCopyFinishedListener, handler: android.os.Handler) {
        handler.post { listener.onPixelCopyFinished(ERROR_SOURCE_NO_DATA) }
    }
    @JvmStatic fun request(source: SurfaceView, dest: android.graphics.Bitmap, listener: OnPixelCopyFinishedListener, handler: android.os.Handler) {
        handler.post { listener.onPixelCopyFinished(ERROR_SOURCE_NO_DATA) }
    }
}
