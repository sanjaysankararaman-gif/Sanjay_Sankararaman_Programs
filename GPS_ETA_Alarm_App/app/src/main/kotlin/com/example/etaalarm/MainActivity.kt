package com.example.etaalarm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.etaalarm.ui.theme.ETAAlarmTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    enableEdgeToEdge()
    setContent {
      var darkTheme by remember { mutableStateOf(AppPreferences.get(this, AppPreferences.KEY_DARK_THEME, false)) }
      ETAAlarmTheme(darkTheme = darkTheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          MainNavigation(darkTheme = darkTheme, onDarkThemeChange = {
            darkTheme = it
            AppPreferences.set(this, AppPreferences.KEY_DARK_THEME, it)
          })
        }
      }
    }
  }
}
