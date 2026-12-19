package com.example.ui.screens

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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GalleryLibraryState
import com.example.data.KpopGroupSummary
import com.example.data.formatStorageBytes
import com.example.data.memberBirthdays
import com.example.ui.components.BirthdayCalendarBanner
import com.example.ui.components.PhotoThumbnail
import com.example.ui.theme.AccentPaletteOptions
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.parseAccentColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
  library: GalleryLibraryState,
  themeMode: ThemeMode,
  customAccentHex: String?,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onSelectCustomAccentHex: (String?) -> Unit,
  onStartOrganizing: () -> Unit,
  onOpenPhoto: (photoIds: List<Long>, index: Int) -> Unit,
  onOpenKpopGroup: (Long) -> Unit,
  onOpenSoloist: (Long) -> Unit,
  onOpenMember: (Long) -> Unit,
  @Suppress("UNUSED_PARAMETER") onCreateKpopGroup: () -> Unit,
  onLoadLocalPhotos: () -> Unit,
  onLoadFolderFromFiles: () -> Unit,
  @Suppress("UNUSED_PARAMETER") onOpenHiddenVault: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val totalPhotos = library.allPhotos.size
  val unsortedPhotos = library.unsortedPhotos
  val unsortedCount = unsortedPhotos.size
  val organizedCount = (totalPhotos - unsortedCount).coerceAtLeast(0)
  val organizedRatio = if (totalPhotos == 0) 0f else organizedCount.toFloat() / totalPhotos.toFloat()
  val totalStorageBytes = library.totalKpopStorageBytes

  val previewPhotos = remember(unsortedPhotos) { unsortedPhotos.take(9) }
  val previewIds = remember(unsortedPhotos) { unsortedPhotos.map { it.id } }
  val birthdays = remember(library.kpopGroups, library.soloists) { library.memberBirthdays() }
  val hasBirthdayToday = remember(birthdays) { birthdays.any { it.daysUntil == 0 } }

  var birthdaysExpanded by remember(hasBirthdayToday) { mutableStateOf(hasBirthdayToday) }
  var appearanceExpanded by remember { mutableStateOf(false) }
  var storageExpanded by remember { mutableStateOf(false) }
  var queueExpanded by remember { mutableStateOf(false) }
  var hexDraft by remember(customAccentHex) { mutableStateOf(customAccentHex.orEmpty()) }
  val parsedDraftColor = remember(hexDraft) {
    val clean = hexDraft.trim()
    if (clean.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
      runCatching { Color(android.graphics.Color.parseColor(clean)) }.getOrNull()
    } else null
  }

  LazyColumn(
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 52.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = modifier.fillMaxSize(),
  ) {
    // Fixed top part (always visible)
    item(key = "studio_header") {
      Column(
        modifier = Modifier.padding(bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = "Studio",
          style = MaterialTheme.typography.headlineLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Unorganized photos & storage",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item(key = "studio_unorganized_hero") {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "UNORGANIZED",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
              )
              Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = unsortedCount.toString(),
                  style = MaterialTheme.typography.displayMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = if (unsortedCount == 1) "item left" else "items left",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(bottom = 8.dp),
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            ) {
              Text(
                text = if (totalPhotos == 0) "Empty" else "${(organizedRatio * 100).toInt()}% sorted",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LinearProgressIndicator(
              progress = { organizedRatio },
              color = MaterialTheme.colorScheme.onSurface,
              trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(6.dp)),
            )
            Text(
              text = "$organizedCount of $totalPhotos on-device items sorted into K-pop groups",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = onStartOrganizing,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("studio_organize_now_button"),
            ) {
              Icon(Icons.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (unsortedCount > 0) "Organize now" else "Open Organize", maxLines = 1)
            }
            if (totalPhotos == 0) {
              OutlinedButton(
                onClick = onLoadLocalPhotos,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                  .weight(1f)
                  .testTag("studio_device_photos_button"),
              ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Device", maxLines = 1)
              }
            }
          }
          if (totalPhotos == 0) {
            OutlinedButton(
              onClick = onLoadFolderFromFiles,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("studio_load_folder_button"),
            ) {
              Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Load folder from Files", maxLines = 1)
            }
          }
        }
      }
    }

    item(key = "studio_metrics") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        MetricTile(label = "Groups", value = library.totalKpopGroupCount.toString(), modifier = Modifier.weight(1f))
        MetricTile(label = "Soloists", value = library.soloists.size.toString(), modifier = Modifier.weight(1f))
        MetricTile(label = "Members", value = library.totalKpopMemberCount.toString(), modifier = Modifier.weight(1f))
      }
    }

    // Collapsible Section 1: Birthday Calendar & Reminder Banner
    item(key = "studio_birthdays_section") {
      BirthdayCalendarBanner(
        birthdays = birthdays,
        expanded = birthdaysExpanded,
        onToggleExpanded = { birthdaysExpanded = !birthdaysExpanded },
        onOpenMember = onOpenMember,
        onOpenSoloist = onOpenSoloist,
      )
    }

    // Collapsible Section 2: Appearance (Theme mode & Custom Accent Colors)
    item(key = "studio_appearance_section") {
      val modeLabel = themeMode.label
      val appearanceSummary = if (customAccentHex != null) "$modeLabel · Custom" else modeLabel
      StudioCollapsibleSection(
        icon = Icons.Rounded.Palette,
        title = "Appearance",
        summary = appearanceSummary,
        expanded = appearanceExpanded,
        onToggle = { appearanceExpanded = !appearanceExpanded },
        testTag = "studio_appearance_section",
      ) {
        Text(
          text = "Theme mode",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          ThemeMode.entries.forEachIndexed { idx, option ->
            SegmentedButton(
              selected = themeMode == option,
              onClick = { onSelectThemeMode(option) },
              shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
              modifier = Modifier.testTag("studio_theme_${option.name.lowercase()}"),
            ) {
              Text(option.label, maxLines = 1)
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Accent color",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (customAccentHex != null) {
            TextButton(
              onClick = {
                onSelectCustomAccentHex(null)
                hexDraft = ""
              },
              modifier = Modifier.testTag("studio_accent_reset"),
            ) {
              Text("Reset default")
            }
          }
        }

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          AccentPaletteOptions.forEach { hex ->
            val swatch = remember(hex) { parseAccentColor(hex) }
            val isSelected = customAccentHex.equals(hex, ignoreCase = true)
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable {
                  onSelectCustomAccentHex(hex)
                  hexDraft = hex
                }
                .testTag("studio_swatch_${hex.removePrefix("#").lowercase()}"),
              contentAlignment = Alignment.Center,
            ) {
              Box(
                modifier = Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(swatch)
                  .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                  ),
                contentAlignment = Alignment.Center,
              ) {
                if (isSelected) {
                  Icon(
                    Icons.Rounded.Check,
                    contentDescription = "Selected accent",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(parsedDraftColor ?: MaterialTheme.colorScheme.primary)
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
          )
          OutlinedTextField(
            value = hexDraft,
            onValueChange = { raw ->
              val cleaned = raw.trim().uppercase().take(7)
              hexDraft = if (cleaned.isNotEmpty() && !cleaned.startsWith("#")) "#$cleaned".take(7) else cleaned
            },
            placeholder = { Text("#2E6F5E") },
            label = { Text("Custom hex") },
            singleLine = true,
            isError = hexDraft.isNotBlank() && parsedDraftColor == null,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("studio_accent_hex_input"),
          )
          Button(
            onClick = {
              if (parsedDraftColor != null) {
                onSelectCustomAccentHex(hexDraft.trim().uppercase())
              }
            },
            enabled = parsedDraftColor != null,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("studio_accent_apply"),
          ) {
            Text("Apply")
          }
        }
        if (hexDraft.isNotBlank() && parsedDraftColor == null) {
          Text(
            text = "Enter a 6-digit hex code like #2E6F5E",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    }

    // Collapsible Section 3: Storage Used by Artist (Groups & Soloists)
    item(key = "studio_storage_section") {
      StudioCollapsibleSection(
        icon = Icons.Rounded.Storage,
        title = "Storage by artist",
        summary = formatStorageBytes(totalStorageBytes),
        expanded = storageExpanded,
        onToggle = { storageExpanded = !storageExpanded },
        testTag = "studio_storage_section",
      ) {
        if (library.kpopGroups.isEmpty() && library.soloists.isEmpty()) {
          Text(
            text = "Create a group or soloist to track storage usage.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            library.kpopGroups.forEach { group ->
              StorageGroupCard(
                group = group,
                totalLibraryBytes = totalStorageBytes,
                onOpenGroup = { onOpenKpopGroup(group.id) },
              )
            }
            library.soloists.forEach { soloist ->
              StorageGroupCard(
                group = soloist,
                totalLibraryBytes = totalStorageBytes,
                onOpenGroup = { onOpenSoloist(soloist.id) },
              )
            }
          }
        }
      }
    }

    // Collapsible Section 3: Unorganized Queue Preview
    item(key = "studio_queue_section") {
      val queueSummary = when {
        totalPhotos == 0 -> "Empty"
        unsortedCount == 0 -> "All sorted"
        else -> "$unsortedCount left"
      }
      StudioCollapsibleSection(
        icon = Icons.Rounded.PhotoLibrary,
        title = "Unorganized queue",
        summary = queueSummary,
        expanded = queueExpanded,
        onToggle = { queueExpanded = !queueExpanded },
        testTag = "studio_queue_section",
      ) {
        if (previewPhotos.isEmpty()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = if (totalPhotos == 0) Icons.Rounded.PhotoLibrary else Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = if (totalPhotos == 0) "No on-device media yet" else "All caught up",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = if (totalPhotos == 0) {
                  "Select local photos or videos from your phone to start sorting."
                } else {
                  "Every item is sorted into a K-pop group or member."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            previewPhotos.chunked(3).forEachIndexed { rowIndex, rowPhotos ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                rowPhotos.forEachIndexed { colIndex, photo ->
                  val flatIdx = rowIndex * 3 + colIndex
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .aspectRatio(1f)
                      .clip(RoundedCornerShape(14.dp))
                      .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                      .clickable { onOpenPhoto(previewIds, flatIdx) }
                      .testTag("studio_unsorted_${photo.id}"),
                  ) {
                    PhotoThumbnail(
                      photo = photo,
                      contentDescription = photo.title,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                }
                repeat(3 - rowPhotos.size) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (unsortedCount > previewPhotos.size) {
                  "+${unsortedCount - previewPhotos.size} more waiting in Organize"
                } else {
                  "$unsortedCount ready to sort"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              TextButton(onClick = onStartOrganizing) {
                Text("Sort all")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StudioCollapsibleSection(
  icon: ImageVector,
  title: String,
  summary: String,
  expanded: Boolean,
  onToggle: () -> Unit,
  testTag: String,
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClick = onToggle)
          .padding(horizontal = 16.dp, vertical = 14.dp)
          .testTag("${testTag}_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = summary,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
          imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = if (expanded) "Collapse $title" else "Expand $title",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }

      AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
        exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          content()
        }
      }
    }
  }
}

@Composable
private fun StorageGroupCard(
  group: KpopGroupSummary,
  totalLibraryBytes: Long,
  onOpenGroup: () -> Unit,
) {
  var expanded by remember { mutableStateOf(false) }
  val groupBytes = group.storageBytes
  val groupFraction = if (totalLibraryBytes <= 0L) 0f else (groupBytes.toFloat() / totalLibraryBytes.toFloat()).coerceIn(0f, 1f)
  val coverPhoto = remember(group.coverPhoto, group.previewPhotos) {
    group.coverPhoto ?: group.previewPhotos.firstOrNull()
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("studio_storage_group_${group.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { expanded = !expanded },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onOpenGroup),
        ) {
          PhotoThumbnail(
            photo = coverPhoto,
            contentDescription = group.name,
            modifier = Modifier.fillMaxSize(),
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = group.name,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = formatStorageBytes(groupBytes),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          LinearProgressIndicator(
            progress = { groupFraction },
            color = MaterialTheme.colorScheme.onSurface,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
              .fillMaxWidth()
              .height(4.dp)
              .clip(RoundedCornerShape(4.dp)),
          )
          Text(
            text = if (group.isSoloist) {
              val itemCount = group.teamVisiblePhotos.size + group.teamHiddenPhotos.size
              "Soloist · $itemCount ${if (itemCount == 1) "item" else "items"}"
            } else {
              "${group.memberCount} ${if (group.memberCount == 1) "member" else "members"} · ${group.visibleCount + group.hiddenCount} items"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (!group.isSoloist) {
          Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Collapse member storage" else "Expand member storage",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      AnimatedVisibility(visible = expanded && !group.isSoloist) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          StorageMemberRow(
            label = "Full Team",
            itemCount = group.teamVisiblePhotos.size + group.teamHiddenPhotos.size,
            bytes = group.teamStorageBytes,
            maxBytes = groupBytes,
          )
          group.members.forEach { member ->
            StorageMemberRow(
              label = member.stageName,
              itemCount = member.visibleCount + member.hiddenCount,
              bytes = member.storageBytes,
              maxBytes = groupBytes,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StorageMemberRow(
  label: String,
  itemCount: Int,
  bytes: Long,
  maxBytes: Long,
) {
  val fraction = if (maxBytes <= 0L) 0f else (bytes.toFloat() / maxBytes.toFloat()).coerceIn(0f, 1f)
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = "$itemCount · ${formatStorageBytes(bytes)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    LinearProgressIndicator(
      progress = { fraction },
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      modifier = Modifier
        .fillMaxWidth()
        .height(3.dp)
        .clip(RoundedCornerShape(3.dp)),
    )
  }
}

@Composable
private fun MetricTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
