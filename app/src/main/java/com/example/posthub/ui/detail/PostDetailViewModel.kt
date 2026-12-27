package com.example.posthub.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.posthub.PostApplication
import com.example.posthub.data.repository.PostRepository
import com.example.posthub.data.repository.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PostDetailEvent {
    data object ToggleFavorite : PostDetailEvent
    data object Retry : PostDetailEvent
}

class PostDetailViewModel(
    private val repository: PostRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val postId: Int = checkNotNull(savedStateHandle["postId"])

    private val _uiState = MutableStateFlow(PostDetailUiState())
    val uiState: StateFlow<PostDetailUiState> = _uiState.asStateFlow()

    init {
        observePost()
        refreshPost()
    }

    private fun observePost() {
        viewModelScope.launch {
            repository.observePostById(postId).collect { entity ->
                _uiState.update {
                    it.copy(
                        post = entity,
                        isLoading = entity == null && it.errorMessage == null
                    )
                }
            }
        }
    }

    private fun refreshPost() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = repository.refreshSinglePost(postId)) {
                is Result.Success -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = null) }
                }
                is Result.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun onEvent(event: PostDetailEvent) {
        when (event) {
            PostDetailEvent.ToggleFavorite -> {
                val current = _uiState.value.post ?: return
                viewModelScope.launch {
                    repository.toggleFavorite(current.id, !current.isFavorite)
                }
            }
            PostDetailEvent.Retry -> refreshPost()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = (this[APPLICATION_KEY] as PostApplication)
                val savedStateHandle = createSavedStateHandle()
                PostDetailViewModel(
                    repository = app.container.postRepository,
                    savedStateHandle = savedStateHandle
                )
            }
        }
    }
}