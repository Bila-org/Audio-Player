package com.example.audioplayer.data.repository

import com.example.audioplayer.data.model.AudioFile

interface AudioRepository {

    suspend fun getAudioData(): List<AudioFile>

    suspend fun toggleFavorite(audioId: String)

}