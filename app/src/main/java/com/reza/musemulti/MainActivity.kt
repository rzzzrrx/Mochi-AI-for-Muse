package com.reza.musemulti

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var container: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        container = findViewById(R.id.profile_container)
    }

    override fun onResume() {
        super.onResume()
        refreshList()
    }

    private fun refreshList() {
        container.removeAllViews()
        for (i in 0 until ProfileStore.PROFILE_COUNT) {
            container.addView(buildRow(i))
        }
    }

    private fun buildRow(index: Int): LinearLayout {
        val row = layoutInflater.inflate(R.layout.item_profile, container, false) as LinearLayout

        val nameView = row.findViewById<TextView>(R.id.profile_name)
        val statusView = row.findViewById<TextView>(R.id.profile_status)
        val openButton = row.findViewById<Button>(R.id.btn_open)
        val resetButton = row.findViewById<Button>(R.id.btn_reset)

        nameView.text = ProfileStore.profileName(index)
        statusView.text = if (ProfileStore.hasCookies(this, index)) {
            "Cookies saved"
        } else {
            "Not logged in"
        }

        openButton.setOnClickListener {
            val intent = Intent(this, WebViewActivity::class.java)
            intent.putExtra(WebViewActivity.EXTRA_PROFILE_INDEX, index)
            startActivity(intent)
        }

        resetButton.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Reset cookies")
                .setMessage(
                    "Delete saved cookies for ${ProfileStore.profileName(index)}? " +
                        "This profile will be logged out and must log in again."
                )
                .setPositiveButton("Reset") { _, _ ->
                    ProfileStore.clearStoredCookies(this, index)
                    ProfileStore.clearLiveCookies { }
                    refreshList()
                    Toast.makeText(
                        this,
                        "Cookies for ${ProfileStore.profileName(index)} deleted",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Long-pressing a row also opens the profile (shortcut).
        row.setOnLongClickListener {
            openButton.performClick()
            true
        }

        return row
    }
}
