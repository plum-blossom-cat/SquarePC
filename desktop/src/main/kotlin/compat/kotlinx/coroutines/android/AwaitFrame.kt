// kotlinx-coroutines-android's awaitFrame, on the desktop: the next tick of a
// 60 Hz frame, close enough for what the app paces with it.
package kotlinx.coroutines.android

import kotlinx.coroutines.delay

suspend fun awaitFrame(): Long {
    delay(16)
    return System.nanoTime()
}
