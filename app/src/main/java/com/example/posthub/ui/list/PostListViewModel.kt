package com.example.posthub.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.posthub.PostApplication
import com.example.posthub.data.repository.Result
import com.example.posthub.data.repository.PostRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PostListEvent {
    data class SearchQueryChanged(val query: String) : PostListEvent
    data class OnlyFavoritesToggled(val enabled: Boolean) : PostListEvent
    data object RefreshRequested : PostListEvent
    data object ErrorDismissed : PostListEvent
    data class FavoriteToggled(val postId: Int, val isFavorite: Boolean) : PostListEvent
}

class PostListViewModel(
    private val repository: PostRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PostListUiState())
    val uiState: StateFlow<PostListUiState> = _uiState.asStateFlow()

    private val searchQuery = MutableStateFlow("")
    private val onlyFavorites = MutableStateFlow(false)

    init {
        observeCacheAndState()
        refreshFromNetwork(force = false)
    }

    private fun observeCacheAndState() {
        viewModelScope.launch {
            combine(
                repository.observePosts(),
                searchQuery,
                onlyFavorites
            ) { posts, query, favOnly ->
                Triple(posts, query, favOnly)
            }.collect { (posts, query, favOnly) ->
                _uiState.update { current ->
                    current.copy(
                        posts = posts,
                        searchQuery = query,
                        onlyFavorites = favOnly,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onEvent(event: PostListEvent) {
        when (event) {
            is PostListEvent.SearchQueryChanged -> {
                searchQuery.value = event.query
                _uiState.update { it.copy(searchQuery = event.query) }
            }
            is PostListEvent.OnlyFavoritesToggled -> {
                onlyFavorites.value = event.enabled
                _uiState.update { it.copy(onlyFavorites = event.enabled) }
            }
            PostListEvent.RefreshRequested -> refreshFromNetwork(force = true)
            PostListEvent.ErrorDismissed -> _uiState.update { it.copy(errorMessage = null) }
            is PostListEvent.FavoriteToggled -> {
                viewModelScope.launch {
                    repository.toggleFavorite(event.postId, event.isFavorite)
                }
            }
        }
    }

    private fun refreshFromNetwork(force: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRefreshing = force,
                    isLoading = it.posts.isEmpty()
                )
            }
            when (val result = repository.refreshPosts(force)) {
                is Result.Success -> {
                    _uiState.update { it.copy(isRefreshing = false, isLoading = false, errorMessage = null) }
                }
                is Result.Error -> {
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            isLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = (this[APPLICATION_KEY] as PostApplication)
                PostListViewModel(repository = app.container.postRepository)
            }
        }
    }
}