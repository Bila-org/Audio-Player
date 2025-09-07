package com.example.audioplayer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.audioplayer.player.service.PlaybackService
import com.example.audioplayer.presentation.AudioMain
import com.example.audioplayer.presentation.AudioViewModel
import com.example.audioplayer.presentation.UIEvents
import com.example.audioplayer.ui.theme.AudioPlayerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: AudioViewModel by viewModels()
    private var isServiceRunning = false

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.loadAudioFiles()
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AudioPlayerTheme(dynamicColor = false) {

                val context = LocalContext.current
                var hasAudioPermission by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    val permission =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Manifest.permission.READ_MEDIA_AUDIO
                        } else {
                            Manifest.permission.READ_EXTERNAL_STORAGE
                        }
                    hasAudioPermission =
                        ContextCompat.checkSelfPermission(
                            context,
                            permission
                        ) == PackageManager.PERMISSION_GRANTED
                    if (!hasAudioPermission) {
                        audioPermissionLauncher.launch(permission)
                    } else {
                        viewModel.loadAudioFiles()
                    }
                }

//                val viewModel: AudioViewModel = viewModel()
                AudioMain(
                    hasAudioPermission = hasAudioPermission,
                    audioFiles = viewModel.audioList,
                    onItemClick = {
                        viewModel.onUIEvents(UIEvents.SelectedAudioChange(it))
                        startService()
                    },
                    currentAudioFile = viewModel.currentSelectedAudio,
                    progress = viewModel.progress,
                    onProgress = {
                        viewModel.onUIEvents(UIEvents.SeekTo(it))
                    },
                    onStart = {
                        viewModel.onUIEvents(UIEvents.PlayPause)
                        startService()
                    },
                    onNext = {
                        viewModel.onUIEvents(UIEvents.SeekToNext)
                    },
                    onPrevious = {
                        viewModel.onUIEvents(UIEvents.SeekToPrevious)
                    },
                    onFastForward = {
                        viewModel.onUIEvents(UIEvents.Forward)
                    },
                    onFastRewind = {
                        viewModel.onUIEvents(UIEvents.Backward)
                    },
                    isAudioPlaying = viewModel.isPlaying,
                )
            }
        }
    }


    private fun startService() {
        if (!isServiceRunning) {
            val intent = Intent(this, PlaybackService::class.java)
            startForegroundService(intent)
            isServiceRunning = true
        }
    }
}

