package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.db.CalivDatabase
import com.example.data.local.db.CurrencyDao
import com.example.data.local.db.HistoryDao
import com.example.data.remote.CurrencyApiService
import com.example.data.remote.ExchangeRateResponse
import com.example.domain.engine.AgeCalculatorEngine
import com.example.domain.engine.AverageCalculatorEngine
import com.example.domain.engine.BasicCalculatorEngine
import com.example.domain.engine.BengaliCalendarEngine
import com.example.domain.engine.BinaryCalculatorEngine
import com.example.domain.engine.BmiCalculatorEngine
import com.example.domain.engine.CurrencyCalculatorEngine
import com.example.domain.engine.DateCalculatorEngine
import com.example.domain.engine.ElectricityCalculatorEngine
import com.example.domain.engine.FinanceCalculatorEngine
import com.example.domain.engine.FinanceExtendedEngine
import com.example.domain.engine.FractionCalculatorEngine
import com.example.domain.engine.FuelCalculatorEngine
import com.example.domain.engine.GeometryCalculatorEngine
import com.example.domain.engine.GoldCalculatorEngine
import com.example.domain.engine.GpaCalculatorEngine
import com.example.domain.engine.HijriCalendarEngine
import com.example.domain.engine.InheritanceCalculatorEngine
import com.example.domain.engine.LandCalculatorEngine
import com.example.domain.engine.MonCalculatorEngine
import com.example.domain.engine.NumberWordsEngine
import com.example.domain.engine.PercentageCalculatorEngine
import com.example.domain.engine.PrayerQiblaEngine
import com.example.domain.engine.RatioCalculatorEngine
import com.example.domain.engine.ScientificExpressionEngine
import com.example.domain.engine.SpeedCalculatorEngine
import com.example.domain.engine.TimeCalculatorEngine
import com.example.domain.engine.UnitConverterEngine
import com.example.domain.engine.ZakatCalculatorEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Converter
import retrofit2.Retrofit
import java.lang.reflect.Type
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CalivDatabase =
        Room.databaseBuilder(context, CalivDatabase::class.java, "caliv.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideHistoryDao(db: CalivDatabase): HistoryDao = db.historyDao()

    @Provides
    fun provideCurrencyDao(db: CalivDatabase): CurrencyDao = db.currencyDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://open.er-api.com/")
            .client(client)
            .addConverterFactory(object : Converter.Factory() {
                override fun responseBodyConverter(
                    type: Type,
                    annotations: Array<out Annotation>,
                    retrofit: Retrofit
                ): Converter<ResponseBody, *>? {
                    if (type == ExchangeRateResponse::class.java) {
                        return Converter<ResponseBody, ExchangeRateResponse> { body ->
                            body.use { json.decodeFromString<ExchangeRateResponse>(it.string()) }
                        }
                    }
                    return null
                }
            })
            .build()

    @Provides
    @Singleton
    fun provideCurrencyApiService(retrofit: Retrofit): CurrencyApiService =
        retrofit.create(CurrencyApiService::class.java)

    @Provides
    @Singleton
    fun provideBasicEngine(): BasicCalculatorEngine = BasicCalculatorEngine()

    @Provides
    @Singleton
    fun provideScientificEngine(): ScientificExpressionEngine = ScientificExpressionEngine()

    @Provides
    @Singleton
    fun provideAgeEngine(): AgeCalculatorEngine = AgeCalculatorEngine()

    @Provides
    @Singleton
    fun provideMonEngine(): MonCalculatorEngine = MonCalculatorEngine()

    @Provides
    @Singleton
    fun provideTimeEngine(): TimeCalculatorEngine = TimeCalculatorEngine()

    @Provides
    @Singleton
    fun provideCurrencyEngine(): CurrencyCalculatorEngine = CurrencyCalculatorEngine()

    @Provides
    @Singleton
    fun provideBinaryEngine(): BinaryCalculatorEngine = BinaryCalculatorEngine()

    @Provides
    @Singleton
    fun provideUnitEngine(): UnitConverterEngine = UnitConverterEngine()

    @Provides
    @Singleton
    fun provideFinanceEngine(): FinanceCalculatorEngine = FinanceCalculatorEngine()

    @Provides
    @Singleton
    fun providePercentageEngine(): PercentageCalculatorEngine = PercentageCalculatorEngine()

    @Provides
    @Singleton
    fun provideGpaEngine(): GpaCalculatorEngine = GpaCalculatorEngine()

    @Provides
    @Singleton
    fun provideBmiEngine(): BmiCalculatorEngine = BmiCalculatorEngine()

    @Provides
    @Singleton
    fun provideFinanceExtendedEngine(): FinanceExtendedEngine = FinanceExtendedEngine()

    @Provides
    @Singleton
    fun provideDateEngine(): DateCalculatorEngine = DateCalculatorEngine()

    @Provides
    @Singleton
    fun provideBengaliCalendarEngine(): BengaliCalendarEngine = BengaliCalendarEngine()

    @Provides
    @Singleton
    fun provideFractionEngine(): FractionCalculatorEngine = FractionCalculatorEngine()

    @Provides
    @Singleton
    fun provideRatioEngine(): RatioCalculatorEngine = RatioCalculatorEngine()

    @Provides
    @Singleton
    fun provideAverageEngine(): AverageCalculatorEngine = AverageCalculatorEngine()

    @Provides
    @Singleton
    fun provideSpeedEngine(): SpeedCalculatorEngine = SpeedCalculatorEngine()

    @Provides
    @Singleton
    fun provideFuelEngine(): FuelCalculatorEngine = FuelCalculatorEngine()

    @Provides
    @Singleton
    fun provideElectricityEngine(): ElectricityCalculatorEngine = ElectricityCalculatorEngine()

    @Provides
    @Singleton
    fun provideLandEngine(): LandCalculatorEngine = LandCalculatorEngine()

    @Provides
    @Singleton
    fun provideGoldEngine(): GoldCalculatorEngine = GoldCalculatorEngine()

    @Provides
    @Singleton
    fun provideGeometryEngine(): GeometryCalculatorEngine = GeometryCalculatorEngine()

    @Provides
    @Singleton
    fun provideNumberWordsEngine(): NumberWordsEngine = NumberWordsEngine()

    @Provides
    @Singleton
    fun provideZakatEngine(): ZakatCalculatorEngine = ZakatCalculatorEngine()

    @Provides
    @Singleton
    fun provideInheritanceEngine(): InheritanceCalculatorEngine = InheritanceCalculatorEngine()

    @Provides
    @Singleton
    fun provideHijriCalendarEngine(): HijriCalendarEngine = HijriCalendarEngine()

    @Provides
    @Singleton
    fun providePrayerQiblaEngine(): PrayerQiblaEngine = PrayerQiblaEngine()
}
