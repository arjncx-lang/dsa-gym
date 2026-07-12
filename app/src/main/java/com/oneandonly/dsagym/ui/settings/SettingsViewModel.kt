package com.oneandonly.dsagym.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.oneandonly.dsagym.data.model.Profile
import com.oneandonly.dsagym.data.repo.TrainingRepository
import com.oneandonly.dsagym.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = TrainingRepository.get(application)

    private val _profile = MutableStateFlow(Profile())
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    init {
        viewModelScope.launch {
            repo.profileFlow().collect { _profile.value = it }
        }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { repo.setThemeMode(mode.name) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setSoundMuted(!enabled) }
    }
}
