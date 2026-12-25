package com.example.widget

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class IkhfaWidgetTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun widget(due: Int, width: Int = 320, height: Int = 150): View =
        IkhfaWidgetProvider.buildViews(context, 1, due, 4, width, height)
            .apply(context, FrameLayout(context))

    private fun View.text(id: Int) = findViewById<TextView>(id).text.toString()

    @Test
    fun showsDueCountAndStreakWithOneSpokenLabel() {
        val view = widget(due = 3)
        assertEquals("3 passages due today", view.text(R.id.widget_due_text))
        assertEquals("4-day streak", view.text(R.id.widget_streak_text))
        assertEquals("3 passages due today. 4-day streak", view.contentDescription)
    }

    @Test
    fun showsCaughtUpWhenNoneDue() {
        assertEquals("All muraja'ah caught up", widget(due = 0).text(R.id.widget_due_text))
    }

    @Test
    fun tapOpensReview() {
        val root = widget(due = 3).findViewById<View>(R.id.widget_root)
        assertTrue(root.hasOnClickListeners())
        root.performClick()
        val started = shadowOf(context as android.app.Application).nextStartedActivity
        assertNotNull(started)
        assertTrue(started.getBooleanExtra(IkhfaWidgetProvider.EXTRA_OPEN_REVIEW, false))
    }

    @Test
    fun smallWidgetKeepsTheDueLineAndDropsTheRest() {
        val view = widget(due = 3, width = 180, height = 80)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_due_text).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.widget_streak_text).visibility)
    }
}
