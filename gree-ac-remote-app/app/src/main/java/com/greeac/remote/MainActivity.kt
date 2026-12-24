package com.greeac.remote

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.greeac.remote.cycle.CycleConfig
import com.greeac.remote.cycle.SharedPreferencesCycleConfigRepository
import com.greeac.remote.cycle.SmartCycleForegroundService
import com.greeac.remote.data.SharedPreferencesAcStateRepository
import com.greeac.remote.ir.AndroidIrTransmitter
import com.greeac.remote.sensor.AndroidAmbientTemperatureProvider
import com.greeac.remote.ui.AcRemoteScreen
import com.greeac.remote.ui.AcRemoteViewModel
import com.greeac.remote.ui.theme.FluentAcTheme

class MainActivity : ComponentActivity() {

    private var pendingCycleStartConfig: CycleConfig? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            val configToStart = pendingCycleStartConfig
            pendingCycleStartConfig = null
            if (configToStart != null) {
                launchSmartCycleService(configToStart)
            }
        }

    private val viewModel: AcRemoteViewModel by viewModels {
        AcRemoteViewModel.factory(
            repository = SharedPreferencesAcStateRepository(applicationContext),
            cycleConfigRepository = SharedPreferencesCycleConfigRepository(applicationContext),
            transmitter = AndroidIrTransmitter(applicationContext),
            ambientTemperatureProvider = AndroidAmbientTemperatureProvider(applicationContext)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            FluentAcTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                AcRemoteScreen(
                    uiState = uiState,
                    onHapticTick = ::triggerHapticTick,
                    onSelectTab = viewModel::selectTab,
                    onTogglePower = viewModel::togglePower,
                    onIncrementTemp = viewModel::incrementTemp,
                    onDecrementTemp = viewModel::decrementTemp,
                    onSelectMode = viewModel::selectMode,
                    onSelectFanSpeed = viewModel::selectFanSpeed,
                    onToggleSwing = viewModel::toggleSwing,
                    onToggleSleep = viewModel::toggleSleep,
                    onToggleLight = viewModel::toggleLight,
                    onToggleXFan = viewModel::toggleXFan,
                    onToggleEcono = viewModel::toggleEcono,
                    onToggleHaptics = viewModel::toggleHaptics,
                    onUpdateProntoHex = viewModel::updateProntoHexInput,
                    onTransmitProntoHex = { viewModel.transmitProntoHex() },
                    onApplyCyclePreset = viewModel::applyPreset,
                    onApplyCustomPreset = viewModel::applyCustomPreset,
                    onDeleteCustomPreset = viewModel::deleteCustomPreset,
                    onOpenCreatePresetDialog = viewModel::openCreatePresetDialog,
                    onDismissCreatePresetDialog = viewModel::dismissCreatePresetDialog,
                    onSaveCustomPreset = viewModel::saveCurrentAsCustomPreset,
                    onUpdateCycleConfig = viewModel::updateCycleConfig,
                    onRequestStartSmartCycle = viewModel::requestStartSmartCycle,
                    onConfirmStartSmartCycle = {
                        val config = viewModel.uiState.value.cycleConfig
                        startSmartCycleWithPermissionCheck(config)
                    },
                    onDismissLineOfSightDialog = viewModel::dismissLineOfSightDialog,
                    onTogglePauseSmartCycle = ::togglePauseSmartCycleService,
                    onStopSmartCycle = ::stopSmartCycleService,
                    onOpenAimGuide = viewModel::openAimGuide,
                    onDismissAimGuide = viewModel::dismissAimGuide,
                    onDismissNoIrDialog = viewModel::dismissNoIrDialog
                )
            }
        }
    }

    private fun startSmartCycleWithPermissionCheck(config: CycleConfig) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingCycleStartConfig = config
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        launchSmartCycleService(config)
    }

    private fun launchSmartCycleService(config: CycleConfig) {
        try {
            val intent = SmartCycleForegroundService.createStartIntent(this, config)
            ContextCompat.startForegroundService(this, intent)
            viewModel.onSmartCycleConfirmedStarted()
        } catch (exception: RuntimeException) {
            Log.e(TAG, "Failed to start SmartCycleForegroundService", exception)
            viewModel.dismissLineOfSightDialog()
        }
    }

    private fun togglePauseSmartCycleService() {
        try {
            startService(SmartCycleForegroundService.createPauseResumeIntent(this))
        } catch (exception: RuntimeException) {
            Log.w(TAG, "Failed to toggle pause on SmartCycleForegroundService", exception)
        }
    }

    private fun stopSmartCycleService(turnOffAc: Boolean) {
        try {
            startService(SmartCycleForegroundService.createStopIntent(this, turnOffAc))
            viewModel.onSmartCycleStopped(turnOffAc)
        } catch (exception: RuntimeException) {
            Log.w(TAG, "Failed to stop SmartCycleForegroundService", exception)
        }
    }

    private fun triggerHapticTick() {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        if (vibrator == null || !vibrator.hasVibrator()) return

        try {
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            } else {
                VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            vibrator.vibrate(effect)
        } catch (exception: SecurityException) {
            Log.w(TAG, "Haptic feedback blocked by system policy", exception)
        } catch (exception: RuntimeException) {
            Log.w(TAG, "Haptic feedback unavailable on this device", exception)
        }
    }

    companion object {
        private const val TAG = "GreeAcRemote"
    }
}
