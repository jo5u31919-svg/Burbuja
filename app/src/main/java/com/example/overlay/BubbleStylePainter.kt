package com.example.overlay

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.BubbleVisualStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class BubbleStylePainter(private val density: Float) {

  private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val glassCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val strokePaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeCap = Paint.Cap.ROUND
    }
  private val arcGlowPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeCap = Paint.Cap.ROUND
    }
  private val arcPaint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeCap = Paint.Cap.ROUND
    }
  private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val arcBounds = RectF()

  fun drawCollapsedBubble(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    coreRadius: Float,
    primaryColor: Int,
    secondaryColor: Int,
    pulsePhase: Float,
    style: BubbleVisualStyle,
    progressFraction: Float,
    alphaScale: Float = 1f,
  ) {
    val a = alphaScale.coerceIn(0f, 1f)
    if (a <= 0.01f) return

    val scrimR = coreRadius * 1.9f
    scrimPaint.shader =
      RadialGradient(
        cx,
        cy,
        scrimR,
        intArrayOf(
          Color.argb((148 * a).toInt(), 7, 11, 23),
          Color.argb((76 * a).toInt(), 7, 11, 23),
          Color.TRANSPARENT,
        ),
        floatArrayOf(0f, 0.65f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, scrimR, scrimPaint)

    when (style) {
      BubbleVisualStyle.CLASSIC_CORE ->
        drawClassicCore(canvas, cx, cy, coreRadius, primaryColor, secondaryColor, pulsePhase, a)
      BubbleVisualStyle.ENERGY_RING ->
        drawEnergyRing(canvas, cx, cy, coreRadius, primaryColor, secondaryColor, pulsePhase, a)
      BubbleVisualStyle.DOUBLE_ORBIT ->
        drawDoubleOrbit(canvas, cx, cy, coreRadius, primaryColor, secondaryColor, pulsePhase, a)
      BubbleVisualStyle.PROGRESS_ARC ->
        drawProgressArc(
          canvas = canvas,
          cx = cx,
          cy = cy,
          coreRadius = coreRadius,
          primaryColor = primaryColor,
          secondaryColor = secondaryColor,
          pulsePhase = pulsePhase,
          progressFraction = progressFraction,
          alphaScale = a,
        )
    }
  }

  private fun drawClassicCore(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    coreRadius: Float,
    primaryColor: Int,
    secondaryColor: Int,
    pulsePhase: Float,
    alphaScale: Float,
  ) {
    val pulseAlpha = (0.48f + 0.52f * pulsePhase) * alphaScale
    val outerR = coreRadius * (1.85f + 0.38f * pulsePhase)
    glowPaint.shader =
      RadialGradient(
        cx,
        cy,
        outerR,
        intArrayOf(
          withAlpha(primaryColor, (190 * pulseAlpha).toInt()),
          withAlpha(secondaryColor, (95 * pulseAlpha).toInt()),
          Color.TRANSPARENT,
        ),
        floatArrayOf(0f, 0.52f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, outerR, glowPaint)

    val coreR = coreRadius * (0.95f + 0.1f * pulsePhase)
    corePaint.shader =
      RadialGradient(
        cx - coreR * 0.25f,
        cy - coreR * 0.25f,
        coreR * 1.25f,
        intArrayOf(
          Color.argb((245 * (0.75f + 0.25f * pulsePhase) * alphaScale).toInt(), 255, 255, 255),
          withAlpha(primaryColor, (255 * alphaScale).toInt()),
          withAlpha(secondaryColor, (255 * alphaScale).toInt()),
        ),
        floatArrayOf(0f, 0.55f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, coreR, corePaint)

    strokePaint.shader = null
    strokePaint.strokeWidth = dp(1.4f)
    strokePaint.color = withAlpha(Color.WHITE, ((130 + 115 * pulsePhase) * alphaScale).toInt())
    canvas.drawCircle(cx, cy, coreR + dp(1.5f), strokePaint)
  }

  private fun drawEnergyRing(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    coreRadius: Float,
    primaryColor: Int,
    secondaryColor: Int,
    pulsePhase: Float,
    alphaScale: Float,
  ) {
    val pulseAlpha = (0.5f + 0.5f * pulsePhase) * alphaScale
    val coronaR = coreRadius * (1.9f + 0.35f * pulsePhase)
    glowPaint.shader =
      RadialGradient(
        cx,
        cy,
        coronaR,
        intArrayOf(
          withAlpha(primaryColor, (35 * pulseAlpha).toInt()),
          withAlpha(primaryColor, (165 * pulseAlpha).toInt()),
          withAlpha(secondaryColor, (75 * pulseAlpha).toInt()),
          Color.TRANSPARENT,
        ),
        floatArrayOf(0f, 0.45f, 0.7f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, coronaR, glowPaint)

    val ringR = coreRadius * 0.96f
    // Translucent glass center with gentle inner pulse
    glassCenterPaint.shader =
      RadialGradient(
        cx,
        cy,
        ringR,
        intArrayOf(
          withAlpha(primaryColor, ((28 + 44 * pulsePhase) * alphaScale).toInt()),
          Color.argb((84 * alphaScale).toInt(), 7, 11, 23),
        ),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, ringR, glassCenterPaint)

    // Outer luminous ring
    strokePaint.strokeWidth = dp(3.1f) * (0.92f + 0.16f * pulsePhase)
    strokePaint.shader =
      LinearGradient(
        cx - ringR,
        cy - ringR,
        cx + ringR,
        cy + ringR,
        withAlpha(primaryColor, (255 * alphaScale).toInt()),
        withAlpha(secondaryColor, (255 * alphaScale).toInt()),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, ringR, strokePaint)

    // White specular energy pulse highlight
    strokePaint.shader = null
    strokePaint.strokeWidth = dp(1.1f)
    strokePaint.color = withAlpha(Color.WHITE, ((140 + 105 * pulsePhase) * alphaScale).toInt())
    canvas.drawCircle(cx, cy, ringR, strokePaint)
  }

  private fun drawDoubleOrbit(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    coreRadius: Float,
    primaryColor: Int,
    secondaryColor: Int,
    pulsePhase: Float,
    alphaScale: Float,
  ) {
    val altPhase = 1f - pulsePhase
    val outerGlowR = coreRadius * (1.85f + 0.25f * pulsePhase)
    glowPaint.shader =
      RadialGradient(
        cx,
        cy,
        outerGlowR,
        intArrayOf(
          withAlpha(primaryColor, (150 * (0.5f + 0.5f * pulsePhase) * alphaScale).toInt()),
          withAlpha(secondaryColor, (85 * (0.4f + 0.6f * altPhase) * alphaScale).toInt()),
          Color.TRANSPARENT,
        ),
        floatArrayOf(0f, 0.5f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, outerGlowR, glowPaint)

    // Bright compact central nucleus
    val innerCoreR = coreRadius * (0.55f + 0.09f * pulsePhase)
    corePaint.shader =
      RadialGradient(
        cx - innerCoreR * 0.2f,
        cy - innerCoreR * 0.2f,
        innerCoreR * 1.2f,
        intArrayOf(
          Color.argb((250 * alphaScale).toInt(), 255, 255, 255),
          withAlpha(primaryColor, (255 * alphaScale).toInt()),
        ),
        floatArrayOf(0f, 0.8f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, innerCoreR, corePaint)

    // Inner orbit ring pulsing with pulsePhase
    val innerOrbitR = coreRadius * (0.94f + 0.06f * pulsePhase)
    strokePaint.shader = null
    strokePaint.strokeWidth = dp(1.6f)
    strokePaint.color = withAlpha(primaryColor, ((130 + 120 * pulsePhase) * alphaScale).toInt())
    canvas.drawCircle(cx, cy, innerOrbitR, strokePaint)

    // Outer thin orbit ring pulsing alternately
    val outerOrbitR = coreRadius * (1.36f + 0.08f * altPhase)
    strokePaint.strokeWidth = dp(1.25f)
    strokePaint.color = withAlpha(secondaryColor, ((115 + 135 * altPhase) * alphaScale).toInt())
    canvas.drawCircle(cx, cy, outerOrbitR, strokePaint)

    // Opposite micro satellite nodes on outer orbit
    val rad = (-35.0 + pulsePhase * 28.0) * PI / 180.0
    val nodeR = dp(2.1f)
    dotPaint.color = withAlpha(Color.WHITE, ((160 + 95 * altPhase) * alphaScale).toInt())
    canvas.drawCircle(
      cx + (outerOrbitR * cos(rad)).toFloat(),
      cy + (outerOrbitR * sin(rad)).toFloat(),
      nodeR,
      dotPaint,
    )
    canvas.drawCircle(
      cx - (outerOrbitR * cos(rad)).toFloat(),
      cy - (outerOrbitR * sin(rad)).toFloat(),
      nodeR,
      dotPaint,
    )
  }

  private fun drawProgressArc(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    coreRadius: Float,
    primaryColor: Int,
    secondaryColor: Int,
    pulsePhase: Float,
    progressFraction: Float,
    alphaScale: Float,
  ) {
    val clampedProgress = progressFraction.coerceIn(0.06f, 1f)
    val pulseAlpha = (0.55f + 0.45f * pulsePhase) * alphaScale
    val outerR = coreRadius * (1.8f + 0.25f * pulsePhase)

    glowPaint.shader =
      RadialGradient(
        cx,
        cy,
        outerR,
        intArrayOf(
          withAlpha(primaryColor, (145 * pulseAlpha).toInt()),
          withAlpha(secondaryColor, (70 * pulseAlpha).toInt()),
          Color.TRANSPARENT,
        ),
        floatArrayOf(0f, 0.55f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, outerR, glowPaint)

    // Central luminous orb
    val centerR = coreRadius * (0.72f + 0.06f * pulsePhase)
    corePaint.shader =
      RadialGradient(
        cx - centerR * 0.2f,
        cy - centerR * 0.2f,
        centerR * 1.2f,
        intArrayOf(
          Color.argb((245 * alphaScale).toInt(), 255, 255, 255),
          withAlpha(primaryColor, (245 * alphaScale).toInt()),
          withAlpha(secondaryColor, (235 * alphaScale).toInt()),
        ),
        floatArrayOf(0f, 0.55f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, centerR, corePaint)

    // Track ring
    val arcR = coreRadius * 1.2f
    strokePaint.shader = null
    strokePaint.strokeWidth = dp(2.2f)
    strokePaint.color = Color.argb((76 * alphaScale).toInt(), 148, 163, 184)
    canvas.drawCircle(cx, cy, arcR, strokePaint)

    // Luminous progress arc
    arcBounds.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR)
    val sweepAngle = 360f * clampedProgress

    arcGlowPaint.strokeWidth = dp(4.8f)
    arcGlowPaint.shader =
      LinearGradient(
        arcBounds.left,
        arcBounds.top,
        arcBounds.right,
        arcBounds.bottom,
        withAlpha(primaryColor, (125 * pulseAlpha).toInt()),
        withAlpha(secondaryColor, (125 * pulseAlpha).toInt()),
        Shader.TileMode.CLAMP,
      )
    canvas.drawArc(arcBounds, -90f, sweepAngle, false, arcGlowPaint)

    arcPaint.strokeWidth = dp(2.4f)
    arcPaint.shader =
      LinearGradient(
        arcBounds.left,
        arcBounds.top,
        arcBounds.right,
        arcBounds.bottom,
        withAlpha(primaryColor, (255 * alphaScale).toInt()),
        withAlpha(secondaryColor, (255 * alphaScale).toInt()),
        Shader.TileMode.CLAMP,
      )
    canvas.drawArc(arcBounds, -90f, sweepAngle, false, arcPaint)

    // Beacon tip dot at end of arc
    val tipRad = (-90f + sweepAngle) * PI / 180.0
    dotPaint.color = Color.argb((245 * alphaScale).toInt(), 255, 255, 255)
    canvas.drawCircle(
      cx + (arcR * cos(tipRad)).toFloat(),
      cy + (arcR * sin(tipRad)).toFloat(),
      dp(2.1f),
      dotPaint,
    )
  }

  private fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

  private fun dp(value: Float): Float = value * density
}
