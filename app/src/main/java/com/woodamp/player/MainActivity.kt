package com.woodamp.player

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.woodamp.player.ui.WoodAmpScreen
import com.woodamp.player.viewmodel.WoodAmpViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: WoodAmpViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIncomingAudioIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            val audioPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenMultipleDocuments()
            ) { uris: List<Uri> ->
                if (uris.isNotEmpty()) {
                    viewModel.importAudioUris(uris, autoPlayFirstImported = true)
                }
            }

            val scanPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { results ->
                val audioPerm = requiredAudioPermission()
                if (results[audioPerm] == true) {
                    viewModel.openDeviceScanPicker()
                }
                if (results[Manifest.permission.RECORD_AUDIO] == true) {
                    viewModel.attachVisualizerIfPermitted()
                }
            }

            val startupPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { results ->
                if (results[Manifest.permission.RECORD_AUDIO] == true) {
                    viewModel.attachVisualizerIfPermitted()
                }
            }

            // Request notification permission on Android 13+ for seamless background playback controls
            LaunchedEffect(Unit) {
                val perms = buildList {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                if (perms.isNotEmpty()) {
                    startupPermissionLauncher.launch(perms.toTypedArray())
                }
            }

            WoodAmpScreen(
                state = state,
                onPlay = viewModel::play,
                onPause = viewModel::pause,
                onStop = viewModel::stop,
                onPrevious = viewModel::previousTrack,
                onNext = viewModel::nextTrack,
                onSeek = viewModel::seekTo,
                onVolumeChange = viewModel::setVolume,
                onSelectMiddleModule = viewModel::selectMiddleModule,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onCycleVisualizer = viewModel::cycleVisualizerMode,
                onSwapMiddleModule = viewModel::toggleMiddleModuleMode,
                onToggleMiddleDeck = viewModel::toggleMiddleDeckExpanded,
                onTogglePlaylistDeck = viewModel::togglePlaylistDeckExpanded,
                onToggleEqEnabled = viewModel::toggleEqEnabled,
                onToggleLoudness = viewModel::toggleLoudness,
                onPreampChange = viewModel::setPreamp,
                onBandChange = viewModel::setBandGain,
                onApplyPreset = viewModel::applyPreset,
                onResetFlat = viewModel::resetEqFlat,
                onSaveCustomPreset = viewModel::saveCustomPreset,
                onScratchStart = viewModel::onJogScratchStart,
                onScratchDelta = viewModel::onJogScratchDelta,
                onScratchEnd = viewModel::onJogScratchEnd,
                onDjPitchChange = viewModel::setDjPitchPercent,
                onDjBrakeChange = viewModel::setDjBrake,
                onDjToggleLoop = viewModel::toggleDjLoop,
                onDjTriggerCue = viewModel::triggerDjCue,
                onDjReset = viewModel::resetDjDeck,
                onSelectTrack = { idx -> viewModel.selectTrack(idx, autoPlay = true) },
                onRemoveTrack = viewModel::removeTrack,
                onPickFiles = {
                    audioPicker.launch(arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/*"))
                },
                onScanDevice = {
                    val audioPerm = requiredAudioPermission()
                    val perms = buildList {
                        if (ContextCompat.checkSelfPermission(this@MainActivity, audioPerm) != PackageManager.PERMISSION_GRANTED) {
                            add(audioPerm)
                        }
                        if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                            add(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                    if (perms.isEmpty()) {
                        viewModel.openDeviceScanPicker()
                        viewModel.attachVisualizerIfPermitted()
                    } else {
                        scanPermissionLauncher.launch(perms.toTypedArray())
                    }
                },
                onConfirmScanSelection = viewModel::addSelectedTracks,
                onDismissScanPicker = viewModel::dismissScanPicker,
                onLoadRadio = { viewModel.loadRadioStreams(autoSelect = false) },
                onLoadDemos = { viewModel.loadDemoTracks(autoSelect = false) },
                onSearchChange = viewModel::setSearchQuery
            )
        }
    }

    private fun requiredAudioPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingAudioIntent(intent)
    }

    private fun handleIncomingAudioIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                viewModel.importAudioUris(listOf(uri), autoPlayFirstImported = true)
            }
        }
    }
}
