package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GalleryLibraryState
import com.example.ui.components.PhotoThumbnail
import com.example.ui.components.SelectionCircleBadge
import com.example.ui.components.pinchGridZoom
import com.example.ui.components.rememberPinchGridZoomState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HiddenVaultScreen(
  library: GalleryLibraryState,
  hasVaultPin: Boolean,
  isVaultUnlocked: Boolean,
  onRequestUnlock: () -> Unit,
  onSetPin: () -> Unit,
  onRemovePin: () -> Unit,
  onLockNow: () -> Unit,
  onBack: () -> Unit,
  @Suppress("UNUSED_PARAMETER") onImportHidden: () -> Unit,
  onOpenPhoto: (photoIds: List<Long>, index: Int) -> Unit,
  onUnhide: (List<Long>) -> Unit,
  onMoveToAlbum: (List<Long>) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val haptic = LocalHapticFeedback.current
  var filterGroupId by remember { mutableStateOf<Long?>(null) }
  var selectedPhotoIds by remember { mutableStateOf(emptySet<Long>()) }

  val allArtists = library.allArtists

  val albumBadgeByPhotoId = remember(allArtists) {
    buildMap {
      allArtists.forEach { artist ->
        if (artist.isSoloist) {
          artist.teamHiddenPhotos.forEach { put(it.id, artist.name) }
        } else {
          artist.teamHiddenPhotos.forEach { put(it.id, "${artist.name} · Team") }
          artist.subUnits.forEach { unit ->
            unit.hiddenPhotos.forEach { put(it.id, unit.name) }
          }
          artist.members.forEach { member ->
            member.hiddenPhotos.forEach { put(it.id, member.stageName) }
          }
        }
      }
    }
  }

  val filtered = remember(library.hiddenPhotos, filterGroupId, allArtists) {
    if (filterGroupId == null) library.hiddenPhotos
    else {
      val artist = allArtists.firstOrNull { it.id == filterGroupId }
      artist?.allHiddenPhotos.orEmpty()
    }
  }
  val flatIds = remember(filtered) { filtered.map { it.id } }

  val hiddenZoomState = rememberPinchGridZoomState(initialColumns = 3, minColumns = 2, maxColumns = 5)
  val hiddenSpacing = if (hiddenZoomState.columns >= 4) 4.dp else 6.dp

  Box(modifier = modifier.fillMaxSize()) {
    LazyVerticalGrid(
      columns = GridCells.Fixed(hiddenZoomState.columns),
      contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 104.dp),
      horizontalArrangement = Arrangement.spacedBy(hiddenSpacing),
      verticalArrangement = Arrangement.spacedBy(hiddenSpacing),
      modifier = Modifier
        .fillMaxSize()
        .pinchGridZoom(hiddenZoomState, enabled = !hasVaultPin || isVaultUnlocked, haptic = haptic),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }, key = "vault_header") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("hidden_vault_back")) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              if (hasVaultPin) {
                if (isVaultUnlocked) {
                  OutlinedButton(onClick = onLockNow) {
                    Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Lock")
                  }
                }
                TextButton(onClick = onRemovePin) { Text("Remove PIN") }
              } else {
                OutlinedButton(
                  onClick = onSetPin,
                  modifier = Modifier.testTag("hidden_vault_set_pin"),
                ) {
                  Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Set PIN")
                }
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              "Hidden",
              style = MaterialTheme.typography.headlineLarge,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              "${library.totalHiddenCount} private ${if (library.totalHiddenCount == 1) "photo" else "photos"} hidden from Groups & Organize",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (!hasVaultPin || isVaultUnlocked) {
            if (allArtists.isNotEmpty()) {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                  FilterChip(
                    selected = filterGroupId == null,
                    onClick = { filterGroupId = null },
                    label = { Text("All (${library.totalHiddenCount})") },
                  )
                }
                items(allArtists, key = { it.id }) { artist ->
                  FilterChip(
                    selected = filterGroupId == artist.id,
                    onClick = { filterGroupId = artist.id },
                    label = { Text("${artist.name} (${artist.hiddenCount})") },
                  )
                }
              }
            }
          }
        }
      }

      if (hasVaultPin && !isVaultUnlocked) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "vault_locked_state") {
          LockedVaultCard(onUnlock = onRequestUnlock)
        }
      } else if (filtered.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "vault_empty_state") {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 20.dp),
          ) {
            Column(
              modifier = Modifier.padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Rounded.VisibilityOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(36.dp),
              )
              Text("Nothing hidden yet", style = MaterialTheme.typography.titleMedium)
              Text(
                "Hide any photo from Organize, Photo Viewer, or inside a K-pop group/member to move it here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(filtered, key = { it.id }) { photo ->
          val selected = photo.id in selectedPhotoIds
          val badge = albumBadgeByPhotoId[photo.id]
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
                  if (selectedPhotoIds.isNotEmpty()) {
                    selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
                  } else {
                    onOpenPhoto(flatIds, flatIds.indexOf(photo.id).coerceAtLeast(0))
                  }
                },
                onLongClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
                },
              ),
          ) {
            PhotoThumbnail(photo = photo, contentDescription = photo.title)
            if (selectedPhotoIds.isNotEmpty()) {
              SelectionCircleBadge(
                order = if (selected) 0 else null,
                modifier = Modifier
                  .align(Alignment.TopStart)
                  .padding(6.dp)
                  .size(24.dp),
              )
            } else if (!badge.isNullOrBlank()) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.62f),
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .padding(5.dp),
              ) {
                Text(
                  badge,
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
              }
            }
          }
        }
      }
    }

    if (selectedPhotoIds.isNotEmpty()) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        shadowElevation = 6.dp,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(16.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(onClick = {
            onUnhide(selectedPhotoIds.toList())
            selectedPhotoIds = emptySet()
          }) {
            Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Unhide")
          }
          OutlinedButton(onClick = {
            onMoveToAlbum(selectedPhotoIds.toList())
            selectedPhotoIds = emptySet()
          }) { Text("Move") }
          TextButton(onClick = { selectedPhotoIds = emptySet() }) { Text("Done") }
        }
      }
    }
  }
}
