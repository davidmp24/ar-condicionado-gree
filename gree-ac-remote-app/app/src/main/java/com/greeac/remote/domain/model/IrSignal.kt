package com.greeac.remote.domain.model

data class IrSignal(
    val frequencyHz: Int,
    val patternMicros: IntArray
) {
    init {
        require(frequencyHz > 0) { "IR carrier frequency must be positive, got $frequencyHz Hz" }
        require(patternMicros.isNotEmpty()) { "IR pulse pattern must not be empty" }
        require(patternMicros.size % 2 == 0) {
            "IR pulse pattern must contain an even number of mark/space durations, got ${patternMicros.size}"
        }
        require(patternMicros.all { it > 0 }) { "All IR pulse durations must be strictly positive" }
    }

    val totalDurationMicros: Long
        get() = patternMicros.fold(0L) { acc, value -> acc + value }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is IrSignal) return false
        return frequencyHz == other.frequencyHz && patternMicros.contentEquals(other.patternMicros)
    }

    override fun hashCode(): Int {
        var result = frequencyHz
        result = 31 * result + patternMicros.contentHashCode()
        return result
    }
}
