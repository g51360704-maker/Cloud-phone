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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CloudPhone
import com.example.data.FarmMacro
import com.example.data.MacroSchedule
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CrimsonAlert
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

private data class MacroTemplate(
    val name: String,
    val game: String,
    val schedule: MacroSchedule,
    val intervalSec: Long,
    val steps: List<String>,
)

private val presetMacroTemplates = listOf(
    MacroTemplate(
        name = "Auto Skill + ปั๊มยา 24/7",
        game = "Ragnarok Origin",
        schedule = MacroSchedule.LOOP_24H,
        intervalSec = 25L,
        steps = listOf("TAP(840,1440) · Auto Skill Combo", "WAIT(4s)", "TAP(960,1180) · Auto HP Potion", "SWIPE(200,700->260,700) · Anti-AFK"),
    ),
    MacroTemplate(
        name = "วนดันเจี้ยน & เก็บของอัตโนมัติ",
        game = "Night Crows",
        schedule = MacroSchedule.INTERVAL_30M,
        intervalSec = 1800L,
        steps = listOf("TAP(120,380) · Open Dungeon Menu", "TAP(780,1520) · Enter Floor", "WAIT(10s)", "TAP(910,220) · Auto Battle"),
    ),
    MacroTemplate(
        name = "ขุดแร่ & ส่งคิวทรัพยากร",
        game = "Rise of Kingdoms",
        schedule = MacroSchedule.LOOP_24H,
        intervalSec = 120L,
        steps = listOf("TAP(150,1560) · Search Resource", "TAP(540,960) · Gather Node", "WAIT(5s)", "TAP(880,1320) · March Squad"),
    ),
)

@Composable
fun MacroStudioScreen(
    macrosState: UiState<List<FarmMacro>>,
    phones: List<CloudPhone>,
    showCreateDialog: Boolean,
    onDismissCreateDialog: () -> Unit,
    onOpenCreateDialog: () -> Unit,
    onCreateMacro: (
        name: String,
        targetGame: String,
        schedule: MacroSchedule,
        intervalSeconds: Long,
        steps: List<String>,
        assignedPhoneId: String?,
    ) -> Unit,
    onToggleMacro: (FarmMacro) -> Unit,
    onExecuteMacro: (FarmMacro) -> Unit,
    onDeleteMacro: (FarmMacro) -> Unit,
) {
    when (macrosState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        }

        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(macrosState.message, color = CrimsonAlert)
            }
        }

        is UiState.Success -> {
            val macros = macrosState.data
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ElectricCyan)
                                Text(
                                    text = "ชุดมาโครพร้อมใช้ (ติดตั้งคลิกเดียว)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                presetMacroTemplates.forEach { tpl ->
                                    Surface(
                                        color = GraphiteElevated,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, BorderSlate),
                                        modifier = Modifier.width(220.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(tpl.name, style = MaterialTheme.typography.titleSmall, color = ElectricCyan, maxLines = 1)
                                            Text("${tpl.game} · ${tpl.steps.size} ขั้นตอน", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                            OutlinedButton(
                                                onClick = {
                                                    onCreateMacro(
                                                        tpl.name,
                                                        tpl.game,
                                                        tpl.schedule,
                                                        tpl.intervalSec,
                                                        tpl.steps,
                                                        phones.firstOrNull()?.id,
                                                    )
                                                },
                                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                                                modifier = Modifier.fillMaxWidth().height(40.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp),
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricCyan)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("เพิ่มมาโครนี้", color = ElectricCyan, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (macros.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                            border = BorderStroke(1.dp, BorderSlate),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, tint = AmberSignal, modifier = Modifier.size(40.dp))
                                Text("ยังไม่มีมาโครฟาร์มเกม", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text(
                                    text = "เลือกชุดมาโครพร้อมใช้ด้านบน หรือกดปุ่มสร้างมาโครใหม่เพื่อตั้งลูปฟาร์ม 24 ชั่วโมง",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                                Button(
                                    onClick = onOpenCreateDialog,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("สร้างมาโครใหม่", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(macros, key = { it.id }) { macro ->
                        val assignedPhone = phones.firstOrNull { it.id == macro.assignedPhoneId }
                        MacroCard(
                            macro = macro,
                            assignedPhoneName = assignedPhone?.name,
                            onToggle = { onToggleMacro(macro) },
                            onExecute = { onExecuteMacro(macro) },
                            onDelete = { onDeleteMacro(macro) },
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateMacroDialog(
            phones = phones,
            onDismiss = onDismissCreateDialog,
            onConfirm = { name, game, schedule, intervalSec, steps, phoneId ->
                onCreateMacro(name, game, schedule, intervalSec, steps, phoneId)
                onDismissCreateDialog()
            },
        )
    }
}

@Composable
private fun MacroCard(
    macro: FarmMacro,
    assignedPhoneName: String?,
    onToggle: () -> Unit,
    onExecute: () -> Unit,
    onDelete: () -> Unit,
) {
    val schedule = MacroSchedule.fromId(macro.scheduleMode)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, if (macro.enabled) ElectricCyan.copy(alpha = 0.5f) else BorderSlate),
        modifier = Modifier.fillMaxWidth().testTag("macro_card_${macro.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(macro.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = "${macro.targetGame}${if (assignedPhoneName != null) " · $assignedPhoneName" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan,
                    )
                }
                Switch(
                    checked = macro.enabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = NeonEmerald),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(color = VioletContainer, shape = RoundedCornerShape(8.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = VioletCore, modifier = Modifier.size(14.dp))
                        Text(schedule.labelTh, style = MaterialTheme.typography.labelMedium, color = VioletCore)
                    }
                }
                Surface(color = GraphiteElevated, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "รันแล้ว ${macro.runCount} รอบ",
                        style = MonoMetricSmall,
                        color = NeonEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                macro.steps.take(4).forEachIndexed { idx, step ->
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${idx + 1}. $step",
                            style = MonoMetricSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onExecute,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldContainer, contentColor = NeonEmerald),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Filled.PlayCircleOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("รันมาโคร 1 รอบ")
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "ลบมาโคร", tint = CrimsonAlert)
                }
            }
        }
    }
}

@Composable
private fun CreateMacroDialog(
    phones: List<CloudPhone>,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        targetGame: String,
        schedule: MacroSchedule,
        intervalSeconds: Long,
        steps: List<String>,
        assignedPhoneId: String?,
    ) -> Unit,
) {
    var name by remember { mutableStateOf("ฟาร์มบอส & เควสต์ 24/7") }
    var targetGame by remember { mutableStateOf("Ragnarok Origin") }
    var schedule by remember { mutableStateOf(MacroSchedule.LOOP_24H) }
    var selectedPhoneId by remember { mutableStateOf(phones.firstOrNull()?.id) }
    val steps = remember { mutableStateListOf("TAP(840,1440) · Auto Skill", "WAIT(5s)") }

    val availableStepBricks = listOf(
        "TAP(960,1180) · Auto HP Potion",
        "SWIPE(200,700->260,700) · Rotate Cam",
        "TAP(540,960) · Confirm Loot",
        "WAIT(10s)",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GraphiteCard,
        title = { Text("สร้างมาโครฟาร์มอัตโนมัติ", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text("ชื่อมาโคร") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = BorderSlate),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = targetGame,
                    onValueChange = { if (it.length <= 60) targetGame = it },
                    label = { Text("เกมเป้าหมาย") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = BorderSlate),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("รอบการทำงาน", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MacroSchedule.entries.forEach { item ->
                        FilterChip(
                            selected = schedule == item,
                            onClick = { schedule = item },
                            label = { Text(item.labelTh) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CyanContainer, selectedLabelColor = ElectricCyan),
                        )
                    }
                }
                if (phones.isNotEmpty()) {
                    Text("ผูกกับเครื่องคลาวด์", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        phones.forEach { phone ->
                            FilterChip(
                                selected = selectedPhoneId == phone.id,
                                onClick = { selectedPhoneId = phone.id },
                                label = { Text(phone.name) },
                            )
                        }
                    }
                }
                Text("เพิ่มคำสั่งในสคริปต์ (${steps.size}/12)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    availableStepBricks.forEach { brick ->
                        OutlinedButton(
                            onClick = { if (steps.size < 12) steps.add(brick) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("+ $brick", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                steps.forEachIndexed { idx, s ->
                    Text("${idx + 1}. $s", style = MonoMetricSmall, color = ElectricCyan)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        name.trim().ifBlank { "AFK Macro" },
                        targetGame.trim().ifBlank { "Game" },
                        schedule,
                        30L,
                        steps.toList(),
                        selectedPhoneId,
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
            ) {
                Text("บันทึกมาโคร", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ยกเลิก", color = TextSecondary)
            }
        },
    )
}
