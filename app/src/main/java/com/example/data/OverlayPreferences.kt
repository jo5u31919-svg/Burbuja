package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class OverlayEdge {
  RIGHT,
  LEFT,
}

enum class GlowPalette(val primaryColorInt: Int, val secondaryColorInt: Int) {
  AURORA(0xFF38BDF8.toInt(), 0xFFFBBF24.toInt()),
  EMERALD(0xFF34D399.toInt(), 0xFF2DD4BF.toInt()),
  SOLAR(0xFFFB923C.toInt(), 0xFFF43F5E.toInt()),
}

enum class GlowDesignMode {
  SOLID,
  GRADIENT,
  DUAL_PULSE,
}

enum class BubbleVisualStyle {
  CLASSIC_CORE,
  ENERGY_RING,
  DOUBLE_ORBIT,
  PROGRESS_ARC,
}

data class OverlaySettings(
  val edge: OverlayEdge = OverlayEdge.RIGHT,
  val primaryColorArgb: Int = GlowPalette.AURORA.primaryColorInt,
  val secondaryColorArgb: Int = GlowPalette.AURORA.secondaryColorInt,
  val designMode: GlowDesignMode = GlowDesignMode.GRADIENT,
  val bubbleStyle: BubbleVisualStyle = BubbleVisualStyle.CLASSIC_CORE,
  val barMaxHeightDp: Float = DEFAULT_BAR_MAX_HEIGHT_DP,
  val barWidthDp: Float = DEFAULT_BAR_WIDTH_DP,
  val xOffsetPx: Int = UNSET_X_OFFSET,
  val yOffsetPx: Int = 280,
) {
  companion object {
    const val UNSET_X_OFFSET = Int.MIN_VALUE

    const val MIN_BAR_MAX_HEIGHT_DP = 140f
    const val MAX_BAR_MAX_HEIGHT_DP = 340f
    const val DEFAULT_BAR_MAX_HEIGHT_DP = 220f

    const val MIN_BAR_WIDTH_DP = 4f
    const val MAX_BAR_WIDTH_DP = 16f
    const val DEFAULT_BAR_WIDTH_DP = 7f
  }
}

class OverlayPreferences(context: Context) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _settings = MutableStateFlow(readSettings())
  val settings: StateFlow<OverlaySettings> = _settings.asStateFlow()

  private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
    _settings.value = readSettings()
  }

  init {
    prefs.registerOnSharedPreferenceChangeListener(listener)
  }

  private fun readSettings(): OverlaySettings {
    val edgeName = prefs.getString(KEY_EDGE, OverlayEdge.RIGHT.name) ?: OverlayEdge.RIGHT.name
    val paletteName = prefs.getString(KEY_PALETTE, GlowPalette.AURORA.name) ?: GlowPalette.AURORA.name
    val fallbackPalette =
      runCatching { GlowPalette.valueOf(paletteName) }.getOrDefault(GlowPalette.AURORA)

    val primaryColor =
      if (prefs.contains(KEY_PRIMARY_COLOR)) prefs.getInt(KEY_PRIMARY_COLOR, fallbackPalette.primaryColorInt)
      else fallbackPalette.primaryColorInt
    val secondaryColor =
      if (prefs.contains(KEY_SECONDARY_COLOR)) prefs.getInt(KEY_SECONDARY_COLOR, fallbackPalette.secondaryColorInt)
      else fallbackPalette.secondaryColorInt

    val designName =
      prefs.getString(KEY_DESIGN_MODE, GlowDesignMode.GRADIENT.name)
        ?: GlowDesignMode.GRADIENT.name
    val bubbleStyleName =
      prefs.getString(KEY_BUBBLE_STYLE, BubbleVisualStyle.CLASSIC_CORE.name)
        ?: BubbleVisualStyle.CLASSIC_CORE.name
    val barMaxHeightDp =
      prefs
        .getFloat(KEY_BAR_MAX_HEIGHT_DP, OverlaySettings.DEFAULT_BAR_MAX_HEIGHT_DP)
        .coerceIn(OverlaySettings.MIN_BAR_MAX_HEIGHT_DP, OverlaySettings.MAX_BAR_MAX_HEIGHT_DP)
    val barWidthDp =
      prefs
        .getFloat(KEY_BAR_WIDTH_DP, OverlaySettings.DEFAULT_BAR_WIDTH_DP)
        .coerceIn(OverlaySettings.MIN_BAR_WIDTH_DP, OverlaySettings.MAX_BAR_WIDTH_DP)
    val xOffset = prefs.getInt(KEY_X_OFFSET, OverlaySettings.UNSET_X_OFFSET)
    val yOffset = prefs.getInt(KEY_Y_OFFSET, 280)

    val edge = runCatching { OverlayEdge.valueOf(edgeName) }.getOrDefault(OverlayEdge.RIGHT)
    val designMode =
      runCatching { GlowDesignMode.valueOf(designName) }.getOrDefault(GlowDesignMode.GRADIENT)
    val bubbleStyle =
      runCatching { BubbleVisualStyle.valueOf(bubbleStyleName) }
        .getOrDefault(BubbleVisualStyle.CLASSIC_CORE)

    return OverlaySettings(
      edge = edge,
      primaryColorArgb = primaryColor,
      secondaryColorArgb = secondaryColor,
      designMode = designMode,
      bubbleStyle = bubbleStyle,
      barMaxHeightDp = barMaxHeightDp,
      barWidthDp = barWidthDp,
      xOffsetPx = xOffset,
      yOffsetPx = yOffset,
    )
  }

  fun setEdge(edge: OverlayEdge) {
    prefs
      .edit()
      .putString(KEY_EDGE, edge.name)
      .putInt(KEY_X_OFFSET, OverlaySettings.UNSET_X_OFFSET)
      .apply()
    _settings.value = readSettings()
  }

  fun setPalette(palette: GlowPalette) {
    prefs
      .edit()
      .putString(KEY_PALETTE, palette.name)
      .putInt(KEY_PRIMARY_COLOR, palette.primaryColorInt)
      .putInt(KEY_SECONDARY_COLOR, palette.secondaryColorInt)
      .apply()
    _settings.value = readSettings()
  }

  fun setCustomColors(primaryArgb: Int, secondaryArgb: Int) {
    prefs
      .edit()
      .putInt(KEY_PRIMARY_COLOR, primaryArgb)
      .putInt(KEY_SECONDARY_COLOR, secondaryArgb)
      .apply()
    _settings.value = readSettings()
  }

  fun setDesignMode(designMode: GlowDesignMode) {
    prefs.edit().putString(KEY_DESIGN_MODE, designMode.name).apply()
    _settings.value = readSettings()
  }

  fun setBubbleStyle(bubbleStyle: BubbleVisualStyle) {
    prefs.edit().putString(KEY_BUBBLE_STYLE, bubbleStyle.name).apply()
    _settings.value = readSettings()
  }

  fun setBarMaxHeightDp(heightDp: Float) {
    val clamped =
      heightDp.coerceIn(
        OverlaySettings.MIN_BAR_MAX_HEIGHT_DP,
        OverlaySettings.MAX_BAR_MAX_HEIGHT_DP,
      )
    prefs.edit().putFloat(KEY_BAR_MAX_HEIGHT_DP, clamped).apply()
    _settings.value = readSettings()
  }

  fun setBarWidthDp(widthDp: Float) {
    val clamped =
      widthDp.coerceIn(OverlaySettings.MIN_BAR_WIDTH_DP, OverlaySettings.MAX_BAR_WIDTH_DP)
    prefs.edit().putFloat(KEY_BAR_WIDTH_DP, clamped).apply()
    _settings.value = readSettings()
  }

  fun setPositionPx(xOffsetPx: Int, yOffsetPx: Int) {
    prefs.edit().putInt(KEY_X_OFFSET, xOffsetPx).putInt(KEY_Y_OFFSET, yOffsetPx).apply()
    _settings.value = readSettings()
  }

  fun unregister() {
    prefs.unregisterOnSharedPreferenceChangeListener(listener)
  }

  companion object {
    private const val PREFS_NAME = "lumina_dia_overlay_prefs"
    private const val KEY_EDGE = "overlay_edge"
    private const val KEY_PALETTE = "glow_palette"
    private const val KEY_PRIMARY_COLOR = "day_primary_color_argb"
    private const val KEY_SECONDARY_COLOR = "day_secondary_color_argb"
    private const val KEY_DESIGN_MODE = "glow_design_mode"
    private const val KEY_BUBBLE_STYLE = "bubble_visual_style"
    private const val KEY_BAR_MAX_HEIGHT_DP = "bar_max_height_dp"
    private const val KEY_BAR_WIDTH_DP = "bar_width_dp"
    private const val KEY_X_OFFSET = "overlay_x_offset"
    private const val KEY_Y_OFFSET = "overlay_y_offset"

    private val _isOverlayRunning = MutableStateFlow(false)
    val isOverlayRunning: StateFlow<Boolean> = _isOverlayRunning.asStateFlow()

    fun setOverlayRunning(running: Boolean) {
      _isOverlayRunning.value = running
    }
  }
}
