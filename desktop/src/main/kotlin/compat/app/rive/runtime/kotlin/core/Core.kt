package app.rive.runtime.kotlin.core

object Rive {
    fun init(context: android.content.Context) { throw UnsupportedOperationException("Rive is not available on the desktop") }
    val defaultRendererType: RendererType get() = RendererType.Rive
}
enum class RendererType { Rive, Canvas }
enum class Fit { FILL, CONTAIN, COVER, FIT_WIDTH, FIT_HEIGHT, NONE, SCALE_DOWN, LAYOUT }
enum class Alignment { TOP_LEFT, TOP_CENTER, TOP_RIGHT, CENTER_LEFT, CENTER, CENTER_RIGHT, BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT }
enum class Loop { ONESHOT, LOOP, PINGPONG, AUTO, NONE }
open class FileAsset { val name: String get() = ""; fun decode(bytes: ByteArray): Boolean = false }
abstract class FileAssetLoader { abstract fun loadContents(asset: FileAsset, inBandBytes: ByteArray): Boolean }
class File(bytes: ByteArray, rendererType: RendererType = RendererType.Rive, loader: FileAssetLoader? = null) {
    init { throw UnsupportedOperationException("Rive is not available on the desktop") }
    fun release() {}
}
