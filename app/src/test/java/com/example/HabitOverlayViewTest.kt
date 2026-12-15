package com.example

import android.content.Context
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.example.data.BubbleVisualStyle
import com.example.data.habits.HabitEntity
import com.example.overlay.HabitOverlayStage
import com.example.overlay.HabitOverlayView
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HabitOverlayViewTest {

  @Test
  fun `habit orb expands note, notifies active state, and supports snooze and complete actions`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    var completedId: Long? = null
    var snoozedPair: Pair<Long, Int>? = null
    var dismissed = false
    val activeEvents = mutableListOf<Boolean>()

    val view =
      HabitOverlayView(
        context = context,
        onGroupDrag = { _, _ -> },
        onDragFinished = {},
        onActiveStateChanged = { active -> activeEvents.add(active) },
        onCompleteRequested = { completedId = it },
        onSnoozeRequested = { id, mins -> snoozedPair = id to mins },
        onDismissFinished = { dismissed = true },
        onWindowBoundsUpdateNeeded = { _, _, _, _ -> },
      )

    view.setHabit(
      HabitEntity(
        id = 7L,
        title = "Pausa activa",
        note = "Estirar cuello y hombros",
        hour = 11,
        minute = 0,
        colorArgb = 0xFF22D3EE.toInt(),
        currentStreak = 3,
        bestStreak = 6,
        totalCompletedDays = 10,
      )
    )
    view.updateExpandSide(true)

    BubbleVisualStyle.entries.forEach { style ->
      view.updateBubbleStyle(style)
      assertEquals(style, view.currentBubbleStyle())
      ShadowLooper.idleMainLooper(250, TimeUnit.MILLISECONDS)
      layoutAndDraw(view)
    }

    assertEquals(HabitOverlayStage.HABIT_ORB, view.currentStage)
    layoutAndDraw(view)

    // Tap orb -> expands habit note (notifies active=true)
    dispatchTap(view, view.measuredWidth / 2f, view.measuredHeight / 2f)
    assertEquals(HabitOverlayStage.HABIT_EXPANDED, view.currentStage)
    assertTrue(activeEvents.last())
    ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
    layoutAndDraw(view)

    // Tap outside buttons collapses back to orb (notifies active=false after animation)
    dispatchTap(view, x = view.measuredWidth / 2f, y = 24f)
    assertEquals(HabitOverlayStage.HABIT_ORB, view.currentStage)
    ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
    layoutAndDraw(view)
    assertFalse(activeEvents.last())

    // Expand again and test snooze ("Posponer" -> "+5 min")
    view.expandNote()
    ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
    layoutAndDraw(view)

    val btnY = view.measuredHeight - 30f
    dispatchTap(view, x = view.measuredWidth * 0.72f, y = btnY)
    layoutAndDraw(view)
    dispatchTap(view, x = view.measuredWidth * 0.28f, y = btnY)
    assertEquals(7L to 5, snoozedPair)

    // Reset and test "Cumplir" completion burst animation -> dismisses after animation
    view.setHabit(
      HabitEntity(
        id = 7L,
        title = "Pausa activa",
        hour = 11,
        minute = 0,
        colorArgb = 0xFFEC4899.toInt(),
      )
    )
    view.expandNote()
    ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
    layoutAndDraw(view)

    dispatchTap(view, x = view.measuredWidth * 0.28f, y = btnY)
    assertEquals(7L, completedId)
    assertEquals(HabitOverlayStage.HABIT_COMPLETING, view.currentStage)

    ShadowLooper.idleMainLooper(650, TimeUnit.MILLISECONDS)
    assertTrue(dismissed)
  }

  private fun layoutAndDraw(view: HabitOverlayView) {
    val wSpec = View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.AT_MOST)
    val hSpec = View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.AT_MOST)
    view.measure(wSpec, hSpec)
    view.layout(0, 0, view.measuredWidth, view.measuredHeight)
    view.draw(Canvas())
  }

  private fun dispatchTap(view: View, x: Float, y: Float) {
    val downTime = SystemClock.uptimeMillis()
    val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
    val up = MotionEvent.obtain(downTime, downTime + 40L, MotionEvent.ACTION_UP, x, y, 0)
    view.onTouchEvent(down)
    view.onTouchEvent(up)
    down.recycle()
    up.recycle()
  }
}
