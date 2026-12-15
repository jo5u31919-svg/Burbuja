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
  fun `all four bubble visual styles render and toggle floating time cleanly and persist preference`() {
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
      assertEquals(OverlayStage.FLOATING_TIME, view.currentStage)
      ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
      layoutAndDraw(view)

      view.setStage(OverlayStage.ENERGY_ORB)
      ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
      layoutAndDraw(view)
    }

    prefs.unregister()
  }

  @Test
  fun `tapping toggles orb to floating time without bar and notifies active hiding`() {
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
        bubbleSizeDp = 72f,
      )
    )

    assertEquals(OverlayStage.ENERGY_ORB, view.currentStage)
    layoutAndDraw(view)
    val orbWidth = view.measuredWidth
    val orbHeight = view.measuredHeight

    // State 1 -> State 2: Tap energy orb -> show floating countdown & remaining % (notifies active=true)
    dispatchTap(view, view.measuredWidth / 2f, view.measuredHeight / 2f)
    assertEquals(OverlayStage.FLOATING_TIME, view.currentStage)
    assertTrue(activeEvents.last())
    ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
    layoutAndDraw(view)
    assertTrue(view.measuredWidth > orbWidth)

    // State 2 -> State 1: Tap again -> collapse back to energy orb (notifies active=false)
    dispatchTap(view, view.measuredWidth - 8f, view.measuredHeight / 2f)
    assertEquals(OverlayStage.ENERGY_ORB, view.currentStage)
    ShadowLooper.idleMainLooper(300, TimeUnit.MILLISECONDS)
    layoutAndDraw(view)
    assertEquals(orbWidth, view.measuredWidth)
    assertEquals(orbHeight, view.measuredHeight)
    assertFalse(activeEvents.last())
  }

  @Test
  fun `bubble size preference clamps bounds and resizes overlay window dynamically`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = OverlayPreferences(context)
    val boundsUpdates = mutableListOf<Pair<Int, Int>>()
    val view =
      DayOverlayView(
        context = context,
        onGroupDrag = { _, _ -> },
        onDragFinished = {},
        onActiveStateChanged = {},
        onWindowBoundsUpdateNeeded = { w, h, _, _ -> boundsUpdates.add(w to h) },
      )

    prefs.setBubbleSizeDp(12f)
    assertEquals(OverlaySettings.MIN_BUBBLE_SIZE_DP, prefs.settings.value.bubbleSizeDp, 0.01f)

    prefs.setBubbleSizeDp(140f)
    assertEquals(OverlaySettings.MAX_BUBBLE_SIZE_DP, prefs.settings.value.bubbleSizeDp, 0.01f)

    prefs.setBubbleSizeDp(OverlaySettings.MIN_BUBBLE_SIZE_DP)
    view.updateSettings(prefs.settings.value)
    layoutAndDraw(view)
    val smallSize = view.measuredWidth

    prefs.setBubbleSizeDp(78f)
    val reloaded = OverlayPreferences(context)
    assertEquals(78f, reloaded.settings.value.bubbleSizeDp, 0.01f)
    reloaded.unregister()

    view.updateSettings(prefs.settings.value)
    layoutAndDraw(view)
    val largeSize = view.measuredWidth

    assertTrue(largeSize > smallSize)
    assertEquals(largeSize to largeSize, boundsUpdates.last())
    prefs.unregister()
  }

  @Test
  fun `black hole style renders smoothly across bubble sizes, custom colors, and absorption frames`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val view =
      DayOverlayView(
        context = context,
        onGroupDrag = { _, _ -> },
        onDragFinished = {},
        onActiveStateChanged = {},
        onWindowBoundsUpdateNeeded = { _, _, _, _ -> },
      )

    listOf(
      OverlaySettings.MIN_BUBBLE_SIZE_DP,
      OverlaySettings.DEFAULT_BUBBLE_SIZE_DP,
      OverlaySettings.MAX_BUBBLE_SIZE_DP,
    ).forEach { sizeDp ->
      view.updateSettings(
        OverlaySettings(
          edge = OverlayEdge.LEFT,
          primaryColorArgb = 0xFFA855F7.toInt(),
          secondaryColorArgb = 0xFF22D3EE.toInt(),
          designMode = GlowDesignMode.GRADIENT,
          bubbleStyle = BubbleVisualStyle.BLACK_HOLE,
          bubbleSizeDp = sizeDp,
        )
      )
      listOf(0L, 450L, 900L).forEach { stepMs ->
        if (stepMs > 0L) ShadowLooper.idleMainLooper(stepMs, TimeUnit.MILLISECONDS)
        layoutAndDraw(view)
      }
    }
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
