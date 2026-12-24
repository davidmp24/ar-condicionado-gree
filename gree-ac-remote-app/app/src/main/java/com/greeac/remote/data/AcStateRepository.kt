package com.greeac.remote.data

import android.content.Context
import android.content.SharedPreferences
import com.greeac.remote.domain.model.AcMode
import com.greeac.remote.domain.model.AcState
import com.greeac.remote.domain.model.FanSpeed
import com.greeac.remote.domain.model.GreeProfile

interface AcStateRepository {
    fun loadState(): AcState
    fun saveState(state: AcState)
}

class SharedPreferencesAcStateRepository(context: Context) : AcStateRepository {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadState(): AcState {
        return AcState(
            power = prefs.getBoolean(KEY_POWER, false),
            temperatureC = prefs.getInt(KEY_TEMPERATURE, 24).coerceIn(AcState.MIN_TEMP_C, AcState.MAX_TEMP_C),
            mode = AcMode.fromNameOrDefault(prefs.getString(KEY_MODE, AcMode.COOL.name)),
            fanSpeed = FanSpeed.fromNameOrDefault(prefs.getString(KEY_FAN_SPEED, FanSpeed.AUTO.name)),
            swingVertical = prefs.getBoolean(KEY_SWING_VERTICAL, false),
            sleep = prefs.getBoolean(KEY_SLEEP, false),
            light = prefs.getBoolean(KEY_LIGHT, true),
            xFan = prefs.getBoolean(KEY_X_FAN, false),
            econo = prefs.getBoolean(KEY_ECONO, false),
            profile = GreeProfile.YAN1F1,
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true)
        )
    }

    override fun saveState(state: AcState) {
        prefs.edit()
            .putBoolean(KEY_POWER, state.power)
            .putInt(KEY_TEMPERATURE, state.clampedTemperatureC)
            .putString(KEY_MODE, state.mode.name)
            .putString(KEY_FAN_SPEED, state.fanSpeed.name)
            .putBoolean(KEY_SWING_VERTICAL, state.swingVertical)
            .putBoolean(KEY_SLEEP, state.sleep)
            .putBoolean(KEY_LIGHT, state.light)
            .putBoolean(KEY_X_FAN, state.xFan)
            .putBoolean(KEY_ECONO, state.econo)
            .putString(KEY_PROFILE, state.profile.name)
            .putBoolean(KEY_HAPTICS, state.hapticsEnabled)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "gree_ac_remote_state"
        private const val KEY_POWER = "power"
        private const val KEY_TEMPERATURE = "temperature_c"
        private const val KEY_MODE = "mode"
        private const val KEY_FAN_SPEED = "fan_speed"
        private const val KEY_SWING_VERTICAL = "swing_vertical"
        private const val KEY_SLEEP = "sleep"
        private const val KEY_LIGHT = "light"
        private const val KEY_X_FAN = "x_fan"
        private const val KEY_ECONO = "econo"
        private const val KEY_PROFILE = "profile"
        private const val KEY_HAPTICS = "haptics_enabled"
    }
}
