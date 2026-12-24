package com.greeac.remote.ir

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProntoHexParserTest {

    @Test
    fun `parse converts valid Gree-style Pronto Hex to 38kHz carrier and microseconds`() {
        // Header: 0000 (raw), 006C (108 -> ~38381 Hz), 0003 (3 once pairs), 0000 (0 repeat pairs)
        val pronto = "0000 006C 0003 0000 0157 00AB 0018 0016 0018 0040"

        val result = ProntoHexParser.parse(pronto)

        assertTrue(result.isSuccess)
        val signal = result.getOrThrow()

        // 1_000_000 / (108 * 0.241246) = 38381.07 -> 38381 Hz
        assertEquals(38_381, signal.frequencyHz)
        assertEquals(6, signal.patternMicros.size)

        // 0x0157 = 343 cycles -> ~8937 us; 0x00AB = 171 cycles -> ~4455 us
        assertTrue(signal.patternMicros[0] in 8_900..8_980)
        assertTrue(signal.patternMicros[1] in 4_420..4_490)
        // 0x0018 = 24 cycles -> ~625 us; 0x0016 = 22 cycles -> ~573 us; 0x0040 = 64 cycles -> ~1667 us
        assertTrue(signal.patternMicros[2] in 600..650)
        assertTrue(signal.patternMicros[3] in 550..600)
        assertTrue(signal.patternMicros[4] in 600..650)
        assertTrue(signal.patternMicros[5] in 1_640..1_700)
    }

    @Test
    fun `parse handles lowercase hex multiline whitespace and combined once plus repeat bursts`() {
        val pronto = """
            0000 006d 0001 0001
            0157 00ab
            0018 0040
        """.trimIndent()

        val result = ProntoHexParser.parse(pronto)

        assertTrue(result.isSuccess)
        val signal = result.getOrThrow()
        assertEquals(38_029, signal.frequencyHz)
        assertEquals(4, signal.patternMicros.size)
    }

    @Test
    fun `parse rejects empty string`() {
        val result = ProntoHexParser.parse("   ")
        assertTrue(result.isFailure)
    }

    @Test
    fun `parse rejects non-0000 Pronto format`() {
        val result = ProntoHexParser.parse("0100 006C 0001 0000 0157 00AB")
        assertTrue(result.isFailure)
    }

    @Test
    fun `parse rejects mismatched burst length`() {
        // Declares 2 pairs (4 words) but provides only 2 words
        val result = ProntoHexParser.parse("0000 006C 0002 0000 0157 00AB")
        assertTrue(result.isFailure)
    }

    @Test
    fun `parse rejects invalid hexadecimal characters`() {
        val result = ProntoHexParser.parse("0000 006C 0001 0000 015Z 00AB")
        assertTrue(result.isFailure)
    }

    @Test
    fun `parse rejects zero pulse duration`() {
        val result = ProntoHexParser.parse("0000 006C 0001 0000 0000 00AB")
        assertTrue(result.isFailure)
    }
}
