package com.greeac.remote.sensor

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.util.Log

data class DeviceThermalDiagnostics(
    val hasDedicatedAmbientSensor: Boolean = false,
    val ambientTempC: Float? = null,
    val batteryTempC: Float? = null,
    val isCharging: Boolean = false
)

interface AmbientTemperatureProvider {
    fun readDiagnostics(): DeviceThermalDiagnostics
}

class AndroidAmbientTemperatureProvider(context: Context) : AmbientTemperatureProvider {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    @Volatile
    private var lastAmbientReadingC: Float? = null

    init {
        registerOneShotAmbientReaderIfAvailable()
    }

    override fun readDiagnostics(): DeviceThermalDiagnostics {
        val ambientSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE)
        val hasAmbient = ambientSensor != null

        var batteryTempC: Float? = null
        var isCharging = false

        try {
            val batteryIntent = appContext.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            if (batteryIntent != null) {
                val tenthsC = batteryIntent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
                if (tenthsC != Int.MIN_VALUE) {
                    batteryTempC = tenthsC / 10f
                }
                val plugged = batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                isCharging = plugged != 0
            }
        } catch (exception: RuntimeException) {
            Log.w(TAG, "Unable to read battery temperature telemetry", exception)
        }

        return DeviceThermalDiagnostics(
            hasDedicatedAmbientSensor = hasAmbient,
            ambientTempC = if (hasAmbient) lastAmbientReadingC else null,
            batteryTempC = batteryTempC,
            isCharging = isCharging
        )
    }

    private fun registerOneShotAmbientReaderIfAvailable() {
        val manager = sensorManager ?: return
        val sensor = manager.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE) ?: return

        try {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.values.isNotEmpty()) {
                        lastAmbientReadingC = event.values[0]
                    }
                    manager.unregisterListener(this)
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        } catch (exception: RuntimeException) {
            Log.w(TAG, "Unable to register ambient temperature sensor listener", exception)
        }
    }

    companion object {
        private const val TAG = "AmbientTempProvider"
    }
}
