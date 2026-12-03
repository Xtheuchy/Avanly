package com.theuchy.avanly

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theuchy.avanly.core.designsystem.theme.AvanlyTheme
import com.theuchy.avanly.core.navigation.AvanlyApp
import com.theuchy.avanly.domain.model.UserPreferences
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AvanlyApplication).container

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val preferences by container.userPreferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = UserPreferences())
            val scope = rememberCoroutineScope()

            AvanlyTheme(
                themeMode = preferences.themeMode,
                accentColor = preferences.accentColor,
                iconStyle = preferences.iconStyle
            ) {
                AvanlyApp(
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    preferences = preferences,
                    onSelectAccentColor = { color ->
                        scope.launch { container.userPreferencesRepository.setAccentColor(color) }
                    },
                    onSelectThemeMode = { mode ->
                        scope.launch { container.userPreferencesRepository.setThemeMode(mode) }
                    },
                    onSelectIconStyle = { style ->
                        scope.launch { container.userPreferencesRepository.setIconStyle(style) }
                    }
                )
            }
        }
    }
}
