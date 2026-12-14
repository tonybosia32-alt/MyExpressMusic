package com.ToBoGaming.TitanMUsicPlayer

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

interface MusicFactsApi {
    @GET("daily_facts.json")
    suspend fun getDailyFacts(): DailyFactsResponse
}

class MusicFactsRepository(private val context: Context) {
    private val gson = Gson()
    private val prefs: SharedPreferences = context.getSharedPreferences("music_facts_prefs", Context.MODE_PRIVATE)
    
    private val DAILY_FACTS_URL = "https://raw.githubusercontent.com/ToBoGaming/MyExpressMusic/main/"

    private val retrofit = Retrofit.Builder()
        .baseUrl(DAILY_FACTS_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    private val api = retrofit.create(MusicFactsApi::class.java)

    suspend fun getDailyFacts(): DailyFactsResponse = withContext(Dispatchers.IO) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val cachedJson = prefs.getString("cached_facts", null)
        val cachedDate = prefs.getString("last_fetched_date", "")

        if (cachedDate == today && cachedJson != null) {
            try {
                return@withContext gson.fromJson(cachedJson, DailyFactsResponse::class.java)
            } catch (e: Exception) {
                // Fallback to network if cache is corrupted
            }
        }

        try {
            val response = api.getDailyFacts()
            prefs.edit {
                putString("cached_facts", gson.toJson(response))
                putString("last_fetched_date", today)
            }
            response
        } catch (e: Exception) {
            // Return cache if network fails, or fallback to pre-bundled
            cachedJson?.let {
                try {
                    return@withContext gson.fromJson(it, DailyFactsResponse::class.java)
                } catch (_: Exception) {}
            }
            getFallbackFacts()
        }
    }

    private fun getFallbackFacts(): DailyFactsResponse {
        return DailyFactsResponse(
            date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
            stories = listOf(
                MusicStory(
                    id = 101,
                    category = "On This Day in History",
                    hook = "Did you know that in 1969, The Beatles gave their final public performance?",
                    story = "On January 30, 1969, The Beatles performed an unannounced concert on the rooftop of their Apple Corps headquarters in London. It lasted 42 minutes before the police asked them to turn down the volume. It became one of the most iconic moments in rock history.",
                    bonusFact = "This was the last time the band ever performed together in public."
                ),
                MusicStory(
                    id = 102,
                    category = "Reggae & Pacific Legends",
                    hook = "Did you know Bob Marley was buried with three very specific items?",
                    story = "Bob Marley, the king of Reggae, was buried in a crypt at Nine Mile, Jamaica. Alongside him were his red Gibson Les Paul guitar, a Bible opened at Psalm 23, and a stalk of ganja.",
                    bonusFact = "His final words to his son Ziggy were 'Money can't buy life.'"
                ),
                MusicStory(
                    id = 103,
                    category = "Gospel & Worship",
                    hook = "Did you know 'Amazing Grace' was written by a former slave ship captain?",
                    story = "John Newton wrote the lyrics to 'Amazing Grace' in 1772. He was a slave trader who, after a spiritual conversion during a violent storm at sea, eventually became an abolitionist and clergyman.",
                    bonusFact = "The song is estimated to be performed about 10 million times annually."
                ),
                MusicStory(
                    id = 104,
                    category = "Asia & Global Legends",
                    hook = "Did you know 'Sukiyaki' is the only Japanese-language song to hit #1 in the US?",
                    story = "Kyu Sakamoto's 1963 hit 'Sukiyaki' reached the top of the Billboard Hot 100. Despite its title (a Japanese dish), the song is actually a sad ballad titled 'Ue o Muite Arukō' (I Look Up as I Walk).",
                    bonusFact = "It has sold over 13 million copies worldwide."
                ),
                MusicStory(
                    id = 105,
                    category = "Banned & Censored",
                    hook = "Did you know the BBC once banned 'Lucy in the Sky with Diamonds'?",
                    story = "The BBC banned the Beatles song because they believed the initials of the title (L.S.D.) referred to the drug. John Lennon insisted the inspiration was a drawing by his son Julian.",
                    bonusFact = "The song was actually inspired by a girl named Lucy O'Donnell."
                )
            )
        )
    }

    fun toggleBookmark(storyId: Int) {
        val bookmarks = getBookmarks().toMutableSet()
        if (bookmarks.contains(storyId)) {
            bookmarks.remove(storyId)
        } else {
            bookmarks.add(storyId)
        }
        prefs.edit {
            putStringSet("bookmarked_ids", bookmarks.map { it.toString() }.toSet())
        }
    }

    fun getBookmarks(): Set<Int> {
        val set = prefs.getStringSet("bookmarked_ids", emptySet<String>())
        return set?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
    }
}
