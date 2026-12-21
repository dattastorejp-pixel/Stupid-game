package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ArcadeArenaScreen
import com.example.ui.GameModals
import com.example.ui.MainMenuScreen
import com.example.ui.MetaProgressionScreen
import com.example.ui.SystemsDrawerOverlay
import com.example.ui.theme.AdsGameTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            AdsGameTheme {
                val vm: GameViewModel = viewModel()
                val screen by vm.currentScreen.collectAsStateWithLifecycle()

                LaunchedEffect(Unit) {
                    var lastNanos = 0L
                    while (true) {
                        withFrameNanos { now ->
                            if (lastNanos != 0L) {
                                val dt = (now - lastNanos) / 1_000_000_000.0
                                vm.stepFrame(dt)
                            }
                            lastNanos = now
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (screen) {
                        AppScreen.MAIN_MENU -> MainMenuScreen(
                            vm = vm,
                            onExit = { finish() }
                        )
                        AppScreen.META_PROGRESSION -> MetaProgressionScreen(vm = vm)
                        AppScreen.GAME_PLAY -> {
                            ArcadeArenaScreen(vm = vm)
                            SystemsDrawerOverlay(vm = vm)
                        }
                    }
                    GameModals(vm = vm)
                }
            }
        }
    }
}
