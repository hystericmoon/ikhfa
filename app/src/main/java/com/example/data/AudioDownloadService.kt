package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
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
 * Foreground service (foregroundServiceType="dataSync") that keeps Whole-Quran, Juz,
 * and Surah offline audio batch downloads alive when the screen is off or the user
 * switches apps, displaying live progress with Pause/Resume and Cancel controls.
 */
class AudioDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = AudioServiceBridge.downloadManager
        when (intent?.action) {
            ACTION_PAUSE -> {
                manager?.pause()
                return START_NOT_STICKY
            }
            ACTION_RESUME -> {
                manager?.resume()
                return START_NOT_STICKY
            }
            ACTION_CANCEL -> {
                manager?.cancel()
                stopSelfSafe()
                return START_NOT_STICKY
            }
        }

        val initialState = manager?.state?.value ?: BatchAudioDownloadState()
        val notification = buildNotification(initialState)
        startForegroundCompat(notification)

        if (manager == null) {
            stopSelfSafe()
            return START_NOT_STICKY
        }

        collectorJob?.cancel()
        collectorJob = serviceScope.launch {
            manager.state.collectLatest { dlState ->
                if (!dlState.isRunning) {
                    stopSelfSafe()
                } else {
                    val nm = getSystemService(NotificationManager::class.java)
                    nm?.notify(NOTIFICATION_ID, buildNotification(dlState))
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(state: BatchAudioDownloadState): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleAction = if (state.isPaused) ACTION_RESUME else ACTION_PAUSE
        val toggleLabel = if (state.isPaused) {
            getString(R.string.audio_mgr_resume)
        } else {
            getString(R.string.audio_mgr_pause)
        }
        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AudioDownloadService::class.java).apply { action = toggleAction },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, AudioDownloadService::class.java).apply { action = ACTION_CANCEL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val reciterName = state.reciter?.displayName ?: getString(R.string.app_name)
        val statusText = when {
            state.isWaitingForWifi -> getString(R.string.audio_mgr_waiting_wifi)
            state.isPaused -> getString(R.string.audio_mgr_paused_progress, state.completedAyat, state.totalAyat)
            else -> getString(R.string.audio_mgr_downloading_progress, state.completedAyat, state.totalAyat)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("${state.scopeLabel.ifBlank { getString(R.string.audio_mgr_title) }} · $reciterName")
            .setContentText(statusText)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(state.totalAyat.coerceAtLeast(1), state.completedAyat.coerceAtLeast(0), state.totalAyat <= 0)
            .addAction(0, toggleLabel, toggleIntent)
            .addAction(0, getString(R.string.audio_mgr_cancel), cancelIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.audio_download_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.audio_download_channel_desc)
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
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "ikhfa_audio_downloads"
        const val NOTIFICATION_ID = 4102
        const val ACTION_START = "com.example.action.AUDIO_DOWNLOAD_START"
        const val ACTION_PAUSE = "com.example.action.AUDIO_DOWNLOAD_PAUSE"
        const val ACTION_RESUME = "com.example.action.AUDIO_DOWNLOAD_RESUME"
        const val ACTION_CANCEL = "com.example.action.AUDIO_DOWNLOAD_CANCEL"
    }
}
