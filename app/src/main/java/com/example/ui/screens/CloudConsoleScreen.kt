package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CloudPhone
import com.example.data.CloudRegion
import com.example.data.FarmMacro
import com.example.data.FarmMode
import com.example.data.GameGenre
import com.example.data.LogCategory
import com.example.data.PhoneStatus
import com.example.data.PhoneTier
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
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletCore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudConsoleScreen(
    phone: CloudPhone,
    macros: List<FarmMacro>,
    uptimeText: String,
    onBack: () -> Unit,
    onStatusChange: (PhoneStatus) -> Unit,
    onTriggerAction: (String, LogCategory) -> Unit,
    onSaveConfig: (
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
        activeMacroName: String?,
    ) -> Unit,
    onDeletePhone: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val scope = rememberCoroutineScope()
    var ecoDimmer by remember(phone.id) { mutableStateOf(phone.ecoMode) }
    var lastTapPoint by remember { mutableStateOf<Offset?>(null) }
    var lastTapLabel by remember { mutableStateOf("แตะบนหน้าจอจำลองเพื่อส่งพิกัด Tap") }
    val rippleProgress = remember { Animatable(0f) }

    var editRegion by remember(phone.id) { mutableStateOf(CloudRegion.fromCode(phone.region)) }
    var editFarmMode by remember(phone.id) { mutableStateOf(FarmMode.fromId(phone.farmMode)) }
    var editResolution by remember(phone.id) { mutableStateOf(phone.resolution) }
    var editFps by remember(phone.id) { mutableStateOf(phone.fpsLimit) }
    var editAutoRestart by remember(phone.id) { mutableStateOf(phone.autoRestart) }
    var editAntiAfk by remember(phone.id) { mutableFloatStateOf(phone.antiAfkIntervalSec.toFloat()) }
    var selectedMacroName by remember(phone.id) { mutableStateOf(phone.activeMacroName) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val status = PhoneStatus.fromId(phone.status)
    val genre = GameGenre.fromId(phone.gameGenre)
    val artRes = if (genre == GameGenre.STRATEGY) R.drawable.img_game_strategy else R.drawable.img_game_rpg

    Scaffold(
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(phone.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("${phone.gameTitle} · $uptimeText", style = MonoMetricSmall, color = ElectricCyan)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("console_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "กลับ", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "ลบเครื่อง", tint = CrimsonAlert)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianSurface),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Interactive Cloud Console Viewport
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = GraphiteCard),
                border = BorderStroke(
                    1.5.dp,
                    if (status == PhoneStatus.RUNNING) NeonEmerald.copy(alpha = 0.65f) else BorderSlate,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Remote Control & Macro Console",
                                style = MaterialTheme.typography.titleSmall,
                                color = ElectricCyan,
                            )
                            Text(
                                text = "โหมดควบคุมและจำลองทัชสกรีนคลาวด์",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Surface(
                            color = if (ecoDimmer) CyanContainer else GraphiteElevated,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable { ecoDimmer = !ecoDimmer },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Filled.NightsStay,
                                    contentDescription = "Eco Dimmer",
                                    tint = if (ecoDimmer) ElectricCyan else TextSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (ecoDimmer) "Eco 15 FPS" else "${editFps} FPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ecoDimmer) ElectricCyan else TextPrimary,
                                )
                            }
                        }
                    }

                    // 16:10 Virtual Phone Canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(ObsidianBg)
                            .pointerInput(phone.id) {
                                detectTapGestures { offset ->
                                    lastTapPoint = offset
                                    val nx = ((offset.x / size.width) * 1080).toInt()
                                    val ny = ((offset.y / size.height) * 720).toInt()
                                    lastTapLabel = "TAP($nx, $ny) ส่งคำสั่งทัชสำเร็จ"
                                    scope.launch {
                                        rippleProgress.snapTo(0f)
                                        rippleProgress.animateTo(1f, animationSpec = tween(450))
                                    }
                                    onTriggerAction("TAP($nx, $ny)", LogCategory.MACRO)
                                }
                            },
                    ) {
                        Image(
                            painter = painterResource(id = artRes),
                            contentDescription = "Game Viewport",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (ecoDimmer) 0.28f else 0.72f),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ObsidianBg.copy(alpha = 0.55f),
                                            Color.Transparent,
                                            ObsidianBg.copy(alpha = 0.85f),
                                        )
                                    )
                                )
                        )

                        // Tap ripple visualization
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            lastTapPoint?.let { pt ->
                                val progress = rippleProgress.value
                                if (progress < 1f) {
                                    drawCircle(
                                        color = ElectricCyan.copy(alpha = 1f - progress),
                                        radius = 16.dp.toPx() + (38.dp.toPx() * progress),
                                        center = pt,
                                        style = Stroke(width = 2.5.dp.toPx()),
                                    )
                                }
                            }
                        }

                        // HUD Top Overlay
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(color = ObsidianBg.copy(alpha = 0.8f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "${status.labelTh} · ${phone.pingMs}ms · CPU ${phone.cpuLoadPct}%",
                                    style = MonoMetricSmall,
                                    color = if (status == PhoneStatus.RUNNING) NeonEmerald else AmberSignal,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Surface(color = ObsidianBg.copy(alpha = 0.8f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "รอบฟาร์ม #${phone.cyclesCompleted}",
                                    style = MonoMetricSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        // Eco Dimmer Overlay message
                        if (ecoDimmer) {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(Icons.Filled.NightsStay, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(32.dp))
                                Text(
                                    text = "Eco AFK Mode Active (จอมืดประหยัดพลังงาน)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ElectricCyan,
                                )
                            }
                        }

                        // HUD Bottom Overlay
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.TouchApp, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                            Text(
                                text = lastTapLabel,
                                style = MonoMetricSmall,
                                color = TextPrimary,
                            )
                        }
                    }

                    // Hotkeys Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HotkeyActionButton(
                            icon = Icons.Filled.Gamepad,
                            label = "Auto Quest",
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f),
                            onClick = { onTriggerAction("Auto Quest Trigger", LogCategory.MACRO) },
                        )
                        HotkeyActionButton(
                            icon = Icons.Filled.Favorite,
                            label = "ปั๊ม HP",
                            accent = NeonEmerald,
                            modifier = Modifier.weight(1f),
                            onClick = { onTriggerAction("Auto Potion HP/MP", LogCategory.MACRO) },
                        )
                        HotkeyActionButton(
                            icon = Icons.Filled.Autorenew,
                            label = "Anti-AFK",
                            accent = AmberSignal,
                            modifier = Modifier.weight(1f),
                            onClick = { onTriggerAction("Anti-AFK Heartbeat", LogCategory.HEARTBEAT) },
                        )
                        HotkeyActionButton(
                            icon = Icons.Filled.Refresh,
                            label = "ต่อเน็ต",
                            accent = VioletCore,
                            modifier = Modifier.weight(1f),
                            onClick = { onTriggerAction("Reconnect Cloud Client", LogCategory.RECONNECT) },
                        )
                    }

                    // Power Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onStatusChange(PhoneStatus.RUNNING) },
                            enabled = status != PhoneStatus.RUNNING,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianBg),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ฟาร์ม 24/7")
                        }
                        OutlinedButton(
                            onClick = { onStatusChange(PhoneStatus.PAUSED) },
                            enabled = status != PhoneStatus.PAUSED,
                            border = BorderStroke(1.dp, AmberSignal),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = null, tint = AmberSignal)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("พักเครื่อง", color = AmberSignal)
                        }
                        OutlinedButton(
                            onClick = { onStatusChange(PhoneStatus.STOPPED) },
                            enabled = status != PhoneStatus.STOPPED,
                            border = BorderStroke(1.dp, CrimsonAlert),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, tint = CrimsonAlert)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ปิดเครื่อง", color = CrimsonAlert)
                        }
                    }
                }
            }

            // Instance 24/7 Settings Editor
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
                    Text(
                        text = "ตั้งค่าเครื่อง & ระบบฟาร์มอัตโนมัติ",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )

                    Text("โหมดฟาร์ม", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FarmMode.entries.forEach { mode ->
                            FilterChip(
                                selected = editFarmMode == mode,
                                onClick = { editFarmMode = mode },
                                label = { Text(mode.shortTh) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanContainer,
                                    selectedLabelColor = ElectricCyan,
                                ),
                            )
                        }
                    }

                    Text("โซนเซิร์ฟเวอร์", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CloudRegion.entries.forEach { reg ->
                            FilterChip(
                                selected = editRegion == reg,
                                onClick = { editRegion = reg },
                                label = { Text(reg.labelTh) },
                            )
                        }
                    }

                    if (macros.isNotEmpty()) {
                        Text("มาโครที่ผูกกับเครื่องนี้", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            macros.forEach { macro ->
                                FilterChip(
                                    selected = selectedMacroName == macro.name,
                                    onClick = { selectedMacroName = macro.name },
                                    label = { Text(macro.name) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("ความละเอียด & FPS", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("720p", "1080p").forEach { res ->
                                FilterChip(selected = editResolution == res, onClick = { editResolution = res }, label = { Text(res) })
                            }
                            listOf(30L, 60L).forEach { fps ->
                                FilterChip(selected = editFps == fps, onClick = { editFps = fps }, label = { Text("${fps}FPS") })
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Restart 24 ชม.", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("เปิดเกมใหม่อัตโนมัติหากแอปเด้งหรือเน็ตหลุด", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = editAutoRestart,
                            onCheckedChange = { editAutoRestart = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = ElectricCyan),
                        )
                    }

                    Column {
                        Text(
                            text = "ความถี่ Anti-AFK: ทุก ${editAntiAfk.toInt()} วินาที",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan,
                        )
                        Slider(
                            value = editAntiAfk,
                            onValueChange = { editAntiAfk = it },
                            valueRange = 15f..180f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                        )
                    }

                    Button(
                        onClick = {
                            onSaveConfig(
                                phone.name,
                                phone.gameTitle,
                                GameGenre.fromId(phone.gameGenre),
                                PhoneTier.fromId(phone.tier),
                                editRegion,
                                editFarmMode,
                                editResolution,
                                editFps,
                                ecoDimmer,
                                editAutoRestart,
                                editAntiAfk.toLong(),
                                selectedMacroName,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_console_config_button"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("บันทึกการตั้งค่าเครื่อง", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = GraphiteCard,
            title = { Text("ลบเครื่อง ${phone.name}?", color = TextPrimary) },
            text = { Text("ข้อมูลการตั้งค่าเครื่องคลาวด์นี้จะถูกลบออกจากบัญชีของคุณ", color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeletePhone()
                    }
                ) {
                    Text("ลบเครื่อง", color = CrimsonAlert)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("ยกเลิก", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun HotkeyActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = GraphiteElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSlate),
        modifier = modifier
            .height(62.dp)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
        }
    }
}
