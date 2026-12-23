package com.example.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "SavedAccountsStore"
private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "angelryn_saved_accounts_aes_v1"
private const val PREFS_NAME = "angelryn_saved_accounts_enc"
private const val PREF_KEY_BLOB = "encrypted_accounts_blob"
private const val PREF_KEY_REDUCED_ANIM = "login_reduced_animations"
private const val GCM_TAG_BITS = 128
private const val GCM_IV_BYTES = 12
private const val MAX_SAVED_ACCOUNTS = 10

/**
 * Convenience metadata saved locally on the device for quick account switching.
 * STRICT PRIVACY: Never stores raw PINs, passwords, hashes, salts, or auth tokens.
 */
data class SavedAccountEntry(
    val userId: String,
    val displayName: String,
    val username: String,
    val email: String,
    val avatarKey: String = "quill_navy",
    val avatarData: String? = null,
    val securityMethod: String = SecurityMethod.NONE.name,
    val savedAtMs: Long = System.currentTimeMillis(),
    val requireLockOnLogin: Boolean = false
) {
    fun securityMethodEnum(): SecurityMethod = SecurityMethod.fromRaw(securityMethod)
}

/**
 * Pure JSON codec kept separate from Android Keystore for unit-test verification.
 */
object SavedAccountsCodec {
    fun encode(entries: List<SavedAccountEntry>): String {
        val arr = JSONArray()
        entries.take(MAX_SAVED_ACCOUNTS).forEach { e ->
            val obj = JSONObject()
            obj.put("userId", e.userId)
            obj.put("displayName", e.displayName.take(80))
            obj.put("username", e.username.take(40))
            obj.put("email", e.email.take(160))
            obj.put("avatarKey", e.avatarKey.take(60))
            if (!e.avatarData.isNullOrBlank()) {
                // Keep local saved list lightweight
                obj.put("avatarData", e.avatarData.take(120_000))
            }
            obj.put("securityMethod", SecurityMethod.fromRaw(e.securityMethod).name)
            obj.put("savedAtMs", e.savedAtMs)
            obj.put("requireLockOnLogin", e.requireLockOnLogin)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decode(json: String): List<SavedAccountEntry> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val uid = obj.optString("userId").trim()
                    if (uid.isEmpty()) continue
                    add(
                        SavedAccountEntry(
                            userId = uid,
                            displayName = obj.optString("displayName", "ANGELRYN Poet"),
                            username = obj.optString("username", "poet"),
                            email = obj.optString("email", ""),
                            avatarKey = obj.optString("avatarKey", "quill_navy"),
                            avatarData = obj.optString("avatarData").takeIf { it.isNotBlank() },
                            securityMethod = obj.optString("securityMethod", SecurityMethod.NONE.name),
                            savedAtMs = obj.optLong("savedAtMs", 0L),
                            requireLockOnLogin = obj.optBoolean("requireLockOnLogin", false)
                        )
                    )
                }
            }.sortedByDescending { it.savedAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

/**
 * Encrypts saved account convenience entries on disk with an Android Keystore AES-256-GCM key.
 */
object SavedAccountsStore {

    private val lock = Any()

    @Volatile
    private var cachedEntries: List<SavedAccountEntry>? = null

    @Volatile
    private var cachedReducedAnim: Boolean? = null

    /** Returns already-loaded entries without hitting SharedPreferences or AndroidKeyStore. */
    fun peekCached(): List<SavedAccountEntry>? = cachedEntries

    /** Returns already-loaded reduced-animation preference without disk I/O. */
    fun peekReducedLoginAnimations(): Boolean? = cachedReducedAnim

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ct = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ct.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ct, 0, combined, iv.size, ct.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > GCM_IV_BYTES) { "Encrypted payload too short." }
        val iv = combined.copyOfRange(0, GCM_IV_BYTES)
        val ct = combined.copyOfRange(GCM_IV_BYTES, combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        val plain = cipher.doFinal(ct)
        return String(plain, Charsets.UTF_8)
    }

    fun loadAll(context: Context): List<SavedAccountEntry> {
        cachedEntries?.let { return it }
        synchronized(lock) {
            cachedEntries?.let { return it }
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val blob = prefs.getString(PREF_KEY_BLOB, null)
            if (blob == null) {
                cachedEntries = emptyList()
                return emptyList()
            }
            val loaded = try {
                val json = decrypt(blob)
                SavedAccountsCodec.decode(json)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to decrypt saved accounts list; resetting local cache", e)
                prefs.edit().remove(PREF_KEY_BLOB).apply()
                emptyList()
            }
            cachedEntries = loaded
            return loaded
        }
    }

    fun save(context: Context, entry: SavedAccountEntry) {
        val current = loadAll(context).filterNot { it.userId == entry.userId }
        val updated = listOf(entry.copy(savedAtMs = System.currentTimeMillis())) + current
        persist(context, updated.take(MAX_SAVED_ACCOUNTS))
    }

    fun remove(context: Context, userId: String) {
        val updated = loadAll(context).filterNot { it.userId == userId }
        persist(context, updated)
    }

    fun isSaved(context: Context, userId: String): Boolean =
        loadAll(context).any { it.userId == userId }

    fun findById(context: Context, userId: String): SavedAccountEntry? =
        loadAll(context).firstOrNull { it.userId == userId }

    fun setRequireLockOnLogin(context: Context, userId: String, locked: Boolean) {
        val current = loadAll(context)
        if (current.none { it.userId == userId }) return
        val updated = current.map {
            if (it.userId == userId) it.copy(requireLockOnLogin = locked) else it
        }
        persist(context, updated)
    }

    fun updateSecurityMethodIfSaved(context: Context, userId: String, method: SecurityMethod) {
        val current = loadAll(context)
        if (current.none { it.userId == userId }) return
        val updated = current.map {
            if (it.userId == userId) it.copy(securityMethod = method.name) else it
        }
        persist(context, updated)
    }

    fun isReducedLoginAnimations(context: Context): Boolean {
        cachedReducedAnim?.let { return it }
        synchronized(lock) {
            cachedReducedAnim?.let { return it }
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val value = prefs.getBoolean(PREF_KEY_REDUCED_ANIM, false)
            cachedReducedAnim = value
            return value
        }
    }

    fun setReducedLoginAnimations(context: Context, reduced: Boolean) {
        cachedReducedAnim = reduced
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(PREF_KEY_REDUCED_ANIM, reduced).apply()
    }

    /**
     * Clears per-account local preference caches on sign-out / account switch without touching
     * Firebase cloud data or other saved accounts' metadata.
     */
    fun clearAccountScopedCache(context: Context, userId: String) {
        val app = context.applicationContext
        runCatching {
            val notifPrefs = app.getSharedPreferences("angelryn_notif_prefs", Context.MODE_PRIVATE)
            val editor = notifPrefs.edit()
            notifPrefs.all.keys
                .filter { it.contains(userId) || it.startsWith("birthday_notified_") }
                .forEach { editor.remove(it) }
            editor.apply()
        }
        runCatching {
            val sessionPrefs = app.getSharedPreferences("angelryn_session_$userId", Context.MODE_PRIVATE)
            sessionPrefs.edit().clear().apply()
        }
    }

    private fun persist(context: Context, entries: List<SavedAccountEntry>) {
        synchronized(lock) {
            cachedEntries = entries
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            try {
                if (entries.isEmpty()) {
                    prefs.edit().remove(PREF_KEY_BLOB).apply()
                } else {
                    val json = SavedAccountsCodec.encode(entries)
                    val encrypted = encrypt(json)
                    prefs.edit().putString(PREF_KEY_BLOB, encrypted).apply()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to securely persist saved accounts", e)
            }
        }
    }
}
