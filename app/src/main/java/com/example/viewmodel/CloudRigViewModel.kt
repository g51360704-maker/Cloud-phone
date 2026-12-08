package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudPhone
import com.example.data.CloudRegion
import com.example.data.CloudRigRepository
import com.example.data.FarmLog
import com.example.data.FarmMacro
import com.example.data.FarmMode
import com.example.data.GameGenre
import com.example.data.LogCategory
import com.example.data.MacroSchedule
import com.example.data.PhoneStatus
import com.example.data.PhoneTier
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class CloudRigViewModel(
    private val repository: CloudRigRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId)
            .toUiState("โหลดข้อมูลโปรไฟล์ไม่สำเร็จ")

    val phonesState: StateFlow<UiState<List<CloudPhone>>> =
        repository.observeCloudPhones(currentUserId)
            .toUiState("โหลดรายการเครื่อง Cloud Phone ไม่สำเร็จ")

    val macrosState: StateFlow<UiState<List<FarmMacro>>> =
        repository.observeMacros(currentUserId)
            .toUiState("โหลดรายการมาโครไม่สำเร็จ")

    val logsState: StateFlow<UiState<List<FarmLog>>> =
        repository.observeFarmLogs(currentUserId)
            .toUiState("โหลดบันทึกการทำงานไม่สำเร็จ")

    private val _liveTickSeconds = MutableStateFlow(0L)
    val liveTickSeconds: StateFlow<Long> = _liveTickSeconds.asStateFlow()

    private val _selectedPhoneIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedPhoneIds: StateFlow<Set<String>> = _selectedPhoneIds.asStateFlow()

    private val _isBatchMode = MutableStateFlow(false)
    val isBatchMode: StateFlow<Boolean> = _isBatchMode.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(userDisplayName)
        }
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                _liveTickSeconds.value += 1L
            }
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error: ${rootError.message}", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun toggleBatchMode() {
        val next = !_isBatchMode.value
        _isBatchMode.value = next
        if (!next) {
            _selectedPhoneIds.value = emptySet()
        }
    }

    fun togglePhoneSelection(phoneId: String) {
        val current = _selectedPhoneIds.value.toMutableSet()
        if (!current.add(phoneId)) {
            current.remove(phoneId)
        }
        _selectedPhoneIds.value = current
    }

    fun selectAllPhones(phones: List<CloudPhone>) {
        _selectedPhoneIds.value = phones.map { it.id }.toSet()
    }

    fun createCloudPhone(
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
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val status = if (startImmediately) PhoneStatus.RUNNING else PhoneStatus.PAUSED
            val phone = CloudPhone(
                userId = currentUserId,
                name = name,
                gameTitle = gameTitle,
                gameGenre = gameGenre.id,
                tier = tier.id,
                region = region.code,
                status = status.id,
                farmMode = farmMode.id,
                resolution = resolution,
                fpsLimit = fpsLimit,
                ecoMode = ecoMode,
                autoRestart = autoRestart,
                antiAfkIntervalSec = antiAfkIntervalSec,
                pingMs = region.basePingMs + 2L,
                cpuLoadPct = if (startImmediately) (if (ecoMode) 34L else 62L) else 12L,
                ramUsedMb = if (startImmediately) tier.defaultRamMb else (tier.defaultRamMb * 0.45).toLong(),
                totalUptimeMinutes = 0L,
                cyclesCompleted = 0L,
                activeMacroName = farmMode.shortTh,
            )
            repository.createCloudPhone(phone)
                .onSuccess {
                    _feedbackMessage.value = "เปิดใช้งานเครื่องคลาวด์ ${phone.name} เรียบร้อย"
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "สร้างเครื่องคลาวด์ไม่สำเร็จ"
                }
            _isBusy.value = false
        }
    }

    fun setPhoneStatus(phone: CloudPhone, status: PhoneStatus, reason: String? = null) {
        viewModelScope.launch {
            repository.updatePhoneStatus(phone, status, reason)
                .onSuccess {
                    _feedbackMessage.value = "${phone.name}: ${status.labelTh}"
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "อัปเดตสถานะไม่สำเร็จ"
                }
        }
    }

    fun updatePhoneConfiguration(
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
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updatePhoneConfig(
                phoneId = phoneId,
                name = name,
                gameTitle = gameTitle,
                gameGenre = gameGenre,
                tier = tier,
                region = region,
                farmMode = farmMode,
                resolution = resolution,
                fpsLimit = fpsLimit,
                ecoMode = ecoMode,
                autoRestart = autoRestart,
                antiAfkIntervalSec = antiAfkIntervalSec,
                activeMacroName = activeMacroName,
            ).onSuccess {
                _feedbackMessage.value = "บันทึกการตั้งค่า $name แล้ว"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "บันทึกการตั้งค่าไม่สำเร็จ"
            }
            _isBusy.value = false
        }
    }

    fun triggerConsoleAction(
        phone: CloudPhone,
        actionLabel: String,
        category: LogCategory = LogCategory.HEARTBEAT,
    ) {
        viewModelScope.launch {
            repository.recordPhoneCycle(
                phone = phone,
                macroName = actionLabel,
                logCategory = category,
                message = "ส่งคำสั่ง '$actionLabel' ไปยัง ${phone.name}",
            ).onSuccess {
                _feedbackMessage.value = "ส่งคำสั่ง $actionLabel สำเร็จ"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "ส่งคำสั่งไม่สำเร็จ"
            }
        }
    }

    fun batchUpdateStatus(phones: List<CloudPhone>, status: PhoneStatus) {
        val targets = phones.filter { it.id in _selectedPhoneIds.value }
        if (targets.isEmpty()) {
            _feedbackMessage.value = "กรุณาเลือกเครื่องอย่างน้อย 1 เครื่อง"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.batchUpdatePhoneStatus(targets, status)
                .onSuccess {
                    _feedbackMessage.value = "ซิงค์คำสั่ง '${status.labelTh}' ให้ ${targets.size} เครื่องแล้ว"
                    _isBatchMode.value = false
                    _selectedPhoneIds.value = emptySet()
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "ซิงค์กลุ่มไม่สำเร็จ"
                }
            _isBusy.value = false
        }
    }

    fun deleteCloudPhone(phone: CloudPhone, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteCloudPhone(phone.id)
                .onSuccess {
                    _feedbackMessage.value = "ลบเครื่อง ${phone.name} แล้ว"
                    onDeleted()
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "ลบเครื่องไม่สำเร็จ"
                }
            _isBusy.value = false
        }
    }

    fun createMacro(
        name: String,
        targetGame: String,
        schedule: MacroSchedule,
        intervalSeconds: Long,
        steps: List<String>,
        assignedPhoneId: String?,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val macro = FarmMacro(
                userId = currentUserId,
                name = name,
                targetGame = targetGame,
                scheduleMode = schedule.id,
                intervalSeconds = intervalSeconds,
                enabled = true,
                steps = steps,
                runCount = 0L,
                assignedPhoneId = assignedPhoneId,
            )
            repository.createMacro(macro)
                .onSuccess {
                    _feedbackMessage.value = "สร้างมาโคร '${macro.name}' เรียบร้อย"
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "สร้างมาโครไม่สำเร็จ"
                }
            _isBusy.value = false
        }
    }

    fun toggleMacro(macro: FarmMacro) {
        viewModelScope.launch {
            repository.toggleMacro(macro.id, !macro.enabled)
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "สลับสถานะมาโครไม่สำเร็จ"
                }
        }
    }

    fun executeMacro(macro: FarmMacro, phones: List<CloudPhone>) {
        val targetPhone = phones.firstOrNull { it.id == macro.assignedPhoneId }
            ?: phones.firstOrNull { it.status == PhoneStatus.RUNNING.id }
        viewModelScope.launch {
            repository.executeMacro(macro, targetPhone)
                .onSuccess {
                    val dest = targetPhone?.name ?: macro.targetGame
                    _feedbackMessage.value = "รันมาโคร '${macro.name}' บน $dest สำเร็จ"
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "รันมาโครไม่สำเร็จ"
                }
        }
    }

    fun deleteMacro(macro: FarmMacro) {
        viewModelScope.launch {
            repository.deleteMacro(macro.id)
                .onSuccess {
                    _feedbackMessage.value = "ลบมาโคร '${macro.name}' แล้ว"
                }
                .onFailure {
                    _feedbackMessage.value = it.localizedMessage ?: "ลบมาโครไม่สำเร็จ"
                }
        }
    }

    fun addLootMilestoneLog(phone: CloudPhone?, note: String) {
        if (note.isBlank()) return
        viewModelScope.launch {
            repository.appendCustomLog(
                phoneId = phone?.id ?: "manual_note",
                phoneName = phone?.name ?: "CloudRig Console",
                category = LogCategory.LOOT,
                message = note.trim(),
            ).onSuccess {
                _feedbackMessage.value = "บันทึกผลฟาร์มแล้ว"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "บันทึกผลฟาร์มไม่สำเร็จ"
            }
        }
    }

    fun updatePreferences(
        displayName: String,
        preferredRegion: CloudRegion,
        ecoAfkDefault: Boolean,
        autoReconnectDefault: Boolean,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfilePreferences(
                displayName = displayName,
                preferredRegion = preferredRegion,
                ecoAfkDefault = ecoAfkDefault,
                autoReconnectDefault = autoReconnectDefault,
            ).onSuccess {
                _feedbackMessage.value = "อัปเดตการตั้งค่าบัญชีแล้ว"
            }.onFailure {
                _feedbackMessage.value = it.localizedMessage ?: "อัปเดตการตั้งค่าไม่สำเร็จ"
            }
            _isBusy.value = false
        }
    }

    fun formatUptime(baseMinutes: Long, isRunning: Boolean, tickSec: Long): String {
        val totalSeconds = (baseMinutes * 60L) + if (isRunning) tickSec else 0L
        val hours = totalSeconds / 3600L
        val mins = (totalSeconds % 3600L) / 60L
        val secs = totalSeconds % 60L
        return String.format("%02d:%02d:%02d", hours, mins, secs)
    }

    private companion object {
        const val TAG = "CloudRigVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
