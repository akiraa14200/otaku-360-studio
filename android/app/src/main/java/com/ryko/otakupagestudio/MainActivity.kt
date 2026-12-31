package com.ryko.otakupagestudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import com.ryko.otakupagestudio.navigation.StudioNavigation
import com.ryko.otakupagestudio.ui.theme.OtakuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OtakuTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    StudioNavigation()
                }
            }
        }
    }
}
