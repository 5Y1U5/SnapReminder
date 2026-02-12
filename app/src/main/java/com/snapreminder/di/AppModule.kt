package com.snapreminder.di

import android.content.Context
import androidx.room.Room
import com.snapreminder.data.local.AppDatabase
import com.snapreminder.data.local.dao.InputHistoryDao
import com.snapreminder.data.local.dao.ReminderDao
import com.snapreminder.data.repository.InputHistoryRepositoryImpl
import com.snapreminder.data.repository.ReminderRepositoryImpl
import com.snapreminder.domain.repository.InputHistoryRepository
import com.snapreminder.domain.repository.ReminderRepository
import dagger.Binds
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
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "snapreminder.db"
        )
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
            .build()

    @Provides
    fun provideReminderDao(database: AppDatabase): ReminderDao =
        database.reminderDao()

    @Provides
    fun provideInputHistoryDao(database: AppDatabase): InputHistoryDao =
        database.inputHistoryDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindReminderRepository(
        impl: ReminderRepositoryImpl
    ): ReminderRepository

    @Binds
    @Singleton
    abstract fun bindInputHistoryRepository(
        impl: InputHistoryRepositoryImpl
    ): InputHistoryRepository
}
