// Where the glass menus open. The app gives them their button's place in the
// window, and on a phone the page is the window; here the pages stand between
// the sidebar and the docked player, and a menu placed by the window's measure
// opened a sidebar's width too far right, under the player.
package dev.lelonio.square.desktop

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Places a menu under (or [upward], over) [anchor], which is in the window's pixels, inside its own page. */
fun Modifier.menuAt(anchor: IntRect, upward: Boolean): Modifier = layout { measurable, constraints ->
    val gap = 8.dp.roundToPx()
    val menu = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(constraints.maxWidth, constraints.maxHeight) {
        val page = coordinates?.positionInRoot() ?: Offset.Zero
        val right = anchor.right - page.x.roundToInt()
        val top = anchor.top - page.y.roundToInt()
        val y = if (upward) top - gap - menu.height else top + anchor.height + gap
        menu.place(
            (right - menu.width + gap).coerceIn(gap, maxOf(gap, constraints.maxWidth - menu.width - gap)),
            y.coerceIn(gap, maxOf(gap, constraints.maxHeight - menu.height - gap)),
        )
    }
}
