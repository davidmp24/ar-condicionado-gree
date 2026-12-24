package com.greeac.remote.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.greeac.remote.cycle.CycleConfig
import com.greeac.remote.cycle.CycleConfigRepository
import com.greeac.remote.cycle.CycleOperationMode
import com.greeac.remote.cycle.CyclePreset
import com.greeac.remote.cycle.CycleStatus
import com.greeac.remote.cycle.CustomCyclePreset
import com.greeac.remote.cycle.SmartCycleStateHolder
import com.greeac.remote.data.AcStateRepository
import com.greeac.remote.domain.model.AcMode
import com.greeac.remote.domain.model.AcState
import com.greeac.remote.domain.model.FanSpeed
import com.greeac.remote.domain.model.GreeProfile
import com.greeac.remote.ir.GreeProtocolEncoder
import com.greeac.remote.ir.IrTransmissionResult
import com.greeac.remote.ir.IrTransmitter
import com.greeac.remote.ir.ProntoHexParser
import com.greeac.remote.sensor.AmbientTemperatureProvider
import com.greeac.remote.sensor.DeviceThermalDiagnostics
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class RemoteTab(val label: String) {
    CONTROL("Controle"),
    SMART_CYCLE("Ciclo Inteligente")
}

data class AcRemoteUiState(
    val selectedTab: RemoteTab = RemoteTab.CONTROL,
    val acState: AcState = AcState(profile = GreeProfile.YAN1F1),
    val hasIrEmitter: Boolean = true,
    val isTransmittingIr: Boolean = false,
    val lastFrameHex: String = "",
    val lastStatusMessage: String = "Pronto para emissão IR 38 kHz (YAN1F1)",
    val showNoIrDialog: Boolean = false,
    val showAimGuideDialog: Boolean = false,
    val showLineOfSightDialog: Boolean = false,
    val showCreatePresetDialog: Boolean = false,
    val prontoHexInput: String = "",
    val prontoError: String? = null,
    val prontoSummary: String? = null,
    val cycleConfig: CycleConfig = CycleConfig(),
    val cycleStatus: CycleStatus = CycleStatus(),
    val customPresets: List<CustomCyclePreset> = emptyList(),
    val thermalDiagnostics: DeviceThermalDiagnostics = DeviceThermalDiagnostics()
)

class AcRemoteViewModel(
    private val repository: AcStateRepository,
    private val cycleConfigRepository: CycleConfigRepository,
    private val transmitter: IrTransmitter,
    private val ambientTemperatureProvider: AmbientTemperatureProvider
) : ViewModel() {

    private val _uiState: MutableStateFlow<AcRemoteUiState>
    val uiState: StateFlow<AcRemoteUiState>

    private val irTransmitMutex = Mutex()
    private var irPulseJob: Job? = null

    init {
        val savedState = repository.loadState().copy(profile = GreeProfile.YAN1F1)
        val savedCycleConfig = cycleConfigRepository.loadConfig()
        val savedCustomPresets = cycleConfigRepository.loadCustomPresets()
        val thermalDiag = ambientTemperatureProvider.readDiagnostics()
        val emitterPresent = transmitter.hasIrEmitter()

        _uiState = MutableStateFlow(
            AcRemoteUiState(
                acState = savedState,
                hasIrEmitter = emitterPresent,
                lastFrameHex = GreeProtocolEncoder.formatFrameHex(savedState),
                lastStatusMessage = if (emitterPresent) {
                    "Emissor IR pronto (Gree YAN1F1)"
                } else {
                    "Modo simulação (sem hardware IR)"
                },
                showNoIrDialog = !emitterPresent,
                cycleConfig = savedCycleConfig,
                cycleStatus = SmartCycleStateHolder.status.value,
                customPresets = savedCustomPresets,
                thermalDiagnostics = thermalDiag
            )
        )
        uiState = _uiState.asStateFlow()

        viewModelScope.launch {
            SmartCycleStateHolder.status.collect { status ->
                _uiState.update { current ->
                    current.copy(cycleStatus = status)
                }
            }
        }
    }

    fun selectTab(tab: RemoteTab) {
        if (tab == RemoteTab.SMART_CYCLE) {
            refreshThermalDiagnostics()
        }
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun refreshThermalDiagnostics() {
        val diag = ambientTemperatureProvider.readDiagnostics()
        _uiState.update { it.copy(thermalDiagnostics = diag) }
    }

    fun togglePower() = updateAndTransmit { it.copy(power = !it.power) }

    fun incrementTemp() = updateAndTransmit { state ->
        val nextTemp = (state.clampedTemperatureC + 1).coerceAtMost(AcState.MAX_TEMP_C)
        state.copy(power = true, temperatureC = nextTemp)
    }

    fun decrementTemp() = updateAndTransmit { state ->
        val nextTemp = (state.clampedTemperatureC - 1).coerceAtLeast(AcState.MIN_TEMP_C)
        state.copy(power = true, temperatureC = nextTemp)
    }

    fun selectMode(mode: AcMode) = updateAndTransmit { state ->
        state.copy(power = true, mode = mode)
    }

    fun selectFanSpeed(speed: FanSpeed) = updateAndTransmit { state ->
        state.copy(power = true, fanSpeed = speed)
    }

    fun toggleSwing() = updateAndTransmit { state ->
        state.copy(swingVertical = !state.swingVertical)
    }

    fun toggleSleep() = updateAndTransmit { state ->
        state.copy(sleep = !state.sleep)
    }

    fun toggleLight() = updateAndTransmit { state ->
        state.copy(light = !state.light)
    }

    fun toggleXFan() = updateAndTransmit { state ->
        state.copy(xFan = !state.xFan)
    }

    fun toggleEcono() = updateAndTransmit { state ->
        state.copy(econo = !state.econo)
    }

    fun toggleHaptics() {
        val updated = _uiState.value.acState.copy(hapticsEnabled = !_uiState.value.acState.hapticsEnabled)
        repository.saveState(updated)
        _uiState.update { current ->
            current.copy(
                acState = updated,
                lastStatusMessage = if (updated.hapticsEnabled) {
                    "Vibração tátil ativada"
                } else {
                    "Vibração tátil desativada"
                }
            )
        }
    }

    fun updateCycleConfig(transform: (CycleConfig) -> CycleConfig) {
        if (_uiState.value.cycleStatus.isRunning) return
        val updated = transform(_uiState.value.cycleConfig)
        cycleConfigRepository.saveConfig(updated)
        _uiState.update { it.copy(cycleConfig = updated) }
    }

    fun applyPreset(preset: CyclePreset) {
        if (_uiState.value.cycleStatus.isRunning) return
        val current = _uiState.value.cycleConfig
        val updated = preset.config.copy(
            operationMode = CycleOperationMode.MANUAL,
            dimAcLedAtNight = current.dimAcLedAtNight,
            ceilingToBedOffsetC = current.ceilingToBedOffsetC
        )
        cycleConfigRepository.saveConfig(updated)
        _uiState.update {
            it.copy(
                cycleConfig = updated,
                lastStatusMessage = "Preset manual aplicado: ${preset.label}"
            )
        }
    }

    fun openCreatePresetDialog() {
        if (_uiState.value.cycleStatus.isRunning) return
        _uiState.update { it.copy(showCreatePresetDialog = true) }
    }

    fun dismissCreatePresetDialog() {
        _uiState.update { it.copy(showCreatePresetDialog = false) }
    }

    fun saveCurrentAsCustomPreset(name: String) {
        val trimmed = name.trim().take(32)
        if (trimmed.isEmpty()) return
        val preset = CustomCyclePreset(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            config = _uiState.value.cycleConfig
        )
        val updatedList = cycleConfigRepository.saveCustomPreset(preset)
        _uiState.update {
            it.copy(
                customPresets = updatedList,
                showCreatePresetDialog = false,
                lastStatusMessage = "Preset salvo: $trimmed"
            )
        }
    }

    fun applyCustomPreset(preset: CustomCyclePreset) {
        if (_uiState.value.cycleStatus.isRunning) return
        cycleConfigRepository.saveConfig(preset.config)
        _uiState.update {
            it.copy(
                cycleConfig = preset.config,
                lastStatusMessage = "Preset aplicado: ${preset.name}"
            )
        }
    }

    fun deleteCustomPreset(id: String) {
        if (_uiState.value.cycleStatus.isRunning) return
        val updatedList = cycleConfigRepository.deleteCustomPreset(id)
        _uiState.update {
            it.copy(
                customPresets = updatedList,
                lastStatusMessage = "Preset personalizado removido"
            )
        }
    }

    fun requestStartSmartCycle() {
        _uiState.update { it.copy(showLineOfSightDialog = true) }
    }

    fun dismissLineOfSightDialog() {
        _uiState.update { it.copy(showLineOfSightDialog = false) }
    }

    fun onSmartCycleConfirmedStarted() {
        cycleConfigRepository.markLineOfSightWarningSeen()
        val cfg = _uiState.value.cycleConfig
        val msg = if (cfg.operationMode == CycleOperationMode.AUTO_ECO_SLEEP) {
            "Ciclo Automático iniciado (${cfg.autoProfile.label} • ${cfg.autoProfile.badge})"
        } else {
            "Ciclo Manual iniciado (${cfg.coolDurationMinutes}m Frio / ${cfg.fanDurationMinutes}m Vent.)"
        }
        _uiState.update {
            it.copy(
                showLineOfSightDialog = false,
                lastStatusMessage = msg
            )
        }
    }

    fun onSmartCycleStopped(turnOffAc: Boolean) {
        _uiState.update {
            it.copy(
                lastStatusMessage = if (turnOffAc) {
                    "Ciclo encerrado e comando OFF enviado"
                } else {
                    "Ciclo Inteligente encerrado"
                }
            )
        }
    }

    fun updateProntoHexInput(raw: String) {
        _uiState.update { it.copy(prontoHexInput = raw, prontoError = null) }
    }

    fun transmitProntoHex(raw: String = _uiState.value.prontoHexInput) {
        val parsed = ProntoHexParser.parse(raw)
        parsed.onFailure { error ->
            _uiState.update {
                it.copy(
                    prontoError = error.message ?: "Código Pronto Hex inválido.",
                    prontoSummary = null
                )
            }
        }.onSuccess { signal ->
            val durationMs = signal.totalDurationMicros / 1000.0
            val summary = "${signal.frequencyHz} Hz | ${signal.patternMicros.size} pulsos | %.1f ms".format(durationMs)
            _uiState.update {
                it.copy(
                    prontoError = null,
                    prontoSummary = summary
                )
            }
            triggerIrPulse()
            viewModelScope.launch {
                val result = irTransmitMutex.withLock {
                    withContext(Dispatchers.Default) {
                        transmitter.transmit(signal)
                    }
                }
                val statusText = when (result) {
                    IrTransmissionResult.Success -> "Pronto Hex emitido ($summary)"
                    IrTransmissionResult.NoHardwareEmitter -> "Pronto Hex validado (simulação sem IR)"
                    is IrTransmissionResult.Failure -> result.reason
                }
                _uiState.update { it.copy(lastStatusMessage = statusText) }
            }
        }
    }

    fun dismissNoIrDialog() {
        _uiState.update { it.copy(showNoIrDialog = false) }
    }

    fun openAimGuide() {
        _uiState.update { it.copy(showAimGuideDialog = true) }
    }

    fun dismissAimGuide() {
        _uiState.update { it.copy(showAimGuideDialog = false) }
    }

    private fun updateAndTransmit(transform: (AcState) -> AcState) {
        val updated = transform(_uiState.value.acState).copy(profile = GreeProfile.YAN1F1)
        repository.saveState(updated)
        _uiState.update { current ->
            current.copy(
                acState = updated,
                lastFrameHex = GreeProtocolEncoder.formatFrameHex(updated)
            )
        }
        transmitState(updated)
    }

    private fun transmitState(state: AcState) {
        triggerIrPulse()
        viewModelScope.launch {
            val result = irTransmitMutex.withLock {
                withContext(Dispatchers.Default) {
                    val signal = GreeProtocolEncoder.encode(state)
                    transmitter.transmit(signal)
                }
            }
            val message = when (result) {
                IrTransmissionResult.Success ->
                    "Comando IR enviado (YAN1F1 • ${state.clampedTemperatureC}°C)"
                IrTransmissionResult.NoHardwareEmitter ->
                    "Frame YAN1F1 codificado (modo simulação)"
                is IrTransmissionResult.Failure -> result.reason
            }
            _uiState.update { it.copy(lastStatusMessage = message) }
        }
    }

    private fun triggerIrPulse() {
        irPulseJob?.cancel()
        irPulseJob = viewModelScope.launch {
            _uiState.update { it.copy(isTransmittingIr = true) }
            delay(IR_PULSE_DURATION_MS)
            _uiState.update { it.copy(isTransmittingIr = false) }
        }
    }

    companion object {
        private const val IR_PULSE_DURATION_MS = 260L

        fun factory(
            repository: AcStateRepository,
            cycleConfigRepository: CycleConfigRepository,
            transmitter: IrTransmitter,
            ambientTemperatureProvider: AmbientTemperatureProvider
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(AcRemoteViewModel::class.java)) {
                    "Unsupported ViewModel class: ${modelClass.name}"
                }
                return AcRemoteViewModel(
                    repository,
                    cycleConfigRepository,
                    transmitter,
                    ambientTemperatureProvider
                ) as T
            }
        }
    }
}
