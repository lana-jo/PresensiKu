package com.presensiku.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.presensiku.app.ui.PresensiApp

/** Titik masuk utama aplikasi PresensiKu. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PresensiApp((application as PresensiApplication).container)
        }
    }
}
