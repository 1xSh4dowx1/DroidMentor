package com.example.droidmentor.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.droidmentor.ui.common.BaseActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.droidmentor.preferences.appContainer
import com.example.droidmentor.ui.theme.DroidMentorTheme

/**
 * Activity responsible for displaying the settings screen (the Gemini API key).
 */
class SettingsActivity : BaseActivity() {

    private val viewModel by viewModels<SettingsViewModel> {
        SettingsViewModel.Factory(appContainer.settingsRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DroidMentorTheme {
                SettingsScreen(viewModel = viewModel, onBack = { finish() })
            }
        }
    }

    companion object {
        fun navigate(from: Context) {
            from.startActivity(Intent(from, SettingsActivity::class.java))
        }
    }
}
