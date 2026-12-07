package com.example.droidmentor.ui.about

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.example.droidmentor.ui.common.BaseActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.droidmentor.ui.theme.DroidMentorTheme

/**
 * Activity responsible for displaying information about the app and its authors.
 */
class AboutActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DroidMentorTheme {
                AboutScreen(onBack = { finish() })
            }
        }
    }

    companion object {
        fun navigate(from: Context) {
            from.startActivity(Intent(from, AboutActivity::class.java))
        }
    }
}
