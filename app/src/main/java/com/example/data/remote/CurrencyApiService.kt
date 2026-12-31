package com.example.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET

@Serializable
data class ExchangeRateResponse(
    val result: String,
    @SerialName("base_code") val baseCode: String,
    @SerialName("time_last_update_unix") val timeLastUpdateUnix: Long? = null,
    val rates: Map<String, Double>
)

interface CurrencyApiService {
    @GET("v6/latest/USD")
    suspend fun getLatestUsdRates(): ExchangeRateResponse
}
