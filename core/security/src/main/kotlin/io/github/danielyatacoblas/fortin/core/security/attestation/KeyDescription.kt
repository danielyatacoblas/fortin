package io.github.danielyatacoblas.fortin.core.security.attestation

import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel

enum class VerifiedBootState { VERIFIED, SELF_SIGNED, UNVERIFIED, FAILED, UNKNOWN }

data class RootOfTrust(
    val verifiedBootKey: ByteArray,
    val deviceLocked: Boolean,
    val verifiedBootState: VerifiedBootState,
) {
    override fun equals(other: Any?): Boolean = other is RootOfTrust &&
        verifiedBootKey.contentEquals(other.verifiedBootKey) &&
        deviceLocked == other.deviceLocked &&
        verifiedBootState == other.verifiedBootState

    override fun hashCode(): Int = (verifiedBootKey.contentHashCode() * 31 + deviceLocked.hashCode()) * 31 +
        verifiedBootState.hashCode()
}

/** The subset of the KeyMint AuthorizationList that the Hardware screen shows. */
data class AuthorizationList(
    val purposes: Set<Int> = emptySet(),
    val algorithm: Int? = null,
    val keySize: Int? = null,
    val ecCurve: Int? = null,
    val noAuthRequired: Boolean = false,
    val userAuthType: Long? = null,
    val origin: Int? = null,
    val rootOfTrust: RootOfTrust? = null,
    val osVersion: Int? = null,
    val osPatchLevel: Int? = null,
    val vendorPatchLevel: Int? = null,
    val bootPatchLevel: Int? = null,
) {
    companion object {
        const val ALGORITHM_EC = 3
        const val ALGORITHM_AES = 32
        const val ORIGIN_GENERATED = 0
    }
}

data class KeyDescription(
    val attestationVersion: Int,
    val attestationSecurityLevel: KeySecurityLevel,
    val keyMintVersion: Int,
    val keyMintSecurityLevel: KeySecurityLevel,
    val challenge: ByteArray,
    val softwareEnforced: AuthorizationList,
    val hardwareEnforced: AuthorizationList,
) {
    /** Hardware list first: it is what the secure environment vouches for. */
    val rootOfTrust: RootOfTrust? get() = hardwareEnforced.rootOfTrust ?: softwareEnforced.rootOfTrust
    val osVersion: Int? get() = hardwareEnforced.osVersion ?: softwareEnforced.osVersion
    val osPatchLevel: Int? get() = hardwareEnforced.osPatchLevel ?: softwareEnforced.osPatchLevel

    override fun equals(other: Any?): Boolean = other is KeyDescription &&
        attestationVersion == other.attestationVersion &&
        attestationSecurityLevel == other.attestationSecurityLevel &&
        keyMintVersion == other.keyMintVersion &&
        keyMintSecurityLevel == other.keyMintSecurityLevel &&
        challenge.contentEquals(other.challenge) &&
        softwareEnforced == other.softwareEnforced &&
        hardwareEnforced == other.hardwareEnforced

    override fun hashCode(): Int = challenge.contentHashCode() * 31 + attestationVersion
}
