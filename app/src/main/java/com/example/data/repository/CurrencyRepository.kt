package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.db.CurrencyDao
import com.example.data.local.db.CurrencyRateEntity
import com.example.data.remote.CurrencyApiService
import com.example.domain.engine.CurrencyCatalog
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class CurrencyRatesSnapshot(
    val usdRates: Map<String, Double>,
    val lastUpdatedMs: Long?,
    val isUsingFallbackBaseline: Boolean
)

sealed interface RefreshRatesOutcome {
    data class Success(val lastUpdatedMs: Long) : RefreshRatesOutcome
    data object Offline : RefreshRatesOutcome
    data class Error(val message: String) : RefreshRatesOutcome
}

@Singleton
class CurrencyRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val currencyDao: CurrencyDao,
    private val apiService: CurrencyApiService
) {
    val ratesFlow: Flow<CurrencyRatesSnapshot> = currencyDao.observeAllRates().map { entities ->
        if (entities.isEmpty()) {
            CurrencyRatesSnapshot(
                usdRates = CurrencyCatalog.baselineUsdRates,
                lastUpdatedMs = null,
                isUsingFallbackBaseline = true
            )
        } else {
            val map = entities.associate { it.code to it.ratePerUsd }
            val updated = entities.maxOfOrNull { it.lastUpdatedMs }
            CurrencyRatesSnapshot(
                usdRates = map,
                lastUpdatedMs = updated,
                isUsingFallbackBaseline = false
            )
        }
    }

    fun isOnline(): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching false
        val network = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)

    suspend fun refreshRates(): RefreshRatesOutcome {
        if (!isOnline()) {
            return RefreshRatesOutcome.Offline
        }
        return try {
            val response = apiService.getLatestUsdRates()
            if (response.result.equals("success", ignoreCase = true) && response.rates.isNotEmpty()) {
                val now = System.currentTimeMillis()
                val entities = response.rates
                    .filter { (code, rate) -> code.isNotBlank() && rate.isFinite() && rate > 0.0 }
                    .map { (code, rate) ->
                        CurrencyRateEntity(
                            code = code.uppercase(),
                            ratePerUsd = rate,
                            lastUpdatedMs = now
                        )
                    }
                if (entities.isEmpty()) {
                    return RefreshRatesOutcome.Error("No valid rates returned")
                }
                currencyDao.upsertRates(entities)
                RefreshRatesOutcome.Success(now)
            } else {
                RefreshRatesOutcome.Error("Unexpected rate service response")
            }
        } catch (e: Exception) {
            RefreshRatesOutcome.Error(e.localizedMessage ?: "Unable to fetch exchange rates")
        }
    }

    suspend fun clearCachedRates() {
        currencyDao.clearAll()
    }
}
