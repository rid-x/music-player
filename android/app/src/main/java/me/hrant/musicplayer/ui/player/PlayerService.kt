package me.hrant.musicplayer.ui.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Binder
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import me.hrant.musicplayer.R
import java.io.File
import javax.inject.Inject

internal const val PARAM_AUDIO_PATH = "param_audio_path"

private const val CHANNEL_ID = "music_player_channel"
private const val NOTIFICATION_ID = 1

@AndroidEntryPoint
internal class PlayerService : Service() {

    @Inject
    lateinit var exoPlayer: ExoPlayer

    private val binder = PlayerBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var progressJob: Job? = null
    private var currentAudioPath: String? = null
    private var isForegroundStarted = false

    private val _playerState = MutableStateFlow(PlayerState())
    val playerState = _playerState.asStateFlow()

    inner class PlayerBinder : Binder() {
        fun getService(): PlayerService = this@PlayerService
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playerState.update { current ->
                current.copy(isPlaying = isPlaying)
            }

            if (isPlaying) {
                startProgressUpdates()
            } else {
                stopProgressUpdates()
            }
        }

        override fun onPlaybackStateChanged(state: Int) {
            _playerState.update { current ->
                current.copy(
                    isEnded = state == Player.STATE_ENDED
                )
            }

            if (state == Player.STATE_ENDED) {
                stopProgressUpdates()
                updateProgressSnapshot()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            stopProgressUpdates()
            _playerState.update { current ->
                current.copy(errorMessage = error.message)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        exoPlayer.addListener(playerListener)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForegroundIfNeeded()

        val audioPath = intent?.getStringExtra(PARAM_AUDIO_PATH)
        if (!audioPath.isNullOrBlank()) {
            loadAndPlay(audioPath)
            return START_STICKY
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        stopProgressUpdates()
        exoPlayer.removeListener(playerListener)
        exoPlayer.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    fun loadAndPlay(audioPath: String) {
        if (audioPath != currentAudioPath) {
            currentAudioPath = audioPath

            val mediaItem = MediaItem.fromUri(Uri.fromFile(File(audioPath)))
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()

            _playerState.update { current ->
                current.copy(
                    currentAudioPath = audioPath,
                    currentPosition = 0L,
                    duration = 0L,
                    isEnded = false,
                    errorMessage = null
                )
            }
        }

        startAsForegroundIfNeeded()
        exoPlayer.play()
        updateProgressSnapshot()
    }

    fun play() {
        startAsForegroundIfNeeded()
        exoPlayer.play()
    }

    fun pause() {
        exoPlayer.pause()
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            startAsForegroundIfNeeded()
            exoPlayer.play()
        }
    }

    fun restart() {
        exoPlayer.seekTo(0L)
        startAsForegroundIfNeeded()
        exoPlayer.play()
        updateProgressSnapshot()
    }

    fun seekTo(position: Long) {
        exoPlayer.seekTo(position.coerceAtLeast(0L))
        updateProgressSnapshot()
    }

    fun load(audioPath: String) {
        if (audioPath == currentAudioPath) return

        currentAudioPath = audioPath
        val mediaItem = MediaItem.fromUri(Uri.fromFile(File(audioPath)))
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()

        _playerState.update { current ->
            current.copy(
                currentAudioPath = audioPath,
                currentPosition = 0L,
                duration = 0L,
                isEnded = false,
                errorMessage = null,
                isPlaying = false
            )
        }

        updateProgressSnapshot()
    }

    private fun startProgressUpdates() {
        if (progressJob != null) return

        progressJob = serviceScope.launch {
            while (currentCoroutineContext().isActive) {
                updateProgressSnapshot()
                delay(500)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun updateProgressSnapshot() {
        val duration = exoPlayer.duration.takeIf { it > 0 } ?: 0L

        _playerState.update { current ->
            current.copy(
                currentPosition = exoPlayer.currentPosition,
                duration = duration
            )
        }
    }

    private fun startAsForegroundIfNeeded() {
        if (isForegroundStarted) return

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Music player")
            .setContentText("Playing audio")
            .setOngoing(true)
            .build()

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )
        isForegroundStarted = true
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Music playback",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}

internal data class PlayerState(
    val isPlaying: Boolean = false,
    val currentPosition: Long = 0L,
    val duration: Long = 0L,
    val currentAudioPath: String? = null,
    val isEnded: Boolean = false,
    val errorMessage: String? = null,
)
