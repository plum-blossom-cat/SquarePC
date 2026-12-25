package android.os;

import java.nio.ByteBuffer;

/** Shared memory between processes; on the desktop a plain buffer in this one. */
public final class SharedMemory implements Parcelable, java.io.Closeable {
    private final ByteBuffer buffer;
    private SharedMemory(int size) { buffer = ByteBuffer.allocate(size); }
    public static SharedMemory create(String name, int size) { return new SharedMemory(size); }
    public static void unmap(ByteBuffer buffer) {}
    public ByteBuffer mapReadWrite() { return buffer.duplicate(); }
    public ByteBuffer mapReadOnly() { return buffer.asReadOnlyBuffer(); }
    public boolean setProtect(int prot) { return true; }
    public int getSize() { return buffer.capacity(); }
    @Override public void close() {}
    @Override public int describeContents() { return 0; }
    @Override public void writeToParcel(Parcel dest, int flags) {}
}
