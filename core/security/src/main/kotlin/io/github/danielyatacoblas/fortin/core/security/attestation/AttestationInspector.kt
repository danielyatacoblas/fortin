package io.github.danielyatacoblas.fortin.core.security.attestation

import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.time.Instant

data class CertificateSummary(
    val subject: String,
    val issuer: String,
    val notBefore: Instant,
    val notAfter: Instant,
    val sha256: String,
    val publicKeyAlgorithm: String,
)

/** What the Hardware screen shows. Computed on the device: information, not proof. */
data class AttestationReport(
    val certificates: List<CertificateSummary>,
    val keyDescription: KeyDescription?,
    val challengeMatches: Boolean,
    val chainLinksValid: Boolean,
    val rootSelfSigned: Boolean,
    val error: String? = null,
)

object AttestationInspector {

    fun inspect(chain: List<X509Certificate>, expectedChallenge: ByteArray?): AttestationReport {
        if (chain.isEmpty()) {
            return AttestationReport(emptyList(), null, false, false, false, error = "Sin cadena de certificados")
        }
        val description = try {
            chain.first().getExtensionValue(KeyDescriptionParser.OID)?.let(KeyDescriptionParser::parseExtension)
        } catch (e: DerException) {
            return AttestationReport(
                chain.map(::summarize),
                null,
                false,
                linksValid(chain),
                selfSigned(chain.last()),
                e.message,
            )
        }
        return AttestationReport(
            certificates = chain.map(::summarize),
            keyDescription = description,
            challengeMatches = description != null && expectedChallenge != null &&
                MessageDigest.isEqual(description.challenge, expectedChallenge),
            chainLinksValid = linksValid(chain),
            rootSelfSigned = selfSigned(chain.last()),
            error = if (description == null) "El certificado no trae extensión de attestation" else null,
        )
    }

    fun summarize(cert: X509Certificate) = CertificateSummary(
        subject = cert.subjectX500Principal.name,
        issuer = cert.issuerX500Principal.name,
        notBefore = cert.notBefore.toInstant(),
        notAfter = cert.notAfter.toInstant(),
        sha256 = MessageDigest.getInstance("SHA-256").digest(cert.encoded).joinToString(":") { "%02X".format(it) },
        publicKeyAlgorithm = cert.publicKey.algorithm,
    )

    /** Each certificate must be signed by the next one. */
    fun linksValid(chain: List<X509Certificate>): Boolean = chain.zipWithNext().all { (child, parent) ->
        try {
            child.verify(parent.publicKey)
            true
        } catch (_: GeneralSecurityException) {
            false
        }
    }

    private fun selfSigned(cert: X509Certificate): Boolean = try {
        cert.verify(cert.publicKey)
        true
    } catch (_: GeneralSecurityException) {
        false
    }
}
