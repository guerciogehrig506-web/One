package com.example.one.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.one.MainActivity
import com.example.one.settings.Prefs
import java.util.Calendar

object ReminderScheduler {
    private const val REQUEST_DAILY = 0
    private const val REQUEST_TEST = 3
    private const val TEST_DELAY_MILLIS = 60_000L

    fun schedule(context: Context) {
        runCatching {
            val prefs = Prefs.get(context)
            if (!prefs.getBoolean(Prefs.KEY_REMINDER_ENABLED, false)) {
                cancel(context)
                return
            }
            val hour = prefs.getInt(Prefs.KEY_REMINDER_HOUR, 21)
            val minute = prefs.getInt(Prefs.KEY_REMINDER_MINUTE, 0)
            val trigger = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            scheduleExact(
                context,
                trigger.timeInMillis,
                pendingIntent(context, ReminderReceiver.ACTION_REMINDER, REQUEST_DAILY)
            )
        }
    }

    /** 使用独立 PendingIntent 验证完整定时链路，不影响每日提醒。 */
    fun scheduleTest(context: Context) {
        runCatching {
            scheduleExact(
                context,
                System.currentTimeMillis() + TEST_DELAY_MILLIS,
                pendingIntent(context, ReminderReceiver.ACTION_TEST_REMINDER, REQUEST_TEST)
            )
        }
    }

    private fun scheduleExact(
        context: Context,
        triggerAtMillis: Long,
        operation: PendingIntent
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val showIntent = PendingIntent.getActivity(
            context,
            2,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // 系统闹钟可从休眠中唤醒并在状态栏可见；任一路径失败都逐级回退，绝不因调度异常闪退。
        // 显式捕获 SecurityException：既满足 lint 对精确闹钟的安全校验，也防止 OEM 拒绝授权时闪退。
        try {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                operation
            )
        } catch (_: SecurityException) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            }
        }
    }

    fun cancel(context: Context) {
        runCatching {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(
                pendingIntent(context, ReminderReceiver.ACTION_REMINDER, REQUEST_DAILY)
            )
        }
    }

    private fun pendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
