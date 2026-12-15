package com.example.ui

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.habits.HabitEntity
import com.example.habits.HabitScheduleCalculator
import com.example.habits.HabitStreakCalculator
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightOutline
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun HabitsSection(
  habits: List<HabitEntity>,
  sectionAccentColor: Color,
  onSaveHabit: (HabitEntity) -> Unit,
  onDeleteHabit: (Long) -> Unit,
  onToggleHabit: (Long, Boolean) -> Unit,
  onPreviewHabitBubble: (Long) -> Unit,
) {
  var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
  var isEditorOpen by remember { mutableStateOf(false) }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.habits_section_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )

      FilledTonalButton(
        onClick = {
          editingHabit = null
          isEditorOpen = true
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("add_habit_button"),
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.filledTonalButtonColors(
            containerColor = sectionAccentColor.copy(alpha = 0.2f),
            contentColor = sectionAccentColor,
          ),
      ) {
        Icon(
          imageVector = Icons.Outlined.Add,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = stringResource(R.string.habit_add_button),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }

    if (habits.isEmpty()) {
      Card(
        modifier = Modifier.fillMaxWidth().testTag("habits_empty_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MidnightCard.copy(alpha = 0.78f)),
        border = BorderStroke(1.dp, MidnightOutline),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.NotificationsNone,
              contentDescription = null,
              tint = sectionAccentColor,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = stringResource(R.string.habits_empty_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text = stringResource(R.string.habits_empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }
      }
    } else {
      val todayKey = remember { HabitScheduleCalculator.currentDateKey() }
      habits.forEach { habit ->
        HabitCard(
          habit = habit,
          isCompletedToday = habit.lastCompletedDateKey == todayKey,
          onToggle = { enabled -> onToggleHabit(habit.id, enabled) },
          onPreview = { onPreviewHabitBubble(habit.id) },
          onEdit = {
            editingHabit = habit
            isEditorOpen = true
          },
          onDelete = { onDeleteHabit(habit.id) },
        )
      }
    }
  }

  if (isEditorOpen) {
    HabitEditorDialog(
      initialHabit = editingHabit,
      onDismiss = { isEditorOpen = false },
      onSave = { saved ->
        onSaveHabit(saved)
        isEditorOpen = false
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitCard(
  habit: HabitEntity,
  isCompletedToday: Boolean,
  onToggle: (Boolean) -> Unit,
  onPreview: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val habitAccent = Color(habit.colorArgb)
  val effectiveStreak = remember(habit) { HabitStreakCalculator.effectiveCurrentStreak(habit) }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("habit_card_${habit.id}"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MidnightCard),
    border =
      BorderStroke(
        1.dp,
        if (habit.isEnabled) habitAccent.copy(alpha = 0.45f) else MidnightOutline,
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
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = habitAccent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, habitAccent.copy(alpha = 0.55f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(8.dp)
                    .clip(CircleShape)
                    .background(habitAccent)
                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
              )
              Text(
                text = habit.formattedHabitTime,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
            }
          }

          Column {
            Text(
              text =
                stringResource(R.string.habit_reminder_before_format, habit.formattedReminderTime),
              style = MaterialTheme.typography.labelSmall,
              color = habitAccent,
            )
            Text(
              text = formatDaysSummary(habit.daysMask),
              style = MaterialTheme.typography.bodyMedium,
              color = TextMuted,
            )
          }
        }

        Switch(
          checked = habit.isEnabled,
          onCheckedChange = onToggle,
          modifier = Modifier.testTag("habit_toggle_${habit.id}"),
          colors =
            SwitchDefaults.colors(
              checkedThumbColor = MidnightVoid,
              checkedTrackColor = habitAccent,
              uncheckedThumbColor = TextMuted,
              uncheckedTrackColor = MidnightCardElevated,
            ),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = habit.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (habit.note.isNotBlank()) {
          Text(
            text = habit.note,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MidnightCardElevated.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, habitAccent.copy(alpha = 0.25f)),
        modifier = Modifier.testTag("habit_streak_${habit.id}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.LocalFireDepartment,
            contentDescription = null,
            tint = if (effectiveStreak > 0) habitAccent else TextMuted,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text =
              stringResource(
                R.string.habit_streak_summary_format,
                effectiveStreak,
                habit.bestStreak,
                habit.totalCompletedDays,
              ),
            style = MaterialTheme.typography.labelSmall,
            color = if (effectiveStreak > 0) MaterialTheme.colorScheme.onSurface else TextSecondary,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (isCompletedToday) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = EmeraldGlow.copy(alpha = 0.16f),
              border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.45f)),
            ) {
              Text(
                text = stringResource(R.string.habit_completed_today),
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldGlow,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
          if (
            habit.snoozedUntilMillis != null &&
              habit.snoozedUntilMillis > System.currentTimeMillis()
          ) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = habitAccent.copy(alpha = 0.16f),
            ) {
              Text(
                text = stringResource(R.string.habit_snoozed_badge),
                style = MaterialTheme.typography.labelSmall,
                color = habitAccent,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
          IconButton(
            onClick = onPreview,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("habit_preview_${habit.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Visibility,
              contentDescription = stringResource(R.string.habit_cd_preview),
              tint = habitAccent,
            )
          }
          IconButton(
            onClick = onEdit,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("habit_edit_${habit.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Edit,
              contentDescription = stringResource(R.string.habit_cd_edit),
              tint = TextSecondary,
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("habit_delete_${habit.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = stringResource(R.string.habit_cd_delete),
              tint = RoseAlert,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitEditorDialog(
  initialHabit: HabitEntity?,
  onDismiss: () -> Unit,
  onSave: (HabitEntity) -> Unit,
) {
  var title by remember(initialHabit) { mutableStateOf(initialHabit?.title ?: "") }
  var note by remember(initialHabit) { mutableStateOf(initialHabit?.note ?: "") }
  val initialTime12 =
    remember(initialHabit) {
      HabitScheduleCalculator.to12HourParts(
        hour24 = initialHabit?.hour ?: 9,
        minute = initialHabit?.minute ?: 0,
      )
    }
  var hour12 by remember(initialHabit) { mutableIntStateOf(initialTime12.hour12) }
  var minute by remember(initialHabit) { mutableIntStateOf(initialTime12.minute) }
  var isPm by remember(initialHabit) { mutableStateOf(initialTime12.isPm) }
  var daysMask by remember(initialHabit) {
    mutableIntStateOf(initialHabit?.daysMask ?: HabitEntity.ALL_DAYS_MASK)
  }
  var colorArgb by remember(initialHabit) {
    mutableIntStateOf(initialHabit?.colorArgb ?: HabitEntity.DEFAULT_HABIT_COLOR_ARGB)
  }

  val accentColor = Color(colorArgb)

  val dayItems = remember {
    listOf(
      HabitEntity.DAY_MON to "L",
      HabitEntity.DAY_TUE to "M",
      HabitEntity.DAY_WED to "X",
      HabitEntity.DAY_THU to "J",
      HabitEntity.DAY_FRI to "V",
      HabitEntity.DAY_SAT to "S",
      HabitEntity.DAY_SUN to "D",
    )
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = MidnightCard,
      border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text =
            stringResource(
              if (initialHabit == null) R.string.habit_dialog_new_title
              else R.string.habit_dialog_edit_title
            ),
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(stringResource(R.string.habit_field_title_label)) },
          placeholder = { Text(stringResource(R.string.habit_field_title_placeholder)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("habit_title_input"),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = accentColor,
              unfocusedBorderColor = MidnightOutline,
              focusedLabelColor = accentColor,
              unfocusedLabelColor = TextMuted,
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
            ),
        )

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(stringResource(R.string.habit_field_note_label)) },
          placeholder = { Text(stringResource(R.string.habit_field_note_placeholder)) },
          minLines = 2,
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("habit_note_input"),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = accentColor,
              unfocusedBorderColor = MidnightOutline,
              focusedLabelColor = accentColor,
              unfocusedLabelColor = TextMuted,
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
            ),
        )

        val hour24 = HabitScheduleCalculator.toHour24(hour12, isPm)
        val selectedTimeFormatted = HabitScheduleCalculator.formatTime12h(hour24, minute)
        val (reminderHour24, reminderMinute) =
          HabitScheduleCalculator.computeReminderTime24(hour24, minute)
        val reminderTimeFormatted =
          HabitScheduleCalculator.formatTime12h(reminderHour24, reminderMinute)

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.habit_field_time_label),
              style = MaterialTheme.typography.bodyMedium,
              color = TextMuted,
            )
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = accentColor.copy(alpha = 0.16f),
              border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
              modifier = Modifier.testTag("habit_time_header_badge"),
            ) {
              Text(
                text = selectedTimeFormatted,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TimeStepperBox(
              valueText = String.format(Locale.US, "%02d", hour12),
              accentColor = accentColor,
              onDecrement = { hour12 = if (hour12 <= 1) 12 else hour12 - 1 },
              onIncrement = { hour12 = if (hour12 >= 12) 1 else hour12 + 1 },
              decrementContentDescription = stringResource(R.string.habit_cd_hour_decrement),
              incrementContentDescription = stringResource(R.string.habit_cd_hour_increment),
              decrementTag = "habit_hour_decrement",
              valueTag = "habit_hour_value",
              incrementTag = "habit_hour_increment",
              modifier = Modifier.weight(1f),
            )
            Text(
              text = ":",
              fontFamily = JetBrainsMonoFontFamily,
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
            )
            TimeStepperBox(
              valueText = String.format(Locale.US, "%02d", minute),
              accentColor = accentColor,
              onDecrement = { minute = (minute + 59) % 60 },
              onIncrement = { minute = (minute + 1) % 60 },
              decrementContentDescription = stringResource(R.string.habit_cd_minute_decrement),
              incrementContentDescription = stringResource(R.string.habit_cd_minute_increment),
              decrementTag = "habit_minute_decrement",
              valueTag = "habit_minute_value",
              incrementTag = "habit_minute_increment",
              modifier = Modifier.weight(1f),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PeriodSelectorCard(
              periodLabel = stringResource(R.string.habit_period_am),
              hintLabel = stringResource(R.string.habit_period_am_hint),
              isSelected = !isPm,
              accentColor = accentColor,
              onClick = { isPm = false },
              modifier = Modifier.weight(1f).testTag("habit_period_am_button"),
            )
            PeriodSelectorCard(
              periodLabel = stringResource(R.string.habit_period_pm),
              hintLabel = stringResource(R.string.habit_period_pm_hint),
              isSelected = isPm,
              accentColor = accentColor,
              onClick = { isPm = true },
              modifier = Modifier.weight(1f).testTag("habit_period_pm_button"),
            )
          }

          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MidnightCardElevated.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("habit_time_preview_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stringResource(R.string.habit_time_preview_selected_label),
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
                Text(
                  text = selectedTimeFormatted,
                  fontFamily = JetBrainsMonoFontFamily,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  modifier = Modifier.testTag("habit_selected_time_preview"),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stringResource(R.string.habit_time_preview_bubble_label),
                  style = MaterialTheme.typography.labelSmall,
                  color = TextMuted,
                  modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Text(
                  text = reminderTimeFormatted,
                  fontFamily = JetBrainsMonoFontFamily,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = accentColor,
                  modifier = Modifier.testTag("habit_reminder_time_preview"),
                )
              }
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.habit_field_days_label),
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = daysMask == HabitEntity.ALL_DAYS_MASK,
              onClick = { daysMask = HabitEntity.ALL_DAYS_MASK },
              modifier = Modifier.minimumInteractiveComponentSize(),
              label = { Text(stringResource(R.string.habit_days_everyday)) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MidnightCardElevated,
                  selectedLabelColor = accentColor,
                ),
            )
            FilterChip(
              selected = daysMask == HabitEntity.WEEKDAYS_MASK,
              onClick = { daysMask = HabitEntity.WEEKDAYS_MASK },
              modifier = Modifier.minimumInteractiveComponentSize(),
              label = { Text(stringResource(R.string.habit_days_weekdays)) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MidnightCardElevated,
                  selectedLabelColor = accentColor,
                ),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            dayItems.forEach { (bit, label) ->
              val selected = (daysMask and bit) != 0
              Box(
                modifier =
                  Modifier.size(38.dp)
                    .clip(CircleShape)
                    .background(if (selected) accentColor else MidnightCardElevated)
                    .clickable {
                      val nextMask = daysMask xor bit
                      if (nextMask != 0) daysMask = nextMask
                    },
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = if (selected) MidnightVoid else TextSecondary,
                )
              }
            }
          }
        }

        LuminescentColorPicker(
          label = stringResource(R.string.habit_field_color_label),
          colorArgb = colorArgb,
          onColorChange = { colorArgb = it },
          testTagPrefix = "habit_color",
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MidnightOutline),
          ) {
            Text(text = stringResource(R.string.habit_action_cancel), color = TextSecondary)
          }

          Button(
            onClick = {
              val trimmedTitle = title.trim()
              if (trimmedTitle.isNotEmpty()) {
                val resolvedHour24 = HabitScheduleCalculator.toHour24(hour12, isPm)
                onSave(
                  (initialHabit
                      ?: HabitEntity(
                        title = trimmedTitle,
                        hour = resolvedHour24,
                        minute = minute,
                      ))
                    .copy(
                      title = trimmedTitle,
                      note = note.trim(),
                      hour = resolvedHour24,
                      minute = minute,
                      daysMask = daysMask,
                      colorArgb = colorArgb,
                      isEnabled = initialHabit?.isEnabled ?: true,
                    )
                )
              }
            },
            enabled = title.isNotBlank(),
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .height(48.dp)
                .testTag("save_habit_button"),
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = MidnightVoid,
              ),
          ) {
            Text(
              text = stringResource(R.string.habit_action_save),
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PeriodSelectorCard(
  periodLabel: String,
  hintLabel: String,
  isSelected: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(16.dp))
        .semantics { selected = isSelected }
        .clickable(role = Role.RadioButton, onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    color = if (isSelected) accentColor.copy(alpha = 0.22f) else MidnightCardElevated,
    border =
      BorderStroke(
        width = if (isSelected) 1.5.dp else 1.dp,
        color = if (isSelected) accentColor else MidnightOutline,
      ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = periodLabel,
        fontFamily = JetBrainsMonoFontFamily,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = if (isSelected) Color.White else TextSecondary,
      )
      Text(
        text = hintLabel,
        style = MaterialTheme.typography.labelSmall,
        color = if (isSelected) accentColor else TextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun TimeStepperBox(
  valueText: String,
  accentColor: Color,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  decrementContentDescription: String,
  incrementContentDescription: String,
  decrementTag: String,
  valueTag: String,
  incrementTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = MidnightCardElevated,
    border = BorderStroke(1.dp, MidnightOutline),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onDecrement,
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .semantics { contentDescription = decrementContentDescription }
            .testTag(decrementTag),
      ) {
        Text(
          text = "-",
          style = MaterialTheme.typography.titleMedium,
          color = accentColor,
        )
      }
      Text(
        text = valueText,
        fontFamily = JetBrainsMonoFontFamily,
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
        modifier = Modifier.testTag(valueTag),
      )
      IconButton(
        onClick = onIncrement,
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .semantics { contentDescription = incrementContentDescription }
            .testTag(incrementTag),
      ) {
        Text(
          text = "+",
          style = MaterialTheme.typography.titleMedium,
          color = accentColor,
        )
      }
    }
  }
}

@Composable
private fun formatDaysSummary(daysMask: Int): String {
  return when (daysMask) {
    HabitEntity.ALL_DAYS_MASK -> stringResource(R.string.habit_days_everyday)
    HabitEntity.WEEKDAYS_MASK -> stringResource(R.string.habit_days_weekdays)
    else -> {
      val ordered =
        listOf(
          HabitEntity.DAY_MON to "L",
          HabitEntity.DAY_TUE to "M",
          HabitEntity.DAY_WED to "X",
          HabitEntity.DAY_THU to "J",
          HabitEntity.DAY_FRI to "V",
          HabitEntity.DAY_SAT to "S",
          HabitEntity.DAY_SUN to "D",
        )
      ordered.filter { (bit, _) -> (daysMask and bit) != 0 }.joinToString(" · ") { it.second }
    }
  }
}
