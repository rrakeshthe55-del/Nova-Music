package com.dhun.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.dhun.music.ui.nav.DhunRoot
import com.dhun.music.ui.theme.DhunTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DhunTheme {
                DhunRoot()
            }
        }
    }
}
