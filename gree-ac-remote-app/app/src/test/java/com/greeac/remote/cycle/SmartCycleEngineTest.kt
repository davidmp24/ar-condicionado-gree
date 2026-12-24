package com.greeac.remote.cycle

import com.greeac.remote.domain.model.AcMode
import com.greeac.remote.domain.model.AcState
import com.greeac.remote.domain.model.FanSpeed
import com.greeac.remote.domain.model.GreeProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections

class SmartCycleEngineTest {

    private class FakeCommandSender : GreeCycleCommandSender {
        val sentCommands: MutableList<AcState> = Collections.synchronizedList(mutableListOf())

        override suspend fun send(state: AcState): Boolean {
            sentCommands.add(state)
            return true
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `CycleConfig rejects coolDurationMinutes below 5 for compressor protection`() {
        CycleConfig(coolDurationMinutes = 4, fanDurationMinutes = 10)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `CycleConfig rejects fanDurationMinutes below 5 for compressor protection`() {
        CycleConfig(coolDurationMinutes = 10, fanDurationMinutes = 4)
    }

    @Test
    fun `startCycle immediately dispatches COOLING command on YAN1F1`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val sender = FakeCommandSender()
        val engine = SmartCycleEngine(
            commandSender = sender,
            scope = scope,
            tickDelayMs = 20L,
            secondsPerMinute = 1L
        )

        val config = CycleConfig(
            operationMode = CycleOperationMode.MANUAL,
            ceilingToBedOffsetC = 0,
            coolDurationMinutes = 5,
            fanDurationMinutes = 5,
            coolTemp = 22,
            coolFanSpeed = FanSpeed.MEDIUM,
            fanOnlySpeed = FanSpeed.LOW,
            totalDurationMinutes = null
        )

        engine.startCycle(config)
        waitUntil { sender.sentCommands.isNotEmpty() }

        assertEquals(CyclePhase.COOLING, engine.status.value.phase)
        val first = sender.sentCommands.first()
        assertTrue(first.power)
        assertEquals(AcMode.COOL, first.mode)
        assertEquals(22, first.temperatureC)
        assertEquals(FanSpeed.MEDIUM, first.fanSpeed)
        assertEquals(GreeProfile.YAN1F1, first.profile)

        engine.stopCycle(turnOffAc = false)
        scope.cancel()
    }

    @Test
    fun `engine transitions COOLING to FAN_ONLY and back to COOLING`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val sender = FakeCommandSender()
        val engine = SmartCycleEngine(
            commandSender = sender,
            scope = scope,
            tickDelayMs = 15L,
            secondsPerMinute = 1L
        )

        val config = CycleConfig(
            operationMode = CycleOperationMode.MANUAL,
            coolDurationMinutes = 5,
            fanDurationMinutes = 5,
            coolTemp = 23,
            coolFanSpeed = FanSpeed.LOW,
            fanOnlySpeed = FanSpeed.HIGH,
            totalDurationMinutes = null
        )

        engine.startCycle(config)
        waitUntil(timeoutMs = 3_000L) { sender.sentCommands.size >= 3 }

        engine.stopCycle(turnOffAc = false)
        scope.cancel()

        assertEquals(AcMode.COOL, sender.sentCommands[0].mode)
        assertEquals(AcMode.FAN, sender.sentCommands[1].mode)
        assertEquals(FanSpeed.HIGH, sender.sentCommands[1].fanSpeed)
        assertEquals(AcMode.COOL, sender.sentCommands[2].mode)
    }

    @Test
    fun `pauseCycle freezes remaining time and resumeCycle continues from exact second`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val sender = FakeCommandSender()
        val engine = SmartCycleEngine(
            commandSender = sender,
            scope = scope,
            tickDelayMs = 25L,
            secondsPerMinute = 1L
        )

        val config = CycleConfig(
            operationMode = CycleOperationMode.MANUAL,
            coolDurationMinutes = 10,
            fanDurationMinutes = 10,
            coolTemp = 23,
            totalDurationMinutes = null
        )

        engine.startCycle(config)
        waitUntil { engine.status.value.phase == CyclePhase.COOLING }
        delay(60L)

        engine.pauseCycle()
        val frozenSeconds = engine.status.value.secondsRemainingInPhase
        assertTrue(engine.status.value.isPaused)

        delay(120L)
        assertEquals(frozenSeconds, engine.status.value.secondsRemainingInPhase)

        engine.resumeCycle()
        assertFalse(engine.status.value.isPaused)
        waitUntil(timeoutMs = 1_500L) { engine.status.value.secondsRemainingInPhase < frozenSeconds }

        engine.stopCycle(turnOffAc = false)
        scope.cancel()
    }

    @Test
    fun `totalDurationMinutes triggers automatic OFF command and returns to IDLE`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val sender = FakeCommandSender()
        var finishedCalled = false
        val engine = SmartCycleEngine(
            commandSender = sender,
            scope = scope,
            tickDelayMs = 15L,
            secondsPerMinute = 1L,
            onCycleFinished = { finishedCalled = true }
        )

        val config = CycleConfig(
            operationMode = CycleOperationMode.MANUAL,
            coolDurationMinutes = 10,
            fanDurationMinutes = 10,
            coolTemp = 24,
            totalDurationMinutes = 5
        )

        engine.startCycle(config)
        waitUntil(timeoutMs = 2_000L) { finishedCalled }

        assertEquals(CyclePhase.IDLE, engine.status.value.phase)
        assertTrue(sender.sentCommands.size >= 2)
        assertFalse(sender.sentCommands.last().power)
        assertEquals(GreeProfile.YAN1F1, sender.sentCommands.last().profile)

        scope.cancel()
    }

    @Test
    fun `stopCycleAndAwaitOff completes delayed OFF IR command before returning`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val sentCommands = Collections.synchronizedList(mutableListOf<AcState>())
        val delayedSender = object : GreeCycleCommandSender {
            override suspend fun send(state: AcState): Boolean {
                delay(80L) // Simula intervalo assíncrono do disparo duplo IR
                sentCommands.add(state)
                return true
            }
        }
        val engine = SmartCycleEngine(
            commandSender = delayedSender,
            scope = scope,
            tickDelayMs = 50L,
            secondsPerMinute = 1L
        )

        engine.startCycle(
            CycleConfig(
                operationMode = CycleOperationMode.MANUAL,
                coolDurationMinutes = 10,
                fanDurationMinutes = 10,
                coolTemp = 22,
                totalDurationMinutes = null
            )
        )
        waitUntil { sentCommands.isNotEmpty() }

        engine.stopCycleAndAwaitOff(turnOffAc = true)

        assertEquals(CyclePhase.IDLE, engine.status.value.phase)
        assertTrue(sentCommands.size >= 2)
        assertFalse(sentCommands.last().power)
        assertEquals(GreeProfile.YAN1F1, sentCommands.last().profile)

        scope.cancel()
    }

    @Test
    fun `AutoSleepStrategy guarantees temperature at least 22C and compressor phases at least 5 min`() {
        AutoComfortProfile.entries.forEach { profile ->
            val stages = AutoSleepStrategy.buildStages(profile, hasTotalDuration = true)
            assertEquals(4, stages.size)
            stages.forEach { stage ->
                assertTrue(
                    "Stage ${stage.label} temp ${stage.temperatureC} < 22C",
                    stage.temperatureC >= 22
                )
                assertTrue(
                    "Stage ${stage.label} fanMinutes ${stage.fanMinutes} < 5",
                    stage.fanMinutes >= 5
                )
                if (!stage.fanOnlyStage) {
                    assertTrue(
                        "Stage ${stage.label} coolMinutes ${stage.coolMinutes} < 5",
                        stage.coolMinutes >= 5
                    )
                }
            }
        }
    }

    @Test
    fun `AUTO_ECO_SLEEP progresses through 4 stages dims LED and ends with OFF plus X-Fan`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val sender = FakeCommandSender()
        var finished = false
        val engine = SmartCycleEngine(
            commandSender = sender,
            scope = scope,
            tickDelayMs = 0L,
            secondsPerMinute = 1L,
            onCycleFinished = { finished = true }
        )

        // 480 "minutes" (8h night) simulated rapidly with Anti-Peak stages and +2C ceiling offset:
        // Stage 1 (0..75m): bed 24C -> AC 26C (30m/45m)
        // Stage 2 (75..255m): bed 25C -> AC 27C (20m/50m)
        // Stage 3 (255..435m): bed 26C -> AC 28C (15m/55m)
        // Stage 4 (435..480m): Pre-Wake FAN_ONLY (45m) -> OFF + xFan
        val config = CycleConfig(
            operationMode = CycleOperationMode.AUTO_ECO_SLEEP,
            autoProfile = AutoComfortProfile.FRIENTO_24,
            dimAcLedAtNight = true,
            ceilingToBedOffsetC = 2,
            totalDurationMinutes = 480
        )

        engine.startCycle(config)
        waitUntil(timeoutMs = 5_000L) { finished }

        assertEquals(CyclePhase.IDLE, engine.status.value.phase)
        assertTrue(sender.sentCommands.isNotEmpty())

        val coolCommands = sender.sentCommands.filter { it.power && it.mode == AcMode.COOL }
        val coolTemps = coolCommands.map { it.temperatureC }.distinct()

        // Anti-peak constraint: at most 6 compressor starts across an 8h night
        assertTrue("Expected <= 6 compressor starts in 8h, got ${coolCommands.size}", coolCommands.size <= 6)

        // With +2C ceiling-to-bed offset: 24C->26C, 25C->27C, 26C->28C
        assertTrue("Expected 26C (24+2) in $coolTemps", 26 in coolTemps)
        assertTrue("Expected 27C (25+2) in $coolTemps", 27 in coolTemps)
        assertTrue("Expected 28C (26+2) in $coolTemps", 28 in coolTemps)

        // dimAcLedAtNight = true must set light = false on all active commands
        assertTrue(sender.sentCommands.all { !it.light })

        // All active commands use quiet FanSpeed.LOW and YAN1F1
        assertTrue(sender.sentCommands.filter { it.power }.all { it.fanSpeed == FanSpeed.LOW })
        assertTrue(sender.sentCommands.all { it.profile == GreeProfile.YAN1F1 })

        // Final command must be power OFF with xFan = true
        val finalCmd = sender.sentCommands.last()
        assertFalse(finalCmd.power)
        assertTrue(finalCmd.xFan)

        // Command right before OFF must be Stage 4 FAN_ONLY
        val preWakeCmd = sender.sentCommands[sender.sentCommands.size - 2]
        assertTrue(preWakeCmd.power)
        assertEquals(AcMode.FAN, preWakeCmd.mode)

        scope.cancel()
    }

    @Test
    fun `ceilingToBedOffsetC adjusts manual AC setpoint and CustomCyclePreset formats summary`() {
        val cfg = CycleConfig(
            operationMode = CycleOperationMode.MANUAL,
            coolDurationMinutes = 25,
            fanDurationMinutes = 45,
            coolTemp = 24,
            ceilingToBedOffsetC = 2,
            totalDurationMinutes = 480
        )

        assertEquals(26, cfg.effectiveAcSetpointC(24))
        assertEquals(30, cfg.effectiveAcSetpointC(29)) // clamped at 30C

        val preset = CustomCyclePreset(
            id = "p-1",
            name = "Quarto Casal",
            config = cfg
        )
        assertTrue(preset.summaryLabel().contains("25m/45m"))
        assertTrue(preset.summaryLabel().contains("24°C"))
        assertTrue(preset.summaryLabel().contains("+2°C teto"))
    }

    private suspend fun waitUntil(timeoutMs: Long = 1_500L, predicate: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!predicate()) {
            if (System.currentTimeMillis() - start > timeoutMs) {
                throw AssertionError("Condition not met within ${timeoutMs}ms")
            }
            delay(10L)
        }
    }
}
