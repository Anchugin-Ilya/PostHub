package com.example.posthub

import android.app.Application
import com.example.posthub.di.AppContainer
import com.example.posthub.di.DefaultAppContainer

class PostApplication : Application() {
    lateinit var container: AppContainer
    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}