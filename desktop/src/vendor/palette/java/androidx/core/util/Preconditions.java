package androidx.core.util;

public final class Preconditions {
    private Preconditions() {}
    public static <T> T checkNotNull(T ref) { if (ref == null) throw new NullPointerException(); return ref; }
    public static <T> T checkNotNull(T ref, Object message) { if (ref == null) throw new NullPointerException(String.valueOf(message)); return ref; }
    public static void checkArgument(boolean e) { if (!e) throw new IllegalArgumentException(); }
    public static void checkArgument(boolean e, Object message) { if (!e) throw new IllegalArgumentException(String.valueOf(message)); }
    public static void checkState(boolean e) { if (!e) throw new IllegalStateException(); }
    public static void checkState(boolean e, String message) { if (!e) throw new IllegalStateException(message); }
}
