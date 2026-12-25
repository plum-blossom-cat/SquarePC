package android.media;

public final class MediaCodec {
    public static final int BUFFER_FLAG_KEY_FRAME = 1;
    public static final int BUFFER_FLAG_CODEC_CONFIG = 2;
    public static final int BUFFER_FLAG_END_OF_STREAM = 4;
    public static final int CRYPTO_MODE_UNENCRYPTED = 0;
    public static final int CRYPTO_MODE_AES_CTR = 1;
    public static final int CRYPTO_MODE_AES_CBC = 2;
    public static final int VIDEO_SCALING_MODE_SCALE_TO_FIT = 1;
    public static final int VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING = 2;
    public static class CryptoException extends RuntimeException {
        private final int code;
        public CryptoException(int code, String message) { super(message); this.code = code; }
        public int getErrorCode() { return code; }
    }
    public static class CodecException extends IllegalStateException {
        public CodecException(String message) { super(message); }
        public boolean isTransient() { return false; }
        public boolean isRecoverable() { return false; }
        public String getDiagnosticInfo() { return getMessage(); }
        public int getErrorCode() { return 0; }
    }
}
