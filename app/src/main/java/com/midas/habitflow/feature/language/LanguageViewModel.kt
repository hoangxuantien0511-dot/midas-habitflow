package com.midas.habitflow.feature.language

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.midas.habitflow.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LanguageSelection(val loaded: Boolean = false, val code: String? = null)

@HiltViewModel
class LanguageViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel() {
    val storedCode: StateFlow<LanguageSelection> = userPreferencesRepository.languageCode
        .map { code -> LanguageSelection(loaded = true, code = code) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LanguageSelection())

    fun select(code: String) {
        viewModelScope.launch { userPreferencesRepository.setLanguageCode(code) }
    }
}
