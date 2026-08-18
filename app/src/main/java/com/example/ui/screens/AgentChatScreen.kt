package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChatMessage
import com.example.model.MessageRole
import com.example.model.ToolCall
import com.example.model.ToolStatus
import com.example.ui.theme.ChatGptBorder
import com.example.ui.theme.ChatGptDarkBg
import com.example.ui.theme.ChatGptError
import com.example.ui.theme.ChatGptInputBg
import com.example.ui.theme.ChatGptSuccess
import com.example.ui.theme.ChatGptSurface
import com.example.ui.theme.ChatGptTextPrimary
import com.example.ui.theme.ChatGptTextSecondary
import com.example.ui.theme.ChatGptUserBubble
import com.example.ui.theme.ChatGptWarning
import com.example.ui.theme.GeminiBlue
import com.example.ui.theme.GeminiGlow
import com.example.ui.theme.GeminiPurple
import com.example.ui.theme.GeminiSparkle
import com.example.viewmodel.AgentViewModel

@Composable
fun AgentChatScreen(
    viewModel: AgentViewModel,
    onOpenDeveloperMenu: () -> Unit = {}
) {
    val messages by viewModel.messages.collectAsState()
    val isBusy by viewModel.isAgentBusy.collectAsState()
    val config by viewModel.config.collectAsState()

    val isListening by viewModel.voiceManager.isListening.collectAsState()
    val isSpeaking by viewModel.voiceManager.isSpeaking.collectAsState()
    val voiceStatus by viewModel.voiceManager.voiceStatus.collectAsState()
    val isContinuousActive by viewModel.voiceManager.isContinuousHotwordActive.collectAsState()

    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isBusy) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val quickQuestions = listOf(
        "Shehzad, check mobile battery & RAM",
        "Create Python prime numbers script",
        "Install and check git/curl tools",
        "Fix errors in workspace",
        "What can you do on my mobile?"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChatGptDarkBg)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        // Voice Assistant Active Banner (When 24/7 or Mic Listening)
        if (isContinuousActive || isListening || isSpeaking) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isListening) GeminiBlue.copy(alpha = 0.2f) else ChatGptSurface
                ),
                shape = RoundedCornerShape(12.dp),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Pulsing Waveform Icon
                        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                        val scale by infiniteTransition.animateFloat(
                            initialValue = 0.85f,
                            targetValue = 1.25f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(600, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "scale"
                        )

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .scale(if (isListening || isSpeaking) scale else 1f)
                                .clip(CircleShape)
                                .background(if (isListening) GeminiGlow else if (isSpeaking) ChatGptSuccess else GeminiPurple),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (isSpeaking) Icons.Default.VolumeUp else Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = ChatGptDarkBg,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        Column {
                            Text(
                                if (isSpeaking) "Shehzad AI Speaking..." else if (isListening) "Listening for command..." else "24/7 Voice Ready (Say 'Shehzad')",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ChatGptTextPrimary
                            )
                            Text(
                                voiceStatus,
                                fontSize = 10.sp,
                                color = ChatGptTextSecondary
                            )
                        }
                    }

                    if (isSpeaking) {
                        IconButton(
                            onClick = { viewModel.voiceManager.stopSpeaking() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop voice", tint = ChatGptError)
                        }
                    }
                }
            }
        }

        // Fast Dual Model Chips (gpt-5.6-sol vs opus-5)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val isGpt = config.model == "gpt-5.6-sol"
            FilterChip(
                selected = isGpt,
                onClick = {
                    viewModel.updateConfig(
                        config.copy(
                            model = "gpt-5.6-sol",
                            baseUrl = "https://dark-cell-12ae.ffshehzadffff.workers.dev/v1"
                        )
                    )
                },
                label = { Text("⚡ gpt-5.6-sol (/v1)", fontSize = 11.sp, fontWeight = if (isGpt) FontWeight.Bold else FontWeight.Normal) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GeminiBlue,
                    selectedLabelColor = Color.White,
                    containerColor = ChatGptSurface,
                    labelColor = ChatGptTextSecondary
                ),
                modifier = Modifier.weight(1f).testTag("chip_gpt5")
            )

            val isOpus = config.model == "opus-5"
            FilterChip(
                selected = isOpus,
                onClick = {
                    viewModel.updateConfig(
                        config.copy(
                            model = "opus-5",
                            baseUrl = "https://dark-cell-12ae.ffshehzadffff.workers.dev"
                        )
                    )
                },
                label = { Text("🧠 opus-5 (Root)", fontSize = 11.sp, fontWeight = if (isOpus) FontWeight.Bold else FontWeight.Normal) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = GeminiPurple,
                    selectedLabelColor = ChatGptDarkBg,
                    containerColor = ChatGptSurface,
                    labelColor = ChatGptTextSecondary
                ),
                modifier = Modifier.weight(1f).testTag("chip_opus5")
            )
        }

        // Quick Suggestions Horizontal Carousel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickQuestions.forEach { question ->
                SuggestionChip(
                    onClick = {
                        inputText = question
                        viewModel.sendMessage(question, speakOut = true)
                        inputText = ""
                    },
                    label = { Text(question, fontSize = 11.sp, color = ChatGptTextSecondary) },
                    colors = SuggestionChipDefaults.suggestionChipColors(containerColor = ChatGptSurface),
                    border = SuggestionChipDefaults.suggestionChipBorder(enabled = true, borderColor = ChatGptBorder)
                )
            }
        }

        // Chat Message History
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                if (msg.role == MessageRole.TOOL) {
                    CollapsibleToolResult(msg.content)
                } else {
                    GeminiMessageBubble(
                        msg = msg,
                        onSpeak = { viewModel.voiceManager.speak(msg.content) },
                        onAutoFix = { viewModel.triggerAutoFixForLastError() }
                    )
                }
            }

            if (isBusy) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = GeminiBlue,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Shehzad AI thinking & executing on mobile...",
                            fontSize = 12.sp,
                            color = ChatGptTextSecondary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // ChatGPT / Gemini Style Pill Input Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ChatGptInputBg, RoundedCornerShape(26.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Voice Mic Button
            IconButton(
                onClick = {
                    if (isListening) {
                        viewModel.voiceManager.stopListening()
                    } else {
                        viewModel.voiceManager.startListening()
                    }
                },
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isListening) GeminiGlow else Color.Transparent)
                    .testTag("chat_voice_mic_btn")
            ) {
                Icon(
                    if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = "Voice Input",
                    tint = if (isListening) ChatGptDarkBg else GeminiGlow
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                placeholder = {
                    Text(
                        "Ask Shehzad or give voice command...",
                        fontSize = 13.sp,
                        color = ChatGptTextSecondary
                    )
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = ChatGptTextPrimary,
                    fontSize = 13.sp
                ),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (inputText.isNotBlank()) {
                        viewModel.sendMessage(inputText)
                        inputText = ""
                    }
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent
                )
            )

            // Send Button
            IconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        viewModel.sendMessage(inputText)
                        inputText = ""
                    }
                },
                enabled = !isBusy && inputText.isNotBlank(),
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (inputText.isNotBlank() && !isBusy) GeminiBlue else ChatGptSurface)
                    .testTag("chat_send_btn")
            ) {
                Icon(
                    Icons.Default.Send,
                    contentDescription = "Send",
                    tint = if (inputText.isNotBlank() && !isBusy) Color.White else ChatGptTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun GeminiMessageBubble(
    msg: ChatMessage,
    onSpeak: () -> Unit,
    onAutoFix: () -> Unit
) {
    val isUser = msg.role == MessageRole.USER
    val isError = msg.isError

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(if (isUser) 0.85f else 0.98f),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
        ) {
            if (!isUser) {
                // Sparkle AI Icon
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
            }

            Card(
                modifier = Modifier.weight(1f, fill = false),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        isUser -> ChatGptUserBubble
                        isError -> ChatGptError.copy(alpha = 0.15f)
                        else -> ChatGptSurface
                    }
                ),
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isUser) 16.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 16.dp
                ),
                border = if (isError) CardDefaults.outlinedCardBorder() else null
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = msg.content,
                        color = if (isError) ChatGptError else ChatGptTextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )

                    // Embedded Tool Call Badges
                    if (msg.toolCalls.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        msg.toolCalls.forEach { tc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ChatGptDarkBg, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Build, contentDescription = null, tint = GeminiPurple, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tc.name, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = GeminiPurple)
                                }
                                Icon(
                                    if (tc.status == ToolStatus.SUCCESS) Icons.Default.CheckCircle else Icons.Default.AutoFixHigh,
                                    contentDescription = null,
                                    tint = if (tc.status == ToolStatus.SUCCESS) ChatGptSuccess else ChatGptWarning,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    // Bottom Action Bar on Message
                    if (!isUser) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onSpeak,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Default.VolumeUp,
                                    contentDescription = "Read aloud",
                                    tint = ChatGptTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            if (isError) {
                                Button(
                                    onClick = onAutoFix,
                                    colors = ButtonDefaults.buttonColors(containerColor = ChatGptWarning),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = ChatGptDarkBg, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Auto-Fix", color = ChatGptDarkBg, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CollapsibleToolResult(resultContent: String) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = ChatGptSurface),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ChatGptSuccess, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Agent Actions Executed",
                        fontSize = 11.sp,
                        color = ChatGptSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = ChatGptTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        resultContent,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = ChatGptTextSecondary,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}
