package com.ToBoGaming.TitanMUsicPlayer

import org.junit.Test
import org.junit.Assert.*

class LyricEngineTest {

    @Test
    fun testCleanForSearch() {
        assertEquals("Linkin Park", LyricEngine.cleanForSearch("Linkin Park"))
        assertEquals("In The End", LyricEngine.cleanForSearch("In The End (Official Video)"))
        assertEquals("Artist", LyricEngine.cleanForSearch("01. Artist"))
        assertEquals("Numb", LyricEngine.cleanForSearch("Numb [1080p]"))
        assertEquals("Song Name", LyricEngine.cleanForSearch("Song Name ft. Someone"))
    }

    @Test
    fun testSmartSearchDetect() {
        val cases = listOf(
            // inputArtist, inputTitle -> expectedArtist, expectedTitle
            Triple("<unknown>", "Linkin Park - Numb.mp3", "Linkin Park" to "Numb"),
            Triple("Unknown Artist", "Evanescence - Bring Me To Life [Official]", "Evanescence" to "Bring Me To Life"),
            Triple("Queen", "Bohemian Rhapsody (Remastered 2011)", "Queen" to "Bohemian Rhapsody"),
            Triple("", "System Of A Down - Toxicity", "System Of A Down" to "Toxicity"),
            Triple("Disturbed", "The Sound Of Silence (Official Video) [HD]", "Disturbed" to "The Sound Of Silence"),
            Triple("Artist", "01 track", "Artist" to "track")
        )

        cases.forEach { (a, t, expected) ->
            val result = LyricEngine.smartSearchDetect(a, t)
            assertEquals("Artist mismatch for $a - $t", expected.first, result.first)
            assertEquals("Title mismatch for $a - $t", expected.second, result.second)
        }
    }
    
    @Test
    fun testLongTitleTrimming() {
        // We set it to 4 words now
        val (_, t) = LyricEngine.smartSearchDetect("Artist", "This Is A Very Long Song Title That Should Be Trimmed")
        assertEquals("This Is A Very", t)
    }
}
