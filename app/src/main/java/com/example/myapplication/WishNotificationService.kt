package com.example.myapplication

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

class WishNotificationService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_REMINDER
        val delaySeconds = intent?.getIntExtra(EXTRA_DELAY_SECONDS, 10) ?: 10

        when (action) {
            ACTION_INSTANT_NOTIFICATION -> {
                showNotification(
                    this,
                    "🎁 Список Бажань",
                    "Ваш святковий список нагадує: перегляньте подарунки на свята!"
                )
                stopSelf(startId)
            }
            ACTION_START_REMINDER -> {
                serviceScope.launch {
                    delay(delaySeconds.seconds)
                    showNotification(
                        this@WishNotificationService,
                        "🎄 Нагадування про свята!",
                        "Час вибрати подарунки! Перевірте свій Список Бажань до Нового Року 🎁"
                    )
                    stopSelf(startId)
                }
            }
        }

        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        // Викликається системою, коли користувач закриває (змахує) додаток з недавніх (Recents)
        showNotification(
            this,
            "✨ Додаток закрито, але свята поруч!",
            "Не забудьте придбати подарунки зі свого Списку Бажань 🎅"
        )
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        const val CHANNEL_ID = "wishlist_channel_id"
        const val CHANNEL_NAME = "Святкові нагадування"
        const val CHANNEL_DESCRIPTION = "Сповіщення про збережені бажання та свята"
        const val NOTIFICATION_ID = 2026

        const val ACTION_START_REMINDER = "com.example.myapplication.ACTION_START_REMINDER"
        const val ACTION_INSTANT_NOTIFICATION = "com.example.myapplication.ACTION_INSTANT_NOTIFICATION"
        const val EXTRA_DELAY_SECONDS = "extra_delay_seconds"

        fun createNotificationChannel(context: Context) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESCRIPTION
                enableLights(true)
                enableVibration(true)
            }
            val notificationManager =
                context.getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }

        fun showNotification(context: Context, title: String, message: String) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }

            createNotificationChannel(context)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val largeIcon = BitmapFactory.decodeResource(context.resources, R.drawable.ic_launcher_foreground)

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_gift)
                .setLargeIcon(largeIcon)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            val notificationManager =
                context.getSystemService(NotificationManager::class.java)
            notificationManager?.notify(NOTIFICATION_ID, notification)
        }

        fun startServiceReminder(context: Context, delaySeconds: Int = 10) {
            val intent = Intent(context, WishNotificationService::class.java).apply {
                action = ACTION_START_REMINDER
                putExtra(EXTRA_DELAY_SECONDS, delaySeconds)
            }
            context.startService(intent)
        }

        fun showInstant(context: Context) {
            val intent = Intent(context, WishNotificationService::class.java).apply {
                action = ACTION_INSTANT_NOTIFICATION
            }
            context.startService(intent)
        }
    }
}
