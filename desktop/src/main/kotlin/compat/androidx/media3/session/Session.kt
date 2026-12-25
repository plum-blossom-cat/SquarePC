// media3-session names the UI checks against. On the desktop the UI holds the
// player itself, never a controller of a service.
package androidx.media3.session

import android.os.Bundle
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class SessionCommand(val customAction: String, val customExtras: Bundle)

class SessionResult(val resultCode: Int) {
    companion object { const val RESULT_SUCCESS = 0; const val RESULT_ERROR_NOT_SUPPORTED = -6 }
}

abstract class MediaController private constructor() : androidx.media3.common.Player {
    fun sendCustomCommand(command: SessionCommand, args: Bundle): ListenableFuture<SessionResult> =
        Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
}
