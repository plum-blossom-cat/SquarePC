package dev.lelonio.square.desktop.compat

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

/**
 * SharedPreferences kept as one JSON file per name in %APPDATA%\Square\shared_prefs,
 * written in the background like Android's apply().
 */
object DesktopPreferences {
    private val all = HashMap<String, Prefs>()
    private val writer = Executors.newSingleThreadExecutor { Thread(it, "prefs-writer").apply { isDaemon = true } }

    @Synchronized fun get(name: String): SharedPreferences = all.getOrPut(name) { Prefs(File(DesktopFiles.dir("shared_prefs"), "$name.json")) }

    @Synchronized fun delete(name: String): Boolean {
        all.remove(name)
        val f = File(DesktopFiles.dir("shared_prefs"), "$name.json")
        return !f.exists() || f.renameTo(File(f.path + ".deleted-" + System.currentTimeMillis()))
    }

    private class Prefs(private val file: File) : SharedPreferences {
        private val map = HashMap<String, Any?>()
        private val listeners = CopyOnWriteArrayList<SharedPreferences.OnSharedPreferenceChangeListener>()

        init {
            runCatching {
                if (file.exists()) {
                    val o = JSONObject(file.readText())
                    for (k in o.keys()) {
                        val e = o.getJSONObject(k)
                        map[k] = when (e.getString("t")) {
                            "s" -> e.getString("v")
                            "i" -> e.getInt("v")
                            "l" -> e.getLong("v")
                            "f" -> e.getDouble("v").toFloat()
                            "b" -> e.getBoolean("v")
                            "set" -> e.getJSONArray("v").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
                            else -> null
                        }
                    }
                }
            }.onFailure { System.err.println("Square: could not read ${file.name}: $it") }
        }

        private fun save() {
            val snapshot = synchronized(map) { HashMap(map) }
            writer.execute {
                val o = JSONObject()
                for ((k, v) in snapshot) {
                    val e = JSONObject()
                    when (v) {
                        is String -> e.put("t", "s").put("v", v)
                        is Int -> e.put("t", "i").put("v", v)
                        is Long -> e.put("t", "l").put("v", v)
                        is Float -> e.put("t", "f").put("v", v.toDouble())
                        is Boolean -> e.put("t", "b").put("v", v)
                        is Set<*> -> e.put("t", "set").put("v", JSONArray(v.toList()))
                        else -> continue
                    }
                    o.put(k, e)
                }
                runCatching {
                    val tmp = File(file.path + ".tmp")
                    tmp.writeText(o.toString())
                    if (!tmp.renameTo(file)) { file.writeText(o.toString()); tmp.renameTo(File(file.path + ".old")) }
                }
            }
        }

        override val all: Map<String, *> get() = synchronized(map) { HashMap(map) }
        override fun getString(key: String, defValue: String?): String? = synchronized(map) { map[key] as? String ?: defValue }
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? = synchronized(map) { (map[key] as? Set<String>)?.toSet() ?: defValues }
        override fun getInt(key: String, defValue: Int): Int = synchronized(map) { (map[key] as? Number)?.toInt() ?: defValue }
        override fun getLong(key: String, defValue: Long): Long = synchronized(map) { (map[key] as? Number)?.toLong() ?: defValue }
        override fun getFloat(key: String, defValue: Float): Float = synchronized(map) { (map[key] as? Number)?.toFloat() ?: defValue }
        override fun getBoolean(key: String, defValue: Boolean): Boolean = synchronized(map) { map[key] as? Boolean ?: defValue }
        override fun contains(key: String): Boolean = synchronized(map) { map.containsKey(key) }
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) { listeners.addIfAbsent(listener) }
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) { listeners.remove(listener) }

        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val changes = LinkedHashMap<String, Any?>()
            private val removed = LinkedHashSet<String>()
            private var clear = false
            override fun putString(key: String, value: String?) = apply { if (value == null) removed.add(key) else changes[key] = value }
            override fun putStringSet(key: String, values: Set<String>?) = apply { if (values == null) removed.add(key) else changes[key] = values.toSet() }
            override fun putInt(key: String, value: Int) = apply { changes[key] = value }
            override fun putLong(key: String, value: Long) = apply { changes[key] = value }
            override fun putFloat(key: String, value: Float) = apply { changes[key] = value }
            override fun putBoolean(key: String, value: Boolean) = apply { changes[key] = value }
            override fun remove(key: String) = apply { removed.add(key) }
            override fun clear() = apply { clear = true }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                val keys = LinkedHashSet<String>()
                synchronized(map) {
                    if (clear) { keys.addAll(map.keys); map.clear() }
                    for (k in removed) if (map.remove(k) != null || true) keys.add(k)
                    for ((k, v) in changes) { if (map[k] != v) keys.add(k); map[k] = v }
                }
                save()
                if (keys.isNotEmpty() && listeners.isNotEmpty()) {
                    val notify = Runnable { for (k in keys) for (l in listeners) l.onSharedPreferenceChanged(this@Prefs, k) }
                    if (javax.swing.SwingUtilities.isEventDispatchThread()) notify.run() else javax.swing.SwingUtilities.invokeLater(notify)
                }
            }
        }
    }
}
