package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Media playback foreground service (foregroundServiceType="mediaPlayback") providing
 * lock-screen and notification shade controls (Previous Ayah, Play/Pause, Next Ayah, Stop)
 * backed by Android's framework [MediaSession] for Listen and Shadow-Recite modes.
 */
class AudioPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null
    private var collectorJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        mediaSession = MediaSession(this, "IkhfaQuranAudioSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    val player = AudioServiceBridge.audioPlayer ?: return
                    if (!player.state.value.isPlaying) {
                        player.togglePlayPause()
                    }
                }

                override fun onPause() {
                    val player = AudioServiceBridge.audioPlayer ?: return
                    if (player.state.value.isPlaying) {
                        player.togglePlayPause()
                    }
                }

                override fun onSkipToNext() {
                    AudioServiceBridge.audioPlayer?.nextAyah()
                }

                override fun onSkipToPrevious() {
                    AudioServiceBridge.audioPlayer?.previousAyah()
                }

                override fun onStop() {
                    AudioServiceBridge.audioPlayer?.stop()
                    stopSelfSafe()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = AudioServiceBridge.audioPlayer
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> {
                player?.togglePlayPause()
                return START_NOT_STICKY
            }
            ACTION_PREV -> {
                player?.previousAyah()
                return START_NOT_STICKY
            }
            ACTION_NEXT -> {
                player?.nextAyah()
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                player?.stop()
                stopSelfSafe()
                return START_NOT_STICKY
            }
        }

        val initialState = player?.state?.value ?: AudioPlaybackState()
        val started = startForegroundCompat(buildMediaNotification(initialState))

        if (!started || player == null || initialState.surah == null) {
            stopSelfSafe()
            return START_NOT_STICKY
        }

        updateMediaSession(initialState)
        var lastKey = notificationKey(initialState)

        collectorJob?.cancel()
        collectorJob = serviceScope.launch {
            player.state.collectLatest { playback ->
                if (playback.surah == null) {
                    stopSelfSafe()
                } else {
                    val key = notificationKey(playback)
                    if (key != lastKey) {
                        lastKey = key
                        updateMediaSession(playback)
                        val nm = getSystemService(NotificationManager::class.java)
                        runCatching {
                            nm?.notify(NOTIFICATION_ID, buildMediaNotification(playback))
                        }
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun notificationKey(state: AudioPlaybackState): String =
        "${state.surah}:${state.currentAyah}:${state.isPlaying}:${state.isLoading}:${state.isInShadowPause}:${state.reciter.id}:${state.rangeStartAyah}:${state.rangeEndAyah}:${state.playbackSpeed}"

    private fun updateMediaSession(state: AudioPlaybackState) {
        val session = mediaSession ?: return
        val surahNum = state.surah ?: return
        val ayahNum = state.currentAyah ?: 1
        val surahName = AudioServiceBridge.surahNameProvider?.invoke(surahNum) ?: "Surah $surahNum"
        val title = getString(R.string.audio_now_playing, surahName, ayahNum)
        val subtitle = if (state.isInShadowPause) {
            "${state.reciter.displayName} · ${getString(R.string.audio_notif_shadow_pause)}"
        } else {
            state.reciter.displayName
        }

        session.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, getString(R.string.app_name))
                .build()
        )

        val playbackStateInt = when {
            state.isLoading -> PlaybackState.STATE_BUFFERING
            state.isPlaying || state.isInShadowPause -> PlaybackState.STATE_PLAYING
            else -> PlaybackState.STATE_PAUSED
        }

        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_STOP

        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(playbackStateInt, PlaybackState.PLAYBACK_POSITION_UNKNOWN, state.playbackSpeed)
                .build()
        )
    }

    private fun buildMediaNotification(state: AudioPlaybackState): Notification {
        val surahNum = state.surah ?: 1
        val ayahNum = state.currentAyah ?: 1
        val surahName = AudioServiceBridge.surahNameProvider?.invoke(surahNum) ?: "Surah $surahNum"
        val title = getString(R.string.audio_now_playing, surahName, ayahNum)
        val subtitle = if (state.isInShadowPause) {
            "${state.reciter.displayName} · ${getString(R.string.audio_notif_shadow_pause)}"
        } else {
            "${state.reciter.displayName} · ${state.rangeStartAyah}–${state.rangeEndAyah}"
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevIntent = serviceActionIntent(ACTION_PREV, 10)
        val playPauseIntent = serviceActionIntent(ACTION_PLAY_PAUSE, 11)
        val nextIntent = serviceActionIntent(ACTION_NEXT, 12)
        val stopIntent = serviceActionIntent(ACTION_STOP, 13)

        val playPauseIcon = if (state.isPlaying || state.isInShadowPause) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val playPauseLabel = if (state.isPlaying || state.isInShadowPause) {
            getString(R.string.cd_pause_audio)
        } else {
            getString(R.string.cd_play_audio)
        }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val style = Notification.MediaStyle()
            .setShowActionsInCompactView(0, 1, 2)
        mediaSession?.sessionToken?.let { token ->
            style.setMediaSession(token)
        }

        return builder
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(openAppIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(state.isPlaying || state.isInShadowPause)
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_previous,
                    getString(R.string.cd_prev_ayah),
                    prevIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    playPauseIcon,
                    playPauseLabel,
                    playPauseIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_media_next,
                    getString(R.string.cd_next_ayah),
                    nextIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    getString(R.string.cd_stop_audio),
                    stopIntent
                ).build()
            )
            .setStyle(style)
            .build()
    }

    private fun serviceActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, AudioPlaybackService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun startForegroundCompat(notification: Notification): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        }.onFailure { err ->
            Log.w("AudioPlaybackService", "startForeground failed: ${err.message}")
        }.getOrDefault(false)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.audio_playback_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.audio_playback_channel_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun stopSelfSafe() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        collectorJob?.cancel()
        serviceScope.cancel()
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "ikhfa_audio_playback"
        const val NOTIFICATION_ID = 4103
        const val ACTION_START = "com.example.action.AUDIO_PLAYBACK_START"
        const val ACTION_PLAY_PAUSE = "com.example.action.AUDIO_PLAYBACK_PLAY_PAUSE"
        const val ACTION_PREV = "com.example.action.AUDIO_PLAYBACK_PREV"
        const val ACTION_NEXT = "com.example.action.AUDIO_PLAYBACK_NEXT"
        const val ACTION_STOP = "com.example.action.AUDIO_PLAYBACK_STOP"
    }
}
