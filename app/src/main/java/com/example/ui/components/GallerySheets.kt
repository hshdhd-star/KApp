package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlbumCategories
import com.example.data.AlbumGroupSummary
import com.example.data.AlbumSummary
import com.example.data.MergeHistoryEntity
import com.example.data.PhotoEntity
import com.example.ui.MergeDialogMode
import com.example.ui.theme.AccentPaletteOptions
import com.example.ui.theme.parseAccentColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccentColorPickerRow(
  selectedHex: String,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    AccentPaletteOptions.forEach { hex ->
      val color = remember(hex) { parseAccentColor(hex) }
      val selected = hex.equals(selectedHex, ignoreCase = true)
      Box(
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .size(34.dp)
          .clip(CircleShape)
          .background(color)
          .border(
            width = if (selected) 3.dp else 0.dp,
            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
            shape = CircleShape,
          )
          .clickable { onSelect(hex) },
        contentAlignment = Alignment.Center,
      ) {
        if (selected) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Selected color",
            tint = Color.White,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateAlbumBottomSheet(
  existingGroups: List<AlbumGroupSummary>,
  allPhotos: List<PhotoEntity>,
  initialGroupId: Long?,
  initialPhotoIds: List<Long>,
  onDismiss: () -> Unit,
  onPickFromDevice: (onImported: (List<Long>) -> Unit) -> Unit,
  onCreate: (name: String, accentHex: String, category: String, groupId: Long?, newGroupName: String?, photoIds: List<Long>) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember { mutableStateOf("") }
  var accentHex by remember { mutableStateOf(AccentPaletteOptions.first()) }
  var selectedCategory by remember { mutableStateOf(AlbumCategories.first()) }
  var selectedGroupId by remember { mutableStateOf<Long?>(initialGroupId) }
  var createNewGroup by remember { mutableStateOf(false) }
  var newGroupName by remember { mutableStateOf("") }
  var selectedPhotoIds by remember { mutableStateOf(initialPhotoIds.toSet()) }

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
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = parseAccentColor(accentHex).copy(alpha = 0.16f),
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.CreateNewFolder,
              contentDescription = null,
              tint = parseAccentColor(accentHex),
            )
          }
        }
        Column {
          Text("Create Smart Album", style = MaterialTheme.typography.headlineSmall)
          Text(
            "Tag, color-code, group & add photos in one step",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Album name") },
        placeholder = { Text("e.g., Kyoto Autumn") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("create_album_name_input"),
      )

      Text("Accent color", style = MaterialTheme.typography.labelLarge)
      AccentColorPickerRow(selectedHex = accentHex, onSelect = { accentHex = it })

      Text("Category", style = MaterialTheme.typography.labelLarge)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        AlbumCategories.take(6).forEach { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = cat },
            label = { Text(cat) },
          )
        }
      }

      Text("Place inside a group (optional)", style = MaterialTheme.typography.labelLarge)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = !createNewGroup && selectedGroupId == null,
            onClick = {
              createNewGroup = false
              selectedGroupId = null
            },
            label = { Text("Standalone") },
          )
        }
        items(existingGroups, key = { it.id }) { g ->
          FilterChip(
            selected = !createNewGroup && selectedGroupId == g.id,
            onClick = {
              createNewGroup = false
              selectedGroupId = g.id
            },
            leadingIcon = { Icon(Icons.Rounded.FolderCopy, null, modifier = Modifier.size(16.dp)) },
            label = { Text(g.name) },
          )
        }
        item {
          FilterChip(
            selected = createNewGroup,
            onClick = { createNewGroup = true },
            leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null, modifier = Modifier.size(16.dp)) },
            label = { Text("+ New group") },
          )
        }
      }

      if (createNewGroup) {
        OutlinedTextField(
          value = newGroupName,
          onValueChange = { newGroupName = it },
          label = { Text("New group name") },
          placeholder = { Text("e.g., 2026 Trips") },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Include photos (${selectedPhotoIds.size})",
          style = MaterialTheme.typography.labelLarge,
        )
        TextButton(
          onClick = {
            onPickFromDevice { newIds ->
              selectedPhotoIds = selectedPhotoIds + newIds
            }
          },
          modifier = Modifier.testTag("create_album_import_button"),
        ) {
          Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Pick from device")
        }
      }

      if (allPhotos.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(allPhotos, key = { it.id }) { photo ->
            val picked = photo.id in selectedPhotoIds
            Box(
              modifier = Modifier
                .size(74.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(
                  width = if (picked) 2.5.dp else 0.dp,
                  color = if (picked) MaterialTheme.colorScheme.primary else Color.Transparent,
                  shape = RoundedCornerShape(14.dp),
                )
                .clickable {
                  selectedPhotoIds = if (picked) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
                }
            ) {
              PhotoThumbnail(photo = photo, contentDescription = photo.title)
              if (picked) {
                SelectionCircleBadge(
                  order = 0,
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(22.dp),
                )
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f),
        ) {
          Text("Cancel")
        }
        Button(
          onClick = {
            onCreate(
              name,
              accentHex,
              selectedCategory,
              if (createNewGroup) null else selectedGroupId,
              if (createNewGroup) newGroupName else null,
              selectedPhotoIds.toList(),
            )
          },
          enabled = name.isNotBlank(),
          modifier = Modifier
            .weight(1.4f)
            .testTag("create_album_confirm_button"),
        ) {
          Text("Create album")
        }
      }
    }
  }
}

@Composable
fun MergeConfirmationDialog(
  mode: MergeDialogMode,
  selectedAlbumCount: Int,
  selectedGroupCount: Int,
  onDismiss: () -> Unit,
  onConfirm: (name: String, accentHex: String) -> Unit,
) {
  val isGroup = mode is MergeDialogMode.Group
  val initialName = when (mode) {
    is MergeDialogMode.Group -> mode.suggestedName
    is MergeDialogMode.Flatten -> mode.suggestedName
  }
  val initialAccent = when (mode) {
    is MergeDialogMode.Group -> mode.suggestedAccent
    is MergeDialogMode.Flatten -> mode.suggestedAccent
  }
  var name by remember { mutableStateOf(initialName) }
  var accentHex by remember { mutableStateOf(initialAccent) }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = if (isGroup) Icons.Rounded.FolderCopy else Icons.Rounded.Merge,
        contentDescription = null,
        tint = parseAccentColor(accentHex),
      )
    },
    title = {
      Text(if (isGroup) "Combine into Group" else "Flatten & Merge")
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = if (isGroup) {
            "Keeps each selected album separate inside one clean group folder ($selectedAlbumCount albums, $selectedGroupCount groups). You can undo or ungroup anytime."
          } else {
            "Combines all photos into a single album and skips duplicates automatically. Original layout is saved in Merge History for instant undo."
          },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(if (isGroup) "Group name" else "Merged album name") },
          placeholder = { Text(if (isGroup) "e.g., Summer 2026" else "e.g., Combined Highlights") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("merge_dialog_name_input"),
        )
        AccentColorPickerRow(selectedHex = accentHex, onSelect = { accentHex = it })
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(name.trim(), accentHex) },
        enabled = name.isNotBlank(),
        modifier = Modifier.testTag("merge_dialog_confirm_button"),
      ) {
        Text(if (isGroup) "Create Group" else "Merge Photos")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveAlbumToGroupSheet(
  album: AlbumSummary,
  groups: List<AlbumGroupSummary>,
  onDismiss: () -> Unit,
  onMoveToGroup: (Long?) -> Unit,
  onCreateGroupAndMove: (String, String) -> Unit,
) {
  var showNewGroup by remember { mutableStateOf(false) }
  var newGroupName by remember { mutableStateOf("") }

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
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text("Move \"${album.name}\"", style = MaterialTheme.typography.headlineSmall)
      Text(
        "Drop into an existing group or leave standalone",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(4.dp))

      if (album.album.groupId != null) {
        ListItem(
          headlineContent = { Text("Move out to standalone") },
          supportingContent = { Text("Place directly on the Albums grid") },
          leadingContent = { Icon(Icons.Rounded.LayersClear, null) },
          modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onMoveToGroup(null) },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }

      groups.forEach { group ->
        val isCurrent = album.album.groupId == group.id
        ListItem(
          headlineContent = { Text(group.name) },
          supportingContent = { Text("${group.albumCount} albums · ${group.totalUniquePhotoCount} photos") },
          leadingContent = {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = parseAccentColor(group.accentHex).copy(alpha = 0.16f),
              modifier = Modifier.size(40.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  Icons.Rounded.FolderCopy,
                  null,
                  tint = parseAccentColor(group.accentHex),
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          },
          trailingContent = {
            if (isCurrent) {
              Icon(Icons.Rounded.Check, contentDescription = "Current group", tint = MaterialTheme.colorScheme.primary)
            }
          },
          modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !isCurrent) { onMoveToGroup(group.id) },
        )
      }

      if (showNewGroup) {
        Spacer(Modifier.height(4.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = newGroupName,
            onValueChange = { newGroupName = it },
            label = { Text("New group name") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
          )
          Button(
            onClick = { onCreateGroupAndMove(newGroupName.trim(), album.accentHex) },
            enabled = newGroupName.isNotBlank(),
          ) {
            Text("Save")
          }
        }
      } else {
        OutlinedButton(
          onClick = { showNewGroup = true },
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        ) {
          Icon(Icons.Rounded.CreateNewFolder, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Create new group for this album")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPhotosToAlbumSheet(
  photoCount: Int,
  albums: List<AlbumSummary>,
  onDismiss: () -> Unit,
  onSelectAlbum: (Long) -> Unit,
  onCreateNewAlbumWithPhotos: () -> Unit,
) {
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
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        "Add $photoCount ${if (photoCount == 1) "photo" else "photos"} to album",
        style = MaterialTheme.typography.headlineSmall,
      )
      OutlinedButton(
        onClick = {
          onDismiss()
          onCreateNewAlbumWithPhotos()
        },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(Icons.Rounded.CreateNewFolder, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("New album from selection")
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 4.dp))
      LazyColumn(
        contentPadding = PaddingValues(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        items(albums, key = { it.id }) { album ->
          ListItem(
            headlineContent = { Text(album.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = {
              Text(
                "${album.photoCount} photos" + (album.groupName?.let { " · $it" } ?: ""),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            leadingContent = {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(RoundedCornerShape(12.dp))
              ) {
                PhotoThumbnail(photo = album.coverPhoto, contentDescription = null)
              }
            },
            modifier = Modifier
              .clip(RoundedCornerShape(16.dp))
              .clickable { onSelectAlbum(album.id) },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MergeHistorySheet(
  history: List<MergeHistoryEntity>,
  onDismiss: () -> Unit,
  onUndo: (Long) -> Unit,
) {
  val dateFormatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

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
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.primary)
        Text("Merge History", style = MaterialTheme.typography.headlineSmall)
      }
      if (history.isEmpty()) {
        Text(
          "Your group merges, flattens, and moves will appear here so you can undo any change safely.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 16.dp),
        )
      } else {
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(bottom = 12.dp),
        ) {
          items(history, key = { it.id }) { item ->
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (item.isUndone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = dateFormatter.format(Date(item.createdAt)) + if (item.isUndone) " · Restored" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (!item.isUndone) {
                  OutlinedButton(onClick = { onUndo(item.id) }) {
                    Icon(Icons.Rounded.Undo, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Undo")
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
