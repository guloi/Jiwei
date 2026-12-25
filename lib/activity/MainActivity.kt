package com.kus.jiwei.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.kus.jiwei.main.JiweiApp
import com.kus.jiwei.main.JiweiApplication
import com.kus.jiwei.main.LocalAppContainer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as JiweiApplication).container
        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                JiweiApp()
            }
        }
    }
}
