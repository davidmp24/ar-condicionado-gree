package com.greeac.remote.ir

import com.greeac.remote.domain.model.AcState
import com.greeac.remote.domain.model.IrSignal

object GreeProtocolEncoder {

    const val CARRIER_FREQUENCY_HZ: Int = 38_000

    const val HEADER_MARK_US: Int = 9_000
    const val HEADER_SPACE_US: Int = 4_500
    const val BIT_MARK_US: Int = 620
    const val BIT_ZERO_SPACE_US: Int = 540
    const val BIT_ONE_SPACE_US: Int = 1_660
    const val INTER_BLOCK_SPACE_US: Int = 19_980
    const val TRAILING_SPACE_US: Int = 40_000

    private const val EXPECTED_PATTERN_LENGTH = 140
    private val FOOTER_BITS = intArrayOf(0, 1, 0)

    fun buildFrameBytes(state: AcState): IntArray {
        val b0 = (state.mode.protocolCode and 0x07) or
            (if (state.power) 1 shl 3 else 0) or
            ((state.fanSpeed.protocolCode and 0x03) shl 4) or
            (if (state.swingVertical) 1 shl 6 else 0) or
            (if (state.sleep) 1 shl 7 else 0)

        val b1 = (state.clampedTemperatureC - AcState.MIN_TEMP_C) and 0x0F

        val b2 = (if (state.fanSpeed.isTurbo) 1 shl 4 else 0) or
            (if (state.light) 1 shl 5 else 0) or
            (if (state.profile.modelAFlag) 1 shl 6 else 0) or
            (if (state.xFan) 1 shl 7 else 0)

        val b3 = state.profile.byte3Signature and 0xFF
        val b4 = if (state.swingVertical) 0x01 else 0x00
        val b5 = state.profile.byte5Signature and 0xFF
        val b6 = 0x00

        val b7Low = if (state.econo) 0x04 else 0x00
        val checksum = computeChecksum(b0, b1, b2, b3, b4, b5, b6)
        val b7 = (b7Low and 0x0F) or (checksum shl 4)

        return intArrayOf(b0, b1, b2, b3, b4, b5, b6, b7)
    }

    fun computeChecksum(
        b0: Int,
        b1: Int,
        b2: Int,
        b3: Int,
        b4: Int,
        b5: Int,
        b6: Int
    ): Int {
        val sum = 10 +
            (b0 and 0x0F) +
            (b1 and 0x0F) +
            (b2 and 0x0F) +
            (b3 and 0x0F) +
            ((b4 ushr 4) and 0x0F) +
            ((b5 ushr 4) and 0x0F) +
            ((b6 ushr 4) and 0x0F)
        return sum and 0x0F
    }

    fun encode(state: AcState): IrSignal {
        val bytes = buildFrameBytes(state)
        val pattern = IntArray(EXPECTED_PATTERN_LENGTH)
        var cursor = 0

        pattern[cursor++] = HEADER_MARK_US
        pattern[cursor++] = HEADER_SPACE_US

        for (byteIndex in 0..3) {
            cursor = writeByteLsbFirst(pattern, cursor, bytes[byteIndex])
        }

        for (bit in FOOTER_BITS) {
            pattern[cursor++] = BIT_MARK_US
            pattern[cursor++] = if (bit == 1) BIT_ONE_SPACE_US else BIT_ZERO_SPACE_US
        }

        pattern[cursor++] = BIT_MARK_US
        pattern[cursor++] = INTER_BLOCK_SPACE_US

        for (byteIndex in 4..7) {
            cursor = writeByteLsbFirst(pattern, cursor, bytes[byteIndex])
        }

        pattern[cursor++] = BIT_MARK_US
        pattern[cursor++] = TRAILING_SPACE_US

        check(cursor == EXPECTED_PATTERN_LENGTH) {
            "Unexpected Gree IR frame length: $cursor (expected $EXPECTED_PATTERN_LENGTH)"
        }

        return IrSignal(
            frequencyHz = CARRIER_FREQUENCY_HZ,
            patternMicros = pattern
        )
    }

    fun formatFrameHex(state: AcState): String {
        return buildFrameBytes(state).joinToString(" ") { byte ->
            "%02X".format(byte and 0xFF)
        }
    }

    private fun writeByteLsbFirst(target: IntArray, startIndex: Int, byteValue: Int): Int {
        var cursor = startIndex
        for (bitIndex in 0 until 8) {
            val isOne = ((byteValue ushr bitIndex) and 0x01) == 1
            target[cursor++] = BIT_MARK_US
            target[cursor++] = if (isOne) BIT_ONE_SPACE_US else BIT_ZERO_SPACE_US
        }
        return cursor
    }
}
