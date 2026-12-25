// androidx.activity's Compose pieces on the desktop: back goes to a dispatcher the
// window drives (Escape, the mouse's back button), and the document and image
// pickers are the Windows file dialogs.
package androidx.activity.compose

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.launch

/** Who handles "back": the innermost enabled handler, as on Android. */
object DesktopBack {
    internal class Entry(var enabled: Boolean, var onBack: () -> Unit)
    private val stack = ArrayList<Entry>()
    internal fun add(e: Entry) = synchronized(stack) { stack.add(e) }
    internal fun remove(e: Entry) = synchronized(stack) { stack.remove(e) }
    /** Called by the window; true when something handled it. */
    fun dispatch(): Boolean {
        val e = synchronized(stack) { stack.lastOrNull { it.enabled } } ?: return false
        e.onBack(); return true
    }
}

@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val current = rememberUpdatedState(onBack)
    val entry = remember { DesktopBack.Entry(enabled) { current.value() } }
    // The one enabled last goes on top: a view opened over a page (the player's
    // lyrics over the search page) is what Escape closes first, whichever of
    // the two was composed first.
    SideEffect {
        if (enabled && !entry.enabled) { DesktopBack.remove(entry); DesktopBack.add(entry) }
        entry.enabled = enabled
    }
    DisposableEffect(entry) {
        DesktopBack.add(entry)
        onDispose { DesktopBack.remove(entry) }
    }
}

/** Android's back gesture followed under the finger. There is none here: back is a press, begun and done at once. */
@Composable
fun PredictiveBackHandler(
    enabled: Boolean = true,
    onBack: suspend (progress: kotlinx.coroutines.flow.Flow<androidx.activity.BackEventCompat>) -> Unit,
) {
    val current = rememberUpdatedState(onBack)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    BackHandler(enabled) { scope.launch { current.value(kotlinx.coroutines.flow.emptyFlow()) } }
}

@Composable
fun <I, O> rememberLauncherForActivityResult(
    contract: ActivityResultContract<I, O>,
    onResult: (O) -> Unit,
): ActivityResultLauncher<I> {
    val current = rememberUpdatedState(onResult)
    return remember(contract) {
        object : ActivityResultLauncher<I>() {
            override fun launch(input: I, options: Any?) {
                Thread({
                    val out = contract.runOnDesktop(input)
                    javax.swing.SwingUtilities.invokeLater { current.value(out) }
                }, "picker").apply { isDaemon = true }.start()
            }
        }
    }
}
