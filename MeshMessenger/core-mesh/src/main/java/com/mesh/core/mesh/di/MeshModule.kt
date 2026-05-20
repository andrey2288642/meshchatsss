package com.mesh.core.mesh.di

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.mesh.core.mesh.data.NearbyMeshRepository
import com.mesh.messenger.domain.repository.MeshRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt module for Mesh network dependencies
 */
@Module
@InstallIn(SingletonComponent::class)
object MeshModule {

    @Provides
    @Singleton
    fun provideNearbyConnectionsClient(
        @ApplicationContext context: Context
    ): com.google.android.gms.nearby.connection.ConnectionsClient {
        return Nearby.getConnectionsClient(context)
    }

    @Provides
    @Singleton
    fun provideMeshRepository(
        @ApplicationContext context: Context
    ): MeshRepository {
        return NearbyMeshRepository(context)
    }
}
