package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AgentConfig
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberPrimary
import com.example.ui.theme.CyberSecondary
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.CyberTertiary
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary

@Composable
fun SettingsDialog(
    currentConfig: AgentConfig,
    onDismiss: () -> Unit,
    onSave: (AgentConfig) -> Unit
) {
    var baseUrl by remember { mutableStateOf(currentConfig.baseUrl) }
    var apiKey by remember { mutableStateOf(currentConfig.apiKey) }
    var model by remember { mutableStateOf(currentConfig.model) }
    var autoFix by remember { mutableStateOf(currentConfig.autoFixErrors) }
    var continuousMode by remember { mutableStateOf(currentConfig.continuousMode) }
    var lowRamMode by remember { mutableStateOf(currentConfig.lowRamMode) }

    val presetModels = listOf(
        "gemini-2.5-flash",
        "gemini-2.5-pro",
        "gpt-4o",
        "claude-3-7-sonnet",
        "deepseek-r1",
        "deepseek-chat"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SmartToy, contentDescription = null, tint = CyberPrimary)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("Agent Proxy & Model Settings", color = CyberTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Custom Base URL / Proxy
                Text("Custom Proxy / Base URL:", color = CyberTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = CyberPrimary) },
                    modifier = Modifier.fillMaxWidth().testTag("settings_base_url_input"),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, color = CyberTextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CyberSurface,
                        unfocusedContainerColor = CyberSurface,
                        focusedBorderColor = CyberPrimary,
                        unfocusedBorderColor = CyberBorder
                    )
                )

                // API Key
                Text("API Key:", color = CyberTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = CyberSecondary) },
                    modifier = Modifier.fillMaxWidth().testTag("settings_api_key_input"),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, color = CyberTextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CyberSurface,
                        unfocusedContainerColor = CyberSurface,
                        focusedBorderColor = CyberPrimary,
                        unfocusedBorderColor = CyberBorder
                    )
                )

                // Model Selection
                Text("Select Model & Endpoint Setup:", color = CyberTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                
                // Special 2 Models Fast Switch Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // GPT-5.6-SOL Card
                    val isGptSelected = model == "gpt-5.6-sol"
                    Button(
                        onClick = {
                            model = "gpt-5.6-sol"
                            baseUrl = "https://dark-cell-12ae.ffshehzadffff.workers.dev/v1"
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isGptSelected) CyberPrimary else CyberSurfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("model_gpt5_sol_btn")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "gpt-5.6-sol",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isGptSelected) CyberBackground else CyberTextPrimary,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                "Endpoint: .../v1",
                                fontSize = 9.sp,
                                color = if (isGptSelected) CyberBackground.copy(alpha = 0.8f) else CyberSecondary
                            )
                        }
                    }

                    // OPUS-5 Card
                    val isOpusSelected = model == "opus-5"
                    Button(
                        onClick = {
                            model = "opus-5"
                            baseUrl = "https://dark-cell-12ae.ffshehzadffff.workers.dev"
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOpusSelected) CyberTertiary else CyberSurfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("model_opus5_btn")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "opus-5",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOpusSelected) CyberBackground else CyberTextPrimary,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                "Endpoint: (Root, No /)",
                                fontSize = 9.sp,
                                color = if (isOpusSelected) CyberBackground.copy(alpha = 0.8f) else CyberTertiary
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    singleLine = true,
                    label = { Text("Active Model Name", fontSize = 11.sp) },
                    placeholder = { Text("gpt-5.6-sol or opus-5", color = CyberTextSecondary) },
                    modifier = Modifier.fillMaxWidth().testTag("settings_custom_model_input"),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, color = CyberTextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CyberSurface,
                        unfocusedContainerColor = CyberSurface,
                        focusedBorderColor = CyberPrimary,
                        unfocusedBorderColor = CyberBorder
                    )
                )

                Spacer(Modifier.height(4.dp))

                // Toggle Switches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Auto-Fix Errors", color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Autonomous self-healing loop", color = CyberTextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = autoFix,
                        onCheckedChange = { autoFix = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = CyberPrimary, checkedTrackColor = CyberSurfaceVariant)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Continuous Mode", color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Multi-step background execution", color = CyberTextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = continuousMode,
                        onCheckedChange = { continuousMode = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = CyberSecondary, checkedTrackColor = CyberSurfaceVariant)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("1GB RAM Lite Mode", color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Aggressive memory recycling & zero-lag", color = CyberTextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = lowRamMode,
                        onCheckedChange = { lowRamMode = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = CyberPrimary, checkedTrackColor = CyberSurfaceVariant)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        currentConfig.copy(
                            baseUrl = baseUrl.trim(),
                            apiKey = apiKey.trim(),
                            model = model.trim(),
                            autoFixErrors = autoFix,
                            continuousMode = continuousMode,
                            lowRamMode = lowRamMode
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("settings_save_btn")
            ) {
                Text("Save Configuration", color = CyberBackground, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CyberTextSecondary)
            }
        },
        containerColor = CyberSurface,
        shape = RoundedCornerShape(16.dp)
    )
}
