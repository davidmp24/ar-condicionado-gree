package com.greeac.remote.cycle

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.greeac.remote.domain.model.AcState
import com.greeac.remote.domain.model.FanSpeed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object SmartCycleStateHolder {
    private val _status = MutableStateFlow(CycleStatus())
    val status: StateFlow<CycleStatus> = _status.asStateFlow()

    fun update(newStatus: CycleStatus) {
        _status.value = newStatus
    }

    fun reset() {
        _status.value = CycleStatus()
    }
}

interface CycleConfigRepository {
    fun loadConfig(): CycleConfig
    fun saveConfig(config: CycleConfig)
    fun hasSeenLineOfSightWarning(): Boolean
    fun markLineOfSightWarningSeen()
    fun loadCustomPresets(): List<CustomCyclePreset>
    fun saveCustomPreset(preset: CustomCyclePreset): List<CustomCyclePreset>
    fun deleteCustomPreset(id: String): List<CustomCyclePreset>
}

class SharedPreferencesCycleConfigRepository(context: Context) : CycleConfigRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadConfig(): CycleConfig {
        val operationMode = CycleOperationMode.fromNameOrDefault(
            prefs.getString(KEY_OPERATION_MODE, CycleOperationMode.AUTO_ECO_SLEEP.name)
        )
        val autoProfile = AutoComfortProfile.fromNameOrDefault(
            prefs.getString(KEY_AUTO_PROFILE, AutoComfortProfile.FRIENTO_24.name)
        )
        val dimLed = prefs.getBoolean(KEY_DIM_LED_NIGHT, true)
        val ceilingOffset = prefs.getInt(KEY_CEILING_OFFSET, CycleConfig.DEFAULT_CEILING_OFFSET_C)
            .coerceIn(CycleConfig.MIN_CEILING_OFFSET_C, CycleConfig.MAX_CEILING_OFFSET_C)
        val coolMin = prefs.getInt(KEY_COOL_MINUTES, 30).coerceIn(
            CycleConfig.MIN_PHASE_MINUTES,
            CycleConfig.MAX_PHASE_MINUTES
        )
        val fanMin = prefs.getInt(KEY_FAN_MINUTES, 45).coerceIn(
            CycleConfig.MIN_PHASE_MINUTES,
            CycleConfig.MAX_PHASE_MINUTES
        )
        val coolTemp = prefs.getInt(KEY_COOL_TEMP, 24).coerceIn(
            AcState.MIN_TEMP_C,
            AcState.MAX_TEMP_C
        )
        val coolFan = FanSpeed.fromNameOrDefault(prefs.getString(KEY_COOL_FAN_SPEED, FanSpeed.LOW.name))
        val fanOnly = FanSpeed.fromNameOrDefault(prefs.getString(KEY_FAN_ONLY_SPEED, FanSpeed.LOW.name))
        val totalRaw = prefs.getInt(KEY_TOTAL_MINUTES, 480)
        val totalMin = if (totalRaw <= 0) null else totalRaw.coerceAtLeast(CycleConfig.MIN_PHASE_MINUTES)

        return CycleConfig(
            operationMode = operationMode,
            autoProfile = autoProfile,
            dimAcLedAtNight = dimLed,
            ceilingToBedOffsetC = ceilingOffset,
            coolDurationMinutes = coolMin,
            fanDurationMinutes = fanMin,
            coolTemp = coolTemp,
            coolFanSpeed = coolFan,
            fanOnlySpeed = fanOnly,
            totalDurationMinutes = totalMin
        )
    }

    override fun saveConfig(config: CycleConfig) {
        prefs.edit()
            .putString(KEY_OPERATION_MODE, config.operationMode.name)
            .putString(KEY_AUTO_PROFILE, config.autoProfile.name)
            .putBoolean(KEY_DIM_LED_NIGHT, config.dimAcLedAtNight)
            .putInt(KEY_CEILING_OFFSET, config.ceilingToBedOffsetC)
            .putInt(KEY_COOL_MINUTES, config.coolDurationMinutes)
            .putInt(KEY_FAN_MINUTES, config.fanDurationMinutes)
            .putInt(KEY_COOL_TEMP, config.coolTemp)
            .putString(KEY_COOL_FAN_SPEED, config.coolFanSpeed.name)
            .putString(KEY_FAN_ONLY_SPEED, config.fanOnlySpeed.name)
            .putInt(KEY_TOTAL_MINUTES, config.totalDurationMinutes ?: 0)
            .apply()
    }

    override fun hasSeenLineOfSightWarning(): Boolean {
        return prefs.getBoolean(KEY_SEEN_LOS_WARNING, false)
    }

    override fun markLineOfSightWarningSeen() {
        prefs.edit().putBoolean(KEY_SEEN_LOS_WARNING, true).apply()
    }

    override fun loadCustomPresets(): List<CustomCyclePreset> {
        val raw = prefs.getString(KEY_CUSTOM_PRESETS_JSON, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val totalRaw = obj.optInt("totalMin", 480)
                    val totalMin = if (totalRaw <= 0) null else totalRaw.coerceAtLeast(CycleConfig.MIN_PHASE_MINUTES)

                    val cfg = CycleConfig(
                        operationMode = CycleOperationMode.fromNameOrDefault(obj.optString("mode")),
                        autoProfile = AutoComfortProfile.fromNameOrDefault(obj.optString("autoProfile")),
                        dimAcLedAtNight = obj.optBoolean("dimLed", true),
                        ceilingToBedOffsetC = obj.optInt("ceilingOffset", CycleConfig.DEFAULT_CEILING_OFFSET_C)
                            .coerceIn(CycleConfig.MIN_CEILING_OFFSET_C, CycleConfig.MAX_CEILING_OFFSET_C),
                        coolDurationMinutes = obj.optInt("coolMin", 30)
                            .coerceIn(CycleConfig.MIN_PHASE_MINUTES, CycleConfig.MAX_PHASE_MINUTES),
                        fanDurationMinutes = obj.optInt("fanMin", 45)
                            .coerceIn(CycleConfig.MIN_PHASE_MINUTES, CycleConfig.MAX_PHASE_MINUTES),
                        coolTemp = obj.optInt("coolTemp", 24)
                            .coerceIn(AcState.MIN_TEMP_C, AcState.MAX_TEMP_C),
                        coolFanSpeed = FanSpeed.fromNameOrDefault(obj.optString("coolFan")),
                        fanOnlySpeed = FanSpeed.fromNameOrDefault(obj.optString("fanOnly")),
                        totalDurationMinutes = totalMin
                    )
                    add(CustomCyclePreset(id = id, name = name, config = cfg))
                }
            }
        } catch (exception: JSONException) {
            Log.w(TAG, "Corrupted custom presets JSON, resetting list", exception)
            emptyList()
        }
    }

    override fun saveCustomPreset(preset: CustomCyclePreset): List<CustomCyclePreset> {
        val current = loadCustomPresets().filterNot { it.id == preset.id }.toMutableList()
        current.add(0, preset)
        val trimmed = current.take(MAX_CUSTOM_PRESETS)
        persistCustomPresets(trimmed)
        return trimmed
    }

    override fun deleteCustomPreset(id: String): List<CustomCyclePreset> {
        val updated = loadCustomPresets().filterNot { it.id == id }
        persistCustomPresets(updated)
        return updated
    }

    private fun persistCustomPresets(presets: List<CustomCyclePreset>) {
        val array = JSONArray()
        presets.forEach { preset ->
            val obj = JSONObject().apply {
                put("id", preset.id)
                put("name", preset.name)
                put("mode", preset.config.operationMode.name)
                put("autoProfile", preset.config.autoProfile.name)
                put("dimLed", preset.config.dimAcLedAtNight)
                put("ceilingOffset", preset.config.ceilingToBedOffsetC)
                put("coolMin", preset.config.coolDurationMinutes)
                put("fanMin", preset.config.fanDurationMinutes)
                put("coolTemp", preset.config.coolTemp)
                put("coolFan", preset.config.coolFanSpeed.name)
                put("fanOnly", preset.config.fanOnlySpeed.name)
                put("totalMin", preset.config.totalDurationMinutes ?: 0)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_CUSTOM_PRESETS_JSON, array.toString()).apply()
    }

    companion object {
        private const val TAG = "CycleConfigRepo"
        private const val PREFS_NAME = "gree_smart_cycle_prefs"
        private const val KEY_OPERATION_MODE = "operation_mode"
        private const val KEY_AUTO_PROFILE = "auto_profile"
        private const val KEY_DIM_LED_NIGHT = "dim_led_night"
        private const val KEY_CEILING_OFFSET = "ceiling_to_bed_offset_c"
        private const val KEY_COOL_MINUTES = "cool_duration_minutes"
        private const val KEY_FAN_MINUTES = "fan_duration_minutes"
        private const val KEY_COOL_TEMP = "cool_temp"
        private const val KEY_COOL_FAN_SPEED = "cool_fan_speed"
        private const val KEY_FAN_ONLY_SPEED = "fan_only_speed"
        private const val KEY_TOTAL_MINUTES = "total_duration_minutes"
        private const val KEY_SEEN_LOS_WARNING = "seen_line_of_sight_warning"
        private const val KEY_CUSTOM_PRESETS_JSON = "custom_cycle_presets_json"
        private const val MAX_CUSTOM_PRESETS = 12
    }
}
