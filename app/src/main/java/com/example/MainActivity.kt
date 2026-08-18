package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SettingsDialog
import com.example.ui.screens.AgentChatScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.TerminalScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.ChatGptBorder
import com.example.ui.theme.ChatGptDarkBg
import com.example.ui.theme.ChatGptSuccess
import com.example.ui.theme.ChatGptSurface
import com.example.ui.theme.ChatGptTextPrimary
import com.example.ui.theme.ChatGptTextSecondary
import com.example.ui.theme.GeminiBlue
import com.example.ui.theme.GeminiGlow
import com.example.ui.theme.GeminiPurple
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AgentViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: AgentViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Handle Default Assistant Launch (when user presses home button / assistant gesture)
        val isAssistIntent = intent?.action == Intent.ACTION_ASSIST ||
                intent?.action == Intent.ACTION_VOICE_COMMAND

        setContent {
            MyApplicationTheme {
                ShehzadAssistantApp(
                    viewModel = viewModel,
                    isAssistLaunch = isAssistIntent
                )
            }
        }
    }
}

enum class ActiveAgentSheet {
    NONE, TERMINAL, WORKSPACE, DIAGNOSTICS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShehzadAssistantApp(
    viewModel: AgentViewModel,
    isAssistLaunch: Boolean = false
) {
    val context = LocalContext.current
    var showSettings by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(ActiveAgentSheet.NONE) }

    val isContinuousActive by viewModel.voiceManager.isContinuousHotwordActive.collectAsState()
    val config by viewModel.config.collectAsState()

    // Permissions launcher
    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshWorkspaceFiles()
    }

    LaunchedEffect(Unit) {
        val permsToRequest = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionsLauncher.launch(permsToRequest.toTypedArray())

        if (isAssistLaunch) {
            viewModel.sendMessage("Voice Assistant Activated: Ready for commands.", speakOut = true)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ChatGptDarkBg,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(GeminiBlue, GeminiPurple)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Shehzad AI",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = ChatGptTextPrimary
                        )
                    }
                },
                navigationIcon = {
                    // 24/7 Always Active Hotword Toggle Button
                    Button(
                        onClick = { viewModel.toggleContinuous24x7Assistant() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isContinuousActive) ChatGptSuccess else ChatGptSurface
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .height(34.dp)
                            .testTag("continuous_voice_toggle_btn")
                    ) {
                        Icon(
                            if (isContinuousActive) Icons.Default.HeadsetMic else Icons.Default.PowerSettingsNew,
                            contentDescription = "24/7 Voice Assistant",
                            tint = if (isContinuousActive) ChatGptDarkBg else ChatGptTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (isContinuousActive) "24/7 ON" else "Active 24h",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isContinuousActive) ChatGptDarkBg else ChatGptTextPrimary
                        )
                    }
                },
                actions = {
                    // Feature Menu Dropdown
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("topbar_menu_btn")
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "Menu",
                            tint = ChatGptTextPrimary
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(ChatGptSurface)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (isContinuousActive) "Stop 24/7 Voice Assistant" else "Start 24/7 Voice Assistant",
                                    color = if (isContinuousActive) ChatGptSuccess else ChatGptTextPrimary
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.HeadsetMic, contentDescription = null, tint = if (isContinuousActive) ChatGptSuccess else GeminiGlow)
                            },
                            onClick = {
                                showMenu = false
                                viewModel.toggleContinuous24x7Assistant()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Set as Default Mobile Assistant", color = ChatGptTextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Default.SmartToy, contentDescription = null, tint = GeminiBlue)
                            },
                            onClick = {
                                showMenu = false
                                try {
                                    val intent = Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    try {
                                        val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "Open Settings -> Default Apps -> Digital Assistant -> Select Shehzad AI", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Terminal & Shell Console", color = ChatGptTextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Default.Terminal, contentDescription = null, tint = ChatGptSuccess)
                            },
                            onClick = {
                                showMenu = false
                                activeSheet = ActiveAgentSheet.TERMINAL
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Workspace Files & Code", color = ChatGptTextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Default.Code, contentDescription = null, tint = GeminiPurple)
                            },
                            onClick = {
                                showMenu = false
                                activeSheet = ActiveAgentSheet.WORKSPACE
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("System Diagnostics & RAM", color = ChatGptTextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Default.Security, contentDescription = null, tint = GeminiGlow)
                            },
                            onClick = {
                                showMenu = false
                                activeSheet = ActiveAgentSheet.DIAGNOSTICS
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("API & Model Settings", color = ChatGptTextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Default.Settings, contentDescription = null, tint = ChatGptTextSecondary)
                            },
                            onClick = {
                                showMenu = false
                                showSettings = true
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = ChatGptDarkBg,
                    titleContentColor = ChatGptTextPrimary
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Main ChatGPT & Gemini Conversational Chat Screen
            AgentChatScreen(
                viewModel = viewModel,
                onOpenDeveloperMenu = { showMenu = true }
            )
        }
    }

    // Modal Bottom Sheets for Developer & System Features (Accessed via Top Menu)
    if (activeSheet != ActiveAgentSheet.NONE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = ActiveAgentSheet.NONE },
            sheetState = sheetState,
            containerColor = ChatGptDarkBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
            ) {
                when (activeSheet) {
                    ActiveAgentSheet.TERMINAL -> {
                        TerminalScreen(viewModel = viewModel)
                    }
                    ActiveAgentSheet.WORKSPACE -> {
                        WorkspaceScreen(
                            viewModel = viewModel,
                            onNavigateToChat = { activeSheet = ActiveAgentSheet.NONE },
                            onNavigateToTerminal = { activeSheet = ActiveAgentSheet.TERMINAL }
                        )
                    }
                    ActiveAgentSheet.DIAGNOSTICS -> {
                        DiagnosticsScreen(
                            viewModel = viewModel,
                            onRequestPermissions = {
                                val permsToRequest = mutableListOf(
                                    Manifest.permission.RECORD_AUDIO,
                                    Manifest.permission.CAMERA,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                permissionsLauncher.launch(permsToRequest.toTypedArray())
                            }
                        )
                    }
                    ActiveAgentSheet.NONE -> {}
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            currentConfig = config,
            onDismiss = { showSettings = false },
            onSave = { updated -> viewModel.updateConfig(updated) }
        )
    }
}
