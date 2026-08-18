package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assistant
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PermissionItem
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberPrimary
import com.example.ui.theme.CyberSecondary
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.CyberTerminalGreen
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import com.example.ui.theme.CyberWarning
import com.example.viewmodel.AgentViewModel

@Composable
fun DiagnosticsScreen(
    viewModel: AgentViewModel,
    onRequestPermissions: () -> Unit = {}
) {
    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.refreshDiagnostics()
    }
    val diag by viewModel.diagnostics.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBackground)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Banner - 1GB RAM Zero-Lag Optimization
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Memory, contentDescription = null, tint = CyberPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "1GB RAM Zero-Lag Engine",
                                color = CyberTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            "STATUS: ULTRA LITE",
                            color = CyberTerminalGreen,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    val ramProgress = if (diag.ramTotalMb > 0) diag.ramUsedMb.toFloat() / diag.ramTotalMb.toFloat() else 0.5f
                    LinearProgressIndicator(
                        progress = { ramProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = if (ramProgress > 0.85f) CyberWarning else CyberPrimary,
                        trackColor = CyberSurfaceVariant
                    )

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Used: ${diag.ramUsedMb} MB / Total: ${diag.ramTotalMb} MB",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTextSecondary
                        )
                        Text(
                            "Free: ${diag.ramFreeMb} MB",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberTerminalGreen
                        )
                    }
                }
            }
        }

        // Quick System Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        viewModel.toolEngine.openSetting("assistant")
                    },
                    modifier = Modifier.weight(1f).testTag("set_default_assistant_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Assistant, contentDescription = null, tint = CyberBackground, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Set as Assistant", color = CyberBackground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        viewModel.toolEngine.openSetting("storage")
                    },
                    modifier = Modifier.weight(1f).testTag("manage_storage_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberSurfaceVariant),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Folder, contentDescription = null, tint = CyberSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("All Files Access", color = CyberSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Hardware Diagnostics Cards Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Battery Card
                DiagStatCard(
                    title = "Battery",
                    value = "${diag.batteryPercent}%",
                    sub = if (diag.isCharging) "Charging (Active)" else "Discharging",
                    icon = if (diag.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                    iconTint = if (diag.batteryPercent > 20) CyberTerminalGreen else CyberError,
                    modifier = Modifier.weight(1f)
                )

                // Storage Card
                DiagStatCard(
                    title = "Storage",
                    value = "${diag.storageFreeGb} GB Free",
                    sub = "Total: ${diag.storageTotalGb} GB",
                    icon = Icons.Default.Folder,
                    iconTint = CyberSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Device OS Card
                DiagStatCard(
                    title = "OS & CPU",
                    value = "${diag.cpuCores} Cores Active",
                    sub = diag.androidVersion,
                    icon = Icons.Default.PhoneAndroid,
                    iconTint = CyberPrimary,
                    modifier = Modifier.weight(1f)
                )

                // Network Card
                DiagStatCard(
                    title = "Network",
                    value = diag.networkState.take(15),
                    sub = "Low-Latency Proxy",
                    icon = Icons.Default.Wifi,
                    iconTint = CyberTerminalGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Permissions Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Mobile Permissions Hub",
                    color = CyberTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Button(
                    onClick = onRequestPermissions,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberSecondary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(32.dp).testTag("grant_all_perm_btn")
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = CyberBackground, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Grant Permissions", color = CyberBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Permissions List
        items(permissions) { perm ->
            PermissionCard(perm = perm, onOpenSettings = {
                viewModel.toolEngine.openSetting("permissions")
            })
        }
    }
}

@Composable
fun DiagStatCard(
    title: String,
    value: String,
    sub: String,
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, color = CyberTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(6.dp))
            Text(value, color = CyberTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Text(sub, color = CyberTextSecondary, fontSize = 10.sp)
        }
    }
}

@Composable
fun PermissionCard(perm: PermissionItem, onOpenSettings: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(perm.title, color = CyberTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(perm.description, color = CyberTextSecondary, fontSize = 11.sp)
            }

            Spacer(Modifier.width(8.dp))

            if (perm.isGranted) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyberTerminalGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ACTIVE", color = CyberTerminalGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onOpenSettings,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberSurfaceVariant),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text("Grant", color = CyberWarning, fontSize = 11.sp)
                }
            }
        }
    }
}
