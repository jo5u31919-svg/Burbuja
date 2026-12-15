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
        progressFraction = progressFraction,
        testTag = "bubble_style_arc",
        onClick = { onSelectStyle(BubbleVisualStyle.PROGRESS_ARC) },
        modifier = Modifier.weight(1f),
      )
    }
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
  }
}
