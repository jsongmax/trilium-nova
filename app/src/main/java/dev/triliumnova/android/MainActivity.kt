package dev.triliumnova.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.triliumnova.android.data.model.ThemePreference
import dev.triliumnova.android.ui.NovaViewModel
import dev.triliumnova.android.ui.NovaViewModelFactory
import dev.triliumnova.android.ui.TriliumNovaApp
import dev.triliumnova.android.ui.theme.TriliumAndroidTheme

class MainActivity : ComponentActivity() {
    private val viewModel: NovaViewModel by viewModels {
        NovaViewModelFactory((application as TriliumNovaApplication).container.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (state.themePreference) {
                ThemePreference.System -> systemDark
                ThemePreference.Light -> false
                ThemePreference.Dark -> true
            }
            TriliumAndroidTheme(darkTheme = darkTheme, dynamicColor = false) {
                TriliumNovaApp(state = state, viewModel = viewModel)
            }
        }
    }
}
