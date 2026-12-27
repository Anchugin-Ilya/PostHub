package com.example.posthub.ui.detail

import com.example.posthub.data.local.PostEntity

data class PostDetailUiState(
    val post: PostEntity? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)