package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PhotoEntity
import com.example.data.PhotoSortOrder
import com.example.ui.FolioUiState
import com.example.ui.components.PhotoThumbnail
import com.example.ui.components.SelectionCircleBadge
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class PictureFilter(val label: String) {
  ALL("All"),
  FAVORITES("Favorites"),
  UNSORTED("Unsorted"),
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PicturesScreen(
  allPhotos: List<PhotoEntity>,
  unsortedPhotos: List<PhotoEntity>,
  uiState: FolioUiState,
  onToggleGridColumns: () -> Unit,
  onCycleSort: () -> Unit,
  onImportFromDevice: () -> Unit,
  onOpenPhoto: (photoIds: List<Long>, index: Int) -> Unit,
  onEnterSelectMode: (Long) -> Unit,
  onTogglePhotoSelection: (Long) -> Unit,
  onExitSelectMode: () -> Unit,
  onAddSelectedToAlbum: () -> Unit,
  onMoveSelectedToAlbum: () -> Unit,
  onHideSelected: () -> Unit,
  onFavoriteSelected: () -> Unit,
  onDeleteSelected: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  var filter by remember { mutableStateOf(PictureFilter.ALL) }

  val filteredPhotos = remember(allPhotos, unsortedPhotos, filter, uiState.photoSortOrder) {
    val base = when (filter) {
      PictureFilter.ALL -> allPhotos
      PictureFilter.FAVORITES -> allPhotos.filter { it.isFavorite }
      PictureFilter.UNSORTED -> unsortedPhotos
    }
    when (uiState.photoSortOrder) {
      PhotoSortOrder.RECENT -> base.sortedByDescending { it.dateTaken }
      PhotoSortOrder.DATE -> base.sortedBy { it.dateTaken }
      PhotoSortOrder.ALPHABETICAL -> base.sortedBy { it.title.lowercase() }
    }
  }

  val grouped = remember(filteredPhotos, uiState.photoSortOrder) {
    if (uiState.photoSortOrder == PhotoSortOrder.ALPHABETICAL) {
      listOf("All Photos (A–Z)" to filteredPhotos)
    } else {
      groupPhotosByDate(filteredPhotos)
    }
  }

  val flatPhotoIds = remember(filteredPhotos) { filteredPhotos.map { it.id } }

  Box(modifier = modifier.fillMaxSize()) {
    LazyVerticalGrid(
      columns = GridCells.Fixed(uiState.photoGridColumns),
      contentPadding = PaddingValues(
        start = 12.dp,
        end = 12.dp,
        top = 8.dp,
        bottom = if (uiState.isPhotoSelectMode) 120.dp else 104.dp,
      ),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }, key = "pictures_header") {
        Column(
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (uiState.isPhotoSelectMode) {
                  "${uiState.selectedPhotoIds.size} selected"
                } else {
                  "Pictures"
                },
                style = MaterialTheme.typography.displaySmall,
              )
              Text(
                text = "${filteredPhotos.size} ${if (filteredPhotos.size == 1) "item" else "items"} · ${uiState.photoSortOrder.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row {
              if (uiState.isPhotoSelectMode) {
                IconButton(onClick = onExitSelectMode) {
                  Icon(Icons.Rounded.Close, contentDescription = "Exit selection")
                }
              } else {
                IconButton(
                  onClick = onImportFromDevice,
                  modifier = Modifier.testTag("pictures_import_button"),
                ) {
                  Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Import photos from device")
                }
                IconButton(onClick = onCycleSort) {
                  Icon(Icons.Rounded.SwapVert, contentDescription = "Change sort order")
                }
                IconButton(
                  onClick = onToggleGridColumns,
                  modifier = Modifier.testTag("pictures_grid_toggle"),
                ) {
                  Icon(Icons.Rounded.GridView, contentDescription = "Change grid density")
                }
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PictureFilter.entries.forEach { option ->
              FilterChip(
                selected = filter == option,
                onClick = { filter = option },
                label = {
                  Text(
                    when (option) {
                      PictureFilter.UNSORTED -> "Unsorted (${unsortedPhotos.size})"
                      else -> option.label
                    }
                  )
                },
                modifier = Modifier.testTag("pictures_filter_${option.name.lowercase()}"),
              )
            }
          }
        }
      }

      if (filteredPhotos.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "pictures_empty") {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 4.dp, vertical = 20.dp),
          ) {
            Column(
              modifier = Modifier.padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                modifier = Modifier.size(44.dp),
              )
              Text(
                text = when (filter) {
                  PictureFilter.UNSORTED -> "Everything is organized"
                  PictureFilter.FAVORITES -> "No favorites yet"
                  PictureFilter.ALL -> "Your gallery is ready"
                },
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = when (filter) {
                  PictureFilter.UNSORTED -> "All photos currently belong to at least one album."
                  PictureFilter.FAVORITES -> "Tap the heart on any photo to keep it here."
                  PictureFilter.ALL -> "Import photos directly from your device using the system Photo Picker."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(onClick = onImportFromDevice) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Import Photos")
              }
            }
          }
        }
      } else {
        grouped.forEach { (sectionTitle, sectionPhotos) ->
          item(span = { GridItemSpan(maxLineSpan) }, key = "section_$sectionTitle") {
            Text(
              text = sectionTitle,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onBackground,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 2.dp),
            )
          }
          items(sectionPhotos, key = { it.id }) { photo ->
            val selected = photo.id in uiState.selectedPhotoIds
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
                .testTag("photo_tile_${photo.id}")
                .combinedClickable(
                  onClick = {
                    if (uiState.isPhotoSelectMode) {
                      onTogglePhotoSelection(photo.id)
                    } else {
                      val idx = flatPhotoIds.indexOf(photo.id).coerceAtLeast(0)
                      onOpenPhoto(flatPhotoIds, idx)
                    }
                  },
                  onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (uiState.isPhotoSelectMode) onTogglePhotoSelection(photo.id) else onEnterSelectMode(photo.id)
                  },
                )
            ) {
              PhotoThumbnail(photo = photo, contentDescription = photo.title)
              if (uiState.isPhotoSelectMode) {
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
                    imageVector = Icons.Rounded.Favorite,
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
    }

    // Floating multi-select photo bar
    if (uiState.isPhotoSelectMode) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 8.dp,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(horizontal = 16.dp, vertical = 16.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(onClick = onAddSelectedToAlbum) {
            Icon(Icons.Rounded.CreateNewFolder, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Album")
          }
          IconButton(
            onClick = onMoveSelectedToAlbum,
            modifier = Modifier.testTag("pictures_move_selected_button"),
          ) {
            Icon(Icons.Rounded.DriveFileMove, contentDescription = "Move to album")
          }
          IconButton(onClick = onHideSelected) {
            Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide selected photos")
          }
          IconButton(onClick = onFavoriteSelected) {
            Icon(Icons.Rounded.FavoriteBorder, contentDescription = "Favorite selected")
          }
          IconButton(onClick = onDeleteSelected) {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = "Delete selected",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }
}

private fun groupPhotosByDate(photos: List<PhotoEntity>): List<Pair<String, List<PhotoEntity>>> {
  val todayCal = Calendar.getInstance()
  val formatter = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
  return photos.groupBy { photo ->
    val cal = Calendar.getInstance().apply { timeInMillis = photo.dateTaken }
    val diffDays = ((todayCal.timeInMillis - cal.timeInMillis) / 86_400_000L).toInt()
    when {
      todayCal.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
        todayCal.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR) -> "Today"
      diffDays in 1..6 -> "This Week"
      diffDays in 7..30 -> "Earlier This Month"
      else -> formatter.format(Date(photo.dateTaken))
    }
  }.toList()
}
