package com.example.data.repository

import com.example.data.local.db.HistoryDao
import com.example.data.local.db.HistoryEntity
import com.example.domain.model.CalculatorType
import com.example.domain.model.HistoryItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HistoryRepository @Inject constructor(
    private val historyDao: HistoryDao,
    private val settingsRepository: SettingsRepository
) {
    val historyItems: Flow<List<HistoryItem>> = historyDao.observeAll().map { entities ->
        entities.map { entity ->
            val type = CalculatorType.entries.find { it.name == entity.calculatorType }
                ?: CalculatorType.BASIC
            HistoryItem(
                id = entity.id,
                calculatorType = type,
                expression = entity.expression,
                result = entity.result,
                timestampMs = entity.timestampMs
            )
        }
    }

    fun observeRecentForType(type: CalculatorType, limit: Int = 2): Flow<List<HistoryItem>> =
        historyItems.map { items ->
            items.filter { it.calculatorType == type }.take(limit)
        }

    suspend fun recordCalculation(
        calculatorType: CalculatorType,
        expression: String,
        result: String
    ) {
        val settings = settingsRepository.settings.first()
        if (!settings.historyEnabled) return
        if (expression.isBlank() || result.isBlank()) return
        val latest = historyDao.getLatest()
        if (latest != null &&
            latest.calculatorType == calculatorType.name &&
            latest.expression == expression &&
            latest.result == result
        ) {
            return
        }
        historyDao.insert(
            HistoryEntity(
                calculatorType = calculatorType.name,
                expression = expression,
                result = result,
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteItem(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearAll() {
        historyDao.clearAll()
    }
}
