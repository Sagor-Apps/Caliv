package com.example.feature.gpa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.domain.engine.GpaCalculatorEngine
import com.example.domain.engine.GpaCourseInput
import com.example.domain.engine.GpaResult
import com.example.domain.engine.GpaScale
import com.example.domain.engine.GradePreset
import com.example.domain.model.CalculatorType
import com.example.domain.util.DigitFormatter
import com.example.ui.navigation.HistoryReuseBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GpaUiState(
    val scale: GpaScale = GpaScale.SCALE_4,
    val presets: List<GradePreset> = emptyList(),
    val courses: List<GpaCourseInput> = listOf(
        GpaCourseInput(id = 1),
        GpaCourseInput(id = 2)
    ),
    val includeCumulative: Boolean = false,
    val prevCgpaText: String = "",
    val prevCreditsText: String = "",
    val result: GpaResult? = null
)

@OptIn(FlowPreview::class)
@HiltViewModel
class GpaCalculatorViewModel @Inject constructor(
    private val engine: GpaCalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val historyReuseBus: HistoryReuseBus
) : ViewModel() {

    private var nextId = 3
    private val _state = MutableStateFlow(
        GpaUiState(presets = engine.presetsFor(GpaScale.SCALE_4))
    )
    val state: StateFlow<GpaUiState> = _state.asStateFlow()

    private val autoSaveTrigger = MutableStateFlow(0L)

    init {
        viewModelScope.launch {
            historyReuseBus.pendingItem.collectLatest { item ->
                if (item != null && item.calculatorType == CalculatorType.GPA) {
                    historyReuseBus.consume(CalculatorType.GPA)?.let { consumed ->
                        restoreFromHistory(consumed.expression)
                    }
                }
            }
        }
        viewModelScope.launch {
            autoSaveTrigger
                .drop(1)
                .debounce(1400L)
                .collectLatest {
                    recordCurrentToHistory()
                }
        }
    }

    private fun restoreFromHistory(expr: String) {
        val scale = if (expr.contains("[5.0]")) GpaScale.SCALE_5 else GpaScale.SCALE_4
        val pairs = Regex("""(\d+(?:\.\d+)?)×(\d+(?:\.\d+)?)""").findAll(expr)
            .mapIndexed { idx, m ->
                GpaCourseInput(
                    id = idx + 1,
                    credits = m.groupValues[1],
                    gradePoint = m.groupValues[2]
                )
            }.toList()
        if (pairs.isNotEmpty()) {
            nextId = pairs.size + 1
            recompute(
                _state.value.copy(
                    scale = scale,
                    presets = engine.presetsFor(scale),
                    courses = pairs
                ),
                userEdited = false
            )
        }
    }

    fun selectScale(scale: GpaScale) {
        val cur = _state.value
        recompute(
            cur.copy(scale = scale, presets = engine.presetsFor(scale)),
            userEdited = cur.result != null
        )
    }

    fun addCourse() {
        val cur = _state.value
        if (cur.courses.size >= 20) return
        val updated = cur.courses + GpaCourseInput(id = nextId++)
        recompute(cur.copy(courses = updated), userEdited = false)
    }

    fun removeCourse(id: Int) {
        val cur = _state.value
        if (cur.courses.size <= 1) {
            recompute(cur.copy(courses = listOf(GpaCourseInput(id = nextId++))), userEdited = false)
            return
        }
        recompute(cur.copy(courses = cur.courses.filterNot { it.id == id }), userEdited = true)
    }

    fun updateCourseName(id: Int, name: String) {
        val cur = _state.value
        val updated = cur.courses.map { if (it.id == id) it.copy(name = name.take(24)) else it }
        _state.value = cur.copy(courses = updated)
    }

    fun updateCourseCredits(id: Int, raw: String) {
        val clean = sanitizeDecimal(raw, 5)
        val cur = _state.value
        val updated = cur.courses.map { if (it.id == id) it.copy(credits = clean) else it }
        recompute(cur.copy(courses = updated), userEdited = true)
    }

    fun updateCourseGradePoint(id: Int, raw: String) {
        val clean = sanitizeDecimal(raw, 5)
        val cur = _state.value
        val updated = cur.courses.map { if (it.id == id) it.copy(gradePoint = clean) else it }
        recompute(cur.copy(courses = updated), userEdited = true)
    }

    fun toggleCumulative() {
        val cur = _state.value
        recompute(
            cur.copy(includeCumulative = !cur.includeCumulative),
            userEdited = cur.result != null
        )
    }

    fun updatePrevCgpa(raw: String) {
        val clean = sanitizeDecimal(raw, 5)
        recompute(_state.value.copy(prevCgpaText = clean), userEdited = true)
    }

    fun updatePrevCredits(raw: String) {
        val clean = sanitizeDecimal(raw, 6)
        recompute(_state.value.copy(prevCreditsText = clean), userEdited = true)
    }

    fun resetAll() {
        val scale = _state.value.scale
        nextId = 3
        recompute(
            GpaUiState(
                scale = scale,
                presets = engine.presetsFor(scale),
                courses = listOf(GpaCourseInput(id = 1), GpaCourseInput(id = 2))
            ),
            userEdited = false
        )
    }

    fun saveSnapshotToHistory(): Boolean {
        val payload = buildHistoryPayload() ?: return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                calculatorType = CalculatorType.GPA,
                expression = payload.first,
                result = payload.second
            )
        }
        return true
    }

    private suspend fun recordCurrentToHistory() {
        val payload = buildHistoryPayload() ?: return
        historyRepository.recordCalculation(
            calculatorType = CalculatorType.GPA,
            expression = payload.first,
            result = payload.second
        )
    }

    private fun buildHistoryPayload(): Pair<String, String>? {
        val cur = _state.value
        val res = cur.result ?: return null
        val scaleTag = if (cur.scale == GpaScale.SCALE_4) "[4.0]" else "[5.0]"
        val items = cur.courses
            .filter { it.credits.isNotBlank() && it.gradePoint.isNotBlank() }
            .joinToString(", ") { "${it.credits}×${it.gradePoint}" }
        val expr = "$scaleTag $items"
        val resText = res.cumulativeCgpaFormatted?.let {
            "GPA ${res.termGpaFormatted} • CGPA $it"
        } ?: "GPA ${res.termGpaFormatted} (${res.totalTermCreditsFormatted} cr)"
        return expr to resText
    }

    private fun sanitizeDecimal(raw: String, maxLen: Int): String {
        val normalized = DigitFormatter.fromBanglaDigits(raw)
        var seenDot = false
        return buildString {
            for (ch in normalized) {
                if (ch.isDigit()) append(ch)
                else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                }
                if (length >= maxLen) break
            }
        }
    }

    private fun recompute(base: GpaUiState, userEdited: Boolean) {
        val res = engine.calculate(
            courses = base.courses,
            scale = base.scale,
            includeCumulative = base.includeCumulative,
            rawPrevCgpa = base.prevCgpaText,
            rawPrevCredits = base.prevCreditsText
        )
        _state.value = base.copy(result = res)
        if (userEdited && res != null) {
            autoSaveTrigger.value = autoSaveTrigger.value + 1L
        }
    }
}
