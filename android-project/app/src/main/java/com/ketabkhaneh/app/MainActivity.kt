package com.ketabkhaneh.app

import android.app.Application
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ketabkhaneh.app.database.AppThemeMode
import com.ketabkhaneh.app.database.ProfilePresentationStyle
import com.ketabkhaneh.app.designsystem.KetabkhanehTheme
import com.ketabkhaneh.app.designsystem.ReadingWorldCatalog
import com.ketabkhaneh.app.ui.KetabkhanehNavHost
import com.ketabkhaneh.app.ui.MainViewModel
import com.ketabkhaneh.app.ui.screens.AureliusSplashOverlay

class KetabkhanehApp : Application()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        var keepOsSplash = true
        splashScreen.setKeepOnScreenCondition { keepOsSplash }
        splashScreen.setOnExitAnimationListener { provider ->
            provider.remove()
        }
        // Fail-safe ceiling so OS splash can never stall cold start if storage is slow.
        Handler(Looper.getMainLooper()).postDelayed({ keepOsSplash = false }, 1200L)

        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsState()
            val prefsLoaded by viewModel.preferencesLoaded.collectAsState()
            val activeProfile by viewModel.activeProfile.collectAsState()
            val timePhase by viewModel.environmentTimePhase.collectAsState()
            val isDark = ReadingWorldCatalog.resolve(prefs.activeReadingWorld, prefs.themeMode, timePhase).colors.isDark
            val lifecycleOwner = LocalLifecycleOwner.current

            var showAureliusSplash by rememberSaveable { mutableStateOf(true) }
            val systemAnimatorZero = runCatching {
                Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
            }.getOrDefault(false)
            val splashReducedMotion = prefs.reducedMotion || systemAnimatorZero

            LaunchedEffect(prefsLoaded) {
                if (prefsLoaded) {
                    keepOsSplash = false
                }
            }

            DisposableEffect(lifecycleOwner) {
                viewModel.setSystemReducedOrBatterySave(false)
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> {
                            viewModel.setAppForeground(true)
                            viewModel.refreshEnvironmentTime()
                        }
                        Lifecycle.Event.ON_STOP -> viewModel.setAppForeground(false)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            val effectiveDarkBars = if (showAureliusSplash) {
                !(prefs.themeMode == AppThemeMode.LIGHT && prefs.activeReadingWorld == null)
            } else {
                isDark
            }

            DisposableEffect(effectiveDarkBars) {
                enableEdgeToEdge(
                    statusBarStyle = if (effectiveDarkBars) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (effectiveDarkBars) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            KetabkhanehTheme(
                themeMode = prefs.themeMode,
                readingWorld = prefs.activeReadingWorld,
                timePhase = timePhase,
                profileStyle = activeProfile?.presentationStyle ?: ProfilePresentationStyle.MAGICAL,
                fontScale = prefs.fontScale
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (prefsLoaded) {
                        KetabkhanehNavHost(viewModel = viewModel)
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ComposeColor(0xFF0B0D14))
                        )
                    }

                    if (showAureliusSplash && prefsLoaded) {
                        AureliusSplashOverlay(
                            themeMode = prefs.themeMode,
                            activeReadingWorld = prefs.activeReadingWorld,
                            reducedMotion = splashReducedMotion,
                            onFinished = { showAureliusSplash = false }
                        )
                    }
                }
            }
        }
    }
}
