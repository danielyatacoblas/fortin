package io.github.danielyatacoblas.fortin.feature.settings

import android.content.Context
import androidx.core.net.toUri
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

class ContentResolverDocumentIo @Inject constructor(@ApplicationContext private val context: Context) : DocumentIo {
    override suspend fun write(uri: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri.toUri(), "wt")?.use { it.write(bytes) }
            ?: throw IOException("Cannot open $uri")
    }

    override suspend fun read(uri: String): ByteArray = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(
            uri.toUri(),
        )?.use { it.readBytes() } ?: throw IOException("Cannot open $uri")
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DocumentIoModule {
    @Binds
    abstract fun bind(impl: ContentResolverDocumentIo): DocumentIo
}
