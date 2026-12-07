package com.ecosnap.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ecosnap.app.core.theme.EcoSnapTheme
import com.ecosnap.app.presentation.navigation.EcoSnapRoot
import com.ecosnap.app.presentation.viewmodel.AppSessionViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val sessionViewModel: AppSessionViewModel = hiltViewModel()
            val isDark by sessionViewModel.isDarkTheme.collectAsStateWithLifecycle()
            EcoSnapTheme(darkTheme = isDark) {
                EcoSnapRoot(sessionViewModel = sessionViewModel)
            }
        }
    }
}
