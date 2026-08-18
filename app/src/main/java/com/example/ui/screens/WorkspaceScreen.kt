package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.example.model.ProjectFile
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberCodeBg
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberPrimary
import com.example.ui.theme.CyberSecondary
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberTerminalGreen
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.CyberWarning
import com.example.viewmodel.AgentViewModel

@Composable
fun WorkspaceScreen(
    viewModel: AgentViewModel,
    onNavigateToChat: () -> Unit = {},
    onNavigateToTerminal: () -> Unit = {}
) {
    val files by viewModel.workspaceFiles.collectAsState()
    val activeFile by viewModel.activeEditorFile.collectAsState()
    var editorContent by remember(activeFile?.path) {
        mutableStateOf(activeFile?.content ?: "")
    }

    var showNewFileDialog by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("") }
    var fileToDelete by remember { mutableStateOf<ProjectFile?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBackground)
            .padding(12.dp)
    ) {
        // Workspace Top Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Folder,
                        contentDescription = "Workspace",
                        tint = CyberPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Code Workspace (${files.size} files)",
                        color = CyberTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row {
                    IconButton(
                        onClick = { viewModel.refreshWorkspaceFiles() },
                        modifier = Modifier.testTag("workspace_refresh_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = CyberTextSecondary)
                    }

                    IconButton(
                        onClick = { showNewFileDialog = true },
                        modifier = Modifier.testTag("workspace_new_file_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "New File", tint = CyberSecondary)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Horizontal File Tabs Carousel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            files.filter { !it.isDirectory }.forEach { file ->
                val isSelected = activeFile?.path == file.path
                Card(
                    modifier = Modifier
                        .clickable {
                            viewModel.selectEditorFile(file)
                            editorContent = file.content
                        }
                        .testTag("file_tab_${file.name}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) CyberBorder else CyberSurface
                    ),
                    shape = RoundedCornerShape(8.dp),
                    border = CardDefaults.outlinedCardBorder().takeIf { isSelected }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (file.name.endsWith(".sh") || file.name.endsWith(".py") || file.name.endsWith(".js"))
                                Icons.Default.Code else Icons.Default.Description,
                            contentDescription = null,
                            tint = if (isSelected) CyberPrimary else CyberTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            file.name,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) CyberPrimary else CyberTextPrimary
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = CyberTextSecondary.copy(alpha = 0.6f),
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { fileToDelete = file }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Editor Area
        if (activeFile == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(CyberCodeBg, RoundedCornerShape(10.dp))
                    .border(1.dp, CyberBorder, RoundedCornerShape(10.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Code,
                        contentDescription = null,
                        tint = CyberBorder,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No file selected.\nTap a file tab or '+' to create a new script.",
                        color = CyberTextSecondary,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 18.sp
                    )
                }
            }
        } else {
            val currentFile = activeFile!!
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(CyberCodeBg, RoundedCornerShape(10.dp))
                    .border(1.dp, CyberBorder, RoundedCornerShape(10.dp))
                    .padding(8.dp)
            ) {
                // Editor Actions Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Editing: ${currentFile.name} (${editorContent.lines().size} lines)",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CyberTextSecondary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Ask Agent to Auto Fix / Refactor
                        Button(
                            onClick = {
                                viewModel.sendMessage("Please review and optimize or fix this file (${currentFile.name}):\n```\n$editorContent\n```")
                                onNavigateToChat()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberSurface),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(32.dp).testTag("editor_autofix_btn")
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = CyberWarning, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Agent Fix", fontSize = 11.sp, color = CyberWarning)
                        }

                        // Run in Terminal
                        Button(
                            onClick = {
                                viewModel.saveEditorFile(editorContent)
                                if (currentFile.name.endsWith(".sh")) {
                                    viewModel.executeTerminalCommand("sh ${currentFile.name}")
                                } else {
                                    viewModel.executeTerminalCommand("cat ${currentFile.name}")
                                }
                                onNavigateToTerminal()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberTerminalGreen),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(32.dp).testTag("editor_run_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = CyberBackground, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Run", fontSize = 11.sp, color = CyberBackground, fontWeight = FontWeight.Bold)
                        }

                        // Save File
                        Button(
                            onClick = { viewModel.saveEditorFile(editorContent) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(32.dp).testTag("editor_save_btn")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, tint = CyberBackground, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save", fontSize = 11.sp, color = CyberBackground, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Monospace Text Editor Area
                OutlinedTextField(
                    value = editorContent,
                    onValueChange = { editorContent = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("code_editor_textarea"),
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        color = CyberTextPrimary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CyberCodeBg,
                        unfocusedContainerColor = CyberCodeBg,
                        focusedBorderColor = CyberPrimary.copy(alpha = 0.5f),
                        unfocusedBorderColor = CyberBorder
                    ),
                    shape = RoundedCornerShape(6.dp)
                )
            }
        }
    }

    // Create New File Dialog
    if (showNewFileDialog) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("Create New File", color = CyberTextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Enter file name with extension (.sh, .py, .js, .json, .txt):", color = CyberTextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newFileName,
                        onValueChange = { newFileName = it },
                        singleLine = true,
                        placeholder = { Text("script.py", color = CyberTextSecondary) },
                        modifier = Modifier.fillMaxWidth().testTag("new_file_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CyberSurface,
                            unfocusedContainerColor = CyberSurface,
                            focusedBorderColor = CyberPrimary,
                            unfocusedBorderColor = CyberBorder
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newFileName.isNotBlank()) {
                            val initial = if (newFileName.endsWith(".sh")) "#!/bin/sh\n# Auto-generated script\n" else ""
                            viewModel.createNewWorkspaceFile(newFileName.trim(), initial)
                            newFileName = ""
                            showNewFileDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary)
                ) {
                    Text("Create", color = CyberBackground)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) {
                    Text("Cancel", color = CyberTextSecondary)
                }
            },
            containerColor = CyberSurface
        )
    }

    // Delete File Confirmation Dialog
    fileToDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            title = { Text("Delete ${file.name}?", color = CyberError, fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently remove ${file.name} from the mobile workspace.", color = CyberTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteWorkspaceFile(file.path)
                        fileToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberError)
                ) {
                    Text("Delete", color = CyberTextPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) {
                    Text("Cancel", color = CyberTextSecondary)
                }
            },
            containerColor = CyberSurface
        )
    }
}
