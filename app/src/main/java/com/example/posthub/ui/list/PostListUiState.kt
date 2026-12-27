package com.example.posthub.ui.list

import com.example.posthub.data.local.PostEntity

data class PostListUiState(
    val posts: List<PostEntity> = emptyList(),
    val searchQuery: String = "",
    val onlyFavorites: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isRefreshing: Boolean = false
) {
    val visiblePosts: List<PostEntity>
        get() = posts.filter { post ->
            val matchesFavorite = !onlyFavorites || post.isFavorite
            val matchesQuery = searchQuery.isBlank() ||
                    post.title.contains(searchQuery, ignoreCase = true) ||
                    post.body.contains(searchQuery, ignoreCase = true)
            matchesFavorite && matchesQuery
        }
}