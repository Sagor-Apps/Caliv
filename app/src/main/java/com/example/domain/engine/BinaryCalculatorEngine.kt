package com.example.domain.engine

import java.math.BigInteger

enum class NumberBase(val radix: Int, val label: String) {
    BIN(2, "BIN"),
    OCT(8, "OCT"),
    DEC(10, "DEC"),
    HEX(16, "HEX")
}

enum class WordSize(val bits: Int, val label: String) {
    BIT_8(8, "8-bit"),
    BIT_16(16, "16-bit"),
    BIT_32(32, "32-bit"),
    BIT_64(64, "64-bit")
}

enum class BinaryOperation(val symbol: String, val isBitwise: Boolean) {
    ADD("+", false),
    SUB("−", false),
    MUL("×", false),
    DIV("÷", false),
    MOD("mod", false),
    AND("AND", true),
    OR("OR", true),
    XOR("XOR", true),
    NAND("NAND", true),
    NOR("NOR", true),
    SHL("<<", true),
    SHR(">>", true)
}

enum class BinaryError {
    OVERFLOW,
    INVALID_INPUT,
    DIVISION_BY_ZERO,
    NEGATIVE_SHIFT
}

data class BaseRepresentations(
    val bin: String,
    val oct: String,
    val dec: String,
    val hex: String
)

sealed interface BinaryEvalResult {
    data class Success(val maskedValue: BigInteger, val representations: BaseRepresentations) : BinaryEvalResult
    data class Failure(val error: BinaryError) : BinaryEvalResult
}

/**
 * Pure Kotlin Binary/Programmer calculator engine using BigInteger.
 * Supports 8/16/32/64-bit word sizes, signed (two's-complement) & unsigned modes,
 * arithmetic (+, -, ×, ÷, mod), and bitwise (AND, OR, XOR, NOT, NAND, NOR, <<, >>) operations.
 */
class BinaryCalculatorEngine {

    fun parseInput(
        rawInput: String,
        base: NumberBase,
        wordSize: WordSize,
        signed: Boolean
    ): BinaryEvalResult {
        val cleaned = rawInput.trim().uppercase().replace(" ", "")
        if (cleaned.isEmpty() || cleaned == "-") {
            return BinaryEvalResult.Success(
                BigInteger.ZERO,
                formatAllBases(BigInteger.ZERO, wordSize, signed)
            )
        }

        val parsed = try {
            BigInteger(cleaned, base.radix)
        } catch (_: NumberFormatException) {
            return BinaryEvalResult.Failure(BinaryError.INVALID_INPUT)
        }

        if (!isInRange(parsed, wordSize, signed, base)) {
            return BinaryEvalResult.Failure(BinaryError.OVERFLOW)
        }

        val masked = maskToWordSize(parsed, wordSize)
        return BinaryEvalResult.Success(masked, formatAllBases(masked, wordSize, signed))
    }

    fun applyNot(
        unsignedValue: BigInteger,
        wordSize: WordSize,
        signed: Boolean
    ): BinaryEvalResult {
        val mask = wordMask(wordSize)
        val result = unsignedValue.xor(mask).and(mask)
        return BinaryEvalResult.Success(result, formatAllBases(result, wordSize, signed))
    }

    fun toggleSign(
        unsignedValue: BigInteger,
        wordSize: WordSize,
        signed: Boolean
    ): BinaryEvalResult {
        val signedVal = toSigned(unsignedValue, wordSize)
        val negated = signedVal.negate()
        if (signed) {
            val min = minSigned(wordSize)
            val max = maxSigned(wordSize)
            if (negated < min || negated > max) {
                return BinaryEvalResult.Failure(BinaryError.OVERFLOW)
            }
        }
        val masked = maskToWordSize(negated, wordSize)
        return BinaryEvalResult.Success(masked, formatAllBases(masked, wordSize, signed))
    }

    fun evaluateBinaryOp(
        leftUnsigned: BigInteger,
        rightUnsigned: BigInteger,
        op: BinaryOperation,
        wordSize: WordSize,
        signed: Boolean
    ): BinaryEvalResult {
        val mask = wordMask(wordSize)
        val a = if (signed && !op.isBitwise) toSigned(leftUnsigned, wordSize) else leftUnsigned.and(mask)
        val b = if (signed && !op.isBitwise) toSigned(rightUnsigned, wordSize) else rightUnsigned.and(mask)

        val rawResult = when (op) {
            BinaryOperation.ADD -> a.add(b)
            BinaryOperation.SUB -> a.subtract(b)
            BinaryOperation.MUL -> a.multiply(b)
            BinaryOperation.DIV -> {
                if (b == BigInteger.ZERO) return BinaryEvalResult.Failure(BinaryError.DIVISION_BY_ZERO)
                a.divide(b)
            }
            BinaryOperation.MOD -> {
                if (b == BigInteger.ZERO) return BinaryEvalResult.Failure(BinaryError.DIVISION_BY_ZERO)
                a.remainder(b)
            }
            BinaryOperation.AND -> leftUnsigned.and(rightUnsigned).and(mask)
            BinaryOperation.OR -> leftUnsigned.or(rightUnsigned).and(mask)
            BinaryOperation.XOR -> leftUnsigned.xor(rightUnsigned).and(mask)
            BinaryOperation.NAND -> leftUnsigned.and(rightUnsigned).xor(mask).and(mask)
            BinaryOperation.NOR -> leftUnsigned.or(rightUnsigned).xor(mask).and(mask)
            BinaryOperation.SHL -> {
                val shift = toSigned(rightUnsigned, wordSize)
                if (shift < BigInteger.ZERO) return BinaryEvalResult.Failure(BinaryError.NEGATIVE_SHIFT)
                if (shift >= BigInteger.valueOf(wordSize.bits.toLong())) {
                    BigInteger.ZERO
                } else {
                    leftUnsigned.shiftLeft(shift.toInt()).and(mask)
                }
            }
            BinaryOperation.SHR -> {
                val shift = toSigned(rightUnsigned, wordSize)
                if (shift < BigInteger.ZERO) return BinaryEvalResult.Failure(BinaryError.NEGATIVE_SHIFT)
                if (shift >= BigInteger.valueOf(wordSize.bits.toLong())) {
                    if (signed && isNegativeBitSet(leftUnsigned, wordSize)) mask else BigInteger.ZERO
                } else if (signed) {
                    toSigned(leftUnsigned, wordSize).shiftRight(shift.toInt()).and(mask)
                } else {
                    leftUnsigned.shiftRight(shift.toInt()).and(mask)
                }
            }
        }

        val finalMasked = rawResult.and(mask)
        return BinaryEvalResult.Success(finalMasked, formatAllBases(finalMasked, wordSize, signed))
    }

    fun formatAllBases(
        unsignedMasked: BigInteger,
        wordSize: WordSize,
        signed: Boolean
    ): BaseRepresentations {
        val masked = unsignedMasked.and(wordMask(wordSize))
        val decValue = if (signed) toSigned(masked, wordSize) else masked

        val rawBin = masked.toString(2)
        val groupedBin = rawBin.reversed().chunked(4).joinToString(" ").reversed()

        val rawHex = masked.toString(16).uppercase()
        val groupedHex = rawHex.reversed().chunked(4).joinToString(" ").reversed()

        val rawOct = masked.toString(8)

        return BaseRepresentations(
            bin = groupedBin,
            oct = rawOct,
            dec = decValue.toString(10),
            hex = groupedHex
        )
    }

    fun toRawStringForBase(
        unsignedMasked: BigInteger,
        base: NumberBase,
        wordSize: WordSize,
        signed: Boolean
    ): String {
        val masked = unsignedMasked.and(wordMask(wordSize))
        return when (base) {
            NumberBase.BIN -> masked.toString(2)
            NumberBase.OCT -> masked.toString(8)
            NumberBase.DEC -> if (signed) toSigned(masked, wordSize).toString(10) else masked.toString(10)
            NumberBase.HEX -> masked.toString(16).uppercase()
        }
    }

    fun isInRange(
        value: BigInteger,
        wordSize: WordSize,
        signed: Boolean,
        base: NumberBase
    ): Boolean {
        return if (base == NumberBase.DEC && signed) {
            value >= minSigned(wordSize) && value <= maxSigned(wordSize)
        } else {
            value >= BigInteger.ZERO && value <= wordMask(wordSize)
        }
    }

    fun maskToWordSize(value: BigInteger, wordSize: WordSize): BigInteger =
        value.and(wordMask(wordSize))

    private fun wordMask(wordSize: WordSize): BigInteger =
        BigInteger.ONE.shiftLeft(wordSize.bits).subtract(BigInteger.ONE)

    private fun minSigned(wordSize: WordSize): BigInteger =
        BigInteger.ONE.shiftLeft(wordSize.bits - 1).negate()

    private fun maxSigned(wordSize: WordSize): BigInteger =
        BigInteger.ONE.shiftLeft(wordSize.bits - 1).subtract(BigInteger.ONE)

    private fun isNegativeBitSet(unsignedMasked: BigInteger, wordSize: WordSize): Boolean =
        unsignedMasked.testBit(wordSize.bits - 1)

    fun toSigned(unsignedMasked: BigInteger, wordSize: WordSize): BigInteger {
        val masked = unsignedMasked.and(wordMask(wordSize))
        return if (isNegativeBitSet(masked, wordSize)) {
            masked.subtract(BigInteger.ONE.shiftLeft(wordSize.bits))
        } else {
            masked
        }
    }
}
