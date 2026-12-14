package com.ToBoGaming.TitanMUsicPlayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MusicFactsViewModel(private val repository: MusicFactsRepository) : ViewModel() {
    private val _stories = MutableStateFlow<List<MusicStory>>(emptyList())
    val stories: StateFlow<List<MusicStory>> = _stories.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isExpanded = MutableStateFlow(false)
    val isExpanded: StateFlow<Boolean> = _isExpanded.asStateFlow()

    private val _savedStoryIds = MutableStateFlow<Set<Int>>(emptySet())
    val savedStoryIds: StateFlow<Set<Int>> = _savedStoryIds.asStateFlow()

    private var rotationJob: Job? = null

    init {
        loadDailyFacts()
        _savedStoryIds.value = repository.getBookmarks()
    }

    private fun loadDailyFacts() {
        viewModelScope.launch {
            val response = repository.getDailyFacts()
            _stories.value = response.stories
            startRotationTimer()
        }
    }

    fun startRotationTimer() {
        rotationJob?.cancel()
        rotationJob = viewModelScope.launch {
            while (true) {
                delay(5 * 60 * 1000L) // 5 minutes
                if (!_isExpanded.value && _stories.value.isNotEmpty()) {
                    nextStory()
                }
            }
        }
    }

    fun stopRotationTimer() {
        rotationJob?.cancel()
    }

    fun nextStory() {
        if (_stories.value.isNotEmpty()) {
            _currentIndex.value = (_currentIndex.value + 1) % _stories.value.size
        }
    }

    fun previousStory() {
        if (_stories.value.isNotEmpty()) {
            _currentIndex.value = if (_currentIndex.value > 0) {
                _currentIndex.value - 1
            } else {
                _stories.value.size - 1
            }
        }
    }

    fun setExpanded(expanded: Boolean) {
        _isExpanded.value = expanded
        if (expanded) {
            stopRotationTimer()
        } else {
            startRotationTimer()
        }
    }

    fun toggleBookmark(story: MusicStory) {
        repository.toggleBookmark(story.id)
        _savedStoryIds.value = repository.getBookmarks()
    }
}
