package io.github.danielyatacoblas.fortin.core.security

import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.security.attestation.AuthorizationList
import io.github.danielyatacoblas.fortin.core.security.attestation.DerException
import io.github.danielyatacoblas.fortin.core.security.attestation.DerReader
import io.github.danielyatacoblas.fortin.core.security.attestation.KeyDescriptionParser
import io.github.danielyatacoblas.fortin.core.security.attestation.VerifiedBootState
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.math.BigInteger

class KeyDescriptionParserTest {

    // --- minimal DER writer, test only ---
    private fun tlv(tagClass: Int, constructed: Boolean, tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        val head = (tagClass shl 6) or (if (constructed) 0x20 else 0)
        if (tag < 31) {
            out.write(head or tag)
        } else {
            out.write(head or 0x1F)
            val groups = mutableListOf<Int>()
            var t = tag
            do {
                groups.add(0, t and 0x7F)
                t = t shr 7
            } while (t > 0)
            groups.forEachIndexed { i, g -> out.write(if (i < groups.lastIndex) g or 0x80 else g) }
        }
        if (content.size < 128) {
            out.write(content.size)
        } else {
            val len = BigInteger.valueOf(content.size.toLong()).toByteArray().dropWhile { it == 0.toByte() }
            out.write(0x80 or len.size)
            len.forEach { out.write(it.toInt()) }
        }
        out.write(content)
        return out.toByteArray()
    }

    private fun seq(vararg items: ByteArray) = tlv(0, true, 16, items.fold(ByteArray(0)) { a, b -> a + b })
    private fun set(vararg items: ByteArray) = tlv(0, true, 17, items.fold(ByteArray(0)) { a, b -> a + b })
    private fun int(v: Long) = tlv(0, false, 2, BigInteger.valueOf(v).toByteArray())
    private fun enum(v: Int) = tlv(0, false, 10, BigInteger.valueOf(v.toLong()).toByteArray())
    private fun octets(v: ByteArray) = tlv(0, false, 4, v)
    private fun bool(v: Boolean) = tlv(0, false, 1, byteArrayOf(if (v) 0xFF.toByte() else 0))
    private fun explicit(tag: Int, inner: ByteArray) = tlv(2, true, tag, inner)

    private val challenge = ByteArray(32) { (it * 7).toByte() }

    private fun sampleKeyDescription(): ByteArray {
        val hardware = seq(
            explicit(1, set(int(2), int(3))), // purposes SIGN, VERIFY
            explicit(2, int(3)), // EC
            explicit(3, int(256)),
            explicit(10, int(1)), // P-256
            explicit(504, int(3)),
            explicit(702, int(0)),
            explicit(704, seq(octets(ByteArray(32) { 1 }), bool(true), enum(0), octets(ByteArray(32)))),
            explicit(705, int(160000)),
            explicit(706, int(202611)),
            explicit(718, int(20261105)),
            explicit(9999, int(42)), // unknown future tag: must be skipped
        )
        val software = seq(explicit(701, int(1_765_000_000_000)))
        return seq(
            int(300),
            enum(2),
            int(300),
            enum(2),
            octets(challenge),
            octets(ByteArray(0)),
            software,
            hardware,
        )
    }

    @Test
    fun `parses a StrongBox key description`() {
        val parsed = KeyDescriptionParser.parse(sampleKeyDescription())
        assertThat(parsed.attestationVersion).isEqualTo(300)
        assertThat(parsed.attestationSecurityLevel).isEqualTo(KeySecurityLevel.STRONGBOX)
        assertThat(parsed.keyMintSecurityLevel).isEqualTo(KeySecurityLevel.STRONGBOX)
        assertThat(parsed.challenge).isEqualTo(challenge)
        with(parsed.hardwareEnforced) {
            assertThat(purposes).containsExactly(2, 3)
            assertThat(algorithm).isEqualTo(AuthorizationList.ALGORITHM_EC)
            assertThat(keySize).isEqualTo(256)
            assertThat(origin).isEqualTo(AuthorizationList.ORIGIN_GENERATED)
            assertThat(vendorPatchLevel).isEqualTo(20261105)
        }
        assertThat(parsed.osVersion).isEqualTo(160000)
        assertThat(parsed.osPatchLevel).isEqualTo(202611)
        assertThat(parsed.rootOfTrust!!.deviceLocked).isTrue()
        assertThat(parsed.rootOfTrust!!.verifiedBootState).isEqualTo(VerifiedBootState.VERIFIED)
    }

    @Test
    fun `parses the octet string wrapper returned by getExtensionValue`() {
        val wrapped = octets(sampleKeyDescription())
        assertThat(KeyDescriptionParser.parseExtension(wrapped).attestationVersion).isEqualTo(300)
    }

    @Test
    fun `high tag numbers decode`() {
        val element = DerReader(explicit(704, int(1))).read()
        assertThat(element.tagNumber).isEqualTo(704)
        assertThat(element.tagClass).isEqualTo(2)
    }

    @Test
    fun `long form lengths decode`() {
        val big = octets(ByteArray(300) { 9 })
        assertThat(DerReader(big).read().asOctets()).hasLength(300)
    }

    @Test
    fun `truncated or malformed input fails cleanly`() {
        val full = sampleKeyDescription()
        assertThrows(DerException::class.java) { KeyDescriptionParser.parse(full.copyOf(full.size - 5)) }
        assertThrows(DerException::class.java) { KeyDescriptionParser.parse(seq(int(1), int(2))) }
        assertThrows(DerException::class.java) { DerReader(byteArrayOf(0x30, 0x80.toByte())).read() }
    }

    @Test
    fun `security level mapping`() {
        assertThat(KeyDescriptionParser.securityLevel(0)).isEqualTo(KeySecurityLevel.SOFTWARE)
        assertThat(KeyDescriptionParser.securityLevel(1)).isEqualTo(KeySecurityLevel.TEE)
        assertThat(KeyDescriptionParser.securityLevel(7)).isEqualTo(KeySecurityLevel.UNKNOWN)
    }

    @Test
    fun `oversized integers are rejected instead of truncated`() {
        val huge = DerReader(int(Long.MAX_VALUE).let { tlv(0, false, 2, byteArrayOf(1) + ByteArray(8)) }).read()
        assertThrows(DerException::class.java) { huge.asLong() }
        assertThrows(DerException::class.java) { DerReader(int(1L shl 40)).read().asInt() }
        assertThat(DerReader(int(-5)).read().asInt()).isEqualTo(-5)
    }
}
