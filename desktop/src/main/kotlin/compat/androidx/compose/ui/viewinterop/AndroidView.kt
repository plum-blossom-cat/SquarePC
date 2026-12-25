// Android Views inside Compose. The desktop has no Android views to show (video
// surfaces, WebViews, Rive); the view is still created and updated, so the code
// around it runs, but nothing is drawn in its place.
package androidx.compose.ui.viewinterop

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

@Composable
fun <T : android.view.View> AndroidView(
    factory: (Context) -> T,
    modifier: Modifier = Modifier,
    onReset: ((T) -> Unit)? = null,
    onRelease: (T) -> Unit = {},
    update: (T) -> Unit = {},
) {
    val context = LocalContext.current
    val view = remember { runCatching { factory(context) }.getOrNull() }
    SideEffect { if (view != null) runCatching { update(view) } }
    DisposableEffect(view) { onDispose { if (view != null) runCatching { onRelease(view) } } }
    Box(modifier)
}
