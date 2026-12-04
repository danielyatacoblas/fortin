package io.github.danielyatacoblas.fortin.core.security.auth

import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import io.github.danielyatacoblas.fortin.core.model.AuthMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import kotlin.coroutines.resume

/**
 * Tracks the resumed activity so BiometricPrompt can attach to it. Set from MainActivity.
 * Also tells the auto-lock to ignore the next trip to the background when we caused it
 * (device credential screen, system file picker).
 */
class ForegroundActivityHolder {
    private var ref: WeakReference<FragmentActivity>? = null

    @Volatile
    var externalUiInProgress: Boolean = false

    var current: FragmentActivity?
        get() = ref?.get()
        set(value) {
            ref = value?.let(::WeakReference)
        }
}

/** BiometricPrompt + CryptoObject. Allows strong biometrics or the device credential (API 30+). */
class BiometricAuthenticator(private val activityHolder: ForegroundActivityHolder) : Authenticator {

    override suspend fun authenticate(prompt: AuthPrompt, crypto: CryptoHandle): AuthResult =
        withContext(Dispatchers.Main.immediate) {
            val activity = activityHolder.current ?: return@withContext AuthResult.Error(
                NO_ACTIVITY,
                "No foreground activity",
            )
            suspendCancellableCoroutine<AuthResult> { continuation ->
                val callback = object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        val method = when (result.authenticationType) {
                            BiometricPrompt.AUTHENTICATION_RESULT_TYPE_BIOMETRIC -> AuthMethod.BIOMETRIC
                            BiometricPrompt.AUTHENTICATION_RESULT_TYPE_DEVICE_CREDENTIAL -> AuthMethod.DEVICE_CREDENTIAL
                            else -> AuthMethod.UNKNOWN
                        }
                        if (continuation.isActive) continuation.resume(AuthResult.Success(method))
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        val result = if (errorCode in CANCEL_CODES) {
                            AuthResult.Cancelled
                        } else {
                            AuthResult.Error(errorCode, errString.toString())
                        }
                        if (continuation.isActive) continuation.resume(result)
                    }
                    // onAuthenticationFailed = one rejected attempt; the system prompt stays open.
                }
                val biometricPrompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback)
                val info = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(prompt.title)
                    .setSubtitle(prompt.subtitle)
                    .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
                    .build()
                activityHolder.externalUiInProgress = true
                biometricPrompt.authenticate(info, crypto.toCryptoObject())
                continuation.invokeOnCancellation { biometricPrompt.cancelAuthentication() }
            }.also { activityHolder.externalUiInProgress = false }
        }

    private fun CryptoHandle.toCryptoObject() = when (this) {
        is CryptoHandle.WithCipher -> BiometricPrompt.CryptoObject(cipher)
        is CryptoHandle.WithSignature -> BiometricPrompt.CryptoObject(signature)
    }

    private companion object {
        const val NO_ACTIVITY = -1
        val CANCEL_CODES = setOf(
            BiometricPrompt.ERROR_USER_CANCELED,
            BiometricPrompt.ERROR_NEGATIVE_BUTTON,
            BiometricPrompt.ERROR_CANCELED,
        )
    }
}
