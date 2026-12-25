// ExoPlayer for the app's short video loops (Canvas, moving covers). The desktop
// player keeps the same state and commands; frames come from the desktop video
// engine where one is attached (see dev.lelonio.square.desktop.playback).
package androidx.media3.exoplayer

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.Player

interface ExoPlayer : Player {
    fun setHandleAudioBecomingNoisy(handle: Boolean) {}
    var videoChangeFrameRateStrategy: Int
        get() = androidx.media3.common.C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
        set(@Suppress("UNUSED_PARAMETER") value) {}
    fun setWakeMode(mode: Int) {}
    fun setSkipSilenceEnabled(enabled: Boolean) {}

    class Builder(private val context: Context) {
        fun setLooper(looper: android.os.Looper): Builder = this
        fun setUseLazyPreparation(v: Boolean): Builder = this
        fun setHandleAudioBecomingNoisy(v: Boolean): Builder = this
        fun build(): ExoPlayer = dev.lelonio.square.desktop.playback.VideoLoopPlayer()
    }
}
