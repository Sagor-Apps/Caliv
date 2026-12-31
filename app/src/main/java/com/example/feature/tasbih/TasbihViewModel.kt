package com.example.feature.tasbih

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HistoryRepository
import com.example.domain.model.CalculatorType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class DhikrPreset(
    val arabic: String,
    val titleEn: String,
    val titleBn: String
) {
    SUBHANALLAH("سُبْحَانَ اللَّهِ", "SubhanAllah", "সুবহানাল্লাহ"),
    ALHAMDULILLAH("الْحَمْدُ لِلَّهِ", "Alhamdulillah", "আলহামদুলিল্লাহ"),
    ALLAHU_AKBAR("اللَّهُ أَكْبَرُ", "Allahu Akbar", "আল্লাহু আকবার"),
    ASTAGHFIRULLAH("أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", "আস্তাগফিরুল্লাহ"),
    LA_ILAHA("لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illallah", "লা ইলাহা ইল্লাল্লাহ"),
    SALAWAT("صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ", "Salawat (Durood)", "দরূদ শরীফ")
}

data class TasbihUiState(
    val selectedPreset: DhikrPreset = DhikrPreset.SUBHANALLAH,
    val count: Int = 0,
    val target: Int = 33, // 0 = unlimited
    val rounds: Int = 0,
    val totalSessionCount: Int = 0
)

@HiltViewModel
class TasbihViewModel @Inject constructor(
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(TasbihUiState())
    val state: StateFlow<TasbihUiState> = _state.asStateFlow()

    fun increment(): Boolean {
        val cur = _state.value
        val nextRaw = cur.count + 1
        val completedRound = cur.target > 0 && nextRaw >= cur.target
        if (completedRound) {
            _state.value = cur.copy(
                count = 0,
                rounds = cur.rounds + 1,
                totalSessionCount = cur.totalSessionCount + 1
            )
        } else {
            _state.value = cur.copy(
                count = nextRaw,
                totalSessionCount = cur.totalSessionCount + 1
            )
        }
        return completedRound
    }

    fun decrement() {
        val cur = _state.value
        if (cur.count > 0) {
            _state.value = cur.copy(
                count = cur.count - 1,
                totalSessionCount = (cur.totalSessionCount - 1).coerceAtLeast(0)
            )
        }
    }

    fun resetCurrent() {
        _state.value = _state.value.copy(count = 0, rounds = 0, totalSessionCount = 0)
    }

    fun selectPreset(preset: DhikrPreset) {
        _state.value = _state.value.copy(selectedPreset = preset, count = 0)
    }

    fun selectTarget(target: Int) {
        val t = target.coerceAtLeast(0)
        _state.value = _state.value.copy(target = t, count = if (t > 0) _state.value.count % t else _state.value.count)
    }

    fun saveSessionToHistory(): Boolean {
        val cur = _state.value
        if (cur.totalSessionCount <= 0) return false
        viewModelScope.launch {
            historyRepository.recordCalculation(
                CalculatorType.TASBIH,
                "${cur.selectedPreset.titleEn} (Target ${if (cur.target == 0) "Free" else cur.target})",
                "${cur.totalSessionCount} total (${cur.rounds} rounds)"
            )
        }
        return true
    }
}
