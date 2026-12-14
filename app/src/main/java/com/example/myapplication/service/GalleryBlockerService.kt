package com.example.myapplication.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.myapplication.BlockedActivity
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GalleryBlockerService : Service() {

    private var handler: Handler? = null
    private var monitorRunnable: Runnable? = null
    private var notificationManager: NotificationManager? = null
    private var usageStatsManager: UsageStatsManager? = null

    private var blockedPackages: Set<String> = emptySet()
    private var lastCheckedEventTime: Long = 0L
    private var currentForegroundPackage: String? = null
    private var lastBlockTimestamp: Long = 0L

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        blockedPackages = GalleryPackages.resolveBlockedGalleryPackages(this)
        createNotificationChannel()

        handler = Handler(Looper.getMainLooper())
        monitorRunnable = object : Runnable {
            override fun run() {
                if (_isRunning.value) {
                    checkForegroundAppAndBlock()
                    handler?.postDelayed(this, POLL_INTERVAL_MS)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopServiceProperly()
            return START_NOT_STICKY
        }

        if (!_isRunning.value) {
            _isRunning.value = true
            _blockedCount.value = 0
            _lastBlockedPackage.value = null
            blockedPackages = GalleryPackages.resolveBlockedGalleryPackages(this)
            lastCheckedEventTime = System.currentTimeMillis() - 3_000L
            currentForegroundPackage = null

            startForegroundServiceWithNotification()
            monitorRunnable?.let { handler?.post(it) }
            Log.d(TAG, "GalleryBlockerService запущено. Цільові пакети: $blockedPackages")
        }

        return START_STICKY
    }

    private fun startForegroundServiceWithNotification() {
        val notification = buildNotification("Захист активний • Заблоковано: 0")
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )
    }

    private fun checkForegroundAppAndBlock() {
        val usm = usageStatsManager ?: return
        val now = System.currentTimeMillis()
        val queryStart = (lastCheckedEventTime - 1_500L).coerceAtLeast(now - 10_000L)

        try {
            val events = usm.queryEvents(queryStart, now)
            val event = UsageEvents.Event()
            var latestTime = lastCheckedEventTime

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                    if (event.timeStamp >= latestTime) {
                        latestTime = event.timeStamp
                        currentForegroundPackage = event.packageName
                    }
                }
            }
            lastCheckedEventTime = latestTime

            if (currentForegroundPackage == null) {
                val stats = usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    now - 10_000L,
                    now
                )
                val recent = stats?.maxByOrNull { it.lastTimeUsed }
                if (recent != null && now - recent.lastTimeUsed < 10_000L) {
                    currentForegroundPackage = recent.packageName
                }
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Немає дозволу PACKAGE_USAGE_STATS", e)
            return
        }

        val foregroundPkg = currentForegroundPackage ?: return
        _lastDetectedForeground.value = foregroundPkg

        if (foregroundPkg in blockedPackages && foregroundPkg != packageName) {
            if (now - lastBlockTimestamp >= BLOCK_COOLDOWN_MS) {
                lastBlockTimestamp = now
                blockGallery(foregroundPkg)
            }
        }
    }

    private fun blockGallery(galleryPackage: String) {
        val newCount = _blockedCount.value + 1
        _blockedCount.value = newCount
        _lastBlockedPackage.value = galleryPackage
        Log.d(TAG, "Виявлено запуск Галереї ($galleryPackage) — блокуємо! Спроба #$newCount")

        notificationManager?.notify(
            NOTIFICATION_ID,
            buildNotification("Захист активний • Заблоковано: $newCount")
        )

        Toast.makeText(
            applicationContext,
            "Доступ до Галереї заблоковано!",
            Toast.LENGTH_SHORT
        ).show()

        if (Settings.canDrawOverlays(this)) {
            val blockIntent = Intent(this, BlockedActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                putExtra(BlockedActivity.EXTRA_BLOCKED_PACKAGE, galleryPackage)
            }
            startActivity(blockIntent)
        } else {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(homeIntent)
        }
    }

    private fun buildNotification(text: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java)
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, GalleryBlockerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Блокувальник Галереї")
            .setContentText(text)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openPendingIntent)
            .addAction(android.R.drawable.ic_media_pause, "Зупинити", stopPendingIntent)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Блокувальник Галереї",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Сповіщення про роботу сервісу блокування Галереї"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        notificationManager?.createNotificationChannel(channel)
    }

    private fun stopServiceProperly() {
        _isRunning.value = false
        monitorRunnable?.let { handler?.removeCallbacks(it) }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
        Log.d(TAG, "GalleryBlockerService зупинено")
    }

    override fun onDestroy() {
        _isRunning.value = false
        monitorRunnable?.let { handler?.removeCallbacks(it) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "GalleryBlockerService"
        private const val CHANNEL_ID = "gallery_blocker_channel"
        private const val NOTIFICATION_ID = 202
        private const val POLL_INTERVAL_MS = 350L
        private const val BLOCK_COOLDOWN_MS = 750L

        const val ACTION_START = "com.example.myapplication.action.START_BLOCKER"
        const val ACTION_STOP = "com.example.myapplication.action.STOP_BLOCKER"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _blockedCount = MutableStateFlow(0)
        val blockedCount: StateFlow<Int> = _blockedCount.asStateFlow()

        private val _lastBlockedPackage = MutableStateFlow<String?>(null)
        val lastBlockedPackage: StateFlow<String?> = _lastBlockedPackage.asStateFlow()

        private val _lastDetectedForeground = MutableStateFlow<String?>(null)
        val lastDetectedForeground: StateFlow<String?> = _lastDetectedForeground.asStateFlow()
    }
}
