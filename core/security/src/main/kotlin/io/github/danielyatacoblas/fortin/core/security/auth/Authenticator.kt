package io.github.danielyatacoblas.fortin.core.security.auth

import io.github.danielyatacoblas.fortin.core.model.AuthMethod
import java.security.Signature
import javax.crypto.Cipher

/** The crypto operation that BiometricPrompt unlocks. Nothing is authorized "in general". */
sealed interface CryptoHandle {
    data class WithCipher(val cipher: Cipher) : CryptoHandle
    data class WithSignature(val signature: Signature) : CryptoHandle
}

data class AuthPrompt(val title: String, val subtitle: String)

sealed interface AuthResult {
    data class Success(val method: AuthMethod) : AuthResult
    data object Cancelled : AuthResult
    data class Error(val code: Int, val message: String) : AuthResult
}

interface Authenticator {
    suspend fun authenticate(prompt: AuthPrompt, crypto: CryptoHandle): AuthResult
}
