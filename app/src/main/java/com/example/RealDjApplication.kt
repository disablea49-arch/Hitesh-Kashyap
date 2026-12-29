package com.example

import android.app.Application
import com.example.audio.RealDjAudioEngine
import com.example.data.DjDatabase
import com.example.data.DjRepository
import com.example.data.SettingsRepository

class RealDjApplication : Application() {
    lateinit var audioEngine: RealDjAudioEngine
        private set
    lateinit var database: DjDatabase
        private set
    lateinit var repository: DjRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = DjDatabase.getInstance(this)
        repository = DjRepository(this, database)
        settingsRepository = SettingsRepository(this)
        audioEngine = RealDjAudioEngine(this)
    }
}
