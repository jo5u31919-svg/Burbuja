package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BubbleVisualStyle
import com.example.data.GlowDesignMode
import com.example.data.GlowPalette
import com.example.data.OverlayEdge
import com.example.data.OverlayPreferences
import com.example.data.OverlaySettings
import com.example.data.habits.HabitEntity
import com.example.data.habits.HabitRepository
import com.example.domain.DayProgress
import com.example.domain.DayProgressCalculator
import com.example.overlay.DayOverlayService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PermissionState(
  val hasOverlayPermission: Boolean = false,
  val hasNotificationPermission: Boolean = true,
  val isNotificationPermissionRequired: Boolean = false,
  val canScheduleExactAlarms: Boolean = true,
  val isExactAlarmPermissionSupported: Boolean = false,
)

data class MainUiState(
  val dayProgress: DayProgress = DayProgressCalculator.calculate(),
  val overlaySettings: OverlaySettings = OverlaySettings(),
  val isOverlayRunning: Boolean = false,
  val permissions: PermissionState = PermissionState(),
  val habits: List<HabitEntity> = emptyList(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val preferences = OverlayPreferences(application)
  private val habitRepository = HabitRepository.create(application)

  private val dayProgressFlow = MutableStateFlow(DayProgressCalculator.calculate())
  private val permissionsFlow = MutableStateFlow(readPermissions())

  private var tickerJob: Job? = null

  val uiState: StateFlow<MainUiState> =
    combine(
        dayProgressFlow,
        preferences.settings,
        OverlayPreferences.isOverlayRunning,
        permissionsFlow,
        habitRepository.habits,
      ) { progress, settings, running, permissions, habits ->
        MainUiState(
          dayProgress = progress,
          overlaySettings = settings,
          isOverlayRunning = running,
          permissions = permissions,
          habits = habits,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue =
          MainUiState(
            dayProgress = dayProgressFlow.value,
            overlaySettings = preferences.settings.value,
            isOverlayRunning = OverlayPreferences.isOverlayRunning.value,
            permissions = permissionsFlow.value,
          ),
      )

  fun setTickerActive(active: Boolean) {
    if (active) {
      if (tickerJob?.isActive == true) return
      tickerJob =
        viewModelScope.launch {
          while (isActive) {
            dayProgressFlow.value = DayProgressCalculator.calculate()
            delay(DayProgressCalculator.millisUntilNextSecondTick())
          }
        }
    } else {
      tickerJob?.cancel()
      tickerJob = null
    }
  }

  fun refreshPermissions() {
    permissionsFlow.value = readPermissions()
  }

  fun startOverlay() {
    val context = getApplication<Application>()
    if (Settings.canDrawOverlays(context)) {
      DayOverlayService.start(context)
    }
  }

  fun stopOverlay() {
    DayOverlayService.stop(getApplication())
  }

  fun selectEdge(edge: OverlayEdge) {
    preferences.setEdge(edge)
  }

  fun selectPalette(palette: GlowPalette) {
    preferences.setPalette(palette)
  }

  fun updateCustomColors(primaryArgb: Int, secondaryArgb: Int) {
    preferences.setCustomColors(primaryArgb, secondaryArgb)
  }

  fun selectDesignMode(designMode: GlowDesignMode) {
    preferences.setDesignMode(designMode)
  }

  fun selectBubbleStyle(bubbleStyle: BubbleVisualStyle) {
    preferences.setBubbleStyle(bubbleStyle)
  }

  fun updateBarMaxHeightDp(heightDp: Float) {
    preferences.setBarMaxHeightDp(heightDp)
  }

  fun updateBarWidthDp(widthDp: Float) {
    preferences.setBarWidthDp(widthDp)
  }

  fun saveHabit(habit: HabitEntity) {
    viewModelScope.launch(Dispatchers.IO) { habitRepository.saveHabit(habit) }
  }

  fun deleteHabit(habitId: Long) {
    viewModelScope.launch(Dispatchers.IO) { habitRepository.deleteHabit(habitId) }
  }

  fun toggleHabit(habitId: Long, enabled: Boolean) {
    viewModelScope.launch(Dispatchers.IO) { habitRepository.setHabitEnabled(habitId, enabled) }
  }

  fun previewHabitBubble(habitId: Long) {
    val context = getApplication<Application>()
    if (Settings.canDrawOverlays(context)) {
      DayOverlayService.showHabitReminder(context, habitId)
    }
  }

  private fun readPermissions(): PermissionState {
    val context = getApplication<Application>()
    val overlayGranted = Settings.canDrawOverlays(context)
    val needsNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val notifGranted =
      if (needsNotif) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    val exactAlarmSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val exactAlarmGranted = habitRepository.canScheduleExactAlarms()
    return PermissionState(
      hasOverlayPermission = overlayGranted,
      hasNotificationPermission = notifGranted,
      isNotificationPermissionRequired = needsNotif,
      canScheduleExactAlarms = exactAlarmGranted,
      isExactAlarmPermissionSupported = exactAlarmSupported,
    )
  }

  override fun onCleared() {
    tickerJob?.cancel()
    preferences.unregister()
    super.onCleared()
  }
}
