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
import app.bouffetrack.data.local.UserPreferencesRepository
import app.bouffetrack.data.local.dao.MealEntryDao
import app.bouffetrack.domain.util.StreakCalculator
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

class QuickBarWidgetProvider : AppWidgetProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface QuickBarEntryPoint {
        fun mealEntryDao(): MealEntryDao
        fun preferencesRepository(): UserPreferencesRepository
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
                    QuickBarEntryPoint::class.java
                )
                val today = LocalDate.now().toString()
                val settings = entryPoint.preferencesRepository().getSettings()
                val todayEntries = entryPoint.mealEntryDao().getEntriesInRange(today, today)
                val loggedDates = entryPoint.mealEntryDao().getLoggedDates()
                val streak = StreakCalculator.compute(loggedDates)

                val consumedKcal = todayEntries.sumOf { it.caloriesKcal }.roundToInt()
                val consumedProt = todayEntries.sumOf { it.proteinGrams }.roundToInt()
                val remaining = settings.goals.caloriesKcal - consumedKcal

                appWidgetIds.forEach { appWidgetId ->
                    val views = buildViews(
                        context = context,
                        remainingKcal = remaining,
                        proteinGrams = consumedProt,
                        goalProtein = settings.goals.proteinGrams,
                        streakDays = streak.currentStreakDays
                    )
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, QuickBarWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val intent = Intent(context, QuickBarWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }

        private fun buildViews(
            context: Context,
            remainingKcal: Int,
            proteinGrams: Int,
            goalProtein: Int,
            streakDays: Int
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_quick_bar_4x1)
            val kcalText = if (remainingKcal >= 0) "$remainingKcal kcal rest." else "+${-remainingKcal} kcal"
            views.setTextViewText(R.id.quick_widget_kcal, kcalText)
            views.setTextViewText(R.id.quick_widget_sub, "Prot $proteinGrams/${goalProtein}g · 🔥${streakDays}j")

            views.setOnClickPendingIntent(R.id.quick_widget_root, shortcutIntent(context, 2001, null))
            views.setOnClickPendingIntent(R.id.quick_widget_btn_photo, shortcutIntent(context, 2002, "photo"))
            views.setOnClickPendingIntent(R.id.quick_widget_btn_scan, shortcutIntent(context, 2003, "scan"))
            views.setOnClickPendingIntent(R.id.quick_widget_btn_health, shortcutIntent(context, 2004, "health_log"))
            return views
        }

        private fun shortcutIntent(context: Context, requestCode: Int, shortcut: String?): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (shortcut != null) putExtra(MainActivity.EXTRA_SHORTCUT_ACTION, shortcut)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
