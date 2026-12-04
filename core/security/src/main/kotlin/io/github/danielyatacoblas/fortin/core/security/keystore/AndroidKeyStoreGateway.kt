package io.github.danielyatacoblas.fortin.core.security.keystore

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import java.security.InvalidKeyException
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.Signature
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec

class AndroidKeyStoreGateway(context: Context) : KeyStoreGateway {

    override val hasStrongBox: Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)

    private val keyStore: KeyStore by lazy { KeyStore.getInstance(PROVIDER).apply { load(null) } }

    override fun createVaultKey(): KeyCreation = withStrongBoxFallback { strongBox ->
        val spec = KeyGenParameterSpec.Builder(
            KeyAlias.VAULT.alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(AES_KEY_BITS)
            .setUserAuthenticationRequired(true)
            .setUserAuthenticationParameters(0, AUTHENTICATORS)
            .setInvalidatedByBiometricEnrollment(true)
            .setIsStrongBoxBacked(strongBox)
            .build()
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).run {
            init(spec)
            generateKey()
        }
        describe(KeyAlias.VAULT)?.level ?: KeySecurityLevel.UNKNOWN
    }

    override fun vaultEncryptCipher(): Cipher = guardInvalidation {
        Cipher.getInstance(AES_GCM).apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
    }

    override fun vaultDecryptCipher(iv: ByteArray): Cipher = guardInvalidation {
        Cipher.getInstance(AES_GCM).apply { init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(GCM_TAG_BITS, iv)) }
    }

    override fun createActionKey(attestationChallenge: ByteArray): KeyCreation = withStrongBoxFallback { strongBox ->
        val spec = KeyGenParameterSpec.Builder(
            KeyAlias.ACTION.alias,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY,
        )
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setUserAuthenticationRequired(true)
            .setUserAuthenticationParameters(0, AUTHENTICATORS)
            .setInvalidatedByBiometricEnrollment(true)
            .setAttestationChallenge(attestationChallenge)
            .setIsStrongBoxBacked(strongBox)
            .build()
        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, PROVIDER).run {
            initialize(spec)
            generateKeyPair()
        }
        describe(KeyAlias.ACTION)?.level ?: KeySecurityLevel.UNKNOWN
    }

    override fun createProbeKey(attestationChallenge: ByteArray): KeyCreation = withStrongBoxFallback { strongBox ->
        val spec = KeyGenParameterSpec.Builder(KeyAlias.PROBE.alias, KeyProperties.PURPOSE_SIGN)
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setAttestationChallenge(attestationChallenge)
            .setIsStrongBoxBacked(strongBox)
            .build()
        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, PROVIDER).run {
            initialize(spec)
            generateKeyPair()
        }
        describe(KeyAlias.PROBE)?.level ?: KeySecurityLevel.UNKNOWN
    }

    override fun probeCertificateChain(): List<X509Certificate> =
        keyStore.getCertificateChain(KeyAlias.PROBE.alias)?.filterIsInstance<X509Certificate>().orEmpty()

    override fun actionSigner(): Signature = guardInvalidation {
        val key = keyStore.getKey(
            KeyAlias.ACTION.alias,
            null,
        ) as? PrivateKey ?: throw KeyMissingException(KeyAlias.ACTION)
        Signature.getInstance(SIGNATURE_ALG).apply { initSign(key) }
    }

    override fun actionVerifier(): Signature {
        val cert = keyStore.getCertificate(KeyAlias.ACTION.alias) ?: throw KeyMissingException(KeyAlias.ACTION)
        return Signature.getInstance(SIGNATURE_ALG).apply { initVerify(cert.publicKey) }
    }

    override fun actionCertificateChain(): List<X509Certificate> =
        keyStore.getCertificateChain(KeyAlias.ACTION.alias)?.filterIsInstance<X509Certificate>().orEmpty()

    override fun describe(alias: KeyAlias): KeyDescriptor? {
        val key = keyStore.getKey(alias.alias, null) ?: return null
        val info: KeyInfo = when (key) {
            is SecretKey -> SecretKeyFactory.getInstance(
                key.algorithm,
                PROVIDER,
            ).getKeySpec(key, KeyInfo::class.java) as KeyInfo

            is PrivateKey -> KeyFactory.getInstance(key.algorithm, PROVIDER).getKeySpec(key, KeyInfo::class.java)

            else -> return null
        }
        return KeyDescriptor(
            alias = alias,
            level = info.level(),
            algorithm = key.algorithm,
            keySize = info.keySize,
            userAuthRequired = info.isUserAuthenticationRequired,
            invalidatedByBiometricEnrollment = info.isInvalidatedByBiometricEnrollment,
        )
    }

    override fun deleteAll() {
        KeyAlias.entries.forEach { if (keyStore.containsAlias(it.alias)) keyStore.deleteEntry(it.alias) }
    }

    private fun secretKey(): SecretKey =
        keyStore.getKey(KeyAlias.VAULT.alias, null) as? SecretKey ?: throw KeyMissingException(KeyAlias.VAULT)

    @Suppress("DEPRECATION")
    private fun KeyInfo.level(): KeySecurityLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        when (securityLevel) {
            KeyProperties.SECURITY_LEVEL_STRONGBOX -> KeySecurityLevel.STRONGBOX
            KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT -> KeySecurityLevel.TEE
            KeyProperties.SECURITY_LEVEL_SOFTWARE -> KeySecurityLevel.SOFTWARE
            else -> KeySecurityLevel.UNKNOWN
        }
    } else if (isInsideSecureHardware) {
        KeySecurityLevel.TEE
    } else {
        KeySecurityLevel.SOFTWARE
    }

    /** StrongBox first; the Keystore docs say to regenerate without it on StrongBoxUnavailableException. */
    private inline fun withStrongBoxFallback(generate: (strongBox: Boolean) -> KeySecurityLevel): KeyCreation {
        if (hasStrongBox) {
            try {
                return KeyCreation(generate(true), strongBoxFallback = false)
            } catch (_: StrongBoxUnavailableException) {
                // Fall through to TEE.
            }
        }
        return try {
            KeyCreation(generate(false), strongBoxFallback = hasStrongBox)
        } catch (e: IllegalStateException) {
            // Thrown when auth-bound keys are requested without a secure lock screen.
            throw NoSecureLockScreenException(e)
        }
    }

    private inline fun <T> guardInvalidation(block: () -> T): T = try {
        block()
    } catch (e: KeyPermanentlyInvalidatedException) {
        throw KeyInvalidatedException(e)
    } catch (e: InvalidKeyException) {
        // Some OEMs surface invalidation as a plain InvalidKeyException.
        throw KeyInvalidatedException(e)
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val AES_GCM = "AES/GCM/NoPadding"
        const val SIGNATURE_ALG = "SHA256withECDSA"
        const val AES_KEY_BITS = 256
        const val GCM_TAG_BITS = 128
        const val AUTHENTICATORS = KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL
    }
}
