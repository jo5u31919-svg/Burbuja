package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BubbleVisualStyle
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightOutline
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BubbleStyleSelector(
  selectedStyle: BubbleVisualStyle,
  primaryGlow: Color,
  secondaryGlow: Color,
  pulse: Float,
  progressFraction: Float,
  onSelectStyle: (BubbleVisualStyle) -> Unit,
  modifier: Modifier = Modifier,
  absorptionPhase: Float = pulse,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = stringResource(R.string.bubble_style_label),
      style = MaterialTheme.typography.bodyMedium,
      color = TextMuted,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      BubbleStyleOptionTile(
        label = stringResource(R.string.bubble_style_classic),
        style = BubbleVisualStyle.CLASSIC_CORE,
        selected = selectedStyle == BubbleVisualStyle.CLASSIC_CORE,
        primaryGlow = primaryGlow,
        secondaryGlow = secondaryGlow,
        pulse = pulse,
        absorptionPhase = absorptionPhase,
        progressFraction = progressFraction,
        testTag = "bubble_style_classic",
        onClick = { onSelectStyle(BubbleVisualStyle.CLASSIC_CORE) },
        modifier = Modifier.weight(1f),
      )
      BubbleStyleOptionTile(
        label = stringResource(R.string.bubble_style_ring),
        style = BubbleVisualStyle.ENERGY_RING,
        selected = selectedStyle == BubbleVisualStyle.ENERGY_RING,
        primaryGlow = primaryGlow,
        secondaryGlow = secondaryGlow,
        pulse = pulse,
        absorptionPhase = absorptionPhase,
        progressFraction = progressFraction,
        testTag = "bubble_style_ring",
        onClick = { onSelectStyle(BubbleVisualStyle.ENERGY_RING) },
        modifier = Modifier.weight(1f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      BubbleStyleOptionTile(
        label = stringResource(R.string.bubble_style_orbit),
        style = BubbleVisualStyle.DOUBLE_ORBIT,
        selected = selectedStyle == BubbleVisualStyle.DOUBLE_ORBIT,
        primaryGlow = primaryGlow,
        secondaryGlow = secondaryGlow,
        pulse = pulse,
        absorptionPhase = absorptionPhase,
        progressFraction = progressFraction,
        testTag = "bubble_style_orbit",
        onClick = { onSelectStyle(BubbleVisualStyle.DOUBLE_ORBIT) },
        modifier = Modifier.weight(1f),
      )
      BubbleStyleOptionTile(
        label = stringResource(R.string.bubble_style_arc),
        style = BubbleVisualStyle.PROGRESS_ARC,
        selected = selectedStyle == BubbleVisualStyle.PROGRESS_ARC,
        primaryGlow = primaryGlow,
        secondaryGlow = secondaryGlow,
        pulse = pulse,
        absorptionPhase = absorptionPhase,
        progressFraction = progressFraction,
        testTag = "bubble_style_arc",
        onClick = { onSelectStyle(BubbleVisualStyle.PROGRESS_ARC) },
        modifier = Modifier.weight(1f),
      )
    }

    BubbleStyleOptionTile(
      label = stringResource(R.string.bubble_style_black_hole),
      style = BubbleVisualStyle.BLACK_HOLE,
      selected = selectedStyle == BubbleVisualStyle.BLACK_HOLE,
      primaryGlow = primaryGlow,
      secondaryGlow = secondaryGlow,
      pulse = pulse,
      absorptionPhase = absorptionPhase,
      progressFraction = progressFraction,
      testTag = "bubble_style_black_hole",
      onClick = { onSelectStyle(BubbleVisualStyle.BLACK_HOLE) },
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
private fun BubbleStyleOptionTile(
  label: String,
  style: BubbleVisualStyle,
  selected: Boolean,
  primaryGlow: Color,
  secondaryGlow: Color,
  pulse: Float,
  absorptionPhase: Float,
  progressFraction: Float,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .heightIn(min = 56.dp)
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(16.dp),
    color = if (selected) MidnightCardElevated else MidnightVoid.copy(alpha = 0.52f),
    border =
      BorderStroke(
        width = if (selected) 1.4.dp else 1.dp,
        color = if (selected) primaryGlow.copy(alpha = 0.85f) else MidnightOutline,
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Canvas(modifier = Modifier.size(34.dp)) {
        drawComposeBubbleStyle(
          center = Offset(size.width / 2f, size.height / 2f),
          coreRadius = 8.5.dp.toPx(),
          primaryGlow = primaryGlow,
          secondaryGlow = secondaryGlow,
          pulse = pulse,
          style = style,
          progressFraction = progressFraction,
          alphaScale = 1f,
          absorptionPhase = absorptionPhase,
        )
      }

      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = if (selected) Color.White else TextSecondary,
        maxLines = 2,
      )
    }
  }
}

fun DrawScope.drawComposeBubbleStyle(
  center: Offset,
  coreRadius: Float,
  primaryGlow: Color,
  secondaryGlow: Color,
  pulse: Float,
  style: BubbleVisualStyle,
  progressFraction: Float,
  alphaScale: Float = 1f,
  absorptionPhase: Float = pulse,
) {
  val a = alphaScale.coerceIn(0f, 1f)
  if (a <= 0.01f) return

  when (style) {
    BubbleVisualStyle.CLASSIC_CORE -> {
      val pulseAlpha = (0.48f + 0.52f * pulse) * a
      val outerR = coreRadius * (1.85f + 0.35f * pulse)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                primaryGlow.copy(alpha = 0.72f * pulseAlpha),
                secondaryGlow.copy(alpha = 0.36f * pulseAlpha),
                Color.Transparent,
              ),
            center = center,
            radius = outerR,
          ),
        radius = outerR,
        center = center,
      )

      val coreR = coreRadius * (0.95f + 0.1f * pulse)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                Color.White.copy(alpha = (0.75f + 0.25f * pulse) * a),
                primaryGlow.copy(alpha = a),
                secondaryGlow.copy(alpha = a),
              ),
            center = Offset(center.x - coreR * 0.22f, center.y - coreR * 0.22f),
            radius = coreR * 1.25f,
          ),
        radius = coreR,
        center = center,
      )

      drawCircle(
        color = Color.White.copy(alpha = (0.5f + 0.45f * pulse) * a),
        radius = coreR + 1.3.dp.toPx(),
        center = center,
        style = Stroke(width = 1.2.dp.toPx()),
      )
    }

    BubbleVisualStyle.ENERGY_RING -> {
      val pulseAlpha = (0.5f + 0.5f * pulse) * a
      val coronaR = coreRadius * (1.85f + 0.3f * pulse)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                primaryGlow.copy(alpha = 0.14f * pulseAlpha),
                primaryGlow.copy(alpha = 0.65f * pulseAlpha),
                secondaryGlow.copy(alpha = 0.28f * pulseAlpha),
                Color.Transparent,
              ),
            center = center,
            radius = coronaR,
          ),
        radius = coronaR,
        center = center,
      )

      val ringR = coreRadius * 0.96f
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                primaryGlow.copy(alpha = (0.12f + 0.16f * pulse) * a),
                MidnightVoid.copy(alpha = 0.55f * a),
              ),
            center = center,
            radius = ringR,
          ),
        radius = ringR,
        center = center,
      )

      drawCircle(
        brush = Brush.linearGradient(colors = listOf(primaryGlow.copy(alpha = a), secondaryGlow.copy(alpha = a))),
        radius = ringR,
        center = center,
        style = Stroke(width = 2.8.dp.toPx() * (0.92f + 0.16f * pulse)),
      )

      drawCircle(
        color = Color.White.copy(alpha = (0.55f + 0.4f * pulse) * a),
        radius = ringR,
        center = center,
        style = Stroke(width = 1.dp.toPx()),
      )
    }

    BubbleVisualStyle.DOUBLE_ORBIT -> {
      val altPhase = 1f - pulse
      val outerGlowR = coreRadius * (1.8f + 0.22f * pulse)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                primaryGlow.copy(alpha = 0.58f * (0.5f + 0.5f * pulse) * a),
                secondaryGlow.copy(alpha = 0.32f * (0.4f + 0.6f * altPhase) * a),
                Color.Transparent,
              ),
            center = center,
            radius = outerGlowR,
          ),
        radius = outerGlowR,
        center = center,
      )

      val innerCoreR = coreRadius * (0.55f + 0.08f * pulse)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = a), primaryGlow.copy(alpha = a)),
            center = Offset(center.x - innerCoreR * 0.2f, center.y - innerCoreR * 0.2f),
            radius = innerCoreR * 1.2f,
          ),
        radius = innerCoreR,
        center = center,
      )

      drawCircle(
        color = primaryGlow.copy(alpha = (0.5f + 0.45f * pulse) * a),
        radius = coreRadius * (0.94f + 0.06f * pulse),
        center = center,
        style = Stroke(width = 1.5.dp.toPx()),
      )

      val outerOrbitR = coreRadius * (1.36f + 0.08f * altPhase)
      drawCircle(
        color = secondaryGlow.copy(alpha = (0.45f + 0.5f * altPhase) * a),
        radius = outerOrbitR,
        center = center,
        style = Stroke(width = 1.2.dp.toPx()),
      )

      val rad = (-35.0 + pulse * 28.0) * PI / 180.0
      val dotR = 2.dp.toPx()
      val dotColor = Color.White.copy(alpha = (0.6f + 0.38f * altPhase) * a)
      drawCircle(
        color = dotColor,
        radius = dotR,
        center =
          Offset(
            center.x + (outerOrbitR * cos(rad)).toFloat(),
            center.y + (outerOrbitR * sin(rad)).toFloat(),
          ),
      )
      drawCircle(
        color = dotColor,
        radius = dotR,
        center =
          Offset(
            center.x - (outerOrbitR * cos(rad)).toFloat(),
            center.y - (outerOrbitR * sin(rad)).toFloat(),
          ),
      )
    }

    BubbleVisualStyle.PROGRESS_ARC -> {
      val clampedProgress = progressFraction.coerceIn(0.06f, 1f)
      val pulseAlpha = (0.55f + 0.45f * pulse) * a
      val outerR = coreRadius * (1.75f + 0.25f * pulse)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                primaryGlow.copy(alpha = 0.56f * pulseAlpha),
                secondaryGlow.copy(alpha = 0.28f * pulseAlpha),
                Color.Transparent,
              ),
            center = center,
            radius = outerR,
          ),
        radius = outerR,
        center = center,
      )

      val centerR = coreRadius * (0.72f + 0.06f * pulse)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                Color.White.copy(alpha = 0.95f * a),
                primaryGlow.copy(alpha = 0.95f * a),
                secondaryGlow.copy(alpha = 0.9f * a),
              ),
            center = Offset(center.x - centerR * 0.2f, center.y - centerR * 0.2f),
            radius = centerR * 1.2f,
          ),
        radius = centerR,
        center = center,
      )

      val arcR = coreRadius * 1.2f
      drawCircle(
        color = Color(0xFF94A3B8).copy(alpha = 0.3f * a),
        radius = arcR,
        center = center,
        style = Stroke(width = 2.dp.toPx()),
      )

      val sweep = 360f * clampedProgress
      val topLeft = Offset(center.x - arcR, center.y - arcR)
      val arcSize = Size(arcR * 2f, arcR * 2f)

      drawArc(
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                primaryGlow.copy(alpha = 0.48f * pulseAlpha),
                secondaryGlow.copy(alpha = 0.48f * pulseAlpha),
              ),
            start = topLeft,
            end = Offset(center.x + arcR, center.y + arcR),
          ),
        startAngle = -90f,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = 4.4.dp.toPx(), cap = StrokeCap.Round),
      )

      drawArc(
        brush =
          Brush.linearGradient(
            colors = listOf(primaryGlow.copy(alpha = a), secondaryGlow.copy(alpha = a)),
            start = topLeft,
            end = Offset(center.x + arcR, center.y + arcR),
          ),
        startAngle = -90f,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
      )

      val tipRad = (-90f + sweep) * PI / 180.0
      drawCircle(
        color = Color.White.copy(alpha = 0.95f * a),
        radius = 1.9.dp.toPx(),
        center =
          Offset(
            center.x + (arcR * cos(tipRad)).toFloat(),
            center.y + (arcR * sin(tipRad)).toFloat(),
          ),
      )
    }

    BubbleVisualStyle.BLACK_HOLE -> {
      val flow = absorptionPhase.coerceIn(0f, 1f)
      val softPulse = 0.7f + 0.3f * pulse
      val horizonR = coreRadius * 0.92f
      val voidR = coreRadius * (0.83f - 0.02f * pulse)

      val outerAuraR = coreRadius * (1.92f + 0.14f * pulse)
      drawCircle(
        brush =
          Brush.radialGradient(
            colorStops =
              arrayOf(
                0.38f to Color.Transparent,
                0.54f to primaryGlow.copy(alpha = 0.58f * softPulse * a),
                0.76f to secondaryGlow.copy(alpha = 0.28f * softPulse * a),
                1f to Color.Transparent,
              ),
            center = center,
            radius = outerAuraR,
          ),
        radius = outerAuraR,
        center = center,
      )

      // Contracting light wisps drawn inward into the event horizon
      for (i in 0 until 3) {
        val phase = (flow + i / 3f) % 1f
        val easeIn = phase * phase
        val streamAlpha = sin(PI * phase).toFloat().coerceIn(0f, 1f) * a
        if (streamAlpha <= 0.02f) continue

        val streamR = coreRadius * (1.84f - 0.88f * easeIn)
        val startAngle = i * 120f + phase * 145f
        val sweepAngle = 44f + 22f * (1f - phase)
        val streamColor = if (i % 2 == 0) primaryGlow else secondaryGlow
        val streamTopLeft = Offset(center.x - streamR, center.y - streamR)
        val streamSize = Size(streamR * 2f, streamR * 2f)

        drawArc(
          color = streamColor.copy(alpha = 0.38f * streamAlpha),
          startAngle = startAngle,
          sweepAngle = sweepAngle,
          useCenter = false,
          topLeft = streamTopLeft,
          size = streamSize,
          style = Stroke(width = (coreRadius * 0.22f).coerceAtLeast(1.8.dp.toPx()), cap = StrokeCap.Round),
        )
        drawArc(
          color = streamColor.copy(alpha = 0.85f * streamAlpha),
          startAngle = startAngle,
          sweepAngle = sweepAngle,
          useCenter = false,
          topLeft = streamTopLeft,
          size = streamSize,
          style = Stroke(width = (coreRadius * 0.095f).coerceAtLeast(0.95.dp.toPx()), cap = StrokeCap.Round),
        )
      }

      // Spiraling micro-particles absorbed from the outer halo
      for (k in 0 until 6) {
        val phase = (flow + k / 6f) % 1f
        val partAlpha = sin(PI * phase).toFloat().coerceIn(0f, 1f) * a
        if (partAlpha <= 0.02f) continue

        val particleR = coreRadius * (1.9f - 0.94f * phase * phase)
        val theta = (k * 60.0 + phase * 118.0) * PI / 180.0
        val pCenter =
          Offset(
            center.x + (particleR * cos(theta)).toFloat(),
            center.y + (particleR * sin(theta)).toFloat(),
          )
        val pColor = if (k % 2 == 0) primaryGlow else secondaryGlow
        val pRadius = (coreRadius * 0.095f * (1f - 0.3f * phase)).coerceAtLeast(0.85.dp.toPx())

        val trailPhase = (phase - 0.07f).coerceAtLeast(0f)
        val trailR = coreRadius * (1.9f - 0.94f * trailPhase * trailPhase)
        val trailTheta = (k * 60.0 + trailPhase * 118.0) * PI / 180.0
        drawCircle(
          color = pColor.copy(alpha = 0.49f * partAlpha),
          radius = pRadius * 0.72f,
          center =
            Offset(
              center.x + (trailR * cos(trailTheta)).toFloat(),
              center.y + (trailR * sin(trailTheta)).toFloat(),
            ),
        )

        drawCircle(
          color = pColor.copy(alpha = 0.86f * partAlpha),
          radius = pRadius * 1.35f,
          center = pCenter,
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.92f * partAlpha),
          radius = pRadius * 0.7f,
          center = pCenter,
        )
      }

      // Glowing event horizon ring
      val horizonBrush =
        Brush.linearGradient(
          colors = listOf(primaryGlow.copy(alpha = a), secondaryGlow.copy(alpha = a)),
          start = Offset(center.x - horizonR, center.y - horizonR),
          end = Offset(center.x + horizonR, center.y + horizonR),
        )
      drawCircle(
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                primaryGlow.copy(alpha = 0.56f * softPulse * a),
                secondaryGlow.copy(alpha = 0.56f * softPulse * a),
              ),
            start = Offset(center.x - horizonR, center.y - horizonR),
            end = Offset(center.x + horizonR, center.y + horizonR),
          ),
        radius = horizonR,
        center = center,
        style = Stroke(width = (coreRadius * 0.27f).coerceAtLeast(2.1.dp.toPx())),
      )
      drawCircle(
        brush = horizonBrush,
        radius = horizonR,
        center = center,
        style = Stroke(width = (coreRadius * 0.13f).coerceAtLeast(1.25.dp.toPx())),
      )

      val rimStroke = (coreRadius * 0.065f).coerceAtLeast(0.75.dp.toPx())
      drawCircle(
        color = Color.White.copy(alpha = (0.57f + 0.35f * pulse) * a),
        radius = voidR + rimStroke * 0.5f,
        center = center,
        style = Stroke(width = rimStroke),
      )

      // Deep black void core
      drawCircle(
        brush =
          Brush.radialGradient(
            colorStops =
              arrayOf(
                0f to Color.Black.copy(alpha = a),
                0.82f to Color(0xFF020309).copy(alpha = a),
                1f to Color(0xFF050812).copy(alpha = a),
              ),
            center = center,
            radius = voidR,
          ),
        radius = voidR,
        center = center,
      )
    }
  }
}
