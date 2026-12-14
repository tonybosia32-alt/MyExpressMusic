package com.ToBoGaming.TitanMUsicPlayer

import android.content.Context

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

object LyricEngine {
    fun parseLrc(lrc: String): List<LyricLine> {
        val lines = mutableListOf<LyricLine>()
        val timestampRegex = Regex("\\[(\\d{2}):(\\d{2})\\.(\\d{2,3})](.*)")
        val offsetRegex = Regex("\\[offset:\\s*([-+]?\\d+)]")
        
        var globalOffset = 0L
        val offsetMatch = offsetRegex.find(lrc)
        if (offsetMatch != null) {
            globalOffset = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
        }

        // Try parsing as LRC first
        lrc.lines().forEach { line ->
            val match = timestampRegex.find(line)
            if (match != null) {
                val min = match.groupValues[1].toLong()
                val sec = match.groupValues[2].toLong()
                val msStr = match.groupValues[3]
                val ms = if (msStr.length == 2) msStr.toLong() * 10 else msStr.toLong()
                val time = (min * 60 + sec) * 1000 + ms + globalOffset
                val text = match.groupValues[4].trim()
                if (text.isNotBlank()) {
                    lines.add(LyricLine(time, text))
                }
            }
        }

        // If no valid timestamps were found, treat as plain text
        if (lines.isEmpty()) {
            return lrc.lines()
                .filter { it.isNotBlank() }
                .mapIndexed { index, s -> 
                    // Filter out headers like [Verse] or [Chorus] if they are on their own lines
                    val cleanText = s.replace(Regex("\\[.*?]"), "").trim()
                    if (cleanText.isBlank()) null
                    else LyricLine((index * 3000).toLong(), cleanText) 
                }.filterNotNull()
        }

        return lines.sortedBy { it.timestampMs }
    }

    fun cleanForSearch(text: String): String {
        if (text.isBlank() || text.equals("<unknown>", ignoreCase = true) || text.equals("Unknown Artist", ignoreCase = true)) return ""
        
        // 1. Remove file extensions and leading track numbers
        var cleaned = text.replace(Regex("(?i)(\\.mp3|\\.wav|\\.m4a|\\.flac|\\.ogg|\\.aac|\\.wma)"), "")
            .replace(Regex("^\\d+\\s*[-._]+\\s*"), "") 
        
        // 2. Remove common junk and metadata tags aggressively
        // Including things like [1080p], (Official Music Video), etc.
        cleaned = cleaned.replace(Regex("(?i)\\(.*?\\)"), "") // Remove (...)
            .replace(Regex("(?i)\\[.*?]"), "") // Remove [...]
            .replace(Regex("(?i)\\{.*?\\}"), "") // Remove {...}
            
        val junkKeywords = listOf(
            "official", "video", "music", "lyrics?", "audio", "hd", "1080p", "720p", "4k", 
            "remastered", "remix", "version", "live", "studio", "karaoke", "tribute", 
            "cover", "original", "high quality", "hq", "full song", "extended", "clip",
            "explicit", "clean", "radio edit", "pop", "rock", "mp3", "free download"
        )
        val junkRegex = Regex("(?i)\\b(${junkKeywords.joinToString("|")})\\b")
        cleaned = cleaned.replace(junkRegex, "")

        // Remove "feat", "ft", etc. and everything after them in the segment
        cleaned = cleaned.replace(Regex("(?i)\\b(feat\\.?|ft\\.?|with|featuring|vs\\.?)\\b.*"), "")
        
        // 3. Normalize separators and whitespace
        // Keep some characters that might be part of the name but remove obvious junk
        cleaned = cleaned.replace(Regex("[()\\[\\]\\-:_|~*]"), " ")
            .trim().replace(Regex("\\s+"), " ")

        if (cleaned.isBlank()) {
            return text.replace(Regex("(?i)(\\.mp3|\\.wav|\\.m4a|\\.flac|\\.ogg)"), "").trim()
        }
        return cleaned
    }

    /**
     * Intelligent Artist/Title identification for messy filenames.
     * Extracts the likely Band name and significant words of the title.
     * Handles order swaps (Title - Artist) and multiple search attempts.
     */
    fun smartSearchDetect(artist: String, title: String): Pair<String, String> {
        fun softClean(s: String) = s.replace(Regex("(?i)(\\.mp3|\\.wav|\\.m4a|\\.flac|\\.ogg)"), "").trim()

        var rawA = softClean(artist)
        var rawT = softClean(title)

        // A. Identify Artist/Title if metadata is missing or artist is generic
        val isGenericArtist = rawA.isBlank() || 
                             rawA.lowercase().contains("unknown") || 
                             rawA.lowercase() == "<unknown>" ||
                             rawA.lowercase() == "artist"

        if (isGenericArtist) {
            // Try to split title if it contains common separators
            val separators = listOf(" - ", " – ", " — ", " | ", " ~ ", " _ ")
            var found = false
            for (sep in separators) {
                if (rawT.contains(sep)) {
                    val parts = rawT.split(sep, limit = 2)
                    if (parts[0].trim().isNotBlank() && parts[1].trim().isNotBlank()) {
                        rawA = parts[0]
                        rawT = parts[1]
                        found = true
                        break
                    }
                }
            }
            
            // If still not found, try a single dash if it looks like "Artist-Title" without spaces
            if (!found && rawT.contains("-")) {
                 val parts = rawT.split("-", limit = 2)
                 if (parts[0].trim().isNotBlank() && parts[1].trim().isNotBlank()) {
                     rawA = parts[0]
                     rawT = parts[1]
                 }
            }
        }

        val cleanA = cleanForSearch(rawA)
        val cleanT = cleanForSearch(rawT)
        
        // B. Final Title Optimization: Take the first 4 significant words (increased from 3)
        // This helps for songs with longer meaningful titles but still trims junk at the end
        val words = cleanT.split(" ").filter { it.isNotBlank() }
        val finalT = if (words.size > 4) {
            words.take(4).joinToString(" ")
        } else {
            cleanT
        }

        return Pair(cleanA, finalT)
    }

    fun generateMockLyrics(songTitle: String, artist: String = "Unknown", sourcesChecked: List<String> = emptyList(), context: Context): List<LyricLine> {
        val lines = mutableListOf(
            LyricLine(0, context.getString(R.string.mock_music_label, songTitle)),
            LyricLine(2000, context.getString(R.string.mock_artist_label, artist))
        )

        if (sourcesChecked.isNotEmpty()) {
            lines.add(LyricLine(4000, context.getString(R.string.mock_sources_checked, sourcesChecked.size)))
            sourcesChecked.forEachIndexed { index, source ->
                lines.add(LyricLine(6000L + (index * 2000), "✖ $source"))
            }
            val nextTime = 6000L + (sourcesChecked.size * 2000)
            lines.add(LyricLine(nextTime, context.getString(R.string.mock_not_found)))
            lines.add(LyricLine(nextTime + 2000, context.getString(R.string.mock_playing_local)))
        } else {
            lines.add(LyricLine(4000, context.getString(R.string.mock_online_not_found)))
            lines.add(LyricLine(6000, context.getString(R.string.mock_playing_local)))
        }

        lines.add(LyricLine(20000, context.getString(R.string.mock_player_active)))
        lines.add(LyricLine(23000, context.getString(R.string.mock_enjoy_visual)))
        return lines
    }
}
