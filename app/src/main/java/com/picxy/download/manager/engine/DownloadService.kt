package com.picxy.download.manager.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.picxy.download.manager.AppForeground
import com.picxy.download.manager.MainActivity
import com.picxy.download.manager.PdmApp
import com.picxy.download.manager.R
import com.picxy.download.manager.data.DStatus
import com.picxy.download.manager.data.DownloadItem
import com.picxy.download.manager.util.Fmt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Keeps the process alive while downloads run and mirrors progress into the shade.
 *
 * Strict rule: a service started with startForegroundService() must call
 * startForeground() within a few seconds or the process is killed with
 * ForegroundServiceDidNotStartInTimeException. If promoting fails for any reason we
 * stop ourselves immediately instead of leaving the system waiting.
 */
class DownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observer: Job? = null
    private val announced = HashSet<String>()

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!startForegroundCompat(build(emptyList()))) {
            stopSelfSafely()
            return START_NOT_STICKY
        }
        running = true

        when (intent?.action) {
            ACTION_PAUSE -> intent.getStringExtra(EXTRA_ID)?.let { PdmApp.instance.engine.pause(it) }
            ACTION_RESUME -> intent.getStringExtra(EXTRA_ID)?.let { PdmApp.instance.engine.start(it) }
            ACTION_CANCEL -> intent.getStringExtra(EXTRA_ID)?.let { PdmApp.instance.engine.remove(it) }
            ACTION_PAUSE_ALL -> PdmApp.instance.engine.pauseAll()
            ACTION_RESUME_ALL -> PdmApp.instance.engine.resumeAll()
        }

        if (observer == null) {
            observer = scope.launch {
                PdmApp.instance.store.items.collectLatest { list ->
                    announceFinished(list)
                    val runningItems = list.filter { it.status.isRunning }
                    if (runningItems.isEmpty() && PdmApp.instance.settings.value.autoStopService) {
                        stopSelfSafely()
                        return@collectLatest
                    }
                    update(build(runningItems))
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        running = false
        scope.cancel()
        super.onDestroy()
    }

    private fun announceFinished(items: List<DownloadItem>) {
        val settings = PdmApp.instance.settings.value
        items.filter { it.status == DStatus.COMPLETED && it.id !in announced }.forEach { item ->
            announced.add(item.id)
            if (item.finishedAt > 0 && System.currentTimeMillis() - item.finishedAt > 60_000L) return@forEach
            val intent = Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val notification = NotificationCompat.Builder(this, CHANNEL_DONE)
                .setSmallIcon(R.drawable.ic_stat_pdm)
                .setContentTitle("Download complete")
                .setContentText(item.name)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setPriority(if (settings.notifySound) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_LOW)
                .setSilent(!settings.notifySound)
                .setContentIntent(PendingIntent.getActivity(this, item.id.hashCode(), intent, flags()))
                .build()
            runCatching {
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.notify(item.id.hashCode(), notification)
            }
            if (settings.vibrate) vibrate()
        }
    }

    private fun vibrate() {
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    val manager = getSystemService(VibratorManager::class.java)
                    manager?.defaultVibrator?.vibrate(
                        VibrationEffect.createOneShot(140, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    @Suppress("DEPRECATION")
                    val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    vibrator.vibrate(VibrationEffect.createOneShot(140, VibrationEffect.DEFAULT_AMPLITUDE))
                }
                else -> Unit
            }
        }
    }

    private fun update(notification: Notification) {
        runCatching {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun startForegroundCompat(notification: Notification): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        true
    }.getOrDefault(false)

    private fun stopSelfSafely() {
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        running = false
        observer = null
        stopSelf()
    }

    private fun build(runningItems: List<DownloadItem>): Notification {
        val done = runningItems.sumOf { it.done }
        val total = runningItems.sumOf { if (it.total > 0L) it.total else 0L }
        val speed = runningItems.sumOf { it.speed }
        val first = runningItems.firstOrNull()

        val title = when {
            runningItems.isEmpty() -> "PDM"
            runningItems.size == 1 -> first?.name ?: "Downloading"
            else -> "${runningItems.size} downloads running"
        }

        val text = when {
            runningItems.isEmpty() -> "Idle — waiting in the background"
            runningItems.size == 1 -> buildString {
                append(Fmt.bytes(done))
                if (total > 0L) append(" of ").append(Fmt.bytes(total))
                if (speed > 0L) append("  ·  ").append(Fmt.speed(speed))
            }
            else -> "${Fmt.bytes(done)} of ${Fmt.bytes(total)}  ·  ${Fmt.speed(speed)}"
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_pdm)
            .setContentTitle(title)
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(contentIntent())

        if (total > 0L) {
            builder.setProgress(1000, ((done * 1000L) / total).toInt().coerceIn(0, 1000), false)
        } else if (runningItems.isNotEmpty()) {
            builder.setProgress(0, 0, true)
        }

        if (first != null) {
            val (label, action) = if (first.status == DStatus.DOWNLOADING || first.status == DStatus.CONNECTING) {
                "Pause" to ACTION_PAUSE
            } else {
                "Resume" to ACTION_RESUME
            }
            builder.addAction(0, label, command(action, first.id))
            builder.addAction(0, "Cancel", command(ACTION_CANCEL, first.id))
        } else {
            builder.addAction(0, "Resume all", command(ACTION_RESUME_ALL, ""))
        }

        return builder.build()
    }

    private fun contentIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(this, 0, intent, flags())
    }

    private fun command(action: String, id: String): PendingIntent {
        val intent = Intent(this, DownloadService::class.java).setAction(action).putExtra(EXTRA_ID, id)
        return PendingIntent.getService(this, action.hashCode() + id.hashCode(), intent, flags())
    }

    private fun flags(): Int = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.channel_desc)
                    setShowBadge(false)
                    enableLights(false)
                    enableVibration(false)
                }
            )
        }
        if (manager.getNotificationChannel(CHANNEL_DONE) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_DONE,
                    getString(R.string.channel_done),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = getString(R.string.channel_done_desc)
                    setShowBadge(true)
                }
            )
        }
    }

    companion object {
        private const val CHANNEL_ID = "pdm.downloads"
        private const val CHANNEL_DONE = "pdm.completed"
        private const val NOTIFICATION_ID = 0x9042
        private const val EXTRA_ID = "id"
        private const val ACTION_PAUSE = "com.picxy.pdm.PAUSE"
        private const val ACTION_RESUME = "com.picxy.pdm.RESUME"
        private const val ACTION_CANCEL = "com.picxy.pdm.CANCEL"
        private const val ACTION_PAUSE_ALL = "com.picxy.pdm.PAUSE_ALL"
        private const val ACTION_RESUME_ALL = "com.picxy.pdm.RESUME_ALL"

        @Volatile
        var running: Boolean = false
            private set

        /**
         * Asks the service to re-evaluate its state.
         *
         * - already running  -> plain startService (no foreground promotion involved)
         * - app in background-> do nothing; the system would kill us for not promoting in time
         * - app visible      -> startForegroundService, safe because we can promote immediately
         */
        fun nudge(context: Context) {
            val intent = Intent(context, DownloadService::class.java)
            if (running) {
                runCatching { context.startService(intent) }
                return
            }
            if (!AppForeground.visible) return
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }
    }
}
