package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.AppContent
import com.example.ui.theme.SsmsTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Configure Firebase App Check before Compose UI, ViewModels, or any Firebase AI/Firestore call.
    configureAppCheck(this, intent)

    enableEdgeToEdge()
    setContent {
      SsmsTheme {
        AppContent()
      }
    }
  }
}
