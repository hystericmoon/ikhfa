package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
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

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        onUpdate(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    companion object {
        const val EXTRA_OPEN_REVIEW = "com.example.ikhfa.EXTRA_OPEN_REVIEW"
        private const val MARK_MIN_WIDTH_DP = 220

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
            val options = manager.getAppWidgetOptions(widgetId)
            fun size(key: String, fallback: Int) = options.getInt(key).takeIf { it > 0 } ?: fallback
            // Launchers report portrait as min width by max height, landscape the other way round.
            val portrait = buildViews(
                context, widgetId, dueCount, streakDays,
                size(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180),
                size(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110)
            )
            val landscape = buildViews(
                context, widgetId, dueCount, streakDays,
                size(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 250),
                size(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 80)
            )
            manager.updateAppWidget(widgetId, RemoteViews(landscape, portrait))
        }

        /** The widget's views for a space of [widthDp] by [heightDp]. */
        internal fun buildViews(
            context: Context,
            widgetId: Int,
            dueCount: Int,
            streakDays: Int,
            widthDp: Int,
            heightDp: Int
        ): RemoteViews {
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
            views.setContentDescription(R.id.widget_root, "$dueText. $streakText")
            // A narrow widget gives the mark's room to the text.
            if (widthDp < MARK_MIN_WIDTH_DP) views.setViewVisibility(R.id.widget_mark, View.GONE)
            shrinkToFit(context, views, widthDp, heightDp)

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
            return views
        }

        /**
         * Gives way until the whole due line fits: the hint goes first, then the streak,
         * the title and the mark, and only then does the due line get smaller.
         */
        private fun shrinkToFit(context: Context, views: RemoteViews, widthDp: Int, heightDp: Int) {
            val density = context.resources.displayMetrics.density
            fun dp(value: Int) = (value * density).toInt()
            fun dueSize(sp: Float) =
                views.setTextViewTextSize(R.id.widget_due_text, TypedValue.COMPLEX_UNIT_SP, sp)
            val steps = listOf(
                { views.setViewVisibility(R.id.widget_cta, View.GONE) },
                { views.setViewVisibility(R.id.widget_streak_text, View.GONE) },
                { views.setViewVisibility(R.id.widget_title, View.GONE) },
                { views.setViewVisibility(R.id.widget_mark, View.GONE) },
                { dueSize(16f) },
                {
                    dueSize(14f)
                    views.setViewPadding(R.id.widget_root, dp(12), dp(4), dp(12), dp(4))
                }
            )
            for (step in steps) {
                if (fits(context, views, dp(widthDp), dp(heightDp))) return
                step()
            }
            // Very large text in a very small space: one line with an ellipsis, never a cut one.
            if (!fits(context, views, dp(widthDp), dp(heightDp))) {
                views.setInt(R.id.widget_due_text, "setMaxLines", 1)
            }
        }

        private fun fits(context: Context, views: RemoteViews, width: Int, height: Int): Boolean = runCatching {
            val view = views.apply(context, FrameLayout(context))
            val exactWidth = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
            view.measure(exactWidth, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
            view.layout(0, 0, view.measuredWidth, view.measuredHeight)
            val due = view.findViewById<TextView>(R.id.widget_due_text).layout ?: return@runCatching true
            view.measuredHeight <= height && due.getEllipsisCount(due.lineCount - 1) == 0
        }.getOrDefault(true)
    }
}
