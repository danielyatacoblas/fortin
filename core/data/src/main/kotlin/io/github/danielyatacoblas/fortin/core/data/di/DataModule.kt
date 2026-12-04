package io.github.danielyatacoblas.fortin.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.danielyatacoblas.fortin.core.data.backup.BackupRepository
import io.github.danielyatacoblas.fortin.core.data.backup.RoomBackupRepository
import io.github.danielyatacoblas.fortin.core.data.db.DatabaseFactory
import io.github.danielyatacoblas.fortin.core.data.db.SqlCipherDatabaseFactory
import io.github.danielyatacoblas.fortin.core.data.db.VaultDatabaseHolder
import io.github.danielyatacoblas.fortin.core.data.repository.AiRunRepository
import io.github.danielyatacoblas.fortin.core.data.repository.AuditRepository
import io.github.danielyatacoblas.fortin.core.data.repository.BudgetRepository
import io.github.danielyatacoblas.fortin.core.data.repository.DataStoreSettingsRepository
import io.github.danielyatacoblas.fortin.core.data.repository.MerchantRuleRepository
import io.github.danielyatacoblas.fortin.core.data.repository.RoomAiRunRepository
import io.github.danielyatacoblas.fortin.core.data.repository.RoomAuditRepository
import io.github.danielyatacoblas.fortin.core.data.repository.RoomBudgetRepository
import io.github.danielyatacoblas.fortin.core.data.repository.RoomMerchantRuleRepository
import io.github.danielyatacoblas.fortin.core.data.repository.RoomSummaryRepository
import io.github.danielyatacoblas.fortin.core.data.repository.RoomTransactionRepository
import io.github.danielyatacoblas.fortin.core.data.repository.SettingsRepository
import io.github.danielyatacoblas.fortin.core.data.repository.SummaryRepository
import io.github.danielyatacoblas.fortin.core.data.repository.TransactionRepository
import io.github.danielyatacoblas.fortin.core.model.SystemTimeSource
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @IoDispatcher
    fun ioDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    @ApplicationScope
    fun applicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun timeSource(): TimeSource = SystemTimeSource

    @Provides
    @Singleton
    fun databaseFactory(@ApplicationContext context: Context): DatabaseFactory = SqlCipherDatabaseFactory(context)

    @Provides
    @Singleton
    fun holder(factory: DatabaseFactory, @IoDispatcher io: CoroutineDispatcher) = VaultDatabaseHolder(factory, io)

    @Provides
    @Singleton
    fun transactions(holder: VaultDatabaseHolder, time: TimeSource): TransactionRepository =
        RoomTransactionRepository(holder, time)

    @Provides
    @Singleton
    fun rules(holder: VaultDatabaseHolder): MerchantRuleRepository = RoomMerchantRuleRepository(holder)

    @Provides
    @Singleton
    fun budgets(holder: VaultDatabaseHolder): BudgetRepository = RoomBudgetRepository(holder)

    @Provides
    @Singleton
    fun summaries(holder: VaultDatabaseHolder): SummaryRepository = RoomSummaryRepository(holder)

    @Provides
    @Singleton
    fun audit(holder: VaultDatabaseHolder): AuditRepository = RoomAuditRepository(holder)

    @Provides
    @Singleton
    fun aiRuns(holder: VaultDatabaseHolder): AiRunRepository = RoomAiRunRepository(holder)

    @Provides
    @Singleton
    fun backup(holder: VaultDatabaseHolder, time: TimeSource): BackupRepository = RoomBackupRepository(holder, time)

    @Provides
    @Singleton
    fun settings(@ApplicationContext context: Context): SettingsRepository =
        DataStoreSettingsRepository(context.settingsStore)
}
