package com.example.audioplayer.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class AudioFile(
    val uri: String,
    val id: Long,
    val title: String,
    val artist: String?,
    val duration: Int = 0,
    val displayName: String = "",
    val data: String = "",
//    val isFavorite: Boolean = false
) : Parcelable