package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BubbleVisualStyle
import com.example.data.GlowDesignMode
import com.example.data.GlowPalette
import com.example.data.OverlayEdge
import com.example.data.OverlaySettings
import com.example.data.habits.HabitEntity
import com.example.domain.DayProgress
import com.example.overlay.OverlayStage
import com.example.ui.theme.CyanAurora
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightOutline
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MainScreen(
  uiState: MainUiState,
  onStartOverlayClick: () -> Unit,
  onStopOverlayClick: () -> Unit,
  onRequestOverlayPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onRequestExactAlarmPermission: () -> Unit,
  onSelectEdge: (OverlayEdge) -> Unit,
  onSelectPalette: (GlowPalette) -> Unit,
  onCustomColorsChange: (Int, Int) -> Unit,
  onSelectDesignMode: (GlowDesignMode) -> Unit,
  onSelectBubbleStyle: (BubbleVisualStyle) -> Unit,
  onBarMaxHeightChange: (Float) -> Unit,
  onBarWidthChange: (Float) -> Unit,
  onSaveHabit: (HabitEntity) -> Unit,
  onDeleteHabit: (Long) -> Unit,
  onToggleHabit: (Long, Boolean) -> Unit,
  onPreviewHabitBubble: (Long) -> Unit,
) {
  val basePrimary by
    animateColorAsState(
      targetValue = Color(uiState.overlaySettings.primaryColorArgb),
      label = "basePrimary",
    )
  val baseSecondary by
    animateColorAsState(
      targetValue = Color(uiState.overlaySettings.secondaryColorArgb),
      label = "baseSecondary",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "luminescent_pulse")
  val pulse by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1950, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pulse_phase",
    )

  val resolvedColors =
    resolveComposeGlowColors(
      primary = basePrimary,
      secondary = baseSecondary,
      mode = uiState.overlaySettings.designMode,
      pulse = pulse,
    )

  Scaffold(
    modifier =
      Modifier.fillMaxSize().drawBehind {
        drawRect(MidnightVoid)
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(resolvedColors.first.copy(alpha = 0.16f), Color.Transparent),
              center = Offset(size.width * 0.2f, size.height * 0.12f),
              radius = size.width * 0.85f,
            ),
          radius = size.width * 0.85f,
          center = Offset(size.width * 0.2f, size.height * 0.12f),
        )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(resolvedColors.second.copy(alpha = 0.11f), Color.Transparent),
              center = Offset(size.width * 0.85f, size.height * 0.42f),
              radius = size.width * 0.7f,
            ),
          radius = size.width * 0.7f,
          center = Offset(size.width * 0.85f, size.height * 0.42f),
        )
      },
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        HeaderRow(isOverlayRunning = uiState.isOverlayRunning)

        HeroCountdownCard(
          progress = uiState.dayProgress,
          primaryGlow = resolvedColors.first,
          secondaryGlow = resolvedColors.second,
          pulse = pulse,
        )

        OverlayControlsCard(
          isOverlayRunning = uiState.isOverlayRunning,
          hasOverlayPermission = uiState.permissions.hasOverlayPermission,
          primaryGlow = resolvedColors.first,
          onStartClick = onStartOverlayClick,
          onStopClick = onStopOverlayClick,
        )

        HabitsSection(
          habits = uiState.habits,
          sectionAccentColor = resolvedColors.first,
          onSaveHabit = onSaveHabit,
          onDeleteHabit = onDeleteHabit,
          onToggleHabit = onToggleHabit,
          onPreviewHabitBubble = onPreviewHabitBubble,
        )

        InteractiveThreeStatePreviewCard(
          progress = uiState.dayProgress,
          settings = uiState.overlaySettings,
          primaryGlow = resolvedColors.first,
          secondaryGlow = resolvedColors.second,
          pulse = pulse,
        )

        CustomizationCard(
          settings = uiState.overlaySettings,
          accentColor = resolvedColors.first,
          secondaryColor = resolvedColors.second,
          pulse = pulse,
          progressFraction = uiState.dayProgress.remainingFraction,
          onSelectEdge = onSelectEdge,
          onSelectPalette = onSelectPalette,
          onCustomColorsChange = onCustomColorsChange,
          onSelectDesignMode = onSelectDesignMode,
          onSelectBubbleStyle = onSelectBubbleStyle,
          onBarMaxHeightChange = onBarMaxHeightChange,
          onBarWidthChange = onBarWidthChange,
        )

        PermissionsSection(
          permissions = uiState.permissions,
          onRequestOverlayPermission = onRequestOverlayPermission,
          onRequestNotificationPermission = onRequestNotificationPermission,
          onRequestExactAlarmPermission = onRequestExactAlarmPermission,
        )

        QuickTipCard()

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

private fun resolveComposeGlowColors(
  primary: Color,
  secondary: Color,
  mode: GlowDesignMode,
  pulse: Float,
): Pair<Color, Color> =
  when (mode) {
    GlowDesignMode.SOLID -> primary to primary
    GlowDesignMode.GRADIENT -> primary to secondary
    GlowDesignMode.DUAL_PULSE -> {
      val wave = (0.5f + 0.5f * sin((pulse - 0.5f) * PI)).toFloat().coerceIn(0f, 1f)
      lerp(primary, secondary, wave) to lerp(secondary, primary, wave)
    }
  }

@Composable
private fun HeaderRow(isOverlayRunning: Boolean) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column {
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = stringResource(R.string.app_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = TextMuted,
      )
    }

    Surface(
      shape = RoundedCornerShape(999.dp),
      color =
        if (isOverlayRunning) EmeraldGlow.copy(alpha = 0.14f) else MidnightCardElevated,
      border =
        BorderStroke(
          1.dp,
          if (isOverlayRunning) EmeraldGlow.copy(alpha = 0.5f) else MidnightOutline,
        ),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier =
            Modifier.size(8.dp)
              .clip(CircleShape)
              .background(if (isOverlayRunning) EmeraldGlow else TextMuted)
        )
        Text(
          text =
            stringResource(
              if (isOverlayRunning) R.string.overlay_status_active else R.string.overlay_status_inactive
            ),
          style = MaterialTheme.typography.labelSmall,
          color = if (isOverlayRunning) EmeraldGlow else TextSecondary,
        )
      }
    }
  }
}

@Composable
private fun HeroCountdownCard(
  progress: DayProgress,
  primaryGlow: Color,
  secondaryGlow: Color,
  pulse: Float,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    colors = CardDefaults.cardColors(containerColor = MidnightCard.copy(alpha = 0.92f)),
    border = BorderStroke(1.dp, primaryGlow.copy(alpha = 0.25f + 0.18f * pulse)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(22.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Schedule,
            contentDescription = null,
            tint = primaryGlow,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = stringResource(R.string.hero_remaining_label),
            style = MaterialTheme.typography.labelSmall,
            color = primaryGlow,
          )
        }

        Text(
          text = stringResource(R.string.hero_until_label),
          style = MaterialTheme.typography.bodyMedium,
          color = TextMuted,
        )
      }

      Text(
        text = progress.formattedHms,
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("hero_countdown_text"),
      )

      LuminescentDayLine(
        remainingFraction = progress.remainingFraction,
        pulse = pulse,
        primaryGlow = primaryGlow,
        secondaryGlow = secondaryGlow,
        modifier = Modifier.fillMaxWidth().height(26.dp),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        MetricPill(
          label = stringResource(R.string.hero_remaining_pct_label),
          value = progress.formattedRemainingPercent,
          accentColor = primaryGlow,
        )
        MetricPill(
          label = stringResource(R.string.hero_elapsed_label),
          value = progress.formattedElapsedPercent,
          accentColor = secondaryGlow,
        )
      }
    }
  }
}

@Composable
private fun LuminescentDayLine(
  remainingFraction: Float,
  pulse: Float,
  primaryGlow: Color,
  secondaryGlow: Color,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val barHeight = 9.dp.toPx()
    val cy = size.height / 2f
    val top = cy - barHeight / 2f
    val radius = barHeight / 2f

    drawRoundRect(
      color = Color.White.copy(alpha = 0.08f),
      topLeft = Offset(0f, top),
      size = Size(size.width, barHeight),
      cornerRadius = CornerRadius(radius, radius),
    )

    val clamped = remainingFraction.coerceIn(0f, 1f)
    if (clamped <= 0.002f) return@Canvas

    val fillW = (size.width * clamped).coerceAtLeast(barHeight)
    val pulseAlpha = 0.65f + 0.35f * pulse
    val outerSpread = 8.dp.toPx() * (0.85f + 0.45f * pulse)

    drawRoundRect(
      brush =
        Brush.horizontalGradient(
          colors =
            listOf(
              primaryGlow.copy(alpha = 0.18f * pulseAlpha),
              secondaryGlow.copy(alpha = 0.28f * pulseAlpha),
            ),
          startX = 0f,
          endX = fillW + outerSpread,
        ),
      topLeft = Offset(-outerSpread * 0.2f, top - outerSpread),
      size = Size(fillW + outerSpread * 0.6f, barHeight + outerSpread * 2f),
      cornerRadius = CornerRadius(barHeight + outerSpread, barHeight + outerSpread),
    )

    val midSpread = outerSpread * 0.45f
    drawRoundRect(
      brush =
        Brush.horizontalGradient(
          colors =
            listOf(
              primaryGlow.copy(alpha = 0.42f * pulseAlpha),
              secondaryGlow.copy(alpha = 0.56f * pulseAlpha),
            ),
          startX = 0f,
          endX = fillW + midSpread,
        ),
      topLeft = Offset(-midSpread * 0.15f, top - midSpread),
      size = Size(fillW + midSpread * 0.4f, barHeight + midSpread * 2f),
      cornerRadius = CornerRadius(barHeight + midSpread, barHeight + midSpread),
    )

    drawRoundRect(
      brush = Brush.horizontalGradient(colors = listOf(primaryGlow, secondaryGlow), endX = fillW),
      topLeft = Offset(0f, top),
      size = Size(fillW, barHeight),
      cornerRadius = CornerRadius(radius, radius),
    )

    val orbCenter = Offset(fillW - radius * 0.4f, cy)
    val orbRadius = barHeight * (1.25f + 0.45f * pulse)
    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              Color.White.copy(alpha = 0.92f * pulseAlpha),
              secondaryGlow.copy(alpha = 0.65f * pulseAlpha),
              Color.Transparent,
            ),
          center = orbCenter,
          radius = orbRadius,
        ),
      radius = orbRadius,
      center = orbCenter,
    )
  }
}

@Composable
private fun InteractiveThreeStatePreviewCard(
  progress: DayProgress,
  settings: OverlaySettings,
  primaryGlow: Color,
  secondaryGlow: Color,
  pulse: Float,
) {
  var previewStage by remember { mutableStateOf(OverlayStage.ENERGY_ORB) }

  val morphProgress by
    animateFloatAsState(
      targetValue = if (previewStage == OverlayStage.ENERGY_ORB) 0f else 1f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      label = "preview_morph",
    )

  val timeReveal by
    animateFloatAsState(
      targetValue = if (previewStage == OverlayStage.BAR_WITH_TIME) 1f else 0f,
      animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
      label = "preview_time_reveal",
    )

  val stageHint =
    when (previewStage) {
      OverlayStage.ENERGY_ORB -> stringResource(R.string.preview_hint_orb)
      OverlayStage.VERTICAL_BAR -> stringResource(R.string.preview_hint_bar)
      OverlayStage.BAR_WITH_TIME -> stringResource(R.string.preview_hint_time)
    }

  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
        ) {
          previewStage =
            when (previewStage) {
              OverlayStage.ENERGY_ORB -> OverlayStage.VERTICAL_BAR
              OverlayStage.VERTICAL_BAR -> OverlayStage.BAR_WITH_TIME
              OverlayStage.BAR_WITH_TIME -> OverlayStage.ENERGY_ORB
            }
        }
        .testTag("preview_interactive_card"),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MidnightCard.copy(alpha = 0.85f)),
    border = BorderStroke(1.dp, MidnightOutline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.preview_section_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Text(
        text = stageHint,
        style = MaterialTheme.typography.bodyMedium,
        color = primaryGlow,
      )

      val previewBoxHeightDp = (settings.barMaxHeightDp * 0.72f).coerceIn(120f, 220f).dp
      val isRight = settings.edge == OverlayEdge.RIGHT

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(previewBoxHeightDp)
            .clip(RoundedCornerShape(18.dp))
            .background(MidnightVoid.copy(alpha = 0.82f))
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val m = morphProgress.coerceIn(0f, 1.08f)
          val orbDiameter = 20.dp.toPx()
          val barThickness = settings.barWidthDp.dp.toPx()
          val orbCx = if (isRight) size.width - 22.dp.toPx() else 22.dp.toPx()
          val barCx =
            if (isRight) size.width - 10.dp.toPx() - barThickness / 2f
            else 10.dp.toPx() + barThickness / 2f

          val trackTop = 14.dp.toPx()
          val trackBottom = size.height - 14.dp.toPx()
          val trackH = (trackBottom - trackTop).coerceAtLeast(30.dp.toPx())
          val fillH = (trackH * progress.remainingFraction.coerceIn(0f, 1f)).coerceAtLeast(barThickness)
          val activeTop = trackBottom - fillH

          val curCx = orbCx + (barCx - orbCx) * m
          val curW = (orbDiameter + (barThickness - orbDiameter) * m).coerceAtLeast(3.dp.toPx())
          val curTop =
            (size.height / 2f - orbDiameter / 2f) +
              (activeTop - (size.height / 2f - orbDiameter / 2f)) * m
          val curBottom =
            (size.height / 2f + orbDiameter / 2f) +
              (trackBottom - (size.height / 2f + orbDiameter / 2f)) * m
          val curH = (curBottom - curTop).coerceAtLeast(curW)
          val curRadius = min(curW, curH) / 2f

          val styleAlpha = (1f - m / 0.3f).coerceIn(0f, 1f)
          val barAlpha =
            if (settings.bubbleStyle == BubbleVisualStyle.CLASSIC_CORE) 1f
            else (m / 0.25f).coerceIn(0f, 1f)

          val trackVis = ((m - 0.25f) / 0.75f).coerceIn(0f, 1f)
          if (trackVis > 0.01f) {
            drawRoundRect(
              color = Color.White.copy(alpha = 0.1f * trackVis),
              topLeft = Offset(barCx - barThickness / 2f, trackTop),
              size = Size(barThickness, trackH),
              cornerRadius = CornerRadius(barThickness / 2f, barThickness / 2f),
            )
          }

          if (barAlpha > 0.01f) {
            val pulseAlpha = (0.55f + 0.45f * pulse) * barAlpha
            val spread = (10.dp.toPx() + barThickness * 0.35f) * (0.85f + 0.4f * pulse)
            drawRoundRect(
              brush =
                Brush.verticalGradient(
                  colors =
                    listOf(
                      primaryGlow.copy(alpha = 0.34f * pulseAlpha),
                      secondaryGlow.copy(alpha = 0.26f * pulseAlpha),
                    ),
                  startY = curTop - spread,
                  endY = curTop + curH + spread,
                ),
              topLeft = Offset(curCx - curW / 2f - spread, curTop - spread * 0.5f),
              size = Size(curW + spread * 2f, curH + spread),
              cornerRadius = CornerRadius(curRadius + spread, curRadius + spread),
            )

            drawRoundRect(
              brush =
                Brush.verticalGradient(
                  colors =
                    listOf(
                      primaryGlow.copy(alpha = barAlpha),
                      secondaryGlow.copy(alpha = barAlpha),
                    ),
                  startY = curTop,
                  endY = curTop + curH,
                ),
              topLeft = Offset(curCx - curW / 2f, curTop),
              size = Size(curW, curH),
              cornerRadius = CornerRadius(curRadius, curRadius),
            )
          }

          if (styleAlpha > 0.01f) {
            drawComposeBubbleStyle(
              center = Offset(orbCx, size.height / 2f),
              coreRadius = orbDiameter / 2f,
              primaryGlow = primaryGlow,
              secondaryGlow = secondaryGlow,
              pulse = pulse,
              style = settings.bubbleStyle,
              progressFraction = progress.remainingFraction,
              alphaScale = styleAlpha,
            )
          }
        }

        if (timeReveal > 0.01f) {
          Column(
            modifier =
              Modifier.align(if (isRight) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(
                  end = if (isRight) (settings.barWidthDp + 24f).dp else 16.dp,
                  start = if (!isRight) (settings.barWidthDp + 24f).dp else 16.dp,
                )
                .graphicsLayer {
                  alpha = timeReveal
                  translationX =
                    if (isRight) (1f - timeReveal) * 14f else -(1f - timeReveal) * 14f
                },
            horizontalAlignment = if (isRight) Alignment.End else Alignment.Start,
          ) {
            Text(
              text = progress.formattedHms,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 21.sp,
              color = Color.White,
              style =
                MaterialTheme.typography.titleMedium.copy(
                  shadow =
                    Shadow(
                      color = primaryGlow.copy(alpha = 0.85f),
                      offset = Offset.Zero,
                      blurRadius = 18f + 8f * pulse,
                    )
                ),
            )
            Text(
              text =
                stringResource(
                  R.string.overlay_elapsed_pct_format,
                  progress.formattedElapsedPercent,
                ),
              fontFamily = SpaceGroteskFontFamily,
              fontSize = 12.sp,
              color = secondaryGlow,
              style =
                MaterialTheme.typography.bodyMedium.copy(
                  shadow =
                    Shadow(
                      color = secondaryGlow.copy(alpha = 0.7f),
                      offset = Offset.Zero,
                      blurRadius = 12f + 6f * pulse,
                    )
                ),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MetricPill(label: String, value: String, accentColor: Color) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accentColor))
    Text(text = "$label: ", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun OverlayControlsCard(
  isOverlayRunning: Boolean,
  hasOverlayPermission: Boolean,
  primaryGlow: Color,
  onStartClick: () -> Unit,
  onStopClick: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MidnightCard),
    border = BorderStroke(1.dp, MidnightOutline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = stringResource(R.string.overlay_controls_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Button(
          onClick = onStartClick,
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .height(52.dp)
              .testTag("start_overlay_button"),
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = primaryGlow,
              contentColor = MidnightVoid,
            ),
        ) {
          Icon(
            imageVector = Icons.Outlined.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_start_overlay),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }

        OutlinedButton(
          onClick = onStopClick,
          enabled = isOverlayRunning,
          modifier =
            Modifier.weight(1f)
              .minimumInteractiveComponentSize()
              .height(52.dp)
              .testTag("stop_overlay_button"),
          shape = RoundedCornerShape(16.dp),
          border =
            BorderStroke(
              1.dp,
              if (isOverlayRunning) RoseAlert.copy(alpha = 0.7f) else MidnightOutline,
            ),
          colors =
            ButtonDefaults.outlinedButtonColors(
              contentColor = RoseAlert,
              disabledContentColor = TextMuted.copy(alpha = 0.5f),
            ),
        ) {
          Icon(
            imageVector = Icons.Outlined.Stop,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_stop_overlay),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }

      if (!hasOverlayPermission) {
        Text(
          text = stringResource(R.string.permission_overlay_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = RoseAlert.copy(alpha = 0.9f),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomizationCard(
  settings: OverlaySettings,
  accentColor: Color,
  secondaryColor: Color,
  pulse: Float,
  progressFraction: Float,
  onSelectEdge: (OverlayEdge) -> Unit,
  onSelectPalette: (GlowPalette) -> Unit,
  onCustomColorsChange: (Int, Int) -> Unit,
  onSelectDesignMode: (GlowDesignMode) -> Unit,
  onSelectBubbleStyle: (BubbleVisualStyle) -> Unit,
  onBarMaxHeightChange: (Float) -> Unit,
  onBarWidthChange: (Float) -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MidnightCard),
    border = BorderStroke(1.dp, MidnightOutline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.AutoAwesome,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = stringResource(R.string.customization_section_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Text(
        text = stringResource(R.string.edge_side_label),
        style = MaterialTheme.typography.bodyMedium,
        color = TextMuted,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ChoiceChip(
          label = stringResource(R.string.edge_side_right),
          selected = settings.edge == OverlayEdge.RIGHT,
          accentColor = accentColor,
          testTag = "edge_right_chip",
          onClick = { onSelectEdge(OverlayEdge.RIGHT) },
        )
        ChoiceChip(
          label = stringResource(R.string.edge_side_left),
          selected = settings.edge == OverlayEdge.LEFT,
          accentColor = accentColor,
          testTag = "edge_left_chip",
          onClick = { onSelectEdge(OverlayEdge.LEFT) },
        )
      }

      Text(
        text = stringResource(R.string.glow_palette_label),
        style = MaterialTheme.typography.bodyMedium,
        color = TextMuted,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PaletteChoiceChip(
          label = stringResource(R.string.palette_cyan_amber),
          palette = GlowPalette.AURORA,
          selected =
            settings.primaryColorArgb == GlowPalette.AURORA.primaryColorInt &&
              settings.secondaryColorArgb == GlowPalette.AURORA.secondaryColorInt,
          testTag = "palette_aurora_chip",
          onClick = { onSelectPalette(GlowPalette.AURORA) },
        )
        PaletteChoiceChip(
          label = stringResource(R.string.palette_emerald),
          palette = GlowPalette.EMERALD,
          selected =
            settings.primaryColorArgb == GlowPalette.EMERALD.primaryColorInt &&
              settings.secondaryColorArgb == GlowPalette.EMERALD.secondaryColorInt,
          testTag = "palette_emerald_chip",
          onClick = { onSelectPalette(GlowPalette.EMERALD) },
        )
        PaletteChoiceChip(
          label = stringResource(R.string.palette_solar),
          palette = GlowPalette.SOLAR,
          selected =
            settings.primaryColorArgb == GlowPalette.SOLAR.primaryColorInt &&
              settings.secondaryColorArgb == GlowPalette.SOLAR.secondaryColorInt,
          testTag = "palette_solar_chip",
          onClick = { onSelectPalette(GlowPalette.SOLAR) },
        )
      }

      LuminescentColorPicker(
        label = stringResource(R.string.day_primary_color_label),
        colorArgb = settings.primaryColorArgb,
        onColorChange = { nextPrimary ->
          onCustomColorsChange(nextPrimary, settings.secondaryColorArgb)
        },
        testTagPrefix = "day_primary",
      )

      if (settings.designMode != GlowDesignMode.SOLID) {
        LuminescentColorPicker(
          label = stringResource(R.string.day_secondary_color_label),
          colorArgb = settings.secondaryColorArgb,
          onColorChange = { nextSecondary ->
            onCustomColorsChange(settings.primaryColorArgb, nextSecondary)
          },
          testTagPrefix = "day_secondary",
        )
      }

      Text(
        text = stringResource(R.string.design_mode_label),
        style = MaterialTheme.typography.bodyMedium,
        color = TextMuted,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ChoiceChip(
          label = stringResource(R.string.design_mode_solid),
          selected = settings.designMode == GlowDesignMode.SOLID,
          accentColor = accentColor,
          testTag = "design_solid_chip",
          onClick = { onSelectDesignMode(GlowDesignMode.SOLID) },
        )
        ChoiceChip(
          label = stringResource(R.string.design_mode_gradient),
          selected = settings.designMode == GlowDesignMode.GRADIENT,
          accentColor = accentColor,
          testTag = "design_gradient_chip",
          onClick = { onSelectDesignMode(GlowDesignMode.GRADIENT) },
        )
        ChoiceChip(
          label = stringResource(R.string.design_mode_dual_pulse),
          selected = settings.designMode == GlowDesignMode.DUAL_PULSE,
          accentColor = accentColor,
          testTag = "design_dual_pulse_chip",
          onClick = { onSelectDesignMode(GlowDesignMode.DUAL_PULSE) },
        )
      }

      BubbleStyleSelector(
        selectedStyle = settings.bubbleStyle,
        primaryGlow = accentColor,
        secondaryGlow = secondaryColor,
        pulse = pulse,
        progressFraction = progressFraction,
        onSelectStyle = onSelectBubbleStyle,
      )

      SliderSettingRow(
        label = stringResource(R.string.bar_max_height_label),
        valueText = stringResource(R.string.dp_value_format, settings.barMaxHeightDp.roundToInt()),
        value = settings.barMaxHeightDp,
        valueRange = OverlaySettings.MIN_BAR_MAX_HEIGHT_DP..OverlaySettings.MAX_BAR_MAX_HEIGHT_DP,
        accentColor = accentColor,
        testTag = "bar_height_slider",
        onValueChange = onBarMaxHeightChange,
      )

      SliderSettingRow(
        label = stringResource(R.string.bar_width_label),
        valueText = stringResource(R.string.dp_value_format, settings.barWidthDp.roundToInt()),
        value = settings.barWidthDp,
        valueRange = OverlaySettings.MIN_BAR_WIDTH_DP..OverlaySettings.MAX_BAR_WIDTH_DP,
        accentColor = accentColor,
        testTag = "bar_width_slider",
        onValueChange = onBarWidthChange,
      )
    }
  }
}

@Composable
private fun SliderSettingRow(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  accentColor: Color,
  testTag: String,
  onValueChange: (Float) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
      Text(text = valueText, style = MaterialTheme.typography.labelLarge, color = accentColor)
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      modifier = Modifier.fillMaxWidth().testTag(testTag),
      colors =
        SliderDefaults.colors(
          thumbColor = accentColor,
          activeTrackColor = accentColor,
          inactiveTrackColor = MidnightOutline,
        ),
    )
  }
}

@Composable
private fun ChoiceChip(
  label: String,
  selected: Boolean,
  accentColor: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    modifier = Modifier.minimumInteractiveComponentSize().testTag(testTag),
    label = { Text(text = label, style = MaterialTheme.typography.labelLarge) },
    colors =
      FilterChipDefaults.filterChipColors(
        selectedContainerColor = MidnightCardElevated,
        selectedLabelColor = accentColor,
        containerColor = MidnightVoid.copy(alpha = 0.5f),
        labelColor = TextSecondary,
      ),
    border =
      FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = selected,
        borderColor = MidnightOutline,
        selectedBorderColor = accentColor.copy(alpha = 0.7f),
      ),
  )
}

@Composable
private fun PaletteChoiceChip(
  label: String,
  palette: GlowPalette,
  selected: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val dotColor = Color(palette.primaryColorInt)
  FilterChip(
    selected = selected,
    onClick = onClick,
    modifier = Modifier.minimumInteractiveComponentSize().testTag(testTag),
    leadingIcon = { Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor)) },
    label = { Text(text = label, style = MaterialTheme.typography.labelLarge) },
    colors =
      FilterChipDefaults.filterChipColors(
        selectedContainerColor = MidnightCardElevated,
        selectedLabelColor = MaterialTheme.colorScheme.onSurface,
        containerColor = MidnightVoid.copy(alpha = 0.5f),
        labelColor = TextSecondary,
      ),
    border =
      FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = selected,
        borderColor = MidnightOutline,
        selectedBorderColor = dotColor.copy(alpha = 0.75f),
      ),
  )
}

@Composable
private fun PermissionsSection(
  permissions: PermissionState,
  onRequestOverlayPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onRequestExactAlarmPermission: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(
      text = stringResource(R.string.permissions_section_title),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
      modifier = Modifier.padding(horizontal = 4.dp),
    )

    PermissionCard(
      icon = Icons.Outlined.Layers,
      title = stringResource(R.string.permission_overlay_title),
      description = stringResource(R.string.permission_overlay_desc),
      isGranted = permissions.hasOverlayPermission,
      statusText =
        stringResource(
          if (permissions.hasOverlayPermission) R.string.permission_overlay_granted
          else R.string.permission_overlay_missing
        ),
      actionLabel = stringResource(R.string.action_grant_overlay),
      actionTestTag = "grant_overlay_permission_button",
      onActionClick = onRequestOverlayPermission,
    )

    val notifStatus =
      when {
        !permissions.isNotificationPermissionRequired ->
          stringResource(R.string.permission_notifications_optional)
        permissions.hasNotificationPermission ->
          stringResource(R.string.permission_overlay_granted)
        else -> stringResource(R.string.permission_overlay_missing)
      }

    PermissionCard(
      icon = Icons.Outlined.NotificationsActive,
      title = stringResource(R.string.permission_notifications_title),
      description = stringResource(R.string.permission_notifications_desc),
      isGranted = permissions.hasNotificationPermission,
      statusText = notifStatus,
      actionLabel = stringResource(R.string.action_grant_notifications),
      actionTestTag = "grant_notification_permission_button",
      onActionClick = onRequestNotificationPermission,
    )

    val alarmStatus =
      when {
        !permissions.isExactAlarmPermissionSupported ->
          stringResource(R.string.permission_notifications_optional)
        permissions.canScheduleExactAlarms -> stringResource(R.string.permission_overlay_granted)
        else -> stringResource(R.string.permission_overlay_missing)
      }

    PermissionCard(
      icon = Icons.Outlined.Alarm,
      title = stringResource(R.string.permission_exact_alarm_title),
      description = stringResource(R.string.permission_exact_alarm_desc),
      isGranted = permissions.canScheduleExactAlarms,
      statusText = alarmStatus,
      actionLabel = stringResource(R.string.action_grant_exact_alarm),
      actionTestTag = "grant_exact_alarm_permission_button",
      onActionClick = onRequestExactAlarmPermission,
    )
  }
}

@Composable
private fun PermissionCard(
  icon: ImageVector,
  title: String,
  description: String,
  isGranted: Boolean,
  statusText: String,
  actionLabel: String,
  actionTestTag: String,
  onActionClick: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MidnightCard),
    border =
      BorderStroke(
        1.dp,
        if (isGranted) EmeraldGlow.copy(alpha = 0.35f) else MidnightOutline,
      ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isGranted) EmeraldGlow else CyanAurora,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector =
              if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
            contentDescription = statusText,
            tint = if (isGranted) EmeraldGlow else RoseAlert,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            color = if (isGranted) EmeraldGlow else RoseAlert,
          )
        }
      }

      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )

      if (!isGranted) {
        OutlinedButton(
          onClick = onActionClick,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .height(48.dp)
              .testTag(actionTestTag),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, CyanAurora.copy(alpha = 0.6f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanAurora),
        ) {
          Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
private fun QuickTipCard() {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MidnightCard.copy(alpha = 0.65f)),
    border = BorderStroke(1.dp, MidnightOutline.copy(alpha = 0.7f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Outlined.TouchApp,
        contentDescription = null,
        tint = CyanAurora,
        modifier = Modifier.size(22.dp),
      )
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.bubble_tip_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = stringResource(R.string.bubble_tip_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }
    }
  }
}
