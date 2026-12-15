package com.example.overlay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.GlowDesignMode
import com.example.data.OverlaySettings
import com.example.domain.DayProgress
import com.example.domain.DayProgressCalculator
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

enum class OverlayStage {
  ENERGY_ORB,
  FLOATING_TIME,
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
  private var pulsePhase: Float = 0.5f
  private var absorptionPhase: Float = 0f
  private var timeRevealProgress: Float = 0f

  private val monoTypeface: Typeface =
    ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
  private val displayTypeface: Typeface =
    ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD

  private val textShadowPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL_AND_STROKE
      strokeWidth = dp(2.2f)
    }
  private val textGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val textCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

  private var downRawX = 0f
  private var downRawY = 0f
  private var lastRawX = 0f
  private var lastRawY = 0f
  private var isDragging = false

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

  private val absorptionAnimator =
    ValueAnimator.ofFloat(0f, 1f).apply {
      duration = 2600L
      repeatCount = ValueAnimator.INFINITE
      repeatMode = ValueAnimator.RESTART
      interpolator = LinearInterpolator()
      addUpdateListener { animator ->
        absorptionPhase = animator.animatedValue as Float
        invalidate()
      }
    }

  private var timeRevealAnimator: ValueAnimator? = null

  init {
    contentDescription = context.getString(R.string.overlay_cd_bubble)
    isClickable = true
    isFocusable = false
    pulseAnimator.start()
    absorptionAnimator.start()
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
    val sizeChanged = settings.bubbleSizeDp != newSettings.bubbleSizeDp
    settings = newSettings
    if (sizeChanged) {
      val oldW = width
      val oldH = height
      val newW = currentWindowWidthPx()
      val newH = currentWindowHeightPx()
      val xShift = if (expandToLeft && oldW > 0) oldW - newW else 0
      val yShift = if (oldH > 0) (oldH - newH) / 2 else 0
      requestLayout()
      onWindowBoundsUpdateNeeded(newW, newH, xShift, yShift)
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
      if (absorptionAnimator.isPaused) {
        absorptionAnimator.resume()
      } else if (!absorptionAnimator.isRunning) {
        absorptionAnimator.start()
      }
    } else {
      if (pulseAnimator.isRunning && !pulseAnimator.isPaused) {
        pulseAnimator.pause()
      }
      if (absorptionAnimator.isRunning && !absorptionAnimator.isPaused) {
        absorptionAnimator.pause()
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
      requestLayout()
      onWindowBoundsUpdateNeeded(newW, newH, xShift, yShift)
    }

    val targetTimeReveal = if (targetStage == OverlayStage.FLOATING_TIME) 1f else 0f
    timeRevealAnimator?.cancel()
    timeRevealAnimator =
      ValueAnimator.ofFloat(timeRevealProgress, targetTimeReveal).apply {
        duration = if (collapsingToOrb) 210L else 260L
        interpolator = easeOutInterpolator
        addUpdateListener {
          timeRevealProgress = it.animatedValue as Float
          invalidate()
        }
        addListener(
          object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
              if (currentStage == OverlayStage.ENERGY_ORB) {
                val preShrinkW = currentWindowWidthPx()
                val preShrinkH = currentWindowHeightPx()
                useCompactOrbBounds = true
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

    invalidate()
  }

  override fun onDetachedFromWindow() {
    pulseAnimator.cancel()
    absorptionAnimator.cancel()
    timeRevealAnimator?.cancel()
    super.onDetachedFromWindow()
  }

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    setMeasuredDimension(currentWindowWidthPx(), currentWindowHeightPx())
  }

  fun orbSizePx(): Int = dp(settings.bubbleSizeDp).toInt().coerceAtLeast(dp(36f).toInt())

  fun currentWindowWidthPx(): Int {
    val orbSize = orbSizePx()
    if (currentStage == OverlayStage.ENERGY_ORB && useCompactOrbBounds) {
      return orbSize
    }
    return orbSize + dp(156f).toInt()
  }

  fun currentWindowHeightPx(): Int {
    val orbSize = orbSizePx()
    if (currentStage == OverlayStage.ENERGY_ORB && useCompactOrbBounds) {
      return orbSize
    }
    return max(orbSize, dp(72f).toInt())
  }

  override fun onDraw(canvas: Canvas) {
    super.onDraw(canvas)
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0f || h <= 0f) return

    val colors = resolveColors(pulsePhase)
    val orbWindowSize = orbSizePx().toFloat()
    val coreRadius = dp(settings.bubbleSizeDp * 0.21f)
    val orbCx = if (expandToLeft) w - orbWindowSize / 2f else orbWindowSize / 2f
    val orbCy = h / 2f

    bubblePainter.drawCollapsedBubble(
      canvas = canvas,
      cx = orbCx,
      cy = orbCy,
      coreRadius = coreRadius,
      primaryColor = colors.topColor,
      secondaryColor = colors.bottomColor,
      pulsePhase = pulsePhase,
      style = settings.bubbleStyle,
      progressFraction = dayProgress.remainingFraction,
      alphaScale = 1f,
      absorptionPhase = absorptionPhase,
    )

    if (timeRevealProgress > 0.02f) {
      drawFloatingLuminescentText(canvas, w, h, orbCx, orbWindowSize, colors)
    }
  }

  private fun drawFloatingLuminescentText(
    canvas: Canvas,
    w: Float,
    h: Float,
    orbCx: Float,
    orbWindowSize: Float,
    colors: ResolvedGlowColors,
  ) {
    val alpha = timeRevealProgress.coerceIn(0f, 1f)
    val pulseGlow = 0.72f + 0.28f * pulsePhase
    val gap = orbWindowSize * 0.5f + dp(10f)

    val textAlign = if (expandToLeft) Paint.Align.RIGHT else Paint.Align.LEFT
    val anchorX =
      if (expandToLeft) {
        (orbCx - gap + dp(12f) * (1f - alpha)).coerceAtLeast(dp(8f))
      } else {
        (orbCx + gap - dp(12f) * (1f - alpha)).coerceAtMost(w - dp(8f))
      }

    val centerY = h / 2f
    val hmsY = centerY - dp(2f)
    val remainingY = centerY + dp(18f)

    val hmsText = dayProgress.formattedHms
    val remainingText =
      context.getString(R.string.overlay_remaining_pct_format, dayProgress.formattedRemainingPercent)

    drawGlowingTextLine(
      canvas = canvas,
      text = hmsText,
      x = anchorX,
      y = hmsY,
      textSizePx = dp(22f),
      typeface = monoTypeface,
      align = textAlign,
      coreColor = Color.argb((255 * alpha).toInt(), 248, 250, 252),
      glowColor = colors.topColor,
      glowAlpha = alpha * pulseGlow,
    )

    drawGlowingTextLine(
      canvas = canvas,
      text = remainingText,
      x = anchorX,
      y = remainingY,
      textSizePx = dp(12.5f),
      typeface = displayTypeface,
      align = textAlign,
      coreColor = withAlpha(colors.accentTextColor, (245 * alpha).toInt()),
      glowColor = colors.bottomColor,
      glowAlpha = alpha * pulseGlow,
    )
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
          handleTap()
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

  private fun handleTap() {
    when (currentStage) {
      OverlayStage.ENERGY_ORB -> setStage(OverlayStage.FLOATING_TIME)
      OverlayStage.FLOATING_TIME -> setStage(OverlayStage.ENERGY_ORB)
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

  private fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

  private fun dp(value: Float): Float = value * density
}
