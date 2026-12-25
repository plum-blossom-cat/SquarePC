// Android-only foundation modifiers; there are no system gestures to keep clear on the desktop.
package androidx.compose.foundation

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates

fun Modifier.systemGestureExclusion(): Modifier = this
fun Modifier.systemGestureExclusion(exclusion: (LayoutCoordinates) -> Rect): Modifier = this
