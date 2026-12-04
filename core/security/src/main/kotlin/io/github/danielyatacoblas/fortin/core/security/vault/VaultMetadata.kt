package io.github.danielyatacoblas.fortin.core.security.vault

import android.util.AtomicFile
import io.github.danielyatacoblas.fortin.core.security.crypto.SealedSecret
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileNotFoundException

/**
 * Everything needed to reopen the vault. None of it is secret on its own: the DEK is stored
 * twice, wrapped by K_vault (hardware, non-exportable) and by K_recovery (recovery code).
 */
@Serializable
data class VaultMetadata(
    val version: Int = 1,
    val hardwareIv: String,
    val hardwareWrappedDek: String,
    val recoveryWrappedDek: SealedSecret,
    val vaultKeyLevel: String,
    val strongBoxFallback: Boolean,
    val actionChallenge: String? = null,
    val createdAtMillis: Long,
)

interface VaultMetadataStore {
    suspend fun read(): VaultMetadata?
    suspend fun write(metadata: VaultMetadata)
    suspend fun clear()
}

/** JSON file in noBackupFilesDir, written atomically. Excluded from backups by location. */
class FileVaultMetadataStore(
    file: File,
    private val ioDispatcher: CoroutineDispatcher,
) : VaultMetadataStore {
    private val atomicFile = AtomicFile(file)
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun read(): VaultMetadata? = withContext(ioDispatcher) {
        try {
            json.decodeFromString(VaultMetadata.serializer(), atomicFile.readFully().toString(Charsets.UTF_8))
        } catch (_: FileNotFoundException) {
            null
        }
    }

    override suspend fun write(metadata: VaultMetadata) = withContext(ioDispatcher) {
        val stream = atomicFile.startWrite()
        try {
            stream.write(json.encodeToString(VaultMetadata.serializer(), metadata).toByteArray(Charsets.UTF_8))
            atomicFile.finishWrite(stream)
        } catch (e: java.io.IOException) {
            atomicFile.failWrite(stream)
            throw e
        }
    }

    override suspend fun clear() = withContext(ioDispatcher) { atomicFile.delete() }
}
