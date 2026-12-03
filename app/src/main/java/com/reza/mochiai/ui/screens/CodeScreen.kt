package com.reza.mochiai.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.reza.mochiai.AppViewModel
import com.reza.mochiai.ui.components.AnimatedAgentAvatar
import com.reza.mochiai.ui.theme.SplineSansMonoFamily

/** Tab 3 — Swappable Coding Workspace (from the Stitch design). */
@Composable
fun CodeScreen(viewModel: AppViewModel) {
    val agents by viewModel.agents.collectAsState()
    val session = viewModel.codeSession
    val codeAgent = agents.firstOrNull { it.speciality == "Coding" } ?: agents.firstOrNull()
    var askText by remember { mutableStateOf("") }
    var consultText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Agent header + swap control
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (codeAgent != null) {
                    AnimatedAgentAvatar(agent = codeAgent, size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                }
                Column {
                    Text(
                        if (codeAgent != null) "${codeAgent.displayName} · Coder"
                        else "No agent connected",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "Planning & Coding Boxes",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (session?.workspaceMode == "CODING_CONSULT_DUAL") {
                Button(
                    onClick = { viewModel.swapCodeBoxes() },
                    shape = RoundedCornerShape(999.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                    ),
                ) {
                    Icon(Icons.Filled.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Swap Boxes", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (session == null) {
            Text("Loading workspace…", style = MaterialTheme.typography.bodyMedium)
            return
        }

        if (session.workspaceMode == "PLANNING_SINGLE") {
            PlanningBox(
                plan = session.planMarkdown,
                onPlanChange = { viewModel.setPlanMarkdown(it) },
                onUseCoding = { viewModel.switchToCoding() },
            )
        } else {
            TextButton(onClick = { viewModel.backToPlanning() }) {
                Text("← Back to Planning", style = MaterialTheme.typography.labelLarge)
            }
            val codingFirst = session.topBox == "CODING"
            AnimatedContent(
                targetState = codingFirst,
                label = "box-swap",
            ) { first ->
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (first) {
                        CodingBox(
                            code = session.codeContent,
                            onCodeChange = { viewModel.setCodeContent(it) },
                            askText = askText,
                            onAskChange = { askText = it },
                            onRun = {
                                viewModel.runCode(askText)
                                askText = ""
                            },
                            running = viewModel.codeRunning,
                            status = "Active",
                        )
                        ConsultBox(
                            notes = session.consultNotes,
                            consultText = consultText,
                            onConsultChange = { consultText = it },
                            onAsk = {
                                viewModel.askConsult(consultText)
                                consultText = ""
                            },
                            running = viewModel.codeRunning,
                        )
                    } else {
                        ConsultBox(
                            notes = session.consultNotes,
                            consultText = consultText,
                            onConsultChange = { consultText = it },
                            onAsk = {
                                viewModel.askConsult(consultText)
                                consultText = ""
                            },
                            running = viewModel.codeRunning,
                        )
                        CodingBox(
                            code = session.codeContent,
                            onCodeChange = { viewModel.setCodeContent(it) },
                            askText = askText,
                            onAskChange = { askText = it },
                            onRun = {
                                viewModel.runCode(askText)
                                askText = ""
                            },
                            running = viewModel.codeRunning,
                            status = "Active",
                        )
                    }
                }
            }
        }

        viewModel.codeError?.let { error ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, active: Boolean) {
    val container = if (active) MaterialTheme.colorScheme.secondaryContainer
    else MaterialTheme.colorScheme.surfaceContainerHigh
    val content = if (active) MaterialTheme.colorScheme.onSecondaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant
    androidx.compose.material3.Surface(
        shape = RoundedCornerShape(999.dp),
        color = container,
        contentColor = content,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun PlanningBox(
    plan: String,
    onPlanChange: (String) -> Unit,
    onUseCoding: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Architecture,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Planning Box", style = MaterialTheme.typography.titleMedium)
                }
                StatusPill("Active", active = true)
            }
            OutlinedTextField(
                value = plan,
                onValueChange = onPlanChange,
                minLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Swap out when done",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onUseCoding,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text("Use Coding", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun CodingBox(
    code: String,
    onCodeChange: (String) -> Unit,
    askText: String,
    onAskChange: (String) -> Unit,
    onRun: () -> Unit,
    running: Boolean,
    status: String,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Terminal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Coding Box", style = MaterialTheme.typography.titleMedium)
                }
                StatusPill(status, active = status == "Active")
            }
            // Monospace code block
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = onCodeChange,
                    minLines = 6,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = SplineSansMonoFamily
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = askText,
                    onValueChange = onAskChange,
                    placeholder = { Text("Ask to update or refactor…") },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onRun,
                    enabled = !running,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    if (running) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text("Run", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsultBox(
    notes: String,
    consultText: String,
    onConsultChange: (String) -> Unit,
    onAsk: () -> Unit,
    running: Boolean,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Terminal,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(Modifier.width(8.dp))
                Text("Consulting Box", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                notes.ifBlank { "Ask about bugs, refactors, or trade-offs — answers land here." },
                style = MaterialTheme.typography.bodyMedium,
                color = if (notes.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = consultText,
                    onValueChange = onConsultChange,
                    placeholder = { Text("Ask about this code…") },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onAsk,
                    enabled = !running,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text("Ask", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
