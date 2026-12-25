package com.alea.trng.core

import kotlin.math.ln

enum class PassphraseLang(val labelUk: String) {
    UK("Українська"),
    EN("English")
}

class CryptoGenerators(private val trng: TrngEngine) {

    companion object {
        private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
        private const val DIGITS = "0123456789"
        private const val SYMBOLS = "!@#$%^&*()-_=+[]{}:;,.?/"
        private val AMBIGUOUS = setOf('0', 'O', 'o', '1', 'l', 'I')
        private const val BASE64_TABLE =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    }

    fun buildAlphabet(
        useUpper: Boolean,
        useLower: Boolean,
        useDigits: Boolean,
        useSymbols: Boolean,
        excludeAmbiguous: Boolean
    ): String {
        val raw = buildString {
            if (useUpper) append(UPPER)
            if (useLower) append(LOWER)
            if (useDigits) append(DIGITS)
            if (useSymbols) append(SYMBOLS)
        }
        val base = raw.ifEmpty { LOWER }
        return if (excludeAmbiguous) {
            base.filterNot { it in AMBIGUOUS }.ifEmpty { base }
        } else {
            base
        }
    }

    fun generatePassword(
        length: Int,
        useUpper: Boolean = true,
        useLower: Boolean = true,
        useDigits: Boolean = true,
        useSymbols: Boolean = true,
        excludeAmbiguous: Boolean = false
    ): String {
        require(length >= 1) { "length must be >= 1" }
        val groups = mutableListOf<String>()
        fun filtered(s: String): String =
            if (excludeAmbiguous) s.filterNot { it in AMBIGUOUS }.ifEmpty { s } else s

        if (useUpper) groups.add(filtered(UPPER))
        if (useLower) groups.add(filtered(LOWER))
        if (useDigits) groups.add(filtered(DIGITS))
        if (useSymbols) groups.add(filtered(SYMBOLS))
        if (groups.isEmpty()) groups.add(filtered(LOWER))

        val alphabet = groups.joinToString("")
        val chars = MutableList(length) { ' ' }

        // Ensure at least one char from each selected group if length allows
        val guaranteed = minOf(length, groups.size)
        for (i in 0 until guaranteed) {
            val g = groups[i]
            chars[i] = g[trng.nextInt(g.length)]
        }
        for (i in guaranteed until length) {
            chars[i] = alphabet[trng.nextInt(alphabet.length)]
        }
        trng.shuffle(chars)
        return chars.joinToString("")
    }

    fun calculatePasswordEntropyBits(
        length: Int,
        useUpper: Boolean,
        useLower: Boolean,
        useDigits: Boolean,
        useSymbols: Boolean,
        excludeAmbiguous: Boolean
    ): Int {
        val alphabet = buildAlphabet(useUpper, useLower, useDigits, useSymbols, excludeAmbiguous)
        if (alphabet.isEmpty() || length <= 0) return 0
        val bitsPerChar = ln(alphabet.length.toDouble()) / ln(2.0)
        return (length * bitsPerChar).toInt()
    }

    fun generatePassphrase(
        wordCount: Int,
        lang: PassphraseLang = PassphraseLang.UK,
        separator: String = "-",
        capitalize: Boolean = false,
        appendDigit: Boolean = false
    ): String {
        require(wordCount >= 1) { "wordCount must be >= 1" }
        val dict = when (lang) {
            PassphraseLang.UK -> DicewareWords.UK_512
            PassphraseLang.EN -> DicewareWords.EN_512
        }
        val words = MutableList(wordCount) {
            val raw = dict[trng.nextInt(dict.size)]
            if (capitalize && raw.isNotEmpty()) {
                raw.replaceFirstChar { it.uppercaseChar() }
            } else {
                raw
            }
        }
        if (appendDigit) {
            val targetIdx = trng.nextInt(wordCount)
            val digit = trng.nextInt(10)
            words[targetIdx] = "${words[targetIdx]}$digit"
        }
        return words.joinToString(separator)
    }

    fun calculatePassphraseEntropyBits(
        wordCount: Int,
        lang: PassphraseLang = PassphraseLang.UK,
        capitalize: Boolean = false,
        appendDigit: Boolean = false
    ): Int {
        if (wordCount <= 0) return 0
        val dictSize = when (lang) {
            PassphraseLang.UK -> DicewareWords.UK_512.size
            PassphraseLang.EN -> DicewareWords.EN_512.size
        }
        var bits = wordCount * (ln(dictSize.toDouble()) / ln(2.0))
        if (appendDigit) {
            bits += ln((10 * wordCount).toDouble()) / ln(2.0)
        }
        // Capitalizing deterministically adds 0 bits of entropy; kept strictly honest.
        return bits.toInt()
    }

    fun generatePin(
        length: Int,
        avoidRepeatsAndSeq: Boolean = false
    ): String {
        require(length >= 1) { "length must be >= 1" }
        if (!avoidRepeatsAndSeq) {
            return buildString(length) {
                repeat(length) { append(trng.nextInt(10)) }
            }
        }
        val digits = IntArray(length)
        for (i in 0 until length) {
            while (true) {
                val d = trng.nextInt(10)
                if (i >= 1 && d == digits[i - 1]) continue
                if (i >= 2) {
                    val d1 = digits[i - 1] - digits[i - 2]
                    val d2 = d - digits[i - 1]
                    if ((d1 == 1 && d2 == 1) || (d1 == -1 && d2 == -1)) continue
                }
                digits[i] = d
                break
            }
        }
        return digits.joinToString("")
    }

    fun calculatePinEntropyBits(
        length: Int,
        avoidRepeatsAndSeq: Boolean = false
    ): Int {
        if (length <= 0) return 0
        val total = if (!avoidRepeatsAndSeq) {
            length * (ln(10.0) / ln(2.0))
        } else {
            // Exact lower bound: 10 choices first, 9 second, ~8.8 avg afterwards
            var bits = ln(10.0) / ln(2.0)
            if (length >= 2) bits += ln(9.0) / ln(2.0)
            if (length >= 3) bits += (length - 2) * (ln(8.75) / ln(2.0))
            bits
        }
        return total.toInt()
    }

    fun generateHexKey(bitLength: Int): String {
        require(bitLength > 0 && bitLength % 8 == 0) { "bitLength must be positive multiple of 8" }
        val bytes = trng.nextBytes(bitLength / 8)
        return bytes.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    }

    fun generateUuidV4(): String {
        val b = trng.nextBytes(16)
        b[6] = ((b[6].toInt() and 0x0F) or 0x40).toByte() // version 4
        b[8] = ((b[8].toInt() and 0x3F) or 0x80).toByte() // RFC 4122 variant
        val hex = b.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20, 32)}"
    }

    fun generateBase64Bytes(byteCount: Int): String {
        val bytes = trng.nextBytes(byteCount)
        return encodeBase64(bytes)
    }

    fun encodeBase64(input: ByteArray): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(((input.size + 2) / 3) * 4)
        var i = 0
        while (i < input.size) {
            val b0 = input[i].toInt() and 0xFF
            val hasB1 = i + 1 < input.size
            val hasB2 = i + 2 < input.size
            val b1 = if (hasB1) input[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) input[i + 2].toInt() and 0xFF else 0

            val triple = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(BASE64_TABLE[(triple ushr 18) and 0x3F])
            sb.append(BASE64_TABLE[(triple ushr 12) and 0x3F])
            sb.append(if (hasB1) BASE64_TABLE[(triple ushr 6) and 0x3F] else '=')
            sb.append(if (hasB2) BASE64_TABLE[triple and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }
}
