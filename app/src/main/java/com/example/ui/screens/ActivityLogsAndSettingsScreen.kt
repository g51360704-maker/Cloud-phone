package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CloudPhone
import com.example.data.CloudRegion
import com.example.data.FarmLog
import com.example.data.LogCategory
import com.example.data.UserProfile
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletContainer
import com.example.ui.theme.VioletCore
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ActivityLogsAndSettingsScreen(
    logsState: UiState<List<FarmLog>>,
    profileState: UiState<UserProfile?>,
    phones: List<CloudPhone>,
    userEmail: String?,
    onAddLootMilestone: (CloudPhone?, String) -> Unit,
    onUpdatePreferences: (String, CloudRegion, Boolean, Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf<LogCategory?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }
    val dateFormatter = remember { SimpleDateFormat("dd MMM HH:mm:ss", Locale.getDefault()) }

    val profile = (profileState as? UiState.Success)?.data
    var prefRegion by remember(profile?.preferredRegion) {
        mutableStateOf(CloudRegion.fromCode(profile?.preferredRegion ?: CloudRegion.TH_1.code))
    }
    var ecoDefault by remember(profile?.ecoAfkDefault) {
        mutableStateOf(profile?.ecoAfkDefault ?: true)
    }
    var autoReconnectDefault by remember(profile?.autoReconnectDefault) {
        mutableStateOf(profile?.autoReconnectDefault ?: true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Account & Default Cloud Preferences Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                color = CyanContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = ElectricCyan)
                                }
                            }
                            Column {
                                Text(
                                    text = profile?.displayName ?: "CloudRig Operator",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = userEmail ?: "Google Account Synced",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ElectricCyan,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onSignOut,
                            border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f)),
                            modifier = Modifier.height(48.dp).testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ออก", color = CrimsonAlert)
                        }
                    }

                    Text("โซนเซิร์ฟเวอร์หลักเมื่อสร้างเครื่องใหม่", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CloudRegion.entries.forEach { reg ->
                            FilterChip(
                                selected = prefRegion == reg,
                                onClick = {
                                    prefRegion = reg
                                    onUpdatePreferences(
                                        profile?.displayName ?: "CloudRig Operator",
                                        reg,
                                        ecoDefault,
                                        autoReconnectDefault,
                                    )
                                },
                                label = { Text(reg.labelTh) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanContainer,
                                    selectedLabelColor = ElectricCyan,
                                ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("เปิด Eco AFK Mode เป็นค่าเริ่มต้น", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(
                            checked = ecoDefault,
                            onCheckedChange = {
                                ecoDefault = it
                                onUpdatePreferences(
                                    profile?.displayName ?: "CloudRig Operator",
                                    prefRegion,
                                    it,
                                    autoReconnectDefault,
                                )
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = ElectricCyan),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Auto-Reconnect 24 ชม. เป็นค่าเริ่มต้น", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(
                            checked = autoReconnectDefault,
                            onCheckedChange = {
                                autoReconnectDefault = it
                                onUpdatePreferences(
                                    profile?.displayName ?: "CloudRig Operator",
                                    prefRegion,
                                    ecoDefault,
                                    it,
                                )
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = ElectricCyan),
                        )
                    }
                }
            }
        }

        // Section Header + Log Milestone Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = ElectricCyan)
                    Text("บันทึกการฟาร์ม 24 ชั่วโมง", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                Button(
                    onClick = { showNoteDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanContainer, contentColor = ElectricCyan),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Filled.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("บันทึกดรอป")
                }
            }
        }

        // Category Filter Row
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("ทั้งหมด") },
                )
                listOf(
                    LogCategory.START,
                    LogCategory.MACRO,
                    LogCategory.HEARTBEAT,
                    LogCategory.BATCH,
                    LogCategory.LOOT,
                ).forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.labelTh) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanContainer,
                            selectedLabelColor = ElectricCyan,
                        ),
                    )
                }
            }
        }

        when (logsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Text(logsState.message, color = CrimsonAlert)
                }
            }

            is UiState.Success -> {
                val filtered = logsState.data.filter {
                    selectedCategory == null || it.category == selectedCategory?.id
                }
                if (filtered.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                            border = BorderStroke(1.dp, BorderSlate),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Filled.CloudDone, contentDescription = null, tint = NeonEmerald)
                                Text(
                                    text = "ยังไม่มีประวัติในหมวดนี้ เมื่อคุณเปิดเครื่องหรือรันมาโคร ระบบจะบันทึกให้อัตโนมัติ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { log ->
                        FarmLogItemCard(log = log, dateFormatter = dateFormatter)
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        AddLootNoteDialog(
            phones = phones,
            onDismiss = { showNoteDialog = false },
            onSubmit = { phone, note ->
                onAddLootMilestone(phone, note)
                showNoteDialog = false
            },
        )
    }
}

@Composable
private fun FarmLogItemCard(
    log: FarmLog,
    dateFormatter: SimpleDateFormat,
) {
    val category = LogCategory.fromId(log.category)
    val (badgeColor, badgeBg) = when (category) {
        LogCategory.START, LogCategory.LOOT -> NeonEmerald to EmeraldContainer
        LogCategory.MACRO, LogCategory.BATCH -> ElectricCyan to CyanContainer
        LogCategory.PAUSE, LogCategory.HEARTBEAT -> AmberSignal to AmberContainer
        LogCategory.RECONNECT -> VioletCore to VioletContainer
        LogCategory.STOP -> CrimsonAlert to CrimsonContainer
    }
    val timeText = log.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "กำลังบันทึก..."

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(color = badgeBg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = category.labelTh,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(log.phoneName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
                Text(timeText, style = MonoMetricSmall, color = TextSecondary)
            }
            Text(log.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun AddLootNoteDialog(
    phones: List<CloudPhone>,
    onDismiss: () -> Unit,
    onSubmit: (CloudPhone?, String) -> Unit,
) {
    var noteText by remember { mutableStateOf("") }
    var selectedPhone by remember { mutableStateOf(phones.firstOrNull()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteCard,
        title = { Text("บันทึกผลฟาร์ม / ดรอปไอเทม", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (phones.isNotEmpty()) {
                    Text("เครื่องคลาวด์", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        phones.forEach { phone ->
                            FilterChip(
                                selected = selectedPhone?.id == phone.id,
                                onClick = { selectedPhone = phone },
                                label = { Text(phone.name) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 180) noteText = it },
                    label = { Text("เช่น ดรอปการ์ดบอส 1 ใบ / ฟาร์มได้ 12M Gold") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = BorderSlate),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedPhone, noteText) },
                enabled = noteText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
            ) {
                Text("บันทึก", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก", color = TextSecondary)
            }
        },
    )
}
