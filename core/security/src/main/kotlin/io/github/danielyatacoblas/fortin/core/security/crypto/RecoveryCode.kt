package io.github.danielyatacoblas.fortin.core.security.crypto

import java.security.SecureRandom

/**
 * 24 symbols of Crockford base32 (120 bits). Shown once at onboarding, grouped in blocks of 4.
 * Input is forgiving: case, spaces, dashes and the usual look-alikes (O/0, I/L/1) are accepted.
 */
object RecoveryCode {
    const val LENGTH = 24
    private const val GROUP = 4
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private const val SYMBOL_MASK = 0x1F

    fun generate(random: SecureRandom): String {
        val bytes = ByteArray(LENGTH).also(random::nextBytes)
        // 256 is a multiple of 32, so masking 5 bits keeps symbols uniform.
        return String(CharArray(LENGTH) { ALPHABET[bytes[it].toInt() and SYMBOL_MASK] }).also { bytes.fill(0) }
    }

    fun format(code: String): String = normalize(code).orEmpty().chunked(GROUP).joinToString("-")

    /** Canonical form, or null when the input cannot be a recovery code. */
    fun normalize(input: String): String? {
        val cleaned = buildString {
            input.uppercase().forEach { c ->
                when (c) {
                    ' ', '-' -> Unit
                    'O' -> append('0')
                    'I', 'L' -> append('1')
                    else -> append(c)
                }
            }
        }
        return cleaned.takeIf { it.length == LENGTH && it.all(ALPHABET::contains) }
    }
}
