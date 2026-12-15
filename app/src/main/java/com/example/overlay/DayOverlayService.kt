package com.example.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.OverlayEdge
import com.example.data.OverlayPreferences
import com.example.data.OverlaySettings
import com.example.data.habits.HabitEntity
import com.example.data.habits.HabitRepository
import com.example.domain.DayProgress
import com.example.domain.DayProgressCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DayOverlayService : Service() {

  private data class HabitBubbleEntry(
    val habitId: Long,
    val view: HabitOverlayView,
    val params: WindowManager.LayoutParams,
  )

  private lateinit var windowManager: WindowManager
  private lateinit var notificationManager: NotificationManager
  private lateinit var preferences: OverlayPreferences
  private lateinit var habitRepository: HabitRepository

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var tickerJob: Job? = null
  private var settingsJob: Job? = null
  private var habitsObserveJob: Job? = null

  private var dayOverlayView: DayOverlayView? = null
  private var dayLayoutParams: WindowManager.LayoutParams? = null
  private val habitBubbles = mutableListOf<HabitBubbleEntry>()

  private var clusterX: Int = 0
  private var clusterY: Int = 0
  private var isClusterPositionInitialized: Boolean = false
  private var focusedBubbleKey: String? = null

  private var showDayOverlay: Boolean = false
  private var isScreenInteractive: Boolean = true
  private var lastNotifiedMinuteKey: Int = -1

  private val systemEventsReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        when (intent?.action) {
          Intent.ACTION_SCREEN_OFF -> {
            isScreenInteractive = false
            dayOverlayView?.setPulseEnabled(false)
            habitBubbles.forEach { it.view.setPulseEnabled(false) }
            stopTicker()
          }
          Intent.ACTION_SCREEN_ON -> {
            isScreenInteractive = true
            updateAllBubbleVisibilityAndPulse()
            if (showDayOverlay) startTicker()
          }
          Intent.ACTION_TIME_CHANGED,
          Intent.ACTION_TIMEZONE_CHANGED -> {
            if (showDayOverlay) refreshProgressNow()
          }
        }
      }
    }

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
    preferences = OverlayPreferences(this)
    habitRepository = HabitRepository.create(this)

    val powerManager = getSystemService(POWER_SERVICE) as? PowerManager
    isScreenInteractive = powerManager?.isInteractive ?: true

    initClusterPositionFromSettings(preferences.settings.value)
    createNotificationChannel()
    registerSystemReceiver()
    observeSettings()
    observeHabitsForLiveColorUpdates()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      showDayOverlay = false
      if (focusedBubbleKey == KEY_DAY) {
        focusedBubbleKey = null
      }
      detachDayOverlay()
      stopTicker()
      OverlayPreferences.setOverlayRunning(false)
      updateAllBubbleVisibilityAndPulse()
      layoutIdleCluster()
      if (habitBubbles.isEmpty()) {
        stopSelf()
      }
      return START_NOT_STICKY
    }

    if (!Settings.canDrawOverlays(this)) {
      OverlayPreferences.setOverlayRunning(false)
      stopSelf()
      return START_NOT_STICKY
    }

    ensureForegroundStarted()

    when (intent?.action) {
      ACTION_SHOW_HABIT_REMINDER -> {
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        if (habitId > 0L) {
          loadAndShowHabitOverlay(habitId)
        } else if (!showDayOverlay && habitBubbles.isEmpty()) {
          stopSelf()
        }
      }
      ACTION_DISMISS_HABIT_REMINDER -> {
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        if (habitId > 0L) {
          detachHabitBubble(habitId)
        } else {
          detachAllHabitBubbles()
        }
        if (!showDayOverlay && habitBubbles.isEmpty()) {
          stopSelf()
        }
      }
      else -> {
        showDayOverlay = true
        if (dayOverlayView == null) {
          attachDayOverlay(preferences.settings.value)
        }
        OverlayPreferences.setOverlayRunning(true)
        updateAllBubbleVisibilityAndPulse()
        layoutIdleCluster()
        if (isScreenInteractive) {
          startTicker()
        }
      }
    }

    return START_STICKY
  }

  override fun onDestroy() {
    stopTicker()
    settingsJob?.cancel()
    habitsObserveJob?.cancel()
    detachDayOverlay()
    detachAllHabitBubbles()
    unregisterSystemReceiver()
    preferences.unregister()
    OverlayPreferences.setOverlayRunning(false)
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun currentDayOrbSizePx(): Int =
    dayOverlayView?.orbSizePx()
      ?: (preferences.settings.value.bubbleSizeDp * resources.displayMetrics.density)
        .toInt()
        .coerceAtLeast((36 * resources.displayMetrics.density).toInt())

  private fun currentHabitOrbSizePx(): Int = (56 * resources.displayMetrics.density).toInt()

  private fun initClusterPositionFromSettings(settings: OverlaySettings) {
    val metrics = resources.displayMetrics
    val orbSize = (settings.bubbleSizeDp * metrics.density).toInt().coerceAtLeast((36 * metrics.density).toInt())
    val sideMargin = (8 * metrics.density).toInt()
    val defaultX =
      if (settings.edge == OverlayEdge.RIGHT) {
        (metrics.widthPixels - orbSize - sideMargin).coerceAtLeast(sideMargin)
      } else {
        sideMargin
      }
    clusterX =
      if (settings.xOffsetPx == OverlaySettings.UNSET_X_OFFSET) {
        defaultX
      } else {
        clampX(settings.xOffsetPx, orbSize)
      }
    clusterY = clampSingleY(settings.yOffsetPx, orbSize)
    isClusterPositionInitialized = true
  }

  private fun ensureForegroundStarted() {
    val initialProgress = DayProgressCalculator.calculate()
    val notification = buildNotification(initialProgress)
    val fgsType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
      } else {
        0
      }
    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    lastNotifiedMinuteKey = initialProgress.hours * 60 + initialProgress.minutes
  }

  private fun observeSettings() {
    settingsJob?.cancel()
    settingsJob =
      serviceScope.launch {
        preferences.settings.collect { settings ->
          val metrics = resources.displayMetrics
          val orbSize =
            (settings.bubbleSizeDp * metrics.density).toInt().coerceAtLeast((36 * metrics.density).toInt())
          if (settings.xOffsetPx == OverlaySettings.UNSET_X_OFFSET && isClusterPositionInitialized) {
            val sideMargin = (8 * metrics.density).toInt()
            clusterX =
              if (settings.edge == OverlayEdge.RIGHT) {
                (metrics.widthPixels - orbSize - sideMargin).coerceAtLeast(sideMargin)
              } else {
                sideMargin
              }
          }
          applySettingsToDayOverlay(settings)
          habitBubbles.forEach { it.view.updateBubbleStyle(settings.bubbleStyle) }
          if (focusedBubbleKey == null) {
            layoutIdleCluster()
          }
        }
      }
  }

  private fun observeHabitsForLiveColorUpdates() {
    habitsObserveJob?.cancel()
    habitsObserveJob =
      serviceScope.launch {
        habitRepository.habits.collect { list ->
          val map = list.associateBy { it.id }
          habitBubbles.forEach { entry ->
            map[entry.habitId]?.let { updatedHabit -> entry.view.setHabit(updatedHabit) }
          }
        }
      }
  }

  private fun loadAndShowHabitOverlay(habitId: Long) {
    serviceScope.launch {
      val habit = withContext(Dispatchers.IO) { habitRepository.getById(habitId) }
      if (habit == null) {
        if (!showDayOverlay && habitBubbles.isEmpty()) stopSelf()
        return@launch
      }
      attachOrUpdateHabitOverlay(habit)
    }
  }

  @SuppressLint("RtlHardcoded")
  private fun attachDayOverlay(settings: OverlaySettings) {
    val view =
      DayOverlayView(
        context = this,
        onGroupDrag = { deltaX, deltaY -> moveClusterBy(deltaX, deltaY) },
        onDragFinished = { saveClusterPosition() },
        onActiveStateChanged = { isActive -> handleBubbleActiveStateChanged(KEY_DAY, isActive) },
        onWindowBoundsUpdateNeeded = { newWidthPx, newHeightPx, xShiftPx, yShiftPx ->
          val currentParams = dayLayoutParams ?: return@DayOverlayView
          val targetView = dayOverlayView ?: return@DayOverlayView
          currentParams.width = newWidthPx
          currentParams.height = newHeightPx
          currentParams.x = clampX(currentParams.x + xShiftPx, newWidthPx)
          currentParams.y = clampSingleY(currentParams.y + yShiftPx, newHeightPx)
          runCatching { windowManager.updateViewLayout(targetView, currentParams) }
        },
      ).apply {
        updateSettings(settings)
        updateExpandSide(shouldExpandToLeft())
        updateProgress(DayProgressCalculator.calculate())
      }

    val params =
      createOverlayLayoutParams(
        widthPx = view.currentWindowWidthPx(),
        heightPx = view.currentWindowHeightPx(),
        xPx = clusterX,
        yPx = clusterY,
      )

    dayLayoutParams = params
    dayOverlayView = view
    windowManager.addView(view, params)
    updateAllBubbleVisibilityAndPulse()
  }

  private fun attachOrUpdateHabitOverlay(habit: HabitEntity) {
    val existing = habitBubbles.firstOrNull { it.habitId == habit.id }
    if (existing != null) {
      existing.view.setHabit(habit)
      existing.view.updateBubbleStyle(preferences.settings.value.bubbleStyle)
      existing.view.updateExpandSide(shouldExpandToLeft())
      updateAllBubbleVisibilityAndPulse()
      return
    }

    val key = habitKey(habit.id)
    val view =
      HabitOverlayView(
        context = this,
        onGroupDrag = { deltaX, deltaY -> moveClusterBy(deltaX, deltaY) },
        onDragFinished = { saveClusterPosition() },
        onActiveStateChanged = { isActive -> handleBubbleActiveStateChanged(key, isActive) },
        onCompleteRequested = { habitId ->
          serviceScope.launch(Dispatchers.IO) { habitRepository.completeHabitToday(habitId) }
        },
        onSnoozeRequested = { habitId, minutes ->
          serviceScope.launch {
            withContext(Dispatchers.IO) { habitRepository.snoozeHabit(habitId, minutes) }
            detachHabitBubble(habitId)
            if (!showDayOverlay && habitBubbles.isEmpty()) {
              stopSelf()
            }
          }
        },
        onDismissFinished = {
          detachHabitBubble(habit.id)
          if (!showDayOverlay && habitBubbles.isEmpty()) {
            stopSelf()
          }
        },
        onWindowBoundsUpdateNeeded = { newWidthPx, newHeightPx, xShiftPx, yShiftPx ->
          val entry = habitBubbles.firstOrNull { it.habitId == habit.id } ?: return@HabitOverlayView
          entry.params.width = newWidthPx
          entry.params.height = newHeightPx
          entry.params.x = clampX(entry.params.x + xShiftPx, newWidthPx)
          entry.params.y = clampSingleY(entry.params.y + yShiftPx, newHeightPx)
          runCatching { windowManager.updateViewLayout(entry.view, entry.params) }
        },
      ).apply {
        setHabit(habit)
        updateBubbleStyle(preferences.settings.value.bubbleStyle)
        updateExpandSide(shouldExpandToLeft())
      }

    val params =
      createOverlayLayoutParams(
        widthPx = view.currentWindowWidthPx(),
        heightPx = view.currentWindowHeightPx(),
        xPx = clusterX,
        yPx = clusterY,
      )

    habitBubbles.add(HabitBubbleEntry(habit.id, view, params))
    windowManager.addView(view, params)
    updateAllBubbleVisibilityAndPulse()
    if (focusedBubbleKey == null) {
      layoutIdleCluster()
    }
  }

  private fun handleBubbleActiveStateChanged(bubbleKey: String, isActive: Boolean) {
    focusedBubbleKey = if (isActive) bubbleKey else null
    updateAllBubbleVisibilityAndPulse()
    if (!isActive) {
      layoutIdleCluster()
    }
  }

  private fun updateAllBubbleVisibilityAndPulse() {
    val focused = focusedBubbleKey
    dayOverlayView?.let { view ->
      val visible = focused == null || focused == KEY_DAY
      view.visibility = if (visible) View.VISIBLE else View.GONE
      view.setPulseEnabled(visible && isScreenInteractive)
    }
    habitBubbles.forEach { entry ->
      val visible = focused == null || focused == habitKey(entry.habitId)
      entry.view.visibility = if (visible) View.VISIBLE else View.GONE
      entry.view.setPulseEnabled(visible && isScreenInteractive)
    }
  }

  private fun moveClusterBy(deltaX: Int, deltaY: Int) {
    val metrics = resources.displayMetrics
    val dayOrbSize = currentDayOrbSizePx()
    val habitOrbSize = currentHabitOrbSizePx()
    val gap = (16 * metrics.density).toInt()

    // If a single bubble is currently expanded/active, drag it smoothly across the whole screen
    val focused = focusedBubbleKey
    if (focused == KEY_DAY) {
      val view = dayOverlayView ?: return
      val params = dayLayoutParams ?: return
      params.x = clampX(params.x + deltaX, params.width)
      params.y = clampSingleY(params.y + deltaY, params.height)
      runCatching { windowManager.updateViewLayout(view, params) }
      clusterX =
        if (shouldExpandToLeftForX(params.x + params.width / 2)) {
          clampX(params.x + params.width - dayOrbSize, dayOrbSize)
        } else {
          clampX(params.x, dayOrbSize)
        }
      view.updateExpandSide(shouldExpandToLeft())
      return
    }

    if (focused != null && focused.startsWith(KEY_HABIT_PREFIX)) {
      val id = focused.removePrefix(KEY_HABIT_PREFIX).toLongOrNull() ?: return
      val entry = habitBubbles.firstOrNull { it.habitId == id } ?: return
      entry.params.x = clampX(entry.params.x + deltaX, entry.params.width)
      entry.params.y = clampSingleY(entry.params.y + deltaY, entry.params.height)
      runCatching { windowManager.updateViewLayout(entry.view, entry.params) }
      clusterX =
        if (shouldExpandToLeftForX(entry.params.x + entry.params.width / 2)) {
          clampX(entry.params.x + entry.params.width - habitOrbSize, habitOrbSize)
        } else {
          clampX(entry.params.x, habitOrbSize)
        }
      entry.view.updateExpandSide(shouldExpandToLeft())
      return
    }

    // Idle cluster: move ALL bubbles together anywhere on screen while preserving vertical spacing
    val hasDay = dayOverlayView != null
    val totalCount = (if (hasDay) 1 else 0) + habitBubbles.size
    val widestOrb =
      maxOf(
        if (hasDay) dayOrbSize else 0,
        if (habitBubbles.isNotEmpty()) habitOrbSize else 0,
      ).coerceAtLeast(habitOrbSize)
    val totalClusterHeight =
      (if (hasDay) dayOrbSize else 0) +
        habitBubbles.size * habitOrbSize +
        ((totalCount - 1).coerceAtLeast(0)) * gap

    clusterX = clampX(clusterX + deltaX, widestOrb)
    clusterY = clampSingleY(clusterY + deltaY, totalClusterHeight)
    layoutIdleCluster()
  }

  private fun layoutIdleCluster() {
    val metrics = resources.displayMetrics
    val dayOrbSize = currentDayOrbSizePx()
    val habitOrbSize = currentHabitOrbSizePx()
    val gap = (16 * metrics.density).toInt()

    val hasDay = dayOverlayView != null
    val totalCount = (if (hasDay) 1 else 0) + habitBubbles.size
    if (totalCount == 0) return

    val widestOrb =
      maxOf(
        if (hasDay) dayOrbSize else 0,
        if (habitBubbles.isNotEmpty()) habitOrbSize else 0,
      ).coerceAtLeast(habitOrbSize)
    val totalClusterHeight =
      (if (hasDay) dayOrbSize else 0) +
        habitBubbles.size * habitOrbSize +
        ((totalCount - 1).coerceAtLeast(0)) * gap

    clusterX = clampX(clusterX, widestOrb)
    clusterY = clampSingleY(clusterY, totalClusterHeight)

    val expandLeft = shouldExpandToLeft()
    val clusterCenterX = clusterX + widestOrb / 2
    var nextY = clusterY

    dayOverlayView?.let { view ->
      view.updateExpandSide(expandLeft)
      if (view.currentStage == OverlayStage.ENERGY_ORB) {
        dayLayoutParams?.let { params ->
          params.x = clampX(clusterCenterX - dayOrbSize / 2, dayOrbSize)
          params.y = nextY
          params.width = dayOrbSize
          params.height = dayOrbSize
          runCatching { windowManager.updateViewLayout(view, params) }
        }
      }
      nextY += dayOrbSize + gap
    }

    habitBubbles.forEach { entry ->
      entry.view.updateExpandSide(expandLeft)
      if (entry.view.currentStage == HabitOverlayStage.HABIT_ORB) {
        entry.params.x = clampX(clusterCenterX - habitOrbSize / 2, habitOrbSize)
        entry.params.y = nextY
        entry.params.width = habitOrbSize
        entry.params.height = habitOrbSize
        runCatching { windowManager.updateViewLayout(entry.view, entry.params) }
      }
      nextY += habitOrbSize + gap
    }
  }

  private fun saveClusterPosition() {
    preferences.setPositionPx(clusterX, clusterY)
  }

  private fun shouldExpandToLeft(): Boolean {
    val orbSize = currentDayOrbSizePx()
    return shouldExpandToLeftForX(clusterX + orbSize / 2)
  }

  private fun shouldExpandToLeftForX(centerX: Int): Boolean {
    return centerX >= resources.displayMetrics.widthPixels / 2
  }

  @SuppressLint("RtlHardcoded")
  private fun createOverlayLayoutParams(
    widthPx: Int,
    heightPx: Int,
    xPx: Int,
    yPx: Int,
  ): WindowManager.LayoutParams {
    val windowType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        @Suppress("DEPRECATION")
        WindowManager.LayoutParams.TYPE_PHONE
      }

    return WindowManager.LayoutParams(
      widthPx,
      heightPx,
      windowType,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.LEFT or Gravity.TOP
      x = xPx
      y = yPx
    }
  }

  private fun applySettingsToDayOverlay(settings: OverlaySettings) {
    val view = dayOverlayView ?: return
    val params = dayLayoutParams ?: return
    view.updateSettings(settings)

    val desiredW = view.currentWindowWidthPx()
    val desiredH = view.currentWindowHeightPx()
    val clampedX = clampX(params.x, desiredW)
    val clampedY = clampSingleY(params.y, desiredH)

    if (
      params.width != desiredW ||
        params.height != desiredH ||
        params.x != clampedX ||
        params.y != clampedY
    ) {
      params.width = desiredW
      params.height = desiredH
      params.x = clampedX
      params.y = clampedY
      runCatching { windowManager.updateViewLayout(view, params) }
    }
  }

  private fun detachDayOverlay() {
    val view = dayOverlayView ?: return
    runCatching { windowManager.removeViewImmediate(view) }
    dayOverlayView = null
    dayLayoutParams = null
  }

  private fun detachHabitBubble(habitId: Long) {
    val idx = habitBubbles.indexOfFirst { it.habitId == habitId }
    if (idx < 0) return
    val entry = habitBubbles.removeAt(idx)
    runCatching { windowManager.removeViewImmediate(entry.view) }
    if (focusedBubbleKey == habitKey(habitId)) {
      focusedBubbleKey = null
    }
    updateAllBubbleVisibilityAndPulse()
    layoutIdleCluster()
  }

  private fun detachAllHabitBubbles() {
    habitBubbles.forEach { entry ->
      runCatching { windowManager.removeViewImmediate(entry.view) }
    }
    habitBubbles.clear()
    if (focusedBubbleKey?.startsWith(KEY_HABIT_PREFIX) == true) {
      focusedBubbleKey = null
    }
  }

  private fun clampX(desiredX: Int, viewWidthPx: Int): Int {
    val metrics = resources.displayMetrics
    val sideMargin = (6 * metrics.density).toInt()
    val maxX = (metrics.widthPixels - viewWidthPx - sideMargin).coerceAtLeast(sideMargin)
    return desiredX.coerceIn(sideMargin, maxX)
  }

  private fun clampSingleY(desiredY: Int, viewHeightPx: Int): Int {
    val metrics = resources.displayMetrics
    val topMargin = (36 * metrics.density).toInt()
    val bottomMargin = (48 * metrics.density).toInt()
    val maxY = (metrics.heightPixels - viewHeightPx - bottomMargin).coerceAtLeast(topMargin)
    return desiredY.coerceIn(topMargin, maxY)
  }

  private fun startTicker() {
    if (tickerJob?.isActive == true) return
    tickerJob =
      serviceScope.launch {
        while (isActive) {
          refreshProgressNow()
          val sleepMs = DayProgressCalculator.millisUntilNextSecondTick()
          delay(sleepMs)
        }
      }
  }

  private fun stopTicker() {
    tickerJob?.cancel()
    tickerJob = null
  }

  private fun refreshProgressNow() {
    val progress = DayProgressCalculator.calculate()
    dayOverlayView?.updateProgress(progress)

    val minuteKey = progress.hours * 60 + progress.minutes
    if (minuteKey != lastNotifiedMinuteKey) {
      lastNotifiedMinuteKey = minuteKey
      notificationManager.notify(NOTIFICATION_ID, buildNotification(progress))
    }
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          getString(R.string.notification_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = getString(R.string.notification_channel_desc)
          setShowBadge(false)
        }
      notificationManager.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(progress: DayProgress): Notification {
    val openIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
    val openPendingIntent =
      PendingIntent.getActivity(
        this,
        REQ_OPEN,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val stopIntent = Intent(this, DayOverlayService::class.java).apply { action = ACTION_STOP }
    val stopPendingIntent =
      PendingIntent.getService(
        this,
        REQ_STOP,
        stopIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_horizon)
      .setContentTitle(getString(R.string.notification_title))
      .setContentText(
        getString(
          R.string.notification_content_format,
          progress.formattedHms,
          progress.formattedRemainingPercent,
        )
      )
      .setContentIntent(openPendingIntent)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .addAction(0, getString(R.string.notification_action_open), openPendingIntent)
      .addAction(0, getString(R.string.notification_action_stop), stopPendingIntent)
      .build()
  }

  private fun registerSystemReceiver() {
    val filter =
      IntentFilter().apply {
        addAction(Intent.ACTION_SCREEN_OFF)
        addAction(Intent.ACTION_SCREEN_ON)
        addAction(Intent.ACTION_TIME_CHANGED)
        addAction(Intent.ACTION_TIMEZONE_CHANGED)
      }
    ContextCompat.registerReceiver(
      this,
      systemEventsReceiver,
      filter,
      ContextCompat.RECEIVER_NOT_EXPORTED,
    )
  }

  private fun unregisterSystemReceiver() {
    runCatching { unregisterReceiver(systemEventsReceiver) }
  }

  companion object {
    const val ACTION_START = "com.example.action.START_DAY_OVERLAY"
    const val ACTION_STOP = "com.example.action.STOP_DAY_OVERLAY"
    const val ACTION_SHOW_HABIT_REMINDER = "com.example.action.SHOW_HABIT_REMINDER"
    const val ACTION_DISMISS_HABIT_REMINDER = "com.example.action.DISMISS_HABIT_REMINDER"
    const val EXTRA_HABIT_ID = "extra_habit_id"

    private const val KEY_DAY = "DAY"
    private const val KEY_HABIT_PREFIX = "HABIT_"
    private fun habitKey(id: Long): String = "$KEY_HABIT_PREFIX$id"

    private const val CHANNEL_ID = "lumina_day_overlay_channel"
    private const val NOTIFICATION_ID = 1042
    private const val REQ_OPEN = 201
    private const val REQ_STOP = 202

    fun start(context: Context) {
      val intent = Intent(context, DayOverlayService::class.java).apply { action = ACTION_START }
      ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
      if (!OverlayPreferences.isOverlayRunning.value) return
      val intent = Intent(context, DayOverlayService::class.java).apply { action = ACTION_STOP }
      runCatching { context.startService(intent) }
    }

    fun showHabitReminder(context: Context, habitId: Long) {
      val intent =
        Intent(context, DayOverlayService::class.java).apply {
          action = ACTION_SHOW_HABIT_REMINDER
          putExtra(EXTRA_HABIT_ID, habitId)
        }
      ContextCompat.startForegroundService(context, intent)
    }
  }
}
