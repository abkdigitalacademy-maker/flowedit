package com.loloapps.flowedit

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.loloapps.flowedit.render.ExportCancelled
import com.loloapps.flowedit.render.VideoExport
import kotlinx.coroutines.flow.MutableStateFlow

sealed class ExportState {
    object Idle : ExportState()
    data class Running(val progress: Float, val text: String) : ExportState()
    data class Done(val uri: Uri) : ExportState()
    data class Failed(val message: String) : ExportState()
}

/** The meeting point between the screen and the background export. */
object ExportBus {
    val state = MutableStateFlow<ExportState>(ExportState.Idle)
    @Volatile var request: RenderRequest? = null
    @Volatile var cancel: Boolean = false
}

class ExportService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val req = ExportBus.request
        if (req == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Video export", NotificationManager.IMPORTANCE_LOW))
        startForeground(NOTE_ID, note("Starting…", 0), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        ExportBus.cancel = false
        ExportBus.state.value = ExportState.Running(0f, "Starting")
        val app = applicationContext
        Thread {
            val power = app.getSystemService(Context.POWER_SERVICE) as PowerManager
            val lock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FlowEdit:export")
            lock.acquire(6 * 60 * 60 * 1000L)
            var lastPercent = -1
            try {
                val uri = VideoExport.run(app, req, { p, text ->
                    ExportBus.state.value = ExportState.Running(p, text)
                    val percent = (p * 100).toInt()
                    if (percent != lastPercent) {
                        lastPercent = percent
                        manager.notify(NOTE_ID, note("$text  $percent%", percent))
                    }
                }, { ExportBus.cancel })
                ExportBus.state.value = ExportState.Done(uri)
            } catch (e: ExportCancelled) {
                ExportBus.state.value = ExportState.Idle
            } catch (e: Throwable) {
                ExportBus.state.value = ExportState.Failed(e.message ?: e.javaClass.simpleName)
            } finally {
                try { lock.release() } catch (e: Exception) { }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }.start()
        return START_NOT_STICKY
    }

    private fun note(text: String, percent: Int): Notification =
        NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle("FlowEdit is making your video")
            .setContentText(text)
            .setProgress(100, percent, false)
            .setOngoing(true)
            .build()

    private companion object {
        const val CHANNEL = "export"
        const val NOTE_ID = 7
    }
}
