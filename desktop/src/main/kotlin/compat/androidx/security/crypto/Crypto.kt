// androidx.security's encrypted preferences on Windows: the same preference file,
// with every value sealed to this Windows user by DPAPI (CryptProtectData).
package androidx.security.crypto

import android.content.Context
import android.content.SharedPreferences
import com.sun.jna.platform.win32.Crypt32Util
import java.util.Base64

class MasterKey private constructor() {
    class Builder(context: Context, alias: String = DEFAULT_MASTER_KEY_ALIAS) {
        constructor(context: Context) : this(context, DEFAULT_MASTER_KEY_ALIAS)
        fun setKeyScheme(s: KeyScheme): Builder = this
        fun setUserAuthenticationRequired(v: Boolean): Builder = this
        fun setRequestStrongBoxBacked(v: Boolean): Builder = this
        fun build(): MasterKey = MasterKey()
    }
    enum class KeyScheme { AES256_GCM }
    companion object { const val DEFAULT_MASTER_KEY_ALIAS = "_androidx_security_master_key_" }
}

object EncryptedSharedPreferences {
    enum class PrefKeyEncryptionScheme { AES256_SIV }
    enum class PrefValueEncryptionScheme { AES256_GCM }

    @JvmStatic fun create(
        context: Context,
        fileName: String,
        masterKey: MasterKey,
        keyScheme: PrefKeyEncryptionScheme,
        valueScheme: PrefValueEncryptionScheme,
    ): SharedPreferences = Sealed(context.getSharedPreferences("$fileName.sealed", Context.MODE_PRIVATE))

    private val windows = System.getProperty("os.name").startsWith("Windows", true)
    private fun seal(s: String): String =
        if (windows) "d:" + Base64.getEncoder().encodeToString(Crypt32Util.cryptProtectData(s.toByteArray())) else "p:$s"
    private fun open(s: String?): String? = when {
        s == null -> null
        s.startsWith("d:") -> runCatching { String(Crypt32Util.cryptUnprotectData(Base64.getDecoder().decode(s.substring(2)))) }.getOrNull()
        s.startsWith("p:") -> s.substring(2)
        else -> null
    }

    /** Every value stored as a sealed string, tagged with its type. */
    private class Sealed(private val inner: SharedPreferences) : SharedPreferences {
        private fun read(key: String): Pair<Char, String>? = open(inner.getString(key, null))?.let { it[0] to it.substring(1) }
        override val all: Map<String, *> get() = inner.all.keys.associateWith { k -> read(k)?.let { decode(it) } }
        private fun decode(v: Pair<Char, String>): Any? = when (v.first) {
            's' -> v.second; 'i' -> v.second.toIntOrNull(); 'l' -> v.second.toLongOrNull(); 'f' -> v.second.toFloatOrNull()
            'b' -> v.second == "true"; 'S' -> if (v.second.isEmpty()) emptySet() else v.second.split('\u0000').toSet()
            else -> null
        }
        override fun getString(key: String, defValue: String?): String? = read(key)?.takeIf { it.first == 's' }?.second ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? = read(key)?.takeIf { it.first == 'S' }?.let { decode(it) as Set<String> } ?: defValues
        override fun getInt(key: String, defValue: Int): Int = read(key)?.second?.toIntOrNull() ?: defValue
        override fun getLong(key: String, defValue: Long): Long = read(key)?.second?.toLongOrNull() ?: defValue
        override fun getFloat(key: String, defValue: Float): Float = read(key)?.second?.toFloatOrNull() ?: defValue
        override fun getBoolean(key: String, defValue: Boolean): Boolean = read(key)?.second?.toBooleanStrictOrNull() ?: defValue
        override fun contains(key: String): Boolean = inner.contains(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
            inner.registerOnSharedPreferenceChangeListener(listener)
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
            inner.unregisterOnSharedPreferenceChangeListener(listener)
        override fun edit(): SharedPreferences.Editor {
            val e = inner.edit()
            return object : SharedPreferences.Editor {
                override fun putString(key: String, value: String?) = apply { if (value == null) e.remove(key) else e.putString(key, seal("s$value")) }
                override fun putStringSet(key: String, values: Set<String>?) = apply { if (values == null) e.remove(key) else e.putString(key, seal("S" + values.joinToString("\u0000"))) }
                override fun putInt(key: String, value: Int) = apply { e.putString(key, seal("i$value")) }
                override fun putLong(key: String, value: Long) = apply { e.putString(key, seal("l$value")) }
                override fun putFloat(key: String, value: Float) = apply { e.putString(key, seal("f$value")) }
                override fun putBoolean(key: String, value: Boolean) = apply { e.putString(key, seal("b$value")) }
                override fun remove(key: String) = apply { e.remove(key) }
                override fun clear() = apply { e.clear() }
                override fun commit(): Boolean = e.commit()
                override fun apply() = e.apply()
            }
        }
    }
}
