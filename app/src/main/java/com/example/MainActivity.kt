package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.AttamamAppRoot
import com.example.ui.theme.AttamamTheme
import com.example.viewmodel.ThemeViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val themeViewModel: ThemeViewModel = viewModel()
      val appearance by themeViewModel.appearance.collectAsStateWithLifecycle()
      AttamamTheme(appearance = appearance) {
        AttamamAppRoot(themeViewModel = themeViewModel)
      }
    }
  }
}
