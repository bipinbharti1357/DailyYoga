package com.example.dailyyoga.presentation.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.domain.usecase.GetYogaCategoriesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class YogaCategoriesViewModel @Inject constructor(
    getCategories: GetYogaCategoriesUseCase,
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<YogaCategoriesUiState> = retryTrigger
        .flatMapLatest {
            getCategories()
                .map<_, YogaCategoriesUiState> { categories ->
                    if (categories.isEmpty()) YogaCategoriesUiState.Empty else YogaCategoriesUiState.Success(categories)
                }
                .onStart { emit(YogaCategoriesUiState.Loading) }
                .catch { emit(YogaCategoriesUiState.Error(it.message)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), YogaCategoriesUiState.Loading)

    fun retry() {
        retryTrigger.value++
    }
}
