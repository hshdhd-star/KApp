package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlbumGroupSummary
import com.example.data.AlbumSummary
import com.example.data.PhotoEntity

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GroupMosaicCard(
  group: AlbumGroupSummary,
  isMergeMode: Boolean,
  selectionOrder: Int?,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onUngroup: () -> Unit,
  onFlatten: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val isSelected = selectionOrder != null
  val cardScale by animateFloatAsState(
    targetValue = if (isSelected) 0.95f else 1f,
    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
    label = "group_card_scale",
  )
  var menuExpanded by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .scale(cardScale)
      .testTag("group_card_${group.id}")
      .combinedClickable(
        onClick = onClick,
        onLongClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onLongClick()
        },
      ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .clip(RoundedCornerShape(18.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .border(
          width = if (isSelected) 2.5.dp else 1.dp,
          color = if (isSelected) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
          },
          shape = RoundedCornerShape(18.dp),
        )
    ) {
      MosaicGridPreview(
        photos = group.previewPhotos,
        modifier = Modifier.fillMaxSize(),
      )

      if (isMergeMode) {
        SelectionCircleBadge(
          order = selectionOrder,
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(10.dp),
        )
      } else {
        Box(modifier = Modifier.align(Alignment.TopEnd)) {
          IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.testTag("group_menu_${group.id}"),
          ) {
            Surface(
              shape = CircleShape,
              color = Color.Black.copy(alpha = 0.36f),
              modifier = Modifier.size(28.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.MoreVert,
                  contentDescription = "Group options",
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
          DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            DropdownMenuItem(
              text = { Text("Select to merge") },
              leadingIcon = { Icon(Icons.Rounded.AutoAwesomeMosaic, null) },
              onClick = {
                menuExpanded = false
                onLongClick()
              },
            )
            DropdownMenuItem(
              text = { Text("Flatten into 1 album") },
              leadingIcon = { Icon(Icons.Rounded.DriveFileMove, null) },
              onClick = {
                menuExpanded = false
                onFlatten()
              },
            )
            DropdownMenuItem(
              text = { Text("Ungroup albums") },
              leadingIcon = { Icon(Icons.Rounded.FolderCopy, null) },
              onClick = {
                menuExpanded = false
                onUngroup()
              },
            )
          }
        }
      }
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
      text = group.totalUniquePhotoCount.toString(),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 2.dp),
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlbumTileCard(
  album: AlbumSummary,
  isMergeMode: Boolean,
  selectionOrder: Int?,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onMoveToGroup: () -> Unit,
  onTogglePin: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val isSelected = selectionOrder != null
  val cardScale by animateFloatAsState(
    targetValue = if (isSelected) 0.95f else 1f,
    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
    label = "album_card_scale",
  )
  var menuExpanded by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .scale(cardScale)
      .testTag("album_card_${album.id}")
      .combinedClickable(
        onClick = onClick,
        onLongClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onLongClick()
        },
      ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .clip(RoundedCornerShape(18.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .border(
          width = if (isSelected) 2.5.dp else 1.dp,
          color = if (isSelected) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
          },
          shape = RoundedCornerShape(18.dp),
        )
    ) {
      PhotoThumbnail(
        photo = album.coverPhoto,
        contentDescription = "${album.name} cover photo",
        modifier = Modifier.fillMaxSize(),
      )

      if (isMergeMode) {
        SelectionCircleBadge(
          order = selectionOrder,
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(10.dp),
        )
      } else {
        if (album.isPinned) {
          Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.42f),
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PushPin,
              contentDescription = "Pinned",
              tint = Color.White,
              modifier = Modifier
                .padding(5.dp)
                .size(12.dp),
            )
          }
        }

        Box(modifier = Modifier.align(Alignment.TopEnd)) {
          IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.testTag("album_menu_${album.id}"),
          ) {
            Surface(
              shape = CircleShape,
              color = Color.Black.copy(alpha = 0.36f),
              modifier = Modifier.size(28.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.MoreVert,
                  contentDescription = "Album options",
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
          DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            DropdownMenuItem(
              text = { Text("Merge with...") },
              leadingIcon = { Icon(Icons.Rounded.AutoAwesomeMosaic, null) },
              onClick = {
                menuExpanded = false
                onLongClick()
              },
            )
            DropdownMenuItem(
              text = { Text("Move to group") },
              leadingIcon = { Icon(Icons.Rounded.DriveFileMove, null) },
              onClick = {
                menuExpanded = false
                onMoveToGroup()
              },
            )
            DropdownMenuItem(
              text = { Text(if (album.isPinned) "Unpin album" else "Pin to top") },
              leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
              onClick = {
                menuExpanded = false
                onTogglePin()
              },
            )
            DropdownMenuItem(
              text = { Text("Remove album") },
              onClick = {
                menuExpanded = false
                onDelete()
              },
            )
          }
        }
      }
    }

    Spacer(Modifier.height(8.dp))
    Text(
      text = album.name,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onBackground,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 2.dp),
    )
    Text(
      text = album.photoCount.toString(),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 2.dp),
    )
  }
}

@Composable
fun MosaicGridPreview(
  photos: List<PhotoEntity>,
  modifier: Modifier = Modifier,
) {
  when {
    photos.isEmpty() -> PhotoThumbnail(photo = null, contentDescription = null, modifier = modifier)
    photos.size == 1 -> PhotoThumbnail(photo = photos[0], contentDescription = null, modifier = modifier)
    photos.size == 2 -> Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
      PhotoThumbnail(photo = photos[0], contentDescription = null, modifier = Modifier.weight(1f).fillMaxHeight())
      PhotoThumbnail(photo = photos[1], contentDescription = null, modifier = Modifier.weight(1f).fillMaxHeight())
    }
    photos.size == 3 -> Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
      PhotoThumbnail(photo = photos[0], contentDescription = null, modifier = Modifier.weight(1f).fillMaxHeight())
      Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        PhotoThumbnail(photo = photos[1], contentDescription = null, modifier = Modifier.weight(1f).fillMaxWidth())
        PhotoThumbnail(photo = photos[2], contentDescription = null, modifier = Modifier.weight(1f).fillMaxWidth())
      }
    }
    else -> Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        PhotoThumbnail(photo = photos[0], contentDescription = null, modifier = Modifier.weight(1f).fillMaxHeight())
        PhotoThumbnail(photo = photos[1], contentDescription = null, modifier = Modifier.weight(1f).fillMaxHeight())
      }
      Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        PhotoThumbnail(photo = photos[2], contentDescription = null, modifier = Modifier.weight(1f).fillMaxHeight())
        PhotoThumbnail(photo = photos[3], contentDescription = null, modifier = Modifier.weight(1f).fillMaxHeight())
      }
    }
  }
}

@Composable
fun SelectionCircleBadge(
  order: Int?,
  modifier: Modifier = Modifier,
) {
  val selected = order != null
  Surface(
    shape = CircleShape,
    color = if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.42f),
    modifier = modifier
      .size(28.dp)
      .border(2.dp, Color.White, CircleShape),
  ) {
    Box(contentAlignment = Alignment.Center) {
      if (selected) {
        if (order > 0) {
          Text(
            text = order.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.Bold,
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Selected",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}
