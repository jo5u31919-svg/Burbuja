package com.example.overlay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.PathInterpolator
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.BubbleVisualStyle
import com.example.data.GlowDesignMode
import com.example.data.OverlaySettings
import com.example.domain.DayProgress
import com.example.domain.DayProgressCalculator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class OverlayStage {
  ENERGY_ORB,
  VERTICAL_BAR,
  BAR_WITH_TIME,
}

@SuppressLint("ViewConstructor")
class DayOverlayView(
  context: Context,
  private val onGroupDrag: (deltaX: Int, deltaY: Int) -> Unit,
  private val onDragFinished: () -> Unit,
  private val onActiveStateChanged: (isActive: Boolean) -> Unit,
  private val onWindowBoundsUpdateNeeded: (
    windowWidthPx: Int,
    windowHeightPx: Int,
    xShiftPx: Int,
    yShiftPx: Int,
  ) -> Unit,
) : View(context) {

  private val density = resources.displayMetrics.density
  private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
  private val bubblePainter = BubbleStylePainter(density)

  private var dayProgress: DayProgress = DayProgressCalculator.calculate()
  private var settings: OverlaySettings = OverlaySettings()
  private var expandToLeft: Boolean = true

  var currentStage: OverlayStage = OverlayStage.ENERGY_ORB
    private set

  private var useCompactOrbBounds: Boolean = true
  private var orbAnchorCenterYOverride: Float? = null

  private var pulsePhase: Float = 0.5f
  private var morphToBarProgress: Float = 0f
  private var timeRevealProgress: Float = 0f

  private val monoTypeface: Typeface =
    ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
  private val displayTypeface: Typeface =
    ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD

  private val contrastBackingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val glowOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val glowMidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

  private val textShadowPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL_AND_STROKE
      strokeWidth = dp(2.2f)
    }
  private val textGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val textCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

  private val trackRect = RectF()
  private val shapeRect = RectF()
  private val glowRect = RectF()
  private val timeHitRect = RectF()

  private var downRawX = 0f
  private var downRawY = 0f
  private var lastRawX = 0f
  private var lastRawY = 0f
  private var isDragging = false

  private val springInterpolator = TimeInterpolator { t ->
    when {
      t <= 0f -> 0f
      t >= 1f -> 1f
      else -> {
        val raw = 1f - exp(-5.8f * t) * cos(8.8f * t)
        val endVal = 1f - exp(-5.8f) * cos(8.8f)
        raw / endVal
      }
    }
  }

  private val easeOutInterpolator = PathInterpolator(0.2f, 0f, 0f, 1f)

  private val pulseAnimator =
    ValueAnimator.ofFloat(0f, 1f).apply {
      duration = 1950L
      repeatCount = ValueAnimator.INFINITE
      repeatMode = ValueAnimator.REVERSE
      interpolator = AccelerateDecelerateInterpolator()
      addUpdateListener { animator ->
        pulsePhase = animator.animatedValue as Float
        invalidate()
      }
    }

  private var morphAnimator: ValueAnimator? = null
  private var timeRevealAnimator: ValueAnimator? = null

  init {
    contentDescription = context.getString(R.string.overlay_cd_bubble)
    isClickable = true
    isFocusable = false
    pulseAnimator.start()
  }

  fun updateProgress(progress: DayProgress) {
    dayProgress = progress
    invalidate()
  }

  fun updateExpandSide(toLeft: Boolean) {
    if (expandToLeft != toLeft) {
      expandToLeft = toLeft
      invalidate()
    }
  }

  fun updateSettings(newSettings: OverlaySettings) {
    val dimensionsChanged =
      settings.barMaxHeightDp != newSettings.barMaxHeightDp ||
        settings.barWidthDp != newSettings.barWidthDp
    settings = newSettings
    if (dimensionsChanged && currentStage != OverlayStage.ENERGY_ORB) {
      val oldW = width
      val newW = currentWindowWidthPx()
      val xShift = if (expandToLeft && oldW > 0) oldW - newW else 0
      requestLayout()
      onWindowBoundsUpdateNeeded(newW, currentWindowHeightPx(), xShift, 0)
    }
    invalidate()
  }

  fun setPulseEnabled(enabled: Boolean) {
    if (enabled) {
      if (pulseAnimator.isPaused) {
        pulseAnimator.resume()
      } else if (!pulseAnimator.isRunning) {
        pulseAnimator.start()
      }
    } else {
      if (pulseAnimator.isRunning && !pulseAnimator.isPaused) {
        pulseAnimator.pause()
      }
    }
  }

  fun setStage(targetStage: OverlayStage) {
    if (currentStage == targetStage) return
    val previousStage = currentStage
    val oldW = currentWindowWidthPx()
    val oldH = currentWindowHeightPx()
    currentStage = targetStage

    val expandingFromOrb = previousStage == OverlayStage.ENERGY_ORB
    val collapsingToOrb = targetStage == OverlayStage.ENERGY_ORB

    if (expandingFromOrb) {
      onActiveStateChanged(true)
      useCompactOrbBounds = false
      val newW = currentWindowWidthPx()
      val newH = currentWindowHeightPx()
      val xShift = if (expandToLeft) oldW - newW else 0
      val yShift = (oldH - newH) / 2
      orbAnchorCenterYOverride = newH / 2f
      requestLayout()
      onWindowBoundsUpdateNeeded(newW, newH, xShift, yShift)
    } else if (!collapsingToOrb) {
      useCompactOrbBounds = false
      val newW = currentWindowWidthPx()
      val newH = currentWindowHeightPx()
      if (newW != oldW || newH != oldH) {
        val xShift = if (expandToLeft) oldW - newW else 0
        requestLayout()
        onWindowBoundsUpdateNeeded(newW, newH, xShift, 0)
      }
    }

    val targetMorph = if (collapsingToOrb) 0f else 1f
    val targetTimeReveal = if (targetStage == OverlayStage.BAR_WITH_TIME) 1f else 0f

    morphAnimator?.cancel()
    morphAnimator =
      ValueAnimator.ofFloat(morphToBarProgress, targetMorph).apply {
        duration = if (collapsingToOrb) 300L else 380L
        interpolator = if (collapsingToOrb) easeOutInterpolator else springInterpolator
        addUpdateListener {
          morphToBarProgress = it.animatedValue as Float
          invalidate()
        }
        addListener(
          object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
              if (currentStage == OverlayStage.ENERGY_ORB) {
                val preShrinkW = currentWindowWidthPx()
                val preShrinkH = currentWindowHeightPx()
                useCompactOrbBounds = true
                orbAnchorCenterYOverride = null
                val orbW = currentWindowWidthPx()
                val orbH = currentWindowHeightPx()
                val xShift = if (expandToLeft) preShrinkW - orbW else 0
                val yShift = (preShrinkH - orbH) / 2
                requestLayout()
                onWindowBoundsUpdateNeeded(orbW, orbH, xShift, yShift)
                onActiveStateChanged(false)
              }
            }
          }
        )
        start()
      }

    timeRevealAnimator?.cancel()
    timeRevealAnimator =
      ValueAnimator.ofFloat(timeRevealProgress, targetTimeReveal).apply {
        duration = 220L
        interpolator = easeOutInterpolator
        addUpdateListener {
          timeRevealProgress = it.animatedValue as Float
          invalidate()
        }
        start()
      }

    invalidate()
  }

  override fun onDetachedFromWindow() {
    pulseAnimator.cancel()
    morphAnimator?.cancel()
    timeRevealAnimator?.cancel()
    super.onDetachedFromWindow()
  }

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    setMeasuredDimension(currentWindowWidthPx(), currentWindowHeightPx())
  }

  fun orbSizePx(): Int = dp(56f).toInt()

  fun currentWindowWidthPx(): Int {
    if (currentStage == OverlayStage.ENERGY_ORB && useCompactOrbBounds) {
      return orbSizePx()
    }
    val barExtra = dp(settings.barWidthDp + 24f).coerceAtLeast(dp(56f))
    return if (currentStage == OverlayStage.BAR_WITH_TIME) {
      (barExtra + dp(148f)).toInt()
    } else {
      barExtra.toInt()
    }
  }

  fun currentWindowHeightPx(): Int {
    if (currentStage == OverlayStage.ENERGY_ORB && useCompactOrbBounds) {
      return orbSizePx()
    }
    return dp(settings.barMaxHeightDp + 28f).toInt()
  }

  override fun onDraw(canvas: Canvas) {
    super.onDraw(canvas)
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0f || h <= 0f) return

    val clampedM = morphToBarProgress.coerceIn(0f, 1.05f)
    val colors = resolveColors(pulsePhase)

    val orbDiameter = dp(20f)
    val orbCx = if (expandToLeft) w - dp(28f) else dp(28f)
    val orbCy = orbAnchorCenterYOverride ?: (h / 2f)

    if (clampedM <= 0.01f && currentStage == OverlayStage.ENERGY_ORB) {
      bubblePainter.drawCollapsedBubble(
        canvas = canvas,
        cx = orbCx,
        cy = orbCy,
        coreRadius = orbDiameter / 2f,
        primaryColor = colors.topColor,
        secondaryColor = colors.bottomColor,
        pulsePhase = pulsePhase,
        style = settings.bubbleStyle,
        progressFraction = dayProgress.remainingFraction,
        alphaScale = 1f,
      )
      return
    }

    val barThickness = dp(settings.barWidthDp)
    val barEdgeOffset = dp(12f) + barThickness / 2f
    val barCx = if (expandToLeft) w - barEdgeOffset else barEdgeOffset
    val trackTop = dp(14f)
    val trackBottom = (h - dp(14f)).coerceAtLeast(trackTop + dp(40f))
    val trackHeight = trackBottom - trackTop
    val remainingFillHeight =
      max(barThickness, trackHeight * dayProgress.remainingFraction.coerceIn(0f, 1f))
    val barActiveTop = trackBottom - remainingFillHeight

    val curCx = lerp(orbCx, barCx, clampedM)
    val curWidth = lerp(orbDiameter, barThickness, clampedM).coerceAtLeast(dp(3f))
    val curTop = lerp(orbCy - orbDiameter / 2f, barActiveTop, clampedM)
    val curBottom = lerp(orbCy + orbDiameter / 2f, trackBottom, clampedM)
    val curHeight = (curBottom - curTop).coerceAtLeast(curWidth)
    val curCornerRadius = min(curWidth, curHeight) / 2f

    shapeRect.set(curCx - curWidth / 2f, curTop, curCx + curWidth / 2f, curTop + curHeight)

    // During initial transition from orb to bar, smoothly dissolve the orb style overlay
    val styleOverlayAlpha = (1f - clampedM / 0.3f).coerceIn(0f, 1f)
    val barMorphAlpha =
      if (settings.bubbleStyle == BubbleVisualStyle.CLASSIC_CORE) 1f
      else (clampedM / 0.25f).coerceIn(0f, 1f)

    val trackVisibility = ((clampedM - 0.22f) / 0.78f).coerceIn(0f, 1f)
    if (trackVisibility > 0.01f) {
      val halfBar = barThickness / 2f
      trackRect.set(barCx - halfBar, trackTop, barCx + halfBar, trackBottom)

      val backPad = dp(3.5f)
      contrastBackingPaint.shader = null
      contrastBackingPaint.color = Color.argb((110 * trackVisibility).toInt(), 7, 11, 23)
      canvas.drawRoundRect(
        trackRect.left - backPad,
        trackRect.top - backPad,
        trackRect.right + backPad,
        trackRect.bottom + backPad,
        halfBar + backPad,
        halfBar + backPad,
        contrastBackingPaint,
      )

      trackPaint.color = Color.argb((74 * trackVisibility).toInt(), 148, 163, 184)
      canvas.drawRoundRect(trackRect, halfBar, halfBar, trackPaint)
    }

    if (barMorphAlpha > 0.01f) {
      val pulseAlpha = (0.52f + 0.48f * pulsePhase) * barMorphAlpha
      val baseHaloSpread = lerp(dp(11f), dp(7f) + barThickness * 0.42f, clampedM.coerceIn(0f, 1f))
      val outerSpread = baseHaloSpread * (0.85f + 0.45f * pulsePhase)

      glowRect.set(
        shapeRect.left - outerSpread,
        shapeRect.top - outerSpread * lerp(1f, 0.45f, clampedM.coerceIn(0f, 1f)),
        shapeRect.right + outerSpread,
        shapeRect.bottom + outerSpread * lerp(1f, 0.45f, clampedM.coerceIn(0f, 1f)),
      )
      glowOuterPaint.shader =
        LinearGradient(
          glowRect.centerX(),
          glowRect.top,
          glowRect.centerX(),
          glowRect.bottom,
          withAlpha(colors.topColor, (96 * pulseAlpha).toInt()),
          withAlpha(colors.bottomColor, (74 * pulseAlpha).toInt()),
          Shader.TileMode.CLAMP,
        )
      val outerRadius = min(glowRect.width(), glowRect.height()) / 2f
      canvas.drawRoundRect(glowRect, outerRadius, outerRadius, glowOuterPaint)

      val midSpread = outerSpread * 0.48f
      glowRect.set(
        shapeRect.left - midSpread,
        shapeRect.top - midSpread * lerp(1f, 0.35f, clampedM.coerceIn(0f, 1f)),
        shapeRect.right + midSpread,
        shapeRect.bottom + midSpread * lerp(1f, 0.35f, clampedM.coerceIn(0f, 1f)),
      )
      glowMidPaint.shader =
        LinearGradient(
          glowRect.centerX(),
          glowRect.top,
          glowRect.centerX(),
          glowRect.bottom,
          withAlpha(colors.topColor, (165 * pulseAlpha).toInt()),
          withAlpha(colors.bottomColor, (140 * pulseAlpha).toInt()),
          Shader.TileMode.CLAMP,
        )
      val midRadius = min(glowRect.width(), glowRect.height()) / 2f
      canvas.drawRoundRect(glowRect, midRadius, midRadius, glowMidPaint)

      corePaint.shader =
        LinearGradient(
          shapeRect.centerX(),
          shapeRect.top,
          shapeRect.centerX(),
          shapeRect.bottom,
          withAlpha(colors.topColor, (255 * barMorphAlpha).toInt()),
          withAlpha(colors.bottomColor, (255 * barMorphAlpha).toInt()),
          Shader.TileMode.CLAMP,
        )
      canvas.drawRoundRect(shapeRect, curCornerRadius, curCornerRadius, corePaint)

      val beaconX = shapeRect.centerX()
      val beaconY =
        lerp(shapeRect.centerY(), shapeRect.top + curCornerRadius * 0.55f, clampedM.coerceIn(0f, 1f))
      val beaconR = curWidth * (0.95f + 0.45f * pulsePhase)
      glowOuterPaint.shader =
        RadialGradient(
          beaconX,
          beaconY,
          beaconR.coerceAtLeast(dp(4f)),
          intArrayOf(
            Color.argb((240 * pulseAlpha).toInt(), 255, 255, 255),
            withAlpha(colors.topColor, (185 * pulseAlpha).toInt()),
            Color.TRANSPARENT,
          ),
          floatArrayOf(0f, 0.45f, 1f),
          Shader.TileMode.CLAMP,
        )
      canvas.drawCircle(beaconX, beaconY, beaconR.coerceAtLeast(dp(4f)), glowOuterPaint)
    }

    if (styleOverlayAlpha > 0.01f) {
      bubblePainter.drawCollapsedBubble(
        canvas = canvas,
        cx = orbCx,
        cy = orbCy,
        coreRadius = orbDiameter / 2f,
        primaryColor = colors.topColor,
        secondaryColor = colors.bottomColor,
        pulsePhase = pulsePhase,
        style = settings.bubbleStyle,
        progressFraction = dayProgress.remainingFraction,
        alphaScale = styleOverlayAlpha,
      )
    }

    if (timeRevealProgress > 0.02f) {
      drawFloatingLuminescentText(canvas, w, h, barCx, barThickness, colors)
    }
  }

  private fun drawFloatingLuminescentText(
    canvas: Canvas,
    w: Float,
    h: Float,
    barCx: Float,
    barThickness: Float,
    colors: ResolvedGlowColors,
  ) {
    val alpha = timeRevealProgress.coerceIn(0f, 1f)
    val pulseGlow = 0.72f + 0.28f * pulsePhase
    val gap = dp(14f) + barThickness * 0.5f

    val textAlign = if (expandToLeft) Paint.Align.RIGHT else Paint.Align.LEFT
    val anchorX =
      if (expandToLeft) {
        (barCx - gap + dp(8f) * (1f - alpha)).coerceAtLeast(dp(8f))
      } else {
        (barCx + gap - dp(8f) * (1f - alpha)).coerceAtMost(w - dp(8f))
      }

    val centerY = h / 2f
    val hmsY = centerY - dp(3f)
    val elapsedY = centerY + dp(17f)

    val hmsText = dayProgress.formattedHms
    val elapsedText =
      context.getString(R.string.overlay_elapsed_pct_format, dayProgress.formattedElapsedPercent)

    drawGlowingTextLine(
      canvas = canvas,
      text = hmsText,
      x = anchorX,
      y = hmsY,
      textSizePx = dp(21f),
      typeface = monoTypeface,
      align = textAlign,
      coreColor = Color.argb((255 * alpha).toInt(), 248, 250, 252),
      glowColor = colors.topColor,
      glowAlpha = alpha * pulseGlow,
    )

    drawGlowingTextLine(
      canvas = canvas,
      text = elapsedText,
      x = anchorX,
      y = elapsedY,
      textSizePx = dp(12f),
      typeface = displayTypeface,
      align = textAlign,
      coreColor = withAlpha(colors.accentTextColor, (245 * alpha).toInt()),
      glowColor = colors.bottomColor,
      glowAlpha = alpha * pulseGlow,
    )

    textCorePaint.typeface = monoTypeface
    textCorePaint.textSize = dp(21f)
    val hmsWidth = textCorePaint.measureText(hmsText)
    textCorePaint.typeface = displayTypeface
    textCorePaint.textSize = dp(12f)
    val elapsedWidth = textCorePaint.measureText(elapsedText)
    val maxTextWidth = maxOf(dp(104f), hmsWidth, elapsedWidth)

    if (expandToLeft) {
      timeHitRect.set(
        (anchorX - maxTextWidth - dp(10f)).coerceAtLeast(0f),
        hmsY - dp(26f),
        anchorX + dp(6f),
        elapsedY + dp(12f),
      )
    } else {
      timeHitRect.set(
        anchorX - dp(6f),
        hmsY - dp(26f),
        (anchorX + maxTextWidth + dp(10f)).coerceAtMost(w),
        elapsedY + dp(12f),
      )
    }
  }

  private fun drawGlowingTextLine(
    canvas: Canvas,
    text: String,
    x: Float,
    y: Float,
    textSizePx: Float,
    typeface: Typeface,
    align: Paint.Align,
    coreColor: Int,
    glowColor: Int,
    glowAlpha: Float,
  ) {
    textShadowPaint.typeface = typeface
    textShadowPaint.textSize = textSizePx
    textShadowPaint.textAlign = align
    textShadowPaint.color = Color.argb((185 * glowAlpha).toInt(), 7, 11, 23)
    textShadowPaint.setShadowLayer(
      dp(4f),
      0f,
      dp(1f),
      Color.argb((210 * glowAlpha).toInt(), 7, 11, 23),
    )
    canvas.drawText(text, x, y, textShadowPaint)

    textGlowPaint.typeface = typeface
    textGlowPaint.textSize = textSizePx
    textGlowPaint.textAlign = align
    textGlowPaint.color = withAlpha(glowColor, (150 * glowAlpha).toInt())
    textGlowPaint.setShadowLayer(
      dp(10f + 4f * pulsePhase),
      0f,
      0f,
      withAlpha(glowColor, (220 * glowAlpha).toInt()),
    )
    canvas.drawText(text, x, y, textGlowPaint)

    textCorePaint.typeface = typeface
    textCorePaint.textSize = textSizePx
    textCorePaint.textAlign = align
    textCorePaint.color = coreColor
    textCorePaint.setShadowLayer(dp(4f), 0f, 0f, withAlpha(glowColor, (165 * glowAlpha).toInt()))
    canvas.drawText(text, x, y, textCorePaint)
  }

  @SuppressLint("ClickableViewAccessibility")
  override fun onTouchEvent(event: MotionEvent): Boolean {
    when (event.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        downRawX = event.rawX
        downRawY = event.rawY
        lastRawX = event.rawX
        lastRawY = event.rawY
        isDragging = false
        return true
      }

      MotionEvent.ACTION_MOVE -> {
        val dist = hypot((event.rawX - downRawX).toDouble(), (event.rawY - downRawY).toDouble())
        if (!isDragging && dist > touchSlop) {
          isDragging = true
        }
        if (isDragging) {
          val deltaX = (event.rawX - lastRawX).toInt()
          val deltaY = (event.rawY - lastRawY).toInt()
          if (deltaX != 0 || deltaY != 0) {
            onGroupDrag(deltaX, deltaY)
            lastRawX = event.rawX
            lastRawY = event.rawY
          }
        }
        return true
      }

      MotionEvent.ACTION_UP -> {
        if (isDragging) {
          onDragFinished()
          isDragging = false
        } else {
          handleTap(event.x, event.y)
        }
        return true
      }

      MotionEvent.ACTION_CANCEL -> {
        if (isDragging) {
          onDragFinished()
          isDragging = false
        }
        return true
      }
    }
    return super.onTouchEvent(event)
  }

  private fun handleTap(x: Float, y: Float) {
    when (currentStage) {
      OverlayStage.ENERGY_ORB -> setStage(OverlayStage.VERTICAL_BAR)
      OverlayStage.VERTICAL_BAR -> setStage(OverlayStage.BAR_WITH_TIME)
      OverlayStage.BAR_WITH_TIME -> {
        if (timeHitRect.contains(x, y)) {
          setStage(OverlayStage.VERTICAL_BAR)
        } else {
          setStage(OverlayStage.ENERGY_ORB)
        }
      }
    }
  }

  private data class ResolvedGlowColors(
    val topColor: Int,
    val bottomColor: Int,
    val accentTextColor: Int,
  )

  private fun resolveColors(pulse: Float): ResolvedGlowColors {
    val primary = settings.primaryColorArgb
    val secondary = settings.secondaryColorArgb
    return when (settings.designMode) {
      GlowDesignMode.SOLID ->
        ResolvedGlowColors(
          topColor = primary,
          bottomColor = primary,
          accentTextColor = primary,
        )
      GlowDesignMode.GRADIENT ->
        ResolvedGlowColors(
          topColor = primary,
          bottomColor = secondary,
          accentTextColor = secondary,
        )
      GlowDesignMode.DUAL_PULSE -> {
        val wave = (0.5f + 0.5f * sin((pulse - 0.5f) * PI)).toFloat().coerceIn(0f, 1f)
        val top = lerpColor(primary, secondary, wave)
        val bottom = lerpColor(secondary, primary, wave)
        ResolvedGlowColors(
          topColor = top,
          bottomColor = bottom,
          accentTextColor = top,
        )
      }
    }
  }

  private fun lerpColor(startColor: Int, endColor: Int, fraction: Float): Int {
    val f = fraction.coerceIn(0f, 1f)
    val a = (Color.alpha(startColor) + (Color.alpha(endColor) - Color.alpha(startColor)) * f).toInt()
    val r = (Color.red(startColor) + (Color.red(endColor) - Color.red(startColor)) * f).toInt()
    val g = (Color.green(startColor) + (Color.green(endColor) - Color.green(startColor)) * f).toInt()
    val b = (Color.blue(startColor) + (Color.blue(endColor) - Color.blue(startColor)) * f).toInt()
    return Color.argb(a, r, g, b)
  }

  private fun lerp(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction

  private fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

  private fun dp(value: Float): Float = value * density
}
