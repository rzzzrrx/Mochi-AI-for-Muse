package com.reza.mochiai.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.reza.mochiai.AppViewModel
import com.reza.mochiai.Tab
import com.reza.mochiai.ui.components.EditAgentSheet
import com.reza.mochiai.ui.screens.ChatRoomScreen
import com.reza.mochiai.ui.screens.ChatScreen
import com.reza.mochiai.ui.screens.CodeScreen
import com.reza.mochiai.ui.screens.RoomDetailScreen
import com.reza.mochiai.ui.screens.RoomsScreen
import com.reza.mochiai.ui.screens.SettingsScreen
import com.reza.mochiai.ui.screens.StudioScreen

private fun subtitleFor(tab: Tab): String = when (tab) {
    Tab.Chat -> "Chatroom"
    Tab.Studio -> "Media Studio"
    Tab.Code -> "Coding"
    Tab.Rooms -> "Fun Rooms"
}

@Composable
fun MochiAppScreen(
    viewModel: AppViewModel,
    onConnectAccount: (Int) -> Unit,
) {
    val agents by viewModel.agents.collectAsState()
    val darkTheme by viewModel.darkTheme.collectAsState()
    val editingAgent = viewModel.editingAgent
    val inDetailScreen = viewModel.showSettings || viewModel.openAgentId != null || viewModel.openRoomId != null

    BackHandler(enabled = viewModel.openRoomId != null && !viewModel.showSettings) { viewModel.closeRoom() }
    BackHandler(enabled = viewModel.openAgentId != null && !viewModel.showSettings) { viewModel.closeChat() }
    BackHandler(enabled = viewModel.showSettings) { viewModel.closeSettings() }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.BubbleChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Mochi AI", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (viewModel.showSettings) "Settings" else subtitleFor(viewModel.currentTab),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                // API key / settings shortcut with missing-key dot indicator
                IconButton(onClick = { viewModel.openSettings() }) {
                    Box {
                        Icon(Icons.Filled.Key, contentDescription = "Settings and API key")
                        if (!viewModel.hasApiKey) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error),
                            )
                        }
                    }
                }
                // Theme toggle pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    onClick = { viewModel.toggleTheme() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (darkTheme) "Switch to Warm Cream theme" else "Switch to Deep Espresso theme",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (darkTheme) "Dark" else "Cream",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (!inDetailScreen) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    val items = listOf(
                        Triple(Tab.Chat, "Chat", Icons.Filled.ChatBubble to Icons.Outlined.ChatBubbleOutline),
                        Triple(Tab.Studio, "Studio", Icons.Filled.Palette to Icons.Outlined.Palette),
                        Triple(Tab.Code, "Code", Icons.Filled.Code to Icons.Outlined.Code),
                        Triple(Tab.Rooms, "Rooms", Icons.Filled.Groups to Icons.Outlined.Groups),
                    )
                    for ((tab, label, icons) in items) {
                        val selected = viewModel.currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                Icon(
                                    if (selected) icons.first else icons.second,
                                    contentDescription = label,
                                )
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            when {
                viewModel.showSettings -> SettingsScreen(
                    viewModel = viewModel,
                    onConnectAccount = onConnectAccount,
                    onBack = { viewModel.closeSettings() },
                )
                viewModel.openAgentId != null -> {
                    val agent = agents.firstOrNull { it.accountId == viewModel.openAgentId }
                    if (agent != null) {
                        ChatRoomScreen(viewModel = viewModel, agent = agent)
                    } else {
                        ChatScreen(viewModel = viewModel, onConnectAccount = onConnectAccount)
                    }
                }
                viewModel.openRoomId != null -> RoomDetailScreen(viewModel = viewModel)
                viewModel.currentTab == Tab.Chat -> ChatScreen(
                    viewModel = viewModel,
                    onConnectAccount = onConnectAccount,
                )
                viewModel.currentTab == Tab.Studio -> StudioScreen(
                    viewModel = viewModel,
                    onConnectAccount = onConnectAccount,
                )
                viewModel.currentTab == Tab.Code -> CodeScreen(
                    viewModel = viewModel,
                    onConnectAccount = onConnectAccount,
                )
                viewModel.currentTab == Tab.Rooms -> RoomsScreen(
                    viewModel = viewModel,
                    onConnectAccount = onConnectAccount,
                )
            }
        }
    }

    if (editingAgent != null) {
        EditAgentSheet(
            agent = editingAgent,
            onDismiss = { viewModel.cancelEditAgent() },
            onSave = { name, speciality -> viewModel.saveEditedAgent(name, speciality) },
        )
    }
}
