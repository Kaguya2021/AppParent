package com.parentguard.saper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.parentguard.saper.ui.SaperApp
import com.parentguard.shared.theme.ParentGuardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ParentGuardTheme {
                SaperApp()
            }
        }
    }
}
