package com.greeac.remote.cycle

import com.greeac.remote.domain.model.AcState
import com.greeac.remote.domain.model.FanSpeed
import com.greeac.remote.ir.GreeProtocolEncoder
import com.greeac.remote.ir.IrTransmissionResult
import com.greeac.remote.ir.IrTransmitter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class CycleOperationMode(val label: String) {
    AUTO_ECO_SLEEP("Automático"),
    MANUAL("Manual");

    companion object {
        fun fromNameOrDefault(name: String?): CycleOperationMode {
            return entries.firstOrNull { it.name == name } ?: AUTO_ECO_SLEEP
        }
    }
}

enum class AutoComfortProfile(
    val label: String,
    val badge: String,
    val baseTempC: Int,
    val estimatedSavingsPercent: Int,
    val estimatedStartsIn8h: Int,
    val description: String
) {
    CONFORTO_23(
        label = "Conforto 23°C",
        badge = "~72% eco",
        baseTempC = 23,
        estimatedSavingsPercent = 72,
        estimatedStartsIn8h = 5,
        description = "Cama 23°C → 24°C → 25°C • ~5 partidas/8h"
    ),
    FRIENTO_24(
        label = "Friento 24°C",
        badge = "~76% eco",
        baseTempC = 24,
        estimatedSavingsPercent = 76,
        estimatedStartsIn8h = 5,
        description = "Cama 24°C → 25°C → 26°C • Recomendado"
    ),
    ULTRA_ECO_25(
        label = "Ultra Eco 25°C",
        badge = "~80% eco",
        baseTempC = 25,
        estimatedSavingsPercent = 80,
        estimatedStartsIn8h = 5,
        description = "Cama 25°C → 26°C → 26°C • Consumo mínimo"
    );

    companion object {
        fun fromNameOrDefault(name: String?): AutoComfortProfile {
            return entries.firstOrNull { it.name == name } ?: FRIENTO_24
        }
    }
}

data class AutoSleepStage(
    val index: Int,
    val totalStages: Int,
    val label: String,
    val windowLabel: String,
    val temperatureC: Int,
    val coolMinutes: Int,
    val fanMinutes: Int,
    val fanOnlyStage: Boolean
) {
    init {
        require(temperatureC >= AutoSleepStrategy.MIN_AUTO_TEMP_C) {
            "Temperatura do modo automático deve ser >= ${AutoSleepStrategy.MIN_AUTO_TEMP_C}°C para conforto térmico."
        }
        require(fanMinutes >= CycleConfig.MIN_PHASE_MINUTES) {
            "Fase Ventilação deve ter no mínimo ${CycleConfig.MIN_PHASE_MINUTES} minutos."
        }
        if (!fanOnlyStage) {
            require(coolMinutes >= CycleConfig.MIN_PHASE_MINUTES) {
                "Fase Frio deve ter no mínimo ${CycleConfig.MIN_PHASE_MINUTES} minutos para proteção do compressor."
            }
        }
    }
}

object AutoSleepStrategy {
    const val MIN_AUTO_TEMP_C = 22
    const val MAX_AUTO_TEMP_C = 26
    const val STAGE_1_END_MINUTES = 75L       // 0h -> 1h15 (30m Frio + 45m Vento = 1 partida)
    const val STAGE_2_END_MINUTES = 255L      // 1h15 -> 4h15 (20m Frio + 50m Vento)
    const val PRE_WAKE_WINDOW_MINUTES = 45L   // Últimos 45 min somente ventilação
    const val MIN_TOTAL_FOR_PRE_WAKE_MINUTES = 120
    const val ESTIMATED_STARTS_IN_8H = 5

    fun buildStages(
        profile: AutoComfortProfile,
        hasTotalDuration: Boolean
    ): List<AutoSleepStage> {
        val totalStages = if (hasTotalDuration) 4 else 3
        val temp1 = profile.baseTempC.coerceIn(MIN_AUTO_TEMP_C, MAX_AUTO_TEMP_C)
        val temp2 = (profile.baseTempC + 1).coerceIn(MIN_AUTO_TEMP_C, MAX_AUTO_TEMP_C)
        val temp3 = (profile.baseTempC + 2).coerceIn(MIN_AUTO_TEMP_C, MAX_AUTO_TEMP_C)

        val stages = mutableListOf(
            AutoSleepStage(
                index = 1,
                totalStages = totalStages,
                label = "Carga Térmica",
                windowLabel = "0h → 1h15",
                temperatureC = temp1,
                coolMinutes = 30,
                fanMinutes = 45,
                fanOnlyStage = false
            ),
            AutoSleepStage(
                index = 2,
                totalStages = totalStages,
                label = "Manutenção Longa",
                windowLabel = "1h15 → 4h15",
                temperatureC = temp2,
                coolMinutes = 20,
                fanMinutes = 50,
                fanOnlyStage = false
            ),
            AutoSleepStage(
                index = 3,
                totalStages = totalStages,
                label = "Madrugada Ultra-Longa",
                windowLabel = "4h15+",
                temperatureC = temp3,
                coolMinutes = 15,
                fanMinutes = 55,
                fanOnlyStage = false
            )
        )

        if (hasTotalDuration) {
            stages.add(
                AutoSleepStage(
                    index = 4,
                    totalStages = 4,
                    label = "Pré-Despertar",
                    windowLabel = "Últimos 45 min",
                    temperatureC = temp3,
                    coolMinutes = 0,
                    fanMinutes = 45,
                    fanOnlyStage = true
                )
            )
        }

        return stages
    }

    fun resolveStage(
        elapsedMinutes: Long,
        totalDurationMinutes: Int?,
        profile: AutoComfortProfile
    ): AutoSleepStage {
        val hasPreWake = totalDurationMinutes != null && totalDurationMinutes >= MIN_TOTAL_FOR_PRE_WAKE_MINUTES
        val stages = buildStages(profile, hasTotalDuration = hasPreWake)

        if (hasPreWake) {
            val remainingMinutes = totalDurationMinutes!! - elapsedMinutes
            if (remainingMinutes <= PRE_WAKE_WINDOW_MINUTES) {
                return stages.last()
            }
        }

        return when {
            elapsedMinutes < STAGE_1_END_MINUTES -> stages[0]
            elapsedMinutes < STAGE_2_END_MINUTES -> stages[1]
            else -> stages[2]
        }
    }
}

data class CycleConfig(
    val operationMode: CycleOperationMode = CycleOperationMode.AUTO_ECO_SLEEP,
    val autoProfile: AutoComfortProfile = AutoComfortProfile.FRIENTO_24,
    val dimAcLedAtNight: Boolean = true,
    val ceilingToBedOffsetC: Int = DEFAULT_CEILING_OFFSET_C,
    val coolDurationMinutes: Int = 30,
    val fanDurationMinutes: Int = 45,
    val coolTemp: Int = 24,
    val coolFanSpeed: FanSpeed = FanSpeed.LOW,
    val fanOnlySpeed: FanSpeed = FanSpeed.LOW,
    val totalDurationMinutes: Int? = 480
) {
    init {
        require(coolDurationMinutes >= MIN_PHASE_MINUTES) {
            "Mínimo de $MIN_PHASE_MINUTES minutos na fase Frio para proteção do compressor."
        }
        require(fanDurationMinutes >= MIN_PHASE_MINUTES) {
            "Mínimo de $MIN_PHASE_MINUTES minutos na fase Ventilação para proteção do compressor."
        }
        require(coolTemp in AcState.MIN_TEMP_C..AcState.MAX_TEMP_C) {
            "Temperatura deve estar entre ${AcState.MIN_TEMP_C}°C e ${AcState.MAX_TEMP_C}°C."
        }
        require(ceilingToBedOffsetC in MIN_CEILING_OFFSET_C..MAX_CEILING_OFFSET_C) {
            "Compensação teto→cama deve estar entre $MIN_CEILING_OFFSET_C e $MAX_CEILING_OFFSET_C°C."
        }
        if (totalDurationMinutes != null) {
            require(totalDurationMinutes >= MIN_PHASE_MINUTES) {
                "Duração total deve ser de pelo menos $MIN_PHASE_MINUTES minutos."
            }
        }
    }

    fun effectiveAcSetpointC(bedTargetTempC: Int): Int {
        return (bedTargetTempC + ceilingToBedOffsetC).coerceIn(AcState.MIN_TEMP_C, AcState.MAX_TEMP_C)
    }

    companion object {
        const val MIN_PHASE_MINUTES = 5
        const val MAX_PHASE_MINUTES = 120
        const val MIN_CEILING_OFFSET_C = 0
        const val MAX_CEILING_OFFSET_C = 3
        const val DEFAULT_CEILING_OFFSET_C = 2
    }
}

data class CustomCyclePreset(
    val id: String,
    val name: String,
    val config: CycleConfig
) {
    fun summaryLabel(): String {
        val offsetTag = if (config.ceilingToBedOffsetC > 0) " (+${config.ceilingToBedOffsetC}°C teto)" else ""
        val totalTag = config.totalDurationMinutes?.let { " • ${it / 60}h" } ?: " • Contínuo"
        return if (config.operationMode == CycleOperationMode.AUTO_ECO_SLEEP) {
            "${config.autoProfile.label}$offsetTag$totalTag"
        } else {
            "${config.coolDurationMinutes}m/${config.fanDurationMinutes}m • ${config.coolTemp}°C$offsetTag$totalTag"
        }
    }
}

enum class CyclePhase {
    IDLE,
    COOLING,
    FAN_ONLY
}

data class CycleStatus(
    val phase: CyclePhase = CyclePhase.IDLE,
    val isPaused: Boolean = false,
    val secondsRemainingInPhase: Long = 0L,
    val phaseTotalSeconds: Long = 0L,
    val totalSecondsRemaining: Long? = null,
    val activeConfig: CycleConfig? = null,
    val lastTransmissionAtMs: Long = 0L,
    val bedTargetTemperatureC: Int = 24,
    val activeTemperatureC: Int = 26,
    val stageIndex: Int = 0,
    val stageCount: Int = 0,
    val stageLabel: String = ""
) {
    val isRunning: Boolean
        get() = phase != CyclePhase.IDLE

    val phaseProgress: Float
        get() {
            if (phaseTotalSeconds <= 0L) return 0f
            val elapsed = (phaseTotalSeconds - secondsRemainingInPhase).coerceIn(0L, phaseTotalSeconds)
            return elapsed.toFloat() / phaseTotalSeconds.toFloat()
        }
}

enum class CyclePreset(
    val label: String,
    val subtitle: String,
    val config: CycleConfig
) {
    HOT_NIGHT(
        label = "Noite Quente",
        subtitle = "35m Frio / 25m Vent. • 22°C",
        config = CycleConfig(
            operationMode = CycleOperationMode.MANUAL,
            coolDurationMinutes = 35,
            fanDurationMinutes = 25,
            coolTemp = 22,
            coolFanSpeed = FanSpeed.MEDIUM,
            fanOnlySpeed = FanSpeed.LOW,
            totalDurationMinutes = 480
        )
    ),
    BALANCED(
        label = "Equilibrado",
        subtitle = "30m Frio / 45m Vent. • 23°C",
        config = CycleConfig(
            operationMode = CycleOperationMode.MANUAL,
            coolDurationMinutes = 30,
            fanDurationMinutes = 45,
            coolTemp = 23,
            coolFanSpeed = FanSpeed.LOW,
            fanOnlySpeed = FanSpeed.LOW,
            totalDurationMinutes = 480
        )
    ),
    MILD_NIGHT(
        label = "Noite Amena",
        subtitle = "20m Frio / 50m Vent. • 24°C",
        config = CycleConfig(
            operationMode = CycleOperationMode.MANUAL,
            coolDurationMinutes = 20,
            fanDurationMinutes = 50,
            coolTemp = 24,
            coolFanSpeed = FanSpeed.LOW,
            fanOnlySpeed = FanSpeed.LOW,
            totalDurationMinutes = 480
        )
    ),
    MAX_ECO(
        label = "Máxima Economia",
        subtitle = "15m Frio / 55m Vent. • 25°C",
        config = CycleConfig(
            operationMode = CycleOperationMode.MANUAL,
            coolDurationMinutes = 15,
            fanDurationMinutes = 55,
            coolTemp = 25,
            coolFanSpeed = FanSpeed.LOW,
            fanOnlySpeed = FanSpeed.LOW,
            totalDurationMinutes = 480
        )
    )
}

interface GreeCycleCommandSender {
    suspend fun send(state: AcState): Boolean
}

class GreeCycleCommandSenderImpl(
    private val transmitter: IrTransmitter,
    private val repeatDelayMs: Long = DOUBLE_SEND_DELAY_MS
) : GreeCycleCommandSender {

    private val mutex = Mutex()

    override suspend fun send(state: AcState): Boolean = mutex.withLock {
        val signal = withContext(Dispatchers.Default) {
            GreeProtocolEncoder.encode(state)
        }

        val firstAttempt = withContext(Dispatchers.Default) {
            transmitter.transmit(signal)
        }
        delay(repeatDelayMs)
        val secondAttempt = withContext(Dispatchers.Default) {
            transmitter.transmit(signal)
        }

        firstAttempt is IrTransmissionResult.Success || secondAttempt is IrTransmissionResult.Success
    }

    companion object {
        const val DOUBLE_SEND_DELAY_MS = 300L
    }
}
