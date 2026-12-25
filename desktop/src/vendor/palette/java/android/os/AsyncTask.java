// The old Android background-task helper, on a thread pool, results on the UI thread.
package android.os;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public abstract class AsyncTask<Params, Progress, Result> {
    public static final Executor THREAD_POOL_EXECUTOR = Executors.newCachedThreadPool(r -> { Thread t = new Thread(r, "AsyncTask"); t.setDaemon(true); return t; });
    public static final Executor SERIAL_EXECUTOR = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "AsyncTask-serial"); t.setDaemon(true); return t; });
    private volatile boolean cancelled;

    @SuppressWarnings("unchecked")
    protected abstract Result doInBackground(Params... params);
    protected void onPreExecute() {}
    protected void onPostExecute(Result result) {}
    protected void onCancelled() {}
    public final boolean isCancelled() { return cancelled; }
    public final boolean cancel(boolean mayInterrupt) { cancelled = true; return true; }

    @SafeVarargs
    public final AsyncTask<Params, Progress, Result> executeOnExecutor(Executor exec, Params... params) {
        onPreExecute();
        exec.execute(() -> {
            Result r = doInBackground(params);
            javax.swing.SwingUtilities.invokeLater(() -> { if (cancelled) onCancelled(); else onPostExecute(r); });
        });
        return this;
    }

    @SafeVarargs
    public final AsyncTask<Params, Progress, Result> execute(Params... params) { return executeOnExecutor(SERIAL_EXECUTOR, params); }
}
