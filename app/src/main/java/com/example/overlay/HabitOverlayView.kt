package com.example.overlay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.BubbleVisualStyle
import com.example.data.habits.HabitEntity
import com.example.habits.HabitStreakCalculator
import java.util.Calendar
import kotlin.math.hypot
import kotlin.math.min

enum class HabitOverlayStage {
  HABIT_ORB,
  HABIT_EXPANDED,
  HABIT_COMPLETING,
}

@SuppressLint("ViewConstructor")
class HabitOverlayView(
  context: Context,
  private val onGroupDrag: (deltaX: Int, deltaY: Int) -> Unit,
  private val onDragFinished: () -> Unit,
  private val onActiveStateChanged: (isActive: Boolean) -> Unit,
  private val onCompleteRequested: (habitId: Long) -> Unit,
  private val onSnoozeRequested: (habitId: Long, minutes: Int) -> Unit,
  private val onDismissFinished: () -> Unit,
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

  private var habit: HabitEntity? = null
  private var expandToLeft: Boolean = true
  private var bubbleStyle: BubbleVisualStyle = BubbleVisualStyle.CLASSIC_CORE

  var currentStage: HabitOverlayStage = HabitOverlayStage.HABIT_ORB
    private set

  private var showSnoozeChoices: Boolean = false
  private var useCompactOrbBounds: Boolean = true
  private var pulsePhase: Float = 0.5f
  private var absorptionPhase: Float = 0f
  private var expandProgress: Float = 0f
  private var completionProgress: Float = 0f

  private val displayTypeface: Typeface =
    ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
  private val bodyTypeface: Typeface =
    ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF

  private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val ringPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = dp(1.5f)
    }
  private val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val cardBorderPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = dp(1.3f)
    }
  private val headerPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = displayTypeface
      textSize = dp(10.5f)
    }
  private val streakPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = displayTypeface
      textSize = dp(10.5f)
      textAlign = Paint.Align.RIGHT
    }
  private val titlePaint =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = displayTypeface
      color = Color.WHITE
      textSize = dp(15.5f)
    }
  private val notePaint =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = bodyTypeface
      color = Color.rgb(203, 213, 225)
      textSize = dp(12.5f)
    }
  private val btnBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val btnBorderPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = dp(1f)
    }
  private val btnTextPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = displayTypeface
      textSize = dp(12.5f)
      textAlign = Paint.Align.CENTER
    }
  private val checkPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
      strokeWidth = dp(3.5f)
      color = Color.WHITE
    }

  private val cardRect = RectF()
  private val leftBtnRect = RectF()
  private val rightBtnRect = RectF()
  private val checkPath = Path()

  private var downRawX = 0f
  private var downRawY = 0f
  private var lastRawX = 0f
  private var lastRawY = 0f
  private var isDragging = false

  private val easeOutInterpolator = PathInterpolator(0.2f, 0f, 0f, 1f)

  private val pulseAnimator =
    ValueAnimator.ofFloat(0f, 1f).apply {
      duration = 1550L
      repeatCount = ValueAnimator.INFINITE
      repeatMode = ValueAnimator.REVERSE
      interpolator = AccelerateDecelerateInterpolator()
      addUpdateListener {
        pulsePhase = it.animatedValue as Float
        invalidate()
      }
    }

  private val absorptionAnimator =
    ValueAnimator.ofFloat(0f, 1f).apply {
      duration = 2400L
      repeatCount = ValueAnimator.INFINITE
      repeatMode = ValueAnimator.RESTART
      interpolator = LinearInterpolator()
      addUpdateListener {
        absorptionPhase = it.animatedValue as Float
        invalidate()
      }
    }

  private var expandAnimator: ValueAnimator? = null
  private var completionAnimator: ValueAnimator? = null

  init {
    contentDescription = context.getString(R.string.habit_overlay_cd)
    isClickable = true
    isFocusable = false
    pulseAnimator.start()
    absorptionAnimator.start()
  }

  fun setHabit(newHabit: HabitEntity) {
    habit = newHabit
    showSnoozeChoices = false
    if (currentStage == HabitOverlayStage.HABIT_COMPLETING) {
      currentStage = HabitOverlayStage.HABIT_ORB
      useCompactOrbBounds = true
      expandProgress = 0f
      completionProgress = 0f
    }
    requestLayout()
    invalidate()
  }

  fun updateBubbleStyle(style: BubbleVisualStyle) {
    if (bubbleStyle != style) {
      bubbleStyle = style
      invalidate()
    }
  }

  fun currentBubbleStyle(): BubbleVisualStyle = bubbleStyle

  fun updateExpandSide(toLeft: Boolean) {
    if (expandToLeft != toLeft) {
      expandToLeft = toLeft
      invalidate()
    }
  }

  fun setPulseEnabled(enabled: Boolean) {
    if (enabled) {
      if (pulseAnimator.isPaused) pulseAnimator.resume()
      else if (!pulseAnimator.isRunning) pulseAnimator.start()
      if (absorptionAnimator.isPaused) absorptionAnimator.resume()
      else if (!absorptionAnimator.isRunning) absorptionAnimator.start()
    } else {
      if (pulseAnimator.isRunning && !pulseAnimator.isPaused) pulseAnimator.pause()
      if (absorptionAnimator.isRunning && !absorptionAnimator.isPaused) absorptionAnimator.pause()
    }
  }

  fun expandNote() {
    if (currentStage != HabitOverlayStage.HABIT_ORB) return
    onActiveStateChanged(true)
    val oldW = currentWindowWidthPx()
    val oldH = currentWindowHeightPx()
    currentStage = HabitOverlayStage.HABIT_EXPANDED
    useCompactOrbBounds = false
    showSnoozeChoices = false
    val newW = currentWindowWidthPx()
    val newH = currentWindowHeightPx()
    val xShift = if (expandToLeft) oldW - newW else 0
    val yShift = (oldH - newH) / 2
    requestLayout()
    onWindowBoundsUpdateNeeded(newW, newH, xShift, yShift)

    expandAnimator?.cancel()
    expandAnimator =
      ValueAnimator.ofFloat(expandProgress, 1f).apply {
        duration = 260L
        interpolator = easeOutInterpolator
        addUpdateListener {
          expandProgress = it.animatedValue as Float
          invalidate()
        }
        start()
      }
  }

  fun collapseToOrb() {
    if (currentStage != HabitOverlayStage.HABIT_EXPANDED) return
    currentStage = HabitOverlayStage.HABIT_ORB
    showSnoozeChoices = false

    expandAnimator?.cancel()
    expandAnimator =
      ValueAnimator.ofFloat(expandProgress, 0f).apply {
        duration = 220L
        interpolator = easeOutInterpolator
        addUpdateListener {
          expandProgress = it.animatedValue as Float
          invalidate()
        }
        addListener(
          object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
              if (currentStage == HabitOverlayStage.HABIT_ORB) {
                val preW = currentWindowWidthPx()
                val preH = currentWindowHeightPx()
                useCompactOrbBounds = true
                val orbW = currentWindowWidthPx()
                val orbH = currentWindowHeightPx()
                val xShift = if (expandToLeft) preW - orbW else 0
                val yShift = (preH - orbH) / 2
                requestLayout()
                onWindowBoundsUpdateNeeded(orbW, orbH, xShift, yShift)
                onActiveStateChanged(false)
              }
            }
          }
        )
        start()
      }
  }

  fun triggerCompletionAnimation() {
    if (currentStage == HabitOverlayStage.HABIT_COMPLETING) return
    val targetHabit = habit ?: return
    currentStage = HabitOverlayStage.HABIT_COMPLETING
    onCompleteRequested(targetHabit.id)

    completionProgress = 0f
    completionAnimator?.cancel()
    completionAnimator =
      ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 560L
        interpolator = easeOutInterpolator
        addUpdateListener {
          completionProgress = it.animatedValue as Float
          invalidate()
        }
        addListener(
          object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
              onDismissFinished()
            }
          }
        )
        start()
      }
  }

  override fun onDetachedFromWindow() {
    pulseAnimator.cancel()
    absorptionAnimator.cancel()
    expandAnimator?.cancel()
    completionAnimator?.cancel()
    super.onDetachedFromWindow()
  }

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    setMeasuredDimension(currentWindowWidthPx(), currentWindowHeightPx())
  }

  fun orbSizePx(): Int = dp(56f).toInt()

  fun currentWindowWidthPx(): Int =
    if (currentStage == HabitOverlayStage.HABIT_ORB && useCompactOrbBounds) {
      orbSizePx()
    } else {
      dp(256f).toInt()
    }

  fun currentWindowHeightPx(): Int =
    if (currentStage == HabitOverlayStage.HABIT_ORB && useCompactOrbBounds) {
      orbSizePx()
    } else {
      dp(184f).toInt()
    }

  override fun onDraw(canvas: Canvas) {
    super.onDraw(canvas)
    val w = width.toFloat()
    val h = height.toFloat()
    if (w <= 0f || h <= 0f) return

    val colors = resolveHabitColors()

    if (currentStage == HabitOverlayStage.HABIT_COMPLETING) {
      drawCompletionBurst(canvas, w, h, colors.first)
      return
    }

    if (currentStage == HabitOverlayStage.HABIT_ORB && expandProgress < 0.03f) {
      val cx = if (expandToLeft) w - dp(28f) else dp(28f)
      val cy = h / 2f
      bubblePainter.drawCollapsedBubble(
        canvas = canvas,
        cx = cx,
        cy = cy,
        coreRadius = dp(10.5f),
        primaryColor = colors.first,
        secondaryColor = colors.second,
        pulsePhase = pulsePhase,
        style = bubbleStyle,
        progressFraction = computeHabitProximityFraction(habit),
        alphaScale = 1f,
        absorptionPhase = absorptionPhase,
      )
    } else {
      drawExpandedHabitCard(canvas, w, h, colors)
    }
  }

  private fun computeHabitProximityFraction(currentHabit: HabitEntity?): Float {
    val target = currentHabit ?: return 0.5f
    val now = System.currentTimeMillis()
    val snoozed = target.snoozedUntilMillis
    if (snoozed != null && snoozed > now) {
      val remaining = (snoozed - now).toFloat()
      return (1f - remaining / (10f * 60_000f)).coerceIn(0.25f, 1f)
    }
    val cal =
      Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, target.hour)
        set(Calendar.MINUTE, target.minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val diffMillis = cal.timeInMillis - now
    return when {
      diffMillis in (-15 * 60_000L)..0L -> 1f
      diffMillis in 1L..(60 * 60_000L) -> (1f - diffMillis / (60f * 60_000f)).coerceIn(0.25f, 1f)
      else -> 0.22f
    }
  }

  private fun drawExpandedHabitCard(
    canvas: Canvas,
    w: Float,
    h: Float,
    colors: Pair<Int, Int>,
  ) {
    val t = expandProgress.coerceIn(0f, 1f)
    val startSize = dp(20f)
    val startCx = if (expandToLeft) w - dp(28f) else dp(28f)
    val startCy = h / 2f

    if (t < 0.25f) {
      bubblePainter.drawCollapsedBubble(
        canvas = canvas,
        cx = startCx,
        cy = startCy,
        coreRadius = dp(10.5f),
        primaryColor = colors.first,
        secondaryColor = colors.second,
        pulsePhase = pulsePhase,
        style = bubbleStyle,
        progressFraction = computeHabitProximityFraction(habit),
        alphaScale = (1f - t / 0.25f).coerceIn(0f, 1f),
        absorptionPhase = absorptionPhase,
      )
    }

    val targetPad = dp(6f)
    val left = lerp(startCx - startSize / 2f, targetPad, t)
    val top = lerp(startCy - startSize / 2f, targetPad, t)
    val right = lerp(startCx + startSize / 2f, w - targetPad, t)
    val bottom = lerp(startCy + startSize / 2f, h - targetPad, t)
    cardRect.set(left, top, right, bottom)
    val radius = lerp(startSize / 2f, dp(22f), t)

    val glowPad = dp(4f)
    glowPaint.shader =
      LinearGradient(
        cardRect.left,
        cardRect.top,
        cardRect.right,
        cardRect.bottom,
        withAlpha(colors.first, ((55 + 35 * pulsePhase) * t).toInt()),
        withAlpha(colors.second, ((55 + 35 * pulsePhase) * t).toInt()),
        Shader.TileMode.CLAMP,
      )
    canvas.drawRoundRect(
      cardRect.left - glowPad,
      cardRect.top - glowPad,
      cardRect.right + glowPad,
      cardRect.bottom + glowPad,
      radius + glowPad,
      radius + glowPad,
      glowPaint,
    )

    cardBgPaint.color = Color.argb((240 * t).toInt(), 13, 16, 36)
    canvas.drawRoundRect(cardRect, radius, radius, cardBgPaint)

    cardBorderPaint.shader =
      LinearGradient(
        cardRect.left,
        cardRect.top,
        cardRect.right,
        cardRect.bottom,
        withAlpha(colors.first, ((160 + 70 * pulsePhase) * t).toInt()),
        withAlpha(colors.second, ((160 + 70 * pulsePhase) * t).toInt()),
        Shader.TileMode.CLAMP,
      )
    canvas.drawRoundRect(cardRect, radius, radius, cardBorderPaint)

    val contentAlpha = ((t - 0.35f) / 0.65f).coerceIn(0f, 1f)
    if (contentAlpha <= 0.02f) return
    val currentHabit = habit ?: return

    val innerLeft = cardRect.left + dp(16f)
    val innerRight = cardRect.right - dp(16f)
    val innerWidth = (cardRect.width() - dp(32f)).toInt().coerceAtLeast(10)

    headerPaint.color = withAlpha(colors.first, (240 * contentAlpha).toInt())
    canvas.drawText(
      context.getString(R.string.habit_overlay_header_format, currentHabit.formattedHabitTime),
      innerLeft,
      cardRect.top + dp(22f),
      headerPaint,
    )

    val effectiveStreak = HabitStreakCalculator.effectiveCurrentStreak(currentHabit)
    streakPaint.color = withAlpha(colors.second, (240 * contentAlpha).toInt())
    canvas.drawText(
      context.getString(
        R.string.habit_overlay_streak_format,
        effectiveStreak,
        currentHabit.bestStreak,
      ),
      innerRight,
      cardRect.top + dp(22f),
      streakPaint,
    )

    titlePaint.color = Color.argb((255 * contentAlpha).toInt(), 248, 250, 252)
    val titleLayout =
      StaticLayout.Builder.obtain(
          currentHabit.title,
          0,
          currentHabit.title.length,
          titlePaint,
          innerWidth,
        )
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setMaxLines(2)
        .setEllipsize(android.text.TextUtils.TruncateAt.END)
        .build()

    canvas.save()
    canvas.translate(innerLeft, cardRect.top + dp(32f))
    titleLayout.draw(canvas)
    canvas.restore()

    if (currentHabit.note.isNotBlank()) {
      notePaint.color = Color.argb((220 * contentAlpha).toInt(), 203, 213, 225)
      val noteTop = cardRect.top + dp(36f) + titleLayout.height
      val noteLayout =
        StaticLayout.Builder.obtain(
            currentHabit.note,
            0,
            currentHabit.note.length,
            notePaint,
            innerWidth,
          )
          .setAlignment(Layout.Alignment.ALIGN_NORMAL)
          .setMaxLines(2)
          .setEllipsize(android.text.TextUtils.TruncateAt.END)
          .build()

      canvas.save()
      canvas.translate(innerLeft, noteTop)
      noteLayout.draw(canvas)
      canvas.restore()
    }

    val btnTop = cardRect.bottom - dp(50f)
    val btnBottom = cardRect.bottom - dp(12f)
    val gap = dp(8f)
    val btnW = (cardRect.width() - dp(32f) - gap) / 2f

    leftBtnRect.set(innerLeft, btnTop, innerLeft + btnW, btnBottom)
    rightBtnRect.set(leftBtnRect.right + gap, btnTop, innerRight, btnBottom)

    if (!showSnoozeChoices) {
      drawActionButton(
        canvas = canvas,
        rect = leftBtnRect,
        label = context.getString(R.string.habit_action_complete),
        fillColor = Color.argb((68 * contentAlpha).toInt(), 52, 211, 153),
        borderColor = Color.argb((210 * contentAlpha).toInt(), 52, 211, 153),
        textColor = Color.argb((255 * contentAlpha).toInt(), 236, 253, 245),
      )
      drawActionButton(
        canvas = canvas,
        rect = rightBtnRect,
        label = context.getString(R.string.habit_action_snooze),
        fillColor = withAlpha(colors.first, (45 * contentAlpha).toInt()),
        borderColor = withAlpha(colors.first, (195 * contentAlpha).toInt()),
        textColor = Color.argb((255 * contentAlpha).toInt(), 248, 250, 252),
      )
    } else {
      drawActionButton(
        canvas = canvas,
        rect = leftBtnRect,
        label = context.getString(R.string.habit_snooze_5m),
        fillColor = withAlpha(colors.first, (58 * contentAlpha).toInt()),
        borderColor = withAlpha(colors.first, (215 * contentAlpha).toInt()),
        textColor = Color.argb((255 * contentAlpha).toInt(), 248, 250, 252),
      )
      drawActionButton(
        canvas = canvas,
        rect = rightBtnRect,
        label = context.getString(R.string.habit_snooze_10m),
        fillColor = withAlpha(colors.second, (58 * contentAlpha).toInt()),
        borderColor = withAlpha(colors.second, (215 * contentAlpha).toInt()),
        textColor = Color.argb((255 * contentAlpha).toInt(), 248, 250, 252),
      )
    }
  }

  private fun drawActionButton(
    canvas: Canvas,
    rect: RectF,
    label: String,
    fillColor: Int,
    borderColor: Int,
    textColor: Int,
  ) {
    val r = dp(12f)
    btnBgPaint.color = fillColor
    canvas.drawRoundRect(rect, r, r, btnBgPaint)

    btnBorderPaint.color = borderColor
    canvas.drawRoundRect(rect, r, r, btnBorderPaint)

    btnTextPaint.color = textColor
    val baseline = rect.centerY() - (btnTextPaint.descent() + btnTextPaint.ascent()) / 2f
    canvas.drawText(label, rect.centerX(), baseline, btnTextPaint)
  }

  private fun drawCompletionBurst(canvas: Canvas, w: Float, h: Float, baseColor: Int) {
    val p = completionProgress.coerceIn(0f, 1f)
    val cx = w / 2f
    val cy = h / 2f
    val emerald = Color.rgb(52, 211, 153)
    val fadeOut = (1f - ((p - 0.55f) / 0.45f).coerceIn(0f, 1f))

    val ringR = lerp(dp(16f), min(w, h) * 0.44f, p)
    glowPaint.shader =
      RadialGradient(
        cx,
        cy,
        ringR.coerceAtLeast(dp(8f)),
        intArrayOf(
          Color.argb((190 * fadeOut).toInt(), 52, 211, 153),
          withAlpha(baseColor, (90 * fadeOut).toInt()),
          Color.TRANSPARENT,
        ),
        floatArrayOf(0f, 0.6f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, ringR, glowPaint)

    ringPaint.color = withAlpha(emerald, (240 * fadeOut).toInt())
    ringPaint.strokeWidth = dp(3f) * (1f - 0.5f * p)
    canvas.drawCircle(cx, cy, ringR * 0.72f, ringPaint)

    val scale = (p / 0.35f).coerceIn(0.4f, 1.15f)
    val checkSize = dp(16f) * scale
    checkPaint.color = Color.argb((255 * fadeOut).toInt(), 255, 255, 255)
    checkPath.reset()
    checkPath.moveTo(cx - checkSize * 0.65f, cy + checkSize * 0.05f)
    checkPath.lineTo(cx - checkSize * 0.15f, cy + checkSize * 0.55f)
    checkPath.lineTo(cx + checkSize * 0.7f, cy - checkSize * 0.45f)
    canvas.drawPath(checkPath, checkPaint)
  }

  @SuppressLint("ClickableViewAccessibility")
  override fun onTouchEvent(event: MotionEvent): Boolean {
    if (currentStage == HabitOverlayStage.HABIT_COMPLETING) return true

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
      HabitOverlayStage.HABIT_ORB -> expandNote()
      HabitOverlayStage.HABIT_EXPANDED -> {
        val pad = dp(6f)
        val hitLeft =
          x >= leftBtnRect.left - pad &&
            x <= leftBtnRect.right + pad &&
            y >= leftBtnRect.top - pad &&
            y <= leftBtnRect.bottom + pad
        val hitRight =
          x >= rightBtnRect.left - pad &&
            x <= rightBtnRect.right + pad &&
            y >= rightBtnRect.top - pad &&
            y <= rightBtnRect.bottom + pad

        val currentHabit = habit ?: return
        when {
          hitLeft && !showSnoozeChoices -> triggerCompletionAnimation()
          hitRight && !showSnoozeChoices -> {
            showSnoozeChoices = true
            invalidate()
          }
          hitLeft && showSnoozeChoices -> onSnoozeRequested(currentHabit.id, 5)
          hitRight && showSnoozeChoices -> onSnoozeRequested(currentHabit.id, 10)
          else -> collapseToOrb()
        }
      }
      HabitOverlayStage.HABIT_COMPLETING -> Unit
    }
  }

  private fun resolveHabitColors(): Pair<Int, Int> {
    val primary = habit?.colorArgb ?: HabitEntity.DEFAULT_HABIT_COLOR_ARGB
    val hsv = FloatArray(3)
    Color.colorToHSV(primary, hsv)
    hsv[0] = (hsv[0] + 28f) % 360f
    hsv[1] = (hsv[1] * 0.92f).coerceIn(0.45f, 1f)
    hsv[2] = (hsv[2] * 1.05f).coerceIn(0.65f, 1f)
    val secondary = Color.HSVToColor(hsv)
    return primary to secondary
  }

  private fun lerp(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction

  private fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

  private fun dp(value: Float): Float = value * density
}
