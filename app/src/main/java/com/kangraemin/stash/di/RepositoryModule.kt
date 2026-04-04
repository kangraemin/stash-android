package com.kangraemin.stash.di

import android.app.Application
import android.content.SharedPreferences
import com.kangraemin.stash.data.repository.ContentRepositoryImpl
import com.kangraemin.stash.data.repository.UsageLimitRepositoryImpl
import com.kangraemin.stash.domain.repository.ContentRepository
import com.kangraemin.stash.domain.repository.UsageLimitRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindContentRepository(impl: ContentRepositoryImpl): ContentRepository

    @Binds
    abstract fun bindUsageLimitRepository(impl: UsageLimitRepositoryImpl): UsageLimitRepository
}

@Module
@InstallIn(SingletonComponent::class)
object PreferencesModule {
    @Provides
    @Singleton
    fun provideSharedPreferences(app: Application): SharedPreferences {
        return app.getSharedPreferences("stash_prefs", android.content.Context.MODE_PRIVATE)
    }
}
