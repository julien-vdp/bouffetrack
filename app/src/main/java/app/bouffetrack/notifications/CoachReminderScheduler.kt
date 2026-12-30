package app.bouffetrack.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object CoachReminderScheduler {

    const val CHANNEL_ID = "bouffetrack_reminders"
    const val EXTRA_REMINDER_TYPE = "extra_reminder_type"
    const val TYPE_BP_MORNING = "bp_morning"
    const val TYPE_BP_EVENING = "bp_evening"
    const val TYPE_COACH_EVENING = "coach_evening"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Coach Karim & Rappels Santé",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Rappels tension artérielle (matin/soir) et relance série Coach Karim."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun syncReminders(
        context: Context,
        bpReminderEnabled: Boolean,
        coachEveningEnabled: Boolean
    ) {
        ensureChannel(context)
        if (bpReminderEnabled) {
            scheduleDaily(context, requestCode = 4101, type = TYPE_BP_MORNING, hour = 8, minute = 30)
            scheduleDaily(context, requestCode = 4102, type = TYPE_BP_EVENING, hour = 20, minute = 0)
        } else {
            cancel(context, requestCode = 4101, type = TYPE_BP_MORNING)
            cancel(context, requestCode = 4102, type = TYPE_BP_EVENING)
        }

        if (coachEveningEnabled) {
            scheduleDaily(context, requestCode = 4103, type = TYPE_COACH_EVENING, hour = 20, minute = 30)
        } else {
            cancel(context, requestCode = 4103, type = TYPE_COACH_EVENING)
        }
    }

    private fun scheduleDaily(context: Context, requestCode: Int, type: String, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, CoachReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, type)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            trigger.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pi
        )
    }

    private fun cancel(context: Context, requestCode: Int, type: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, CoachReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, type)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }
}
