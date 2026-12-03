package com.reza.mochiai

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.reza.mochiai.ui.LoginActivity
import com.reza.mochiai.ui.MochiAppScreen
import com.reza.mochiai.ui.theme.MochiAITheme

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    private val loginLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val slot = result.data?.getIntExtra(LoginActivity.EXTRA_SLOT, -1) ?: -1
        if (result.resultCode == Activity.RESULT_OK && slot >= 0) {
            viewModel.onAccountConnected(slot)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val darkTheme by viewModel.darkTheme.collectAsState()
            MochiAITheme(darkTheme = darkTheme) {
                MochiAppScreen(
                    viewModel = viewModel,
                    onConnectAccount = { slot ->
                        val intent = Intent(this, LoginActivity::class.java)
                            .putExtra(LoginActivity.EXTRA_SLOT, slot)
                        loginLauncher.launch(intent)
                    },
                )
            }
        }
    }
}
