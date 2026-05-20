package com.mesh.core.db.di

import android.content.Context
import androidx.room.Room
import com.mesh.core.db.MeshDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for database dependencies
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideMeshDatabase(
        @ApplicationContext context: Context
    ): MeshDatabase {
        return Room.databaseBuilder(
            context,
            MeshDatabase::class.java,
            "mesh_messenger_db"
        )
        .build()
    }

    @Provides
    @Singleton
    fun provideMessageDao(database: MeshDatabase) = database.messageDao()

    @Provides
    @Singleton
    fun provideConversationDao(database: MeshDatabase) = database.conversationDao()

    @Provides
    @Singleton
    fun provideContactDao(database: MeshDatabase) = database.contactDao()

    @Provides
    @Singleton
    fun provideEncryptionKeyDao(database: MeshDatabase) = database.encryptionKeyDao()

    @Provides
    @Singleton
    fun provideFileTransferDao(database: MeshDatabase) = database.fileTransferDao()

    @Provides
    @Singleton
    fun provideMeshPeerDao(database: MeshDatabase) = database.meshPeerDao()
}
