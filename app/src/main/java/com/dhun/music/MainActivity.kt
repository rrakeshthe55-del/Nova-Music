package com.dhun.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.dhun.music.ui.nav.DhunRoot
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Theme is applied inside DhunRoot, because it follows the saved light/dark setting.
        setContent {
            DhunRoot()
        }
    }
}
