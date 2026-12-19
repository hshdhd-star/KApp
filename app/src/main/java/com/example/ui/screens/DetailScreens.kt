package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlbumCategories
import com.example.data.AlbumGroupSummary
import com.example.data.AlbumSummary
import com.example.data.PhotoEntity
import com.example.ui.components.AccentColorPickerRow
import com.example.ui.components.AlbumTileCard
import com.example.ui.components.PhotoThumbnail
import com.example.ui.components.SelectionCircleBadge
import com.example.ui.components.pinchGridZoom
import com.example.ui.components.rememberPinchGridZoomState
import com.example.ui.theme.parseAccentColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
  group: AlbumGroupSummary,
  availableStandaloneAlbums: List<AlbumSummary>,
  columns: Int,
  onBack: () -> Unit,
  onOpenAlbum: (Long) -> Unit,
  onOpenPhoto: (photoIds: List<Long>, index: Int) -> Unit,
  onCreateAlbumInGroup: () -> Unit,
  onMoveAlbumIntoGroup: (Long) -> Unit,
  onRemoveAlbumFromGroup: (Long) -> Unit,
  onRenameGroup: (String, String) -> Unit,
  onFlattenGroup: (String, String) -> Unit,
  onUngroupAll: () -> Unit,
  onTogglePin: (Long) -> Unit,
  onDeleteAlbum: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var viewMode by remember { mutableIntStateOf(0) } // 0 = Sub-albums, 1 = Combined Photos
  var showMenu by remember { mutableStateOf(false) }
  var showEditDialog by remember { mutableStateOf(false) }
  var showFlattenDialog by remember { mutableStateOf(false) }
  var showAddExistingSheet by remember { mutableStateOf(false) }

  val accentColor = remember(group.accentHex) { parseAccentColor(group.accentHex) }
  val combinedPhotos = group.allUniquePhotos
  val combinedIds = remember(combinedPhotos) { combinedPhotos.map { it.id } }

  LazyVerticalGrid(
    columns = GridCells.Fixed(if (viewMode == 0) columns else 3),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
    horizontalArrangement = Arrangement.spacedBy(if (viewMode == 0) 12.dp else 6.dp),
    verticalArrangement = Arrangement.spacedBy(if (viewMode == 0) 16.dp else 6.dp),
    modifier = modifier.fillMaxSize(),
  ) {
    item(span = { GridItemSpan(maxLineSpan) }, key = "group_detail_header") {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("group_detail_back")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
          Row {
            IconButton(onClick = { showEditDialog = true }) {
              Icon(Icons.Rounded.Edit, contentDescription = "Edit group")
            }
            Box {
              IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More group options")
              }
              DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                  text = { Text("Flatten into 1 album") },
                  leadingIcon = { Icon(Icons.Rounded.Merge, null) },
                  onClick = {
                    showMenu = false
                    showFlattenDialog = true
                  },
                )
                DropdownMenuItem(
                  text = { Text("Ungroup all albums") },
                  leadingIcon = { Icon(Icons.Rounded.LayersClear, null) },
                  onClick = {
                    showMenu = false
                    onUngroupAll()
                  },
                )
              }
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = accentColor.copy(alpha = 0.16f),
            modifier = Modifier.size(44.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.Rounded.FolderCopy, contentDescription = null, tint = accentColor)
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(group.name, style = MaterialTheme.typography.headlineLarge)
            Text(
              "${group.albumCount} albums · ${group.totalUniquePhotoCount} unique photos",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = viewMode == 0,
            onClick = { viewMode = 0 },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          ) {
            Text("Albums (${group.albumCount})")
          }
          SegmentedButton(
            selected = viewMode == 1,
            onClick = { viewMode = 1 },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          ) {
            Text("All Photos (${combinedPhotos.size})")
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onCreateAlbumInGroup,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("New Album", maxLines = 1)
          }
          OutlinedButton(
            onClick = { showAddExistingSheet = true },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
            enabled = availableStandaloneAlbums.isNotEmpty(),
          ) {
            Icon(Icons.Rounded.DriveFileMove, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Pull In", maxLines = 1)
          }
          OutlinedButton(
            onClick = { showFlattenDialog = true },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
            enabled = group.albumCount >= 2,
          ) {
            Icon(Icons.Rounded.Merge, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Flatten", maxLines = 1)
          }
        }
      }
    }

    if (viewMode == 0) {
      items(group.albums, key = { it.id }) { album ->
        AlbumTileCard(
          album = album,
          isMergeMode = false,
          selectionOrder = null,
          onClick = { onOpenAlbum(album.id) },
          onLongClick = { onRemoveAlbumFromGroup(album.id) },
          onMoveToGroup = { onRemoveAlbumFromGroup(album.id) },
          onTogglePin = { onTogglePin(album.id) },
          onDelete = { onDeleteAlbum(album.id) },
        )
      }
    } else {
      items(combinedPhotos, key = { it.id }) { photo ->
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable {
              val idx = combinedIds.indexOf(photo.id).coerceAtLeast(0)
              onOpenPhoto(combinedIds, idx)
            }
        ) {
          PhotoThumbnail(photo = photo, contentDescription = photo.title)
          if (photo.isFavorite) {
            Surface(
              shape = CircleShape,
              color = Color.Black.copy(alpha = 0.45f),
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp),
            ) {
              Icon(
                Icons.Rounded.Favorite,
                contentDescription = "Favorite",
                tint = Color(0xFFFF8F75),
                modifier = Modifier
                  .padding(4.dp)
                  .size(12.dp),
              )
            }
          }
        }
      }
    }
  }

  if (showEditDialog) {
    var name by remember { mutableStateOf(group.name) }
    var accent by remember { mutableStateOf(group.accentHex) }
    AlertDialog(
      onDismissRequest = { showEditDialog = false },
      title = { Text("Edit Group") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Group name") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          AccentColorPickerRow(selectedHex = accent, onSelect = { accent = it })
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onRenameGroup(name.trim(), accent)
            showEditDialog = false
          },
          enabled = name.isNotBlank(),
        ) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
      },
    )
  }

  if (showFlattenDialog) {
    var name by remember { mutableStateOf(group.name) }
    var accent by remember { mutableStateOf(group.accentHex) }
    AlertDialog(
      onDismissRequest = { showFlattenDialog = false },
      icon = { Icon(Icons.Rounded.Merge, null, tint = parseAccentColor(accent)) },
      title = { Text("Flatten Group") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            "Combines all ${group.totalUniquePhotoCount} unique photos from ${group.albumCount} albums into one single album. Duplicates are automatically skipped and you can undo anytime.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("New album name") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          AccentColorPickerRow(selectedHex = accent, onSelect = { accent = it })
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onFlattenGroup(name.trim(), accent)
            showFlattenDialog = false
          },
          enabled = name.isNotBlank(),
        ) { Text("Flatten") }
      },
      dismissButton = {
        TextButton(onClick = { showFlattenDialog = false }) { Text("Cancel") }
      },
    )
  }

  if (showAddExistingSheet) {
    ModalBottomSheet(
      onDismissRequest = { showAddExistingSheet = false },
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
        Text("Pull albums into ${group.name}", style = MaterialTheme.typography.headlineSmall)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          items(availableStandaloneAlbums, key = { it.id }) { album ->
            ListItem(
              headlineContent = { Text(album.name) },
              supportingContent = { Text("${album.photoCount} photos") },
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
                .clickable {
                  onMoveAlbumIntoGroup(album.id)
                  showAddExistingSheet = false
                },
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlbumDetailScreen(
  album: AlbumSummary,
  allLibraryPhotos: List<PhotoEntity>,
  onBack: () -> Unit,
  onOpenPhoto: (photoIds: List<Long>, index: Int) -> Unit,
  onImportFromDevice: () -> Unit,
  onAddExistingPhotos: (List<Long>) -> Unit,
  onRemovePhotosFromAlbum: (List<Long>) -> Unit,
  onMoveToGroup: () -> Unit,
  onTogglePin: () -> Unit,
  onRenameAlbum: (String, String, String) -> Unit,
  onDeleteAlbum: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val haptic = LocalHapticFeedback.current
  val accentColor = remember(album.accentHex) { parseAccentColor(album.accentHex) }
  var selectedPhotoIds by remember { mutableStateOf(emptySet<Long>()) }
  val isSelectMode = selectedPhotoIds.isNotEmpty()
  var showEditDialog by remember { mutableStateOf(false) }
  var showAddLibrarySheet by remember { mutableStateOf(false) }
  var showMenu by remember { mutableStateOf(false) }

  val photoIds = remember(album.photos) { album.photos.map { it.id } }
  val candidatesToAdd = remember(allLibraryPhotos, photoIds) {
    allLibraryPhotos.filter { it.id !in photoIds }
  }

  val albumZoomState = rememberPinchGridZoomState(initialColumns = 3, minColumns = 2, maxColumns = 5)
  val albumSpacing = if (albumZoomState.columns >= 4) 4.dp else 6.dp

  Box(modifier = modifier.fillMaxSize()) {
    LazyVerticalGrid(
      columns = GridCells.Fixed(albumZoomState.columns),
      contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 104.dp),
      horizontalArrangement = Arrangement.spacedBy(albumSpacing),
      verticalArrangement = Arrangement.spacedBy(albumSpacing),
      modifier = Modifier
        .fillMaxSize()
        .pinchGridZoom(albumZoomState, haptic = haptic),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }, key = "album_hero") {
        Column(
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Hero Cover Banner with overlaid controls
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(210.dp)
              .clip(RoundedCornerShape(26.dp))
              .background(MaterialTheme.colorScheme.surfaceContainerHigh),
          ) {
            PhotoThumbnail(photo = album.coverPhoto, contentDescription = album.name)
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    listOf(
                      Color.Black.copy(alpha = 0.36f),
                      Color.Transparent,
                      Color.Black.copy(alpha = 0.72f),
                    )
                  )
                )
            )

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(onClick = onBack, modifier = Modifier.testTag("album_detail_back")) {
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.42f)) {
                  Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.padding(8.dp),
                  )
                }
              }
              Row {
                IconButton(onClick = { showEditDialog = true }) {
                  Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.42f)) {
                    Icon(
                      Icons.Rounded.Edit,
                      contentDescription = "Edit album",
                      tint = Color.White,
                      modifier = Modifier.padding(8.dp),
                    )
                  }
                }
                Box {
                  IconButton(onClick = { showMenu = true }) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.42f)) {
                      Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = "Album options",
                        tint = Color.White,
                        modifier = Modifier.padding(8.dp),
                      )
                    }
                  }
                  DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                      text = { Text("Move to group") },
                      leadingIcon = { Icon(Icons.Rounded.DriveFileMove, null) },
                      onClick = {
                        showMenu = false
                        onMoveToGroup()
                      },
                    )
                    DropdownMenuItem(
                      text = { Text(if (album.isPinned) "Unpin album" else "Pin to top") },
                      leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                      onClick = {
                        showMenu = false
                        onTogglePin()
                      },
                    )
                    DropdownMenuItem(
                      text = { Text("Remove album") },
                      leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                      onClick = {
                        showMenu = false
                        onDeleteAlbum()
                      },
                    )
                  }
                }
              }
            }

            Column(
              modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(shape = RoundedCornerShape(8.dp), color = accentColor) {
                  Text(
                    text = album.album.categoryTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                album.groupName?.let { gName ->
                  Surface(shape = RoundedCornerShape(8.dp), color = Color.Black.copy(alpha = 0.55f)) {
                    Text(
                      text = gName,
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
              }
              Text(
                text = album.name,
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${album.photoCount} ${if (album.photoCount == 1) "photo" else "photos"}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
              )
            }
          }

          // Quick Action Row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onImportFromDevice,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("album_import_button"),
            ) {
              Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Import", maxLines = 1)
            }
            OutlinedButton(
              onClick = { showAddLibrarySheet = true },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f),
              enabled = candidatesToAdd.isNotEmpty(),
            ) {
              Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("From Library", maxLines = 1)
            }
            OutlinedButton(
              onClick = onMoveToGroup,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.DriveFileMove, null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Group", maxLines = 1)
            }
          }
        }
      }

      items(album.photos, key = { it.id }) { photo ->
        val selected = photo.id in selectedPhotoIds
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .border(
              width = if (selected) 3.dp else 0.dp,
              color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
              shape = RoundedCornerShape(10.dp),
            )
            .combinedClickable(
              onClick = {
                if (isSelectMode) {
                  selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
                } else {
                  val idx = photoIds.indexOf(photo.id).coerceAtLeast(0)
                  onOpenPhoto(photoIds, idx)
                }
              },
              onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
              },
            )
        ) {
          PhotoThumbnail(photo = photo, contentDescription = photo.title)
          if (isSelectMode) {
            SelectionCircleBadge(
              order = if (selected) 0 else null,
              modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .size(24.dp),
            )
          } else if (photo.isFavorite) {
            Surface(
              shape = CircleShape,
              color = Color.Black.copy(alpha = 0.45f),
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp),
            ) {
              Icon(
                Icons.Rounded.Favorite,
                contentDescription = "Favorite",
                tint = Color(0xFFFF8F75),
                modifier = Modifier
                  .padding(4.dp)
                  .size(12.dp),
              )
            }
          }
        }
      }
    }

    if (isSelectMode) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 8.dp,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(16.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("${selectedPhotoIds.size} selected", style = MaterialTheme.typography.titleSmall)
          Button(
            onClick = {
              onRemovePhotosFromAlbum(selectedPhotoIds.toList())
              selectedPhotoIds = emptySet()
            }
          ) {
            Icon(Icons.Rounded.RemoveCircleOutline, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Remove")
          }
          TextButton(onClick = { selectedPhotoIds = emptySet() }) { Text("Done") }
        }
      }
    }
  }

  if (showEditDialog) {
    var name by remember { mutableStateOf(album.name) }
    var accent by remember { mutableStateOf(album.accentHex) }
    var category by remember { mutableStateOf(album.album.categoryTag) }
    AlertDialog(
      onDismissRequest = { showEditDialog = false },
      title = { Text("Edit Album") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Album name") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          AccentColorPickerRow(selectedHex = accent, onSelect = { accent = it })
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AlbumCategories.take(6).forEach { cat ->
              FilterChip(
                selected = category == cat,
                onClick = { category = cat },
                label = { Text(cat) },
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onRenameAlbum(name.trim(), accent, category)
            showEditDialog = false
          },
          enabled = name.isNotBlank(),
        ) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
      },
    )
  }

  if (showAddLibrarySheet) {
    var picked by remember { mutableStateOf(emptySet<Long>()) }
    ModalBottomSheet(
      onDismissRequest = { showAddLibrarySheet = false },
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Add from Library", style = MaterialTheme.typography.headlineSmall)
        LazyVerticalGrid(
          columns = GridCells.Fixed(4),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        ) {
          items(candidatesToAdd, key = { it.id }) { photo ->
            val isPicked = photo.id in picked
            Box(
              modifier = Modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .border(
                  width = if (isPicked) 3.dp else 0.dp,
                  color = if (isPicked) MaterialTheme.colorScheme.primary else Color.Transparent,
                  shape = RoundedCornerShape(10.dp),
                )
                .clickable {
                  picked = if (isPicked) picked - photo.id else picked + photo.id
                }
            ) {
              PhotoThumbnail(photo = photo, contentDescription = photo.title)
              if (isPicked) {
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
        Button(
          onClick = {
            onAddExistingPhotos(picked.toList())
            showAddLibrarySheet = false
          },
          enabled = picked.isNotEmpty(),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Add ${picked.size} ${if (picked.size == 1) "photo" else "photos"}")
        }
      }
    }
  }
}
