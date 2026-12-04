package io.github.danielyatacoblas.fortin.core.security.attestation

import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel

/**
 * Parses the Android key attestation extension (OID 1.3.6.1.4.1.11129.2.1.17).
 * Schema: https://source.android.com/docs/security/features/keystore/attestation
 * Unknown tags are skipped so newer KeyMint versions still parse.
 */
object KeyDescriptionParser {
    const val OID = "1.3.6.1.4.1.11129.2.1.17"

    private const val TAG_PURPOSE = 1
    private const val TAG_ALGORITHM = 2
    private const val TAG_KEY_SIZE = 3
    private const val TAG_EC_CURVE = 10
    private const val TAG_NO_AUTH_REQUIRED = 503
    private const val TAG_USER_AUTH_TYPE = 504
    private const val TAG_ORIGIN = 702
    private const val TAG_ROOT_OF_TRUST = 704
    private const val TAG_OS_VERSION = 705
    private const val TAG_OS_PATCH_LEVEL = 706
    private const val TAG_VENDOR_PATCH_LEVEL = 718
    private const val TAG_BOOT_PATCH_LEVEL = 719
    private const val KEY_DESCRIPTION_MIN_FIELDS = 8
    private const val KD_ATTESTATION_VERSION = 0
    private const val KD_ATTESTATION_LEVEL = 1
    private const val KD_KEYMINT_VERSION = 2
    private const val KD_KEYMINT_LEVEL = 3
    private const val KD_CHALLENGE = 4
    private const val KD_SOFTWARE_ENFORCED = 6
    private const val KD_HARDWARE_ENFORCED = 7
    private const val ROOT_OF_TRUST_MIN_FIELDS = 3
    private const val LEVEL_SOFTWARE = 0
    private const val LEVEL_TEE = 1
    private const val LEVEL_STRONGBOX = 2
    private const val BOOT_VERIFIED = 0
    private const val BOOT_SELF_SIGNED = 1
    private const val BOOT_UNVERIFIED = 2
    private const val BOOT_FAILED = 3

    /** [extensionValue] is what X509Certificate#getExtensionValue returns: an OCTET STRING wrapper. */
    fun parseExtension(extensionValue: ByteArray): KeyDescription =
        parse(DerReader(extensionValue).read().asOctets())

    fun parse(keyDescription: ByteArray): KeyDescription {
        val fields = DerReader(keyDescription).read().children()
        if (fields.size < KEY_DESCRIPTION_MIN_FIELDS) throw DerException("KeyDescription too short: ${fields.size}")
        return KeyDescription(
            attestationVersion = fields[KD_ATTESTATION_VERSION].asInt(),
            attestationSecurityLevel = securityLevel(fields[KD_ATTESTATION_LEVEL].asInt()),
            keyMintVersion = fields[KD_KEYMINT_VERSION].asInt(),
            keyMintSecurityLevel = securityLevel(fields[KD_KEYMINT_LEVEL].asInt()),
            challenge = fields[KD_CHALLENGE].asOctets(),
            // uniqueId (index 5) is intentionally ignored.
            softwareEnforced = authorizationList(fields[KD_SOFTWARE_ENFORCED]),
            hardwareEnforced = authorizationList(fields[KD_HARDWARE_ENFORCED]),
        )
    }

    fun securityLevel(value: Int): KeySecurityLevel = when (value) {
        LEVEL_SOFTWARE -> KeySecurityLevel.SOFTWARE
        LEVEL_TEE -> KeySecurityLevel.TEE
        LEVEL_STRONGBOX -> KeySecurityLevel.STRONGBOX
        else -> KeySecurityLevel.UNKNOWN
    }

    private fun authorizationList(element: DerElement): AuthorizationList {
        var list = AuthorizationList()
        element.children().forEach { tagged ->
            if (tagged.tagClass != DerElement.CLASS_CONTEXT) return@forEach
            list = apply(list, tagged.tagNumber, tagged)
        }
        return list
    }

    @Suppress("CyclomaticComplexMethod")
    private fun apply(list: AuthorizationList, tag: Int, tagged: DerElement): AuthorizationList = when (tag) {
        TAG_PURPOSE -> list.copy(purposes = tagged.unwrapExplicit().children().map { it.asInt() }.toSet())
        TAG_ALGORITHM -> list.copy(algorithm = tagged.unwrapExplicit().asInt())
        TAG_KEY_SIZE -> list.copy(keySize = tagged.unwrapExplicit().asInt())
        TAG_EC_CURVE -> list.copy(ecCurve = tagged.unwrapExplicit().asInt())
        TAG_NO_AUTH_REQUIRED -> list.copy(noAuthRequired = true)
        TAG_USER_AUTH_TYPE -> list.copy(userAuthType = tagged.unwrapExplicit().asLong())
        TAG_ORIGIN -> list.copy(origin = tagged.unwrapExplicit().asInt())
        TAG_ROOT_OF_TRUST -> list.copy(rootOfTrust = rootOfTrust(tagged.unwrapExplicit()))
        TAG_OS_VERSION -> list.copy(osVersion = tagged.unwrapExplicit().asInt())
        TAG_OS_PATCH_LEVEL -> list.copy(osPatchLevel = tagged.unwrapExplicit().asInt())
        TAG_VENDOR_PATCH_LEVEL -> list.copy(vendorPatchLevel = tagged.unwrapExplicit().asInt())
        TAG_BOOT_PATCH_LEVEL -> list.copy(bootPatchLevel = tagged.unwrapExplicit().asInt())
        else -> list
    }

    private fun rootOfTrust(element: DerElement): RootOfTrust {
        val fields = element.children()
        if (fields.size < ROOT_OF_TRUST_MIN_FIELDS) throw DerException("RootOfTrust too short")
        return RootOfTrust(
            verifiedBootKey = fields[0].asOctets(),
            deviceLocked = fields[1].asBoolean(),
            verifiedBootState = when (fields[2].asInt()) {
                BOOT_VERIFIED -> VerifiedBootState.VERIFIED
                BOOT_SELF_SIGNED -> VerifiedBootState.SELF_SIGNED
                BOOT_UNVERIFIED -> VerifiedBootState.UNVERIFIED
                BOOT_FAILED -> VerifiedBootState.FAILED
                else -> VerifiedBootState.UNKNOWN
            },
        )
    }
}
