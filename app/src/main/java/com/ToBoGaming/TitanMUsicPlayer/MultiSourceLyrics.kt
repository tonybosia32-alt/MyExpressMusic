package com.ToBoGaming.TitanMUsicPlayer

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import okhttp3.OkHttpClient
import okhttp3.Interceptor
import okhttp3.Request
import kotlin.math.min

// --- 1. UI State Management ---

sealed class LyricsState {
    object Idle : LyricsState()
    object Loading : LyricsState()
    data class Success(val lyricsText: String, val sourceName: String) : LyricsState()
    data class Error(val message: String) : LyricsState()
}

// --- 2. Data Models ---

data class LyricsOvhResponse(val lyrics: String?)

data class MusixmatchResponse(
    val message: MusixmatchMessage
)
data class MusixmatchMessage(
    val body: MusixmatchBody?
)
data class MusixmatchBody(
    val lyrics: MusixmatchLyrics?
)
data class MusixmatchLyrics(
    @SerializedName("lyrics_body") val lyricsBody: String?
)

// --- 3. Retrofit Interfaces ---

interface LyricsOvhApi {
    @GET("v1/{artist}/{title}")
    suspend fun getLyrics(@Path("artist") artist: String, @Path("title") title: String): LyricsOvhResponse
}

interface MusixmatchApi {
    @GET("matcher.lyrics.get")
    suspend fun getLyrics(
        @Query("q_track") title: String,
        @Query("q_artist") artist: String,
        @Query("apikey") apiKey: String
    ): MusixmatchResponse
}

interface MusicBrainzApi {
    @GET("release")
    suspend fun searchRelease(
        @Query("query") query: String, 
        @Query("fmt") format: String = "json"
    ): Any 
}

// --- 4. Repository ---

class LyricsRepository {
    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val original = chain.request()
            val userAgent = original.header("User-Agent")
            
            val requestBuilder = original.newBuilder()
            
            // If User-Agent is not set or is the default Retrofit one, set our browser-like one
            if (userAgent == null || userAgent.contains("okhttp", ignoreCase = true)) {
                requestBuilder.header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
            }
            
            chain.proceed(requestBuilder.build())
        }
        .build()

    private val ovhApi = Retrofit.Builder()
        .baseUrl("https://api.lyrics.ovh/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build().create(LyricsOvhApi::class.java)

    private val musixmatchApi = Retrofit.Builder()
        .baseUrl("https://api.musixmatch.com/ws/1.1/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build().create(MusixmatchApi::class.java)

    private val musicBrainzApi = Retrofit.Builder()
        .baseUrl("https://musicbrainz.org/ws/2/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build().create(MusicBrainzApi::class.java)

    private val lrcLibApi = Retrofit.Builder()
        .baseUrl("https://lrclib.net/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build().create(LrcLibService::class.java)

    private val MUSIXMATCH_KEY = "YOUR_MUSIXMATCH_API_KEY"

    suspend fun fetchFromSource(sourceIndex: Int, artist: String, title: String, durationMs: Long? = null): LyricsState = withContext(Dispatchers.IO) {
        try {
            val query = if (artist.isNotBlank() && !artist.equals("Unknown Artist", true)) "$artist $title" else title
            val durationSec = durationMs?.let { (it / 1000).toInt() }

            when (sourceIndex) {
                0 -> { // Source 0: Lyrics.ovh
                    if (artist.isBlank() || artist.equals("Unknown Artist", true)) {
                        return@withContext LyricsState.Error("Lyrics.ovh requires artist.")
                    }
                    Log.d("LyricsRepo", "Lyrics.ovh: $artist - $title")
                    val response = ovhApi.getLyrics(artist, title)
                    if (!response.lyrics.isNullOrBlank()) {
                        LyricsState.Success(response.lyrics, "Lyrics.ovh")
                    } else {
                        LyricsState.Error("Lyrics.ovh empty.")
                    }
                }
                1 -> { // Source 1: LRCLIB (Enhanced)
                    Log.d("LyricsRepo", "LRCLIB Fetch: $artist - $title")
                    val response = NetworkClient.fetchLyricsForSong(artist, title, durationSec)
                    val content = response?.syncedLyrics ?: response?.plainLyrics
                    if (!content.isNullOrBlank()) {
                        LyricsState.Success(content, "LRCLIB")
                    } else {
                        LyricsState.Error("LRCLIB found nothing for: $artist - $title")
                    }
                }
                2 -> { // Source 2: LRCLIB (Search)
                    Log.d("LyricsRepo", "LRCLIB Search: $query")
                    val search = lrcLibApi.searchLyrics(query)
                    val firstWithLyrics = search.find { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }
                    val content = firstWithLyrics?.syncedLyrics ?: firstWithLyrics?.plainLyrics
                    if (!content.isNullOrBlank()) {
                        LyricsState.Success(content, "LRCLIB (Search)")
                    } else {
                        LyricsState.Error("LRCLIB Search found nothing with lyrics for: $query")
                    }
                }
                3 -> { // Source 3: Musixmatch
                    if (MUSIXMATCH_KEY == "YOUR_MUSIXMATCH_API_KEY") {
                        return@withContext LyricsState.Error("Musixmatch key missing.")
                    }
                    Log.d("LyricsRepo", "Musixmatch: $artist - $title")
                    val response = musixmatchApi.getLyrics(title, artist, MUSIXMATCH_KEY)
                    val lyricsBody = response.message.body?.lyrics?.lyricsBody
                    if (!lyricsBody.isNullOrBlank()) {
                        LyricsState.Success(lyricsBody, "Musixmatch")
                    } else {
                        LyricsState.Error("Musixmatch empty.")
                    }
                }
                4 -> { // Source 4: AZLyrics (Scraping)
                    if (artist.isBlank() || artist.equals("Unknown Artist", true)) {
                        return@withContext LyricsState.Error("AZLyrics requires artist.")
                    }
                    Log.d("LyricsRepo", "AZLyrics search: $artist - $title")
                    val lyrics = fetchFromAzLyrics(artist, title)
                    if (!lyrics.isNullOrBlank()) {
                        LyricsState.Success(lyrics, "AZLyrics")
                    } else {
                        LyricsState.Error("AZLyrics not found.")
                    }
                }
                5 -> { // Source 5: Lyrics.com (Scraping)
                    Log.d("LyricsRepo", "Lyrics.com search: $query")
                    val lyrics = fetchFromLyricsCom(query)
                    if (!lyrics.isNullOrBlank()) {
                        LyricsState.Success(lyrics, "Lyrics.com")
                    } else {
                        LyricsState.Error("Lyrics.com not found.")
                    }
                }
                else -> LyricsState.Error("No more sources.")
            }
        } catch (e: Exception) {
            Log.e("LyricsRepo", "Source $sourceIndex error", e)
            LyricsState.Error("Source $sourceIndex: ${e.message}")
        }
    }

    private suspend fun fetchFromLyricsCom(query: String): String? = withContext(Dispatchers.IO) {
        try {
            val searchUrl = "https://www.lyrics.com/serp.php?st=${java.net.URLEncoder.encode(query, "UTF-8")}"
            val searchRequest = okhttp3.Request.Builder()
                .url(searchUrl)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .build()
            
            val searchResponse = client.newCall(searchRequest).execute()
            if (!searchResponse.isSuccessful) return@withContext null
            val searchHtml = searchResponse.body?.string() ?: return@withContext null
            
            // Find the first lyric link: /lyric/12345/Artist/Title
            val linkRegex = Regex("href=\"(/lyric/[^\"]+)\"")
            val match = linkRegex.find(searchHtml) ?: return@withContext null
            val lyricUrl = "https://www.lyrics.com" + match.groupValues[1]
            
            val lyricRequest = okhttp3.Request.Builder()
                .url(lyricUrl)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .build()
            
            val lyricResponse = client.newCall(lyricRequest).execute()
            if (!lyricResponse.isSuccessful) return@withContext null
            val lyricHtml = lyricResponse.body?.string() ?: return@withContext null
            
            val lyricsRegex = Regex("<pre[^>]*id=\"lyric-body-text\"[^>]*>(.*?)</pre>", RegexOption.DOT_MATCHES_ALL)
            val lyricsMatch = lyricsRegex.find(lyricHtml)
            if (lyricsMatch != null) {
                return@withContext lyricsMatch.groupValues[1]
                    .replace(Regex("<[^>]*>"), "")
                    .replace("&quot;", "\"")
                    .replace("&amp;", "&")
                    .replace("&apos;", "'")
                    .trim()
            }
        } catch (e: Exception) { e.printStackTrace() }
        null
    }

    private suspend fun fetchFromAzLyrics(artist: String, title: String): String? = withContext(Dispatchers.IO) {
        try {
            fun format(s: String) = s.lowercase().replace(Regex("[^a-z0-9]"), "")
            var a = format(artist)
            if (a.startsWith("the") && a.length > 3) a = a.substring(3)
            val t = format(title)
            
            val url = "https://www.azlyrics.com/lyrics/$a/$t.html"
            val request = okhttp3.Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                .build()
            
            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val content = response.body?.string() ?: return@withContext null
                val marker = "<!-- Usage of azlyrics.com content by any third-party lyrics provider is prohibited by our licensing agreement. Sorry about that. -->"
                val start = content.indexOf(marker)
                if (start != -1) {
                    val body = content.substring(start + marker.length)
                    val end = body.indexOf("</div>")
                    if (end != -1) {
                        return@withContext body.substring(0, end)
                            .replace(Regex("<br/?>"), "\n")
                            .replace(Regex("<[^>]*>"), "")
                            .replace("&quot;", "\"")
                            .replace("&amp;", "&")
                            .trim()
                    }
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
        null
    }
}

// --- 5. ViewModel ---

class LyricsViewModelMulti(private val repository: LyricsRepository = LyricsRepository()) : ViewModel() {
    private val _uiState = MutableStateFlow<LyricsState>(LyricsState.Idle)
    val uiState: StateFlow<LyricsState> = _uiState.asStateFlow()

    private var currentSourceIndex = 0
    private var lastArtist = ""
    private var lastTitle = ""
    private var lastDurationMs: Long? = null
    private var fetchJob: Job? = null

    /**
     * Entry point to fetch lyrics for a new song.
     */
    fun fetchLyrics(artist: String, title: String, durationMs: Long? = null) {
        fetchJob?.cancel()
        lastArtist = artist
        lastTitle = title
        lastDurationMs = durationMs
        currentSourceIndex = 0 // Reset to start of chain
        performFetchWithFallbacks()
    }

    /**
     * Triggered by user tap/skip when lyrics are wrong.
     */
    fun fetchNextAvailableSource() {
        fetchJob?.cancel()
        currentSourceIndex++
        if (currentSourceIndex > 5) {
            _uiState.value = LyricsState.Error("No more sources available.")
        } else {
            performFetchWithFallbacks()
        }
    }

    private fun performFetchWithFallbacks() {
        if (lastArtist.isBlank() || lastTitle.isBlank()) return

        fetchJob = viewModelScope.launch {
            _uiState.value = LyricsState.Loading
            
            // 1. Initial Smart Detect (using LyricEngine if available, or just soft clean)
            // Note: Since LyricEngine is in MainActivity, we'll assume the caller passes cleaned metadata
            // or we could move LyricEngine to a shared location.
            
            var state = repository.fetchFromSource(currentSourceIndex, lastArtist, lastTitle, lastDurationMs)
            
            // 2. Sequential fallback loop
            while (state is LyricsState.Error && currentSourceIndex < 5) {
                if (!isActive) return@launch
                currentSourceIndex++
                state = repository.fetchFromSource(currentSourceIndex, lastArtist, lastTitle, lastDurationMs)
            }
            
            // 3. Optional: Add Swap and Broad search logic here if needed for standalone use
            
            if (isActive) {
                _uiState.value = state
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        fetchJob?.cancel()
    }
}
