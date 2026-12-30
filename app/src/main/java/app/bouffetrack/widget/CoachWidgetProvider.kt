package app.bouffetrack.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.bouffetrack.MainActivity
import app.bouffetrack.R
import app.bouffetrack.data.local.dao.MealEntryDao
import app.bouffetrack.domain.util.StreakCalculator
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CoachWidgetProvider : AppWidgetProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun mealEntryDao(): MealEntryDao
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    WidgetEntryPoint::class.java
                )
                val loggedDates = entryPoint.mealEntryDao().getLoggedDates()
                val streak = StreakCalculator.compute(loggedDates)

                appWidgetIds.forEach { appWidgetId ->
                    val views = buildRemoteViews(context, streak.currentStreakDays, streak.loggedToday)
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            QuickBarWidgetProvider.requestUpdate(context)
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, CoachWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val intent = Intent(context, CoachWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }

        private fun buildRemoteViews(
            context: Context,
            streakDays: Int,
            loggedToday: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_coach_1x1)
            views.setTextViewText(R.id.widget_streak_badge, "🔥${streakDays}j")

            when {
                loggedToday && streakDays >= 5 -> {
                    views.setImageViewResource(R.id.widget_avatar, R.drawable.img_coach_karim_fire_widget)
                    views.setTextViewText(R.id.widget_status_pill, "Machine 🔥")
                    views.setInt(R.id.widget_status_pill, "setBackgroundResource", R.drawable.widget_status_ok)
                }
                loggedToday -> {
                    views.setImageViewResource(R.id.widget_avatar, R.drawable.img_coach_karim_proud_widget)
                    views.setTextViewText(R.id.widget_status_pill, "Validé ✓")
                    views.setInt(R.id.widget_status_pill, "setBackgroundResource", R.drawable.widget_status_ok)
                }
                else -> {
                    views.setImageViewResource(R.id.widget_avatar, R.drawable.img_coach_karim_strict_widget)
                    views.setTextViewText(R.id.widget_status_pill, "Bouge !")
                    views.setInt(R.id.widget_status_pill, "setBackgroundResource", R.drawable.widget_status_pending)
                }
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                1001,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            return views
        }
    }
}
