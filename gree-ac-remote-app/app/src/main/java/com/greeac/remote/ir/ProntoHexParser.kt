package com.greeac.remote.ir

import com.greeac.remote.domain.model.IrSignal
import kotlin.math.roundToInt

object ProntoHexParser {

    private const val PRONTO_TIMEBASE_FACTOR = 0.241246
    private const val HEADER_TOKEN_COUNT = 4
    private const val MIN_FREQUENCY_HZ = 10_000
    private const val MAX_FREQUENCY_HZ = 100_000

    fun parse(rawProntoHex: String): Result<IrSignal> {
        val sanitized = rawProntoHex.trim()
        if (sanitized.isEmpty()) {
            return Result.failure(IllegalArgumentException("Código Pronto Hex vazio."))
        }

        val tokens = sanitized.split(Regex("\\s+"))
        if (tokens.size < HEADER_TOKEN_COUNT + 2) {
            return Result.failure(
                IllegalArgumentException(
                    "Código Pronto Hex incompleto: esperados ao menos 6 blocos hexadecimais."
                )
            )
        }

        if (!tokens[0].equals("0000", ignoreCase = true)) {
            return Result.failure(
                IllegalArgumentException(
                    "Formato Pronto não suportado ('${tokens[0]}'). Apenas códigos raw '0000' são aceitos."
                )
            )
        }

        val freqWord = parseHexWord(tokens[1], "palavra de frequência")
            .getOrElse { return Result.failure(it) }
        if (freqWord <= 0) {
            return Result.failure(IllegalArgumentException("Palavra de frequência deve ser maior que zero."))
        }

        val frequencyHz = (1_000_000.0 / (freqWord * PRONTO_TIMEBASE_FACTOR)).roundToInt()
        if (frequencyHz !in MIN_FREQUENCY_HZ..MAX_FREQUENCY_HZ) {
            return Result.failure(
                IllegalArgumentException(
                    "Frequência portadora fora da faixa IR suportada: $frequencyHz Hz."
                )
            )
        }

        val onceBurstPairs = parseHexWord(tokens[2], "comprimento do burst único")
            .getOrElse { return Result.failure(it) }
        val repeatBurstPairs = parseHexWord(tokens[3], "comprimento do burst repetido")
            .getOrElse { return Result.failure(it) }

        val expectedPayloadWords = (onceBurstPairs + repeatBurstPairs) * 2
        if (expectedPayloadWords <= 0) {
            return Result.failure(
                IllegalArgumentException("Cabeçalho Pronto não declara nenhum par de pulsos.")
            )
        }

        val payloadTokens = tokens.subList(HEADER_TOKEN_COUNT, tokens.size)
        if (payloadTokens.size != expectedPayloadWords) {
            return Result.failure(
                IllegalArgumentException(
                    "Quantidade de pulsos incompatível com o cabeçalho: encontrados ${payloadTokens.size}, esperados $expectedPayloadWords."
                )
            )
        }

        val patternMicros = IntArray(payloadTokens.size)
        for (i in payloadTokens.indices) {
            val cycles = parseHexWord(payloadTokens[i], "pulso #$i")
                .getOrElse { return Result.failure(it) }
            if (cycles <= 0) {
                return Result.failure(
                    IllegalArgumentException("Duração do pulso #$i deve ser maior que zero.")
                )
            }
            val durationMicros = (cycles * 1_000_000.0 / frequencyHz).roundToInt().coerceAtLeast(1)
            patternMicros[i] = durationMicros
        }

        return runCatching {
            IrSignal(frequencyHz = frequencyHz, patternMicros = patternMicros)
        }
    }

    private fun parseHexWord(token: String, fieldName: String): Result<Int> {
        if (token.length !in 1..4) {
            return Result.failure(
                IllegalArgumentException("Token inválido para $fieldName: '$token'.")
            )
        }
        val parsed = token.toIntOrNull(16)
            ?: return Result.failure(
                IllegalArgumentException("Valor hexadecimal inválido para $fieldName: '$token'.")
            )
        return Result.success(parsed)
    }
}
