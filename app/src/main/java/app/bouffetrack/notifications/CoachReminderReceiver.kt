package app.bouffetrack.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.bouffetrack.MainActivity
import app.bouffetrack.R
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.local.dao.MealEntryDao
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class CoachReminderReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ReminderEntryPoint {
        fun preferencesRepository(): UserPreferencesRepository
        fun mealEntryDao(): MealEntryDao
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    ReminderEntryPoint::class.java
                )
                val settings = entryPoint.preferencesRepository().getSettings()

                if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
                    CoachReminderScheduler.syncReminders(
                        context = context,
                        bpReminderEnabled = settings.bpReminderEnabled,
                        coachEveningEnabled = settings.coachEveningReminderEnabled
                    )
                    return@launch
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) return@launch
                }

                CoachReminderScheduler.ensureChannel(context)
                val type = intent.getStringExtra(CoachReminderScheduler.EXTRA_REMINDER_TYPE) ?: return@launch

                when (type) {
                    CoachReminderScheduler.TYPE_BP_MORNING -> {
                        postNotification(
                            context = context,
                            notifId = 5101,
                            title = "Rappel Tension · Matin au repos",
                            body = "Prends 2 minutes assis au calme pour noter ta tension du matin et ton poids dans Bouffetrack.",
                            shortcut = "health_log"
                        )
                    }

                    CoachReminderScheduler.TYPE_BP_EVENING -> {
                        postNotification(
                            context = context,
                            notifId = 5102,
                            title = "Rappel Tension · Soir",
                            body = "Pense à relever ta tension du soir au repos dans Bouffetrack pour garder un suivi fiable.",
                            shortcut = "health_log"
                        )
                    }

                    CoachReminderScheduler.TYPE_COACH_EVENING -> {
                        val today = LocalDate.now().toString()
                        val loggedDates = entryPoint.mealEntryDao().getLoggedDates()
                        if (today !in loggedDates) {
                            val title = if (settings.coachFlirtyMode) {
                                "Karim t'attend pour ta série 🔥"
                            } else {
                                "N'oublie pas ton journal du jour"
                            }
                            val body = if (settings.coachFlirtyMode) {
                                "T'as encore rien saisi aujourd'hui ! Balance une photo ou dicte ton repas avant d'aller dormir."
                            } else {
                                "Enregistre tes repas du jour en 1 tap pour conserver ta série."
                            }
                            postNotification(
                                context = context,
                                notifId = 5103,
                                title = title,
                                body = body,
                                shortcut = null
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postNotification(
        context: Context,
        notifId: Int,
        title: String,
        body: String,
        shortcut: String?
    ) {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (shortcut != null) putExtra(MainActivity.EXTRA_SHORTCUT_ACTION, shortcut)
        }
        val pi = PendingIntent.getActivity(
            context,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CoachReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notifId, notification)
    }
}
