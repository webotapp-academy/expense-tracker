package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.VerdantDatabase
import com.example.data.model.ThemeMode
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FinanceRepository
import com.example.ui.VerdantApp
import com.example.ui.theme.VerdantTheme
import com.example.ui.viewmodel.FinanceViewModel
import com.example.ui.viewmodel.FinanceViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = VerdantDatabase.getInstance(applicationContext)
        val financeRepository = FinanceRepository(database)
        val preferencesRepository = UserPreferencesRepository(applicationContext)
        val viewModelFactory = FinanceViewModelFactory(financeRepository, preferencesRepository)

        setContent {
            val viewModel: FinanceViewModel = viewModel(factory = viewModelFactory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val darkTheme = when (uiState.preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            VerdantTheme(darkTheme = darkTheme) {
                VerdantApp(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}
