package com.example.ui.navigation

import com.example.domain.model.HistoryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lightweight in-memory bus so tapping an item in History navigates to that calculator
 * and restores the saved expression/result into the active ViewModel.
 */
@Singleton
class HistoryReuseBus @Inject constructor() {
    private val _pendingItem = MutableStateFlow<HistoryItem?>(null)
    val pendingItem = _pendingItem.asStateFlow()

    fun dispatch(item: HistoryItem) {
        _pendingItem.value = item
    }

    fun consume(type: com.example.domain.model.CalculatorType): HistoryItem? {
        val current = _pendingItem.value
        return if (current?.calculatorType == type) {
            _pendingItem.value = null
            current
        } else {
            null
        }
    }
}
