package com.ezcaring.px

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.ezcaring.px.navigation.AppNavigation
import com.ezcaring.px.ui.theme.EzcaringPxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            EzcaringPxTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var isLoggedIn by remember { mutableStateOf(false) }
                    
                    AppNavigation(
                        isLoggedIn = isLoggedIn,
                        onLoginSuccess = { isLoggedIn = true },
                        onLogout = { isLoggedIn = false }
                    )
                }
            }
        }
    }
}
