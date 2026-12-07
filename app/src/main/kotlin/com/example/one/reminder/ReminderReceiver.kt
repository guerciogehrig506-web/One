package com.example.one.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.one.MainActivity
import com.example.one.R

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // 整个接收过程不允许抛出异常：通知已优先发出，重排失败也不能让应用闪退。
        runCatching {
            when {
                intent.action in SYSTEM_RESCHEDULE_ACTIONS -> ReminderScheduler.schedule(context)
                intent.action == ACTION_TEST_REMINDER -> send(context, isTest = true)
                else -> {
                    // 先发送本次通知，再安排下一天，避免重排异常影响本次提醒。
                    send(context)
                    ReminderScheduler.schedule(context)
                }
            }
        }
    }

    companion object {
        const val ACTION_REMINDER = "com.example.one.action.DIARY_REMINDER"
        const val ACTION_TEST_REMINDER = "com.example.one.action.TEST_REMINDER"
        const val CHANNEL_ID = "diary_reminder_v3"
        private const val NOTIFICATION_ID = 1001
        private const val TEST_NOTIFICATION_ID = 1002
        private val SYSTEM_RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )

        /** 立即发送通知；返回 false 表示系统权限或通知渠道仍未开启。 */
        fun send(context: Context, isTest: Boolean = false): Boolean {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "写日记提醒", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "每天在设定的时间提醒你记录日记"
                    enableVibration(true)
                }
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
            if (!manager.areNotificationsEnabled() ||
                manager.getNotificationChannel(CHANNEL_ID).importance == NotificationManager.IMPORTANCE_NONE
            ) {
                return false
            }

            val contentIntent = PendingIntent.getActivity(
                context,
                1,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(if (isTest) "通知测试" else "写日记提醒")
                .setContentText(
                    if (isTest) "通知已正常开启，日记提醒会按设定时间发送。"
                    else "今天还没有记录，花几分钟写下此刻的心情吧。"
                )
                .setStyle(
                    NotificationCompat.BigTextStyle().bigText(
                        if (isTest) "通知已正常开启，日记提醒会按设定时间发送。"
                        else "今天还没有记录，花几分钟写下此刻的心情吧。"
                    )
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()

            return try {
                manager.notify(if (isTest) TEST_NOTIFICATION_ID else NOTIFICATION_ID, notification)
                true
            } catch (_: SecurityException) {
                false
            }
        }
    }
}
