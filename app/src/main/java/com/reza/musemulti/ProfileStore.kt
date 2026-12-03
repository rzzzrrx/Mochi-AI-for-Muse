package com.reza.musemulti

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import org.json.JSONObject
import java.io.File

/**
 * Per-profile local storage.
 *
 * WebView cookies on Android are global per app (a single CookieManager),
 * so isolation between profiles is done with save/restore: when switching
 * profiles, the active profile's cookies are serialized to that profile's
 * private file, the WebView cookies are cleared, then the target profile's
 * cookies are restored. All files live only in the app's internal storage.
 */
object ProfileStore {

    const val PROFILE_COUNT = 5
    const val HOME_URL = "https://muse.ai"

    /** URLs whose cookies are saved/restored per profile. */
    private val COOKIE_URLS = listOf(
        "https://muse.ai",
        "https://www.muse.ai",
        "https://meta.ai",
        "https://www.meta.ai"
    )

    fun profileName(index: Int): String = "Muse Account ${index + 1}"

    private fun cookieFile(context: Context, index: Int): File =
        File(context.filesDir, "profile_${index}_cookies.json")

    private fun metaFile(context: Context, index: Int): File =
        File(context.filesDir, "profile_${index}_meta.json")

    // ---------- meta: last URL + desktop mode ----------

    private fun readMeta(context: Context, index: Int): JSONObject {
        val f = metaFile(context, index)
        if (!f.exists()) return JSONObject()
        return try {
            JSONObject(f.readText())
        } catch (e: Exception) {
            JSONObject()
        }
    }

    private fun writeMeta(context: Context, index: Int, obj: JSONObject) {
        try {
            metaFile(context, index).writeText(obj.toString())
        } catch (e: Exception) {
            // Internal storage should always be available; ignore failures.
        }
    }

    fun lastUrl(context: Context, index: Int): String =
        readMeta(context, index).optString("lastUrl", HOME_URL)
            .takeIf { it.isNotBlank() } ?: HOME_URL

    fun saveLastUrl(context: Context, index: Int, url: String) {
        if (url.isBlank()) return
        val meta = readMeta(context, index)
        meta.put("lastUrl", url)
        writeMeta(context, index, meta)
    }

    fun isDesktopMode(context: Context, index: Int): Boolean =
        readMeta(context, index).optBoolean("desktop", false)

    fun setDesktopMode(context: Context, index: Int, desktop: Boolean) {
        val meta = readMeta(context, index)
        meta.put("desktop", desktop)
        writeMeta(context, index, meta)
    }

    // ---------- cookies ----------

    /** True if this profile has saved cookies (has logged in before). */
    fun hasCookies(context: Context, index: Int): Boolean {
        val f = cookieFile(context, index)
        if (!f.exists() || f.length() == 0L) return false
        return try {
            JSONObject(f.readText()).length() > 0
        } catch (e: Exception) {
            false
        }
    }

    /** Save the current WebView cookies to the profile's private file. */
    fun saveCookies(context: Context, index: Int) {
        val cm = CookieManager.getInstance()
        val obj = JSONObject()
        for (url in COOKIE_URLS) {
            val cookies = cm.getCookie(url)
            if (!cookies.isNullOrEmpty()) {
                obj.put(url, cookies)
            }
        }
        try {
            cookieFile(context, index).writeText(obj.toString())
        } catch (e: Exception) {
            // Ignore; the cookie status will read as not logged in.
        }
    }

    /** Restore the profile's saved cookies into the WebView. */
    fun restoreCookies(context: Context, index: Int) {
        val f = cookieFile(context, index)
        if (!f.exists()) return
        val obj = try {
            JSONObject(f.readText())
        } catch (e: Exception) {
            return
        }
        val cm = CookieManager.getInstance()
        for (url in COOKIE_URLS) {
            val cookies = obj.optString(url, "")
            if (cookies.isEmpty()) continue
            // getCookie() returns "name=value; name2=value2"
            for (pair in cookies.split(";")) {
                val trimmed = pair.trim()
                if (trimmed.isNotEmpty()) {
                    cm.setCookie(url, trimmed)
                }
            }
        }
        cm.flush()
    }

    /** Delete one profile's saved cookie file. */
    fun clearStoredCookies(context: Context, index: Int) {
        try {
            cookieFile(context, index).delete()
        } catch (e: Exception) {
        }
    }

    /** Clear all live WebView cookies + storage. */
    fun clearLiveCookies(onDone: () -> Unit) {
        CookieManager.getInstance().removeAllCookies { onDone() }
        WebStorage.getInstance().deleteAllData()
    }
}
