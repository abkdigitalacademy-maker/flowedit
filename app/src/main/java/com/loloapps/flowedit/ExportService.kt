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
    data class Running(val progress: Float, val text: String, val waiting: Int = 0) : ExportState()
    data class Done(val uri: Uri, val count: Int = 1) : ExportState()
    data class Failed(val message: String) : ExportState()
}

/** The meeting point between the screen and the background export. */
object ExportBus {
    val state = MutableStateFlow<ExportState>(ExportState.Idle)
    /** Videos waiting to be made. Each entry is one video job (one or more parts). */
    val queue = java.util.concurrent.ConcurrentLinkedQueue<List<RenderRequest>>()
    /** True while the background export is working through the queue. Guarded by synchronized(ExportBus). */
    var active: Boolean = false
    @Volatile var cancel: Boolean = false
}

class ExportService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (ExportBus.queue.isEmpty()) {
            synchronized(ExportBus) { ExportBus.active = false }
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
            var lastUri: Uri? = null
            var total = 0
            try {
                var jobNo = 0
                while (true) {
                    val reqs = synchronized(ExportBus) {
                        val next = ExportBus.queue.poll()
                        if (next == null) {
                            ExportBus.active = false
                            val u = lastUri
                            ExportBus.state.value = if (u != null) ExportState.Done(u, total) else ExportState.Idle
                        }
                        next
                    } ?: break
                    jobNo++
                    for ((k, req) in reqs.withIndex()) {
                        val waiting = ExportBus.queue.size
                        val prefix = (if (jobNo > 1 || waiting > 0) "Video $jobNo: " else "") + (if (reqs.size > 1) "Part ${k + 1} of ${reqs.size}: " else "")
                        lastUri = VideoExport.run(app, req, { p, text ->
                            val all = (k + p) / reqs.size
                            ExportBus.state.value = ExportState.Running(all, prefix + text, ExportBus.queue.size)
                            val percent = (all * 100).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                manager.notify(NOTE_ID, note("$prefix$text  $percent%", percent))
                            }
                        }, { ExportBus.cancel }, if (reqs.size > 1) "_part" + (k + 1) else "")
                        total++
                    }
                    lastPercent = -1
                }
            } catch (e: ExportCancelled) {
                synchronized(ExportBus) { ExportBus.queue.clear(); ExportBus.active = false; ExportBus.state.value = ExportState.Idle }
            } catch (e: Throwable) {
                synchronized(ExportBus) { ExportBus.queue.clear(); ExportBus.active = false; ExportBus.state.value = ExportState.Failed(e.message ?: e.javaClass.simpleName) }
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
