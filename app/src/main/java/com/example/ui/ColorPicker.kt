package com.example.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightOutline
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.TextMuted
import java.util.Locale
import kotlin.math.roundToInt

private val QuickColorSwatches =
  listOf(
    0xFF38BDF8.toInt(), // Cyan Aurora
    0xFFA855F7.toInt(), // Violet
    0xFF34D399.toInt(), // Emerald
    0xFFFBBF24.toInt(), // Amber
    0xFFF43F5E.toInt(), // Rose
    0xFF60A5FA.toInt(), // Sky Blue
    0xFFA3E635.toInt(), // Lime
  )

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LuminescentColorPicker(
  label: String,
  colorArgb: Int,
  onColorChange: (Int) -> Unit,
  testTagPrefix: String,
  modifier: Modifier = Modifier,
) {
  val initialHsv =
    remember {
      FloatArray(3).also { AndroidColor.colorToHSV(colorArgb, it) }
    }
  var hue by remember { mutableFloatStateOf(initialHsv[0]) }
  var saturation by remember { mutableFloatStateOf(initialHsv[1].coerceAtLeast(0.05f)) }
  var brightness by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0.35f, 1f)) }

  LaunchedEffect(colorArgb) {
    val currentEncoded = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness))
    if (currentEncoded != colorArgb) {
      val nextHsv = FloatArray(3)
      AndroidColor.colorToHSV(colorArgb, nextHsv)
      if (nextHsv[1] > 0.01f) {
        hue = nextHsv[0]
      }
      saturation = nextHsv[1]
      brightness = nextHsv[2].coerceIn(0.35f, 1f)
    }
  }

  val previewColor = Color(colorArgb)
  val hexLabel = String.format(Locale.US, "#%06X", colorArgb and 0xFFFFFF)

  Surface(
    modifier = modifier.fillMaxWidth().testTag("${testTagPrefix}_picker"),
    shape = RoundedCornerShape(18.dp),
    color = MidnightCardElevated.copy(alpha = 0.78f),
    border = BorderStroke(1.dp, previewColor.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = hexLabel,
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = previewColor,
          )
          Box(
            modifier =
              Modifier.size(20.dp)
                .shadow(elevation = 8.dp, shape = CircleShape, spotColor = previewColor)
                .clip(CircleShape)
                .background(previewColor)
                .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
          )
        }
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        QuickColorSwatches.forEachIndexed { index, swatchArgb ->
          val swatchColor = Color(swatchArgb)
          val selected = swatchArgb == colorArgb
          Box(
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .clickable { onColorChange(swatchArgb) }
                .testTag("${testTagPrefix}_swatch_$index"),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier =
                Modifier.size(if (selected) 26.dp else 22.dp)
                  .clip(CircleShape)
                  .background(swatchColor)
                  .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) Color.White else MidnightOutline,
                    shape = CircleShape,
                  )
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.color_picker_hue),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
          )
          Text(
            text = "${hue.roundToInt()}°",
            style = MaterialTheme.typography.labelSmall,
            color = previewColor,
          )
        }
        Box(contentAlignment = Alignment.Center) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(
                  Brush.horizontalGradient(
                    colors =
                      listOf(
                        Color.Red,
                        Color.Yellow,
                        Color.Green,
                        Color.Cyan,
                        Color.Blue,
                        Color.Magenta,
                        Color.Red,
                      )
                  )
                )
          )
          Slider(
            value = hue,
            onValueChange = { nextHue ->
              hue = nextHue
              onColorChange(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)))
            },
            valueRange = 0f..360f,
            modifier = Modifier.fillMaxWidth().testTag("${testTagPrefix}_hue_slider"),
            colors =
              SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
              ),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.color_picker_saturation),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
          )
          Slider(
            value = saturation,
            onValueChange = { nextSat ->
              saturation = nextSat
              onColorChange(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)))
            },
            valueRange = 0.1f..1f,
            modifier = Modifier.fillMaxWidth().testTag("${testTagPrefix}_saturation_slider"),
            colors =
              SliderDefaults.colors(
                thumbColor = previewColor,
                activeTrackColor = previewColor,
                inactiveTrackColor = MidnightVoid,
              ),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.color_picker_brightness),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
          )
          Slider(
            value = brightness,
            onValueChange = { nextVal ->
              brightness = nextVal
              onColorChange(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)))
            },
            valueRange = 0.4f..1f,
            modifier = Modifier.fillMaxWidth().testTag("${testTagPrefix}_brightness_slider"),
            colors =
              SliderDefaults.colors(
                thumbColor = previewColor,
                activeTrackColor = previewColor,
                inactiveTrackColor = MidnightVoid,
              ),
          )
        }
      }
    }
  }
}
