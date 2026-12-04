package com.reza.mochiai.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * The user's Meta Model API key, kept in EncryptedSharedPreferences
 * (Android Keystore-backed). Never hardcoded, never logged, never committed.
 * Get a key at https://dev.meta.ai — the app only ever sends it to
 * https://api.meta.ai/v1 as a Bearer token.
 */
class SecureStore(private val context: Context) {

    private val appContext = context.applicationContext

    private val prefs: SharedPreferences? by lazy {
        createEncryptedPrefs() ?: run {
            // Recover once if Keystore keys were invalidated (e.g. after backup/restore or OEM update).
            runCatching { appContext.deleteSharedPreferences(PREFS_NAME) }
            createEncryptedPrefs()
        }
    }

    private fun createEncryptedPrefs(): SharedPreferences? = runCatching {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }.getOrNull()

    val isKeystoreAvailable: Boolean
        get() = prefs != null

    fun getApiKey(): String? = runCatching {
        prefs?.getString(KEY_META_API_KEY, null)?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun hasApiKey(): Boolean = getApiKey() != null

    fun setApiKey(key: String): Boolean {
        val cleaned = key.trim()
        if (cleaned.isEmpty()) return false
        val store = prefs ?: return false
        return runCatching {
            store.edit().putString(KEY_META_API_KEY, cleaned).apply()
            true
        }.getOrDefault(false)
    }

    fun clearApiKey() {
        runCatching {
            prefs?.edit()?.remove(KEY_META_API_KEY)?.apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "mochi_secure"
        private const val KEY_META_API_KEY = "meta_api_key"
    }
}
