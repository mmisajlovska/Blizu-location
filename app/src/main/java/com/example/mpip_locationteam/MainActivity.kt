package com.example.mpip_locationteam

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.mpip_locationteam.ui.navigation.AppNavHost
import mk.ukim.finki.blizu.core.designsystem.FinkiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FinkiTheme {
                AppNavHost()
            }
        }
    }
}
