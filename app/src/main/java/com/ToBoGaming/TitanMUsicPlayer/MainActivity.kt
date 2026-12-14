@file:OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3WindowSizeClassApi::class,
    ExperimentalFoundationApi::class
)
package com.ToBoGaming.TitanMUsicPlayer

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import com.ToBoGaming.TitanMUsicPlayer.ui.theme.TitanMUsicPlayerTheme
import com.google.android.gms.ads.MobileAds
import java.util.Locale
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    private fun applySavedLocale(lang: String) {
        val locale = when (lang) {
            "Mandarin (Chinese)" -> Locale.CHINESE
            "French" -> Locale.FRENCH
            "Germany" -> Locale.GERMAN
            "Spanish" -> Locale.forLanguageTag("es")
            "Hindi" -> Locale.forLanguageTag("hi")
            "Russian" -> Locale.forLanguageTag("ru")
            "Arabic" -> Locale.forLanguageTag("ar")
            "Italiano" -> Locale.ITALIAN
            else -> Locale.ENGLISH
        }
        Locale.setDefault(locale)
        val config = resources.configuration
        config.setLocale(locale)
        resources.updateConfiguration(config, resources.displayMetrics)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        val lang = prefs.getString("language", "English") ?: "English"
        applySavedLocale(lang)

        enableEdgeToEdge()
        setContent {
            TitanMUsicPlayerTheme {
                val viewModel: MusicViewModel = viewModel()
                val windowSizeClass = calculateWindowSizeClass(this)
                MainContainer(viewModel, windowSizeClass)
            }
        }
    }
}

@Composable
fun MainContainer(
    viewModel: MusicViewModel = viewModel(),
    windowSizeClass: WindowSizeClass
) {
    val context = LocalContext.current
    val isPlaying by viewModel.isPlaying.collectAsState()
    var lastInteractionTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isDimmed by remember { mutableStateOf(false) }

    LaunchedEffect(isPlaying, lastInteractionTime) {
        val activity = context as? Activity
        if (isPlaying) {
            activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            while (true) {
                val timeSinceInteraction = System.currentTimeMillis() - lastInteractionTime
                if (timeSinceInteraction >= 60000L) {
                    isDimmed = true
                } else {
                    isDimmed = false
                    delay(60000L - timeSinceInteraction)
                    continue
                }
                delay(1000L)
            }
        } else {
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            isDimmed = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            (context as? Activity)?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val screen by viewModel.screen.collectAsState()
    
    Box(modifier = Modifier
        .fillMaxSize()
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent()
                    lastInteractionTime = System.currentTimeMillis()
                    isDimmed = false
                }
            }
        }
    ) {
        ContentMain(viewModel, screen, windowSizeClass)
        
        if (isDimmed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            awaitPointerEvent()
                            lastInteractionTime = System.currentTimeMillis()
                            isDimmed = false
                        }
                    }
            )
        }
    }
}

@Composable
fun ContentMain(
    viewModel: MusicViewModel, 
    screen: AppScreen,
    windowSizeClass: WindowSizeClass
) {
    val context = LocalContext.current
    val showEqualizer by viewModel.showEqualizer.collectAsState()
    val showSplash by viewModel.showSplash.collectAsState()
    val eqBands by viewModel.eqBands.collectAsState()
    val eqLevels by viewModel.eqLevels.collectAsState()
    val eqPresets by viewModel.eqPresets.collectAsState()
    val currentSoundEffect by viewModel.currentSoundEffect.collectAsState()
    val sleepTimer by viewModel.sleepTimerMillis.collectAsState()
    
    // Permissions logic
    val perms = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.RECORD_AUDIO
            )
        }
    }

    var hasPermission by remember {
        val allGranted = perms.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        mutableStateOf<Boolean>(allGranted)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPermission = results.values.all { it }
        if (hasPermission) {
            viewModel.initController(context)
            viewModel.loadSongs(context)
        }
    }

    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.loadSongs(context)
        }
    }

    SideEffect {
        viewModel.setDeleteLauncher(deleteLauncher)
    }

    LaunchedEffect(hasPermission) {
        if (!hasPermission) {
            permissionLauncher.launch(perms)
        } else {
            viewModel.initController(context)
            viewModel.loadSongs(context)
        }
    }

    BackHandler(enabled = screen != AppScreen.MAIN_MENU && screen != AppScreen.BROWSER) {
        viewModel.navigateTo(AppScreen.MAIN_MENU)
    }

    if (showEqualizer) {
        EqualizerDialog(
            viewModel = viewModel,
            bands = eqBands,
            levels = eqLevels,
            presets = eqPresets,
            currentSoundEffect = currentSoundEffect,
            sleepTimer = sleepTimer,
            onLevelChange = { band: Int, level: Int -> viewModel.updateEqBand(band, level) },
            onPresetSelect = { index: Int -> viewModel.applyPreset(index) },
            onEffectSelect = { effect: String -> viewModel.applySoundEffect(effect) },
            onSleepTimerChange = { mins: Int -> viewModel.startSleepTimer(mins) },
            onDismiss = { viewModel.toggleEqualizer(false) }
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(DarkBg)) {
        // Main Screen Background Glows
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonPink.copy(0.1f), Color.Transparent),
                    center = Offset(size.width * 0.9f, size.height * 0.1f),
                    radius = size.width * 0.7f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonCyan.copy(0.1f), Color.Transparent),
                    center = Offset(size.width * 0.1f, size.height * 0.9f),
                    radius = size.width * 0.7f
                )
            )
        }

        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            Box(modifier = Modifier.weight(1f)) {
                if (!hasPermission) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.permissions_required), color = NeonCyan)
                    }
                } else {
                    when (screen) {
                        AppScreen.MAIN_MENU -> MainMenu(viewModel, windowSizeClass)
                        AppScreen.LIBRARY -> LibraryScreen(viewModel, windowSizeClass)
                        AppScreen.PLAYER -> PlayerScreen(viewModel, windowSizeClass)
                        AppScreen.PLAYLISTS -> PlaylistScreen(viewModel, windowSizeClass)
                        AppScreen.BROWSER -> BrowserScreen(viewModel, windowSizeClass)
                        AppScreen.WELCOME -> WelcomeScreen(viewModel)
                    }
                }
            }
            // Banner Ad
            BannerAd()
            
            // Ad Inspector Trigger (Double tap on empty space below banner)
            Spacer(
                modifier = Modifier
                    .height(48.dp)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                MobileAds.openAdInspector(context) { error ->
                                    if (error != null) {
                                        Log.e("AdInspector", "Error: ${error.message}")
                                    }
                                }
                            }
                        )
                    }
            )
        }

        if (showSplash) {
            GoldenTitanSplash(onFinished = { viewModel.dismissSplash() })
        }
    }
}
