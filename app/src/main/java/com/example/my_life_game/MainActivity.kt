package com.example.my_life_game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels

class MainActivity : ComponentActivity() {
    private val vm: LifeGameViewModel by viewModels { LifeGameViewModel.Factory(application) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationSupport.createChannels(this)
        NotificationSupport.schedule(this)
        setContent {
            LifeGameTheme {
                LifeGameApp(vm)
            }
        }
    }
}

