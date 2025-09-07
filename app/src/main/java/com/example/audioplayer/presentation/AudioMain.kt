package com.example.audioplayer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.audioplayer.data.model.AudioFile

@Composable
fun AudioMain(
    hasAudioPermission: Boolean = false,
    audioFiles: List<AudioFile>,
    currentAudioFile: AudioFile?,
    progress: Float,
    onProgress: (Float) -> Unit,
    onStart: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onFastForward: () -> Unit,
    onFastRewind: () -> Unit,
    onItemClick: (Int) -> Unit,
    isAudioPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        if (!hasAudioPermission) {
            Text(
                text = "No Audio Permission"
            )
        } else {
            PlayerItem(
                audioFile = currentAudioFile,
                progress = progress,
                onProgress = onProgress,
                isAudioPlaying = isAudioPlaying,
                onStart = onStart,
                onNext = onNext,
                onPrevious = onPrevious,
                onFastForward = onFastForward,
                onFastRewind = onFastRewind,
            )

            LazyColumn {
                itemsIndexed(audioFiles) { index, audio ->
                    AudioItem(
                        audioFile = audio,
                        onClick = {
                            onItemClick(index)
                        }
                    )
                }
            }
        }
    }
}
