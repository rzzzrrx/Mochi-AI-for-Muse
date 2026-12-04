package com.reza.mochiai.data.accounts

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import org.json.JSONObject
import java.io.File

/**
 * Per-account Muse AI session cookies, stored locally only.
 * Same honest approach as Muse Multi: Android WebView has one global
 * CookieManager, so each account's cookies are saved to its own private
 * file and restored when that account is used. No passwords are ever stored.
 * Up to 5 accounts (slots acc_1..acc_5).
 */
object AccountStore {

    const val MAX_ACCOUNTS = 5
    const val HOME_URL = "https://muse.ai"

    private val COOKIE_URLS = listOf(
        "https://muse.ai",
        "https://www.muse.ai",
        "https://meta.ai",
        "https://www.meta.ai",
    )

    fun accountIdForSlot(slot: Int): String = "acc_${slot + 1}"

    fun slotForAccountId(accountId: String): Int =
        accountId.removePrefix("acc_").toIntOrNull()?.minus(1) ?: 0

    fun defaultDisplayName(slot: Int): String = "Muse Account ${slot + 1}"

    private fun cookieFile(context: Context, slot: Int): File =
        File(context.filesDir, "account_${slot}_cookies.json")

    private fun metaFile(context: Context, slot: Int): File =
        File(context.filesDir, "account_${slot}_meta.json")

    fun hasCookies(context: Context, slot: Int): Boolean {
        val f = cookieFile(context, slot)
        if (!f.exists() || f.length() == 0L) return false
        return try {
            JSONObject(f.readText()).length() > 0
        } catch (e: Exception) {
            false
        }
    }

    fun saveCookies(context: Context, slot: Int) {
        if (slot !in 0 until MAX_ACCOUNTS) return
        val cm = CookieManager.getInstance()
        cm.flush()
        val obj = JSONObject()
        for (url in COOKIE_URLS) {
            val cookies = cm.getCookie(url)
            if (!cookies.isNullOrEmpty()) obj.put(url, cookies)
        }
        try {
            val target = cookieFile(context, slot)
            val tmp = File(context.filesDir, "account_${slot}_cookies.json.tmp")
            tmp.writeText(obj.toString())
            if (!tmp.renameTo(target)) {
                target.writeText(obj.toString())
                tmp.delete()
            }
        } catch (_: Exception) {
            // Ignore; the account will read as not logged in.
        }
    }

    fun restoreCookies(context: Context, slot: Int) {
        val f = cookieFile(context, slot)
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
                if (trimmed.isNotEmpty()) cm.setCookie(url, trimmed)
            }
        }
        cm.flush()
    }

    fun clearStoredCookies(context: Context, slot: Int) {
        try {
            cookieFile(context, slot).delete()
        } catch (e: Exception) {
        }
        try {
            metaFile(context, slot).delete()
        } catch (e: Exception) {
        }
    }

    fun clearLiveCookies(onDone: () -> Unit) {
        CookieManager.getInstance().removeAllCookies { onDone() }
        WebStorage.getInstance().deleteAllData()
    }

    fun lastUrl(context: Context, slot: Int): String {
        val f = metaFile(context, slot)
        if (!f.exists()) return HOME_URL
        return try {
            JSONObject(f.readText()).optString("lastUrl", HOME_URL)
                .takeIf { it.isNotBlank() } ?: HOME_URL
        } catch (e: Exception) {
            HOME_URL
        }
    }

    fun saveLastUrl(context: Context, slot: Int, url: String) {
        if (url.isBlank()) return
        try {
            val obj = JSONObject().put("lastUrl", url)
            metaFile(context, slot).writeText(obj.toString())
        } catch (e: Exception) {
        }
    }
}
