package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CloudRegion
import com.example.data.FarmMode
import com.example.data.GameGenre
import com.example.data.PhoneTier
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GraphiteCard
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class GamePreset(
    val title: String,
    val genre: GameGenre,
    val farmMode: FarmMode,
)

private val gamePresets = listOf(
    GamePreset("Ragnarok Origin", GameGenre.MMO, FarmMode.AUTO_QUEST),
    GamePreset("Night Crows", GameGenre.MMO, FarmMode.DUNGEON_LOOP),
    GamePreset("MIR4", GameGenre.RPG, FarmMode.RESOURCE_MINE),
    GamePreset("Rise of Kingdoms", GameGenre.STRATEGY, FarmMode.RESOURCE_MINE),
    GamePreset("Seven Knights Idle", GameGenre.IDLE, FarmMode.DAILY_SWEEP),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCloudPhoneSheet(
    defaultRegion: CloudRegion,
    defaultEcoMode: Boolean,
    defaultAutoRestart: Boolean,
    nextNodeNumber: Int,
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        gameTitle: String,
        gameGenre: GameGenre,
        tier: PhoneTier,
        region: CloudRegion,
        farmMode: FarmMode,
        resolution: String,
        fpsLimit: Long,
        ecoMode: Boolean,
        autoRestart: Boolean,
        antiAfkIntervalSec: Long,
        startImmediately: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nodeName by remember { mutableStateOf("Node-${nextNodeNumber.toString().padStart(2, '0')}") }
    var gameTitle by remember { mutableStateOf("Ragnarok Origin") }
    var gameGenre by remember { mutableStateOf(GameGenre.MMO) }
    var selectedTier by remember { mutableStateOf(PhoneTier.TITAN_PRO) }
    var selectedRegion by remember { mutableStateOf(defaultRegion) }
    var selectedFarmMode by remember { mutableStateOf(FarmMode.AUTO_QUEST) }
    var resolution by remember { mutableStateOf("1080p") }
    var fpsLimit by remember { mutableStateOf(60L) }
    var ecoMode by remember { mutableStateOf(defaultEcoMode) }
    var autoRestart by remember { mutableStateOf(defaultAutoRestart) }
    var antiAfkSlider by remember { mutableFloatStateOf(45f) }
    var startImmediately by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "สร้างเครื่อง Cloud Phone",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "พร้อมระบบฟาร์มเกมอัตโนมัติ 24 ชั่วโมง",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "ปิด", tint = TextSecondary)
                }
            }

            Text(
                text = "เกมยอดนิยม (เลือกด่วน)",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                gamePresets.forEach { preset ->
                    val isSelected = gameTitle == preset.title
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            gameTitle = preset.title
                            gameGenre = preset.genre
                            selectedFarmMode = preset.farmMode
                        },
                        label = { Text(preset.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanContainer,
                            selectedLabelColor = ElectricCyan,
                        ),
                    )
                }
            }

            OutlinedTextField(
                value = nodeName,
                onValueChange = { if (it.length <= 50) nodeName = it },
                label = { Text("ชื่อเครื่อง Cloud Node") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = BorderSlate,
                    focusedLabelColor = ElectricCyan,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("node_name_input"),
            )

            OutlinedTextField(
                value = gameTitle,
                onValueChange = { if (it.length <= 60) gameTitle = it },
                label = { Text("ชื่อเกมที่ต้องการฟาร์ม") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = BorderSlate,
                    focusedLabelColor = ElectricCyan,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("game_title_input"),
            )

            Text(
                text = "สเปกเครื่องคลาวด์",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PhoneTier.entries.forEach { tier ->
                    val selected = selectedTier == tier
                    Surface(
                        color = if (selected) CyanContainer.copy(alpha = 0.7f) else GraphiteCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) ElectricCyan else BorderSlate,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedTier = tier },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = tier.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) ElectricCyan else TextPrimary,
                                )
                                Text(
                                    text = tier.specLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            Text(
                                text = "สูงสุด ${tier.maxFps} FPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) NeonEmerald else TextSecondary,
                            )
                        }
                    }
                }
            }

            Text(
                text = "โซนเซิร์ฟเวอร์ (Region)",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CloudRegion.entries.forEach { reg ->
                    FilterChip(
                        selected = selectedRegion == reg,
                        onClick = { selectedRegion = reg },
                        label = { Text("${reg.labelTh} (${reg.basePingMs}ms)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanContainer,
                            selectedLabelColor = ElectricCyan,
                        ),
                    )
                }
            }

            Text(
                text = "โหมดฟาร์ม 24/7",
                style = MaterialTheme.typography.titleSmall,
                color = TextSecondary,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FarmMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedFarmMode == mode,
                        onClick = { selectedFarmMode = mode },
                        label = { Text(mode.shortTh) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanContainer,
                            selectedLabelColor = ElectricCyan,
                        ),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ความละเอียด", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("720p", "1080p").forEach { res ->
                            FilterChip(
                                selected = resolution == res,
                                onClick = { resolution = res },
                                label = { Text(res) },
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("จำกัด FPS", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(30L, 60L).forEach { fps ->
                            FilterChip(
                                selected = fpsLimit == fps,
                                onClick = { fpsLimit = fps },
                                label = { Text("$fps") },
                            )
                        }
                    }
                }
            }

            Surface(
                color = GraphiteElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSlate),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ToggleOptionRow(
                        title = "Eco AFK Mode (ประหยัดแบนด์วิดท์)",
                        subtitle = "ลด FPS อัตโนมัติเมื่อไม่ได้ดูสตรีมสด",
                        checked = ecoMode,
                        onCheckedChange = { ecoMode = it },
                    )
                    ToggleOptionRow(
                        title = "Auto-Restart เมื่อเกมหลุด",
                        subtitle = "รีสตาร์ทและต่อบอทอัตโนมัติใน 15 วินาที",
                        checked = autoRestart,
                        onCheckedChange = { autoRestart = it },
                    )
                    ToggleOptionRow(
                        title = "เปิดเครื่องเริ่มฟาร์มทันที",
                        subtitle = "เริ่มนับเวลา 24/7 และเปิด Anti-AFK ทันที",
                        checked = startImmediately,
                        onCheckedChange = { startImmediately = it },
                    )
                    Column {
                        Text(
                            text = "ความถี่ Anti-AFK Heartbeat: ทุก ${antiAfkSlider.toInt()} วินาที",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan,
                        )
                        Slider(
                            value = antiAfkSlider,
                            onValueChange = { antiAfkSlider = it },
                            valueRange = 15f..180f,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricCyan,
                                activeTrackColor = ElectricCyan,
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val finalName = nodeName.trim().ifBlank { "Node-01" }
                    val finalGame = gameTitle.trim().ifBlank { "Game Client" }
                    onCreate(
                        finalName,
                        finalGame,
                        gameGenre,
                        selectedTier,
                        selectedRegion,
                        selectedFarmMode,
                        resolution,
                        fpsLimit,
                        ecoMode,
                        autoRestart,
                        antiAfkSlider.toLong(),
                        startImmediately,
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = ObsidianBg,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_create_phone_button"),
            ) {
                Icon(Icons.Filled.RocketLaunch, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text(
                    text = "เปิดใช้งานเครื่อง Cloud Phone",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ToggleOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = ElectricCyan,
            ),
        )
    }
}
