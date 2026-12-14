package com.ToBoGaming.TitanMUsicPlayer

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.LoadAdError
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.ToBoGaming.TitanMUsicPlayer.Themes
import com.ToBoGaming.TitanMUsicPlayer.DarkBg
import com.ToBoGaming.TitanMUsicPlayer.NeonCyan
import com.ToBoGaming.TitanMUsicPlayer.NeonPink
import com.ToBoGaming.TitanMUsicPlayer.NeonGreen
import com.ToBoGaming.TitanMUsicPlayer.NeonWhite
import com.ToBoGaming.TitanMUsicPlayer.Gold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import java.io.File
import kotlin.math.*

@Composable
fun WelcomeScreen(viewModel: MusicViewModel) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg),
        contentAlignment = Alignment.Center
    ) {
        // Background Glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonCyan.copy(0.15f), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.2f),
                    radius = size.width * 0.8f
                )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                Icons.Default.Headset,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier
                    .size(100.dp)
                    .shadow(20.dp, CircleShape, spotColor = NeonCyan)
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Text(
                stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black),
                color = NeonCyan,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                stringResource(R.string.welcome_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            CircularProgressIndicator(
                color = NeonPink,
                modifier = Modifier.size(48.dp),
                strokeWidth = 4.dp
            )
            
            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { viewModel.dismissWelcome() },
                colors = ButtonDefaults.buttonColors(containerColor = NeonPink),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .shadow(10.dp, RoundedCornerShape(12.dp), spotColor = NeonPink)
                    .neonBorder(2.dp, RoundedCornerShape(12.dp))
            ) {
                Text(
                    stringResource(R.string.get_started),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}


@Composable
fun GoldenTitanSplash(onFinished: () -> Unit) {
    val animationDuration = 3500
    var startAnim by remember { mutableStateOf(false) }
    
    LaunchedEffect(Unit) {
        playStartupChime()
        delay(100)
        startAnim = true
        delay(animationDuration.toLong())
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .zIndex(1000f),
        contentAlignment = Alignment.Center
    ) {
        // Searchlight effect in background
        val infiniteTransition = rememberInfiniteTransition(label = "rays")
        val rayAngle by infiniteTransition.animateFloat(
            initialValue = -35f,
            targetValue = 35f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "rayAngle"
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height * 1.05f)
            // Searchlights
            rotate(rayAngle, center) {
                drawPath(
                    path = Path().apply {
                        moveTo(center.x - 60.dp.toPx(), center.y)
                        lineTo(center.x - 450.dp.toPx(), -size.height)
                        lineTo(center.x + 200.dp.toPx(), -size.height)
                        close()
                    },
                    brush = Brush.verticalGradient(
                        colors = listOf(Gold.copy(0.35f), Color.Transparent),
                        startY = size.height,
                        endY = 0f
                    )
                )
            }
            rotate(-rayAngle, center) {
                drawPath(
                    path = Path().apply {
                        moveTo(center.x + 60.dp.toPx(), center.y)
                        lineTo(center.x - 200.dp.toPx(), -size.height)
                        lineTo(center.x + 450.dp.toPx(), -size.height)
                        close()
                    },
                    brush = Brush.verticalGradient(
                        colors = listOf(Gold.copy(0.35f), Color.Transparent),
                        startY = size.height,
                        endY = 0f
                    )
                )
            }
        }

        GoldenTitanSplashContent(startAnim = startAnim)
    }
}

@Composable
fun GoldenTitanSplashContent(startAnim: Boolean) {
    val letters = listOf("T", "I", "T", "A", "N")
    val rainbowColors = listOf(
        Color(0xFFFF0000), Color(0xFFFF7F00), Color(0xFFFFFF00),
        Color(0xFF00FF00), Color(0xFF00FFFF), Color(0xFF0000FF),
        Color(0xFF8B00FF)
    )
    
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Logo Icon
        val logoAlpha by animateFloatAsState(
            targetValue = if (startAnim) 1f else 0f,
            animationSpec = tween(durationMillis = 2000, delayMillis = 500),
            label = "logoAlpha"
        )
        val logoScale by animateFloatAsState(
            targetValue = if (startAnim) 1f else 0.4f,
            animationSpec = tween(durationMillis = 2000, delayMillis = 500, easing = LinearOutSlowInEasing),
            label = "logoScale"
        )
        
        Image(
            painter = painterResource(id = R.drawable.ic_titan_logo_foreground),
            contentDescription = null,
            modifier = Modifier
                .size(240.dp)
                .graphicsLayer(
                    alpha = logoAlpha,
                    scaleX = logoScale,
                    scaleY = logoScale
                )
        )
        
        Spacer(modifier = Modifier.height(48.dp))

        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            letters.forEachIndexed { index, letter ->
                val xInitial = if (index % 2 == 0) (-1500).dp else 1500.dp
                val yInitial = if (index < 2) (-800).dp else 800.dp
                
                val xPos by animateDpAsState(
                    targetValue = if (startAnim) 0.dp else xInitial,
                    animationSpec = tween(durationMillis = 2500, delayMillis = index * 120, easing = LinearOutSlowInEasing),
                    label = "xPos"
                )
                val yPos by animateDpAsState(
                    targetValue = if (startAnim) 0.dp else yInitial,
                    animationSpec = tween(durationMillis = 2500, delayMillis = index * 120, easing = LinearOutSlowInEasing),
                    label = "yPos"
                )
                val alpha by animateFloatAsState(
                    targetValue = if (startAnim) 1f else 0f,
                    animationSpec = tween(durationMillis = 1500, delayMillis = index * 150),
                    label = "alpha"
                )
                val scale by animateFloatAsState(
                    targetValue = if (startAnim) 1f else 0f,
                    animationSpec = tween(durationMillis = 2500, delayMillis = index * 120, easing = LinearOutSlowInEasing),
                    label = "scale"
                )
                val rotation by animateFloatAsState(
                    targetValue = if (startAnim) 0f else (if (index % 2 == 0) -270f else 270f),
                    animationSpec = tween(durationMillis = 2500, delayMillis = index * 120),
                    label = "rotation"
                )

                Text(
                    text = letter,
                    modifier = Modifier
                        .offset(x = xPos, y = yPos)
                        .graphicsLayer(
                            alpha = alpha,
                            scaleX = scale,
                            scaleY = scale,
                            rotationZ = rotation
                        ),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 110.sp,
                        letterSpacing = 4.sp,
                        shadow = Shadow(
                            color = Gold.copy(alpha = 0.6f),
                            offset = Offset(0f, 0f),
                            blurRadius = 30f
                        ),
                        brush = Brush.verticalGradient(
                            colors = if (startAnim) rainbowColors else listOf(
                                Color(0xFFFFF9C4), // LightGold
                                Color(0xFFFFD700), // Gold
                                Color(0xFFDAA520), // Goldenrod
                                Color(0xFFB8860B), // DarkGoldenrod
                                Color(0xFF8B4513)  // SaddleBrown
                            ),
                        )
                    )
                )
            }
        }
        
        Spacer(modifier = Modifier.height(28.dp))
        
        val subtitleAlpha by animateFloatAsState(
            targetValue = if (startAnim) 0.95f else 0f,
            animationSpec = tween(durationMillis = 1500, delayMillis = 2200),
            label = "subtitleAlpha"
        )
        Text(
            "MUSIC PLAYER",
            color = Gold.copy(alpha = subtitleAlpha),
            style = MaterialTheme.typography.labelLarge.copy(
                letterSpacing = 12.sp,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                shadow = Shadow(
                    color = Gold.copy(alpha = 0.4f),
                    offset = Offset(0f, 0f),
                    blurRadius = 10f
                )
            ),
            modifier = Modifier.graphicsLayer(alpha = subtitleAlpha)
        )
    }
}


@Composable
fun MainMenu(viewModel: MusicViewModel, windowSizeClass: WindowSizeClass) {
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            modifier = Modifier.neonBorder(2.dp, RoundedCornerShape(28.dp)),
            containerColor = DarkBg,
            title = { Text(stringResource(R.string.exit_warning_title), color = NeonCyan) },
            text = { Text(stringResource(R.string.exit_warning_message), color = Color.White) },
            confirmButton = {
                TextButton(onClick = { 
                    android.os.Process.killProcess(android.os.Process.myPid())
                }) {
                    Text(stringResource(R.string.yes), color = NeonPink)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(stringResource(R.string.cancel), color = NeonCyan)
                }
            }
        )
    }

    if (showLanguageDialog) {
        LanguageDialog(viewModel) { showLanguageDialog = false }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            modifier = Modifier.neonBorder(2.dp, RoundedCornerShape(28.dp)),
            containerColor = DarkBg,
            title = { Text(stringResource(R.string.choose_theme), color = NeonCyan) },
            text = {
                LazyColumn {
                    items(Themes) { theme ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    viewModel.setTheme(theme)
                                    showThemeDialog = false 
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(theme.mainColor, CircleShape)
                                    .neonBorder(1.dp, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(theme.name, color = Color.White)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text(stringResource(R.string.close), color = NeonPink)
                }
            }
        )
    }

    val isExpanded = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        // Large Central Glow Background
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonPink.copy(0.15f), NeonCyan.copy(0.1f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.4f),
                    radius = size.width * 0.9f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isExpanded) 64.dp else 32.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(60.dp))

            // Centered Header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Headset,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier
                        .size(80.dp)
                        .shadow(20.dp, CircleShape, spotColor = NeonCyan)
                        .neonBorder(2.dp, CircleShape)
                )
                Text(
                    "Titan",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                    color = NeonCyan
                )
                Text(
                    "Music",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = NeonPink,
                    modifier = Modifier.offset(y = (-8).dp)
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Daily Music Fact Card
            val context = LocalContext.current
            val factsRepository = remember { MusicFactsRepository(context) }
            val factsViewModel: MusicFactsViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    return MusicFactsViewModel(factsRepository) as T
                }
            })
            DidYouKnowCard(factsViewModel)

            Spacer(modifier = Modifier.height(24.dp))

            // Menu Buttons
            MenuButton(stringResource(R.string.menu_playlists), Icons.Default.PlaylistPlay, NeonPink) {
                viewModel.navigateTo(AppScreen.PLAYLISTS)
            }
            MenuButton(stringResource(R.string.recently_added_tab), Icons.Default.History, NeonCyan) {
                viewModel.selectPlaylist("Recently Added")
                viewModel.navigateTo(AppScreen.PLAYLISTS)
            }
            MenuButton(stringResource(R.string.most_played_tab), Icons.Default.Star, NeonGreen) {
                viewModel.selectPlaylist("Most Played")
                viewModel.navigateTo(AppScreen.PLAYLISTS)
            }
            MenuButton(stringResource(R.string.menu_library), Icons.Default.LibraryMusic, NeonPink) {
                viewModel.navigateTo(AppScreen.LIBRARY)
            }
            MenuButton(stringResource(R.string.menu_now_playing), Icons.Default.PlayArrow, NeonCyan) {
                viewModel.navigateTo(AppScreen.PLAYER)
            }
            MenuButton(stringResource(R.string.menu_browser), Icons.Default.Public, NeonGreen) {
                viewModel.navigateTo(AppScreen.BROWSER)
            }
            MenuButton(stringResource(R.string.menu_equalizer), Icons.Default.Tune, NeonCyan) {
                viewModel.toggleEqualizer(true)
            }
            MenuButton(stringResource(R.string.menu_themes), Icons.Default.Palette, NeonPink) {
                showThemeDialog = true
            }
            MenuButton(stringResource(R.string.menu_language), Icons.Default.Language, NeonGreen) {
                showLanguageDialog = true
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            MenuButton(stringResource(R.string.menu_exit), Icons.Default.ExitToApp, NeonPink) {
                showExitDialog = true
            }

            Spacer(modifier = Modifier.height(32.dp))
            MiniPlayer(viewModel)
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun MenuButton(title: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(vertical = 8.dp)
            .shadow(12.dp, RoundedCornerShape(36.dp), spotColor = color)
            .neonBorder(2.dp, RoundedCornerShape(36.dp))
            .clickable { onClick() },
        color = LcdDark.copy(alpha = 0.8f),
        shape = RoundedCornerShape(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(20.dp))
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                ),
                color = color
            )
        }
    }
}

@Composable
fun BrowserScreen(viewModel: MusicViewModel, windowSizeClass: WindowSizeClass) {
    val context = LocalContext.current
    val isExpanded = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.navigateTo(AppScreen.MAIN_MENU) }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
            }
            Text(
                "TITAN BROWSER",
                style = MaterialTheme.typography.headlineSmall,
                color = NeonCyan,
                fontWeight = FontWeight.Black
            )
        }

        AndroidView(
            factory = {
                WebView(it).apply {
                    settings.javaScriptEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {}
                        override fun onPageFinished(view: WebView?, url: String?) {}
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            return false
                        }
                    }
                    loadUrl("https://www.google.com")
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
        
        MiniPlayer(viewModel)
    }
}

@Composable
fun PlaylistScreen(viewModel: MusicViewModel, windowSizeClass: WindowSizeClass) {
    val playlists by viewModel.userPlaylists.collectAsState()
    val selectedPlaylist by viewModel.selectedPlaylistName.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    val context = LocalContext.current
    
    val isExpanded = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded

    BackHandler(enabled = selectedPlaylist != null) {
        viewModel.selectPlaylist(null)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
            .padding(if (isExpanded) 32.dp else 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = { 
                if (selectedPlaylist != null) viewModel.selectPlaylist(null)
                else viewModel.navigateTo(AppScreen.MAIN_MENU) 
            }) {
                Icon(
                    if (selectedPlaylist != null) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack, 
                    contentDescription = "Back", 
                    tint = NeonPink
                )
            }
            Text(
                selectedPlaylist ?: stringResource(R.string.playlists_title),
                style = MaterialTheme.typography.headlineMedium,
                color = NeonPink,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.weight(1f))
            if (selectedPlaylist == null) {
                IconButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Create", tint = NeonCyan)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (selectedPlaylist == null) {
            LazyColumn(modifier = Modifier.weight(1f)) {
                // Smart Playlists
                item {
                    Text(
                        stringResource(R.string.smart_playlists_header),
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan,
                        modifier = Modifier.padding(bottom = 12.dp, top = 8.dp)
                    )
                }
                item {
                    PlaylistTab(stringResource(R.string.recently_added_tab), isSelected = false, isExpanded = isExpanded, icon = Icons.Default.History, color = NeonCyan) {
                        viewModel.selectPlaylist("Recently Added")
                    }
                }
                item {
                    PlaylistTab(stringResource(R.string.most_played_tab), isSelected = false, isExpanded = isExpanded, icon = Icons.Default.Star, color = NeonGreen) {
                        viewModel.selectPlaylist("Most Played")
                    }
                }
                
                item { Spacer(modifier = Modifier.height(24.dp)) }

                // Custom User Playlists
                item {
                    Text(
                        stringResource(R.string.my_playlists_header),
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonPink,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
                items(playlists.keys.toList()) { name ->
                    var showDeleteDialog by remember { mutableStateOf(false) }
                    
                    if (showDeleteDialog) {
                        AlertDialog(
                            onDismissRequest = { showDeleteDialog = false },
                            modifier = Modifier.neonBorder(2.dp, RoundedCornerShape(28.dp)),
                            containerColor = LcdDark,
                            title = { Text(stringResource(R.string.delete_playlist_confirm), color = NeonPink) },
                            text = { Text(stringResource(R.string.delete_playlist_warning, name), color = Color.White) },
                            confirmButton = {
                                TextButton(onClick = {
                                    viewModel.deletePlaylist(name)
                                    showDeleteDialog = false
                                }) {
                                    Text(stringResource(R.string.delete), color = NeonPink)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showDeleteDialog = false }) {
                                    Text(stringResource(R.string.cancel), color = NeonCyan)
                                }
                            }
                        )
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        PlaylistTab(name, isSelected = false, isExpanded = isExpanded, icon = Icons.Default.PlaylistPlay, color = NeonPink) {
                            viewModel.selectPlaylist(name)
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = NeonPink.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        } else {
            val songs = when (selectedPlaylist) {
                "Recently Added" -> viewModel.recentlyAdded.collectAsState().value
                "Most Played" -> viewModel.mostPlayed.collectAsState().value
                else -> {
                    val songIds = playlists[selectedPlaylist]?.songIds ?: emptySet()
                    val allSongs by viewModel.songList.collectAsState()
                    allSongs.filter { songIds.contains(it.id) }
                }
            }
            
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(songs) { song ->
                    SongListItem(song, viewModel, context)
                }
            }
        }
        
        MiniPlayer(viewModel)
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            modifier = Modifier.neonBorder(2.dp, RoundedCornerShape(28.dp)),
            containerColor = LcdDark,
            title = { Text("New Playlist", color = NeonCyan) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Playlist Name", color = Color.Gray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = Color.Gray
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistName.isNotBlank()) {
                        viewModel.createPlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreateDialog = false
                    }
                }) {
                    Text("Create", color = NeonCyan)
                }
            }
        )
    }
}

@Composable
fun PlaylistTab(
    name: String, 
    isSelected: Boolean, 
    isExpanded: Boolean, 
    icon: ImageVector = Icons.Default.PlaylistPlay,
    color: Color = NeonPink,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(vertical = 6.dp)
            .clickable { onClick() },
        color = if (isSelected) color.copy(alpha = 0.2f) else LcdDark.copy(alpha = 0.5f),
        shape = RoundedCornerShape(36.dp),
        border = BorderStroke(1.dp, if (isSelected) color else color.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isSelected) color else Color.White
            )
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = color.copy(alpha = 0.5f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongListItem(song: Song, viewModel: MusicViewModel, context: Context) {
    val userPlaylists by viewModel.userPlaylists.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val selectedSongIds by viewModel.selectedSongIds.collectAsState()
    val isSelected = selectedSongIds.contains(song.id)

    var showMenu by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    
    var songToChangeArt by remember { mutableStateOf<Song?>(null) }
    val pickSongArtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            songToChangeArt?.let { song ->
                viewModel.setSongCustomArt(song.id, it)
            }
        }
    }
    
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRingtoneCutter by remember { mutableStateOf(false) }
    
    val showSongDetails by viewModel.showSongDetails.collectAsState()
    val customSongArts by viewModel.customSongArts.collectAsState()
    val songArt = customSongArts[song.id]

    ListItem(
        modifier = Modifier.combinedClickable(
            onClick = { 
                if (isSelectionMode) {
                    viewModel.toggleSelection(song.id)
                } else {
                    viewModel.playSong(song)
                }
            },
            onLongClick = {
                viewModel.toggleSelection(song.id)
            }
        ),
        colors = ListItemDefaults.colors(
            containerColor = if (isSelected) NeonCyan.copy(alpha = 0.1f) else Color.Transparent
        ),
        headlineContent = { 
            Text(song.title, color = Color.White, maxLines = 1) 
        },
        supportingContent = { 
            Column {
                Text(song.artist, color = NeonCyan.copy(0.7f), maxLines = 1)
                if (showSongDetails) {
                    Text(song.album, color = Color.Gray, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
            }
        },
        leadingContent = { 
            if (isSelectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { viewModel.toggleSelection(song.id) },
                    colors = CheckboxDefaults.colors(checkedColor = NeonPink, uncheckedColor = NeonCyan)
                )
            } else {
                if (showSongDetails) {
                    Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)).background(LcdDark)) {
                        if (songArt != null) {
                            AsyncImage(
                                model = songArt,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                Icons.Default.MusicNote, 
                                contentDescription = null, 
                                tint = NeonPink,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                } else {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = NeonPink)
                }
            }
        },
        trailingContent = {
            if (!isSelectionMode) {
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = NeonCyan)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(LcdDark)
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.play_next), color = Color.White) },
                            onClick = {
                                viewModel.playNext(song)
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.add_to_queue), color = Color.White) },
                            onClick = {
                                viewModel.addToQueue(song)
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.add_remove_playlist), color = Color.White) },
                            onClick = {
                                showPlaylistPicker = true
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.change_album_cover), color = Color.White) },
                            onClick = {
                                songToChangeArt = song
                                pickSongArtLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.set_as_ringtone), color = Color.White) },
                            onClick = {
                                showRingtoneCutter = true
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_song), color = Color.Red) },
                            onClick = {
                                showDeleteConfirm = true
                                showMenu = false
                            }
                        )
                    }
                }
            }
        }
    )

    if (showRingtoneCutter) {
        RingtoneCutterDialog(
            song = song,
            onConfirm = { start: Long, end: Long ->
                viewModel.setAsRingtone(context, song, start, end)
                showRingtoneCutter = false
            },
            onDismiss = { showRingtoneCutter = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            modifier = Modifier.neonBorder(2.dp, RoundedCornerShape(28.dp)),
            containerColor = LcdDark,
            title = { Text(stringResource(R.string.delete_song_confirm), color = NeonPink) },
            text = { Text(stringResource(R.string.delete_song_warning, song.title), color = Color.White) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSong(context, song)
                    showDeleteConfirm = false
                }) {
                    Text(stringResource(R.string.delete), color = NeonPink)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel), color = NeonCyan)
                }
            }
        )
    }

    if (showPlaylistPicker) {
        PlaylistPickerDialog(
            playlists = userPlaylists.keys.toList(),
            onPlaylistSelected = { name ->
                viewModel.toggleSongInPlaylist(song.id, name)
            },
            onDismiss = { showPlaylistPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(viewModel: MusicViewModel, windowSizeClass: WindowSizeClass) {
    val context = LocalContext.current
    val songs by viewModel.songList.collectAsState()
    val folders by viewModel.folderList.collectAsState()
    val viewMode by viewModel.libraryViewMode.collectAsState()
    val sortType by viewModel.sortType.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val selectedSongIds by viewModel.selectedSongIds.collectAsState()
    val userPlaylists by viewModel.userPlaylists.collectAsState()

    var showMultiPlaylistPicker by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(selectedFolder) {
        viewModel.selectFolder(selectedFolder)
    }
    
    val isExpanded = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded

    LaunchedEffect(Unit) { viewModel.loadSongs(context) }

    BackHandler(enabled = isSelectionMode || selectedFolder != null) {
        if (isSelectionMode) viewModel.clearSelection()
        else if (selectedFolder != null) selectedFolder = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(if (isExpanded) 32.dp else 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { 
                    if (isSelectionMode) viewModel.clearSelection()
                    else if (selectedFolder != null) selectedFolder = null
                    else viewModel.navigateTo(AppScreen.MAIN_MENU) 
                }) {
                    Icon(
                        if (isSelectionMode || selectedFolder != null) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack, 
                        contentDescription = "Back", 
                        tint = NeonCyan,
                        modifier = Modifier.size(if (isExpanded) 32.dp else 24.dp)
                    )
                }
                Text(
                    text = when {
                        isSelectionMode -> stringResource(R.string.selected_count, selectedSongIds.size)
                        selectedFolder != null -> File(selectedFolder!!).name
                        else -> stringResource(R.string.library_title)
                    },
                    style = if (isExpanded) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium, 
                    color = NeonCyan,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.weight(1f))
                
                if (selectedFolder == null && !isSelectionMode) {
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort", tint = NeonCyan, modifier = Modifier.size(if (isExpanded) 32.dp else 24.dp))
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            containerColor = LcdDark
                        ) {
                            SortType.entries.forEach { type ->
                                DropdownMenuItem(
                                    text = { 
                                        Text(
                                            text = when(type) {
                                                SortType.TITLE -> stringResource(R.string.sort_title)
                                                SortType.ARTIST -> stringResource(R.string.sort_artist)
                                                SortType.DATE_ADDED -> stringResource(R.string.sort_date)
                                                SortType.ALBUM -> stringResource(R.string.sort_album)
                                            },
                                            color = if (sortType == type) NeonCyan else Color.White 
                                        ) 
                                    },
                                    onClick = {
                                        viewModel.setSortType(type)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                IconButton(onClick = { viewModel.toggleSongDetails() }) {
                    Icon(Icons.Default.Info, contentDescription = "Toggle Details", tint = NeonCyan, modifier = Modifier.size(if (isExpanded) 32.dp else 24.dp))
                }
                if (isSelectionMode) {
                    IconButton(onClick = { viewModel.deleteSelection(context) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Selected", tint = NeonPink, modifier = Modifier.size(if (isExpanded) 32.dp else 24.dp))
                    }
                    IconButton(onClick = { showMultiPlaylistPicker = true }) {
                        Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "Add to Playlist", tint = NeonGreen, modifier = Modifier.size(if (isExpanded) 32.dp else 24.dp))
                    }
                }
            }
            
            if (selectedFolder == null) {
                SecondaryTabRow(
                    selectedTabIndex = if (viewMode == LibraryViewMode.SONGS) 0 else 1,
                    containerColor = Color.Transparent,
                    contentColor = NeonCyan
                ) {
                    Tab(
                        selected = viewMode == LibraryViewMode.SONGS,
                        onClick = { viewModel.setLibraryViewMode(LibraryViewMode.SONGS) },
                        text = { Text(stringResource(R.string.tab_songs), fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = viewMode == LibraryViewMode.FOLDERS,
                        onClick = { viewModel.setLibraryViewMode(LibraryViewMode.FOLDERS) },
                        text = { Text(stringResource(R.string.tab_folders), fontWeight = FontWeight.Bold) }
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.onSearch(it) },
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = if (isExpanded) 24.dp else 16.dp)
                    .neonBorder(1.dp, RoundedCornerShape(if (isExpanded) 16.dp else 12.dp)),
                placeholder = { Text(stringResource(R.string.search_music_hint), color = Color.Gray, fontSize = if (isExpanded) 18.sp else 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NeonCyan) },
                textStyle = TextStyle(color = Color.White, fontSize = if (isExpanded) 20.sp else 16.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = NeonCyan.copy(0.5f),
                    cursorColor = NeonCyan
                ),
                shape = RoundedCornerShape(if (isExpanded) 16.dp else 12.dp)
            )

            Box(modifier = Modifier.weight(1f)) {
                if (selectedFolder != null) {
                    val folderSongs = viewModel.getSongsInFolder(selectedFolder!!)
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(folderSongs) { song ->
                            SongListItem(song, viewModel, context)
                        }
                    }
                } else {
                    when (viewMode) {
                        LibraryViewMode.SONGS -> {
                            if (isExpanded) {
                                androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                                    columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    items(songs.size) { index ->
                                        SongListItem(songs[index], viewModel, context)
                                    }
                                }
                            } else {
                                LazyColumn(modifier = Modifier.fillMaxSize()) {
                                    items(songs) { song ->
                                        SongListItem(song, viewModel, context)
                                    }
                                }
                            }
                        }
                        LibraryViewMode.FOLDERS -> {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(folders) { folderPath ->
                                    FolderListItem(folderPath, viewModel) {
                                        selectedFolder = folderPath
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            MiniPlayer(viewModel)
        }

        if (showMultiPlaylistPicker) {
            PlaylistPickerDialog(
                playlists = userPlaylists.keys.toList(),
                onPlaylistSelected = { name ->
                    viewModel.addSelectionToPlaylist(name)
                    showMultiPlaylistPicker = false
                },
                onDismiss = { showMultiPlaylistPicker = false }
            )
        }
    }
}

@Composable
fun FolderListItem(folderPath: String, viewModel: MusicViewModel, onClick: () -> Unit) {
    val songsInFolder = viewModel.getSongsInFolder(folderPath)
    val folderName = File(folderPath).name
    
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Icon(
                Icons.Default.Folder,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(40.dp)
            )
        },
        headlineContent = {
            Text(folderName, color = Color.White, fontWeight = FontWeight.Bold)
        },
        supportingContent = {
            Text(
                stringResource(R.string.folder_song_count, songsInFolder.size),
                color = Color.Gray
            )
        },
        trailingContent = {
            IconButton(onClick = { 
                // Play all songs in folder
                if (songsInFolder.isNotEmpty()) {
                    viewModel.selectFolder(folderPath)
                    viewModel.playSong(songsInFolder[0])
                }
            }) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Play Folder", tint = NeonCyan)
            }
        }
    )
}

@Composable
fun PlayerScreen(viewModel: MusicViewModel = viewModel(), windowSizeClass: WindowSizeClass) {
    val song by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentPosition by viewModel.currentPosition.collectAsState()
    val duration by viewModel.duration.collectAsState()
    val lyrics by viewModel.lyrics.collectAsState()
    val visualizerData by viewModel.visualizerData.collectAsState()
    val vMode by viewModel.visualizerMode.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()
    val shuffle by viewModel.shuffleModeEnabled.collectAsState()
    val sourceName by viewModel.currentLyricSource.collectAsState()
    val lcdMode by viewModel.currentLcdMode.collectAsState()
    val isFullscreen by viewModel.isFullscreen.collectAsState()

    if (song == null) {
        Box(modifier = Modifier.fillMaxSize().background(DarkBg)) {
            IconButton(
                onClick = { viewModel.navigateTo(AppScreen.MAIN_MENU) },
                modifier = Modifier.padding(16.dp).align(Alignment.TopStart)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
            }
            Text(
                stringResource(R.string.select_song_prompt), 
                color = NeonCyan, 
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.headlineSmall
            )
        }
        return
    }

    if (windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Side: Album Art + Controls
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header (Titan Music + Logo)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { viewModel.navigateTo(AppScreen.MAIN_MENU) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan, modifier = Modifier.size(28.dp))
                    }
                    
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Titan",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic
                            ),
                            color = NeonCyan,
                            modifier = Modifier.shadow(4.dp, CircleShape, spotColor = NeonCyan)
                        )
                        Text(
                            "Music",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = NeonPink,
                            modifier = Modifier.shadow(4.dp, CircleShape, spotColor = NeonPink)
                        )
                    }

                    Icon(
                        Icons.Default.Headset,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(32.dp).shadow(10.dp, CircleShape, spotColor = NeonCyan)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Large Album Art for Tablets
                Box(
                    modifier = Modifier
                        .size(320.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .neonBorder(3.dp, RoundedCornerShape(24.dp))
                        .shadow(20.dp, RoundedCornerShape(24.dp), spotColor = NeonPink)
                ) {
                    LcdAlbumArt(song!!, viewModel)
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    song?.title ?: "",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    song?.artist ?: "Unknown Artist",
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonCyan,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Mini progress or controls can go here
                PlayerControls(viewModel, isPlaying, repeatMode, shuffle)
            }

            Spacer(modifier = Modifier.width(32.dp))

            // Right Side: Lyrics + Visualizer
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Visualizer at the top of the lyrics pane
                Box(modifier = Modifier.fillMaxWidth().height(100.dp)) {
                    LcdVisualizer(visualizerData, vMode)
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .neonBorder(2.dp, RoundedCornerShape(20.dp)),
                    color = Color.Black.copy(0.2f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        LyricView(lyrics, currentPosition, viewModel)
                        
                        // Source indicator
                        sourceName?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonGreen.copy(0.7f),
                                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Existing Mobile Layout...
        // 1. Header (Titan Music + Logo)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { viewModel.navigateTo(AppScreen.MAIN_MENU) }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan, modifier = Modifier.size(28.dp))
            }
            
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Titan",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic
                    ),
                    color = NeonCyan,
                    modifier = Modifier.shadow(4.dp, CircleShape, spotColor = NeonCyan)
                )
                Text(
                    "Music",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = NeonPink,
                    modifier = Modifier.shadow(4.dp, CircleShape, spotColor = NeonPink)
                )
            }

            Icon(
                Icons.Default.Headset,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(32.dp).shadow(10.dp, CircleShape, spotColor = NeonCyan)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .neonBorder(2.dp, RoundedCornerShape(20.dp))
                .shadow(8.dp, RoundedCornerShape(20.dp), spotColor = NeonCyan),
            color = Color.Black.copy(0.3f),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                // Album Art
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .neonBorder(2.dp, RoundedCornerShape(12.dp))
                ) {
                    if (song != null) {
                        LcdAlbumArt(song!!, viewModel)
                    }
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        song?.title ?: stringResource(R.string.close),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        song?.artist ?: "Unknown Artist",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    // Tiny Lyrics Snippet
                    val currentLyric = lyrics.findLast { it.timestampMs <= currentPosition }?.text ?: "Better days are coming..."
                    Text(
                        currentLyric,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(0.7f),
                        maxLines = 2
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3. Progress Section
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            var sliderPosition by remember { mutableFloatStateOf(0f) }
            var isUserSeeking by remember { mutableStateOf(false) }

            val effectivePosition = if (isUserSeeking) sliderPosition else currentPosition.toFloat()

            Slider(
                value = effectivePosition,
                onValueChange = { 
                    isUserSeeking = true
                    sliderPosition = it 
                },
                onValueChangeFinished = {
                    viewModel.seekTo(sliderPosition.toLong())
                    isUserSeeking = false
                },
                valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                colors = SliderDefaults.colors(
                    thumbColor = NeonCyan,
                    activeTrackColor = NeonPink,
                    inactiveTrackColor = Color.DarkGray
                ),
                modifier = Modifier.height(20.dp)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(effectivePosition.toLong()), color = Color.White, fontSize = 10.sp)
                Text(formatTime(duration), color = Color.White, fontSize = 10.sp)
            }
        }

        // 4. Secondary Controls (Repeat, Like, Shuffle)
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.toggleRepeatMode() }) {
                Icon(
                    imageVector = when(repeatMode) {
                        Player.REPEAT_MODE_ONE -> Icons.Default.RepeatOne
                        Player.REPEAT_MODE_ALL -> Icons.Default.Repeat
                        else -> Icons.Default.Repeat
                    },
                    contentDescription = null,
                    tint = if (repeatMode != Player.REPEAT_MODE_OFF) NeonCyan else Color.Gray,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = { 
                    if (song != null) viewModel.fetchLyrics(song!!) 
                }) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Search Lyrics",
                        tint = NeonPink,
                        modifier = Modifier.size(32.dp).shadow(8.dp, CircleShape, spotColor = NeonPink)
                    )
                }
                Text(stringResource(R.string.lyrics_label), color = NeonPink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { viewModel.toggleShuffleMode() }) {
                Icon(
                    Icons.Default.Shuffle,
                    contentDescription = null,
                    tint = if (shuffle) NeonCyan else Color.Gray,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // 5. Rectangular Central Display (LCD style)
        var showVolumeSlider by remember { mutableStateOf(false) }
        LcdContainer(
            mode = lcdMode,
            visualizerData = visualizerData,
            lyrics = lyrics,
            song = song,
            sourceName = sourceName,
            isFullscreen = isFullscreen,
            onSwitch = { viewModel.cycleLcdMode() },
            onLyricsTap = { viewModel.fetchNextAvailableSource() },
            onVisualizerTap = { viewModel.cycleVisualizer() },
            showBooster = showVolumeSlider,
            onBoosterBack = { showVolumeSlider = false },
            viewModel = viewModel,
            modifier = Modifier.neonBorder(2.dp, RoundedCornerShape(20.dp))
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 6. Playback Controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.playPrevious() }) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Prev", tint = NeonCyan, modifier = Modifier.size(40.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            IconButton(
                onClick = { viewModel.togglePlayPause() },
                modifier = Modifier
                    .size(64.dp)
                    .neonBorder(3.dp, CircleShape)
                    .shadow(12.dp, CircleShape, spotColor = NeonPink)
            ) {
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = NeonCyan,
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            IconButton(onClick = { viewModel.playNext() }) {
                Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = NeonCyan, modifier = Modifier.size(40.dp))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 7. Bottom Action Row
        val deviceVolume by viewModel.deviceVolume.collectAsState()
        val isBoosterEnabled by viewModel.isBoosterEnabled.collectAsState()

        if (showVolumeSlider) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .padding(bottom = 8.dp)
                    .neonBorder(2.dp, RoundedCornerShape(16.dp))
                    .background(LcdDark.copy(0.9f), RoundedCornerShape(16.dp))
                    .padding(8.dp), 
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showVolumeSlider = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("Device Volume", color = NeonCyan, fontSize = 10.sp)
                        Slider(
                            value = deviceVolume,
                            onValueChange = { viewModel.setVolume(it) },
                            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BottomActionItem("Settings", Icons.Default.Settings, NeonCyan) { viewModel.navigateTo(AppScreen.MAIN_MENU) }
            BottomActionItem("Volume", Icons.AutoMirrored.Filled.VolumeUp, NeonCyan) { showVolumeSlider = !showVolumeSlider }
            BottomActionItem("Equalizer", Icons.Default.Tune, NeonPink) { viewModel.toggleEqualizer(true) }
        }
    }
}
}

@Composable
fun PlayerControls(viewModel: MusicViewModel, isPlaying: Boolean, repeatMode: Int, shuffle: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { viewModel.toggleRepeatMode() }) {
            Icon(
                imageVector = when(repeatMode) {
                    Player.REPEAT_MODE_ONE -> Icons.Default.RepeatOne
                    Player.REPEAT_MODE_ALL -> Icons.Default.Repeat
                    else -> Icons.Default.Repeat
                },
                contentDescription = null,
                tint = if (repeatMode != Player.REPEAT_MODE_OFF) NeonCyan else Color.Gray,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        IconButton(onClick = { viewModel.playPrevious() }) {
            Icon(Icons.Default.SkipPrevious, contentDescription = "Prev", tint = NeonCyan, modifier = Modifier.size(48.dp))
        }
        Spacer(modifier = Modifier.width(24.dp))
        IconButton(
            onClick = { viewModel.togglePlayPause() },
            modifier = Modifier
                .size(72.dp)
                .neonBorder(4.dp, CircleShape)
                .shadow(12.dp, CircleShape, spotColor = NeonPink)
        ) {
            Icon(
                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = "Play/Pause",
                tint = NeonCyan,
                modifier = Modifier.size(48.dp)
            )
        }
        Spacer(modifier = Modifier.width(24.dp))
        IconButton(onClick = { viewModel.playNext() }) {
            Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = NeonCyan, modifier = Modifier.size(48.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        IconButton(onClick = { viewModel.toggleShuffleMode() }) {
            Icon(
                Icons.Default.Shuffle,
                contentDescription = null,
                tint = if (shuffle) NeonCyan else Color.Gray,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun LyricView(lyrics: List<LyricLine>, currentPosition: Long, viewModel: MusicViewModel) {
    val listState = rememberLazyListState()
    
    LaunchedEffect(currentPosition) {
        val index = lyrics.findLast { it.timestampMs <= currentPosition }?.let { lyrics.indexOf(it) } ?: 0
        if (index >= 0 && lyrics.isNotEmpty()) {
            listState.animateScrollToItem(index)
        }
    }

    if (lyrics.isEmpty()) {
        val isSearching by viewModel.isSearchingLyrics.collectAsState()
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (isSearching) {
                CircularProgressIndicator(color = NeonGreen)
            } else {
                Text(stringResource(R.string.search_lyrics_hint), color = NeonGreen.copy(0.5f))
            }
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(vertical = 32.dp)
        ) {
            itemsIndexed(lyrics) { _, line ->
                val isCurrent = lyrics.findLast { it.timestampMs <= currentPosition } == line
                Text(
                    text = line.text,
                    style = if (isCurrent) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) NeonGreen else Color.White.copy(0.4f),
                    textAlign = TextAlign.Center,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun MiniPlayer(viewModel: MusicViewModel) {
    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    
    if (currentSong == null) return

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(top = 8.dp)
            .neonBorder(2.dp, RoundedCornerShape(12.dp))
            .clickable { viewModel.navigateTo(AppScreen.PLAYER) },
        color = LcdDark,
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))) {
                LcdAlbumArt(currentSong!!, viewModel)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(currentSong?.title ?: "", color = Color.White, maxLines = 1, style = MaterialTheme.typography.bodyLarge)
                Text(currentSong?.artist ?: "", color = NeonCyan, maxLines = 1, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { viewModel.togglePlayPause() }) {
                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, tint = NeonPink)
            }
            IconButton(onClick = { viewModel.playNext() }) {
                Icon(Icons.Default.SkipNext, contentDescription = null, tint = NeonCyan)
            }
        }
    }
}

@Composable
fun LcdContainer(
    mode: LcdMode,
    visualizerData: ByteArray,
    lyrics: List<LyricLine>,
    song: Song?,
    sourceName: String?,
    isFullscreen: Boolean = false,
    onSwitch: () -> Unit,
    onLyricsTap: () -> Unit = {},
    onVisualizerTap: () -> Unit = {},
    showBooster: Boolean = false,
    onBoosterBack: () -> Unit = {},
    viewModel: MusicViewModel,
    modifier: Modifier = Modifier
) {
    val isBoosterEnabled by viewModel.isBoosterEnabled.collectAsState()
    val boxModifier = if (isFullscreen) {
        Modifier.fillMaxSize()
            .background(Color.Black)
            .zIndex(100f)
    } else {
        Modifier.fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black)
            .shadow(12.dp, RoundedCornerShape(20.dp), spotColor = if(mode == LcdMode.VISUALIZER) NeonCyan else NeonPink)
            .then(modifier)
    }

    Box(
        modifier = boxModifier.clickable { 
            when (mode) {
                LcdMode.VISUALIZER -> onVisualizerTap()
                LcdMode.LYRICS -> onLyricsTap()
                else -> onSwitch()
            }
        }
    ) {
        when (mode) {
            LcdMode.VISUALIZER -> {
                val vMode by viewModel.visualizerMode.collectAsState()
                LcdVisualizer(visualizerData, vMode)
            }
            LcdMode.LYRICS -> LcdLyrics(lyrics, viewModel)
            LcdMode.ALBUM_ART -> if (song != null) LcdAlbumArt(song, viewModel)
        }
        
        // Mode indicator
        if (!isFullscreen) {
            Surface(
                color = LcdDark.copy(0.7f),
                shape = RoundedCornerShape(bottomStart = 12.dp),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showBooster) {
                        IconButton(
                            onClick = onBoosterBack,
                            modifier = Modifier.size(24.dp).padding(end = 4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Hide Booster", tint = NeonCyan, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = when(mode) {
                            LcdMode.VISUALIZER -> "VISUALIZER" 
                            LcdMode.LYRICS -> "LYRICS (${sourceName ?: "Searching..."})"
                            else -> "ALBUM ART"
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mode == LcdMode.VISUALIZER) NeonCyan else NeonGreen
                    )
                }
            }
        }

        // Category label for visualizers
        if (mode == LcdMode.VISUALIZER && !isFullscreen) {
            val vMode by viewModel.visualizerMode.collectAsState()
            val category = when (vMode) {
                in 0..2 -> stringResource(R.string.bar_graphs_category)
                in 3..5 -> stringResource(R.string.ring_wave_category)
                in 6..8 -> stringResource(R.string.dna_crystal_category)
                in 9..11 -> stringResource(R.string.particles_category)
                else -> stringResource(R.string.glow_peak_category)
            }
            Surface(
                color = LcdDark.copy(0.7f),
                shape = RoundedCornerShape(bottomEnd = 12.dp),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = category,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonPink
                )
            }
        }
        
        // Volume Booster overlay
        if (showBooster && !isFullscreen) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = { viewModel.toggleBooster() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isBoosterEnabled) NeonPink else Color.DarkGray,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(48.dp)
                        .neonBorder(2.dp, RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 12.dp)
                ) {
                    Text(
                        if (isBoosterEnabled) "BOOST ON (+20%)" else "BOOST OFF", 
                        fontSize = 14.sp, 
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (mode != LcdMode.VISUALIZER && !isFullscreen) {
            IconButton(
                onClick = onSwitch,
                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
            ) {
                Icon(Icons.Default.Sync, contentDescription = "Switch Mode", tint = Color.White.copy(0.4f))
            }
        }
    }
}

@Composable
fun LcdLyrics(lyrics: List<LyricLine>, viewModel: MusicViewModel) {
    val listState = rememberLazyListState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        if (lyrics.isEmpty()) {
            val isSearching by viewModel.isSearchingLyrics.collectAsState()
            val currentSong by viewModel.currentSong.collectAsState()
            
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isSearching) {
                    CircularProgressIndicator(
                        color = NeonGreen, 
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(stringResource(R.string.synchronizing), color = NeonGreen, style = MaterialTheme.typography.labelMedium)
                } else {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = NeonGreen.copy(0.4f), modifier = Modifier.size(48.dp))
                    Text(
                        "No lyrics found for\n${currentSong?.title ?: "this song"}", 
                        color = NeonGreen.copy(0.6f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = true,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 16.dp)
                    ) {
                        itemsIndexed(lyrics) { _, line ->
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.headlineSmall,
                                color = NeonGreen,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(vertical = 12.dp) 
                                    .fillMaxWidth(),
                                maxLines = 3,
                                lineHeight = 32.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LcdAlbumArt(song: Song, viewModel: MusicViewModel? = null) {
    val context = LocalContext.current
    var bitmap by remember(song) { mutableStateOf<android.graphics.Bitmap?>(null) }
    val customArts by viewModel?.customSongArts?.collectAsState() ?: remember { mutableStateOf(emptyMap()) }
    val customUriString = customArts[song.id]

    LaunchedEffect(song, customUriString) {
        withContext(Dispatchers.IO) {
            try {
                if (customUriString != null) {
                    val uri = customUriString.toUri()
                    context.contentResolver.openInputStream(uri)?.use { 
                        bitmap = BitmapFactory.decodeStream(it)
                    }
                } else {
                    val mmr = android.media.MediaMetadataRetriever()
                    mmr.setDataSource(context, song.uri)
                    val data = mmr.embeddedPicture
                    if (data != null) {
                        bitmap = BitmapFactory.decodeByteArray(data, 0, data.size)
                    }
                    mmr.release()
                }
            } catch (_: Exception) {
                bitmap = null
            }
        }
    }
    
    val b = bitmap
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (b != null) {
            Image(
                bitmap = b.asImageBitmap(), 
                contentDescription = null, 
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(16.dp),
                colorFilter = ColorFilter.tint(LcdDark.copy(0.3f), BlendMode.Multiply)
            )
        } else {
            Icon(Icons.Default.Album, contentDescription = null, modifier = Modifier.size(120.dp), tint = LcdDark.copy(0.2f))
        }
    }
}

@Composable
fun LcdVisualizer(visualizerData: ByteArray, mode: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "visualizer")
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "time"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        if (visualizerData.isEmpty() || size.width < 10f || size.height < 10f) return@Canvas

        val dataSize = visualizerData.size
        fun getMag(index: Int): Float {
            val safeIndex = (index * 2).coerceIn(0, dataSize - 1)
            return (visualizerData[safeIndex].toInt() and 0xFF).toFloat() / 255f
        }

        val midX = size.width / 2
        val midY = size.height / 2
        val minDim = min(size.width, size.height)
        val maxRadius = (minDim / 2) * 0.9f

        when (mode % 15) {
            0 -> {
                val segments = 32
                val rings = 8
                val innerR = maxRadius * 0.3f
                val ringSpacing = (maxRadius - innerR) / rings
                val sweep = 360f / segments
                
                for (s in 0 until segments) {
                    val mag = getMag(s % 24)
                    val activeRings = (mag * rings).toInt().coerceAtLeast(1)
                    
                    for (r in 0 until rings) {
                        val color = when {
                            r < 3 -> Color(0xFFFDD835) 
                            r < 6 -> Color(0xFFE91E63) 
                            else -> Color(0xFF00E5FF) 
                        }.copy(alpha = if (r < activeRings) 1f else 0.15f)
                        
                        val startAngle = s * sweep
                        val currentInnerR = innerR + r * ringSpacing
                        val currentOuterR = currentInnerR + ringSpacing - 2.dp.toPx()
                        
                        val path = Path().apply {
                            val startRad = Math.toRadians(startAngle.toDouble()).toFloat()
                            val endRad = Math.toRadians((startAngle + sweep - 1f).toDouble()).toFloat()
                            
                            moveTo(midX + cos(startRad) * currentInnerR, midY + sin(startRad) * currentInnerR)
                            lineTo(midX + cos(startRad) * currentOuterR, midY + sin(startRad) * currentOuterR)
                            arcTo(
                                rect = androidx.compose.ui.geometry.Rect(midX - currentOuterR, midY - currentOuterR, midX + currentOuterR, midY + currentOuterR),
                                startAngleDegrees = startAngle,
                                sweepAngleDegrees = sweep - 1f,
                                forceMoveTo = false
                            )
                            lineTo(midX + cos(endRad) * currentInnerR, midY + sin(endRad) * currentInnerR)
                            arcTo(
                                rect = androidx.compose.ui.geometry.Rect(midX - currentInnerR, midY - currentInnerR, midX + currentInnerR, midY + currentInnerR),
                                startAngleDegrees = startAngle + sweep - 1f,
                                sweepAngleDegrees = -(sweep - 1f),
                                forceMoveTo = false
                            )
                            close()
                        }
                        drawPath(path, color)
                    }
                }
            }

            1 -> {
                val barCount = 20
                val rows = 12
                val bw = size.width / barCount
                val rh = size.height / rows
                
                val colors = listOf(
                    Color(0xFF9C27B0), Color(0xFFE91E63), Color(0xFFFF5722), 
                    Color(0xFFFFC107), Color(0xFFCDDC39), Color(0xFF4CAF50), 
                    Color(0xFF00BCD4), Color(0xFF2196F3), Color(0xFF3F51B5)
                )

                for (i in 0 until barCount) {
                    val mag = getMag(i)
                    val activeRows = (mag * rows).toInt().coerceAtLeast(1)
                    val color = colors[(i * colors.size / barCount) % colors.size]
                    
                    for (r in 0 until rows) {
                        drawRect(
                            color = color.copy(alpha = if (r < activeRows) 1f else 0.1f),
                            topLeft = Offset(i * bw + 2.dp.toPx(), size.height - (r + 1) * rh + 2.dp.toPx()),
                            size = Size(bw - 4.dp.toPx(), rh - 4.dp.toPx())
                        )
                    }
                }
            }

            2 -> {
                val count = 60
                val bw = size.width / count
                
                for (i in 0 until count) {
                    val mag = getMag(i % 30)
                    val h = mag * size.height * 0.45f
                    val color = Brush.linearGradient(
                        0f to Color(0xFFFFC107),
                        0.5f to Color(0xFFE91E63),
                        1f to Color(0xFF2196F3)
                    )
                    
                    drawLine(
                        brush = color,
                        start = Offset(i * bw + bw/2, midY - h),
                        end = Offset(i * bw + bw/2, midY + h),
                        strokeWidth = bw * 0.7f,
                        cap = StrokeCap.Round
                    )
                }
            }

            3 -> {
                val count = 100
                val innerR = maxRadius * 0.4f
                drawCircle(Color.Black, innerR, Offset(midX, midY))
                drawCircle(Color.White.copy(0.1f), innerR, Offset(midX, midY), style = Stroke(2.dp.toPx()))
                
                for (i in 0 until count) {
                    val mag = getMag(i % 40)
                    val angle = (i.toFloat() / count) * 2 * PI.toFloat()
                    val h = mag * maxRadius * 0.5f
                    
                    val color = when {
                        i < count / 4 -> Color(0xFFE91E63)
                        i < count / 2 -> Color(0xFF00E5FF)
                        i < 3 * count / 4 -> Color(0xFF76FF03)
                        else -> Color(0xFFD500F9)
                    }

                    drawLine(
                        color = color,
                        start = Offset(midX + cos(angle) * innerR, midY + sin(angle) * innerR),
                        end = Offset(midX + cos(angle) * (innerR + h), midY + sin(angle) * (innerR + h)),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            4 -> {
                val innerR = maxRadius * 0.45f
                val bass = getMag(0)
                
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFD500F9), Color.Transparent),
                        center = Offset(midX, midY),
                        radius = innerR + bass * 20.dp.toPx()
                    ),
                    radius = innerR + bass * 20.dp.toPx(),
                    center = Offset(midX, midY)
                )

                val count = 90
                for (i in 0 until count) {
                    val angle = (i.toFloat() / count) * 2 * PI.toFloat() + (time / 2000f)
                    val mag = getMag(i % 30)
                    val h = 10.dp.toPx() + mag * maxRadius * 0.4f
                    
                    val start = Offset(midX + cos(angle.toDouble()).toFloat() * innerR, midY + sin(angle.toDouble()).toFloat() * innerR)
                    val end = Offset(midX + cos(angle.toDouble()).toFloat() * (innerR + h), midY + sin(angle.toDouble()).toFloat() * (innerR + h))

                    drawLine(
                        brush = Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFFD500F9))),
                        start = start,
                        end = end,
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            5 -> {
                // Waveform DNA
                val count = 40
                val w = size.width / count
                for (i in 0 until count) {
                    val mag = getMag(i % 20)
                    val x = i * w + w/2
                    val phase = time / 1000f + i * 0.2f
                    val yOffset = sin(phase) * 20.dp.toPx()
                    val h = mag * size.height * 0.4f
                    
                    drawCircle(NeonCyan, 3.dp.toPx(), Offset(x, midY + yOffset - h))
                    drawCircle(NeonPink, 3.dp.toPx(), Offset(x, midY - yOffset + h))
                    drawLine(Color.White.copy(0.2f), Offset(x, midY + yOffset - h), Offset(x, midY - yOffset + h), 1.dp.toPx())
                }
            }
            6 -> {
                // Crystal Grid
                val cols = 8
                val rows = 6
                val cw = size.width / cols
                val rh = size.height / rows
                for (c in 0 until cols) {
                    for (r in 0 until rows) {
                        val mag = getMag((c + r) % 30)
                        val scale = 0.2f + mag * 0.8f
                        val center = Offset(c * cw + cw/2, r * rh + rh/2)
                        rotate(time / 500f + (c+r)*45f, center) {
                            drawRect(
                                color = if ((c+r)%2==0) NeonCyan.copy(alpha = scale) else NeonPink.copy(alpha = scale),
                                topLeft = Offset(center.x - (cw/3)*scale, center.y - (rh/3)*scale),
                                size = Size(cw/1.5f * scale, rh/1.5f * scale),
                                style = Stroke(2.dp.toPx())
                            )
                        }
                    }
                }
            }
            7 -> {
                // Starfield
                for (i in 0 until 50) {
                    val mag = getMag(i % 30)
                    val angle = (i * 137.5f) * PI.toFloat() / 180f
                    val dist = ((time + i * 200) % 5000) / 5000f * maxRadius * 1.5f
                    val x = midX + cos(angle) * dist
                    val y = midY + sin(angle) * dist
                    val r = 2.dp.toPx() + mag * 6.dp.toPx()
                    drawCircle(if (i%2==0) NeonCyan else NeonPink, r, Offset(x, y), alpha = 1f - dist/(maxRadius*1.5f))
                }
            }
            8 -> {
                // Jellyfish
                val bass = getMag(0)
                val count = 12
                for (i in 0 until count) {
                    val angle = (i.toFloat() / count) * 2 * PI.toFloat() + (time / 3000f)
                    val mag = getMag(i * 2)
                    val headR = 30.dp.toPx() + bass * 20.dp.toPx()
                    val x = midX + cos(angle) * (maxRadius * 0.3f)
                    val y = midY + sin(angle) * (maxRadius * 0.3f)
                    
                    drawCircle(NeonCyan.copy(0.4f), headR, Offset(x, y))
                    for (j in 0 until 3) {
                        val tAngle = angle + (j-1)*0.2f
                        val l = 40.dp.toPx() + mag * 60.dp.toPx()
                        drawLine(NeonPink, Offset(x, y), Offset(x + cos(tAngle)*l, y + sin(tAngle)*l), 2.dp.toPx(), cap = StrokeCap.Round)
                    }
                }
            }
            9 -> {
                // Neon Rain
                val count = 30
                val w = size.width / count
                for (i in 0 until count) {
                    val mag = getMag(i)
                    val x = i * w + w/2
                    val speed = 2f + i % 5
                    val y = (time * speed + i * 100) % size.height
                    val len = 10.dp.toPx() + mag * 100.dp.toPx()
                    drawLine(
                        brush = Brush.verticalGradient(listOf(Color.Transparent, NeonCyan)),
                        start = Offset(x, y - len),
                        end = Offset(x, y),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            10 -> {
                // Pulsing Orb
                val bass = getMag(0)
                val coreR = maxRadius * 0.4f + bass * 40.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(listOf(NeonPink, Color.Transparent)),
                    radius = coreR,
                    center = Offset(midX, midY)
                )
                for (i in 0 until 40) {
                    val mag = getMag(i % 20)
                    val angle = (i.toFloat() / 40) * 2 * PI.toFloat() - (time / 1000f)
                    val orbitR = coreR + 10.dp.toPx() + mag * 50.dp.toPx()
                    drawCircle(NeonCyan, 4.dp.toPx(), Offset(midX + cos(angle)*orbitR, midY + sin(angle)*orbitR))
                }
            }
            11 -> {
                // Hexagon Hive
                val hexR = 25.dp.toPx()
                val h = sqrt(3f) * hexR
                for (i in -2..2) {
                    for (j in -2..2) {
                        val mag = getMag((abs(i)+abs(j)) % 10)
                        val cx = midX + i * hexR * 1.5f
                        val cy = midY + j * h + (if (i%2!=0) h/2 else 0f)
                        val scale = 0.5f + mag * 0.5f
                        val path = Path().apply {
                            for (k in 0..5) {
                                val angle = k * 60f * PI.toFloat() / 180f
                                val px = cx + cos(angle) * hexR * scale
                                val py = cy + sin(angle) * hexR * scale
                                if (k == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        drawPath(path, if ((i+j)%2==0) NeonCyan else NeonPink, alpha = scale, style = Stroke(2.dp.toPx()))
                    }
                }
            }
            12 -> {
                // Audio Radar
                drawCircle(Color.White.copy(0.1f), maxRadius, Offset(midX, midY), style = Stroke(1.dp.toPx()))
                drawCircle(Color.White.copy(0.1f), maxRadius*0.6f, Offset(midX, midY), style = Stroke(1.dp.toPx()))
                drawCircle(Color.White.copy(0.1f), maxRadius*0.3f, Offset(midX, midY), style = Stroke(1.dp.toPx()))
                
                val sweepAngle = (time / 10f) % 360f
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color.Transparent, NeonCyan.copy(0.5f)), Offset(midX, midY)),
                    startAngle = sweepAngle - 60f,
                    sweepAngle = 60f,
                    useCenter = true,
                    topLeft = Offset(midX - maxRadius, midY - maxRadius),
                    size = Size(maxRadius*2, maxRadius*2)
                )
                
                for (i in 0 until 20) {
                    val mag = getMag(i)
                    if (mag > 0.6f) {
                        val angle = (i * 18f) * PI.toFloat() / 180f
                        val r = maxRadius * mag
                        drawCircle(NeonPink, 4.dp.toPx(), Offset(midX + cos(angle)*r, midY + sin(angle)*r))
                    }
                }
            }
            13 -> {
                // Floating Cubes
                for (i in 0 until 12) {
                    val mag = getMag(i * 2)
                    val x = (midX - 100.dp.toPx()) + (i % 4) * 60.dp.toPx()
                    val y = (midY - 80.dp.toPx()) + (i / 4) * 80.dp.toPx()
                    val size = 20.dp.toPx() + mag * 40.dp.toPx()
                    val rot = time / 200f + i * 30f
                    rotate(rot, Offset(x, y)) {
                        drawRect(NeonCyan, Offset(x - size/2, y - size/2), Size(size, size), style = Stroke(2.dp.toPx()))
                        drawRect(NeonPink.copy(0.3f), Offset(x - size/2, y - size/2), Size(size, size))
                    }
                }
            }
            14 -> {
                // Peak Flowers
                val count = 8
                for (i in 0 until count) {
                    val angle = (i.toFloat() / count) * 2 * PI.toFloat()
                    val mag = getMag(i)
                    val cx = midX + cos(angle) * (maxRadius * 0.5f)
                    val cy = midY + sin(angle) * (maxRadius * 0.5f)
                    val r = 10.dp.toPx() + mag * 40.dp.toPx()
                    
                    for (j in 0 until 6) {
                        val pAngle = j * 60f * PI.toFloat() / 180f + time/500f
                        drawCircle(
                            if (i%2==0) NeonCyan else NeonPink, 
                            r/2, 
                            Offset(cx + cos(pAngle)*r/2, cy + sin(pAngle)*r/2), 
                            alpha = 0.6f
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BottomActionItem(label: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(24.dp))
        Text(label, color = color, fontSize = 10.sp)
    }
}

@Composable
fun AdMobBannerAd() {
    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(Color.Black.copy(alpha = 0.3f)), // Visible placeholder
        factory = { ctx ->
            val adView = com.google.android.gms.ads.AdView(ctx)
            adView.setAdSize(com.google.android.gms.ads.AdSize.BANNER)
            adView.setAdUnitId("ca-app-pub-1831400416537954/6298865674")
            adView.setAdListener(object : com.google.android.gms.ads.AdListener() {
                override fun onAdFailedToLoad(error: com.google.android.gms.ads.LoadAdError) {
                    android.util.Log.e("AdMobBanner", "Ad failed to load: ${error.message} (Code: ${error.code})")
                }
                override fun onAdLoaded() {
                    android.util.Log.d("AdMobBanner", "Ad loaded successfully")
                }
            })
            adView.loadAd(com.google.android.gms.ads.AdRequest.Builder().build())
            adView
        },
        update = { /* No updates needed */ }
    )
}

@Composable
fun BannerAd() {
    AdMobBannerAd()
}
