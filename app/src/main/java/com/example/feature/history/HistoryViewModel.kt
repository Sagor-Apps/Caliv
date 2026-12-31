package com.example.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.domain.model.CalculatorType
import com.example.domain.model.HistoryItem
import com.example.ui.navigation.HistoryReuseBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

enum class DateBucket {
    TODAY,
    YESTERDAY,
    EARLIER
}

data class HistoryGroup(
    val bucket: DateBucket,
    val items: List<HistoryItem>
)

data class HistoryUiState(
    val searchQuery: String = "",
    val selectedType: CalculatorType? = null,
    val groups: List<HistoryGroup> = emptyList(),
    val isEmptyTotal: Boolean = true,
    val totalItemCount: Int = 0,
    val historySavingEnabled: Boolean = true
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedType = MutableStateFlow<CalculatorType?>(null)

    val state: StateFlow<HistoryUiState> = combine(
        historyRepository.historyItems,
        settingsRepository.settings,
        searchQuery,
        selectedType
    ) { items, settings, query, typeFilter ->
        val filtered = items.filter { item ->
            val matchesType = typeFilter == null || item.calculatorType == typeFilter
            val matchesQuery = query.isBlank() ||
                item.expression.contains(query, ignoreCase = true) ||
                item.result.contains(query, ignoreCase = true)
            matchesType && matchesQuery
        }

        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val zone = ZoneId.systemDefault()

        val grouped = filtered.groupBy { item ->
            val date = Instant.ofEpochMilli(item.timestampMs).atZone(zone).toLocalDate()
            when (date) {
                today -> DateBucket.TODAY
                yesterday -> DateBucket.YESTERDAY
                else -> DateBucket.EARLIER
            }
        }

        val orderedGroups = listOf(DateBucket.TODAY, DateBucket.YESTERDAY, DateBucket.EARLIER)
            .mapNotNull { bucket ->
                grouped[bucket]?.takeIf { it.isNotEmpty() }?.let { HistoryGroup(bucket, it) }
            }

        HistoryUiState(
            searchQuery = query,
            selectedType = typeFilter,
            groups = orderedGroups,
            isEmptyTotal = items.isEmpty(),
            totalItemCount = items.size,
            historySavingEnabled = settings.historyEnabled
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState()
    )

    fun setSearchQuery(q: String) {
        searchQuery.value = q
    }

    fun selectTypeFilter(type: CalculatorType?) {
        selectedType.value = type
    }

    fun setHistorySavingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setHistoryEnabled(enabled)
        }
    }

    fun deleteItem(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteItem(id)
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            historyRepository.clearAll()
        }
    }

    fun prepareReuse(item: HistoryItem) {
        historyReuseBus.dispatch(item)
    }
}
