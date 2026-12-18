package com.example.dailyyoga.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.dailyyoga.core.data.local.RoutineDao
import com.example.dailyyoga.core.data.local.SessionDao
import com.example.dailyyoga.core.data.local.YogaDatabase
import com.example.dailyyoga.core.data.repository.CatalogExerciseRepository
import com.example.dailyyoga.core.data.repository.DataStoreUserPreferencesRepository
import com.example.dailyyoga.core.data.repository.ExerciseRepository
import com.example.dailyyoga.core.data.repository.OfflineRoutineRepository
import com.example.dailyyoga.core.data.repository.OfflineSessionRepository
import com.example.dailyyoga.core.data.repository.RoutineRepository
import com.example.dailyyoga.core.data.repository.SessionRepository
import com.example.dailyyoga.core.data.repository.UserPreferencesRepository
import com.example.dailyyoga.core.reminder.ReminderScheduler
import com.example.dailyyoga.core.reminder.WorkManagerReminderScheduler
import com.example.dailyyoga.data.local.dao.WeightDao
import com.example.dailyyoga.data.local.dao.YogaCategoryDao
import com.example.dailyyoga.data.local.dao.YogaExerciseDao
import com.example.dailyyoga.data.repository.OfflineWeightRepository
import com.example.dailyyoga.data.repository.OfflineYogaWorkoutRepository
import com.example.dailyyoga.domain.repository.WeightRepository
import com.example.dailyyoga.domain.repository.YogaWorkoutRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataProvidersModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): YogaDatabase =
        Room.databaseBuilder(context, YogaDatabase::class.java, "daily_yoga.db").build()

    @Provides
    fun provideRoutineDao(db: YogaDatabase): RoutineDao = db.routineDao()

    @Provides
    fun provideSessionDao(db: YogaDatabase): SessionDao = db.sessionDao()

    @Provides
    fun provideYogaCategoryDao(db: YogaDatabase): YogaCategoryDao = db.yogaCategoryDao()

    @Provides
    fun provideYogaExerciseDao(db: YogaDatabase): YogaExerciseDao = db.yogaExerciseDao()

    @Provides
    fun provideWeightDao(db: YogaDatabase): WeightDao = db.weightDao()

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("user_preferences") }

    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemDefaultZone()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindingsModule {
    @Binds abstract fun exerciseRepository(impl: CatalogExerciseRepository): ExerciseRepository
    @Binds abstract fun routineRepository(impl: OfflineRoutineRepository): RoutineRepository
    @Binds abstract fun sessionRepository(impl: OfflineSessionRepository): SessionRepository
    @Binds abstract fun preferencesRepository(impl: DataStoreUserPreferencesRepository): UserPreferencesRepository
    @Binds abstract fun reminderScheduler(impl: WorkManagerReminderScheduler): ReminderScheduler
    @Binds abstract fun yogaWorkoutRepository(impl: OfflineYogaWorkoutRepository): YogaWorkoutRepository
    @Binds abstract fun weightRepository(impl: OfflineWeightRepository): WeightRepository
}
