package com.example.ui.components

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AlbumSummary
import com.example.data.KpopGroupSummary
import com.example.data.KpopMemberSummary
import com.example.data.KpopPositions
import com.example.data.MONTH_NAMES_FULL
import com.example.data.PhotoEntity
import com.example.data.maxDaysInMonth
import com.example.data.normalizeBirthdayValue
import com.example.data.parseBirthday
import com.example.ui.PinDialogMode
import com.example.ui.theme.parseAccentColor

/**
 * Minimalistic Samsung-Gallery-style cover photo card for a K-pop group inside Albums.
 */
@Composable
fun KpopGroupAlbumCard(
  group: KpopGroupSummary,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val coverPhoto = remember(group.coverPhoto, group.previewPhotos) {
    group.coverPhoto ?: group.previewPhotos.firstOrNull()
  }

  Column(
    modifier = modifier
      .testTag("kpop_group_card_${group.id}")
      .clickable(onClick = onClick),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .clip(RoundedCornerShape(18.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .border(
          width = 1.dp,
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
          shape = RoundedCornerShape(18.dp),
        ),
    ) {
      PhotoThumbnail(
        photo = coverPhoto,
        contentDescription = group.name,
        modifier = Modifier.fillMaxSize(),
      )
    }

    Spacer(Modifier.height(8.dp))
    Text(
      text = group.name,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onBackground,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 2.dp),
    )
    Text(
      text = group.visibleCount.toString(),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 2.dp),
    )
  }
}

@Composable
fun MemberAvatarCircle(
  stageName: String,
  accentHex: String,
  avatarPhoto: PhotoEntity?,
  size: Dp = 56.dp,
  isBias: Boolean = false,
  showHiddenBadge: Boolean = false,
  hiddenCount: Int = 0,
  modifier: Modifier = Modifier,
) {
  val accent = remember(accentHex) { parseAccentColor(accentHex) }
  val initials = remember(stageName) {
    stageName.trim().split(" ").filter { it.isNotBlank() }.take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }
      .ifEmpty { "★" }
  }

  Box(modifier = modifier.size(size)) {
    if (avatarPhoto != null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clip(CircleShape)
          .border(2.dp, accent.copy(alpha = 0.8f), CircleShape)
      ) {
        PhotoThumbnail(photo = avatarPhoto, contentDescription = stageName)
      }
    } else {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clip(CircleShape)
          .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.65f))))
          .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = initials,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = (size.value * 0.34f).sp,
        )
      }
    }

    if (isBias) {
      Surface(
        shape = CircleShape,
        color = Color(0xFFFFB300),
        modifier = Modifier
          .size((size.value * 0.34f).coerceAtLeast(16f).dp)
          .align(Alignment.TopEnd)
          .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Rounded.Star,
            contentDescription = "Bias",
            tint = Color.White,
            modifier = Modifier.size((size.value * 0.21f).coerceAtLeast(10f).dp),
          )
        }
      }
    }

    if (showHiddenBadge && hiddenCount > 0) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF1F2430),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .border(1.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Icon(Icons.Rounded.VisibilityOff, null, tint = Color.White, modifier = Modifier.size(9.dp))
          Text(
            text = hiddenCount.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontSize = 9.sp,
          )
        }
      }
    }
  }
}

private fun capitalizeEachLine(input: String): String {
  if (input.isEmpty()) return input
  val result = StringBuilder(input.length)
  var capitalizeNext = true
  for (ch in input) {
    if (capitalizeNext && ch.isLetter()) {
      result.append(ch.uppercaseChar())
      capitalizeNext = false
    } else {
      result.append(ch)
      if (ch == '\n') {
        capitalizeNext = true
      } else if (!ch.isWhitespace()) {
        capitalizeNext = false
      }
    }
  }
  return result.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateKpopGroupSheet(
  onDismiss: () -> Unit,
  onCreate: (name: String, fandom: String, agency: String, accentHex: String, memberNamesRaw: String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember { mutableStateOf("") }
  var fandom by remember { mutableStateOf("") }
  var agency by remember { mutableStateOf("") }
  var membersRaw by remember { mutableStateOf("") }
  val defaultAccentHex = "#181B22"

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.GroupAdd, null, tint = MaterialTheme.colorScheme.onSurface)
          }
        }
        Column {
          Text("New K-pop Group", style = MaterialTheme.typography.headlineSmall)
          Text(
            "Creates Full Team & members",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedTextField(
        value = name,
        onValueChange = { name = capitalizeEachLine(it) },
        label = { Text("Group name") },
        placeholder = { Text("e.g., TWICE, BTS, SEVENTEEN") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("kpop_group_name_input"),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = fandom,
          onValueChange = { fandom = capitalizeEachLine(it) },
          label = { Text("Fandom (optional)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = agency,
          onValueChange = { agency = capitalizeEachLine(it) },
          label = { Text("Agency (optional)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.weight(1f),
        )
      }

      OutlinedTextField(
        value = membersRaw,
        onValueChange = { membersRaw = capitalizeEachLine(it) },
        label = { Text("Members") },
        placeholder = { Text("Minji\nHanni\nDanielle") },
        minLines = 3,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("kpop_group_members_input"),
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
          Text("Cancel")
        }
        Button(
          onClick = { onCreate(name.trim(), fandom.trim(), agency.trim(), defaultAccentHex, membersRaw) },
          enabled = name.isNotBlank(),
          modifier = Modifier
            .weight(1.4f)
            .testTag("kpop_group_create_confirm"),
        ) {
          Text("Create Group")
        }
      }
    }
  }
}

@Composable
fun BirthdayPickerFields(
  selectedMonth: Int?,
  dayText: String,
  yearText: String,
  onMonthChange: (Int?) -> Unit,
  onDayChange: (String) -> Unit,
  onYearChange: (String) -> Unit,
  onClear: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showMonthMenu by remember { mutableStateOf(false) }
  val hasAny = selectedMonth != null || dayText.isNotBlank() || yearText.isNotBlank()

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          Icons.Rounded.Cake,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
        Text("Birthday", style = MaterialTheme.typography.labelLarge)
      }
      if (hasAny) {
        TextButton(onClick = onClear) {
          Text("Clear")
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.weight(1.3f)) {
        OutlinedButton(
          onClick = { showMonthMenu = true },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("member_birthday_month_button"),
        ) {
          Text(
            text = selectedMonth?.let { MONTH_NAMES_FULL[it - 1].take(3) } ?: "Month",
            maxLines = 1,
            color = if (selectedMonth != null) {
              MaterialTheme.colorScheme.onSurface
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
        }
        DropdownMenu(
          expanded = showMonthMenu,
          onDismissRequest = { showMonthMenu = false },
        ) {
          MONTH_NAMES_FULL.forEachIndexed { idx, monthName ->
            DropdownMenuItem(
              text = { Text(monthName) },
              onClick = {
                onMonthChange(idx + 1)
                showMonthMenu = false
              },
            )
          }
        }
      }

      OutlinedTextField(
        value = dayText,
        onValueChange = { raw ->
          val digits = raw.filter { it.isDigit() }.take(2)
          val maxDay = maxDaysInMonth(selectedMonth ?: 1, yearText.toIntOrNull())
          val num = digits.toIntOrNull()
          if (digits.isEmpty() || (num != null && num <= maxDay)) {
            onDayChange(digits)
          }
        },
        label = { Text("Day") },
        placeholder = { Text("DD") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .weight(0.9f)
          .testTag("member_birthday_day_input"),
      )

      OutlinedTextField(
        value = yearText,
        onValueChange = { raw ->
          onYearChange(raw.filter { it.isDigit() }.take(4))
        },
        label = { Text("Year") },
        placeholder = { Text("Opt.") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .weight(1f)
          .testTag("member_birthday_year_input"),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddKpopMemberSheet(
  groupName: String,
  onDismiss: () -> Unit,
  onAddSingle: (
    stageName: String,
    fullName: String,
    position: String,
    accentHex: String,
    isBias: Boolean,
    birthday: String,
    mbti: String,
    nationality: String,
    notes: String,
  ) -> Unit,
  onBatchAdd: (rawNames: String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var mode by remember { mutableIntStateOf(0) }
  var stageName by remember { mutableStateOf("") }
  var fullName by remember { mutableStateOf("") }
  var position by remember { mutableStateOf("") }
  var isBias by remember { mutableStateOf(false) }
  var showMoreInfo by remember { mutableStateOf(false) }
  var bdayMonth by remember { mutableStateOf<Int?>(null) }
  var bdayDay by remember { mutableStateOf("") }
  var bdayYear by remember { mutableStateOf("") }
  var mbti by remember { mutableStateOf("") }
  var nationality by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  var batchNames by remember { mutableStateOf("") }
  val defaultAccentHex = "#181B22"

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(Icons.Rounded.PersonAdd, null, tint = MaterialTheme.colorScheme.onSurface)
        Column {
          Text("Add to $groupName", style = MaterialTheme.typography.headlineSmall)
          Text(
            "Each member gets their own album",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = mode == 0,
          onClick = { mode = 0 },
          shape = SegmentedButtonDefaults.itemShape(0, 2),
        ) { Text("Single Member") }
        SegmentedButton(
          selected = mode == 1,
          onClick = { mode = 1 },
          shape = SegmentedButtonDefaults.itemShape(1, 2),
        ) { Text("Batch Add") }
      }

      if (mode == 0) {
        OutlinedTextField(
          value = stageName,
          onValueChange = { stageName = capitalizeEachLine(it) },
          label = { Text("Stage name") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("kpop_member_stage_input"),
        )
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = capitalizeEachLine(it) },
          label = { Text("Full name") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Position", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          KpopPositions.forEach { pos ->
            val selected = position == pos
            FilterChip(
              selected = selected,
              onClick = { position = if (selected) "" else pos },
              label = { Text(pos) },
            )
          }
        }

        BirthdayPickerFields(
          selectedMonth = bdayMonth,
          dayText = bdayDay,
          yearText = bdayYear,
          onMonthChange = { bdayMonth = it },
          onDayChange = { bdayDay = it },
          onYearChange = { bdayYear = it },
          onClear = {
            bdayMonth = null
            bdayDay = ""
            bdayYear = ""
          },
        )

        FilterChip(
          selected = isBias,
          onClick = { isBias = !isBias },
          leadingIcon = {
            Icon(
              if (isBias) Icons.Rounded.Star else Icons.Rounded.StarBorder,
              null,
              modifier = Modifier.size(16.dp),
            )
          },
          label = { Text("Mark as Bias") },
        )

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier
            .fillMaxWidth()
            .clickable { showMoreInfo = !showMoreInfo },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              "More info (MBTI, nationality, notes)",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
              if (showMoreInfo) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
              contentDescription = if (showMoreInfo) "Hide extra info" else "Show extra info",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (showMoreInfo) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = mbti,
              onValueChange = { mbti = it.uppercase().filter { ch -> ch.isLetter() }.take(4) },
              label = { Text("MBTI") },
              placeholder = { Text("e.g., ENFP") },
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.weight(0.9f),
            )
            OutlinedTextField(
              value = nationality,
              onValueChange = { nationality = capitalizeEachLine(it) },
              label = { Text("Nationality") },
              placeholder = { Text("e.g., Korean") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.weight(1.1f),
            )
          }
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes") },
            placeholder = { Text("Fun facts, eras, debut notes…") },
            minLines = 2,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }

        Button(
          onClick = {
            val normalizedBirthday = normalizeBirthdayValue(
              month = bdayMonth,
              day = bdayDay.toIntOrNull(),
              yearText = bdayYear,
            )
            onAddSingle(
              stageName.trim(),
              fullName.trim(),
              position.trim(),
              defaultAccentHex,
              isBias,
              normalizedBirthday,
              mbti.trim(),
              nationality.trim(),
              notes.trim(),
            )
            onDismiss()
          },
          enabled = stageName.isNotBlank(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("kpop_member_add_confirm"),
        ) { Text("Create Member Album") }
      } else {
        OutlinedTextField(
          value = batchNames,
          onValueChange = { batchNames = capitalizeEachLine(it) },
          label = { Text("Members") },
          placeholder = { Text("Chaewon\nSakura\nYunjin") },
          minLines = 3,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = {
            onBatchAdd(batchNames)
            onDismiss()
          },
          enabled = batchNames.isNotBlank(),
          modifier = Modifier.fillMaxWidth(),
        ) { Text("Create All Member Albums") }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditKpopMemberSheet(
  member: KpopMemberSummary,
  onDismiss: () -> Unit,
  onSave: (
    stageName: String,
    fullName: String,
    position: String,
    accentHex: String,
    isBias: Boolean,
    birthday: String,
    mbti: String,
    nationality: String,
    notes: String,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val existingBirthday = remember(member.birthday) { parseBirthday(member.birthday) }
  var stageName by remember(member.id) { mutableStateOf(member.stageName) }
  var fullName by remember(member.id) { mutableStateOf(member.member.fullName) }
  var position by remember(member.id) { mutableStateOf(member.member.position) }
  var isBias by remember(member.id) { mutableStateOf(member.isBias) }
  var bdayMonth by remember(member.id) { mutableStateOf(existingBirthday?.month) }
  var bdayDay by remember(member.id) { mutableStateOf(existingBirthday?.day?.toString().orEmpty()) }
  var bdayYear by remember(member.id) { mutableStateOf(existingBirthday?.year?.toString().orEmpty()) }
  var mbti by remember(member.id) { mutableStateOf(member.mbti) }
  var nationality by remember(member.id) { mutableStateOf(member.nationality) }
  var notes by remember(member.id) { mutableStateOf(member.notes) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Edit member info", style = MaterialTheme.typography.headlineSmall)
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Close")
        }
      }

      OutlinedTextField(
        value = stageName,
        onValueChange = { stageName = capitalizeEachLine(it) },
        label = { Text("Stage name") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("edit_member_stage_input"),
      )

      OutlinedTextField(
        value = fullName,
        onValueChange = { fullName = capitalizeEachLine(it) },
        label = { Text("Full name") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      )

      Text("Position", style = MaterialTheme.typography.labelLarge)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        KpopPositions.forEach { pos ->
          val selected = position == pos
          FilterChip(
            selected = selected,
            onClick = { position = if (selected) "" else pos },
            label = { Text(pos) },
          )
        }
      }

      BirthdayPickerFields(
        selectedMonth = bdayMonth,
        dayText = bdayDay,
        yearText = bdayYear,
        onMonthChange = { bdayMonth = it },
        onDayChange = { bdayDay = it },
        onYearChange = { bdayYear = it },
        onClear = {
          bdayMonth = null
          bdayDay = ""
          bdayYear = ""
        },
      )

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = mbti,
          onValueChange = { mbti = it.uppercase().filter { ch -> ch.isLetter() }.take(4) },
          label = { Text("MBTI") },
          placeholder = { Text("e.g., ENFP") },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.weight(0.9f),
        )
        OutlinedTextField(
          value = nationality,
          onValueChange = { nationality = capitalizeEachLine(it) },
          label = { Text("Nationality") },
          placeholder = { Text("e.g., Korean") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.weight(1.1f),
        )
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Notes") },
        placeholder = { Text("Fun facts, eras, debut notes…") },
        minLines = 3,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("edit_member_notes_input"),
      )

      FilterChip(
        selected = isBias,
        onClick = { isBias = !isBias },
        leadingIcon = {
          Icon(
            if (isBias) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            null,
            modifier = Modifier.size(16.dp),
          )
        },
        label = { Text("Mark as Bias") },
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
          Text("Cancel")
        }
        Button(
          onClick = {
            val normalizedBirthday = normalizeBirthdayValue(
              month = bdayMonth,
              day = bdayDay.toIntOrNull(),
              yearText = bdayYear,
            )
            onSave(
              stageName.trim(),
              fullName.trim(),
              position.trim(),
              member.accentHex,
              isBias,
              normalizedBirthday,
              mbti.trim(),
              nationality.trim(),
              notes.trim(),
            )
            onDismiss()
          },
          enabled = stageName.isNotBlank(),
          modifier = Modifier
            .weight(1.3f)
            .testTag("edit_member_save_button"),
        ) {
          Text("Save")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateSubUnitSheet(
  groupName: String,
  members: List<KpopMemberSummary>,
  onDismiss: () -> Unit,
  onCreate: (name: String, accentHex: String, memberIds: List<Long>) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var accentHex by remember { mutableStateOf("#0F829E") }
  var selectedMemberIds by remember { mutableStateOf(emptySet<Long>()) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = parseAccentColor(accentHex))
        Column {
          Text("New Sub-Unit", style = MaterialTheme.typography.headlineSmall)
          Text(
            "Gets its own album inside $groupName",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Sub-unit name") },
        placeholder = { Text("e.g., BSS, MISAMO, Vocal Line, 3RACHA") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("subunit_name_input"),
      )

      if (members.isNotEmpty()) {
        Text("Include members (optional)", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          members.forEach { m ->
            val picked = m.id in selectedMemberIds
            FilterChip(
              selected = picked,
              onClick = {
                selectedMemberIds = if (picked) selectedMemberIds - m.id else selectedMemberIds + m.id
              },
              label = { Text(m.stageName) },
            )
          }
        }
      }

      Text("Theme color", style = MaterialTheme.typography.labelLarge)
      AccentColorPickerRow(selectedHex = accentHex, onSelect = { accentHex = it })

      Button(
        onClick = {
          onCreate(name, accentHex, selectedMemberIds.toList())
          onDismiss()
        },
        enabled = name.isNotBlank(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("subunit_create_confirm"),
      ) { Text("Create Sub-Unit Album") }
    }
  }
}

/**
 * Unified Move Photos to Album sheet — replaces K-pop tagging so every photo moves
 * directly into its own real album (K-pop Full Team, Sub-Unit, Member, or Regular Album).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovePhotosToAlbumSheet(
  photoCount: Int,
  kpopGroups: List<KpopGroupSummary>,
  @Suppress("UNUSED_PARAMETER") regularAlbums: List<AlbumSummary>,
  onDismiss: () -> Unit,
  onMoveToAlbum: (targetAlbumId: Long, albumLabel: String, hideOnMove: Boolean) -> Unit,
  @Suppress("UNUSED_PARAMETER") onCreateNewAlbum: () -> Unit,
  onCreateKpopGroup: () -> Unit,
  soloists: List<KpopGroupSummary> = emptyList(),
) {
  var moveAsHidden by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        "Move $photoCount ${if (photoCount == 1) "photo" else "photos"}",
        style = MaterialTheme.typography.headlineSmall,
      )
      Text(
        "Choose a group, soloist, or member.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(18.dp))
            Text("Place in private section", style = MaterialTheme.typography.bodySmall)
          }
          Switch(checked = moveAsHidden, onCheckedChange = { moveAsHidden = it })
        }
      }

      OutlinedButton(
        onClick = {
          onDismiss()
          onCreateKpopGroup()
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) { Text("+ New K-pop Group") }

      if (kpopGroups.isEmpty() && soloists.isEmpty()) {
        Text(
          "No groups or soloists yet. Create one first.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 18.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .height(320.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (soloists.isNotEmpty()) {
            item(key = "header_soloists") {
              Text(
                text = "SOLOISTS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 2.dp),
              )
            }
            items(soloists, key = { "soloist_${it.id}" }) { soloist ->
              soloist.teamAlbumId?.let { aId ->
                ListItem(
                  headlineContent = { Text(soloist.name) },
                  supportingContent = { Text("Soloist · ${soloist.teamVisiblePhotos.size} items") },
                  leadingContent = {
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = MaterialTheme.colorScheme.surfaceContainerHigh,
                      modifier = Modifier.size(40.dp),
                    ) {
                      val cover = soloist.coverPhoto ?: soloist.teamVisiblePhotos.firstOrNull()
                      if (cover != null) {
                        PhotoThumbnail(photo = cover, contentDescription = soloist.name, modifier = Modifier.fillMaxSize())
                      } else {
                        Box(contentAlignment = Alignment.Center) {
                          Text(soloist.name.take(1).uppercase(), style = MaterialTheme.typography.titleSmall)
                        }
                      }
                    }
                  },
                  modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onMoveToAlbum(aId, soloist.name, moveAsHidden) },
                )
              }
            }
          }
          kpopGroups.forEach { group ->
            item(key = "header_kpop_${group.id}") {
              Text(
                text = group.name.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 2.dp),
              )
            }
            group.teamAlbumId?.let { teamId ->
              item(key = "team_${group.id}") {
                ListItem(
                  headlineContent = { Text("Full Team") },
                  supportingContent = { Text("${group.teamVisiblePhotos.size} photos") },
                  leadingContent = {
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = parseAccentColor(group.accentHex).copy(alpha = 0.16f),
                      modifier = Modifier.size(40.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Groups, null, tint = parseAccentColor(group.accentHex), modifier = Modifier.size(20.dp))
                      }
                    }
                  },
                  modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onMoveToAlbum(teamId, "${group.name} Full Team", moveAsHidden) },
                )
              }
            }
            items(group.subUnits, key = { "subunit_${it.id}" }) { unit ->
              unit.albumId?.let { aId ->
                ListItem(
                  headlineContent = { Text(unit.name) },
                  supportingContent = { Text("Sub-Unit · ${unit.visibleCount} photos") },
                  leadingContent = {
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = parseAccentColor(unit.accentHex).copy(alpha = 0.16f),
                      modifier = Modifier.size(40.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = parseAccentColor(unit.accentHex), modifier = Modifier.size(18.dp))
                      }
                    }
                  },
                  modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onMoveToAlbum(aId, unit.name, moveAsHidden) },
                )
              }
            }
            items(group.members, key = { "member_${it.id}" }) { member ->
              member.albumId?.let { aId ->
                ListItem(
                  headlineContent = { Text(member.stageName) },
                  supportingContent = { Text("Member · ${member.visibleCount} photos") },
                  leadingContent = {
                    MemberAvatarCircle(
                      stageName = member.stageName,
                      accentHex = member.accentHex,
                      avatarPhoto = member.avatarPhoto,
                      size = 40.dp,
                      isBias = member.isBias,
                    )
                  },
                  modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onMoveToAlbum(aId, member.stageName, moveAsHidden) },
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
fun VaultPinDialog(
  mode: PinDialogMode,
  errorMessage: String?,
  onDismiss: () -> Unit,
  onSubmit: (String) -> Unit,
) {
  var pin by remember { mutableStateOf("") }
  val title = when (mode) {
    PinDialogMode.Unlock -> "Unlock Hidden Section"
    PinDialogMode.SetPin -> "Set 4-Digit Vault PIN"
    PinDialogMode.RemovePin -> "Remove Vault PIN"
  }
  val description = when (mode) {
    PinDialogMode.Unlock -> "Enter your 4-digit PIN to view hidden photos."
    PinDialogMode.SetPin -> "Protects every group, sub-unit, and member Hidden section."
    PinDialogMode.RemovePin -> "Confirm your current 4-digit PIN to disable the lock."
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = if (mode == PinDialogMode.RemovePin) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = pin,
          onValueChange = { next ->
            if (next.length <= 4 && next.all { it.isDigit() }) {
              pin = next
            }
          },
          label = { Text("4-digit PIN") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          isError = errorMessage != null,
          supportingText = errorMessage?.let { msg -> { Text(msg) } },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("vault_pin_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmit(pin) },
        enabled = pin.length == 4,
        modifier = Modifier.testTag("vault_pin_confirm"),
      ) {
        Text(
          when (mode) {
            PinDialogMode.Unlock -> "Unlock"
            PinDialogMode.SetPin -> "Save PIN"
            PinDialogMode.RemovePin -> "Remove"
          }
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
