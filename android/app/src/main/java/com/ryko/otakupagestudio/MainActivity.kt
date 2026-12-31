package com.ryko.otakupagestudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import androidx.compose.runtime.Composable
import com.ryko.otakupagestudio.navigation.StudioNavigation
import com.ryko.otakupagestudio.ui.theme.OtakuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SingletonImageLoader.setSafe { context ->
            ImageLoader.Builder(context)
                .crossfade(250)
                .memoryCache {
                    MemoryCache.Builder()
                        .maxSizePercent(context, 0.25)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(context.cacheDir.resolve("otaku_image_cache"))
                        .maxSizePercent(0.03)
                        .build()
                }
                .build()
        }
        setContent {
            OtakuTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    StudioNavigation()
                }
            }
        }
    }
}
