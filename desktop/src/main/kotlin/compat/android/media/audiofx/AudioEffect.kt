// Android's built-in audio effects do not exist on the desktop: creating one fails, as it
// does on phones whose system lacks them, and the app already carries on without.
package android.media.audiofx

open class AudioEffect protected constructor() {
    init { throw UnsupportedOperationException("audio effects are not available on this platform") }
    var enabled: Boolean = false
    fun setEnabled(v: Boolean): Int { enabled = v; return 0 }
    val id: Int get() = 0
    fun release() {}
    fun hasControl(): Boolean = false
}

class EnvironmentalReverb(priority: Int, audioSession: Int) : AudioEffect() {
    var roomLevel: Short = 0
    var roomHFLevel: Short = 0
    var decayTime: Int = 0
    var decayHFRatio: Short = 0
    var reflectionsLevel: Short = 0
    var reflectionsDelay: Int = 0
    var reverbLevel: Short = 0
    var reverbDelay: Int = 0
    var diffusion: Short = 0
    var density: Short = 0
}

class PresetReverb(priority: Int, audioSession: Int) : AudioEffect() {
    var preset: Short = 0
    companion object { const val PRESET_NONE: Short = 0; const val PRESET_LARGEHALL: Short = 5 }
}

class LoudnessEnhancer(audioSession: Int) : AudioEffect() {
    fun setTargetGain(mB: Int) {}
    val targetGain: Float get() = 0f
}

class DynamicsProcessing(audioSession: Int) : AudioEffect()
