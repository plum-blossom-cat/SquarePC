package android.hardware.display;

public final class DisplayManager {
    public android.view.Display getDisplay(int displayId) { return new android.view.Display(); }
    public android.view.Display[] getDisplays() { return new android.view.Display[] { new android.view.Display() }; }
}
