package io.github.danielyatacoblas.fortin.core.security.attestation

import java.math.BigInteger

class DerException(message: String) : Exception(message)

/** One DER TLV. Only what key attestation needs: no indefinite lengths, no BER. */
class DerElement(val tagClass: Int, val constructed: Boolean, val tagNumber: Int, val content: ByteArray) {

    fun children(): List<DerElement> {
        if (!constructed) throw DerException("Primitive element has no children")
        return DerReader(content).readAll()
    }

    fun asInteger(): BigInteger {
        expectUniversal(TAG_INTEGER, TAG_ENUMERATED)
        if (content.isEmpty()) throw DerException("Empty INTEGER")
        return BigInteger(content)
    }

    // BigInteger#longValueExact/intValueExact need API 31; minSdk is 30.
    fun asLong(): Long {
        val value = asInteger()
        if (value.bitLength() >= Long.SIZE_BITS) throw DerException("INTEGER does not fit in a Long")
        return value.toLong()
    }

    fun asInt(): Int {
        val value = asInteger()
        if (value.bitLength() >= Int.SIZE_BITS) throw DerException("INTEGER does not fit in an Int")
        return value.toInt()
    }

    fun asBoolean(): Boolean {
        expectUniversal(TAG_BOOLEAN)
        if (content.size != 1) throw DerException("Bad BOOLEAN")
        return content[0] != 0.toByte()
    }

    fun asOctets(): ByteArray {
        expectUniversal(TAG_OCTET_STRING)
        return content
    }

    /** `[n] EXPLICIT X` wraps exactly one element. */
    fun unwrapExplicit(): DerElement = children().singleOrNull() ?: throw DerException(
        "Explicit tag must wrap one element",
    )

    private fun expectUniversal(vararg tags: Int) {
        if (tagClass != CLASS_UNIVERSAL || tagNumber !in tags) {
            throw DerException("Expected universal ${tags.toList()}, got class $tagClass tag $tagNumber")
        }
    }

    companion object {
        const val CLASS_UNIVERSAL = 0
        const val CLASS_CONTEXT = 2
        const val TAG_BOOLEAN = 1
        const val TAG_INTEGER = 2
        const val TAG_OCTET_STRING = 4
        const val TAG_NULL = 5
        const val TAG_ENUMERATED = 10
        const val TAG_SEQUENCE = 16
        const val TAG_SET = 17
    }
}

class DerReader(private val bytes: ByteArray) {
    private var pos = 0

    fun hasMore(): Boolean = pos < bytes.size

    fun readAll(): List<DerElement> = buildList { while (hasMore()) add(read()) }

    fun read(): DerElement {
        val first = next()
        val tagClass = (first shr CLASS_SHIFT) and CLASS_MASK
        val constructed = (first and CONSTRUCTED_BIT) != 0
        var tagNumber = first and LOW_TAG_MASK
        if (tagNumber == LOW_TAG_MASK) {
            // High tag number form: base-128, MSB set on all but the last byte (e.g. [704]).
            tagNumber = 0
            var octets = 0
            do {
                val b = next()
                tagNumber = (tagNumber shl BASE128_SHIFT) or (b and BASE128_MASK)
                if (++octets > MAX_TAG_OCTETS) throw DerException("Tag too long")
            } while (b and CONTINUATION_BIT != 0)
        }
        val length = readLength()
        if (length > bytes.size - pos) throw DerException("Length $length overruns buffer")
        val content = bytes.copyOfRange(pos, pos + length)
        pos += length
        return DerElement(tagClass, constructed, tagNumber, content)
    }

    private fun readLength(): Int {
        val first = next()
        if (first and CONTINUATION_BIT == 0) return first
        val count = first and BASE128_MASK
        if (count == 0) throw DerException("Indefinite length not allowed in DER")
        if (count > Int.SIZE_BYTES - 1) throw DerException("Length too large")
        var length = 0
        repeat(count) { length = (length shl Byte.SIZE_BITS) or next() }
        return length
    }

    private fun next(): Int {
        if (pos >= bytes.size) throw DerException("Unexpected end of data")
        return bytes[pos++].toInt() and BYTE_MASK
    }

    private companion object {
        const val CLASS_SHIFT = 6
        const val CLASS_MASK = 0x03
        const val CONSTRUCTED_BIT = 0x20
        const val LOW_TAG_MASK = 0x1F
        const val CONTINUATION_BIT = 0x80
        const val BASE128_MASK = 0x7F
        const val BASE128_SHIFT = 7
        const val MAX_TAG_OCTETS = 4
        const val BYTE_MASK = 0xFF
    }
}
