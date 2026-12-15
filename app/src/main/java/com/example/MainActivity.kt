package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainScreen
import com.example.ui.MainViewModel
import com.example.ui.theme.LuminaDiaTheme

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels()

  private var pendingStartAfterPermission = false

  private val overlayPermissionLauncher =
    registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      viewModel.refreshPermissions()
      if (pendingStartAfterPermission && Settings.canDrawOverlays(this)) {
        pendingStartAfterPermission = false
        startWithNotificationCheck()
      } else {
        pendingStartAfterPermission = false
      }
    }

  private val exactAlarmPermissionLauncher =
    registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      viewModel.refreshPermissions()
    }

  private val notificationPermissionLauncher =
    registerForActivityResult(ActivityResultContracts.RequestPermission()) {
      viewModel.refreshPermissions()
      if (pendingStartAfterPermission) {
        pendingStartAfterPermission = false
        viewModel.startOverlay()
      }
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )

    setContent {
      LuminaDiaTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val lifecycleOwner = LocalLifecycleOwner.current

        DisposableEffect(lifecycleOwner) {
          val observer = LifecycleEventObserver { _, event ->
            when (event) {
              Lifecycle.Event.ON_START -> viewModel.setTickerActive(true)
              Lifecycle.Event.ON_RESUME -> viewModel.refreshPermissions()
              Lifecycle.Event.ON_STOP -> viewModel.setTickerActive(false)
              else -> Unit
            }
          }
          lifecycleOwner.lifecycle.addObserver(observer)
          onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        MainScreen(
          uiState = uiState,
          onStartOverlayClick = ::handleStartOverlayClick,
          onStopOverlayClick = { viewModel.stopOverlay() },
          onRequestOverlayPermission = ::launchOverlayPermissionSettings,
          onRequestNotificationPermission = ::requestNotificationPermission,
          onRequestExactAlarmPermission = ::launchExactAlarmSettings,
          onSelectEdge = { edge -> viewModel.selectEdge(edge) },
          onSelectPalette = { palette -> viewModel.selectPalette(palette) },
          onCustomColorsChange = { primary, secondary -> viewModel.updateCustomColors(primary, secondary) },
          onSelectDesignMode = { mode -> viewModel.selectDesignMode(mode) },
          onSelectBubbleStyle = { style -> viewModel.selectBubbleStyle(style) },
          onBarMaxHeightChange = { heightDp -> viewModel.updateBarMaxHeightDp(heightDp) },
          onBarWidthChange = { widthDp -> viewModel.updateBarWidthDp(widthDp) },
          onSaveHabit = { habit -> viewModel.saveHabit(habit) },
          onDeleteHabit = { id -> viewModel.deleteHabit(id) },
          onToggleHabit = { id, enabled -> viewModel.toggleHabit(id, enabled) },
          onPreviewHabitBubble = { id ->
            if (!Settings.canDrawOverlays(this)) {
              launchOverlayPermissionSettings()
            } else {
              viewModel.previewHabitBubble(id)
            }
          },
        )
      }
    }
  }

  private fun handleStartOverlayClick() {
    if (!Settings.canDrawOverlays(this)) {
      pendingStartAfterPermission = true
      launchOverlayPermissionSettings()
      return
    }
    startWithNotificationCheck()
  }

  private fun startWithNotificationCheck() {
    val state = viewModel.uiState.value.permissions
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        state.isNotificationPermissionRequired &&
        !state.hasNotificationPermission
    ) {
      pendingStartAfterPermission = true
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      viewModel.startOverlay()
    }
  }

  private fun launchOverlayPermissionSettings() {
    val intent =
      Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:$packageName"),
      )
    overlayPermissionLauncher.launch(intent)
  }

  private fun launchExactAlarmSettings() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val intent =
        Intent(
          Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
          Uri.parse("package:$packageName"),
        )
      exactAlarmPermissionLauncher.launch(intent)
    }
  }

  private fun requestNotificationPermission() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }
}
