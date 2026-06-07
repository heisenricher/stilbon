package com.stilbon.app.di

import android.content.Context
import androidx.work.WorkManager
import com.stilbon.app.data.engine.PdfCompressorEngine
import com.stilbon.app.data.storage.StorageManager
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
    fun provideStorageManager(@ApplicationContext context: Context): StorageManager {
        return StorageManager(context)
    }

    @Provides
    @Singleton
    fun providePdfCompressorEngine(@ApplicationContext context: Context): PdfCompressorEngine {
        return PdfCompressorEngine(context)
    }

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager {
        return WorkManager.getInstance(context)
    }
}
