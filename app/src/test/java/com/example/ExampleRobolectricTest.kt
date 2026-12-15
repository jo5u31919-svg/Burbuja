package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.BubbleVisualStyle
import com.example.data.habits.HabitEntity
import com.example.habits.HabitScheduleCalculator
import com.example.ui.HabitEditorDialog
import com.example.ui.MainScreen
import com.example.ui.MainUiState
import com.example.ui.PermissionState
import com.example.ui.theme.LuminaDiaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Lumina Día", appName)
  }

  @Test
  fun `main screen displays countdown habits streaks color pickers bubble styles and permissions`() {
    val todayKey = HabitScheduleCalculator.currentDateKey()
    val sampleHabit =
      HabitEntity(
        id = 1L,
        title = "Hidratarse",
        note = "Beber un vaso de agua",
        hour = 14,
        minute = 30,
        colorArgb = 0xFF34D399.toInt(),
        currentStreak = 4,
        bestStreak = 7,
        totalCompletedDays = 12,
        lastCompletedDateKey = todayKey,
      )
    var selectedStyle: BubbleVisualStyle? = null

    composeTestRule.setContent {
      LuminaDiaTheme {
        MainScreen(
          uiState =
            MainUiState(
              permissions =
                PermissionState(
                  hasOverlayPermission = false,
                  hasNotificationPermission = false,
                  isNotificationPermissionRequired = true,
                  canScheduleExactAlarms = false,
                  isExactAlarmPermissionSupported = true,
                ),
              habits = listOf(sampleHabit),
            ),
          onStartOverlayClick = {},
          onStopOverlayClick = {},
          onRequestOverlayPermission = {},
          onRequestNotificationPermission = {},
          onRequestExactAlarmPermission = {},
          onSelectEdge = {},
          onSelectPalette = {},
          onCustomColorsChange = { _, _ -> },
          onSelectDesignMode = {},
          onSelectBubbleStyle = { selectedStyle = it },
          onBubbleSizeChange = {},
          onSaveHabit = {},
          onDeleteHabit = {},
          onToggleHabit = { _, _ -> },
          onPreviewHabitBubble = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("hero_countdown_text").assertIsDisplayed()
    composeTestRule.onNodeWithTag("start_overlay_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("add_habit_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("habit_card_1").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Hidratarse").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("habit_streak_1").performScrollTo().assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("preview_interactive_card")
      .performScrollTo()
      .assertIsDisplayed()
    val context = ApplicationProvider.getApplicationContext<Context>()
    composeTestRule
      .onNodeWithTag("preview_stage_hint", useUnmergedTree = true)
      .assertTextEquals(context.getString(R.string.preview_hint_orb))
    composeTestRule.onNodeWithTag("preview_interactive_card").performClick()
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("preview_stage_hint", useUnmergedTree = true)
      .assertTextEquals(context.getString(R.string.preview_hint_time))
    composeTestRule.onNodeWithTag("preview_interactive_card").performClick()
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("preview_stage_hint", useUnmergedTree = true)
      .assertTextEquals(context.getString(R.string.preview_hint_orb))

    composeTestRule.onNodeWithTag("day_primary_picker").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("day_secondary_picker").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("bubble_style_classic").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("bubble_style_ring").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("bubble_style_orbit").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("bubble_style_arc").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("bubble_style_black_hole").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("bubble_style_orbit").performClick()
    composeTestRule.waitForIdle()
    assertEquals(BubbleVisualStyle.DOUBLE_ORBIT, selectedStyle)

    composeTestRule.onNodeWithTag("bubble_style_black_hole").performClick()
    composeTestRule.waitForIdle()
    assertEquals(BubbleVisualStyle.BLACK_HOLE, selectedStyle)

    composeTestRule.onNodeWithTag("bubble_size_slider").performScrollTo().assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("grant_overlay_permission_button")
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("grant_exact_alarm_permission_button")
      .performScrollTo()
      .assertIsDisplayed()
  }

  @Test
  fun `habit editor shows explicit AM PM selector, live 5-min preview, and saves accurate 24h hour`() {
    var savedHabit: HabitEntity? = null

    composeTestRule.setContent {
      LuminaDiaTheme {
        HabitEditorDialog(
          initialHabit = null,
          onDismiss = {},
          onSave = { savedHabit = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("habit_period_am_button").performScrollTo().assertIsSelected()
    composeTestRule.onNodeWithTag("habit_period_pm_button").performScrollTo().assertIsNotSelected()
    composeTestRule
      .onNodeWithTag("habit_selected_time_preview")
      .performScrollTo()
      .assertTextEquals("09:00 AM")
    composeTestRule
      .onNodeWithTag("habit_reminder_time_preview")
      .performScrollTo()
      .assertTextEquals("08:55 AM")

    // Switch to PM and increment minute by 5 -> 09:05 PM (hour24 = 21, bubble at 09:00 PM)
    composeTestRule.onNodeWithTag("habit_period_pm_button").performScrollTo().performClick()
    repeat(5) {
      composeTestRule.onNodeWithTag("habit_minute_increment").performScrollTo().performClick()
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("habit_period_pm_button").assertIsSelected()
    composeTestRule.onNodeWithTag("habit_period_am_button").assertIsNotSelected()
    composeTestRule.onNodeWithTag("habit_selected_time_preview").assertTextEquals("09:05 PM")
    composeTestRule.onNodeWithTag("habit_reminder_time_preview").assertTextEquals("09:00 PM")

    composeTestRule
      .onNodeWithTag("habit_title_input")
      .performScrollTo()
      .performTextInput("Meditación nocturna")
    composeTestRule.onNodeWithTag("save_habit_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    assertEquals("Meditación nocturna", savedHabit?.title)
    assertEquals(21, savedHabit?.hour)
    assertEquals(5, savedHabit?.minute)
  }

  @Test
  fun `habit editor edits midnight AM habit accurately`() {
    var savedHabit: HabitEntity? = null
    val midnightHabit =
      HabitEntity(
        id = 9L,
        title = "Descanso",
        hour = 0,
        minute = 0,
      )

    composeTestRule.setContent {
      LuminaDiaTheme {
        HabitEditorDialog(
          initialHabit = midnightHabit,
          onDismiss = {},
          onSave = { savedHabit = it },
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("habit_hour_value").performScrollTo().assertTextEquals("12")
    composeTestRule.onNodeWithTag("habit_period_am_button").performScrollTo().assertIsSelected()
    composeTestRule
      .onNodeWithTag("habit_selected_time_preview")
      .performScrollTo()
      .assertTextEquals("12:00 AM")
    composeTestRule
      .onNodeWithTag("habit_reminder_time_preview")
      .performScrollTo()
      .assertTextEquals("11:55 PM")

    // Switch 12:00 AM -> 12:00 PM (hour24 = 12, bubble at 11:55 AM)
    composeTestRule.onNodeWithTag("habit_period_pm_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("habit_selected_time_preview").assertTextEquals("12:00 PM")
    composeTestRule.onNodeWithTag("habit_reminder_time_preview").assertTextEquals("11:55 AM")

    composeTestRule.onNodeWithTag("save_habit_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    assertEquals(12, savedHabit?.hour)
    assertEquals(0, savedHabit?.minute)
  }
}
