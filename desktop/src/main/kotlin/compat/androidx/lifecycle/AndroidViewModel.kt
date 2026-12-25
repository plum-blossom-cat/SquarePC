package androidx.lifecycle

import android.app.Application

/** lifecycle's Android-only ViewModel with an Application. */
open class AndroidViewModel(private val application: Application) : ViewModel() {
    @Suppress("UNCHECKED_CAST")
    fun <T : Application> getApplication(): T = application as T
}
