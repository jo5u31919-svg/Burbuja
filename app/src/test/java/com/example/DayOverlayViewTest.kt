package com.example

import android.content.Context
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.example.data.BubbleVisualStyle
import com.example.data.GlowDesignMode
import com.example.data.OverlayEdge
import com.example.data.OverlayPreferences
import com.example.data.OverlaySettings
import com.example.overlay.DayOverlayView
import com.example.overlay.OverlayStage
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
class DayOverlayViewTest {

  @Test
  fun `all four bubble visual styles render and expand cleanly and persist preference`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = OverlayPreferences(context)
    val view =
      DayOverlayView(
        context = context,
        onGroupDrag = { _, _ -> },
        onDragFinished = {},
        onActiveStateChanged = {},
        onWindowBoundsUpdateNeeded = { _, _, _, _ -> },
      )

    BubbleVisualStyle.entries.forEach { style ->
      prefs.setBubbleStyle(style)
      val reloadedPrefs = OverlayPreferences(context)
      assertEquals(style, reloadedPrefs.settings.value.bubbleStyle)
      reloadedPrefs.unregister()

      view.updateSettings(reloadedPrefs.settings.value)
      layoutAndDraw(view)
      assertEquals(OverlayStage.ENERGY_ORB, view.currentStage)

      dispatchTap(view, view.measuredWidth / 2f, view.measuredHeight / 2f)
      assertEquals(OverlayStage.VERTICAL_BAR, view.currentStage)
      ShadowLooper.idleMainLooper(450, TimeUnit.MILLISECONDS)
      layoutAndDraw(view)

      view.setStage(OverlayStage.ENERGY_ORB)
      ShadowLooper.idleMainLooper(350, TimeUnit.MILLISECONDS)
      layoutAndDraw(view)
    }

    prefs.unregister()
  }

  @Test
  fun `tapping cycles orb to vertical bar to floating text and toggles active hiding`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val activeEvents = mutableListOf<Boolean>()
    val view =
      DayOverlayView(
        context = context,
        onGroupDrag = { _, _ -> },
        onDragFinished = {},
        onActiveStateChanged = { active -> activeEvents.add(active) },
        onWindowBoundsUpdateNeeded = { _, _, _, _ -> },
      )

    view.updateSettings(
      OverlaySettings(
        edge = OverlayEdge.RIGHT,
        primaryColorArgb = 0xFF38BDF8.toInt(),
        secondaryColorArgb = 0xFFEC4899.toInt(),
        designMode = GlowDesignMode.DUAL_PULSE,
        bubbleStyle = BubbleVisualStyle.ENERGY_RING,
        barMaxHeightDp = 260f,
        barWidthDp = 10f,
      )
    )

    assertEquals(OverlayStage.ENERGY_ORB, view.currentStage)
    layoutAndDraw(view)
    val orbHeight = view.measuredHeight

    // State 1 -> State 2: Tap energy orb -> vertical luminescent bar (notifies active=true)
    dispatchTap(view, view.measuredWidth / 2f, view.measuredHeight / 2f)
    assertEquals(OverlayStage.VERTICAL_BAR, view.currentStage)
    assertTrue(activeEvents.last())
    ShadowLooper.idleMainLooper(450, TimeUnit.MILLISECONDS)
    layoutAndDraw(view)
    assertTrue(view.measuredHeight > orbHeight)

    // State 2 -> State 3: Tap vertical bar -> show floating countdown & elapsed %
    dispatchTap(view, view.measuredWidth / 2f, view.measuredHeight / 2f)
    assertEquals(OverlayStage.BAR_WITH_TIME, view.currentStage)
    ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
    layoutAndDraw(view)

    // State 3 -> State 2: Tap floating text area -> hide text back to vertical bar
    dispatchTap(view, x = view.measuredWidth / 2f, y = view.measuredHeight / 2f)
    assertEquals(OverlayStage.VERTICAL_BAR, view.currentStage)
    ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
    layoutAndDraw(view)

    // State 2 -> State 3 -> State 1: Tap bar in State 3 -> collapse back to energy orb (notifies active=false)
    dispatchTap(view, view.measuredWidth / 2f, view.measuredHeight / 2f)
    assertEquals(OverlayStage.BAR_WITH_TIME, view.currentStage)
    ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
    layoutAndDraw(view)

    dispatchTap(view, x = view.measuredWidth - 8f, y = view.measuredHeight / 2f)
    assertEquals(OverlayStage.ENERGY_ORB, view.currentStage)
    ShadowLooper.idleMainLooper(400, TimeUnit.MILLISECONDS)
    layoutAndDraw(view)
    assertEquals(orbHeight, view.measuredHeight)
    assertFalse(activeEvents.last())
  }

  private fun layoutAndDraw(view: DayOverlayView) {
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
