package com.ToBoGaming.TitanMUsicPlayer

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val uri: Uri,
    val path: String = "",
    val dateAdded: Long = 0L,
    val duration: Long = 0L
)

data class Playlist(
    val name: String,
    val songIds: Set<Long> = emptySet(),
    val coverUri: String? = null
)

enum class LcdMode { VISUALIZER, LYRICS, ALBUM_ART }
enum class AppScreen { MAIN_MENU, LIBRARY, PLAYER, PLAYLISTS, BROWSER, WELCOME }
enum class PlaylistType { ALL, RECENTLY_ADDED, MOST_PLAYED, MY_PLAYLIST }
enum class SortType { TITLE, ARTIST, DATE_ADDED, ALBUM }
enum class LibraryViewMode { SONGS, FOLDERS }
