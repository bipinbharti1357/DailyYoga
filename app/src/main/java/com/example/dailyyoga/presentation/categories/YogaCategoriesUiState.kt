package com.example.dailyyoga.presentation.categories

import com.example.dailyyoga.domain.model.YogaCategory

sealed interface YogaCategoriesUiState {
    data object Loading : YogaCategoriesUiState
    data object Empty : YogaCategoriesUiState
    data class Success(val categories: List<YogaCategory>) : YogaCategoriesUiState
    data class Error(val message: String?) : YogaCategoriesUiState
}
