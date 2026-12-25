// Java, as on Android, so Kotlin overrides may take the arguments as nullable or not.
package android.content;

public abstract class BroadcastReceiver {
    public abstract void onReceive(Context context, Intent intent);
    public final boolean isInitialStickyBroadcast() { return false; }
    public final PendingResult goAsync() { return new PendingResult(); }
    public static class PendingResult { public final void finish() {} }
}
