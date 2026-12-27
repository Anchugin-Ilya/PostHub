package com.example.posthub.di

import android.content.Context
import com.example.posthub.data.local.AppDatabase
import com.example.posthub.data.remote.NetworkModule
import com.example.posthub.data.repository.OfflinePostRepository
import com.example.posthub.data.repository.PostRepository

interface AppContainer {
    val postRepository: PostRepository
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val database = AppDatabase.getDatabase(context)

    override val postRepository: PostRepository by lazy {
        OfflinePostRepository(
            dao = database.postDao(),
            api = NetworkModule.postApi
        )
    }
}