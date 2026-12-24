package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.memorization.MemorizationDatabase
import com.example.memorization.MemorizationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Calm home-screen widget displaying today's Muraja'ah due count and current streak,
 * with a one-tap deep link directly into the Review tab.
 */
class IkhfaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                val repo = MemorizationRepository(
                    MemorizationDatabase.getInstance(context.applicationContext).memorizationDao()
                )
                val (dueCount, streakDays) = runCatching { repo.getWidgetSummaryOnce() }
                    .getOrDefault(0 to 0)
                appWidgetIds.forEach { widgetId ->
                    updateWidgetView(context, appWidgetManager, widgetId, dueCount, streakDays)
                }
            } finally {
                pendingResult.finish()
                scope.cancel()
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_REVIEW = "com.example.ikhfa.EXTRA_OPEN_REVIEW"

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, IkhfaWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val intent = Intent(context, IkhfaWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            runCatching {
                context.sendBroadcast(intent)
            }
        }

        private fun updateWidgetView(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            dueCount: Int,
            streakDays: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_ikhfa)
            val dueText = if (dueCount > 0) {
                context.getString(R.string.widget_due_count, dueCount)
            } else {
                context.getString(R.string.widget_all_caught_up)
            }
            val streakText = context.getString(R.string.widget_streak_days, streakDays)

            views.setTextViewText(R.id.widget_title, context.getString(R.string.app_name))
            views.setTextViewText(R.id.widget_due_text, dueText)
            views.setTextViewText(R.id.widget_streak_text, streakText)
            views.setTextViewText(R.id.widget_cta, context.getString(R.string.widget_tap_review))

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_REVIEW, true)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                widgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            manager.updateAppWidget(widgetId, views)
        }
    }
}
