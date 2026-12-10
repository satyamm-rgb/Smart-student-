package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.SmartStudentDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.SmartStudentRepository
import com.example.ui.navigation.SmartStudentApp
import com.example.ui.theme.SmartStudentTheme
import com.example.ui.viewmodel.SmartStudentViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = SmartStudentDatabase.getInstance(applicationContext)
        val repository = SmartStudentRepository(database)
        val preferencesRepository = UserPreferencesRepository(applicationContext)
        val factory = SmartStudentViewModel.Factory(repository, preferencesRepository)

        setContent {
            val viewModel: SmartStudentViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SmartStudentTheme(themeMode = uiState.preferences.themeMode) {
                SmartStudentApp(viewModel = viewModel)
            }
        }
    }
}
