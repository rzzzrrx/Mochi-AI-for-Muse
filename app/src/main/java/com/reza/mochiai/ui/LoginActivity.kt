package com.reza.mochiai.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.reza.mochiai.data.accounts.AccountStore
import com.reza.mochiai.ui.theme.MochiAITheme

/**
 * WebView login to muse.ai for one account slot (honest approach, same as
 * Muse Multi). The user logs in manually; tapping Done saves that slot's
 * cookies locally. Google sign-in is blocked inside WebView by Google
 * (disallowed_useragent) — that limitation is shown on screen.
 */
class LoginActivity : ComponentActivity() {

    companion object {
        const val EXTRA_SLOT = "slot"
    }

    private var slot: Int = 0
    private var webView: WebView? = null
    private var done by mutableStateOf(false)

    @OptIn(ExperimentalMaterial3Api::class)
    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        slot = intent.getIntExtra(EXTRA_SLOT, 0)

        setContent {
            MochiAITheme(darkTheme = false) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("Connect Muse Account ${slot + 1}") },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cancel")
                                }
                            },
                            actions = {
                                IconButton(onClick = { finishWithResult() }) {
                                    Icon(Icons.Filled.Check, contentDescription = "Done — I'm logged in")
                                }
                            },
                        )
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        Text(
                            "Log in on muse.ai, then tap ✓ Done. " +
                                "Google sign-in does not work inside this WebView.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).also { wv ->
                                    webView = wv
                                    val settings: WebSettings = wv.settings
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.databaseEnabled = true
                                    settings.setSupportMultipleWindows(true)
                                    val cm = CookieManager.getInstance()
                                    cm.setAcceptCookie(true)
                                    cm.setAcceptThirdPartyCookies(wv, true)
                                    wv.webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            view: WebView,
                                            request: WebResourceRequest,
                                        ): Boolean = false

                                        override fun onPageFinished(view: WebView, url: String) {
                                            url.let { AccountStore.saveLastUrl(ctx, slot, it) }
                                        }
                                    }
                                    wv.webChromeClient = WebChromeClient()
                                    // Start clean, restore this slot's cookies, open last page.
                                    AccountStore.clearLiveCookies {
                                        runOnUiThread {
                                            AccountStore.restoreCookies(ctx, slot)
                                            wv.loadUrl(AccountStore.lastUrl(ctx, slot))
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        webView?.let { AccountStore.saveCookies(this, slot) }
        webView?.url?.let { AccountStore.saveLastUrl(this, slot, it) }
    }

    private fun finishWithResult() {
        if (done) return
        done = true
        AccountStore.saveCookies(this, slot)
        webView?.url?.let { AccountStore.saveLastUrl(this, slot, it) }
        if (AccountStore.hasCookies(this, slot)) {
            setResult(
                Activity.RESULT_OK,
                Intent().putExtra(EXTRA_SLOT, slot),
            )
            finish()
        } else {
            Toast.makeText(
                this,
                "No login detected yet — log in on muse.ai first, then tap Done.",
                Toast.LENGTH_LONG,
            ).show()
            done = false
        }
    }
}
