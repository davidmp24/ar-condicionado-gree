package com.greeac.remote.ir

import com.greeac.remote.domain.model.AcMode
import com.greeac.remote.domain.model.AcState
import com.greeac.remote.domain.model.FanSpeed
import com.greeac.remote.domain.model.GreeProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GreeProtocolEncoderTest {

    @Test
    fun `encode generates valid 38kHz 140-element even positive pulse array for YAN1F1`() {
        val state = AcState(
            power = true,
            temperatureC = 24,
            mode = AcMode.COOL,
            fanSpeed = FanSpeed.AUTO,
            profile = GreeProfile.YAN1F1
        )

        val signal = GreeProtocolEncoder.encode(state)

        assertEquals(38_000, signal.frequencyHz)
        assertEquals(140, signal.patternMicros.size)
        assertEquals(0, signal.patternMicros.size % 2)
        assertTrue(signal.patternMicros.all { it > 0 })

        // AGC header
        assertEquals(9_000, signal.patternMicros[0])
        assertEquals(4_500, signal.patternMicros[1])

        // 3-bit footer (0, 1, 0) starts after header (2) + 32 bits (64) = index 66
        assertEquals(620, signal.patternMicros[66])
        assertEquals(540, signal.patternMicros[67])
        assertEquals(620, signal.patternMicros[68])
        assertEquals(1_660, signal.patternMicros[69])
        assertEquals(620, signal.patternMicros[70])
        assertEquals(540, signal.patternMicros[71])

        // Inter-block stop mark + gap at index 72..73
        assertEquals(620, signal.patternMicros[72])
        assertEquals(19_980, signal.patternMicros[73])

        // Trailing stop mark + space at index 138..139
        assertEquals(620, signal.patternMicros[138])
        assertEquals(40_000, signal.patternMicros[139])
    }

    @Test
    fun `buildFrameBytes encodes YAN1F1 cool 24C power on with exact checksum`() {
        val state = AcState(
            power = true,
            temperatureC = 24,
            mode = AcMode.COOL,
            fanSpeed = FanSpeed.MEDIUM,
            swingVertical = true,
            sleep = false,
            light = true,
            xFan = false,
            econo = false,
            profile = GreeProfile.YAN1F1
        )

        val bytes = GreeProtocolEncoder.buildFrameBytes(state)

        // b0: mode=1 (001), power=1 (bit3=8), fan=2 (bit4..5=0x20), swing=1 (bit6=0x40), sleep=0
        assertEquals(0x69, bytes[0])
        // b1: 24 - 16 = 8
        assertEquals(0x08, bytes[1])
        // b2: turbo=0, light=1 (0x20), modelA=1 (0x40 for YAN1F1), xFan=0
        assertEquals(0x60, bytes[2])
        // b3: YAN1F1 byte3Signature = 0x50
        assertEquals(0x50, bytes[3])
        // b4: swingVertical = 0x01
        assertEquals(0x01, bytes[4])
        // b5: YAN1F1 byte5Signature = 0x00
        assertEquals(0x00, bytes[5])
        // b6: 0x00
        assertEquals(0x00, bytes[6])
        // Checksum: (10 + 9 + 8 + 0 + 0 + 0 + 0 + 0) & 0x0F = 27 & 0x0F = 11 (0x0B) -> b7 = 0xB0
        assertEquals(0xB0, bytes[7])
    }

    @Test
    fun `buildFrameBytes encodes turbo xFan sleep econo and clamps temperature on YAN1F1`() {
        val state = AcState(
            power = true,
            temperatureC = 35, // clamps to 30 -> nibble 14 (0x0E)
            mode = AcMode.HEAT,
            fanSpeed = FanSpeed.TURBO,
            swingVertical = false,
            sleep = true,
            light = false,
            xFan = true,
            econo = true,
            profile = GreeProfile.YAN1F1
        )

        val bytes = GreeProtocolEncoder.buildFrameBytes(state)

        // b0: mode=4 (0x04), power=1 (0x08), fan=3 (0x30), swing=0, sleep=1 (0x80) -> 0xBC
        assertEquals(0xBC, bytes[0])
        // b1: 30 - 16 = 14 (0x0E)
        assertEquals(0x0E, bytes[1])
        // b2: turbo=1 (0x10), light=0, modelA=1 (0x40 for YAN1F1), xFan=1 (0x80) -> 0xD0
        assertEquals(0xD0, bytes[2])
        // b3: 0x50
        assertEquals(0x50, bytes[3])
        // b4: 0x00
        assertEquals(0x00, bytes[4])
        // b5: YAN1F1 byte5Signature = 0x00
        assertEquals(0x00, bytes[5])
        // b6: 0x00
        assertEquals(0x00, bytes[6])
        // Checksum: (10 + 0xC + 0xE + 0 + 0 + 0 + 0 + 0) & 0x0F = 36 & 0x0F = 4 -> b7 = 0x44 (with econo bit2)
        assertEquals(0x44, bytes[7])
    }

    @Test
    fun `encode transmits byte 0 LSB-first in pulse spaces`() {
        val state = AcState(
            power = false,
            temperatureC = 16,
            mode = AcMode.COOL, // 0b0000_0001 -> bit0 = 1, bits1..7 = 0
            fanSpeed = FanSpeed.AUTO,
            swingVertical = false,
            sleep = false,
            light = false,
            xFan = false,
            econo = false,
            profile = GreeProfile.YAN1F1
        )

        val pattern = GreeProtocolEncoder.encode(state).patternMicros

        // Byte 0 starts at index 2 (after 9000, 4500)
        assertEquals(620, pattern[2])
        assertEquals(1_660, pattern[3])

        for (bit in 1..7) {
            val idx = 2 + bit * 2
            assertEquals(620, pattern[idx])
            assertEquals(540, pattern[idx + 1])
        }
    }

    @Test
    fun `GreeProfile is restricted exclusively to YAN1F1`() {
        assertEquals(1, GreeProfile.entries.size)
        assertEquals(GreeProfile.YAN1F1, GreeProfile.entries.single())
        assertEquals(GreeProfile.YAN1F1, GreeProfile.fromNameOrDefault("YAW1F"))
    }
}
