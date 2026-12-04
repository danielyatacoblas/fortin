package io.github.danielyatacoblas.fortin.core.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.security.attestation.AttestationInspector
import io.github.danielyatacoblas.fortin.core.security.keystore.AndroidKeyStoreGateway
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyAlias
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real Keystore. Needs a secure lock screen (PIN/pattern). Using the keys needs a human
 * (BiometricPrompt), so this only checks generation, levels and the attestation chain.
 * StrongBox is asserted only on devices that declare it.
 */
@RunWith(AndroidJUnit4::class)
class AndroidKeyStoreGatewayTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val gateway = AndroidKeyStoreGateway(context)

    @Before
    fun requireSecureLockScreen() {
        assumeTrue(context.getSystemService(KeyguardManager::class.java).isDeviceSecure)
    }

    @After
    fun cleanUp() = gateway.deleteAll()

    /** The emulator's KeyMint is a software implementation: levels are only asserted on real phones. */
    private val isEmulator = Build.HARDWARE == "ranchu" || Build.FINGERPRINT.contains("generic")

    @Test
    fun vaultKey_isHardwareBacked_andAuthBound() {
        val creation = gateway.createVaultKey()
        val key = gateway.describe(KeyAlias.VAULT)!!
        assertThat(key.level).isEqualTo(creation.level)
        if (!isEmulator) assertThat(key.level).isAnyOf(KeySecurityLevel.STRONGBOX, KeySecurityLevel.TEE)
        if (gateway.hasStrongBox && !creation.strongBoxFallback) assertThat(key.level).isEqualTo(KeySecurityLevel.STRONGBOX)
        assertThat(key.userAuthRequired).isTrue()
        // Keystore only binds the key to biometric enrollment when strong biometrics exist at creation.
        val biometricsEnrolled = BiometricManager.from(context)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
        if (biometricsEnrolled) assertThat(key.invalidatedByBiometricEnrollment).isTrue()
    }

    @Test
    fun actionKey_attestationChain_carriesOurChallenge() {
        val challenge = ByteArray(32) { 42 }
        gateway.createActionKey(challenge)
        val report = AttestationInspector.inspect(gateway.actionCertificateChain(), challenge)
        assertThat(report.certificates.size).isAtLeast(2)
        assertThat(report.keyDescription).isNotNull()
        assertThat(report.challengeMatches).isTrue()
        assertThat(report.chainLinksValid).isTrue()
        if (!isEmulator) assertThat(report.keyDescription!!.keyMintSecurityLevel).isNotEqualTo(KeySecurityLevel.SOFTWARE)
    }
}
