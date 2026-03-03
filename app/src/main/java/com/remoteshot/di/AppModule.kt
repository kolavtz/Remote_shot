package com.remoteshot.di

import android.content.Context
import com.remoteshot.client.CameraHttpClient
import com.remoteshot.client.DiscoveryService
import com.remoteshot.client.MjpegDecoder
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideCameraHttpClient(): CameraHttpClient = CameraHttpClient()

    @Provides
    @Singleton
    fun provideDiscoveryService(): DiscoveryService = DiscoveryService()

    @Provides
    @Singleton
    fun provideMjpegDecoder(): MjpegDecoder = MjpegDecoder()
}
