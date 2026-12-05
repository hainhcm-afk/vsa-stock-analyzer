package com.vsa.stockanalyzer.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vsa.stockanalyzer.data.StockRepository
import com.vsa.stockanalyzer.domain.model.VsaAnalysisResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StockUiState(
    val query: String = "HPG",
    val isLoading: Boolean = false,
    val result: VsaAnalysisResult? = null,
    val error: String? = null
)

class StockViewModel : ViewModel() {
    private val repository = StockRepository()

    private val _uiState = MutableStateFlow(StockUiState())
    val uiState: StateFlow<StockUiState> = _uiState.asStateFlow()

    init {
        analyzeSymbol("HPG")
    }

    fun updateQuery(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery)
    }

    fun analyzeSymbol(symbol: String = _uiState.value.query) {
        val trimmed = symbol.trim().uppercase()
        if (trimmed.isEmpty()) return

        _uiState.value = _uiState.value.copy(query = trimmed, isLoading = true, error = null)
        viewModelScope.launch {
            runCatching { repository.fetchAndAnalyze(trimmed) }
                .onSuccess { res ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        result = res,
                        error = null
                    )
                }
                .onFailure { e ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message ?: "Không thể phân tích mã $trimmed"
                    )
                }
        }
    }
}
