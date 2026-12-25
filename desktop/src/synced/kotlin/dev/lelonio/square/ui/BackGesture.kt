// Desktop twin of BackGesture: Android's edge swipe, which draws a page back
// under the finger. Windows has a back button and Escape, and no such gesture.
package dev.lelonio.square.ui

object BackGesture {
    val under: Boolean get() = false
    internal var pages = 0
    internal const val CLOCK_SHARE = 0.5f
    internal var pageOut = false
}
