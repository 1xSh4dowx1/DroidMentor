package com.example.droidmentor.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.SettingsRepository
import com.example.core.normalizeApiKey
import com.example.droidmentor.ui.common.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * Holds the Settings screen state across rotation. The key lives only here and in the
 * repository: it is never put in a saved-state Bundle, a log or a navigation argument.
 *
 * Writing the key can fail with [IOException] (DataStore or Keystore), which is shown as an
 * error message instead of crashing the app.
 */
class SettingsViewModel(
    private val repository: SettingsRepository,
) : BaseViewModel() {

    private val _state = MutableStateFlow(SettingsState())

    /** The state of the screen. */
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    // The saved key never goes back into the text field: the screen only shows it masked
    init {
        viewModelScope.launch {
            val saved = repository.getApiKey()
            _state.update { it.copy(savedApiKey = saved) }
        }
    }

    fun onApiKeyChange(text: String) {
        _state.update { it.copy(apiKey = text, justSaved = false, error = false) }
    }

    fun save() {
        val key = normalizeApiKey(_state.value.apiKey) ?: return
        viewModelScope.launch {
            try {
                repository.saveApiKey(key)
                _state.update { it.copy(apiKey = "", savedApiKey = key, justSaved = true, error = false) }
            } catch (e: IOException) {
                _state.update { it.copy(error = true) }
            }
        }
    }

    fun clear() {
        viewModelScope.launch {
            try {
                repository.clearApiKey()
                _state.value = SettingsState()
            } catch (e: IOException) {
                _state.update { it.copy(error = true) }
            }
        }
    }

    class Factory(private val repository: SettingsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(repository) as T
    }
}
