package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudRigRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("กรุณาเข้าสู่ระบบด้วย Google ก่อนใช้งาน CloudRig")
    }

    private fun <T> wrapFirestoreStream(
        uid: String,
        path: String,
        upstream: Flow<T>,
    ): Flow<T> = upstream.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val docRef = db.collection("users").document(uid)
        emitAll(
            wrapFirestoreStream(
                uid = uid,
                path = docRef.path,
                upstream = docRef.snapshots().map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
            )
        )
    }

    fun observeCloudPhones(userId: String): Flow<List<CloudPhone>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val colRef = db.collection("users").document(uid).collection("cloud_phones")
        emitAll(
            wrapFirestoreStream(
                uid = uid,
                path = colRef.path,
                upstream = colRef.snapshots().map { snapshot ->
                    snapshot.toObjects(CloudPhone::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
            )
        )
    }

    fun observeMacros(userId: String): Flow<List<FarmMacro>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val colRef = db.collection("users").document(uid).collection("macros")
        emitAll(
            wrapFirestoreStream(
                uid = uid,
                path = colRef.path,
                upstream = colRef.snapshots().map { snapshot ->
                    snapshot.toObjects(FarmMacro::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
            )
        )
    }

    fun observeFarmLogs(userId: String): Flow<List<FarmLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val colRef = db.collection("users").document(uid).collection("farm_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
        emitAll(
            wrapFirestoreStream(
                uid = uid,
                path = "users/$uid/farm_logs",
                upstream = colRef.snapshots().map { snapshot ->
                    snapshot.toObjects(FarmLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            )
        )
    }

    suspend fun ensureUserProfile(displayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val docRef = db.collection("users").document(activeUid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val profile = UserProfile(
                    userId = activeUid,
                    displayName = displayName.ifBlank { "CloudRig Operator" },
                    preferredRegion = CloudRegion.TH_1.code,
                    ecoAfkDefault = true,
                    autoReconnectDefault = true,
                )
                docRef.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        displayName: String,
        preferredRegion: CloudRegion,
        ecoAfkDefault: Boolean,
        autoReconnectDefault: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to displayName.trim().take(60).ifBlank { "CloudRig Operator" },
                    "preferredRegion" to preferredRegion.code,
                    "ecoAfkDefault" to ecoAfkDefault,
                    "autoReconnectDefault" to autoReconnectDefault,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createCloudPhone(phone: CloudPhone): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cloud_phones"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("cloud_phones")
            val docRef = colRef.document()
            docPath = docRef.path
            docRef.set(phone.toCreateMap(uid)).await()
            appendFarmLogInternal(
                uid = uid,
                phoneId = docRef.id,
                phoneName = phone.name,
                category = LogCategory.START,
                message = "สร้างเครื่องคลาวด์ ${phone.name} (${phone.gameTitle}) โซน ${phone.region}",
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePhoneStatus(
        phone: CloudPhone,
        newStatus: PhoneStatus,
        reasonMessage: String? = null,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cloud_phones/${phone.id}"
        return try {
            val uid = requireUserId()
            require(phone.id.isNotBlank()) { "Phone ID required" }
            val docRef = db.collection("users").document(uid).collection("cloud_phones").document(phone.id)
            docPath = docRef.path

            val tier = PhoneTier.fromId(phone.tier)
            val region = CloudRegion.fromCode(phone.region)
            val (cpu, ram, ping) = when (newStatus) {
                PhoneStatus.RUNNING -> Triple(
                    if (phone.ecoMode) 34L else 64L,
                    tier.defaultRamMb,
                    region.basePingMs + 2L
                )
                PhoneStatus.PAUSED -> Triple(11L, (tier.defaultRamMb * 0.45).toLong(), region.basePingMs)
                PhoneStatus.STOPPED -> Triple(0L, 0L, region.basePingMs)
            }

            docRef.update(
                mapOf(
                    "status" to newStatus.id,
                    "cpuLoadPct" to cpu,
                    "ramUsedMb" to ram,
                    "pingMs" to ping,
                    "totalUptimeMinutes" to (phone.totalUptimeMinutes + if (newStatus != PhoneStatus.RUNNING && phone.status == PhoneStatus.RUNNING.id) 1L else 0L),
                    "cyclesCompleted" to phone.cyclesCompleted,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val category = when (newStatus) {
                PhoneStatus.RUNNING -> LogCategory.START
                PhoneStatus.PAUSED -> LogCategory.PAUSE
                PhoneStatus.STOPPED -> LogCategory.STOP
            }
            val logMsg = reasonMessage ?: when (newStatus) {
                PhoneStatus.RUNNING -> "เปิดโหมดฟาร์ม 24/7 (${FarmMode.fromId(phone.farmMode).shortTh})"
                PhoneStatus.PAUSED -> "พักเครื่องชั่วคราว (คงสถานะเกมใน RAM)"
                PhoneStatus.STOPPED -> "ปิดเครื่องคลาวด์เรียบร้อย"
            }
            appendFarmLogInternal(uid, phone.id, phone.name, category, logMsg)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePhoneConfig(
        phoneId: String,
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
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cloud_phones/$phoneId"
        return try {
            val uid = requireUserId()
            require(phoneId.isNotBlank()) { "Phone ID required" }
            val docRef = db.collection("users").document(uid).collection("cloud_phones").document(phoneId)
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "name" to name.trim().take(50).ifBlank { "Cloud Node" },
                "gameTitle" to gameTitle.trim().take(60).ifBlank { "Game Client" },
                "gameGenre" to gameGenre.id,
                "tier" to tier.id,
                "region" to region.code,
                "farmMode" to farmMode.id,
                "resolution" to if (resolution == "720p") "720p" else "1080p",
                "fpsLimit" to fpsLimit.coerceIn(15L, 120L),
                "ecoMode" to ecoMode,
                "autoRestart" to autoRestart,
                "antiAfkIntervalSec" to antiAfkIntervalSec.coerceIn(15L, 600L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val cleanMacro = activeMacroName?.trim()?.take(60)
            if (!cleanMacro.isNullOrEmpty()) {
                payload["activeMacroName"] = cleanMacro
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordPhoneCycle(
        phone: CloudPhone,
        macroName: String?,
        logCategory: LogCategory,
        message: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cloud_phones/${phone.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("cloud_phones").document(phone.id)
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "cyclesCompleted" to FieldValue.increment(1L),
                "totalUptimeMinutes" to FieldValue.increment(5L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!macroName.isNullOrBlank()) {
                payload["activeMacroName"] = macroName.trim().take(60)
            }
            docRef.update(payload).await()
            appendFarmLogInternal(uid, phone.id, phone.name, logCategory, message)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun batchUpdatePhoneStatus(
        phones: List<CloudPhone>,
        targetStatus: PhoneStatus,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/cloud_phones"
        return try {
            val activeUid = requireUserId()
            if (phones.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            phones.forEach { phone ->
                val docRef = db.collection("users").document(activeUid).collection("cloud_phones").document(phone.id)
                val tier = PhoneTier.fromId(phone.tier)
                val region = CloudRegion.fromCode(phone.region)
                val (cpu, ram, ping) = when (targetStatus) {
                    PhoneStatus.RUNNING -> Triple(if (phone.ecoMode) 34L else 64L, tier.defaultRamMb, region.basePingMs + 2L)
                    PhoneStatus.PAUSED -> Triple(11L, (tier.defaultRamMb * 0.45).toLong(), region.basePingMs)
                    PhoneStatus.STOPPED -> Triple(0L, 0L, region.basePingMs)
                }
                batch.update(
                    docRef,
                    mapOf(
                        "status" to targetStatus.id,
                        "cpuLoadPct" to cpu,
                        "ramUsedMb" to ram,
                        "pingMs" to ping,
                        "totalUptimeMinutes" to phone.totalUptimeMinutes,
                        "cyclesCompleted" to phone.cyclesCompleted,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            val logRef = db.collection("users").document(activeUid).collection("farm_logs").document()
            batch.set(
                logRef,
                FarmLog(
                    userId = activeUid,
                    phoneId = "batch_sync",
                    phoneName = "Batch Sync (${phones.size} จอ)",
                    category = LogCategory.BATCH.id,
                    message = "ซิงค์คำสั่ง '${targetStatus.labelTh}' ไปยัง ${phones.size} เครื่องพร้อมกัน",
                ).toCreateMap(activeUid)
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudPhone(phoneId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cloud_phones/$phoneId"
        return try {
            val uid = requireUserId()
            require(phoneId.isNotBlank()) { "Phone ID required" }
            val docRef = db.collection("users").document(uid).collection("cloud_phones").document(phoneId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createMacro(macro: FarmMacro): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/macros"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("macros").document()
            docPath = docRef.path
            docRef.set(macro.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleMacro(macroId: String, enabled: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/macros/$macroId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("macros").document(macroId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun executeMacro(macro: FarmMacro, targetPhone: CloudPhone?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/macros/${macro.id}"
        return try {
            val uid = requireUserId()
            val macroRef = db.collection("users").document(uid).collection("macros").document(macro.id)
            docPath = macroRef.path
            macroRef.update(
                mapOf(
                    "runCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (targetPhone != null) {
                recordPhoneCycle(
                    phone = targetPhone,
                    macroName = macro.name,
                    logCategory = LogCategory.MACRO,
                    message = "รันมาโคร '${macro.name}' (${macro.steps.size} ขั้นตอน) สำเร็จ",
                ).getOrThrow()
            } else {
                appendFarmLogInternal(
                    uid = uid,
                    phoneId = "macro_${macro.id}",
                    phoneName = macro.targetGame,
                    category = LogCategory.MACRO,
                    message = "ทดสอบรันมาโคร '${macro.name}' (${macro.steps.size} ขั้นตอน) สำเร็จ",
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMacro(macroId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/macros/$macroId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("macros").document(macroId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun appendCustomLog(
        phoneId: String,
        phoneName: String,
        category: LogCategory,
        message: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/farm_logs"
        return try {
            val activeUid = requireUserId()
            appendFarmLogInternal(activeUid, phoneId, phoneName, category, message)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun appendFarmLogInternal(
        uid: String,
        phoneId: String,
        phoneName: String,
        category: LogCategory,
        message: String,
    ) {
        val logRef = db.collection("users").document(uid).collection("farm_logs").document()
        logRef.set(
            FarmLog(
                userId = uid,
                phoneId = phoneId,
                phoneName = phoneName,
                category = category.id,
                message = message,
            ).toCreateMap(uid)
        ).await()
    }
}
