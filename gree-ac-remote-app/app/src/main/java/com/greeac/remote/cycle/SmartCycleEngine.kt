package com.greeac.remote.cycle

import com.greeac.remote.domain.model.AcMode
import com.greeac.remote.domain.model.AcState
import com.greeac.remote.domain.model.FanSpeed
import com.greeac.remote.domain.model.GreeProfile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SmartCycleEngine(
    private val commandSender: GreeCycleCommandSender,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val tickDelayMs: Long = 1_000L,
    private val secondsPerMinute: Long = 60L,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val onStatusChanged: ((CycleStatus) -> Unit)? = null,
    private val onCycleFinished: (() -> Unit)? = null
) {
    private val _status = MutableStateFlow(CycleStatus())
    val status: StateFlow<CycleStatus> = _status.asStateFlow()

    private var cycleJob: Job? = null

    @Volatile
    private var paused: Boolean = false

    fun startCycle(config: CycleConfig) {
        cycleJob?.cancel()
        cycleJob = null
        paused = false

        cycleJob = scope.launch(dispatcher) {
            val isAuto = config.operationMode == CycleOperationMode.AUTO_ECO_SLEEP
            var elapsedSeconds = 0L
            var totalSecondsLeft = config.totalDurationMinutes?.let { it * secondsPerMinute }

            var currentStage: AutoSleepStage? = if (isAuto) {
                AutoSleepStrategy.resolveStage(0L, config.totalDurationMinutes, config.autoProfile)
            } else {
                null
            }

            var currentPhase = if (currentStage?.fanOnlyStage == true) {
                CyclePhase.FAN_ONLY
            } else {
                CyclePhase.COOLING
            }

            var bedTargetTemp = currentStage?.temperatureC ?: config.coolTemp
            var effectiveAcTemp = config.effectiveAcSetpointC(bedTargetTemp)
            var phaseTotalSeconds = when {
                currentStage?.fanOnlyStage == true ->
                    totalSecondsLeft ?: (currentStage.fanMinutes * secondsPerMinute)
                currentStage != null ->
                    currentStage.coolMinutes * secondsPerMinute
                else ->
                    config.coolDurationMinutes * secondsPerMinute
            }
            var phaseSecondsLeft = phaseTotalSeconds

            // Dispara fase inicial imediatamente
            sendPhaseCommand(currentPhase, config, effectiveAcTemp)
            var lastTxAt = clockMs()

            publishStatus(
                CycleStatus(
                    phase = currentPhase,
                    isPaused = false,
                    secondsRemainingInPhase = phaseSecondsLeft,
                    phaseTotalSeconds = phaseTotalSeconds,
                    totalSecondsRemaining = totalSecondsLeft,
                    activeConfig = config,
                    lastTransmissionAtMs = lastTxAt,
                    bedTargetTemperatureC = bedTargetTemp,
                    activeTemperatureC = effectiveAcTemp,
                    stageIndex = currentStage?.index ?: 0,
                    stageCount = currentStage?.totalStages ?: 0,
                    stageLabel = currentStage?.label.orEmpty()
                )
            )

            while (isActive) {
                delay(tickDelayMs)

                if (paused) {
                    continue
                }

                elapsedSeconds++
                phaseSecondsLeft--
                if (totalSecondsLeft != null) {
                    totalSecondsLeft--
                    if (totalSecondsLeft <= 0L) {
                        sendOffCommand(config, effectiveAcTemp)
                        publishStatus(CycleStatus(phase = CyclePhase.IDLE))
                        onCycleFinished?.invoke()
                        break
                    }
                }

                if (isAuto) {
                    val elapsedMinutes = elapsedSeconds / secondsPerMinute
                    val preWakeThresholdSec = AutoSleepStrategy.PRE_WAKE_WINDOW_MINUTES * secondsPerMinute
                    val enteredPreWake = totalSecondsLeft != null &&
                        config.totalDurationMinutes != null &&
                        config.totalDurationMinutes >= AutoSleepStrategy.MIN_TOTAL_FOR_PRE_WAKE_MINUTES &&
                        totalSecondsLeft <= preWakeThresholdSec &&
                        currentStage?.fanOnlyStage != true

                    if (enteredPreWake) {
                        val preWakeStage = AutoSleepStrategy.resolveStage(
                            elapsedMinutes = elapsedMinutes,
                            totalDurationMinutes = config.totalDurationMinutes,
                            profile = config.autoProfile
                        )
                        currentStage = preWakeStage
                        bedTargetTemp = preWakeStage.temperatureC
                        effectiveAcTemp = config.effectiveAcSetpointC(bedTargetTemp)
                        currentPhase = CyclePhase.FAN_ONLY
                        phaseTotalSeconds = totalSecondsLeft ?: (preWakeStage.fanMinutes * secondsPerMinute)
                        phaseSecondsLeft = phaseTotalSeconds
                        sendPhaseCommand(CyclePhase.FAN_ONLY, config, effectiveAcTemp)
                        lastTxAt = clockMs()
                    } else if (phaseSecondsLeft <= 0L) {
                        val nextStage = AutoSleepStrategy.resolveStage(
                            elapsedMinutes = elapsedMinutes,
                            totalDurationMinutes = config.totalDurationMinutes,
                            profile = config.autoProfile
                        )
                        currentStage = nextStage
                        bedTargetTemp = nextStage.temperatureC
                        effectiveAcTemp = config.effectiveAcSetpointC(bedTargetTemp)

                        val tooCloseToPreWakeForNewCool = currentPhase == CyclePhase.FAN_ONLY &&
                            totalSecondsLeft != null &&
                            config.totalDurationMinutes != null &&
                            config.totalDurationMinutes >= AutoSleepStrategy.MIN_TOTAL_FOR_PRE_WAKE_MINUTES &&
                            (totalSecondsLeft - preWakeThresholdSec) < (nextStage.coolMinutes * secondsPerMinute)

                        if (nextStage.fanOnlyStage || tooCloseToPreWakeForNewCool) {
                            val preWakeStage = if (nextStage.fanOnlyStage) {
                                nextStage
                            } else {
                                AutoSleepStrategy.buildStages(config.autoProfile, hasTotalDuration = true).last()
                            }
                            currentStage = preWakeStage
                            bedTargetTemp = preWakeStage.temperatureC
                            effectiveAcTemp = config.effectiveAcSetpointC(bedTargetTemp)
                            currentPhase = CyclePhase.FAN_ONLY
                            phaseTotalSeconds = totalSecondsLeft ?: (preWakeStage.fanMinutes * secondsPerMinute)
                        } else if (currentPhase == CyclePhase.COOLING) {
                            currentPhase = CyclePhase.FAN_ONLY
                            phaseTotalSeconds = nextStage.fanMinutes * secondsPerMinute
                        } else {
                            currentPhase = CyclePhase.COOLING
                            phaseTotalSeconds = nextStage.coolMinutes * secondsPerMinute
                        }
                        phaseSecondsLeft = phaseTotalSeconds
                        sendPhaseCommand(currentPhase, config, effectiveAcTemp)
                        lastTxAt = clockMs()
                    }
                } else if (phaseSecondsLeft <= 0L) {
                    if (currentPhase == CyclePhase.COOLING) {
                        currentPhase = CyclePhase.FAN_ONLY
                        phaseTotalSeconds = config.fanDurationMinutes * secondsPerMinute
                    } else {
                        currentPhase = CyclePhase.COOLING
                        phaseTotalSeconds = config.coolDurationMinutes * secondsPerMinute
                    }
                    phaseSecondsLeft = phaseTotalSeconds
                    sendPhaseCommand(currentPhase, config, effectiveAcTemp)
                    lastTxAt = clockMs()
                }

                publishStatus(
                    CycleStatus(
                        phase = currentPhase,
                        isPaused = paused,
                        secondsRemainingInPhase = phaseSecondsLeft,
                        phaseTotalSeconds = phaseTotalSeconds,
                        totalSecondsRemaining = totalSecondsLeft,
                        activeConfig = config,
                        lastTransmissionAtMs = lastTxAt,
                        bedTargetTemperatureC = bedTargetTemp,
                        activeTemperatureC = effectiveAcTemp,
                        stageIndex = currentStage?.index ?: 0,
                        stageCount = currentStage?.totalStages ?: 0,
                        stageLabel = currentStage?.label.orEmpty()
                    )
                )
            }
        }
    }

    fun pauseCycle() {
        val current = _status.value
        if (!current.isRunning || paused) return
        paused = true
        publishStatus(current.copy(isPaused = true))
    }

    fun resumeCycle() {
        val current = _status.value
        if (!current.isRunning || !paused) return
        paused = false
        publishStatus(current.copy(isPaused = false))
    }

    fun togglePauseResume() {
        if (paused) resumeCycle() else pauseCycle()
    }

    fun stopCycle(turnOffAc: Boolean = false) {
        val lastStatus = _status.value
        val lastConfig = lastStatus.activeConfig ?: CycleConfig()
        cycleJob?.cancel()
        cycleJob = null
        paused = false
        publishStatus(CycleStatus(phase = CyclePhase.IDLE))

        if (turnOffAc) {
            scope.launch(dispatcher) {
                sendOffCommand(lastConfig, lastStatus.activeTemperatureC)
            }
        }
    }

    suspend fun stopCycleAndAwaitOff(turnOffAc: Boolean) {
        val lastStatus = _status.value
        val lastConfig = lastStatus.activeConfig ?: CycleConfig()
        cycleJob?.cancel()
        cycleJob = null
        paused = false
        publishStatus(CycleStatus(phase = CyclePhase.IDLE))

        if (turnOffAc) {
            withContext(dispatcher) {
                sendOffCommand(lastConfig, lastStatus.activeTemperatureC)
            }
        }
    }

    private suspend fun sendPhaseCommand(
        phase: CyclePhase,
        config: CycleConfig,
        effectiveAcTempC: Int
    ) {
        val isAuto = config.operationMode == CycleOperationMode.AUTO_ECO_SLEEP
        val lightOn = !config.dimAcLedAtNight

        val state = when (phase) {
            CyclePhase.COOLING -> AcState(
                power = true,
                temperatureC = effectiveAcTempC,
                mode = AcMode.COOL,
                fanSpeed = if (isAuto) FanSpeed.LOW else config.coolFanSpeed,
                light = lightOn,
                profile = GreeProfile.YAN1F1
            )
            CyclePhase.FAN_ONLY -> AcState(
                power = true,
                temperatureC = effectiveAcTempC,
                mode = AcMode.FAN,
                fanSpeed = if (isAuto) FanSpeed.LOW else config.fanOnlySpeed,
                light = lightOn,
                profile = GreeProfile.YAN1F1
            )
            CyclePhase.IDLE -> return
        }
        commandSender.send(state)
    }

    private suspend fun sendOffCommand(config: CycleConfig, temperatureC: Int) {
        val offState = AcState(
            power = false,
            temperatureC = temperatureC.coerceIn(AcState.MIN_TEMP_C, AcState.MAX_TEMP_C),
            mode = AcMode.COOL,
            fanSpeed = FanSpeed.LOW,
            light = false,
            xFan = config.operationMode == CycleOperationMode.AUTO_ECO_SLEEP,
            profile = GreeProfile.YAN1F1
        )
        commandSender.send(offState)
    }

    private fun publishStatus(newStatus: CycleStatus) {
        _status.value = newStatus
        onStatusChanged?.invoke(newStatus)
    }
}
