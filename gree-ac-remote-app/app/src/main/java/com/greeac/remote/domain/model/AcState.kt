package com.greeac.remote.domain.model

enum class AcMode(val protocolCode: Int, val label: String) {
    AUTO(0, "Auto"),
    COOL(1, "Frio"),
    DRY(2, "Secar"),
    FAN(3, "Vent."),
    HEAT(4, "Quente");

    companion object {
        fun fromNameOrDefault(name: String?): AcMode {
            return entries.firstOrNull { it.name == name } ?: COOL
        }
    }
}

enum class FanSpeed(val protocolCode: Int, val isTurbo: Boolean, val label: String, val levelBars: Int) {
    AUTO(0, false, "Auto", 0),
    LOW(1, false, "Baixa", 1),
    MEDIUM(2, false, "Média", 2),
    HIGH(3, false, "Alta", 3),
    TURBO(3, true, "Turbo", 4);

    fun next(): FanSpeed {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }

    companion object {
        fun fromNameOrDefault(name: String?): FanSpeed {
            return entries.firstOrNull { it.name == name } ?: AUTO
        }
    }
}

data class AcState(
    val power: Boolean = false,
    val temperatureC: Int = 24,
    val mode: AcMode = AcMode.COOL,
    val fanSpeed: FanSpeed = FanSpeed.AUTO,
    val swingVertical: Boolean = false,
    val sleep: Boolean = false,
    val light: Boolean = true,
    val xFan: Boolean = false,
    val econo: Boolean = false,
    val profile: GreeProfile = GreeProfile.YAN1F1,
    val hapticsEnabled: Boolean = true
) {
    val clampedTemperatureC: Int
        get() = temperatureC.coerceIn(MIN_TEMP_C, MAX_TEMP_C)

    companion object {
        const val MIN_TEMP_C = 16
        const val MAX_TEMP_C = 30
    }
}
