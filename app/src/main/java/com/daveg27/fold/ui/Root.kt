package com.daveg27.fold.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import com.daveg27.fold.LauncherActivity
import com.daveg27.fold.LauncherState
import com.daveg27.fold.Prefs

@Composable
fun Root(act: LauncherActivity, s: LauncherState) {
    @Suppress("UNUSED_VARIABLE") val tick = s.prefsTick.value   // re-read settings when they change
    val accent = C.accents[Prefs.accent.coerceIn(0, 3)]
    MaterialTheme(colorScheme = darkColorScheme(primary = accent, background = C.bg, surface = C.card)) {
        val wide = LocalConfiguration.current.screenWidthDp >= 600   // unfolded
        Box(Modifier.fillMaxSize().background(C.bg)) {
            Home(act, s, wide, accent)

            AnimatedVisibility(s.drawer.value,
                enter = slideInVertically { it / 3 } + fadeIn(), exit = slideOutVertically { it / 3 } + fadeOut()) {
                Drawer(act, s, wide, accent)
            }
            AnimatedVisibility(s.vault.value, enter = fadeIn(), exit = fadeOut()) {
                Vault(act, s, wide)
            }
            AnimatedVisibility(s.settings.value,
                enter = slideInVertically { it / 4 } + fadeIn(), exit = fadeOut()) {
                SettingsScreen(act, s, accent)
            }
        }
        BackHandler(enabled = s.drawer.value || s.vault.value || s.settings.value) {
            when {
                s.settings.value -> s.settings.value = false
                s.vault.value -> s.vault.value = false
                else -> s.drawer.value = false
            }
        }
    }
}
