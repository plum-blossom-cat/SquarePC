package androidx.activity.result

import android.content.Intent

abstract class ActivityResultLauncher<I> {
    fun launch(input: I) = launch(input, null)
    abstract fun launch(input: I, options: Any?)
    open fun unregister() {}
}

class ActivityResult(val resultCode: Int, val data: Intent?)

class PickVisualMediaRequest(val mediaType: Any? = null)
