package com.example.audioplayer.presentation

import android.annotation.SuppressLint
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.saveable
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.example.audioplayer.data.model.AudioFile
import com.example.audioplayer.data.repository.AudioRepositoryImpl
import com.example.audioplayer.player.service.AudioServiceHandler
import com.example.audioplayer.player.service.AudioState
import com.example.audioplayer.player.service.PlayerEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltViewModel
class AudioViewModel @Inject constructor(
    private val audioRepository: AudioRepositoryImpl,
    private val audioServiceHandler: AudioServiceHandler,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    var duration by savedStateHandle.saveable { mutableStateOf(0L) }
    var progress by savedStateHandle.saveable { mutableStateOf(0f) }
    var progressString by savedStateHandle.saveable { mutableStateOf("00:00") }
    var isPlaying by savedStateHandle.saveable { mutableStateOf(false) }
    var currentSelectedAudio by savedStateHandle.saveable { mutableStateOf<AudioFile?>(null) }
    var audioList by savedStateHandle.saveable { mutableStateOf(listOf<AudioFile>()) }

    private val _uiState: MutableStateFlow<UIState> = MutableStateFlow(UIState.Initial)
    val uiState = _uiState.asStateFlow()

    init {
        loadAudioFiles()
    }

    init {
        viewModelScope.launch {
            audioServiceHandler.audioState.collect { state ->
                when (state) {
                    is AudioState.Buffering -> {
                        calculateProgressValue(state.progress)
                    }

                    is AudioState.CurrentPlaying -> {
                        currentSelectedAudio =
                            audioList.getOrNull(state.audioItemIndex)
                        // audioList[state.audioItemIndex]
                    }

                    AudioState.Initial -> _uiState.value = UIState.Initial
                    is AudioState.Playing -> isPlaying = state.isPlaying
                    is AudioState.Progress -> {
                        calculateProgressValue(state.progress)
                    }

                    is AudioState.Ready -> {
                        duration = state.duration
                        _uiState.value = UIState.Ready
                    }
                }
            }
        }
    }


    fun loadAudioFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                audioList = audioRepository.getAudioData()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            withContext(Dispatchers.Main) {
                setMediaItems()
            }
        }
    }


    private fun setMediaItems() {
        audioList.map { audio ->
            MediaItem.Builder()
                .setUri(audio.uri.toUri())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(audio.title)
                        .setArtist(audio.artist)
                        .setDisplayTitle(audio.displayName)
//                        .setAlbumTitle(audio.title)
//                        .setAlbumArtist(audio.artist)
//                        .setSubtitle(audio.displayName)
                        .build()
                )
                .build()
        }.also {
            audioServiceHandler.setMediaItemList(it)
        }
    }


    private fun calculateProgressValue(currentProgress: Long) {
        progress = if (currentProgress > 0)
            ((currentProgress.toFloat() / duration.toFloat()) * 100f)
        else 0f
        progressString = formatDuration(currentProgress)
    }

//    @SuppressLint("DefaultLocale")
//    fun formatDuration(duration: Long): String {
//        val minutes = TimeUnit.MILLISECONDS.toMinutes(duration)
//        val seconds = (TimeUnit.MILLISECONDS.toSeconds(duration)) % 60
//        return String.format("%02d:%02d", minutes, seconds)
//    }


    fun formatDuration(duration: Long): String {
        val minutes = TimeUnit.MINUTES.convert(duration, TimeUnit.MILLISECONDS)
        val seconds = (TimeUnit.SECONDS.convert(
            duration,
            TimeUnit.MILLISECONDS
        ) - minutes * TimeUnit.SECONDS.convert(
            1,
            TimeUnit.MINUTES
        ))
        return String.format("%02d:%02d", minutes, seconds)
    }

    fun onUIEvents(uiEvents: UIEvents) = viewModelScope.launch {
        when (uiEvents) {
            UIEvents.Backward -> audioServiceHandler.onPlayerEvents(PlayerEvent.Backward)
            UIEvents.Forward -> audioServiceHandler.onPlayerEvents(PlayerEvent.Forward)
            UIEvents.PlayPause -> {
                audioServiceHandler.onPlayerEvents(PlayerEvent.PlayPause)
            }

            is UIEvents.SeekTo -> {
                audioServiceHandler.onPlayerEvents(
                    PlayerEvent.SeekTo,
                    seekPosition = ((uiEvents.position * duration) / 100f).toLong()
                )
            }

            UIEvents.SeekToNext -> audioServiceHandler.onPlayerEvents(PlayerEvent.SeekToNext)
            UIEvents.SeekToPrevious -> audioServiceHandler.onPlayerEvents(PlayerEvent.SeekToPrevious)
            is UIEvents.SelectedAudioChange -> {
                audioServiceHandler.onPlayerEvents(
                    PlayerEvent.SelectedAudioChange,
                    selectedAudioIndex = uiEvents.index
                )
            }

            is UIEvents.UpdateProgress -> {
                audioServiceHandler.onPlayerEvents(
                    PlayerEvent.UpdateProgress(uiEvents.newProgress)
                )
                progress = uiEvents.newProgress
            }
        }
    }

    override fun onCleared() {
        viewModelScope.launch {
            audioServiceHandler.onPlayerEvents(PlayerEvent.Stop)
        }
        super.onCleared()
    }

}

sealed class UIEvents {
    object PlayPause : UIEvents()
    object SeekToNext : UIEvents()
    object SeekToPrevious : UIEvents()
    object Forward : UIEvents()
    object Backward : UIEvents()
    data class SelectedAudioChange(val index: Int) : UIEvents()
    data class SeekTo(val position: Float) : UIEvents()
    data class UpdateProgress(val newProgress: Float) : UIEvents()
}


sealed class UIState {
    object Initial : UIState()
    object Ready : UIState()
}