package io.github.danielyatacoblas.fortin.core.security.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.danielyatacoblas.fortin.core.data.db.VaultDatabaseHolder
import io.github.danielyatacoblas.fortin.core.data.di.IoDispatcher
import io.github.danielyatacoblas.fortin.core.data.repository.AuditRepository
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import io.github.danielyatacoblas.fortin.core.security.auth.Authenticator
import io.github.danielyatacoblas.fortin.core.security.auth.BiometricAuthenticator
import io.github.danielyatacoblas.fortin.core.security.auth.ForegroundActivityHolder
import io.github.danielyatacoblas.fortin.core.security.crypto.PassphraseBox
import io.github.danielyatacoblas.fortin.core.security.crypto.RecoveryWrapper
import io.github.danielyatacoblas.fortin.core.security.keystore.AndroidKeyStoreGateway
import io.github.danielyatacoblas.fortin.core.security.keystore.KeyStoreGateway
import io.github.danielyatacoblas.fortin.core.security.vault.ActionAuthorizer
import io.github.danielyatacoblas.fortin.core.security.vault.FileVaultMetadataStore
import io.github.danielyatacoblas.fortin.core.security.vault.VaultManager
import io.github.danielyatacoblas.fortin.core.security.vault.VaultMetadataStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.io.File
import java.security.SecureRandom
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SecurityModule {
    @Provides
    @Singleton
    fun secureRandom(): SecureRandom = SecureRandom()

    @Provides
    @Singleton
    fun activityHolder(): ForegroundActivityHolder = ForegroundActivityHolder()

    @Provides
    @Singleton
    fun authenticator(holder: ForegroundActivityHolder): Authenticator = BiometricAuthenticator(holder)

    @Provides
    @Singleton
    fun keyStore(@ApplicationContext context: Context): KeyStoreGateway = AndroidKeyStoreGateway(context)

    @Provides
    @Singleton
    fun metadataStore(@ApplicationContext context: Context, @IoDispatcher io: CoroutineDispatcher): VaultMetadataStore =
        FileVaultMetadataStore(File(context.noBackupFilesDir, "vault.json"), io)

    @Provides
    fun recoveryWrapper(random: SecureRandom) = RecoveryWrapper(random)

    @Provides
    fun passphraseBox(random: SecureRandom) = PassphraseBox(random)

    @Provides
    @Singleton
    @Suppress("LongParameterList")
    fun vaultManager(
        keyStore: KeyStoreGateway,
        authenticator: Authenticator,
        metadataStore: VaultMetadataStore,
        holder: VaultDatabaseHolder,
        audit: AuditRepository,
        recoveryWrapper: RecoveryWrapper,
        random: SecureRandom,
        time: TimeSource,
    ) = VaultManager(
        keyStore, authenticator, metadataStore, holder, audit, recoveryWrapper, random, time, Dispatchers.Default,
    )

    @Provides
    @Singleton
    @Suppress("LongParameterList")
    fun actionAuthorizer(
        keyStore: KeyStoreGateway,
        authenticator: Authenticator,
        audit: AuditRepository,
        vault: VaultManager,
        random: SecureRandom,
        time: TimeSource,
    ) = ActionAuthorizer(keyStore, authenticator, audit, vault, random, time)
}
