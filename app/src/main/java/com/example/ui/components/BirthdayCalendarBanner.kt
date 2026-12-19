package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MONTH_NAMES_FULL
import com.example.data.MemberBirthdayEntry
import com.example.data.formatBirthdayDisplay
import java.util.Calendar

private val WEEKDAY_HEADERS = listOf("S", "M", "T", "W", "T", "F", "S")

@Composable
fun BirthdayCalendarBanner(
  birthdays: List<MemberBirthdayEntry>,
  expanded: Boolean,
  onToggleExpanded: () -> Unit,
  onOpenMember: (Long) -> Unit,
  onOpenSoloist: (Long) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val todayCal = remember { Calendar.getInstance() }
  val todayYear = todayCal.get(Calendar.YEAR)
  val todayMonth = todayCal.get(Calendar.MONTH) + 1 // 1..12
  val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

  var displayedYear by remember { mutableIntStateOf(todayYear) }
  var displayedMonth by remember { mutableIntStateOf(todayMonth) } // 1..12
  var selectedDay by remember { mutableStateOf<Int?>(null) }

  val todayBirthdays = remember(birthdays) { birthdays.filter { it.daysUntil == 0 } }
  val nextBirthday = remember(birthdays) { birthdays.firstOrNull() }

  val bannerTitle = when {
    todayBirthdays.size == 1 -> "Birthday today · ${todayBirthdays.first().stageName}"
    todayBirthdays.size > 1 -> "${todayBirthdays.size} birthdays today"
    nextBirthday != null && nextBirthday.daysUntil == 1 -> "Tomorrow · ${nextBirthday.stageName}"
    nextBirthday != null -> "Next · ${nextBirthday.stageName} in ${nextBirthday.daysUntil}d"
    else -> "Birthday calendar"
  }

  val bannerSubtitle = when {
    todayBirthdays.size > 1 -> todayBirthdays.joinToString(", ") { it.stageName }
    todayBirthdays.size == 1 -> {
      val b = todayBirthdays.first()
      buildList {
        add(b.groupLabel)
        b.turnsAge?.let { add("Turns $it") }
      }.joinToString(" · ")
    }
    nextBirthday != null -> {
      "${nextBirthday.groupLabel} · ${formatBirthdayDisplay(nextBirthday.rawBirthday)}"
    }
    else -> "Add birthdays inside any member or soloist profile"
  }

  val badgeText = when {
    todayBirthdays.isNotEmpty() -> "Today"
    nextBirthday != null && nextBirthday.daysUntil == 1 -> "1d"
    nextBirthday != null -> "${nextBirthday.daysUntil}d"
    else -> "0"
  }

  val isBirthdayToday = todayBirthdays.isNotEmpty()

  val birthdaysInDisplayedMonth = remember(birthdays, displayedMonth) {
    birthdays.filter { it.parsed.month == displayedMonth }
      .groupBy { it.parsed.day }
  }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = if (isBirthdayToday) {
      MaterialTheme.colorScheme.onSurface
    } else {
      MaterialTheme.colorScheme.surfaceContainerLowest
    },
    border = if (isBirthdayToday) {
      null
    } else {
      BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    },
    modifier = modifier
      .fillMaxWidth()
      .testTag("studio_birthday_banner"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Always-visible reminder banner header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClick = onToggleExpanded)
          .padding(horizontal = 16.dp, vertical = 14.dp)
          .testTag("studio_birthday_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = if (isBirthdayToday) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.16f)
          } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
          },
          modifier = Modifier.size(38.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              Icons.Rounded.Cake,
              contentDescription = "Birthday reminder",
              tint = if (isBirthdayToday) {
                MaterialTheme.colorScheme.surface
              } else {
                MaterialTheme.colorScheme.onSurface
              },
              modifier = Modifier.size(19.dp),
            )
          }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = bannerTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isBirthdayToday) {
              MaterialTheme.colorScheme.surface
            } else {
              MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = bannerSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = if (isBirthdayToday) {
              MaterialTheme.colorScheme.surface.copy(alpha = 0.76f)
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (isBirthdayToday) {
            MaterialTheme.colorScheme.surface
          } else {
            MaterialTheme.colorScheme.surfaceContainerLow
          },
        ) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isBirthdayToday) {
              MaterialTheme.colorScheme.onSurface
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }

        Icon(
          imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = if (expanded) "Collapse birthday calendar" else "Expand birthday calendar",
          tint = if (isBirthdayToday) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          modifier = Modifier.size(20.dp),
        )
      }

      AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
        exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLowest,
          shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 14.dp, end = 14.dp, bottom = 14.dp, top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Month switcher
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              IconButton(
                onClick = {
                  selectedDay = null
                  if (displayedMonth == 1) {
                    displayedMonth = 12
                    displayedYear -= 1
                  } else {
                    displayedMonth -= 1
                  }
                },
                modifier = Modifier.testTag("birthday_cal_prev_month"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
              }

              Text(
                text = "${MONTH_NAMES_FULL[displayedMonth - 1]} $displayedYear",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )

              IconButton(
                onClick = {
                  selectedDay = null
                  if (displayedMonth == 12) {
                    displayedMonth = 1
                    displayedYear += 1
                  } else {
                    displayedMonth += 1
                  }
                },
                modifier = Modifier.testTag("birthday_cal_next_month"),
              ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
              }
            }

            // Weekday headers
            Row(modifier = Modifier.fillMaxWidth()) {
              WEEKDAY_HEADERS.forEach { label ->
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.weight(1f),
                )
              }
            }

            // Calendar grid cells
            val cal = remember(displayedYear, displayedMonth) {
              Calendar.getInstance().apply {
                set(Calendar.YEAR, displayedYear)
                set(Calendar.MONTH, displayedMonth - 1)
                set(Calendar.DAY_OF_MONTH, 1)
              }
            }
            val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - 1 // Sunday = 0
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val totalSlots = ((firstDayOffset + daysInMonth + 6) / 7) * 7
            val rows = totalSlots / 7

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              for (row in 0 until rows) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  for (col in 0 until 7) {
                    val slot = row * 7 + col
                    val dayNum = slot - firstDayOffset + 1
                    if (dayNum < 1 || dayNum > daysInMonth) {
                      Spacer(modifier = Modifier.weight(1f))
                    } else {
                      val dayBirthdays = birthdaysInDisplayedMonth[dayNum].orEmpty()
                      val hasBirthday = dayBirthdays.isNotEmpty()
                      val isToday = displayedYear == todayYear && displayedMonth == todayMonth && dayNum == todayDay
                      val isSelected = selectedDay == dayNum

                      Box(
                        modifier = Modifier
                          .weight(1f)
                          .minimumInteractiveComponentSize()
                          .height(48.dp)
                          .clip(RoundedCornerShape(12.dp))
                          .background(
                            when {
                              isSelected -> MaterialTheme.colorScheme.onSurface
                              hasBirthday -> MaterialTheme.colorScheme.surfaceContainerHigh
                              else -> MaterialTheme.colorScheme.surfaceContainerLowest
                            }
                          )
                          .then(
                            if (isToday && !isSelected) {
                              Modifier.border(
                                width = 1.5.dp,
                                color = MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(12.dp),
                              )
                            } else {
                              Modifier
                            }
                          )
                          .clickable {
                            selectedDay = if (isSelected) null else dayNum
                          },
                        contentAlignment = Alignment.Center,
                      ) {
                        Column(
                          horizontalAlignment = Alignment.CenterHorizontally,
                          verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                          Text(
                            text = dayNum.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (hasBirthday || isToday || isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                              isSelected -> MaterialTheme.colorScheme.surface
                              else -> MaterialTheme.colorScheme.onSurface
                            },
                          )
                          if (hasBirthday) {
                            Box(
                              modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                  if (isSelected) {
                                    MaterialTheme.colorScheme.surface
                                  } else {
                                    MaterialTheme.colorScheme.onSurface
                                  }
                                ),
                            )
                          } else {
                            Spacer(modifier = Modifier.height(5.dp))
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            // Birthdays list for selected day, current month, or upcoming
            val shownEntries = when {
              selectedDay != null -> birthdaysInDisplayedMonth[selectedDay].orEmpty()
              birthdaysInDisplayedMonth.isNotEmpty() -> birthdaysInDisplayedMonth.entries
                .sortedBy { it.key }
                .flatMap { it.value }
              else -> birthdays.take(4)
            }

            val listHeader = when {
              selectedDay != null -> "${MONTH_NAMES_FULL[displayedMonth - 1]} $selectedDay"
              birthdaysInDisplayedMonth.isNotEmpty() -> "In ${MONTH_NAMES_FULL[displayedMonth - 1]}"
              birthdays.isNotEmpty() -> "Upcoming"
              else -> ""
            }

            if (birthdays.isEmpty()) {
              Text(
                text = "No birthdays saved yet. Open any member or soloist profile to add one.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
              )
            } else if (selectedDay != null && shownEntries.isEmpty()) {
              Text(
                text = "No birthdays on ${MONTH_NAMES_FULL[displayedMonth - 1]} $selectedDay.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
              )
            } else if (shownEntries.isNotEmpty()) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
              Text(
                text = listHeader.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
              )
              shownEntries.forEach { entry ->
                BirthdayMemberRow(
                  entry = entry,
                  onClick = {
                    val soloistId = entry.soloist?.id
                    val memberId = entry.member?.id
                    if (soloistId != null) {
                      onOpenSoloist(soloistId)
                    } else if (memberId != null) {
                      onOpenMember(memberId)
                    }
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BirthdayMemberRow(
  entry: MemberBirthdayEntry,
  onClick: () -> Unit,
) {
  val coverPhoto = entry.previewPhoto
  val countdownLabel = when {
    entry.daysUntil == 0 -> "Today!"
    entry.daysUntil == 1 -> "Tomorrow"
    else -> "In ${entry.daysUntil}d"
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("birthday_${entry.entryKey}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
      ) {
        if (coverPhoto != null) {
          PhotoThumbnail(
            photo = coverPhoto,
            contentDescription = entry.stageName,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Text(
            text = entry.stageName.take(1).uppercase(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
          text = entry.stageName,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val details = buildList {
          add(entry.groupLabel)
          add(formatBirthdayDisplay(entry.rawBirthday))
          entry.turnsAge?.let { add("Turns $it") }
        }.joinToString(" · ")
        Text(
          text = details,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (entry.daysUntil == 0) {
          MaterialTheme.colorScheme.onSurface
        } else {
          MaterialTheme.colorScheme.surfaceContainerHigh
        },
      ) {
        Text(
          text = countdownLabel,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = if (entry.daysUntil == 0) {
            MaterialTheme.colorScheme.surface
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }
  }
}
