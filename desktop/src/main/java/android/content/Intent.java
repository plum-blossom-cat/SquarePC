// Java, as on Android: fluent setters (setType, setData...) beside the Kotlin property views (intent.data, intent.type).
package android.content;

import android.net.Uri;
import android.os.Bundle;
import android.os.Parcelable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

public class Intent implements Parcelable, Cloneable {
    public static final String ACTION_VIEW = "android.intent.action.VIEW";
    public static final String ACTION_SEND = "android.intent.action.SEND";
    public static final String ACTION_MAIN = "android.intent.action.MAIN";
    public static final String ACTION_MEDIA_BUTTON = "android.intent.action.MEDIA_BUTTON";
    public static final String ACTION_SCREEN_OFF = "android.intent.action.SCREEN_OFF";
    public static final String ACTION_SCREEN_ON = "android.intent.action.SCREEN_ON";
    public static final String ACTION_LOCALE_CHANGED = "android.intent.action.LOCALE_CHANGED";
    public static final String ACTION_OPEN_DOCUMENT = "android.intent.action.OPEN_DOCUMENT";
    public static final String ACTION_OPEN_DOCUMENT_TREE = "android.intent.action.OPEN_DOCUMENT_TREE";
    public static final String ACTION_CREATE_DOCUMENT = "android.intent.action.CREATE_DOCUMENT";
    public static final String ACTION_GET_CONTENT = "android.intent.action.GET_CONTENT";
    public static final String ACTION_INSTALL_PACKAGE = "android.intent.action.INSTALL_PACKAGE";
    public static final String ACTION_DIAL = "android.intent.action.DIAL";
    public static final String ACTION_SENDTO = "android.intent.action.SENDTO";
    public static final String ACTION_APPLICATION_DETAILS_SETTINGS = "android.settings.APPLICATION_DETAILS_SETTINGS";
    public static final String CATEGORY_LAUNCHER = "android.intent.category.LAUNCHER";
    public static final String CATEGORY_BROWSABLE = "android.intent.category.BROWSABLE";
    public static final String CATEGORY_DEFAULT = "android.intent.category.DEFAULT";
    public static final String CATEGORY_OPENABLE = "android.intent.category.OPENABLE";
    public static final String EXTRA_INTENT = "android.intent.extra.INTENT";
    public static final String EXTRA_TEXT = "android.intent.extra.TEXT";
    public static final String EXTRA_SUBJECT = "android.intent.extra.SUBJECT";
    public static final String EXTRA_TITLE = "android.intent.extra.TITLE";
    public static final String EXTRA_STREAM = "android.intent.extra.STREAM";
    public static final String EXTRA_KEY_EVENT = "android.intent.extra.KEY_EVENT";
    public static final String EXTRA_MIME_TYPES = "android.intent.extra.MIME_TYPES";
    public static final String EXTRA_ALLOW_MULTIPLE = "android.intent.extra.ALLOW_MULTIPLE";
    public static final int FLAG_ACTIVITY_NEW_TASK = 0x10000000;
    public static final int FLAG_ACTIVITY_CLEAR_TOP = 0x04000000;
    public static final int FLAG_ACTIVITY_SINGLE_TOP = 0x20000000;
    public static final int FLAG_ACTIVITY_NO_HISTORY = 0x40000000;
    public static final int FLAG_ACTIVITY_CLEAR_TASK = 0x00008000;
    public static final int FLAG_ACTIVITY_REORDER_TO_FRONT = 0x00020000;
    public static final int FLAG_GRANT_READ_URI_PERMISSION = 1;
    public static final int FLAG_GRANT_WRITE_URI_PERMISSION = 2;
    public static final int FLAG_GRANT_PERSISTABLE_URI_PERMISSION = 64;
    public static final int FLAG_INCLUDE_STOPPED_PACKAGES = 32;
    public static final int FLAG_RECEIVER_FOREGROUND = 0x10000000;
    public static final int URI_INTENT_SCHEME = 1;

    private String action;
    private Uri data;
    private String type;
    private ComponentName component;
    private String pkg;
    private int flags;
    private ClipData clipData;
    private final Set<String> categories = new LinkedHashSet<>();
    private final Bundle extras = new Bundle();

    public Intent() {}
    public Intent(String action) { this.action = action; }
    public Intent(String action, Uri uri) { this.action = action; this.data = uri; }
    public Intent(Context context, Class<?> cls) { this.component = new ComponentName(context, cls); }
    public Intent(String action, Uri uri, Context context, Class<?> cls) { this(action, uri); this.component = new ComponentName(context, cls); }
    public Intent(Intent o) {
        action = o.action; data = o.data; type = o.type; component = o.component; pkg = o.pkg; flags = o.flags; clipData = o.clipData;
        categories.addAll(o.categories); extras.putAll(o.extras);
    }

    public String getAction() { return action; }
    public Intent setAction(String a) { action = a; return this; }
    public Uri getData() { return data; }
    public Intent setData(Uri u) { data = u; return this; }
    public String getDataString() { return data == null ? null : data.toString(); }
    public String getType() { return type; }
    public Intent setType(String t) { type = t; return this; }
    public Intent setDataAndType(Uri u, String t) { data = u; type = t; return this; }
    public String getPackage() { return pkg; }
    public Intent setPackage(String p) { pkg = p; return this; }
    public ComponentName getComponent() { return component; }
    public Intent setComponent(ComponentName c) { component = c; return this; }
    public Intent setClass(Context c, Class<?> cls) { component = new ComponentName(c, cls); return this; }
    public Intent setClassName(String pkg, String cls) { component = new ComponentName(pkg, cls); return this; }
    public int getFlags() { return flags; }
    public Intent setFlags(int f) { flags = f; return this; }
    public Intent addFlags(int f) { flags |= f; return this; }
    public Set<String> getCategories() { return categories; }
    public Intent addCategory(String c) { categories.add(c); return this; }
    public boolean hasCategory(String c) { return categories.contains(c); }
    public ClipData getClipData() { return clipData; }
    public void setClipData(ClipData c) { clipData = c; }
    public ComponentName resolveActivity(android.content.pm.PackageManager pm) { return component != null ? component : new ComponentName("system", "browser"); }

    public Bundle getExtras() { return extras.isEmpty() ? null : extras; }
    public boolean hasExtra(String name) { return extras.containsKey(name); }
    public void removeExtra(String name) { extras.remove(name); }
    public Intent putExtras(Bundle b) { extras.putAll(b); return this; }
    public Intent putExtras(Intent i) { extras.putAll(i.extras); return this; }
    public Intent putExtra(String n, String v) { extras.putString(n, v); return this; }
    public Intent putExtra(String n, int v) { extras.putInt(n, v); return this; }
    public Intent putExtra(String n, long v) { extras.putLong(n, v); return this; }
    public Intent putExtra(String n, boolean v) { extras.putBoolean(n, v); return this; }
    public Intent putExtra(String n, float v) { extras.putFloat(n, v); return this; }
    public Intent putExtra(String n, double v) { extras.putDouble(n, v); return this; }
    public Intent putExtra(String n, CharSequence v) { extras.putCharSequence(n, v); return this; }
    public Intent putExtra(String n, Parcelable v) { extras.putParcelable(n, v); return this; }
    public Intent putExtra(String n, Bundle v) { extras.putBundle(n, v); return this; }
    public Intent putExtra(String n, String[] v) { extras.putStringArray(n, v); return this; }
    public Intent putExtra(String n, long[] v) { extras.putLongArray(n, v); return this; }
    public Intent putExtra(String n, int[] v) { extras.putIntArray(n, v); return this; }
    public Intent putExtra(String n, java.io.Serializable v) { extras.putSerializable(n, v); return this; }
    public Intent putStringArrayListExtra(String n, ArrayList<String> v) { extras.putStringArrayList(n, v); return this; }
    public Intent putParcelableArrayListExtra(String n, ArrayList<? extends Parcelable> v) { extras.putParcelableArrayList(n, v); return this; }
    public String getStringExtra(String n) { return extras.getString(n); }
    public int getIntExtra(String n, int d) { return extras.getInt(n, d); }
    public long getLongExtra(String n, long d) { return extras.getLong(n, d); }
    public boolean getBooleanExtra(String n, boolean d) { return extras.getBoolean(n, d); }
    public float getFloatExtra(String n, float d) { return extras.getFloat(n, d); }
    public double getDoubleExtra(String n, double d) { return extras.getDouble(n, d); }
    public CharSequence getCharSequenceExtra(String n) { return extras.getCharSequence(n); }
    public String[] getStringArrayExtra(String n) { return extras.getStringArray(n); }
    public long[] getLongArrayExtra(String n) { return extras.getLongArray(n); }
    public ArrayList<String> getStringArrayListExtra(String n) { return extras.getStringArrayList(n); }
    public Bundle getBundleExtra(String n) { return extras.getBundle(n); }
    @SuppressWarnings("unchecked") public <T extends Parcelable> T getParcelableExtra(String n) { return (T) extras.get(n); }
    @SuppressWarnings("unchecked") public <T> T getParcelableExtra(String n, Class<T> c) { return (T) extras.get(n); }
    @SuppressWarnings("unchecked") public <T extends Parcelable> ArrayList<T> getParcelableArrayListExtra(String n) { return (ArrayList<T>) extras.get(n); }
    public java.io.Serializable getSerializableExtra(String n) { return extras.getSerializable(n); }

    @Override public Object clone() { return new Intent(this); }
    @Override public String toString() { return "Intent { act=" + action + " dat=" + data + " }"; }

    public static Intent createChooser(Intent target, CharSequence title) { return target; }
    public static Intent parseUri(String uri, int flags) { return new Intent(ACTION_VIEW, Uri.parse(uri)); }
    public static Intent makeMainActivity(ComponentName c) { return new Intent(ACTION_MAIN).setComponent(c); }
}
