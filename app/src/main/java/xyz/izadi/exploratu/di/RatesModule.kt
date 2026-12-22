package xyz.izadi.exploratu.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import xyz.izadi.exploratu.currencies.data.PrepopulateRatesCallback
import xyz.izadi.exploratu.currencies.data.RatesDatabase
import javax.inject.Singleton

private const val RATES_DB_NAME = "rates.db"

@Module
@InstallIn(SingletonComponent::class)
object RatesModule {
    @[Singleton Provides]
    fun providesRatesDatabase(
        @ApplicationContext context: Context,
        prepopulateRatesCallback: PrepopulateRatesCallback
    ) = Room.databaseBuilder(
        context,
        RatesDatabase::class.java,
        RATES_DB_NAME
    ).fallbackToDestructiveMigration()
        .addCallback(prepopulateRatesCallback)
        .build()

    @[Singleton Provides]
    fun providesRatesDao(db: RatesDatabase) = db.ratesDao()

}
