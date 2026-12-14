package com.ToBoGaming.TitanMUsicPlayer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

data class LyricsResponse(
    val id: Long,
    val trackName: String?,
    val artistName: String?,
    val albumName: String?,
    val duration: Double?,
    val instrumental: Boolean?,
    val plainLyrics: String?,
    val syncedLyrics: String?
)

interface LrcLibService {
    @GET("api/get")
    suspend fun getLyrics(
        @Query("artist_name") artist: String,
        @Query("track_name") title: String,
        @Query("duration") duration: Int? = null,
        @Header("LrcLib-App-Id") appId: String = "MyExpressMusic-Android-v1.0"
    ): LyricsResponse

    @GET("api/search")
    suspend fun searchLyrics(
        @Query("q") query: String,
        @Header("LrcLib-App-Id") appId: String = "MyExpressMusic-Android-v1.0"
    ): List<LyricsResponse>
}

object NetworkClient {
    private const val BASE_URL = "https://lrclib.net/"

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val service: LrcLibService = retrofit.create(LrcLibService::class.java)

    suspend fun fetchLyricsForSong(artist: String, title: String, duration: Int? = null): LyricsResponse? = withContext(Dispatchers.IO) {
        val cleanArtist = if (artist.equals("Unknown Artist", true)) "" else artist
        val cleanTitle = if (title.contains("(")) title.substringBefore("(").trim() else title

        try {
            service.getLyrics(cleanArtist, cleanTitle, duration)
        } catch (e: Exception) {
            try {
                // Improved search query: "Artist Title"
                val query = if (cleanArtist.isNotBlank()) "$cleanArtist $cleanTitle" else cleanTitle
                val results = service.searchLyrics(query)
                
                if (results.isNotEmpty()) {
                    results[0]
                } else {
                    // Broad search fallback: Use artist + just the first few letters of title
                    if (cleanArtist.isNotBlank() && cleanTitle.length > 2) {
                         val broadQuery = "$cleanArtist ${cleanTitle.take(3)}"
                         service.searchLyrics(broadQuery).firstOrNull()
                    } else null
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}