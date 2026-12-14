package com.ToBoGaming.TitanMUsicPlayer

import android.app.Application
import android.app.DownloadManager
import android.content.*
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.audiofx.*
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.IntentSenderRequest
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONObject
import java.io.File
import java.util.Locale
import kotlin.collections.ArrayDeque
import kotlin.math.*

class MusicViewModel(private val application: Application) : AndroidViewModel(application) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var visualizer: Visualizer? = null
    private var equalizer: Equalizer? = null
    private var virtualizer: Virtualizer? = null
    private var bassBoost: BassBoost? = null
    private var reverb: PresetReverb? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) {
                startVisualizer(PlaybackService.currentAudioSessionId)
            } else {
                visualizer?.enabled = false
            }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _repeatMode.value = repeatMode
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _shuffleModeEnabled.value = shuffleModeEnabled
        }

        override fun onVolumeChanged(volume: Float) {
            _volume.value = volume
            updateDeviceVolumeState()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // Handle forced "Play Next" transition if shuffle is ON
            if (pendingPlayNextQueue.isNotEmpty() && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                val forcedIndex = pendingPlayNextQueue.removeFirst()
                if (mediaController?.currentMediaItemIndex != forcedIndex) {
                    mediaController?.seekTo(forcedIndex, 0L)
                }
            }

            val currentUri = mediaItem?.localConfiguration?.uri
            if (currentUri != null) {
                val song = _songList.value.find { it.uri == currentUri }
                if (song != null && song != _currentSong.value) {
                    _currentSong.value = song
                    _currentPosition.value = 0L
                    incrementPlayCount(song.id)
                    // Removed auto-fetch lyrics when song changes
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                val dur = mediaController?.duration ?: 0L
                _duration.value = if (dur > 0) dur else 0L
                initEqualizer(PlaybackService.currentAudioSessionId)
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            android.util.Log.e("MusicViewModel", "Player error: ${error.message}", error)
            // Skip to next song on error to prevent stopping
            playNext()
            mediaController?.prepare()
            mediaController?.play()
        }
    }

    private val _songList = MutableStateFlow<List<Song>>(emptyList())
    private var currentPlayingPlaylist: List<Song> = emptyList()
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortType = MutableStateFlow(SortType.TITLE)
    val sortType: StateFlow<SortType> = _sortType.asStateFlow()

    private val _libraryViewMode = MutableStateFlow(LibraryViewMode.SONGS)
    val libraryViewMode: StateFlow<LibraryViewMode> = _libraryViewMode.asStateFlow()



    fun setSortType(type: SortType) {
        _sortType.value = type
    }

    fun setLibraryViewMode(mode: LibraryViewMode) {
        _libraryViewMode.value = mode
    }

    // Playlists State
    private val _playCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())
    private val _userPlaylists = MutableStateFlow<Map<String, Playlist>>(emptyMap())
    val userPlaylists: StateFlow<Map<String, Playlist>> = _userPlaylists.asStateFlow()

    private val _customSongArts = MutableStateFlow<Map<Long, String>>(emptyMap())
    val customSongArts: StateFlow<Map<Long, String>> = _customSongArts.asStateFlow()

    private val _selectedPlaylistName = MutableStateFlow<String?>(null)
    val selectedPlaylistName: StateFlow<String?> = _selectedPlaylistName.asStateFlow()

    private val _selectedFolder = MutableStateFlow<String?>(null)
    val selectedFolder: StateFlow<String?> = _selectedFolder.asStateFlow()

    fun selectFolder(path: String?) {
        _selectedFolder.value = path
    }

    val songList: StateFlow<List<Song>> = combine(_songList, _searchQuery, _sortType) { list, query, sort ->
        val filtered = if (query.isEmpty()) list
        else list.filter { it.title.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true) }
        
        when (sort) {
            SortType.TITLE -> filtered.sortedBy { it.title.lowercase() }
            SortType.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
            SortType.DATE_ADDED -> filtered.sortedByDescending { it.dateAdded }
            SortType.ALBUM -> filtered.sortedBy { it.album.lowercase() }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val folderList: StateFlow<List<String>> = _songList.map { list ->
        list.map { 
            val file = File(it.path)
            file.parent ?: "Unknown"
        }.distinct().sortedBy { it.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun getSongsInFolder(folderPath: String): List<Song> {
        return _songList.value.filter { 
            File(it.path).parent == folderPath
        }
    }

    val recentlyAdded: StateFlow<List<Song>> = _songList.map { list ->
        list.sortedByDescending { it.dateAdded }.take(25)
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val mostPlayed: StateFlow<List<Song>> = combine(_songList, _playCounts) { list, counts ->
        list.filter { counts.getOrDefault(it.id, 0) > 0 }
            .sortedByDescending { counts.getOrDefault(it.id, 0) }
            .take(25)
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val myPlaylist: StateFlow<List<Song>> = combine(_songList, _userPlaylists, _selectedPlaylistName) { list, playlists, selectedName ->
        val ids = selectedName?.let { playlists[it]?.songIds } ?: emptySet()
        list.filter { ids.contains(it.id) }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _isLoading = MutableStateFlow(false)

    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    fun setupDownloadReceiver(context: Context) {
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val id = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                if (id != -1L) {
                    viewModelScope.launch {
                        delay(2000)
                        loadSongs(context)
                    }
                }
            }
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _lyrics = MutableStateFlow<List<LyricLine>>(emptyList())
    val lyrics: StateFlow<List<LyricLine>> = _lyrics.asStateFlow()

    private val lyricsRepository = LyricsRepository()
    private val _currentLyricSource = MutableStateFlow<String?>(null)
    val currentLyricSource: StateFlow<String?> = _currentLyricSource.asStateFlow()
    private var currentSourceIndex = 0

    private val _isSearchingLyrics = MutableStateFlow(false)
    val isSearchingLyrics: StateFlow<Boolean> = _isSearchingLyrics.asStateFlow()

    private val _visualizerData = MutableStateFlow(ByteArray(0))
    val visualizerData: StateFlow<ByteArray> = _visualizerData.asStateFlow()

    private val _eqBands = MutableStateFlow<List<Int>>(emptyList())
    val eqBands: StateFlow<List<Int>> = _eqBands.asStateFlow()
    
    private val _eqLevels = MutableStateFlow<List<Int>>(emptyList())
    val eqLevels: StateFlow<List<Int>> = _eqLevels.asStateFlow()

    private val _eqPresets = MutableStateFlow<List<String>>(emptyList())
    val eqPresets: StateFlow<List<String>> = _eqPresets.asStateFlow()

    private val _sleepTimerMillis = MutableStateFlow<Long?>(null)
    val sleepTimerMillis: StateFlow<Long?> = _sleepTimerMillis.asStateFlow()

    private var sleepTimerJob: Job? = null

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_ALL)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _shuffleModeEnabled = MutableStateFlow(false)
    val shuffleModeEnabled: StateFlow<Boolean> = _shuffleModeEnabled.asStateFlow()

    private val pendingPlayNextQueue = ArrayDeque<Int>()

    private val _currentLcdMode = MutableStateFlow(LcdMode.VISUALIZER)
    val currentLcdMode: StateFlow<LcdMode> = _currentLcdMode.asStateFlow()

    private val _visualizerMode = MutableStateFlow(0)
    val visualizerMode: StateFlow<Int> = _visualizerMode.asStateFlow()

    private val _currentSoundEffect = MutableStateFlow("None")
    val currentSoundEffect: StateFlow<String> = _currentSoundEffect.asStateFlow()

    private val _currentTheme = MutableStateFlow(Themes[0])
    val currentTheme: StateFlow<AppTheme> = _currentTheme.asStateFlow()

    fun setTheme(theme: AppTheme) {
        _currentTheme.value = theme
        NeonCyan = theme.mainColor
        NeonPink = theme.accentColor
        DarkBg = theme.backgroundColor
        LcdDark = theme.surfaceColor
        NeonGreen = theme.mainColor // Or add more logic for NeonGreen
    }

    private val _screen = MutableStateFlow(AppScreen.MAIN_MENU)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _playlistType = MutableStateFlow(PlaylistType.ALL)
    val playlistType: StateFlow<PlaylistType> = _playlistType.asStateFlow()

    private val _showEqualizer = MutableStateFlow(false)
    val showEqualizer: StateFlow<Boolean> = _showEqualizer.asStateFlow()

    private val _showSplash = MutableStateFlow(false)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _currentLanguage = MutableStateFlow("English")
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    fun setLanguage(languageCode: String, context: Context) {
        _currentLanguage.value = languageCode
        
        // Save to prefs - unified with MainActivity
        val prefs = application.getSharedPreferences("settings", Context.MODE_PRIVATE)
        prefs.edit { putString("language", languageCode) }

        applyLocale(context, languageCode)
    }

    private fun applyLocale(context: Context, languageName: String) {
        val locale = when (languageName) {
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
        val config = context.resources.configuration
        config.setLocale(locale)
        context.resources.updateConfiguration(config, context.resources.displayMetrics)
    }


    fun dismissSplash() {
        _showSplash.value = false
        _screen.value = AppScreen.MAIN_MENU
    }

    fun dismissWelcome() {
        _showSplash.value = true
        val prefs = application.getSharedPreferences("music_prefs", Context.MODE_PRIVATE)
        prefs.edit { putBoolean("first_launch", false) }
    }

    fun deleteSong(context: Context, song: Song) {
        val resolver = context.contentResolver
        try {
            // Use MediaStore to delete the file
            val rowsDeleted = resolver.delete(song.uri, null, null)
            if (rowsDeleted > 0) {
                loadSongs(context)
            }
        } catch (securityException: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val recoverableSecurityException = securityException as? android.app.RecoverableSecurityException
                if (recoverableSecurityException != null) {
                    val intentSender = recoverableSecurityException.userAction.actionIntent.intentSender
                    (context as? ComponentActivity)?.let {
                        val intentSenderRequest = IntentSenderRequest.Builder(intentSender).build()
                        deleteLauncher?.launch(intentSenderRequest)
                    }
                }
            } else {
                securityException.printStackTrace()
            }
        }
    }

    fun deleteSelection(context: Context) {
        val idsToDelete = _selectedSongIds.value
        val songsToDelete = _songList.value.filter { idsToDelete.contains(it.id) }
        
        if (songsToDelete.isEmpty()) return

        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val uris = songsToDelete.map { it.uri }
            val pendingIntent = MediaStore.createDeleteRequest(resolver, uris)
            (context as? ComponentActivity)?.let {
                val intentSenderRequest = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                deleteLauncher?.launch(intentSenderRequest)
            }
        } else {
            songsToDelete.forEach { song ->
                try {
                    resolver.delete(song.uri, null, null)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            loadSongs(context)
        }
        clearSelection()
    }

    private var deleteLauncher: androidx.activity.result.ActivityResultLauncher<IntentSenderRequest>? = null

    fun setDeleteLauncher(launcher: androidx.activity.result.ActivityResultLauncher<IntentSenderRequest>) {
        deleteLauncher = launcher
    }

    // Multi-select State
    private val _selectedSongIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedSongIds: StateFlow<Set<Long>> = _selectedSongIds.asStateFlow()

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    private val _volume = MutableStateFlow(1f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _isBoosterEnabled = MutableStateFlow(false)
    val isBoosterEnabled: StateFlow<Boolean> = _isBoosterEnabled.asStateFlow()

    private val _showSongDetails = MutableStateFlow(true)
    val showSongDetails: StateFlow<Boolean> = _showSongDetails.asStateFlow()

    fun toggleSongDetails() {
        _showSongDetails.value = !_showSongDetails.value
    }

    private val _deviceVolume = MutableStateFlow(0f)
    val deviceVolume: StateFlow<Float> = _deviceVolume.asStateFlow()

    private var audioManager: AudioManager? = null



    private var currentAudioSessionId: Int = 0

    fun initController(context: Context) {
        if (controllerFuture != null) return

        audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        updateDeviceVolumeState()
        
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            mediaController = controllerFuture?.get()
            mediaController?.let { controller ->
                controller.addListener(playerListener)
                _isPlaying.value = controller.isPlaying
                _repeatMode.value = controller.repeatMode
                _shuffleModeEnabled.value = controller.shuffleModeEnabled
                _volume.value = controller.volume
                updateDeviceVolumeState()
                _duration.value = controller.duration
                
                // Sync current song if already playing
                val currentItem = controller.currentMediaItem
                val currentUri = currentItem?.localConfiguration?.uri
                if (currentUri != null) {
                    val song = _songList.value.find { it.uri == currentUri }
                    if (song != null) {
                        _currentSong.value = song
                    }
                }

                if (controller.isPlaying) {
                    startVisualizer(PlaybackService.currentAudioSessionId)
                }
                controller.repeatMode = _repeatMode.value
            }
        }, MoreExecutors.directExecutor())
        startPositionPolling()
    }

    fun toggleEqualizer(show: Boolean) {
        _showEqualizer.value = show
    }

    fun navigateTo(screen: AppScreen, playlistType: PlaylistType = PlaylistType.ALL) {
        _screen.value = screen
        _playlistType.value = playlistType
    }

    fun toggleRepeatMode() {
        val nextMode = when (_repeatMode.value) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
        _repeatMode.value = nextMode
        mediaController?.repeatMode = nextMode
    }

    fun toggleShuffleMode() {
        val enabled = !_shuffleModeEnabled.value
        _shuffleModeEnabled.value = enabled
        mediaController?.shuffleModeEnabled = enabled
    }

    fun addToQueue(song: Song) {
        mediaController?.addMediaItem(
            MediaItem.Builder()
                .setUri(song.uri)
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .setAlbumTitle(song.album)
                        .build()
                )
                .build()
        )
    }

    fun playNext(song: Song) {
        mediaController?.let { controller ->
            val count = controller.mediaItemCount
            if (count == 0) {
                playSong(song)
                return@let
            }
            val nextIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(count)
            controller.addMediaItem(
                nextIndex,
                MediaItem.Builder()
                    .setUri(song.uri)
                    .setMediaMetadata(
                        androidx.media3.common.MediaMetadata.Builder()
                            .setTitle(song.title)
                            .setArtist(song.artist)
                            .setAlbumTitle(song.album)
                            .build()
                    )
                    .build()
            )
            
            // Shift existing pending indices in the queue if they are affected by the insertion
            val updatedIndices = pendingPlayNextQueue.map { if (it >= nextIndex) it + 1 else it }
            pendingPlayNextQueue.clear()
            pendingPlayNextQueue.addAll(updatedIndices)
            
            // Mark this new index to be played next
            pendingPlayNextQueue.addFirst(nextIndex)
        }
    }

    private fun startVisualizer(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        try {
            // If session changed, release old one
            if (visualizer != null && currentAudioSessionId != audioSessionId) {
                visualizer?.release()
                visualizer = null
            }
            
            if (visualizer == null) {
                currentAudioSessionId = audioSessionId
                // Use session 0 as fallback if specific session fails
                visualizer = try {
                    Visualizer(audioSessionId)
                } catch (_: Exception) {
                    android.util.Log.w("MusicViewModel", "Failed to init visualizer on session $audioSessionId, trying 0")
                    Visualizer(0)
                }
                
                visualizer?.apply {
                    captureSize = Visualizer.getCaptureSizeRange()[1]
                    setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(v: Visualizer?, data: ByteArray?, samplingRate: Int) {}
                        override fun onFftDataCapture(v: Visualizer?, data: ByteArray?, samplingRate: Int) {
                            try {
                                val fft = data ?: return
                                val n = fft.size
                                if (n < 2) return
                                
                                val magnitudes = ByteArray(n / 2)
                                magnitudes[0] = abs(fft[0].toInt()).coerceIn(0, 255).toByte()
                                
                                for (k in 1 until n / 2) {
                                    val i = k * 2
                                    if (i + 1 >= n) break
                                    
                                    val real = fft[i].toDouble()
                                    val imag = fft[i + 1].toDouble()
                                    
                                    // Standard magnitude
                                    val rawMag = hypot(real, imag)
                                    
                                    // Enhanced logarithmic frequency boost for better accuracy across the spectrum
                                    // Human hearing is logarithmic, and music energy falls off at higher frequencies.
                                    val weight = 1.0 + ln(k.toDouble() + 1.0) * 1.2
                                    // Increased sensitivity boost
                                    val mag = (rawMag * weight * 2.5).toInt()
                                    magnitudes[k] = mag.coerceIn(0, 255).toByte()
                                }
                                _visualizerData.value = magnitudes
                            } catch (_: Exception) {
                                // Silent fail
                            }
                        }
                    }, Visualizer.getMaxCaptureRate(), false, true)
                }
            }
            
            // Re-enable if it was disabled or just created
            if (visualizer?.enabled == false) {
                visualizer?.enabled = true
            }
        } catch (e: Exception) {
            android.util.Log.e("MusicViewModel", "Visualizer creation/enable error: ${e.message}")
            visualizer = null
        }
    }

    private fun initEqualizer(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        try {
            if (equalizer != null && currentAudioSessionId != audioSessionId) {
                equalizer?.release()
                equalizer = null
                bassBoost?.release()
                bassBoost = null
                virtualizer?.release()
                virtualizer = null
                reverb?.release()
                reverb = null
                loudnessEnhancer?.release()
                loudnessEnhancer = null
            }
            if (equalizer == null) {
                currentAudioSessionId = audioSessionId
                equalizer = Equalizer(0, audioSessionId).apply {
                    enabled = true
                    val bands = (0 until numberOfBands).map { getCenterFreq(it.toShort()) / 1000 }
                    _eqBands.value = bands
                    _eqLevels.value = (0 until numberOfBands).map { getBandLevel(it.toShort()).toInt() }
                    
                    val presets = (0 until numberOfPresets).map { getPresetName(it.toShort()) }
                    _eqPresets.value = presets
                }
                bassBoost = BassBoost(0, audioSessionId).apply { enabled = true }
                virtualizer = Virtualizer(0, audioSessionId).apply { enabled = true }
                reverb = PresetReverb(0, audioSessionId).apply { enabled = true }
                
                // Re-apply current sound effect if one is selected
                applySoundEffect(_currentSoundEffect.value)
                
                // Set initial strengths for Sliders
                val bb = bassBoost
                val virt = virtualizer
                if (bb != null) _bassLevel.value = bb.roundedStrength.toInt()
                if (virt != null) _virtualizerLevel.value = virt.roundedStrength.toInt()

                // Re-apply booster if enabled on track transition
                applyVolumeBoost(_isBoosterEnabled.value)
            }
        } catch (e: Exception) {
            android.util.Log.e("MusicViewModel", "Equalizer error: ${e.message}")
        }
    }

    private val _bassLevel = MutableStateFlow(0)
    val bassLevel: StateFlow<Int> = _bassLevel.asStateFlow()

    private val _virtualizerLevel = MutableStateFlow(0)
    val virtualizerLevel: StateFlow<Int> = _virtualizerLevel.asStateFlow()

    fun updateBassBoost(strength: Int) {
        _bassLevel.value = strength
        try {
            bassBoost?.setStrength(strength.toShort())
        } catch (_: Exception) { }
    }

    fun updateVirtualizer(strength: Int) {
        _virtualizerLevel.value = strength
        try {
            virtualizer?.setStrength(strength.toShort())
        } catch (_: Exception) { }
    }

    fun applySoundEffect(effectName: String) {
        _currentSoundEffect.value = effectName
        try {
            val bb = bassBoost
            val virt = virtualizer
            val rev = reverb
            
            // Reset special effects but DO NOT touch equalizer bands
            // This makes Special Effects additive to the Equalizer
            bb?.setStrength(0.toShort())
            virt?.setStrength(0.toShort())
            rev?.setPreset(PresetReverb.PRESET_NONE)
            
            when (effectName) {
                "Electronic tube" -> {
                    // Warmth: slight bass boost + small room reverb
                    bb?.setStrength(350.toShort())
                    rev?.setPreset(PresetReverb.PRESET_SMALLROOM)
                }
                "3D Rotate" -> {
                    // Spatial: high virtualization
                    virt?.setStrength(1000.toShort())
                }
                "Tone low" -> {
                    // Bass: high bass boost
                    bb?.setStrength(1000.toShort())
                }
                "Surround sound" -> {
                    // Surround: medium virtualization + medium room reverb
                    virt?.setStrength(700.toShort())
                    rev?.setPreset(PresetReverb.PRESET_MEDIUMROOM)
                }
                "Magic sound" -> {
                    // "Magic": combination of all effects for a wide, deep sound
                    bb?.setStrength(500.toShort())
                    virt?.setStrength(600.toShort())
                    rev?.setPreset(PresetReverb.PRESET_LARGEHALL)
                }
                "Live Treble" -> {
                    // Live: use Plate reverb to simulate stage presence without altering EQ treble
                    rev?.setPreset(PresetReverb.PRESET_PLATE)
                    virt?.setStrength(200.toShort())
                }
                "Concert Hall" -> {
                    bb?.setStrength(200.toShort())
                    virt?.setStrength(400.toShort())
                    rev?.setPreset(PresetReverb.PRESET_LARGEROOM)
                }
                "Deep Bass" -> {
                    bb?.setStrength(1000.toShort())
                    virt?.setStrength(200.toShort())
                }
                "Crystal Clear" -> {
                    bb?.setStrength(0.toShort())
                    virt?.setStrength(300.toShort())
                    rev?.setPreset(PresetReverb.PRESET_SMALLROOM)
                }
                "None" -> {
                    // Already reset above
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun applyPreset(presetIndex: Int) {
        try {
            equalizer?.let {
                it.usePreset(presetIndex.toShort())
                _eqLevels.value = (0 until it.numberOfBands).map { b -> it.getBandLevel(b.toShort()).toInt() }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes == 0) {
            _sleepTimerMillis.value = null
            return
        }
        val millis = minutes * 60 * 1000L
        _sleepTimerMillis.value = millis
        sleepTimerJob = viewModelScope.launch {
            var remaining = millis
            while (remaining > 0) {
                delay(1000)
                remaining -= 1000
                _sleepTimerMillis.value = remaining
            }
            _sleepTimerMillis.value = null
            mediaController?.pause()
        }
    }

    fun updateEqBand(band: Int, level: Int) {
        equalizer?.setBandLevel(band.toShort(), level.toShort())
        _eqLevels.value = _eqLevels.value.toMutableList().apply { set(band, level) }
    }

    fun onSearch(query: String) {
        _searchQuery.value = query
    }

    private fun startPositionPolling() {
        viewModelScope.launch {
            while (true) {
                updateDeviceVolumeState()
                mediaController?.let {
                    if (it.playbackState != Player.STATE_IDLE) {
                        _currentPosition.value = it.currentPosition
                        // Also update duration if it was unknown (C.TIME_UNSET)
                        if (it.duration > 0 && _duration.value != it.duration) {
                            _duration.value = it.duration
                        }
                    }
                }
                delay(200) // 200ms for smooth updates without too much overhead
            }
        }
    }

    fun loadSongs(context: Context) {
        viewModelScope.launch {
            _isLoading.value = true
            
            // Load play counts and My Playlist from SharedPreferences
            val prefs = context.getSharedPreferences("music_prefs", Context.MODE_PRIVATE)
            
            // Check for first launch
            val isFirstLaunch = prefs.getBoolean("first_launch", true)
            if (isFirstLaunch && _screen.value == AppScreen.MAIN_MENU) {
                _screen.value = AppScreen.WELCOME
            } else if (_screen.value == AppScreen.MAIN_MENU) {
                _showSplash.value = true
            }

            val countsJson = prefs.getString("play_counts", "{}") ?: "{}"
            val countsMap = mutableMapOf<Long, Int>()
            try {
                val json = JSONObject(countsJson)
                json.keys().forEach { key ->
                    countsMap[key.toLong()] = json.getInt(key)
                }
            } catch (_: Exception) {}
            _playCounts.value = countsMap

            val userPlaylistsJson = prefs.getString("user_playlists", null)
            val playlistsMap = mutableMapOf<String, Playlist>()
            if (userPlaylistsJson != null) {
                try {
                    val json = JSONObject(userPlaylistsJson)
                    json.keys().forEach { name ->
                        val pObj = json.getJSONObject(name)
                        val songIdsArray = pObj.getJSONArray("songIds")
                        val coverUri = pObj.optString("coverUri", "").ifEmpty { null }
                        val songIds = mutableSetOf<Long>()
                        for (i in 0 until songIdsArray.length()) {
                            songIds.add(songIdsArray.getLong(i))
                        }
                        playlistsMap[name] = Playlist(name, songIds, coverUri)
                    }
                } catch (_: Exception) {
                    // Fallback for old format
                    try {
                        val json = JSONObject(userPlaylistsJson)
                        json.keys().forEach { name ->
                            val songIdsArray = json.getJSONArray(name)
                            val songIds = mutableSetOf<Long>()
                            for (i in 0 until songIdsArray.length()) {
                                songIds.add(songIdsArray.getLong(i))
                            }
                            playlistsMap[name] = Playlist(name, songIds)
                        }
                    } catch (_: Exception) {}
                }
            } else {
                // Migrate from old single playlist if exists
                val myPlaylistIdsSet = prefs.getStringSet("custom_playlist", emptySet()) ?: emptySet()
                if (myPlaylistIdsSet.isNotEmpty()) {
                    val ids = myPlaylistIdsSet.map { it.toLong() }.toSet()
                    playlistsMap["My Playlist"] = Playlist("My Playlist", ids)
                } else {
                    playlistsMap["My Playlist"] = Playlist("My Playlist")
                }
            }
            _userPlaylists.value = playlistsMap

            val customArtsJson = prefs.getString("custom_song_arts", "{}") ?: "{}"
            val customArtsMap = mutableMapOf<Long, String>()
            try {
                val json = JSONObject(customArtsJson)
                json.keys().forEach { id ->
                    customArtsMap[id.toLong()] = json.getString(id)
                }
            } catch (_: Exception) {}
            _customSongArts.value = customArtsMap
            if (_selectedPlaylistName.value == null) {
                _selectedPlaylistName.value = "My Playlist"
            }

            // Apply saved language preference - Unified with MainActivity
            val settingsPrefs = application.getSharedPreferences("settings", Context.MODE_PRIVATE)
            val savedLanguage = settingsPrefs.getString("language", null)
            if (savedLanguage != null) {
                setLanguage(savedLanguage, context)
            } else {
                // Default to device language if supported, or English
                val deviceLocale = Locale.getDefault().language
                val langName = when (deviceLocale) {
                    "zh" -> "Mandarin (Chinese)"
                    "fr" -> "French"
                    "de" -> "Germany"
                    "es" -> "Spanish"
                    "hi" -> "Hindi"
                    "ru" -> "Russian"
                    "ar" -> "Arabic"
                    "it" -> "Italiano"
                    else -> "English"
                }
                setLanguage(langName, context)
            }

            val songs = mutableListOf<Song>()
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DATE_ADDED,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATA
            )
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            try {
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    null,
                    null
                )?.use { cursor ->
                    val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                    val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idColumn)
                        val title = cursor.getString(titleColumn) ?: "Unknown Title"
                        val artist = cursor.getString(artistColumn) ?: "Unknown Artist"
                        val album = cursor.getString(albumColumn) ?: "Unknown Album"
                        val dateAdded = cursor.getLong(dateAddedColumn)
                        val duration = cursor.getLong(durationColumn)
                        val path = cursor.getString(dataColumn) ?: ""
                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id
                        )
                        songs.add(Song(id, title, artist, album, contentUri, path, dateAdded, duration))
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
            
            // Arrange songs in alphabetical order by title
            _songList.value = songs.sortedBy { it.title.lowercase() }
            _isLoading.value = false
        }
    }

    fun createPlaylist(name: String) {
        val current = _userPlaylists.value.toMutableMap()
        if (!current.containsKey(name)) {
            current[name] = Playlist(name)
            _userPlaylists.value = current
            savePlaylists()
        }
    }

    fun deletePlaylist(name: String) {
        val current = _userPlaylists.value.toMutableMap()
        current.remove(name)
        _userPlaylists.value = current
        if (_selectedPlaylistName.value == name) {
            _selectedPlaylistName.value = current.keys.firstOrNull()
        }
        savePlaylists()
    }

    fun renamePlaylist(oldName: String, newName: String) {
        val current = _userPlaylists.value.toMutableMap()
        val playlist = current[oldName] ?: return
        current.remove(oldName)
        current[newName] = playlist.copy(name = newName)
        _userPlaylists.value = current
        if (_selectedPlaylistName.value == oldName) {
            _selectedPlaylistName.value = newName
        }
        savePlaylists()
    }

    fun selectPlaylist(name: String?) {
        _selectedPlaylistName.value = name
        _playlistType.value = when (name) {
            "Recently Added" -> PlaylistType.RECENTLY_ADDED
            "Most Played" -> PlaylistType.MOST_PLAYED
            null -> PlaylistType.ALL
            else -> PlaylistType.MY_PLAYLIST
        }
    }

    fun toggleSongInPlaylist(songId: Long, playlistName: String) {
        val current = _userPlaylists.value.toMutableMap()
        val playlist = current[playlistName] ?: Playlist(playlistName)
        val songIds = playlist.songIds.toMutableSet()
        if (songIds.contains(songId)) {
            songIds.remove(songId)
        } else {
            songIds.add(songId)
        }
        current[playlistName] = playlist.copy(songIds = songIds)
        _userPlaylists.value = current
        savePlaylists()
    }

    fun toggleSelection(songId: Long) {
        val current = _selectedSongIds.value.toMutableSet()
        if (current.contains(songId)) {
            current.remove(songId)
            if (current.isEmpty()) {
                _isSelectionMode.value = false
            }
        } else {
            current.add(songId)
            _isSelectionMode.value = true
        }
        _selectedSongIds.value = current
    }

    fun clearSelection() {
        _selectedSongIds.value = emptySet()
        _isSelectionMode.value = false
    }

    fun addSelectionToPlaylist(playlistName: String) {
        val current = _userPlaylists.value.toMutableMap()
        val playlist = current[playlistName] ?: Playlist(playlistName)
        val songIds = playlist.songIds.toMutableSet()
        songIds.addAll(_selectedSongIds.value)
        current[playlistName] = playlist.copy(songIds = songIds)
        _userPlaylists.value = current
        savePlaylists()
        clearSelection()
    }

    private fun savePlaylists() {
        val prefs = application.getSharedPreferences("music_prefs", Context.MODE_PRIVATE)
        val json = JSONObject()
        _userPlaylists.value.forEach { (name, playlist) ->
            val pObj = JSONObject()
            val songIdsArray = org.json.JSONArray()
            playlist.songIds.forEach { songIdsArray.put(it) }
            pObj.put("songIds", songIdsArray)
            pObj.put("coverUri", playlist.coverUri)
            json.put(name, pObj)
        }
        prefs.edit { putString("user_playlists", json.toString()) }
    }

    private fun saveFileToInternal(uri: Uri, fileName: String): String? {
        return try {
            val context = application.applicationContext
            val inputStream = context.contentResolver.openInputStream(uri)
            val file = File(context.filesDir, fileName)
            val outputStream = java.io.FileOutputStream(file)
            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(file).toString()
        } catch (e: Exception) {
            android.util.Log.e("MusicViewModel", "Error saving file", e)
            null
        }
    }

    fun setPlaylistCover(playlistName: String, uri: Uri) {
        val savedUri = saveFileToInternal(uri, "playlist_${playlistName.hashCode()}.jpg") ?: return
        val current = _userPlaylists.value.toMutableMap()
        val playlist = current[playlistName] ?: return
        current[playlistName] = playlist.copy(coverUri = savedUri)
        _userPlaylists.value = current
        savePlaylists()
    }

    fun setSongCustomArt(songId: Long, uri: Uri) {
        val savedUri = saveFileToInternal(uri, "song_$songId.jpg") ?: return
        val current = _customSongArts.value.toMutableMap()
        current[songId] = savedUri
        _customSongArts.value = current
        
        val prefs = application.getSharedPreferences("music_prefs", Context.MODE_PRIVATE)
        val json = JSONObject()
        current.forEach { (id, art) -> json.put(id.toString(), art) }
        prefs.edit { putString("custom_song_arts", json.toString()) }
    }

    private fun incrementPlayCount(songId: Long) {
        val current = _playCounts.value.toMutableMap()
        val newCount = current.getOrDefault(songId, 0) + 1
        current[songId] = newCount
        _playCounts.value = current
        
        val prefs = application.getSharedPreferences("music_prefs", Context.MODE_PRIVATE)
        val json = JSONObject()
        current.forEach { (id, count) -> json.put(id.toString(), count) }
        prefs.edit { putString("play_counts", json.toString()) }
    }

    fun playSong(song: Song) {
        pendingPlayNextQueue.clear()
        val sourceScreen = _screen.value
        val sourcePlaylistType = _playlistType.value
        
        _currentSong.value = song
        _lyrics.value = emptyList()
        _screen.value = AppScreen.PLAYER
        _currentLcdMode.value = LcdMode.VISUALIZER
        
        incrementPlayCount(song.id)
        
        mediaController?.let { player ->
            try {
                // Determine the list of songs to play based on the current screen/playlist
                val playList: List<Song> = when (sourceScreen) {
                    AppScreen.PLAYLISTS -> {
                        when (sourcePlaylistType) {
                            PlaylistType.RECENTLY_ADDED -> recentlyAdded.value
                            PlaylistType.MOST_PLAYED -> mostPlayed.value
                            PlaylistType.MY_PLAYLIST -> myPlaylist.value
                            PlaylistType.ALL -> _songList.value
                        }
                    }
                    AppScreen.LIBRARY -> {
                        val folderPath = _selectedFolder.value
                        if (folderPath != null) {
                            getSongsInFolder(folderPath)
                        } else {
                            songList.value
                        }
                    }
                    AppScreen.PLAYER -> {
                        if (currentPlayingPlaylist.isNotEmpty()) {
                            val alreadyInQueue = currentPlayingPlaylist.find { it.id == song.id } != null
                            if (alreadyInQueue) {
                                currentPlayingPlaylist
                            } else {
                                currentPlayingPlaylist + listOf(song)
                            }
                        } else {
                            _songList.value
                        }
                    }
                    else -> _songList.value
                }
                currentPlayingPlaylist = playList
                
                val mediaItems = playList.map { songItem ->
                    MediaItem.Builder()
                        .setUri(songItem.uri)
                        .setMediaMetadata(
                            androidx.media3.common.MediaMetadata.Builder()
                                .setTitle(songItem.title)
                                .setArtist(songItem.artist)
                                .setAlbumTitle(songItem.album)
                                .build()
                        )
                        .build()
                }
                val startIndex = playList.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                
                player.setMediaItems(mediaItems, startIndex, 0L)
                player.prepare()
                player.play()
                player.shuffleModeEnabled = _shuffleModeEnabled.value
                player.repeatMode = _repeatMode.value
            } catch (_: Exception) {
                android.util.Log.e("MusicViewModel", "Error starting playback")
            }
        }
    }

    fun fetchLyrics(song: Song, forceLyricsMode: Boolean = true) {
        if (_isSearchingLyrics.value) return
        
        viewModelScope.launch {
            _isSearchingLyrics.value = true
            _lyrics.value = emptyList()
            _currentLyricSource.value = null
            currentSourceIndex = 0
            if (forceLyricsMode) {
                _currentLcdMode.value = LcdMode.LYRICS
            }
            
            val context = application.applicationContext
            
            // 1. Try SharedPreferences cache first (Fastest)
            val prefs = context.getSharedPreferences("lyrics_cache", Context.MODE_PRIVATE)
            val cachedLrc = prefs.getString(song.id.toString(), null)
            
            if (!cachedLrc.isNullOrBlank()) {
                android.util.Log.d("MusicViewModel", "Loading cached lyrics for ${song.title}")
                _lyrics.value = LyricEngine.parseLrc(cachedLrc)
                _currentLyricSource.value = "Local Cache"
                _isSearchingLyrics.value = false
                return@launch
            }

            // 2. Perform online search
            android.util.Log.d("MusicViewModel", "Searching online for ${song.title}")
            performLyricsFetch(song.artist, song.title, song.duration)
            
            // 3. If online search results in "Not Found" (mock lyrics), try the local drive folder as a final fallback
            if (_currentLyricSource.value == "Not Found") {
                val localLyrics = loadLyricsFromFile(song)
                if (localLyrics != null) {
                    android.util.Log.d("MusicViewModel", "Fallback: Found lyrics in local folder for ${song.title}")
                    _lyrics.value = LyricEngine.parseLrc(localLyrics)
                    _currentLyricSource.value = "Local File"
                }
            }
        }
    }

    private fun loadLyricsFromFile(song: Song): String? {
        return try {
            val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "MyExpressMusic/Lyrics")
            if (!folder.exists()) return null
            
            // Standardize sanitization: replace both / and \
            val sanitizedArtist = song.artist.replace("/", "_").replace("\\", "_")
            val sanitizedTitle = song.title.replace("/", "_").replace("\\", "_")
            
            val fileName = "$sanitizedArtist - $sanitizedTitle.lrc"
            val file = File(folder, fileName)
            if (file.exists()) return file.readText()
            
            val fileAlt = File(folder, "$sanitizedTitle.lrc")
            if (fileAlt.exists()) return fileAlt.readText()
            
            null
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun performLyricsFetch(artist: String, title: String, durationMs: Long = 0L) {
        _isSearchingLyrics.value = true
        
        val (cArtist, cTitle) = LyricEngine.smartSearchDetect(artist, title)
        
        android.util.Log.d("MusicViewModel", "Starting smart lyric fetch for: '$cArtist' - '$cTitle' (Original: '$artist' - '$title') Source index: $currentSourceIndex")

        val sourcesChecked = mutableListOf<String>()
        val sourceNames = listOf("Lyrics.ovh", "LRCLIB (Direct)", "LRCLIB (Search)", "Musixmatch", "AZLyrics", "Lyrics.com")

        // Ensure we start from the currentSourceIndex (which defaults to 0)
        var state = lyricsRepository.fetchFromSource(currentSourceIndex, cArtist, cTitle, durationMs)
        if (state is LyricsState.Error) {
            sourcesChecked.add(sourceNames.getOrElse(currentSourceIndex) { "Source $currentSourceIndex" })
        }
        
        // Sequential fallback logic: if current failed and we have more sources, try next automatically
        while (state is LyricsState.Error && currentSourceIndex < 5) {
            android.util.Log.d("MusicViewModel", "Source $currentSourceIndex failed for '$cArtist - $cTitle', trying next automatically. Error: ${state.message}")
            currentSourceIndex++
            state = lyricsRepository.fetchFromSource(currentSourceIndex, cArtist, cTitle, durationMs)
            if (state is LyricsState.Error) {
                sourcesChecked.add(sourceNames.getOrElse(currentSourceIndex) { "Source $currentSourceIndex" })
            }
        }

        // --- RETRY WITH SWAP: If exhausted, swap Artist and Title and try again ---
        if (state is LyricsState.Error && cArtist.isNotBlank() && cTitle.isNotBlank() && cArtist != cTitle) {
            android.util.Log.d("MusicViewModel", "Exhausted primary chain. Attempting SWAP retry (Artist <-> Title): '$cTitle' - '$cArtist'")
            sourcesChecked.add("--- Trying Swapped Order ---")
            currentSourceIndex = 0 
            state = lyricsRepository.fetchFromSource(currentSourceIndex, cTitle, cArtist, durationMs)
            if (state is LyricsState.Error) sourcesChecked.add(sourceNames[0] + " (Swapped)")
            
            while (state is LyricsState.Error && currentSourceIndex < 5) {
                currentSourceIndex++
                state = lyricsRepository.fetchFromSource(currentSourceIndex, cTitle, cArtist, durationMs)
                if (state is LyricsState.Error) {
                    sourcesChecked.add(sourceNames.getOrElse(currentSourceIndex) { "Source $currentSourceIndex" } + " (Swapped)")
                }
            }
        }

        // --- FINAL BROAD SEARCH: Just try the original title (often contains everything) ---
        if (state is LyricsState.Error && title.isNotBlank()) {
            val broadQuery = LyricEngine.cleanForSearch(title)
            android.util.Log.d("MusicViewModel", "Exhausted specific searches. Trying broad query: '$broadQuery'")
            sourcesChecked.add("--- Trying Broad Query ---")
            // Try LRCLIB Search and Lyrics.com with the full cleaned title string
            currentSourceIndex = 2 // LRCLIB Search
            state = lyricsRepository.fetchFromSource(currentSourceIndex, "", broadQuery, durationMs)
            if (state is LyricsState.Error) {
                currentSourceIndex = 5 // Lyrics.com
                state = lyricsRepository.fetchFromSource(currentSourceIndex, "", broadQuery, durationMs)
            }
        }
        
        when (state) {
            is LyricsState.Success -> {
                android.util.Log.i("MusicViewModel", "Lyrics found from ${state.sourceName}")
                val parsedLyrics = LyricEngine.parseLrc(state.lyricsText)
                _lyrics.value = parsedLyrics
                _currentLyricSource.value = state.sourceName
                _currentLcdMode.value = LcdMode.LYRICS
                _currentSong.value?.let { saveLyrics(it, parsedLyrics) }
                _isSearchingLyrics.value = false // Set searching to false immediately on success
            }
            is LyricsState.Error -> {
                android.util.Log.w("MusicViewModel", "All lyric sources failed. Reached end of chain.")
                _lyrics.value = LyricEngine.generateMockLyrics(title, artist, sourcesChecked, application.applicationContext)
                _currentLyricSource.value = "Not Found"
                _currentLcdMode.value = LcdMode.LYRICS // Keep in lyrics mode even if mock
                _isSearchingLyrics.value = false // Set searching to false before fallback check
            }
            else -> {
                _isSearchingLyrics.value = false
            }
        }
    }

    fun fetchNextAvailableSource() {
        val song = _currentSong.value ?: return
        if (_isSearchingLyrics.value) return
        
        if (currentSourceIndex >= 5) {
            // Already at the end, maybe try refreshing first source again or show mock
            android.util.Log.d("MusicViewModel", "Manual skip: No more sources, showing mock.")
            val sourceNames = listOf("Lyrics.ovh", "LRCLIB (Direct)", "LRCLIB (Search)", "Musixmatch", "AZLyrics", "Lyrics.com")
            _lyrics.value = LyricEngine.generateMockLyrics(song.title, song.artist, sourceNames, application.applicationContext)
            _currentLyricSource.value = "No more sources"
            _currentLcdMode.value = LcdMode.LYRICS
        } else {
            currentSourceIndex++
            android.util.Log.d("MusicViewModel", "Manual skip: trying next source $currentSourceIndex")
            viewModelScope.launch(Dispatchers.IO) {
                performLyricsFetch(song.artist, song.title, song.duration)
            }
        }
    }

    fun cycleVisualizer() {
        // Expanded to 15 high-fidelity modes
        _visualizerMode.value = (_visualizerMode.value + 1) % 15
    }

    fun cycleLcdMode() {
        val next = when (_currentLcdMode.value) {
            LcdMode.VISUALIZER -> LcdMode.LYRICS
            LcdMode.LYRICS -> LcdMode.ALBUM_ART
            LcdMode.ALBUM_ART -> LcdMode.VISUALIZER
        }
        _currentLcdMode.value = next
    }

    fun togglePlayPause() {
        mediaController?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    fun playNext() {
        mediaController?.let {
            if (pendingPlayNextQueue.isNotEmpty()) {
                val nextIdx = pendingPlayNextQueue.removeFirst()
                if (nextIdx < it.mediaItemCount) {
                    it.seekTo(nextIdx, 0L)
                    return@let
                }
            }
            
            if (it.hasNextMediaItem()) {
                it.seekToNext()
            } else if (it.repeatMode == Player.REPEAT_MODE_ALL && it.mediaItemCount > 0) {
                it.seekTo(0, 0) // Only loop back if repeat mode is ALL
            }
        }
    }

    fun playPrevious() {
        mediaController?.let {
            if (it.hasPreviousMediaItem()) {
                it.seekToPrevious()
            } else if (it.repeatMode == Player.REPEAT_MODE_ALL && it.mediaItemCount > 0) {
                it.seekTo(it.mediaItemCount - 1, 0) // Only loop back if repeat mode is ALL
            }
        }
    }

    fun seekTo(position: Long) {
        mediaController?.seekTo(position)
        _currentPosition.value = position
    }

    private fun updateDeviceVolumeState() {
        audioManager?.let { am ->
            val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            _deviceVolume.value = current.toFloat() / max
        }
    }

    fun setVolume(value: Float) {
        _deviceVolume.value = value
        // Sync device volume to the slider value
        audioManager?.let { am ->
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, (value * max).toInt(), 0)
        }
        
        // Ensure player volume is at max so we can boost on top of it
        mediaController?.volume = 1.0f
    }

    fun toggleBooster() {
        _isBoosterEnabled.value = !_isBoosterEnabled.value
        applyVolumeBoost(_isBoosterEnabled.value)
    }

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var enhancerSessionId: Int = -1

    private fun applyVolumeBoost(enabled: Boolean) {
        // Gain is in millibels (mB). 100 mB = 1 dB.
        // 20% boost is approximately 2.0dB, so we target 200mB.
        val targetGainmB = if (enabled) 200 else 0
        
        try {
            val sessionId = PlaybackService.currentAudioSessionId
            if (sessionId != 0) {
                // Create or recreate if session ID changed
                if (loudnessEnhancer == null || enhancerSessionId != sessionId) {
                    loudnessEnhancer?.release()
                    loudnessEnhancer = LoudnessEnhancer(sessionId)
                    enhancerSessionId = sessionId
                }
                loudnessEnhancer?.setTargetGain(targetGainmB)
                loudnessEnhancer?.enabled = true
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveLyrics(song: Song, lyricsLines: List<LyricLine>) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val lrcContent = lyricsLines.joinToString("\n") { line ->
                    val min = line.timestampMs / 60000
                    val sec = (line.timestampMs % 60000) / 1000
                    val ms = (line.timestampMs % 1000) / 10
                    String.format(Locale.US, "[%02d:%02d.%02d]%s", min, sec, ms, line.text)
                }
                
                application.getSharedPreferences("lyrics_cache", Context.MODE_PRIVATE).edit {
                    putString(song.id.toString(), lrcContent)
                }
                _currentLyricSource.value = "${_currentLyricSource.value} (Saved)"
            } catch (_: Exception) {
                android.util.Log.e("MusicViewModel", "Error saving lyrics")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        mediaController?.release()
        visualizer?.release()
        equalizer?.release()
        virtualizer?.release()
        bassBoost?.release()
        reverb?.release()
        loudnessEnhancer?.release()
    }

    fun setAsRingtone(context: Context, song: Song, startMs: Long, endMs: Long) {
        if (!Settings.System.canWrite(context)) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
            intent.data = "package:${context.packageName}".toUri()
            context.startActivity(intent)
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_RINGTONE, true)
                }
                try {
                    context.contentResolver.update(song.uri, values, null, null)
                } catch (e: Exception) {
                    android.util.Log.e("MusicViewModel", "Could not update MediaStore IS_RINGTONE", e)
                }

                RingtoneManager.setActualDefaultRingtoneUri(
                    context,
                    RingtoneManager.TYPE_RINGTONE,
                    song.uri
                )
                
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.ringtone_set_success, song.title), Toast.LENGTH_LONG).show()
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.ringtone_set_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
