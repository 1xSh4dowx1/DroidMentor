package com.example.droidmentor.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.SettingsRepository
import com.example.core.normalizeApiKey
import com.example.droidmentor.ui.common.BaseViewModel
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

    var state by mutableStateOf(SettingsState())
        private set

    init {
        viewModelScope.launch {
            val saved = repository.getApiKey()
            state = state.copy(
                // Do not overwrite something the user already started typing.
                apiKey = state.apiKey.ifEmpty { saved.orEmpty() },
                savedApiKey = saved,
            )
        }
    }

    fun onApiKeyChange(text: String) {
        state = state.copy(apiKey = text, justSaved = false, error = false)
    }

    fun save() {
        val key = normalizeApiKey(state.apiKey) ?: return
        viewModelScope.launch {
            state = try {
                repository.saveApiKey(key)
                state.copy(apiKey = key, savedApiKey = key, justSaved = true, error = false)
            } catch (e: IOException) {
                state.copy(error = true)
            }
        }
    }

    fun clear() {
        viewModelScope.launch {
            state = try {
                repository.clearApiKey()
                SettingsState()
            } catch (e: IOException) {
                state.copy(error = true)
            }
        }
    }

    class Factory(private val repository: SettingsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(repository) as T
    }
}
