package android.media

class AudioFormat private constructor(val encoding: Int, val sampleRate: Int, val channelMask: Int) {
    val channelCount: Int get() = channelCountOf(channelMask)
    val frameSizeInBytes: Int get() = channelCount * bytesPerSample(encoding)

    class Builder {
        private var encoding = ENCODING_PCM_16BIT
        private var rate = 0
        private var mask = CHANNEL_OUT_STEREO
        fun setEncoding(e: Int): Builder = apply { encoding = e }
        fun setSampleRate(r: Int): Builder = apply { rate = r }
        fun setChannelMask(m: Int): Builder = apply { mask = m }
        fun setChannelIndexMask(m: Int): Builder = apply { mask = if (Integer.bitCount(m) == 1) CHANNEL_OUT_MONO else CHANNEL_OUT_STEREO }
        fun build(): AudioFormat = AudioFormat(encoding, rate, mask)
    }

    companion object {
        const val ENCODING_INVALID = 0
        const val ENCODING_DEFAULT = 1
        const val ENCODING_PCM_16BIT = 2
        const val ENCODING_PCM_8BIT = 3
        const val ENCODING_PCM_FLOAT = 4
        const val ENCODING_PCM_24BIT_PACKED = 21
        const val ENCODING_PCM_32BIT = 22
        const val ENCODING_AC3 = 5
        const val ENCODING_E_AC3 = 6
        const val ENCODING_DTS = 7
        const val ENCODING_AAC_LC = 10
        const val ENCODING_OPUS = 20
        const val ENCODING_MP3 = 9
        const val ENCODING_DTS_HD = 8
        const val ENCODING_AAC_HE_V1 = 11
        const val ENCODING_AAC_HE_V2 = 12
        const val ENCODING_DOLBY_TRUEHD = 14
        const val ENCODING_AAC_ELD = 15
        const val ENCODING_AAC_XHE = 16
        const val ENCODING_AC4 = 17
        const val ENCODING_E_AC3_JOC = 18
        const val ENCODING_DOLBY_MAT = 19
        const val ENCODING_MPEGH_BL_L3 = 23
        const val ENCODING_DTS_UHD_P1 = 27
        const val ENCODING_DRA = 28
        const val ENCODING_DTS_HD_MA = 29
        const val ENCODING_DTS_UHD_P2 = 30
        const val ENCODING_DSD = 31
        const val CHANNEL_OUT_FRONT_CENTER = 0x10
        const val CHANNEL_OUT_LOW_FREQUENCY = 0x20
        const val CHANNEL_OUT_BACK_LEFT = 0x40
        const val CHANNEL_OUT_BACK_RIGHT = 0x80
        const val CHANNEL_OUT_FRONT_LEFT_OF_CENTER = 0x100
        const val CHANNEL_OUT_FRONT_RIGHT_OF_CENTER = 0x200
        const val CHANNEL_OUT_BACK_CENTER = 0x400
        const val CHANNEL_OUT_SIDE_LEFT = 0x800
        const val CHANNEL_OUT_SIDE_RIGHT = 0x1000
        const val CHANNEL_OUT_TOP_CENTER = 0x2000
        const val CHANNEL_OUT_TOP_FRONT_LEFT = 0x4000
        const val CHANNEL_OUT_TOP_FRONT_CENTER = 0x8000
        const val CHANNEL_OUT_TOP_FRONT_RIGHT = 0x10000
        const val CHANNEL_OUT_TOP_BACK_LEFT = 0x20000
        const val CHANNEL_OUT_TOP_BACK_CENTER = 0x40000
        const val CHANNEL_OUT_TOP_BACK_RIGHT = 0x80000
        const val CHANNEL_OUT_TOP_SIDE_LEFT = 0x100000
        const val CHANNEL_OUT_TOP_SIDE_RIGHT = 0x200000
        const val CHANNEL_OUT_BOTTOM_FRONT_LEFT = 0x400000
        const val CHANNEL_OUT_BOTTOM_FRONT_CENTER = 0x800000
        const val CHANNEL_OUT_BOTTOM_FRONT_RIGHT = 0x1000000
        const val CHANNEL_OUT_LOW_FREQUENCY_2 = 0x2000000
        const val CHANNEL_OUT_FRONT_WIDE_LEFT = 0x4000000
        const val CHANNEL_OUT_FRONT_WIDE_RIGHT = 0x8000000
        const val CHANNEL_OUT_QUAD = 0xCC
        const val CHANNEL_OUT_5POINT1POINT4 = 0xB40FC
        const val CHANNEL_OUT_7POINT1POINT4 = 0xB58FC
        const val CHANNEL_OUT_9POINT1POINT4 = 0xC0B58FC
        const val CHANNEL_OUT_9POINT1POINT6 = 0xC3B58FC
        const val CHANNEL_INVALID = 0
        const val CHANNEL_OUT_DEFAULT = 1
        const val CHANNEL_OUT_FRONT_LEFT = 4
        const val CHANNEL_OUT_FRONT_RIGHT = 8
        const val CHANNEL_OUT_MONO = 4
        const val CHANNEL_OUT_STEREO = 12
        const val CHANNEL_OUT_5POINT1 = 252
        const val CHANNEL_OUT_7POINT1_SURROUND = 6396
        const val CHANNEL_IN_MONO = 16
        const val CHANNEL_IN_STEREO = 12
        @JvmStatic fun channelCountOf(mask: Int): Int = if (mask == CHANNEL_OUT_MONO || mask == CHANNEL_IN_MONO) 1 else Integer.bitCount(mask).coerceAtLeast(1)
        @JvmStatic fun bytesPerSample(encoding: Int): Int = when (encoding) {
            ENCODING_PCM_8BIT -> 1
            ENCODING_PCM_24BIT_PACKED -> 3
            ENCODING_PCM_FLOAT, ENCODING_PCM_32BIT -> 4
            else -> 2
        }
    }
}

class AudioAttributes private constructor(val usage: Int, val contentType: Int) {
    val flags: Int get() = 0
    val allowedCapturePolicy: Int get() = ALLOW_CAPTURE_BY_ALL
    val spatializationBehavior: Int get() = SPATIALIZATION_BEHAVIOR_AUTO
    val isContentSpatialized: Boolean get() = false
    fun areHapticChannelsMuted(): Boolean = true
    val volumeControlStream: Int get() = AudioManager.STREAM_MUSIC
    class Builder {
        private var usage = USAGE_MEDIA
        private var content = CONTENT_TYPE_MUSIC
        fun setUsage(u: Int): Builder = apply { usage = u }
        fun setContentType(c: Int): Builder = apply { content = c }
        fun setFlags(f: Int): Builder = this
        fun setAllowedCapturePolicy(p: Int): Builder = this
        fun setSpatializationBehavior(b: Int): Builder = this
        fun setIsContentSpatialized(b: Boolean): Builder = this
        fun setHapticChannelsMuted(b: Boolean): Builder = this
        fun setLegacyStreamType(t: Int): Builder = this
        fun build(): AudioAttributes = AudioAttributes(usage, content)
    }
    companion object {
        const val USAGE_UNKNOWN = 0
        const val USAGE_MEDIA = 1
        const val USAGE_VOICE_COMMUNICATION = 2
        const val USAGE_VOICE_COMMUNICATION_SIGNALLING = 3
        const val USAGE_ALARM = 4
        const val USAGE_NOTIFICATION = 5
        const val USAGE_NOTIFICATION_RINGTONE = 6
        const val USAGE_NOTIFICATION_COMMUNICATION_REQUEST = 7
        const val USAGE_NOTIFICATION_COMMUNICATION_INSTANT = 8
        const val USAGE_NOTIFICATION_COMMUNICATION_DELAYED = 9
        const val USAGE_NOTIFICATION_EVENT = 10
        const val USAGE_ASSISTANCE_ACCESSIBILITY = 11
        const val USAGE_ASSISTANCE_NAVIGATION_GUIDANCE = 12
        const val USAGE_ASSISTANCE_SONIFICATION = 13
        const val CONTENT_TYPE_SONIFICATION = 4
        const val FLAG_AUDIBILITY_ENFORCED = 1
        const val ALLOW_CAPTURE_BY_SYSTEM = 2
        const val USAGE_ASSISTANT = 16
        const val USAGE_GAME = 14
        const val CONTENT_TYPE_UNKNOWN = 0
        const val CONTENT_TYPE_SPEECH = 1
        const val CONTENT_TYPE_MUSIC = 2
        const val CONTENT_TYPE_MOVIE = 3
        const val ALLOW_CAPTURE_BY_ALL = 1
        const val ALLOW_CAPTURE_BY_NONE = 3
        const val SPATIALIZATION_BEHAVIOR_AUTO = 0
        const val SPATIALIZATION_BEHAVIOR_NEVER = 1
        @JvmField val DEFAULT: AudioAttributes = AudioAttributes(USAGE_MEDIA, CONTENT_TYPE_MUSIC)
    }
}

class AudioDeviceInfo private constructor(val type: Int, val productName: CharSequence, val id: Int) {
    val isSink: Boolean get() = true
    val isSource: Boolean get() = false
    val address: String get() = ""
    val sampleRates: IntArray get() = intArrayOf(44100, 48000)
    val channelCounts: IntArray get() = intArrayOf(2)
    val encodings: IntArray get() = intArrayOf(AudioFormat.ENCODING_PCM_16BIT, AudioFormat.ENCODING_PCM_FLOAT)
    companion object {
        internal val speakers = AudioDeviceInfo(2, "Windows default output", 1)
        const val TYPE_UNKNOWN = 0
        const val TYPE_BUILTIN_EARPIECE = 1
        const val TYPE_BUILTIN_SPEAKER = 2
        const val TYPE_WIRED_HEADSET = 3
        const val TYPE_WIRED_HEADPHONES = 4
        const val TYPE_LINE_ANALOG = 5
        const val TYPE_LINE_DIGITAL = 6
        const val TYPE_BLUETOOTH_SCO = 7
        const val TYPE_BLUETOOTH_A2DP = 8
        const val TYPE_HDMI = 9
        const val TYPE_HDMI_ARC = 10
        const val TYPE_USB_DEVICE = 11
        const val TYPE_USB_ACCESSORY = 12
        const val TYPE_DOCK = 13
        const val TYPE_FM = 14
        const val TYPE_BUILTIN_MIC = 15
        const val TYPE_TELEPHONY = 18
        const val TYPE_AUX_LINE = 19
        const val TYPE_USB_HEADSET = 22
        const val TYPE_HEARING_AID = 23
        const val TYPE_BUILTIN_SPEAKER_SAFE = 24
        const val TYPE_REMOTE_SUBMIX = 25
        const val TYPE_BLE_HEADSET = 26
        const val TYPE_BLE_SPEAKER = 27
        const val TYPE_HDMI_EARC = 29
        const val TYPE_BLE_BROADCAST = 30
        const val TYPE_DOCK_ANALOG = 31
    }
}


class AudioFocusRequest private constructor(val focusGain: Int) {
    class Builder(private val gain: Int) {
        fun setAudioAttributes(a: AudioAttributes): Builder = this
        fun setAcceptsDelayedFocusGain(v: Boolean): Builder = this
        fun setWillPauseWhenDucked(v: Boolean): Builder = this
        fun setOnAudioFocusChangeListener(l: AudioManager.OnAudioFocusChangeListener): Builder = this
        fun setOnAudioFocusChangeListener(l: AudioManager.OnAudioFocusChangeListener, h: android.os.Handler): Builder = this
        fun build(): AudioFocusRequest = AudioFocusRequest(gain)
    }
}

class AudioMixerAttributes private constructor(val format: AudioFormat, val mixerBehavior: Int) {
    class Builder(private val f: AudioFormat) {
        private var behavior = MIXER_BEHAVIOR_DEFAULT
        fun setMixerBehavior(b: Int): Builder = apply { behavior = b }
        fun build(): AudioMixerAttributes = AudioMixerAttributes(f, behavior)
    }
    companion object { const val MIXER_BEHAVIOR_DEFAULT = 0; const val MIXER_BEHAVIOR_BIT_PERFECT = 1 }
}

/** The system volume and focus: one output, the app always has focus. */
class AudioManager {
    fun interface OnAudioFocusChangeListener { fun onAudioFocusChange(change: Int) }
    fun requestAudioFocus(r: AudioFocusRequest): Int = AUDIOFOCUS_REQUEST_GRANTED
    @Suppress("DEPRECATION") fun requestAudioFocus(l: OnAudioFocusChangeListener?, stream: Int, gain: Int): Int = AUDIOFOCUS_REQUEST_GRANTED
    fun abandonAudioFocusRequest(r: AudioFocusRequest): Int = AUDIOFOCUS_REQUEST_GRANTED
    fun abandonAudioFocus(l: OnAudioFocusChangeListener?): Int = AUDIOFOCUS_REQUEST_GRANTED
    fun getDevices(flags: Int): Array<AudioDeviceInfo> = arrayOf(AudioDeviceInfo.speakers)
    fun getAudioDevicesForAttributes(a: AudioAttributes): List<AudioDeviceInfo> = listOf(AudioDeviceInfo.speakers)
    fun registerAudioDeviceCallback(cb: AudioDeviceCallback, h: android.os.Handler?) {}
    fun unregisterAudioDeviceCallback(cb: AudioDeviceCallback) {}
    fun getStreamVolume(stream: Int): Int = 15
    fun isStreamMute(stream: Int): Boolean = false
    fun getStreamMaxVolume(stream: Int): Int = 15
    fun getStreamMinVolume(stream: Int): Int = 0
    fun setStreamVolume(stream: Int, index: Int, flags: Int) {}
    fun adjustStreamVolume(stream: Int, dir: Int, flags: Int) {}
    fun getProperty(key: String): String? = when (key) {
        PROPERTY_OUTPUT_SAMPLE_RATE -> "48000"
        PROPERTY_OUTPUT_FRAMES_PER_BUFFER -> "480"
        else -> null
    }
    fun generateAudioSessionId(): Int = 1
    val isMusicActive: Boolean get() = false
    val isBluetoothA2dpOn: Boolean get() = false
    val isWiredHeadsetOn: Boolean get() = false
    val mode: Int get() = MODE_NORMAL
    fun getSupportedMixerAttributes(d: AudioDeviceInfo): List<AudioMixerAttributes> = emptyList()
    fun setPreferredMixerAttributes(a: AudioAttributes, d: AudioDeviceInfo, m: AudioMixerAttributes): Boolean = false
    fun clearPreferredMixerAttributes(a: AudioAttributes, d: AudioDeviceInfo): Boolean = false
    fun getPreferredMixerAttributes(a: AudioAttributes, d: AudioDeviceInfo): AudioMixerAttributes? = null
    companion object {
        const val STREAM_VOICE_CALL = 0
        const val MODE_RINGTONE = 1
        const val MODE_IN_CALL = 2
        const val MODE_IN_COMMUNICATION = 3
        const val MODE_CALL_SCREENING = 4
        const val STREAM_SYSTEM = 1
        const val STREAM_RING = 2
        const val STREAM_MUSIC = 3
        const val STREAM_ALARM = 4
        const val STREAM_NOTIFICATION = 5
        const val STREAM_DTMF = 8
        const val STREAM_ACCESSIBILITY = 10
        const val USE_DEFAULT_STREAM_TYPE = Int.MIN_VALUE
        const val FLAG_ALLOW_RINGER_MODES = 2
        const val FLAG_PLAY_SOUND = 4
        const val FLAG_REMOVE_SOUND_AND_VIBRATE = 8
        const val FLAG_VIBRATE = 16
        const val AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE = 4
        const val ERROR = -1
        const val AUDIOFOCUS_GAIN = 1
        const val AUDIOFOCUS_GAIN_TRANSIENT = 2
        const val AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK = 3
        const val AUDIOFOCUS_LOSS = -1
        const val AUDIOFOCUS_LOSS_TRANSIENT = -2
        const val AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK = -3
        const val AUDIOFOCUS_REQUEST_FAILED = 0
        const val AUDIOFOCUS_REQUEST_GRANTED = 1
        const val AUDIOFOCUS_REQUEST_DELAYED = 2
        const val AUDIOFOCUS_NONE = 0
        const val GET_DEVICES_OUTPUTS = 2
        const val GET_DEVICES_INPUTS = 1
        const val GET_DEVICES_ALL = 3
        const val ACTION_AUDIO_BECOMING_NOISY = "android.media.AUDIO_BECOMING_NOISY"
        const val PROPERTY_OUTPUT_SAMPLE_RATE = "android.media.property.OUTPUT_SAMPLE_RATE"
        const val PROPERTY_OUTPUT_FRAMES_PER_BUFFER = "android.media.property.OUTPUT_FRAMES_PER_BUFFER"
        const val ADJUST_RAISE = 1
        const val ADJUST_LOWER = -1
        const val ADJUST_SAME = 0
        const val FLAG_SHOW_UI = 1
        const val MODE_NORMAL = 0
        const val AUDIO_SESSION_ID_GENERATE = 0
    }
}

class MediaMetadata { companion object {
    const val METADATA_KEY_TITLE = "android.media.metadata.TITLE"
    const val METADATA_KEY_ARTIST = "android.media.metadata.ARTIST"
    const val METADATA_KEY_ALBUM = "android.media.metadata.ALBUM"
    const val METADATA_KEY_DURATION = "android.media.metadata.DURATION"
    const val METADATA_KEY_ART_URI = "android.media.metadata.ART_URI"
} }

class MediaDrm(uuid: java.util.UUID) : AutoCloseable {
    init { throw UnsupportedSchemeException("no DRM on the desktop") }
    fun getPropertyString(name: String): String = ""
    override fun close() {}
    class UnsupportedSchemeException(msg: String) : Exception(msg)
    class MediaDrmStateException(msg: String) : IllegalStateException(msg) { val errorCode: Int get() = 0 }
    class ErrorCodes { companion object {
        const val ERROR_UNKNOWN = 0
        const val ERROR_NO_KEY = 1
        const val ERROR_KEY_EXPIRED = 2
        const val ERROR_RESOURCE_BUSY = 3
        const val ERROR_INSUFFICIENT_OUTPUT_PROTECTION = 4
        const val ERROR_SESSION_NOT_OPENED = 5
        const val ERROR_UNSUPPORTED_OPERATION = 6
        const val ERROR_INSUFFICIENT_SECURITY = 7
        const val ERROR_FRAME_TOO_LARGE = 8
        const val ERROR_LOST_STATE = 9
        const val ERROR_CERTIFICATE_MALFORMED = 10
        const val ERROR_CERTIFICATE_MISSING = 11
        const val ERROR_CRYPTO_LIBRARY = 12
        const val ERROR_GENERIC_OEM = 13
        const val ERROR_GENERIC_PLUGIN = 14
        const val ERROR_INIT_DATA = 15
        const val ERROR_KEY_NOT_LOADED = 16
        const val ERROR_LICENSE_PARSE = 17
        const val ERROR_LICENSE_POLICY = 18
        const val ERROR_LICENSE_RELEASE = 19
        const val ERROR_LICENSE_REQUEST_REJECTED = 20
        const val ERROR_LICENSE_RESTORE = 21
        const val ERROR_LICENSE_STATE = 22
        const val ERROR_MEDIA_FRAMEWORK = 23
        const val ERROR_PROVISIONING_CERTIFICATE = 24
        const val ERROR_PROVISIONING_CONFIG = 25
        const val ERROR_PROVISIONING_PARSE = 26
        const val ERROR_PROVISIONING_REQUEST_REJECTED = 27
        const val ERROR_PROVISIONING_RETRY = 28
        const val ERROR_RESOURCE_CONTENTION = 29
        const val ERROR_SECURE_STOP_RELEASE = 30
        const val ERROR_STORAGE_READ = 31
        const val ERROR_STORAGE_WRITE = 32
        const val ERROR_ZERO_SUBSAMPLES = 33
    } }
    companion object {
        @JvmStatic fun isCryptoSchemeSupported(uuid: java.util.UUID): Boolean = false
        const val PROPERTY_VERSION = "version"
        const val PROPERTY_VENDOR = "vendor"
    }
}

/**
 * android.media.MediaPlayer, for short looping clips (Wrapped story music).
 * Not wired to sound yet on the desktop: it accepts the calls and stays silent.
 */
class MediaPlayer {
    var isLooping: Boolean = false
    val isPlaying: Boolean get() = playing
    private var playing = false
    private var prepared: OnPreparedListener? = null
    fun interface OnPreparedListener { fun onPrepared(mp: MediaPlayer) }
    fun interface OnCompletionListener { fun onCompletion(mp: MediaPlayer) }
    fun interface OnErrorListener { fun onError(mp: MediaPlayer, what: Int, extra: Int): Boolean }
    fun setAudioAttributes(a: AudioAttributes) {}
    fun setDataSource(url: String) {}
    fun setDataSource(context: android.content.Context, uri: android.net.Uri) {}
    fun setVolume(left: Float, right: Float) {}
    fun setOnPreparedListener(l: OnPreparedListener?) { prepared = l }
    fun setOnCompletionListener(l: OnCompletionListener?) {}
    fun setOnErrorListener(l: OnErrorListener?) {}
    fun prepare() {}
    fun prepareAsync() { val l = prepared ?: return; android.os.Handler(android.os.Looper.getMainLooper()).post { l.onPrepared(this) } }
    fun start() { playing = true }
    fun pause() { playing = false }
    fun stop() { playing = false }
    fun reset() { playing = false }
    fun release() { playing = false }
    fun seekTo(ms: Int) {}
    val currentPosition: Int get() = 0
    val duration: Int get() = 0
}
