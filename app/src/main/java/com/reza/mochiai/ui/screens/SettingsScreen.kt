package com.reza.mochiai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.reza.mochiai.AppViewModel
import com.reza.mochiai.BuildConfig
import com.reza.mochiai.data.db.ConnectedAgentEntity
import com.reza.mochiai.ui.components.AnimatedAgentAvatar

/** Settings: Meta API key, theme, accounts, honest notes. */
@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    onConnectAccount: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val agents by viewModel.agents.collectAsState()
    val darkTheme by viewModel.darkTheme.collectAsState()
    var keyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var keySavedFlash by remember { mutableStateOf(false) }
    var pendingDisconnectAgent by remember { mutableStateOf<ConnectedAgentEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }

        // API key
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Meta API Key", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "Agent replies use the Meta Model API (muse-spark-1.3). " +
                        "There is no official Muse AI API for third-party apps, so the app " +
                        "uses your own Meta key instead. Get one at dev.meta.ai — " +
                        "it is stored encrypted on this phone and never leaves it except " +
                        "as a Bearer token to api.meta.ai.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!viewModel.isKeystoreAvailable) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "Android Keystore is unavailable on this device. Encrypted API key storage cannot be initialized.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                if (viewModel.hasApiKey) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                        Text(
                            "Key saved",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                        Spacer(Modifier.weight(1f))
                        OutlinedButton(
                            onClick = { viewModel.testApiConnection() },
                            enabled = !viewModel.apiTestLoading,
                        ) {
                            if (viewModel.apiTestLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text("Test")
                        }
                        OutlinedButton(onClick = {
                            viewModel.clearApiKey()
                            keySavedFlash = false
                        }) {
                            Text("Remove")
                        }
                    }
                }
                viewModel.apiTestStatus?.let { status ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (status.success) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.errorContainer,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            status.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (status.success) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = {
                        keyInput = it
                        keySavedFlash = false
                    },
                    placeholder = { Text("Paste your Meta API key…") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showKey) "Hide API key" else "Show API key",
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        if (keyInput.isNotBlank()) {
                            val saved = viewModel.saveApiKey(keyInput)
                            if (saved) {
                                keyInput = ""
                                keySavedFlash = true
                            }
                        }
                    },
                    enabled = keyInput.isNotBlank() && viewModel.isKeystoreAvailable,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (keySavedFlash) "Key saved ✓" else "Save Key", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Appearance
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Dark theme", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (darkTheme) "Deep Espresso" else "Warm Cream",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = darkTheme, onCheckedChange = { viewModel.toggleTheme() })
            }
        }

        // Accounts
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Muse Accounts", style = MaterialTheme.typography.titleMedium)
                if (agents.isEmpty()) {
                    Text(
                        "No accounts connected.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                for (agent in agents) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedAgentAvatar(agent = agent, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(agent.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                agent.speciality,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { pendingDisconnectAgent = agent }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Disconnect ${agent.displayName}",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
                if (agents.size < 5) {
                    OutlinedButton(
                        onClick = { viewModel.firstFreeSlot()?.let(onConnectAccount) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Connect Muse Account")
                    }
                }
            }
        }

        // About / honest notes
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("About Mochi AI", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Mochi AI ${BuildConfig.VERSION_NAME} — local-first. Chats, rooms, plans, and code stay in " +
                        "a Room database on this phone. Account sessions are cookies " +
                        "saved locally per account; no passwords are stored.\n\n" +
                        "Honest limits: agent replies come from the Meta Model API with " +
                        "your key, not from an official Muse API (none exists for " +
                        "third-party apps). Studio produces art-direction briefs — " +
                        "picture/audio files are not rendered yet; that needs a media " +
                        "generation backend.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    pendingDisconnectAgent?.let { agent ->
        AlertDialog(
            onDismissRequest = { pendingDisconnectAgent = null },
            title = { Text("Disconnect ${agent.displayName}?") },
            text = {
                Text(
                    "This removes the saved session cookies and deletes the local 1-on-1 chat history for ${agent.displayName}."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.disconnectAgent(agent)
                        pendingDisconnectAgent = null
                    }
                ) {
                    Text("Disconnect", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDisconnectAgent = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}
