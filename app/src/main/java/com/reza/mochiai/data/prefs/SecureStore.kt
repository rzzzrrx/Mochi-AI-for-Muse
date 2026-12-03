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
class SecureStore(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "mochi_secure",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    fun getApiKey(): String? = prefs.getString(KEY_META_API_KEY, null)?.takeIf { it.isNotBlank() }

    fun hasApiKey(): Boolean = getApiKey() != null

    fun setApiKey(key: String) {
        prefs.edit().putString(KEY_META_API_KEY, key.trim()).apply()
    }

    fun clearApiKey() {
        prefs.edit().remove(KEY_META_API_KEY).apply()
    }

    companion object {
        private const val KEY_META_API_KEY = "meta_api_key"
    }
}
