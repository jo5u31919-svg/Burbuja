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
    absorptionPhase: Float = pulsePhase,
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
      BubbleVisualStyle.BLACK_HOLE ->
        drawBlackHole(
          canvas = canvas,
          cx = cx,
          cy = cy,
          coreRadius = coreRadius,
          primaryColor = primaryColor,
          secondaryColor = secondaryColor,
          pulsePhase = pulsePhase,
          absorptionPhase = absorptionPhase,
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

    val innerOrbitR = coreRadius * (0.94f + 0.06f * pulsePhase)
    strokePaint.shader = null
    strokePaint.strokeWidth = dp(1.6f)
    strokePaint.color = withAlpha(primaryColor, ((130 + 120 * pulsePhase) * alphaScale).toInt())
    canvas.drawCircle(cx, cy, innerOrbitR, strokePaint)

    val outerOrbitR = coreRadius * (1.36f + 0.08f * altPhase)
    strokePaint.strokeWidth = dp(1.25f)
    strokePaint.color = withAlpha(secondaryColor, ((115 + 135 * altPhase) * alphaScale).toInt())
    canvas.drawCircle(cx, cy, outerOrbitR, strokePaint)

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

    val arcR = coreRadius * 1.2f
    strokePaint.shader = null
    strokePaint.strokeWidth = dp(2.2f)
    strokePaint.color = Color.argb((76 * alphaScale).toInt(), 148, 163, 184)
    canvas.drawCircle(cx, cy, arcR, strokePaint)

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

    val tipRad = (-90f + sweepAngle) * PI / 180.0
    dotPaint.color = Color.argb((245 * alphaScale).toInt(), 255, 255, 255)
    canvas.drawCircle(
      cx + (arcR * cos(tipRad)).toFloat(),
      cy + (arcR * sin(tipRad)).toFloat(),
      dp(2.1f),
      dotPaint,
    )
  }

  private fun drawBlackHole(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    coreRadius: Float,
    primaryColor: Int,
    secondaryColor: Int,
    pulsePhase: Float,
    absorptionPhase: Float,
    alphaScale: Float,
  ) {
    val flow = absorptionPhase.coerceIn(0f, 1f)
    val softPulse = 0.7f + 0.3f * pulsePhase
    val horizonR = coreRadius * 0.92f
    val voidR = coreRadius * (0.83f - 0.02f * pulsePhase)

    // Soft nocturnal gravitational aura around the horizon
    val outerAuraR = coreRadius * (1.92f + 0.14f * pulsePhase)
    glowPaint.shader =
      RadialGradient(
        cx,
        cy,
        outerAuraR,
        intArrayOf(
          Color.TRANSPARENT,
          withAlpha(primaryColor, (148 * softPulse * alphaScale).toInt()),
          withAlpha(secondaryColor, (72 * softPulse * alphaScale).toInt()),
          Color.TRANSPARENT,
        ),
        floatArrayOf(0.38f, 0.54f, 0.76f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, outerAuraR, glowPaint)

    // Contracting curved light streams pulled inward toward the event horizon
    for (i in 0 until 3) {
      val phase = (flow + i / 3f) % 1f
      val easeIn = phase * phase
      val streamAlpha = sin(PI * phase).toFloat().coerceIn(0f, 1f) * alphaScale
      if (streamAlpha <= 0.02f) continue

      val streamR = coreRadius * (1.84f - 0.88f * easeIn)
      val startAngle = i * 120f + phase * 145f
      val sweepAngle = 44f + 22f * (1f - phase)
      val streamColor = if (i % 2 == 0) primaryColor else secondaryColor

      arcBounds.set(cx - streamR, cy - streamR, cx + streamR, cy + streamR)
      arcGlowPaint.shader = null
      arcGlowPaint.strokeWidth = (coreRadius * 0.22f).coerceAtLeast(dp(1.8f))
      arcGlowPaint.color = withAlpha(streamColor, (96 * streamAlpha).toInt())
      canvas.drawArc(arcBounds, startAngle, sweepAngle, false, arcGlowPaint)

      arcPaint.shader = null
      arcPaint.strokeWidth = (coreRadius * 0.095f).coerceAtLeast(dp(0.95f))
      arcPaint.color = withAlpha(streamColor, (215 * streamAlpha).toInt())
      canvas.drawArc(arcBounds, startAngle, sweepAngle, false, arcPaint)
    }

    // Absorbed light particles spiraling inward from outer halo to the event horizon
    for (k in 0 until 6) {
      val phase = (flow + k / 6f) % 1f
      val partAlpha = sin(PI * phase).toFloat().coerceIn(0f, 1f) * alphaScale
      if (partAlpha <= 0.02f) continue

      val particleR = coreRadius * (1.9f - 0.94f * phase * phase)
      val theta = (k * 60.0 + phase * 118.0) * PI / 180.0
      val px = cx + (particleR * cos(theta)).toFloat()
      val py = cy + (particleR * sin(theta)).toFloat()
      val pColor = if (k % 2 == 0) primaryColor else secondaryColor
      val pRadius = (coreRadius * 0.095f * (1f - 0.3f * phase)).coerceAtLeast(dp(0.85f))

      val trailPhase = (phase - 0.07f).coerceAtLeast(0f)
      val trailR = coreRadius * (1.9f - 0.94f * trailPhase * trailPhase)
      val trailTheta = (k * 60.0 + trailPhase * 118.0) * PI / 180.0
      dotPaint.color = withAlpha(pColor, (125 * partAlpha).toInt())
      canvas.drawCircle(
        cx + (trailR * cos(trailTheta)).toFloat(),
        cy + (trailR * sin(trailTheta)).toFloat(),
        pRadius * 0.72f,
        dotPaint,
      )

      dotPaint.color = withAlpha(pColor, (220 * partAlpha).toInt())
      canvas.drawCircle(px, py, pRadius * 1.35f, dotPaint)
      dotPaint.color = Color.argb((235 * partAlpha).toInt(), 255, 255, 255)
      canvas.drawCircle(px, py, pRadius * 0.7f, dotPaint)
    }

    // Intense glowing event horizon ring
    strokePaint.shader =
      LinearGradient(
        cx - horizonR,
        cy - horizonR,
        cx + horizonR,
        cy + horizonR,
        withAlpha(primaryColor, (145 * softPulse * alphaScale).toInt()),
        withAlpha(secondaryColor, (145 * softPulse * alphaScale).toInt()),
        Shader.TileMode.CLAMP,
      )
    strokePaint.strokeWidth = (coreRadius * 0.27f).coerceAtLeast(dp(2.1f))
    canvas.drawCircle(cx, cy, horizonR, strokePaint)

    strokePaint.shader =
      LinearGradient(
        cx - horizonR,
        cy - horizonR,
        cx + horizonR,
        cy + horizonR,
        withAlpha(primaryColor, (255 * alphaScale).toInt()),
        withAlpha(secondaryColor, (255 * alphaScale).toInt()),
        Shader.TileMode.CLAMP,
      )
    strokePaint.strokeWidth = (coreRadius * 0.13f).coerceAtLeast(dp(1.25f))
    canvas.drawCircle(cx, cy, horizonR, strokePaint)

    // Fine bright photon rim hugging the edge of the void
    strokePaint.shader = null
    strokePaint.strokeWidth = (coreRadius * 0.065f).coerceAtLeast(dp(0.75f))
    strokePaint.color = withAlpha(Color.WHITE, ((145 + 90 * pulsePhase) * alphaScale).toInt())
    canvas.drawCircle(cx, cy, voidR + strokePaint.strokeWidth * 0.5f, strokePaint)

    // Deep abyssal black core representing the singularity void
    corePaint.shader =
      RadialGradient(
        cx,
        cy,
        voidR,
        intArrayOf(
          Color.argb((255 * alphaScale).toInt(), 0, 0, 0),
          Color.argb((255 * alphaScale).toInt(), 2, 3, 9),
          Color.argb((255 * alphaScale).toInt(), 5, 8, 18),
        ),
        floatArrayOf(0f, 0.82f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, voidR, corePaint)
  }

  private fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

  private fun dp(value: Float): Float = value * density
}
