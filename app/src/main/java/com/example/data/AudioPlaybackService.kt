package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.content.res.ResourcesCompat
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
 * rich lock-screen and notification shade controls (Previous Ayah, Play/Pause, Next Ayah, Stop,
 * live scrubbable progress bar, and dynamically rendered emerald-and-gold Surah calligraphy artwork)
 * backed by Android's framework [MediaSession] for Listen and Shadow-Recite modes.
 */
class AudioPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null
    private var collectorJob: Job? = null
    private var cachedArtSurah: Int = -1
    private var cachedArtBitmap: Bitmap? = null
    private var arabicTypeface: Typeface? = null
    private var latinTypeface: Typeface? = null
    private var latestStartId: Int = 0

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        arabicTypeface = runCatching { ResourcesCompat.getFont(this, R.font.amiri_quran) }.getOrNull()
        latinTypeface = runCatching { ResourcesCompat.getFont(this, R.font.plus_jakarta_sans) }.getOrNull()
        mediaSession = MediaSession(this, "IkhfaQuranAudioSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    val player = AudioServiceBridge.audioPlayer ?: return
                    val playback = player.state.value
                    if (!playback.isPlaying && !playback.isLoading && !playback.isInShadowPause) {
                        player.togglePlayPause()
                    }
                }

                override fun onPause() {
                    val player = AudioServiceBridge.audioPlayer ?: return
                    val playback = player.state.value
                    if (playback.isPlaying || playback.isLoading || playback.isInShadowPause) {
                        player.pausePlayback()
                    }
                }

                override fun onSkipToNext() {
                    AudioServiceBridge.audioPlayer?.nextAyah()
                }

                override fun onSkipToPrevious() {
                    AudioServiceBridge.audioPlayer?.previousAyah()
                }

                override fun onSeekTo(pos: Long) {
                    AudioServiceBridge.audioPlayer?.seekTo(pos)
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
        latestStartId = startId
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
        "${state.surah}:${state.currentAyah}:${state.isPlaying}:${state.isLoading}:${state.isInShadowPause}:" +
            "${state.reciter.id}:${state.rangeStartAyah}:${state.rangeEndAyah}:${state.playbackSpeed}:" +
            "${state.surahQueueIndex}:${state.surahQueue.size}:${state.loopMode.name}:" +
            "${state.durationMs}:${state.positionMs}:${state.positionUpdatedAtMs}"

    private fun getOrCreateSurahArtwork(surahNum: Int, surahName: String): Bitmap {
        if (cachedArtSurah == surahNum && cachedArtBitmap?.isRecycled == false) {
            return cachedArtBitmap!!
        }
        val size = 512
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep emerald-teal radial Mushaf medallion backdrop so Android extracts a lush palette
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.5f,
                size * 0.42f,
                size * 0.72f,
                intArrayOf(
                    Color.parseColor("#11594B"),
                    Color.parseColor("#0A3B32"),
                    Color.parseColor("#051E19")
                ),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Subtle warm-gold double geometric frame
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(110, 214, 178, 94)
        }
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = Color.argb(72, 214, 178, 94)
        }
        canvas.drawRoundRect(RectF(28f, 28f, size - 28f, size - 28f), 28f, 28f, outerBorderPaint)
        canvas.drawRoundRect(RectF(42f, 42f, size - 42f, size - 42f), 20f, 20f, innerBorderPaint)

        // Delicate corner diamond accents
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(140, 214, 178, 94)
        }
        val corners = listOf(42f to 42f, (size - 42f) to 42f, 42f to (size - 42f), (size - 42f) to (size - 42f))
        corners.forEach { (cx, cy) ->
            val diamond = Path().apply {
                moveTo(cx, cy - 7f)
                lineTo(cx + 7f, cy)
                lineTo(cx, cy + 7f)
                lineTo(cx - 7f, cy)
                close()
            }
            canvas.drawPath(diamond, accentPaint)
        }

        // Top Surah number label in soft antique gold
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3C27A")
            textAlign = Paint.Align.CENTER
            textSize = 26f
            letterSpacing = 0.14f
            typeface = latinTypeface ?: Typeface.SANS_SERIF
        }
        canvas.drawText("SURAH ${surahNum.toString().padStart(2, '0')}", size * 0.5f, 124f, badgePaint)

        // Center Arabic Surah calligraphy in warm luminous ivory
        val arabicName = AudioServiceBridge.surahArabicNameProvider?.invoke(surahNum)
            ?.takeIf { it.isNotBlank() }
            ?: "سورة"
        val arabicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FAF4E4")
            textAlign = Paint.Align.CENTER
            textSize = if (arabicName.length <= 7) 104f else 84f
            typeface = arabicTypeface ?: Typeface.SERIF
        }
        val arabicMetrics = arabicPaint.fontMetrics
        val arabicBaseline = size * 0.52f - (arabicMetrics.ascent + arabicMetrics.descent) * 0.5f
        canvas.drawText(arabicName, size * 0.5f, arabicBaseline, arabicPaint)

        // Bottom transliteration label
        val latinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 224, 240, 234)
            textAlign = Paint.Align.CENTER
            textSize = 30f
            typeface = latinTypeface ?: Typeface.SANS_SERIF
        }
        val cleanName = if (surahName.length > 22) "${surahName.take(20)}…" else surahName
        canvas.drawText(cleanName, size * 0.5f, size - 102f, latinPaint)

        cachedArtBitmap?.recycle()
        cachedArtSurah = surahNum
        cachedArtBitmap = bitmap
        return bitmap
    }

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
        val albumLabel = if (state.isMultiSurahQueue) {
            "${getString(R.string.app_name)} · ${state.surahQueueIndex + 1}/${state.surahQueue.size} · ${state.rangeStartAyah}–${state.rangeEndAyah}"
        } else {
            "${getString(R.string.app_name)} · ${state.rangeStartAyah}–${state.rangeEndAyah}"
        }
        val artwork = getOrCreateSurahArtwork(surahNum, surahName)

        val effectiveDuration = when {
            state.isInShadowPause && state.shadowPauseTotalMs > 0L -> state.shadowPauseTotalMs
            state.durationMs > 0L -> state.durationMs
            else -> 0L
        }

        val metadataBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, albumLabel)
            .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artwork)
        if (effectiveDuration > 0L) {
            metadataBuilder.putLong(MediaMetadata.METADATA_KEY_DURATION, effectiveDuration)
        }
        session.setMetadata(metadataBuilder.build())

        val playbackStateInt = when {
            state.isLoading -> PlaybackState.STATE_BUFFERING
            state.isPlaying || state.isInShadowPause -> PlaybackState.STATE_PLAYING
            else -> PlaybackState.STATE_PAUSED
        }

        val effectivePosition = when {
            state.isInShadowPause && state.shadowPauseTotalMs > 0L ->
                (state.shadowPauseTotalMs - state.shadowPauseRemainingMs).coerceAtLeast(0L)
            effectiveDuration > 0L -> state.positionMs.coerceIn(0L, effectiveDuration)
            else -> PlaybackState.PLAYBACK_POSITION_UNKNOWN
        }
        val effectiveSpeed = when {
            state.isPlaying -> state.playbackSpeed
            state.isInShadowPause -> 1.0f
            else -> 0f
        }
        val updateTime = if (state.positionUpdatedAtMs > 0L) {
            state.positionUpdatedAtMs
        } else {
            SystemClock.elapsedRealtime()
        }

        var actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_STOP
        if (effectiveDuration > 0L && !state.isInShadowPause) {
            actions = actions or PlaybackState.ACTION_SEEK_TO
        }

        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(playbackStateInt, effectivePosition, effectiveSpeed, updateTime)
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
            state.reciter.displayName
        }
        val artwork = getOrCreateSurahArtwork(surahNum, surahName)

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
            .setSmallIcon(R.drawable.ic_notification_ikhfa)
            .setLargeIcon(artwork)
            .setColor(Color.parseColor("#0D4D40"))
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText(
                if (state.isMultiSurahQueue) {
                    "${state.surahQueueIndex + 1}/${state.surahQueue.size} · ${state.rangeStartAyah}–${state.rangeEndAyah}"
                } else {
                    "${state.rangeStartAyah}–${state.rangeEndAyah}"
                }
            )
            .setContentIntent(openAppIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(state.isPlaying || state.isInShadowPause)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_media_previous),
                    getString(R.string.cd_prev_ayah),
                    prevIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, playPauseIcon),
                    playPauseLabel,
                    playPauseIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_media_next),
                    getString(R.string.cd_next_ayah),
                    nextIntent
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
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
        // Ignored by the system while a newer start is still queued.
        stopSelf(latestStartId)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        collectorJob?.cancel()
        serviceScope.cancel()
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        cachedArtBitmap?.recycle()
        cachedArtBitmap = null
        cachedArtSurah = -1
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
