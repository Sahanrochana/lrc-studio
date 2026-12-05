package com.lrcstudio.app.ui.library

import com.lrcstudio.app.data.model.LrcLine
import com.lrcstudio.app.data.model.Song
import com.lrcstudio.app.data.repository.SongRepository
import com.lrcstudio.app.data.parser.LrcParser
import com.lrcstudio.app.util.extractAudioMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class LibraryState(
    val songs: List<Song> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = ""
) {
    val filteredSongs: List<Song>
        get() = if (searchQuery.isBlank()) songs
        else songs.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.artist.contains(searchQuery, ignoreCase = true)
        }
}

class LibraryViewModel(private val songRepository: SongRepository) {
    private val _state = MutableStateFlow(LibraryState())
    val state: StateFlow<LibraryState> = _state

    init { refresh() }

    fun refresh() {
        val current = _state.value
        _state.value = LibraryState(songs = songRepository.getAll(), searchQuery = current.searchQuery)
    }

    fun onSearchQueryChange(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
    }

    private fun lyricLines(text: String): List<LrcLine> = text.lines()
        .filter { it.isNotBlank() }
        .mapIndexed { i, line -> LrcLine(text = line.trim(), index = i) }

    private fun fallbackTitle(audioPath: String): String = audioPath
        .substringAfterLast('/').substringBeforeLast('.')
        .replaceFirst(Regex("^[a-zA-Z]+:\\d+%2F"), "")
        .take(120).ifBlank { "Untitled" }

    fun createSongFromPastedText(text: String): Song {
        val saved = songRepository.add(Song(id = "", title = "Untitled", artist = "Unknown", lyrics = lyricLines(text)))
        refresh()
        return saved
    }

    fun createSongFromAudio(audioPath: String): Song {
        val saved = songRepository.add(Song(id = "", title = fallbackTitle(audioPath), artist = "Unknown", audioPath = audioPath))
        refresh()
        return saved
    }

    suspend fun createAudioProject(audioPath: String, lyrics: String): Song {
        val meta = withContext(Dispatchers.IO) {
            try {
                extractAudioMetadata(audioPath)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
        val song = Song(
            id = "",
            title = meta?.title?.takeIf { it.isNotBlank() } ?: fallbackTitle(audioPath),
            artist = meta?.artist?.takeIf { it.isNotBlank() } ?: "Unknown",
            album = meta?.album.orEmpty(),
            composer = meta?.composer.orEmpty(),
            audioPath = audioPath,
            lyrics = lyricLines(lyrics)
        )
        val saved = songRepository.add(song)
        refresh()
        return saved
    }

    fun createSongFromLrcContent(lrcContent: String): Song {
        val saved = songRepository.add(Song(id = "", title = "Untitled", artist = "Unknown", lyrics = LrcParser.parse(lrcContent)))
        refresh()
        return saved
    }

    fun deleteSong(id: String) {
        songRepository.remove(id)
        refresh()
    }
}
