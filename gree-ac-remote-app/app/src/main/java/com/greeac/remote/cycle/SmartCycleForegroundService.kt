package com.greeac.remote.cycle

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.greeac.remote.MainActivity
import com.greeac.remote.R
import com.greeac.remote.domain.model.FanSpeed
import com.greeac.remote.ir.AndroidIrTransmitter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.ceil

class SmartCycleForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var engine: SmartCycleEngine
    private var wakeLock: PowerManager.WakeLock? = null
    private val isStopping = AtomicBoolean(false)

    private var lastNotifiedPhase: CyclePhase = CyclePhase.IDLE
    private var lastNotifiedPaused: Boolean = false
    private var lastNotifiedStage: Int = 0

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val transmitter = AndroidIrTransmitter(applicationContext)
        val sender = GreeCycleCommandSenderImpl(transmitter)
        engine = SmartCycleEngine(
            commandSender = sender,
            scope = serviceScope,
            onStatusChanged = ::handleStatusChanged,
            onCycleFinished = ::handleCycleFinished
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                isStopping.set(false)
                val config = extractConfig(intent)
                acquireWakeLock()

                val isAuto = config.operationMode == CycleOperationMode.AUTO_ECO_SLEEP
                val initialStage = if (isAuto) {
                    AutoSleepStrategy.resolveStage(0L, config.totalDurationMinutes, config.autoProfile)
                } else {
                    null
                }
                val initialPhase = if (initialStage?.fanOnlyStage == true) CyclePhase.FAN_ONLY else CyclePhase.COOLING
                val initialPhaseSec = when {
                    initialStage?.fanOnlyStage == true -> (config.totalDurationMinutes ?: 45) * 60L
                    initialStage != null -> initialStage.coolMinutes * 60L
                    else -> config.coolDurationMinutes * 60L
                }
                val initialBedTemp = initialStage?.temperatureC ?: config.coolTemp
                val initialAcTemp = config.effectiveAcSetpointC(initialBedTemp)

                val initialStatus = CycleStatus(
                    phase = initialPhase,
                    isPaused = false,
                    secondsRemainingInPhase = initialPhaseSec,
                    phaseTotalSeconds = initialPhaseSec,
                    totalSecondsRemaining = config.totalDurationMinutes?.let { it * 60L },
                    activeConfig = config,
                    bedTargetTemperatureC = initialBedTemp,
                    activeTemperatureC = initialAcTemp,
                    stageIndex = initialStage?.index ?: 0,
                    stageCount = initialStage?.totalStages ?: 0,
                    stageLabel = initialStage?.label.orEmpty()
                )
                lastNotifiedPhase = initialStatus.phase
                lastNotifiedPaused = initialStatus.isPaused
                lastNotifiedStage = initialStatus.stageIndex
                startForegroundCompat(buildNotification(initialStatus))
                engine.startCycle(config)
            }

            ACTION_PAUSE_RESUME -> {
                engine.togglePauseResume()
            }

            ACTION_STOP -> {
                stopCycleAndService(turnOffAc = false)
            }

            ACTION_STOP_AND_OFF -> {
                stopCycleAndService(turnOffAc = true)
            }

            else -> {
                if (!SmartCycleStateHolder.status.value.isRunning) {
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        engine.stopCycle(turnOffAc = false)
        SmartCycleStateHolder.reset()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun handleStatusChanged(status: CycleStatus) {
        SmartCycleStateHolder.update(status)
        if (!status.isRunning) return

        val stateChanged = status.phase != lastNotifiedPhase ||
            status.isPaused != lastNotifiedPaused ||
            status.stageIndex != lastNotifiedStage
        val isMinuteBoundary = status.secondsRemainingInPhase % 60L == 0L

        if (stateChanged || isMinuteBoundary) {
            lastNotifiedPhase = status.phase
            lastNotifiedPaused = status.isPaused
            lastNotifiedStage = status.stageIndex
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, buildNotification(status))
        }
    }

    private fun handleCycleFinished() {
        SmartCycleStateHolder.reset()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopCycleAndService(turnOffAc: Boolean) {
        if (!isStopping.compareAndSet(false, true)) return

        if (!turnOffAc) {
            engine.stopCycle(turnOffAc = false)
            finalizeServiceShutdown()
            return
        }

        serviceScope.launch {
            try {
                engine.stopCycleAndAwaitOff(turnOffAc = true)
            } finally {
                finalizeServiceShutdown()
            }
        }
    }

    private fun finalizeServiceShutdown() {
        SmartCycleStateHolder.reset()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                WAKE_LOCK_TAG
            ).apply {
                setReferenceCounted(false)
                acquire(MAX_WAKELOCK_DURATION_MS)
            }
        } catch (exception: RuntimeException) {
            Log.w(TAG, "Unable to acquire partial WakeLock for Smart Cycle", exception)
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { lock ->
                if (lock.isHeld) {
                    lock.release()
                }
            }
        } catch (exception: RuntimeException) {
            Log.w(TAG, "Error releasing Smart Cycle WakeLock", exception)
        } finally {
            wakeLock = null
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Ciclo Inteligente Noturno",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Mantém a alternância automática Frio/Ventilação via IR ativa com a tela desligada."
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(status: CycleStatus): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseResumeIntent = Intent(this, SmartCycleForegroundService::class.java).apply {
            action = ACTION_PAUSE_RESUME
        }
        val pauseResumePendingIntent = PendingIntent.getService(
            this,
            REQ_PAUSE_RESUME,
            pauseResumeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, SmartCycleForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQ_STOP,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isAuto = status.activeConfig?.operationMode == CycleOperationMode.AUTO_ECO_SLEEP
        val acTempC = status.activeTemperatureC
        val bedTempC = status.bedTargetTemperatureC
        val offsetTag = if (acTempC != bedTempC) " (Cama ~${bedTempC}°C)" else ""
        val remainingMinutes = ceil(status.secondsRemainingInPhase / 60.0).toInt().coerceAtLeast(1)

        val phaseLabel = when (status.phase) {
            CyclePhase.COOLING -> "Gelando ${acTempC}°C$offsetTag"
            CyclePhase.FAN_ONLY -> if (isAuto && status.stageLabel.equals("Pré-Despertar", ignoreCase = true)) {
                "Pré-Despertar • Ventilando"
            } else {
                "Ventilando"
            }
            CyclePhase.IDLE -> "Inativo"
        }

        val contentTitle = when {
            status.isPaused -> "Ciclo Pausado • $phaseLabel"
            isAuto && status.stageIndex > 0 ->
                "Ciclo Auto (${status.stageIndex}/${status.stageCount}) • $phaseLabel"
            else -> "Ciclo Noturno • $phaseLabel"
        }

        val totalSuffix = status.totalSecondsRemaining?.let { totalSec ->
            val hours = totalSec / 3600L
            val mins = (totalSec % 3600L) / 60L
            " | Total: ${hours}h%02dm".format(mins)
        }.orEmpty()

        val contentText = if (status.isPaused) {
            "Pausado com $remainingMinutes min restantes$totalSuffix"
        } else {
            "Próxima troca em $remainingMinutes min$totalSuffix"
        }

        val pauseActionLabel = if (status.isPaused) "Retomar" else "Pausar"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, pauseActionLabel, pauseResumePendingIntent)
            .addAction(0, "Parar Ciclo", stopPendingIntent)
            .build()
    }

    private fun extractConfig(intent: Intent): CycleConfig {
        val operationMode = CycleOperationMode.fromNameOrDefault(intent.getStringExtra(EXTRA_OPERATION_MODE))
        val autoProfile = AutoComfortProfile.fromNameOrDefault(intent.getStringExtra(EXTRA_AUTO_PROFILE))
        val dimLed = intent.getBooleanExtra(EXTRA_DIM_LED, true)
        val ceilingOffset = intent.getIntExtra(EXTRA_CEILING_OFFSET, CycleConfig.DEFAULT_CEILING_OFFSET_C)
            .coerceIn(CycleConfig.MIN_CEILING_OFFSET_C, CycleConfig.MAX_CEILING_OFFSET_C)
        val coolMin = intent.getIntExtra(EXTRA_COOL_MINUTES, 30)
            .coerceIn(CycleConfig.MIN_PHASE_MINUTES, CycleConfig.MAX_PHASE_MINUTES)
        val fanMin = intent.getIntExtra(EXTRA_FAN_MINUTES, 45)
            .coerceIn(CycleConfig.MIN_PHASE_MINUTES, CycleConfig.MAX_PHASE_MINUTES)
        val coolTemp = intent.getIntExtra(EXTRA_COOL_TEMP, 24).coerceIn(16, 30)
        val coolFan = FanSpeed.fromNameOrDefault(intent.getStringExtra(EXTRA_COOL_FAN_SPEED))
        val fanOnly = FanSpeed.fromNameOrDefault(intent.getStringExtra(EXTRA_FAN_ONLY_SPEED))
        val totalRaw = intent.getIntExtra(EXTRA_TOTAL_MINUTES, 0)
        val totalMin = if (totalRaw >= CycleConfig.MIN_PHASE_MINUTES) totalRaw else null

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

    companion object {
        private const val TAG = "SmartCycleService"
        const val CHANNEL_ID = "smart_cycle_channel"
        const val NOTIFICATION_ID = 4101
        private const val WAKE_LOCK_TAG = "GreeAcRemote::SmartCycleWakeLock"
        private const val MAX_WAKELOCK_DURATION_MS = 12L * 60L * 60L * 1000L

        const val ACTION_START = "com.greeac.remote.cycle.ACTION_START"
        const val ACTION_PAUSE_RESUME = "com.greeac.remote.cycle.ACTION_PAUSE_RESUME"
        const val ACTION_STOP = "com.greeac.remote.cycle.ACTION_STOP"
        const val ACTION_STOP_AND_OFF = "com.greeac.remote.cycle.ACTION_STOP_AND_OFF"

        private const val EXTRA_OPERATION_MODE = "extra_operation_mode"
        private const val EXTRA_AUTO_PROFILE = "extra_auto_profile"
        private const val EXTRA_DIM_LED = "extra_dim_led"
        private const val EXTRA_CEILING_OFFSET = "extra_ceiling_offset"
        private const val EXTRA_COOL_MINUTES = "extra_cool_minutes"
        private const val EXTRA_FAN_MINUTES = "extra_fan_minutes"
        private const val EXTRA_COOL_TEMP = "extra_cool_temp"
        private const val EXTRA_COOL_FAN_SPEED = "extra_cool_fan_speed"
        private const val EXTRA_FAN_ONLY_SPEED = "extra_fan_only_speed"
        private const val EXTRA_TOTAL_MINUTES = "extra_total_minutes"

        private const val REQ_OPEN_APP = 100
        private const val REQ_PAUSE_RESUME = 101
        private const val REQ_STOP = 102

        fun createStartIntent(context: Context, config: CycleConfig): Intent {
            return Intent(context, SmartCycleForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_OPERATION_MODE, config.operationMode.name)
                putExtra(EXTRA_AUTO_PROFILE, config.autoProfile.name)
                putExtra(EXTRA_DIM_LED, config.dimAcLedAtNight)
                putExtra(EXTRA_CEILING_OFFSET, config.ceilingToBedOffsetC)
                putExtra(EXTRA_COOL_MINUTES, config.coolDurationMinutes)
                putExtra(EXTRA_FAN_MINUTES, config.fanDurationMinutes)
                putExtra(EXTRA_COOL_TEMP, config.coolTemp)
                putExtra(EXTRA_COOL_FAN_SPEED, config.coolFanSpeed.name)
                putExtra(EXTRA_FAN_ONLY_SPEED, config.fanOnlySpeed.name)
                putExtra(EXTRA_TOTAL_MINUTES, config.totalDurationMinutes ?: 0)
            }
        }

        fun createPauseResumeIntent(context: Context): Intent {
            return Intent(context, SmartCycleForegroundService::class.java).apply {
                action = ACTION_PAUSE_RESUME
            }
        }

        fun createStopIntent(context: Context, turnOffAc: Boolean): Intent {
            return Intent(context, SmartCycleForegroundService::class.java).apply {
                action = if (turnOffAc) ACTION_STOP_AND_OFF else ACTION_STOP
            }
        }
    }
}
