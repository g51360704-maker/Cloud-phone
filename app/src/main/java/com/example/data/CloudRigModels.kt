package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CloudRegion(val code: String, val labelTh: String, val basePingMs: Long) {
    TH_1("TH-1", "กรุงเทพฯ TH-1", 9L),
    SG_1("SG-1", "สิงคโปร์ SG-1", 18L),
    HK_1("HK-1", "ฮ่องกง HK-1", 28L),
    JP_2("JP-2", "โตเกียว JP-2", 42L);

    companion object {
        fun fromCode(raw: String): CloudRegion =
            entries.firstOrNull { it.code == raw } ?: SG_1
    }
}

enum class PhoneTier(
    val id: String,
    val title: String,
    val specLabel: String,
    val defaultRamMb: Long,
    val maxFps: Long,
) {
    AERO_S2("AERO_S2", "Aero S2", "4 vCPU · 6 GB · Android 14", 3600L, 60L),
    TITAN_PRO("TITAN_PRO", "Titan Pro", "8 vCPU · 12 GB · Android 14", 5400L, 90L),
    ULTRA_GPU("ULTRA_GPU", "Ultra GPU", "12 vCPU · 16 GB · RTX Cloud", 7200L, 120L);

    companion object {
        fun fromId(raw: String): PhoneTier =
            entries.firstOrNull { it.id == raw } ?: TITAN_PRO
    }
}

enum class PhoneStatus(val id: String, val labelTh: String) {
    RUNNING("RUNNING", "กำลังฟาร์ม 24/7"),
    PAUSED("PAUSED", "พักชั่วคราว"),
    STOPPED("STOPPED", "ปิดเครื่อง");

    companion object {
        fun fromId(raw: String): PhoneStatus =
            entries.firstOrNull { it.id == raw } ?: STOPPED
    }
}

enum class FarmMode(val id: String, val labelTh: String, val shortTh: String) {
    AUTO_QUEST("AUTO_QUEST", "Auto Quest & เก็บเลเวล", "Auto Quest"),
    DUNGEON_LOOP("DUNGEON_LOOP", "วนดันเจี้ยน 24 ชั่วโมง", "Dungeon Loop"),
    RESOURCE_MINE("RESOURCE_MINE", "ขุดแร่ & เก็บทรัพยากร", "Resource Mine"),
    BOSS_SNIPER("BOSS_SNIPER", "ดักบอส & รีสปอนอัตโนมัติ", "Boss Sniper"),
    DAILY_SWEEP("DAILY_SWEEP", "เคลียร์เควสต์รายวัน", "Daily Sweep");

    companion object {
        fun fromId(raw: String): FarmMode =
            entries.firstOrNull { it.id == raw } ?: AUTO_QUEST
    }
}

enum class GameGenre(val id: String, val labelTh: String) {
    MMO("MMO", "MMORPG"),
    RPG("RPG", "Action RPG"),
    STRATEGY("STRATEGY", "Strategy / SLG"),
    IDLE("IDLE", "Idle / AFK");

    companion object {
        fun fromId(raw: String): GameGenre =
            entries.firstOrNull { it.id == raw } ?: MMO
    }
}

enum class MacroSchedule(val id: String, val labelTh: String) {
    LOOP_24H("LOOP_24H", "วนลูปต่อเนื่อง 24 ชม."),
    INTERVAL_30M("INTERVAL_30M", "ทุกๆ 30 นาที"),
    DAILY_RESET("DAILY_RESET", "รีเซ็ตรายวัน 04:00"),
    BOSS_WINDOW("BOSS_WINDOW", "ช่วงบอสเกิด");

    companion object {
        fun fromId(raw: String): MacroSchedule =
            entries.firstOrNull { it.id == raw } ?: LOOP_24H
    }
}

enum class LogCategory(val id: String, val labelTh: String) {
    START("START", "เปิดเครื่อง"),
    PAUSE("PAUSE", "พักเครื่อง"),
    STOP("STOP", "ปิดเครื่อง"),
    MACRO("MACRO", "มาโคร"),
    HEARTBEAT("HEARTBEAT", "Anti-AFK"),
    RECONNECT("RECONNECT", "ต่อเน็ตอัตโนมัติ"),
    LOOT("LOOT", "บันทึกฟาร์ม"),
    BATCH("BATCH", "ซิงค์กลุ่ม");

    companion object {
        fun fromId(raw: String): LogCategory =
            entries.firstOrNull { it.id == raw } ?: HEARTBEAT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val preferredRegion: String = CloudRegion.TH_1.code,
    val ecoAfkDefault: Boolean = true,
    val autoReconnectDefault: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.take(60).ifBlank { "CloudRig Operator" },
        "preferredRegion" to CloudRegion.fromCode(preferredRegion).code,
        "ecoAfkDefault" to ecoAfkDefault,
        "autoReconnectDefault" to autoReconnectDefault,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class CloudPhone(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val gameTitle: String = "",
    val gameGenre: String = GameGenre.MMO.id,
    val tier: String = PhoneTier.TITAN_PRO.id,
    val region: String = CloudRegion.SG_1.code,
    val status: String = PhoneStatus.RUNNING.id,
    val farmMode: String = FarmMode.AUTO_QUEST.id,
    val resolution: String = "1080p",
    val fpsLimit: Long = 60L,
    val ecoMode: Boolean = true,
    val autoRestart: Boolean = true,
    val antiAfkIntervalSec: Long = 45L,
    val pingMs: Long = 18L,
    val cpuLoadPct: Long = 42L,
    val ramUsedMb: Long = 4800L,
    val totalUptimeMinutes: Long = 0L,
    val cyclesCompleted: Long = 0L,
    val activeMacroName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "name" to name.trim().take(50).ifBlank { "Cloud Node" },
            "gameTitle" to gameTitle.trim().take(60).ifBlank { "Game Client" },
            "gameGenre" to GameGenre.fromId(gameGenre).id,
            "tier" to PhoneTier.fromId(tier).id,
            "region" to CloudRegion.fromCode(region).code,
            "status" to PhoneStatus.fromId(status).id,
            "farmMode" to FarmMode.fromId(farmMode).id,
            "resolution" to if (resolution == "720p") "720p" else "1080p",
            "fpsLimit" to fpsLimit.coerceIn(15L, 120L),
            "ecoMode" to ecoMode,
            "autoRestart" to autoRestart,
            "antiAfkIntervalSec" to antiAfkIntervalSec.coerceIn(15L, 600L),
            "pingMs" to pingMs.coerceIn(1L, 999L),
            "cpuLoadPct" to cpuLoadPct.coerceIn(0L, 100L),
            "ramUsedMb" to ramUsedMb.coerceIn(0L, 32768L),
            "totalUptimeMinutes" to totalUptimeMinutes.coerceAtLeast(0L),
            "cyclesCompleted" to cyclesCompleted.coerceAtLeast(0L),
            "activeMacroName" to activeMacroName?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class FarmMacro(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val targetGame: String = "",
    val scheduleMode: String = MacroSchedule.LOOP_24H.id,
    val intervalSeconds: Long = 30L,
    val enabled: Boolean = true,
    val steps: List<String> = listOf("TAP(540,1420) · Auto Skill", "WAIT(5s)"),
    val runCount: Long = 0L,
    val assignedPhoneId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val sanitizedSteps = steps
            .map { it.trim().take(120) }
            .filter { it.isNotEmpty() }
            .take(12)
            .ifEmpty { listOf("TAP(540,1420) · Auto Attack") }
        val raw = mutableMapOf<String, Any?>(
            "userId" to uid,
            "name" to name.trim().take(60).ifBlank { "AFK Macro" },
            "targetGame" to targetGame.trim().take(60).ifBlank { "All Games" },
            "scheduleMode" to MacroSchedule.fromId(scheduleMode).id,
            "intervalSeconds" to intervalSeconds.coerceIn(5L, 86400L),
            "enabled" to enabled,
            "steps" to sanitizedSteps,
            "runCount" to runCount.coerceAtLeast(0L),
            "assignedPhoneId" to assignedPhoneId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class FarmLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phoneId: String = "",
    val phoneName: String = "",
    val category: String = LogCategory.HEARTBEAT.id,
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "phoneId" to phoneId.trim().take(128).ifBlank { "console" },
        "phoneName" to phoneName.trim().take(60).ifBlank { "CloudRig" },
        "category" to LogCategory.fromId(category).id,
        "message" to message.trim().take(200).ifBlank { "Event recorded" },
        "createdAt" to FieldValue.serverTimestamp(),
    )
}
