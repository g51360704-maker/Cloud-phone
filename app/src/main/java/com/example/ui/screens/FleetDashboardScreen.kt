package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CloudPhone
import com.example.data.FarmMode
import com.example.data.GameGenre
import com.example.data.PhoneStatus
import com.example.data.PhoneTier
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
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.UiState

private enum class FleetFilter(val labelTh: String) {
    ALL("ทั้งหมด"),
    RUNNING("กำลังฟาร์ม 24/7"),
    PAUSED("พักชั่วคราว"),
    STOPPED("ปิดอยู่"),
}

@Composable
fun FleetDashboardScreen(
    phonesState: UiState<List<CloudPhone>>,
    liveTickSeconds: Long,
    isBatchMode: Boolean,
    selectedPhoneIds: Set<String>,
    formatUptime: (Long, Boolean, Long) -> String,
    onToggleBatchMode: () -> Unit,
    onTogglePhoneSelection: (String) -> Unit,
    onSelectAllPhones: (List<CloudPhone>) -> Unit,
    onBatchStatusChange: (List<CloudPhone>, PhoneStatus) -> Unit,
    onOpenCreateSheet: () -> Unit,
    onOpenConsole: (CloudPhone) -> Unit,
    onChangeStatus: (CloudPhone, PhoneStatus) -> Unit,
) {
    var activeFilter by remember { mutableStateOf(FleetFilter.ALL) }

    when (phonesState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = ElectricCyan)
                    Text("กำลังเชื่อมต่อกลุ่ม Cloud Phone...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }

        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
                    border = BorderStroke(1.dp, CrimsonAlert),
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("เชื่อมต่อ Cloud Console ไม่สำเร็จ", style = MaterialTheme.typography.titleMedium, color = CrimsonAlert)
                        Text(phonesState.message, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }
        }

        is UiState.Success -> {
            val allPhones = phonesState.data
            val runningCount = allPhones.count { it.status == PhoneStatus.RUNNING.id }
            val totalCycles = allPhones.sumOf { it.cyclesCompleted }
            val avgPing = allPhones.filter { it.status == PhoneStatus.RUNNING.id }
                .takeIf { it.isNotEmpty() }
                ?.map { it.pingMs }
                ?.average()
                ?.toInt() ?: 0

            val filteredPhones = remember(allPhones, activeFilter) {
                when (activeFilter) {
                    FleetFilter.ALL -> allPhones
                    FleetFilter.RUNNING -> allPhones.filter { it.status == PhoneStatus.RUNNING.id }
                    FleetFilter.PAUSED -> allPhones.filter { it.status == PhoneStatus.PAUSED.id }
                    FleetFilter.STOPPED -> allPhones.filter { it.status == PhoneStatus.STOPPED.id }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    HeroTelemetryCard(
                        totalNodes = allPhones.size,
                        runningNodes = runningCount,
                        totalCycles = totalCycles,
                        avgPingMs = avgPing,
                        isBatchMode = isBatchMode,
                        onToggleBatchMode = onToggleBatchMode,
                    )
                }

                item {
                    AnimatedVisibility(visible = isBatchMode && allPhones.isNotEmpty()) {
                        BatchControlToolbar(
                            selectedCount = selectedPhoneIds.size,
                            onSelectAll = { onSelectAllPhones(allPhones) },
                            onStartSelected = { onBatchStatusChange(allPhones, PhoneStatus.RUNNING) },
                            onPauseSelected = { onBatchStatusChange(allPhones, PhoneStatus.PAUSED) },
                            onStopSelected = { onBatchStatusChange(allPhones, PhoneStatus.STOPPED) },
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FleetFilter.entries.forEach { filter ->
                            val count = when (filter) {
                                FleetFilter.ALL -> allPhones.size
                                FleetFilter.RUNNING -> allPhones.count { it.status == PhoneStatus.RUNNING.id }
                                FleetFilter.PAUSED -> allPhones.count { it.status == PhoneStatus.PAUSED.id }
                                FleetFilter.STOPPED -> allPhones.count { it.status == PhoneStatus.STOPPED.id }
                            }
                            FilterChip(
                                selected = activeFilter == filter,
                                onClick = { activeFilter = filter },
                                label = { Text("${filter.labelTh} ($count)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanContainer,
                                    selectedLabelColor = ElectricCyan,
                                ),
                            )
                        }
                    }
                }

                if (filteredPhones.isEmpty()) {
                    item {
                        EmptyFleetStateCard(
                            hasAnyPhones = allPhones.isNotEmpty(),
                            onCreateClick = onOpenCreateSheet,
                        )
                    }
                } else {
                    items(filteredPhones, key = { it.id }) { phone ->
                        CloudPhoneCard(
                            phone = phone,
                            uptimeText = formatUptime(
                                phone.totalUptimeMinutes,
                                phone.status == PhoneStatus.RUNNING.id,
                                liveTickSeconds,
                            ),
                            isBatchMode = isBatchMode,
                            isSelected = phone.id in selectedPhoneIds,
                            onCardClick = {
                                if (isBatchMode) {
                                    onTogglePhoneSelection(phone.id)
                                } else {
                                    onOpenConsole(phone)
                                }
                            },
                            onChangeStatus = { targetStatus -> onChangeStatus(phone, targetStatus) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroTelemetryCard(
    totalNodes: Int,
    runningNodes: Int,
    totalCycles: Long,
    avgPingMs: Int,
    isBatchMode: Boolean,
    onToggleBatchMode: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, BorderSlate),
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_cloud_farm),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.28f),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianBg.copy(alpha = 0.92f),
                                GraphiteCard.copy(alpha = 0.78f),
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (runningNodes > 0) NeonEmerald.copy(alpha = pulseAlpha)
                                    else AmberSignal
                                )
                        )
                        Text(
                            text = if (runningNodes > 0) "ระบบฟาร์ม 24/7 กำลังทำงาน" else "โหมดสแตนด์บาย",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (runningNodes > 0) NeonEmerald else AmberSignal,
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleBatchMode,
                        border = BorderStroke(1.dp, if (isBatchMode) ElectricCyan else BorderSlate),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isBatchMode) CyanContainer else Color.Transparent,
                            contentColor = if (isBatchMode) ElectricCyan else TextSecondary,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("batch_sync_toggle"),
                    ) {
                        Icon(Icons.Filled.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBatchMode) "ปิดซิงค์กลุ่ม" else "ซิงค์หลายจอ",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricBox(
                        label = "ออนไลน์ / ทั้งหมด",
                        value = "$runningNodes / $totalNodes",
                        accent = ElectricCyan,
                        modifier = Modifier.weight(1f),
                    )
                    MetricBox(
                        label = "รอบมาโครสะสม",
                        value = totalCycles.toString(),
                        accent = NeonEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    MetricBox(
                        label = "Ping เฉลี่ย",
                        value = if (avgPingMs > 0) "${avgPingMs}ms" else "--",
                        accent = AmberSignal,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ObsidianBg.copy(alpha = 0.78f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSlate.copy(alpha = 0.7f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MonoMetricLarge,
                color = accent,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BatchControlToolbar(
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onStartSelected: () -> Unit,
    onPauseSelected: () -> Unit,
    onStopSelected: () -> Unit,
) {
    Surface(
        color = CyanContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "เลือกแล้ว $selectedCount เครื่อง",
                    style = MaterialTheme.typography.titleSmall,
                    color = ElectricCyan,
                )
                TextButton(onClick = onSelectAll) {
                    Icon(Icons.Filled.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("เลือกทั้งหมด")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onStartSelected,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianBg),
                    modifier = Modifier.weight(1f).height(48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("รัน 24/7", maxLines = 1)
                }
                Button(
                    onClick = onPauseSelected,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberSignal, contentColor = ObsidianBg),
                    modifier = Modifier.weight(1f).height(48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("พัก", maxLines = 1)
                }
                Button(
                    onClick = onStopSelected,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = TextPrimary),
                    modifier = Modifier.weight(1f).height(48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ปิด", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CloudPhoneCard(
    phone: CloudPhone,
    uptimeText: String,
    isBatchMode: Boolean,
    isSelected: Boolean,
    onCardClick: () -> Unit,
    onChangeStatus: (PhoneStatus) -> Unit,
) {
    val status = PhoneStatus.fromId(phone.status)
    val tier = PhoneTier.fromId(phone.tier)
    val farmMode = FarmMode.fromId(phone.farmMode)
    val genre = GameGenre.fromId(phone.gameGenre)

    val (statusColor, statusBg) = when (status) {
        PhoneStatus.RUNNING -> NeonEmerald to EmeraldContainer
        PhoneStatus.PAUSED -> AmberSignal to AmberContainer
        PhoneStatus.STOPPED -> TextMuted to GraphiteElevated
    }

    val artRes = if (genre == GameGenre.STRATEGY) R.drawable.img_game_strategy else R.drawable.img_game_rpg

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) ElectricCyan else if (status == PhoneStatus.RUNNING) NeonEmerald.copy(alpha = 0.45f) else BorderSlate,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("cloud_phone_card_${phone.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp)),
                ) {
                    Image(
                        painter = painterResource(id = artRes),
                        contentDescription = phone.gameTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = ObsidianBg.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(4.dp),
                    ) {
                        Text(
                            text = phone.region,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = phone.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (isBatchMode) {
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = "เลือกเครื่อง",
                                tint = if (isSelected) ElectricCyan else TextSecondary,
                            )
                        } else {
                            Surface(
                                color = statusBg,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = status.labelTh,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = "${phone.gameTitle} · ${tier.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "UPTIME $uptimeText",
                            style = MonoMetricSmall,
                            color = if (status == PhoneStatus.RUNNING) NeonEmerald else TextSecondary,
                        )
                        Text(
                            text = "• ${phone.pingMs}ms",
                            style = MonoMetricSmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            // Telemetry & Macro strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = GraphiteElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = AmberSignal, modifier = Modifier.size(16.dp))
                        Text(
                            text = phone.activeMacroName ?: farmMode.shortTh,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    color = GraphiteElevated,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Filled.Memory, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                        Text(
                            text = "CPU ${phone.cpuLoadPct}%",
                            style = MonoMetricSmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            // Controls Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onCardClick,
                    border = BorderStroke(1.dp, BorderSlate),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("เปิดจอควบคุม", color = TextPrimary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (status != PhoneStatus.RUNNING) {
                        FilledTonalIconButton(
                            onClick = { onChangeStatus(PhoneStatus.RUNNING) },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = EmeraldContainer,
                                contentColor = NeonEmerald,
                            ),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "เริ่มฟาร์ม 24/7")
                        }
                    } else {
                        FilledTonalIconButton(
                            onClick = { onChangeStatus(PhoneStatus.PAUSED) },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = AmberContainer,
                                contentColor = AmberSignal,
                            ),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = "พักเครื่อง")
                        }
                    }
                    if (status != PhoneStatus.STOPPED) {
                        FilledTonalIconButton(
                            onClick = { onChangeStatus(PhoneStatus.STOPPED) },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = CrimsonContainer,
                                contentColor = CrimsonAlert,
                            ),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = "ปิดเครื่อง")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyFleetStateCard(
    hasAnyPhones: Boolean,
    onCreateClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = GraphiteCard),
        border = BorderStroke(1.dp, BorderSlate),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_rig),
                contentDescription = null,
                modifier = Modifier
                    .size(140.dp)
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop,
            )
            Text(
                text = if (hasAnyPhones) "ไม่พบเครื่องในหมวดสถานะนี้" else "ยังไม่มีเครื่อง Cloud Phone",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Text(
                text = if (hasAnyPhones) {
                    "ลองเปลี่ยนตัวกรองด้านบน หรือสร้างเครื่องคลาวด์เพิ่มเพื่อฟาร์มหลายไอดีพร้อมกัน"
                } else {
                    "สร้างเครื่องเสมือนบนคลาวด์เครื่องแรกของคุณ เพื่อเปิดบอทฟาร์มเกมและรันมาโครอัตโนมัติได้ตลอด 24 ชั่วโมง"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Button(
                onClick = onCreateClick,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("empty_create_phone_button"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("สร้างเครื่อง Cloud Phone เครื่องแรก", fontWeight = FontWeight.Bold)
            }
        }
    }
}
