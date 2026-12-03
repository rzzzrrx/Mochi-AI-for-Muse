package com.reza.musemulti

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.os.Message
import android.view.MotionEvent
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

/**
 * WebView screen for one profile.
 *
 * Cookie isolation between profiles is done with save/restore
 * (see ProfileStore): Android WebView has only one global CookieManager,
 * so when switching profiles the active cookies are saved to the profile
 * file, the WebView cookies are cleared, then the target profile's
 * cookies are restored.
 */
class WebViewActivity : Activity() {

    companion object {
        const val EXTRA_PROFILE_INDEX = "profile_index"

        private const val DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    }

    private lateinit var webView: WebView
    private lateinit var titleView: TextView
    private lateinit var modeButton: Button
    private lateinit var switchButton: ImageButton
    private lateinit var defaultUserAgent: String

    private var currentIndex: Int = 0

    // State for the drag button.
    private var dragDownX = 0f
    private var dragDownY = 0f
    private var dragOffsetX = 0f
    private var dragOffsetY = 0f
    private var dragMoved = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_webview)

        currentIndex = intent.getIntExtra(EXTRA_PROFILE_INDEX, 0)

        webView = findViewById(R.id.webview)
        titleView = findViewById(R.id.webview_title)
        modeButton = findViewById(R.id.btn_mode)
        switchButton = findViewById(R.id.btn_switch_profile)

        defaultUserAgent = WebSettings.getDefaultUserAgent(this)

        setupWebView()
        setupToolbar()
        setupFloatingButton()

        // Start from a clean state, then restore this profile's cookies.
        ProfileStore.clearLiveCookies {
            runOnUiThread {
                ProfileStore.restoreCookies(this, currentIndex)
                applyUserAgent()
                webView.loadUrl(ProfileStore.lastUrl(this, currentIndex))
                updateTitle()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateTitle()
    }

    override fun onPause() {
        super.onPause()
        saveCurrentState()
    }

    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            saveCurrentState()
            super.onBackPressed()
        }
    }

    // ---------- setup ----------

    private fun setupWebView() {
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.setSupportMultipleWindows(true)

        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(webView, true)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                // Let the WebView handle all navigation.
                return false
            }

            override fun onPageFinished(view: WebView, url: String) {
                saveCurrentState()
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            // Login sometimes opens a new window (popup). Open its URL
            // in the same WebView instead of a separate window.
            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message
            ): Boolean {
                val tempView = WebView(this@WebViewActivity)
                tempView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        v: WebView,
                        request: WebResourceRequest
                    ): Boolean {
                        webView.loadUrl(request.url.toString())
                        return true
                    }
                }
                (resultMsg.obj as WebView.WebViewTransport).webView = tempView
                resultMsg.sendToTarget()
                return true
            }
        }
    }

    private fun setupToolbar() {
        findViewById<Button>(R.id.btn_back).setOnClickListener {
            onBackPressed()
        }

        modeButton.setOnClickListener {
            val desktop = !ProfileStore.isDesktopMode(this, currentIndex)
            ProfileStore.setDesktopMode(this, currentIndex, desktop)
            applyUserAgent()
            webView.reload()
            updateTitle()
            Toast.makeText(
                this,
                if (desktop) "Desktop mode" else "Phone mode",
                Toast.LENGTH_SHORT
            ).show()
        }

        findViewById<Button>(R.id.btn_reset).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Reset cookies")
                .setMessage(
                    "Delete cookies for ${ProfileStore.profileName(currentIndex)}? " +
                        "This profile will be logged out and must log in again."
                )
                .setPositiveButton("Reset") { _, _ ->
                    ProfileStore.clearStoredCookies(this, currentIndex)
                    ProfileStore.clearLiveCookies {
                        runOnUiThread {
                            webView.loadUrl(ProfileStore.HOME_URL)
                            Toast.makeText(
                                this,
                                "Cookies for ${ProfileStore.profileName(currentIndex)} deleted",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    /**
     * Small floating button to switch profiles.
     * Draggable so it does not cover the send button.
     * Tap to open the profile switcher dialog.
     */
    private fun setupFloatingButton() {
        switchButton.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    dragDownX = event.rawX
                    dragDownY = event.rawY
                    dragOffsetX = v.x - event.rawX
                    dragOffsetY = v.y - event.rawY
                    dragMoved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(event.rawX - dragDownX) > 12 ||
                        abs(event.rawY - dragDownY) > 12
                    ) {
                        dragMoved = true
                    }
                    if (dragMoved) {
                        val parent = v.parent as View
                        val newX = (event.rawX + dragOffsetX)
                            .coerceIn(0f, (parent.width - v.width).toFloat())
                        val newY = (event.rawY + dragOffsetY)
                            .coerceIn(0f, (parent.height - v.height).toFloat())
                        v.x = newX
                        v.y = newY
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragMoved) v.performClick()
                    true
                }
                else -> false
            }
        }
        switchButton.setOnClickListener { showProfileSwitcher() }
    }

    private fun showProfileSwitcher() {
        val names = Array(ProfileStore.PROFILE_COUNT) { i ->
            val mark = if (i == currentIndex) " (active)" else ""
            ProfileStore.profileName(i) + mark
        }
        AlertDialog.Builder(this)
            .setTitle("Switch profile")
            .setItems(names) { _, which ->
                switchProfile(which)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ---------- profile logic ----------

    private fun switchProfile(newIndex: Int) {
        if (newIndex == currentIndex) return
        saveCurrentState()
        ProfileStore.clearLiveCookies {
            runOnUiThread {
                currentIndex = newIndex
                ProfileStore.restoreCookies(this, newIndex)
                applyUserAgent()
                webView.loadUrl(ProfileStore.lastUrl(this, newIndex))
                updateTitle()
            }
        }
    }

    private fun saveCurrentState() {
        if (!::webView.isInitialized) return
        ProfileStore.saveCookies(this, currentIndex)
        webView.url?.let { ProfileStore.saveLastUrl(this, currentIndex, it) }
    }

    private fun applyUserAgent() {
        val settings = webView.settings
        if (ProfileStore.isDesktopMode(this, currentIndex)) {
            settings.userAgentString = DESKTOP_UA
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
        } else {
            settings.userAgentString = defaultUserAgent
            settings.useWideViewPort = false
            settings.loadWithOverviewMode = false
        }
    }

    private fun updateTitle() {
        val mode = if (ProfileStore.isDesktopMode(this, currentIndex)) "PC" else "Phone"
        titleView.text = "${ProfileStore.profileName(currentIndex)} • $mode"
        modeButton.text = if (ProfileStore.isDesktopMode(this, currentIndex)) "Phone" else "PC"
    }
}
