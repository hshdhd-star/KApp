package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.KpopGroupSummary
import com.example.data.KpopMemberSummary
import com.example.data.KpopPositions
import com.example.data.KpopSubUnitSummary
import com.example.data.MediaTypeFilter
import com.example.data.PhotoEntity
import com.example.data.PhotoSortOrder
import com.example.data.isVideoMedia
import com.example.data.sortPhotosByOrder
import com.example.ui.components.AccentColorPickerRow
import com.example.ui.components.AddKpopMemberSheet
import com.example.ui.components.CreateSubUnitSheet
import com.example.ui.components.EditKpopMemberSheet
import com.example.ui.components.GridDragReorderState
import com.example.ui.components.MediaTypeFilterMenuButton
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.components.MosaicGridPreview
import com.example.ui.components.MutedVideoPreview
import com.example.ui.components.PhotoThumbnail
import com.example.ui.components.SelectionCircleBadge
import com.example.ui.components.dragReorderItem
import com.example.ui.components.gridLongPressReorder
import com.example.ui.components.pinchGridZoom
import com.example.ui.components.rememberActiveVideoPreviewIds
import com.example.ui.components.rememberPinchGridZoomState
import com.example.ui.components.swapByKey
import com.example.ui.theme.parseAccentColor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KpopGroupDetailScreen(
  group: KpopGroupSummary,
  allVisiblePhotos: List<PhotoEntity>,
  hasVaultPin: Boolean,
  isVaultUnlocked: Boolean,
  onRequestUnlockVault: () -> Unit,
  onBack: () -> Unit,
  onOpenMember: (Long) -> Unit,
  onOpenSubUnit: (Long) -> Unit,
  onOpenPhoto: (photoIds: List<Long>, index: Int, albumId: Long?, isHidden: Boolean) -> Unit,
  onImportToAlbum: (albumId: Long, markHidden: Boolean) -> Unit,
  onMoveExistingToAlbum: (photoIds: List<Long>, albumId: Long, label: String) -> Unit,
  onMovePhotosSheet: (photoIds: List<Long>) -> Unit,
  onAddMember: (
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
  onBatchAddMembers: (String) -> Unit,
  onToggleMemberBias: (Long) -> Unit,
  onSetMemberCover: (memberId: Long, photoId: Long) -> Unit,
  onPickDeviceCoverForMember: (memberId: Long) -> Unit,
  onSetGroupCover: (photoId: Long?) -> Unit,
  onPickDeviceGroupCover: () -> Unit,
  @Suppress("UNUSED_PARAMETER") onCreateSubUnit: (name: String, accentHex: String, memberIds: List<Long>) -> Unit,
  onUpdateGroup: (name: String, fandom: String, agency: String, accentHex: String) -> Unit,
  onDeleteGroup: () -> Unit,
  onSetPhotosHidden: (List<Long>, Boolean) -> Unit,
  onReorderMembers: (List<Long>) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showingHidden by remember { mutableStateOf(false) }
  var showMoreMenu by remember { mutableStateOf(false) }
  var showingTeamPhotos by remember { mutableStateOf(false) }
  var mediaFilter by remember { mutableStateOf(MediaTypeFilter.ALL) }
  var sortOrder by remember { mutableStateOf(PhotoSortOrder.RECENT) }
  var showAddMemberSheet by remember { mutableStateOf(false) }
  var showBannerCoverPicker by remember { mutableStateOf(false) }
  var coverPickerMemberId by remember { mutableStateOf<Long?>(null) }
  var showEditDialog by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showPickLibraryForTeam by remember { mutableStateOf(false) }
  var selectedPhotoIds by remember { mutableStateOf(emptySet<Long>()) }

  BackHandler {
    when {
      showingHidden -> {
        showingHidden = false
        selectedPhotoIds = emptySet()
      }
      showingTeamPhotos -> {
        showingTeamPhotos = false
        selectedPhotoIds = emptySet()
      }
      else -> onBack()
    }
  }

  val haptic = LocalHapticFeedback.current
  val accent = remember(group.accentHex) { parseAccentColor(group.accentHex) }
  val isLockedHidden = showingHidden && hasVaultPin && !isVaultUnlocked

  // Map photo ID -> friendly origin album label for the group's Hidden view
  val hiddenOriginByPhotoId = remember(group) {
    buildMap<Long, String> {
      group.teamHiddenPhotos.forEach { put(it.id, "Full Team") }
      group.subUnits.forEach { u -> u.hiddenPhotos.forEach { put(it.id, u.name) } }
      group.members.forEach { m -> m.hiddenPhotos.forEach { put(it.id, m.stageName) } }
    }
  }

  val filteredTeamPhotos = remember(group.teamVisiblePhotos, mediaFilter, sortOrder) {
    sortPhotosByOrder(filterByMediaType(group.teamVisiblePhotos, mediaFilter), sortOrder)
  }
  val filteredGroupHidden = remember(group.allHiddenPhotos, mediaFilter, sortOrder) {
    sortPhotosByOrder(filterByMediaType(group.allHiddenPhotos, mediaFilter), sortOrder)
  }

  val useThreeCols = showingHidden || showingTeamPhotos
  val photoZoomState = rememberPinchGridZoomState(initialColumns = 3, minColumns = 2, maxColumns = 5)
  val groupGridState = rememberLazyGridState()
  val activeGroupVideoPool = remember(showingHidden, showingTeamPhotos, filteredGroupHidden, filteredTeamPhotos) {
    when {
      showingHidden -> filteredGroupHidden
      showingTeamPhotos -> filteredTeamPhotos
      else -> emptyList()
    }
  }
  val activeGroupVideoIds by rememberActiveVideoPreviewIds(groupGridState, activeGroupVideoPool, maxConcurrent = 4)
  val displayedMembers = remember { mutableStateListOf<KpopMemberSummary>() }
  val canReorderMembers = !showingHidden && !showingTeamPhotos && displayedMembers.size > 1

  val memberDragState = remember(groupGridState, haptic) {
    GridDragReorderState(
      gridState = groupGridState,
      haptic = haptic,
      isDraggableKey = { key -> key is Long },
      onSwap = { fromKey, toKey ->
        displayedMembers.swapByKey(fromKey, toKey) { it.id }
      },
      onDragComplete = {
        onReorderMembers(displayedMembers.map { it.id })
      },
    )
  }

  LaunchedEffect(group.members, memberDragState.draggingKey) {
    if (memberDragState.draggingKey == null) {
      displayedMembers.clear()
      displayedMembers.addAll(group.members)
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    val photoSpacing = if (photoZoomState.columns >= 4) 4.dp else 6.dp
    LazyVerticalGrid(
      state = groupGridState,
      columns = GridCells.Fixed(if (useThreeCols) photoZoomState.columns else 2),
      contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 104.dp),
      horizontalArrangement = Arrangement.spacedBy(if (useThreeCols) photoSpacing else 12.dp),
      verticalArrangement = Arrangement.spacedBy(if (useThreeCols) photoSpacing else 12.dp),
      modifier = Modifier
        .fillMaxSize()
        .pinchGridZoom(photoZoomState, enabled = useThreeCols, haptic = haptic)
        .gridLongPressReorder(memberDragState, enabled = canReorderMembers),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }, key = "kpop_group_hero") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(176.dp)
              .clip(RoundedCornerShape(24.dp))
              .background(
                Brush.linearGradient(listOf(Color(0xFF565B64), Color(0xFF2D3138)))
              )
              .clickable {
                showingHidden = false
                showingTeamPhotos = !showingTeamPhotos
                selectedPhotoIds = emptySet()
              }
              .testTag("kpop_group_banner"),
          ) {
            if (group.coverPhoto != null) {
              PhotoThumbnail(photo = group.coverPhoto, contentDescription = group.name)
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.32f), Color.Black.copy(alpha = 0.72f)))
                  )
              )
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              IconButton(
                onClick = {
                  when {
                    showingHidden -> {
                      showingHidden = false
                      selectedPhotoIds = emptySet()
                    }
                    showingTeamPhotos -> {
                      showingTeamPhotos = false
                      selectedPhotoIds = emptySet()
                    }
                    else -> onBack()
                  }
                },
                modifier = Modifier.testTag("kpop_group_back"),
              ) {
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.4f)) {
                  Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White, modifier = Modifier.padding(8.dp))
                }
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                if ((showingHidden && !isLockedHidden) || showingTeamPhotos) {
                  MediaTypeFilterMenuButton(
                    selected = mediaFilter,
                    items = if (showingHidden) group.allHiddenPhotos else group.teamVisiblePhotos,
                    onSelect = { mediaFilter = it },
                    sortOrder = sortOrder,
                    onSelectSort = { sortOrder = it },
                    onDarkScrim = true,
                    testTag = if (showingHidden) "kpop_group_hidden_filter" else "kpop_group_team_filter",
                  )
                }
                Box {
                  IconButton(
                    onClick = { showMoreMenu = true },
                    modifier = Modifier.testTag("kpop_group_more_menu"),
                  ) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.4f)) {
                      Icon(Icons.Rounded.MoreVert, "More options", tint = Color.White, modifier = Modifier.padding(8.dp))
                    }
                  }
                DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                  DropdownMenuItem(
                    text = { Text("Add member") },
                    leadingIcon = { Icon(Icons.Rounded.PersonAdd, null) },
                    onClick = {
                      showMoreMenu = false
                      showAddMemberSheet = true
                    },
                  )
                  DropdownMenuItem(
                    text = {
                      Text(if (showingHidden) "Back to albums" else "Private")
                    },
                    leadingIcon = {
                      Icon(
                        if (showingHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        null,
                      )
                    },
                    onClick = {
                      showMoreMenu = false
                      showingHidden = !showingHidden
                      selectedPhotoIds = emptySet()
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Change banner photo") },
                    leadingIcon = { Icon(Icons.Rounded.Image, null) },
                    onClick = {
                      showMoreMenu = false
                      showBannerCoverPicker = true
                    },
                    modifier = Modifier.testTag("kpop_group_change_banner"),
                  )
                  if (showingHidden && group.teamAlbumId != null) {
                    DropdownMenuItem(
                      text = { Text("Add from device") },
                      leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, null) },
                      onClick = {
                        showMoreMenu = false
                        onImportToAlbum(group.teamAlbumId, true)
                      },
                    )
                  }
                  HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                  DropdownMenuItem(
                    text = { Text("Edit group") },
                    leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                    onClick = {
                      showMoreMenu = false
                      showEditDialog = true
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Remove group") },
                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                    onClick = {
                      showMoreMenu = false
                      showDeleteConfirm = true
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
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              if (showingHidden) {
                Text(
                  text = "Private section",
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.88f),
                )
              } else if (group.fandomName.isNotBlank() || group.group.agency.isNotBlank()) {
                Text(
                  text = listOf(group.fandomName, group.group.agency).filter { it.isNotBlank() }.joinToString(" · "),
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.88f),
                )
              }
              Text(group.name, style = MaterialTheme.typography.headlineLarge, color = Color.White)
              Text(
                text = when {
                  showingHidden -> "${group.hiddenCount} ${if (group.hiddenCount == 1) "item" else "items"}"
                  showingTeamPhotos -> "${group.teamVisiblePhotos.size} team ${if (group.teamVisiblePhotos.size == 1) "item" else "items"}"
                  else -> "${group.memberCount} ${if (group.memberCount == 1) "member" else "members"}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f),
              )
            }
          }

          if (showingHidden && !isLockedHidden) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                "Private across ${group.name}'s team & members",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )
              TextButton(
                onClick = { group.teamAlbumId?.let { onImportToAlbum(it, true) } },
                enabled = group.teamAlbumId != null,
                modifier = Modifier.testTag("kpop_group_import_hidden"),
              ) { Text("+ Device") }
            }
          }
        }
      }

      if (showingHidden) {
        if (isLockedHidden) {
          item(span = { GridItemSpan(maxLineSpan) }, key = "group_hidden_locked") {
            LockedVaultCard(onUnlock = onRequestUnlockVault)
          }
        } else if (filteredGroupHidden.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }, key = "no_group_hidden") {
            EmptySectionCard(
              title = if (mediaFilter == MediaTypeFilter.ALL) "No hidden photos" else "No matching ${mediaFilter.label.lowercase()}",
              message = if (mediaFilter == MediaTypeFilter.ALL) {
                "Hide photos from Full Team or any member to keep them here."
              } else {
                "Try turning off the filter to see all hidden items."
              },
              actionLabel = if (mediaFilter == MediaTypeFilter.ALL) "Add from device" else "Turn off filter",
              onAction = {
                if (mediaFilter == MediaTypeFilter.ALL) {
                  group.teamAlbumId?.let { onImportToAlbum(it, true) }
                } else {
                  mediaFilter = MediaTypeFilter.ALL
                }
              },
            )
          }
        } else {
          val ids = filteredGroupHidden.map { it.id }
          items(filteredGroupHidden, key = { it.id }) { photo ->
            val selected = photo.id in selectedPhotoIds
            PhotoTagTile(
              photo = photo,
              badge = hiddenOriginByPhotoId[photo.id],
              selected = selected,
              inSelectMode = selectedPhotoIds.isNotEmpty(),
              playVideoPreview = photo.id in activeGroupVideoIds,
              onClick = {
                if (selectedPhotoIds.isNotEmpty()) {
                  selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
                } else {
                  onOpenPhoto(ids, ids.indexOf(photo.id).coerceAtLeast(0), null, true)
                }
              },
              onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
              },
            )
          }
        }
      } else if (!showingTeamPhotos) {
        if (group.members.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }, key = "no_members") {
            Surface(
              shape = RoundedCornerShape(22.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            ) {
              Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text("No members yet", style = MaterialTheme.typography.titleMedium)
                Text(
                  "Open the ⋮ menu in the top right to add members.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(displayedMembers, key = { it.id }) { member ->
            val isDragged = memberDragState.draggingKey == member.id
            MemberGridCard(
              member = member,
              onClick = {
                if (memberDragState.draggingKey == null) {
                  onOpenMember(member.id)
                }
              },
              onToggleBias = { onToggleMemberBias(member.id) },
              onChangeCover = { coverPickerMemberId = member.id },
              modifier = Modifier
                .then(if (!isDragged) Modifier.animateItem() else Modifier)
                .dragReorderItem(member.id, memberDragState),
            )
          }
        }
      } else {
        val ids = filteredTeamPhotos.map { it.id }
        if (filteredTeamPhotos.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }, key = "no_team_photos") {
            EmptySectionCard(
              title = if (mediaFilter == MediaTypeFilter.ALL) "Full Team is empty" else "No matching ${mediaFilter.label.lowercase()}",
              message = if (mediaFilter == MediaTypeFilter.ALL) {
                "Move photos here from Organize or select on-device photos."
              } else {
                "Try turning off the filter to view all team items."
              },
              actionLabel = if (mediaFilter == MediaTypeFilter.ALL) "Add from device" else "Turn off filter",
              onAction = {
                if (mediaFilter == MediaTypeFilter.ALL) {
                  group.teamAlbumId?.let { onImportToAlbum(it, false) }
                } else {
                  mediaFilter = MediaTypeFilter.ALL
                }
              },
            )
          }
        } else {
          items(filteredTeamPhotos, key = { it.id }) { photo ->
            val selected = photo.id in selectedPhotoIds
            PhotoTagTile(
              photo = photo,
              badge = null,
              selected = selected,
              inSelectMode = selectedPhotoIds.isNotEmpty(),
              playVideoPreview = photo.id in activeGroupVideoIds,
              onClick = {
                if (selectedPhotoIds.isNotEmpty()) {
                  selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
                } else {
                  onOpenPhoto(ids, ids.indexOf(photo.id).coerceAtLeast(0), group.teamAlbumId, false)
                }
              },
              onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
              },
            )
          }
        }
      }
    }

    if (selectedPhotoIds.isNotEmpty() && (showingHidden || showingTeamPhotos)) {
      PhotoBatchBar(
        count = selectedPhotoIds.size,
        isHiddenTab = showingHidden,
        onToggleHidden = {
          onSetPhotosHidden(selectedPhotoIds.toList(), !showingHidden)
          selectedPhotoIds = emptySet()
        },
        onMove = {
          onMovePhotosSheet(selectedPhotoIds.toList())
          selectedPhotoIds = emptySet()
        },
        onClear = { selectedPhotoIds = emptySet() },
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(16.dp),
      )
    }
  }

  if (showAddMemberSheet) {
    AddKpopMemberSheet(
      groupName = group.name,
      onDismiss = { showAddMemberSheet = false },
      onAddSingle = onAddMember,
      onBatchAdd = onBatchAddMembers,
    )
  }

  if (showBannerCoverPicker) {
    PickCoverPhotoSheet(
      title = "${group.name} banner",
      preferredPhotos = group.teamVisiblePhotos.ifEmpty { group.allVisiblePhotos },
      allPhotos = allVisiblePhotos,
      onDismiss = { showBannerCoverPicker = false },
      onSelectPhoto = { photoId ->
        onSetGroupCover(photoId)
        showBannerCoverPicker = false
      },
      onPickFromDevice = {
        showBannerCoverPicker = false
        onPickDeviceGroupCover()
      },
      onClearCover = if (group.coverPhoto != null) {
        {
          onSetGroupCover(null)
          showBannerCoverPicker = false
        }
      } else null,
      clearLabel = "Use grey banner",
    )
  }

  coverPickerMemberId?.let { targetMemberId ->
    val targetMember = group.members.firstOrNull { it.id == targetMemberId }
    if (targetMember != null) {
      PickCoverPhotoSheet(
        title = "Cover photo for ${targetMember.stageName}",
        preferredPhotos = targetMember.visiblePhotos,
        allPhotos = allVisiblePhotos,
        onDismiss = { coverPickerMemberId = null },
        onSelectPhoto = { photoId ->
          onSetMemberCover(targetMember.id, photoId)
          coverPickerMemberId = null
        },
        onPickFromDevice = {
          coverPickerMemberId = null
          onPickDeviceCoverForMember(targetMember.id)
        },
      )
    }
  }

  if (showEditDialog) {
    var name by remember { mutableStateOf(group.name) }
    var fandom by remember { mutableStateOf(group.fandomName) }
    var agency by remember { mutableStateOf(group.group.agency) }
    AlertDialog(
      onDismissRequest = { showEditDialog = false },
      title = { Text("Edit Group") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Group name") }, singleLine = true, shape = RoundedCornerShape(14.dp))
          OutlinedTextField(value = fandom, onValueChange = { fandom = it }, label = { Text("Fandom") }, singleLine = true, shape = RoundedCornerShape(14.dp))
          OutlinedTextField(value = agency, onValueChange = { agency = it }, label = { Text("Agency") }, singleLine = true, shape = RoundedCornerShape(14.dp))
        }
      },
      confirmButton = {
        Button(
          onClick = { onUpdateGroup(name, fandom, agency, group.accentHex); showEditDialog = false },
          enabled = name.isNotBlank(),
        ) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } },
    )
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Remove ${group.name}?") },
      text = { Text("This group and its members will be removed. Your photos stay safely on device.") },
      confirmButton = {
        Button(onClick = { showDeleteConfirm = false; onDeleteGroup() }) { Text("Remove") }
      },
      dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
    )
  }

  if (showPickLibraryForTeam && group.teamAlbumId != null) {
    val teamIds = group.teamVisiblePhotos.map { it.id }.toSet()
    PickLibraryPhotosToMoveSheet(
      title = "Move photos to Full Team",
      candidates = allVisiblePhotos.filter { it.id !in teamIds },
      onDismiss = { showPickLibraryForTeam = false },
      onConfirm = { ids ->
        onMoveExistingToAlbum(ids, group.teamAlbumId, "${group.name} Full Team")
        showPickLibraryForTeam = false
      },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KpopMemberDetailScreen(
  member: KpopMemberSummary,
  allVisiblePhotos: List<PhotoEntity>,
  hasVaultPin: Boolean,
  isVaultUnlocked: Boolean,
  onRequestUnlockVault: () -> Unit,
  onBack: () -> Unit,
  onOpenPhoto: (photoIds: List<Long>, index: Int, albumId: Long?, isHidden: Boolean) -> Unit,
  onImportToAlbum: (markHidden: Boolean) -> Unit,
  onMoveExistingHere: (List<Long>) -> Unit,
  onMovePhotosSheet: (List<Long>) -> Unit,
  onToggleBias: () -> Unit,
  onSetCoverPhoto: (photoId: Long) -> Unit,
  onPickDeviceCover: () -> Unit,
  onUpdateMember: (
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
  onDeleteMember: () -> Unit,
  onSetPhotosHidden: (List<Long>, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showingHidden by remember { mutableStateOf(false) }
  var showMoreMenu by remember { mutableStateOf(false) }
  var mediaFilter by remember { mutableStateOf(MediaTypeFilter.ALL) }
  var sortOrder by remember { mutableStateOf(PhotoSortOrder.RECENT) }
  var selectedPhotoIds by remember { mutableStateOf(emptySet<Long>()) }
  var showEditDialog by remember { mutableStateOf(false) }
  var showCoverPicker by remember { mutableStateOf(false) }
  var showPickLibrarySheet by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  BackHandler {
    if (showingHidden) {
      showingHidden = false
      selectedPhotoIds = emptySet()
    } else {
      onBack()
    }
  }

  val haptic = LocalHapticFeedback.current
  val accent = remember(member.accentHex) { parseAccentColor(member.accentHex) }
  val isLockedHidden = showingHidden && hasVaultPin && !isVaultUnlocked
  val filteredVisible = remember(member.visiblePhotos, mediaFilter, sortOrder) {
    sortPhotosByOrder(filterByMediaType(member.visiblePhotos, mediaFilter), sortOrder)
  }
  val filteredHidden = remember(member.hiddenPhotos, mediaFilter, sortOrder) {
    sortPhotosByOrder(filterByMediaType(member.hiddenPhotos, mediaFilter), sortOrder)
  }

  val memberGridState = rememberLazyGridState()
  val memberZoomState = rememberPinchGridZoomState(initialColumns = 3, minColumns = 2, maxColumns = 5)
  val activeMemberVideoIds by rememberActiveVideoPreviewIds(
    gridState = memberGridState,
    items = if (showingHidden) filteredHidden else filteredVisible,
    maxConcurrent = 4,
  )

  Box(modifier = modifier.fillMaxSize()) {
    val memberSpacing = if (memberZoomState.columns >= 4) 4.dp else 6.dp
    LazyVerticalGrid(
      state = memberGridState,
      columns = GridCells.Fixed(memberZoomState.columns),
      contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 104.dp),
      horizontalArrangement = Arrangement.spacedBy(memberSpacing),
      verticalArrangement = Arrangement.spacedBy(memberSpacing),
      modifier = Modifier
        .fillMaxSize()
        .pinchGridZoom(memberZoomState, enabled = !isLockedHidden, haptic = haptic),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }, key = "member_header") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = {
                if (showingHidden) {
                  showingHidden = false
                  selectedPhotoIds = emptySet()
                } else {
                  onBack()
                }
              },
              modifier = Modifier.testTag("kpop_member_back"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (!isLockedHidden) {
                MediaTypeFilterMenuButton(
                  selected = mediaFilter,
                  items = if (showingHidden) member.hiddenPhotos else member.visiblePhotos,
                  onSelect = { mediaFilter = it },
                  sortOrder = sortOrder,
                  onSelectSort = { sortOrder = it },
                  onDarkScrim = false,
                  testTag = if (showingHidden) "kpop_member_hidden_filter" else "kpop_member_filter",
                )
              }
              Box {
                IconButton(
                  onClick = { showMoreMenu = true },
                  modifier = Modifier.testTag("kpop_member_more_menu"),
                ) {
                  Icon(Icons.Rounded.MoreVert, "More options")
                }
              DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                DropdownMenuItem(
                  text = {
                    Text(if (showingHidden) "Back to photos" else "Private")
                  },
                  leadingIcon = {
                    Icon(if (showingHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, null)
                  },
                  onClick = {
                    showMoreMenu = false
                    showingHidden = !showingHidden
                    selectedPhotoIds = emptySet()
                  },
                )
                if (showingHidden) {
                  DropdownMenuItem(
                    text = { Text("Add from device") },
                    leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, null) },
                    onClick = {
                      showMoreMenu = false
                      onImportToAlbum(true)
                    },
                  )
                }
                DropdownMenuItem(
                  text = { Text("Change cover photo") },
                  leadingIcon = { Icon(Icons.Rounded.Image, null) },
                  onClick = {
                    showMoreMenu = false
                    showCoverPicker = true
                  },
                )
                DropdownMenuItem(
                  text = { Text(if (member.isBias) "Remove bias star" else "Mark as bias") },
                  leadingIcon = {
                    Icon(
                      if (member.isBias) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                      null,
                      tint = if (member.isBias) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                  onClick = {
                    showMoreMenu = false
                    onToggleBias()
                  },
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                DropdownMenuItem(
                  text = { Text("Edit member") },
                  leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                  onClick = {
                    showMoreMenu = false
                    showEditDialog = true
                  },
                )
                DropdownMenuItem(
                  text = { Text("Remove member") },
                  leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                  onClick = {
                    showMoreMenu = false
                    showDeleteConfirm = true
                  },
                )
              }
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(72.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                  .clickable { showCoverPicker = true }
                  .testTag("member_header_cover"),
              ) {
                PhotoThumbnail(
                  photo = member.avatarPhoto ?: member.visiblePhotos.firstOrNull(),
                  contentDescription = "${member.stageName} cover photo",
                  modifier = Modifier.fillMaxSize(),
                )
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                  text = member.stageName,
                  style = MaterialTheme.typography.headlineSmall,
                )
                if (!showingHidden && member.member.fullName.isNotBlank()) {
                  Text(member.member.fullName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val metaParts = buildList {
                  add(member.groupName)
                  if (member.member.position.isNotBlank()) add(member.member.position)
                  add("${member.visibleCount} ${if (member.visibleCount == 1) "item" else "items"}")
                }
                Text(
                  text = if (showingHidden) {
                    "${member.hiddenCount} ${if (member.hiddenCount == 1) "item" else "items"}"
                  } else {
                    metaParts.joinToString(" · ")
                  },
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          if (showingHidden && !isLockedHidden) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                "Private photos for ${member.stageName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              TextButton(onClick = { onImportToAlbum(true) }) { Text("+ Device") }
            }
          }
        }
      }

      if (!showingHidden) {
        val ids = filteredVisible.map { it.id }
        if (filteredVisible.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }, key = "member_empty_photos") {
            EmptySectionCard(
              title = if (mediaFilter == MediaTypeFilter.ALL) "${member.stageName} has no photos yet" else "No matching ${mediaFilter.label.lowercase()}",
              message = if (mediaFilter == MediaTypeFilter.ALL) {
                "Move photos here from Organize or add directly from your device."
              } else {
                "Try turning off the filter to see everything for ${member.stageName}."
              },
              actionLabel = if (mediaFilter == MediaTypeFilter.ALL) "Add from device" else "Turn off filter",
              onAction = {
                if (mediaFilter == MediaTypeFilter.ALL) onImportToAlbum(false)
                else mediaFilter = MediaTypeFilter.ALL
              },
            )
          }
        } else {
          items(filteredVisible, key = { it.id }) { photo ->
            val selected = photo.id in selectedPhotoIds
            PhotoTagTile(
              photo = photo,
              badge = null,
              selected = selected,
              inSelectMode = selectedPhotoIds.isNotEmpty(),
              playVideoPreview = photo.id in activeMemberVideoIds,
              onClick = {
                if (selectedPhotoIds.isNotEmpty()) {
                  selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
                } else {
                  onOpenPhoto(ids, ids.indexOf(photo.id).coerceAtLeast(0), member.albumId, false)
                }
              },
              onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
              },
            )
          }
        }
      } else {
        if (isLockedHidden) {
          item(span = { GridItemSpan(maxLineSpan) }, key = "member_hidden_locked") {
            LockedVaultCard(onUnlock = onRequestUnlockVault)
          }
        } else if (filteredHidden.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }, key = "member_empty_hidden") {
            EmptySectionCard(
              title = if (mediaFilter == MediaTypeFilter.ALL) "No hidden photos" else "No matching ${mediaFilter.label.lowercase()}",
              message = if (mediaFilter == MediaTypeFilter.ALL) {
                "Hide photos from ${member.stageName} or add directly from your device."
              } else {
                "Try turning off the filter to see all hidden items."
              },
              actionLabel = if (mediaFilter == MediaTypeFilter.ALL) "Add from device" else "Turn off filter",
              onAction = {
                if (mediaFilter == MediaTypeFilter.ALL) onImportToAlbum(true)
                else mediaFilter = MediaTypeFilter.ALL
              },
            )
          }
        } else {
          val ids = filteredHidden.map { it.id }
          items(filteredHidden, key = { it.id }) { photo ->
            val selected = photo.id in selectedPhotoIds
            PhotoTagTile(
              photo = photo,
              badge = null,
              selected = selected,
              inSelectMode = selectedPhotoIds.isNotEmpty(),
              playVideoPreview = photo.id in activeMemberVideoIds,
              onClick = {
                if (selectedPhotoIds.isNotEmpty()) {
                  selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
                } else {
                  onOpenPhoto(ids, ids.indexOf(photo.id).coerceAtLeast(0), member.albumId, true)
                }
              },
              onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
              },
            )
          }
        }
      }
    }

    if (selectedPhotoIds.isNotEmpty()) {
      PhotoBatchBar(
        count = selectedPhotoIds.size,
        isHiddenTab = showingHidden,
        onToggleHidden = {
          onSetPhotosHidden(selectedPhotoIds.toList(), !showingHidden)
          selectedPhotoIds = emptySet()
        },
        onMove = {
          onMovePhotosSheet(selectedPhotoIds.toList())
          selectedPhotoIds = emptySet()
        },
        onClear = { selectedPhotoIds = emptySet() },
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(16.dp),
      )
    }
  }

  if (showEditDialog) {
    EditKpopMemberSheet(
      member = member,
      onDismiss = { showEditDialog = false },
      onSave = { stage, full, pos, accentHex, bias, birthday, mbti, nationality, notes ->
        onUpdateMember(stage, full, pos, accentHex, bias, birthday, mbti, nationality, notes)
      },
    )
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Remove ${member.stageName}?") },
      text = { Text("Photos in this album will stay safely on device.") },
      confirmButton = { Button(onClick = { showDeleteConfirm = false; onDeleteMember() }) { Text("Remove") } },
      dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
    )
  }

  if (showPickLibrarySheet) {
    val existing = member.visiblePhotos.map { it.id }.toSet()
    PickLibraryPhotosToMoveSheet(
      title = "Move photos to ${member.stageName}",
      candidates = allVisiblePhotos.filter { it.id !in existing },
      onDismiss = { showPickLibrarySheet = false },
      onConfirm = { ids -> onMoveExistingHere(ids); showPickLibrarySheet = false },
    )
  }

  if (showCoverPicker) {
    PickCoverPhotoSheet(
      title = "Cover photo for ${member.stageName}",
      preferredPhotos = member.visiblePhotos,
      allPhotos = allVisiblePhotos,
      onDismiss = { showCoverPicker = false },
      onSelectPhoto = { photoId ->
        onSetCoverPhoto(photoId)
        showCoverPicker = false
      },
      onPickFromDevice = {
        showCoverPicker = false
        onPickDeviceCover()
      },
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KpopSubUnitDetailScreen(
  subUnit: KpopSubUnitSummary,
  groupMembers: List<KpopMemberSummary>,
  allVisiblePhotos: List<PhotoEntity>,
  hasVaultPin: Boolean,
  isVaultUnlocked: Boolean,
  onRequestUnlockVault: () -> Unit,
  onBack: () -> Unit,
  onOpenPhoto: (photoIds: List<Long>, index: Int, albumId: Long?, isHidden: Boolean) -> Unit,
  onImportToAlbum: (markHidden: Boolean) -> Unit,
  onMoveExistingHere: (List<Long>) -> Unit,
  onMovePhotosSheet: (List<Long>) -> Unit,
  onUpdateSubUnit: (name: String, accentHex: String, memberIds: List<Long>) -> Unit,
  onDeleteSubUnit: () -> Unit,
  onSetPhotosHidden: (List<Long>, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showingHidden by remember { mutableStateOf(false) }
  var showMoreMenu by remember { mutableStateOf(false) }
  var mediaFilter by remember { mutableStateOf(MediaTypeFilter.ALL) }
  var sortOrder by remember { mutableStateOf(PhotoSortOrder.RECENT) }
  var selectedPhotoIds by remember { mutableStateOf(emptySet<Long>()) }
  var showPickLibrarySheet by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showEditDialog by remember { mutableStateOf(false) }

  BackHandler {
    if (showingHidden) {
      showingHidden = false
      selectedPhotoIds = emptySet()
    } else {
      onBack()
    }
  }

  val haptic = LocalHapticFeedback.current
  val accent = remember(subUnit.accentHex) { parseAccentColor(subUnit.accentHex) }
  val isLockedHidden = showingHidden && hasVaultPin && !isVaultUnlocked
  val filteredVisible = remember(subUnit.visiblePhotos, mediaFilter, sortOrder) {
    sortPhotosByOrder(filterByMediaType(subUnit.visiblePhotos, mediaFilter), sortOrder)
  }
  val filteredHidden = remember(subUnit.hiddenPhotos, mediaFilter, sortOrder) {
    sortPhotosByOrder(filterByMediaType(subUnit.hiddenPhotos, mediaFilter), sortOrder)
  }

  val subUnitGridState = rememberLazyGridState()
  val subUnitZoomState = rememberPinchGridZoomState(initialColumns = 3, minColumns = 2, maxColumns = 5)
  val activeSubUnitVideoIds by rememberActiveVideoPreviewIds(
    gridState = subUnitGridState,
    items = if (showingHidden) filteredHidden else filteredVisible,
    maxConcurrent = 4,
  )

  Box(modifier = modifier.fillMaxSize()) {
    val subUnitSpacing = if (subUnitZoomState.columns >= 4) 4.dp else 6.dp
    LazyVerticalGrid(
      state = subUnitGridState,
      columns = GridCells.Fixed(subUnitZoomState.columns),
      contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 104.dp),
      horizontalArrangement = Arrangement.spacedBy(subUnitSpacing),
      verticalArrangement = Arrangement.spacedBy(subUnitSpacing),
      modifier = Modifier
        .fillMaxSize()
        .pinchGridZoom(subUnitZoomState, enabled = !isLockedHidden, haptic = haptic),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }, key = "subunit_header") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = {
                if (showingHidden) {
                  showingHidden = false
                  selectedPhotoIds = emptySet()
                } else {
                  onBack()
                }
              },
              modifier = Modifier.testTag("subunit_detail_back"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (!isLockedHidden) {
                MediaTypeFilterMenuButton(
                  selected = mediaFilter,
                  items = if (showingHidden) subUnit.hiddenPhotos else subUnit.visiblePhotos,
                  onSelect = { mediaFilter = it },
                  sortOrder = sortOrder,
                  onSelectSort = { sortOrder = it },
                  onDarkScrim = false,
                  testTag = if (showingHidden) "subunit_hidden_filter" else "subunit_filter",
                )
              }
              Box {
                IconButton(
                  onClick = { showMoreMenu = true },
                  modifier = Modifier.testTag("subunit_more_menu"),
                ) {
                  Icon(Icons.Rounded.MoreVert, "More options")
                }
                DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                  DropdownMenuItem(
                    text = {
                      Text(if (showingHidden) "Back to photos" else "Private")
                    },
                  leadingIcon = {
                    Icon(if (showingHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, null)
                  },
                  onClick = {
                    showMoreMenu = false
                    showingHidden = !showingHidden
                    selectedPhotoIds = emptySet()
                  },
                )
                if (showingHidden) {
                  DropdownMenuItem(
                    text = { Text("Add from device") },
                    leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, null) },
                    onClick = {
                      showMoreMenu = false
                      onImportToAlbum(true)
                    },
                  )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                DropdownMenuItem(
                  text = { Text("Edit sub-unit") },
                  leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                  onClick = {
                    showMoreMenu = false
                    showEditDialog = true
                  },
                )
                DropdownMenuItem(
                  text = { Text("Remove sub-unit") },
                  leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                  onClick = {
                    showMoreMenu = false
                    showDeleteConfirm = true
                  },
                )
              }
            }
          }
          }

          Surface(
            shape = RoundedCornerShape(22.dp),
            color = accent.copy(alpha = 0.1f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = subUnit.groupName,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.SemiBold,
              )
              Text(subUnit.name, style = MaterialTheme.typography.headlineLarge)
              if (!showingHidden && subUnit.memberNames.isNotEmpty()) {
                Text(
                  subUnit.memberNames.joinToString(" · "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else if (showingHidden) {
                Text(
                  "${subUnit.hiddenCount} ${if (subUnit.hiddenCount == 1) "item" else "items"}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          if (showingHidden && !isLockedHidden) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Private photos for ${subUnit.name}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              TextButton(onClick = { onImportToAlbum(true) }) { Text("+ Device") }
            }
          }
        }
      }

      if (!showingHidden) {
        val ids = filteredVisible.map { it.id }
        if (filteredVisible.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }, key = "subunit_empty") {
            EmptySectionCard(
              title = if (mediaFilter == MediaTypeFilter.ALL) "${subUnit.name} has no photos yet" else "No matching ${mediaFilter.label.lowercase()}",
              message = if (mediaFilter == MediaTypeFilter.ALL) {
                "Move photos here from Organize or add directly from your device."
              } else {
                "Try turning off the filter to see all items."
              },
              actionLabel = if (mediaFilter == MediaTypeFilter.ALL) "Add from device" else "Turn off filter",
              onAction = {
                if (mediaFilter == MediaTypeFilter.ALL) onImportToAlbum(false)
                else mediaFilter = MediaTypeFilter.ALL
              },
            )
          }
        } else {
          items(filteredVisible, key = { it.id }) { photo ->
            val selected = photo.id in selectedPhotoIds
            PhotoTagTile(
              photo = photo,
              badge = null,
              selected = selected,
              inSelectMode = selectedPhotoIds.isNotEmpty(),
              playVideoPreview = photo.id in activeSubUnitVideoIds,
              onClick = {
                if (selectedPhotoIds.isNotEmpty()) {
                  selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
                } else {
                  onOpenPhoto(ids, ids.indexOf(photo.id).coerceAtLeast(0), subUnit.albumId, false)
                }
              },
              onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
              },
            )
          }
        }
      } else if (isLockedHidden) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "subunit_locked") {
          LockedVaultCard(onUnlock = onRequestUnlockVault)
        }
      } else if (filteredHidden.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "subunit_hidden_empty") {
          EmptySectionCard(
            title = if (mediaFilter == MediaTypeFilter.ALL) "No private photos" else "No matching ${mediaFilter.label.lowercase()}",
            message = if (mediaFilter == MediaTypeFilter.ALL) {
              "Move any photo inside ${subUnit.name} here to keep it private."
            } else {
              "Try turning off the filter to see all private items."
            },
            actionLabel = if (mediaFilter == MediaTypeFilter.ALL) "Add from device" else "Turn off filter",
            onAction = {
              if (mediaFilter == MediaTypeFilter.ALL) onImportToAlbum(true)
              else mediaFilter = MediaTypeFilter.ALL
            },
          )
        }
      } else {
        val ids = filteredHidden.map { it.id }
        items(filteredHidden, key = { it.id }) { photo ->
          val selected = photo.id in selectedPhotoIds
          PhotoTagTile(
            photo = photo,
            badge = null,
            selected = selected,
            inSelectMode = selectedPhotoIds.isNotEmpty(),
            playVideoPreview = photo.id in activeSubUnitVideoIds,
            onClick = {
              if (selectedPhotoIds.isNotEmpty()) {
                selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
              } else {
                onOpenPhoto(ids, ids.indexOf(photo.id).coerceAtLeast(0), subUnit.albumId, true)
              }
            },
            onLongClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
            },
          )
        }
      }
    }

    if (selectedPhotoIds.isNotEmpty()) {
      PhotoBatchBar(
        count = selectedPhotoIds.size,
        isHiddenTab = showingHidden,
        onToggleHidden = { onSetPhotosHidden(selectedPhotoIds.toList(), !showingHidden); selectedPhotoIds = emptySet() },
        onMove = { onMovePhotosSheet(selectedPhotoIds.toList()); selectedPhotoIds = emptySet() },
        onClear = { selectedPhotoIds = emptySet() },
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(16.dp),
      )
    }
  }

  if (showEditDialog) {
    var name by remember { mutableStateOf(subUnit.name) }
    var editAccent by remember { mutableStateOf(subUnit.accentHex) }
    var pickedIds by remember {
      mutableStateOf(
        subUnit.subUnit.memberIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }.toSet()
      )
    }
    AlertDialog(
      onDismissRequest = { showEditDialog = false },
      title = { Text("Edit Sub-Unit") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Sub-unit name") }, singleLine = true, shape = RoundedCornerShape(14.dp))
          AccentColorPickerRow(selectedHex = editAccent, onSelect = { editAccent = it })
          @OptIn(ExperimentalLayoutApi::class)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            groupMembers.forEach { m ->
              val picked = m.id in pickedIds
              FilterChip(
                selected = picked,
                onClick = { pickedIds = if (picked) pickedIds - m.id else pickedIds + m.id },
                label = { Text(m.stageName) },
              )
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = { onUpdateSubUnit(name, editAccent, pickedIds.toList()); showEditDialog = false }, enabled = name.isNotBlank()) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } },
    )
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Remove ${subUnit.name}?") },
      text = { Text("Photos in this sub-unit album stay safely in Pictures.") },
      confirmButton = { Button(onClick = { showDeleteConfirm = false; onDeleteSubUnit() }) { Text("Remove") } },
      dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
    )
  }

  if (showPickLibrarySheet) {
    val existing = subUnit.visiblePhotos.map { it.id }.toSet()
    PickLibraryPhotosToMoveSheet(
      title = "Move photos to ${subUnit.name}",
      candidates = allVisiblePhotos.filter { it.id !in existing },
      onDismiss = { showPickLibrarySheet = false },
      onConfirm = { ids -> onMoveExistingHere(ids); showPickLibrarySheet = false },
    )
  }
}

@Composable
private fun MemberGridCard(
  member: KpopMemberSummary,
  onClick: () -> Unit,
  onToggleBias: () -> Unit,
  onChangeCover: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var menuExpanded by remember { mutableStateOf(false) }
  val coverPhoto = remember(member.avatarPhoto, member.visiblePhotos) {
    member.avatarPhoto ?: member.visiblePhotos.firstOrNull()
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("kpop_member_card_${member.id}")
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
        contentDescription = "${member.stageName} cover photo",
        modifier = Modifier.fillMaxSize(),
      )

      Box(modifier = Modifier.align(Alignment.TopEnd)) {
        IconButton(
          onClick = { menuExpanded = true },
          modifier = Modifier.testTag("member_menu_${member.id}"),
        ) {
          Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.36f),
            modifier = Modifier.size(28.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Member options",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
          DropdownMenuItem(
            text = { Text("Change cover photo") },
            leadingIcon = { Icon(Icons.Rounded.Image, null) },
            onClick = {
              menuExpanded = false
              onChangeCover()
            },
          )
          DropdownMenuItem(
            text = { Text(if (member.isBias) "Remove bias star" else "Mark as bias") },
            leadingIcon = {
              Icon(
                if (member.isBias) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                null,
                tint = if (member.isBias) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            onClick = {
              menuExpanded = false
              onToggleBias()
            },
          )
        }
      }
    }

    Spacer(Modifier.height(8.dp))
    Text(
      text = member.stageName,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onBackground,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 2.dp),
    )
    Text(
      text = member.visibleCount.toString(),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 2.dp),
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PickCoverPhotoSheet(
  title: String,
  preferredPhotos: List<PhotoEntity>,
  allPhotos: List<PhotoEntity>,
  onDismiss: () -> Unit,
  onSelectPhoto: (Long) -> Unit,
  onPickFromDevice: () -> Unit,
  onClearCover: (() -> Unit)? = null,
  clearLabel: String = "Use grey banner",
) {
  val candidates = remember(preferredPhotos, allPhotos) {
    val preferredIds = preferredPhotos.map { it.id }.toSet()
    preferredPhotos + allPhotos.filter { it.id !in preferredIds }
  }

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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        TextButton(onClick = onPickFromDevice) {
          Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Device")
        }
      }

      if (onClearCover != null) {
        OutlinedButton(
          onClick = onClearCover,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("cover_picker_clear_button"),
        ) {
          Box(
            modifier = Modifier
              .size(18.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(Brush.linearGradient(listOf(Color(0xFF565B64), Color(0xFF2D3138)))),
          )
          Spacer(Modifier.width(8.dp))
          Text(clearLabel)
        }
      }

      if (candidates.isEmpty()) {
        Text(
          "No photos available yet. Pick a photo from your device to set as cover.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 12.dp),
        )
        Button(onClick = onPickFromDevice, modifier = Modifier.fillMaxWidth()) {
          Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Pick from device")
        }
      } else {
        LazyVerticalGrid(
          columns = GridCells.Fixed(3),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
        ) {
          items(candidates, key = { it.id }) { photo ->
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSelectPhoto(photo.id) }
                .testTag("cover_candidate_${photo.id}"),
            ) {
              PhotoThumbnail(photo = photo, contentDescription = photo.title)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SubUnitGridCard(
  subUnit: KpopSubUnitSummary,
  onClick: () -> Unit,
) {
  val accent = remember(subUnit.accentHex) { parseAccentColor(subUnit.accentHex) }
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("subunit_card_${subUnit.id}")
      .clickable(onClick = onClick),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(112.dp)
          .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
          .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.6f)))),
      ) {
        if (subUnit.visiblePhotos.isNotEmpty()) {
          MosaicGridPreview(photos = subUnit.visiblePhotos.take(4), modifier = Modifier.fillMaxSize())
        } else {
          Icon(
            Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier
              .size(34.dp)
              .align(Alignment.Center),
          )
        }
      }
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(subUnit.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subUnit.memberNames.isNotEmpty()) {
          Text(
            subUnit.memberNames.joinToString(", "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          "${subUnit.visibleCount} photos",
          style = MaterialTheme.typography.labelSmall,
          color = accent,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PhotoTagTile(
  photo: PhotoEntity,
  badge: String?,
  selected: Boolean,
  inSelectMode: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  playVideoPreview: Boolean = false,
) {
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
      .combinedClickable(onClick = onClick, onLongClick = onLongClick),
  ) {
    if (photo.isVideoMedia() && playVideoPreview) {
      MutedVideoPreview(
        photo = photo,
        playPreview = true,
        contentDescription = photo.title,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      PhotoThumbnail(photo = photo, contentDescription = photo.title)
    }
    if (inSelectMode) {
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
        color = Color.Black.copy(alpha = 0.6f),
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(5.dp),
      ) {
        Text(badge, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
      }
    }
    if (!inSelectMode && photo.isVideoMedia()) {
      Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.55f),
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(5.dp),
      ) {
        Icon(
          Icons.Rounded.PlayArrow,
          contentDescription = "Video",
          tint = Color.White,
          modifier = Modifier.padding(3.dp).size(12.dp),
        )
      }
    }
    if (!inSelectMode && photo.isFavorite) {
      Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.45f),
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(5.dp),
      ) {
        Icon(Icons.Rounded.Favorite, "Favorite", tint = Color(0xFFFF8F75), modifier = Modifier.padding(4.dp).size(11.dp))
      }
    }
  }
}

internal fun filterByMediaType(items: List<PhotoEntity>, filter: MediaTypeFilter): List<PhotoEntity> = when (filter) {
  MediaTypeFilter.ALL -> items
  MediaTypeFilter.PHOTOS -> items.filterNot { it.isVideoMedia() }
  MediaTypeFilter.VIDEOS -> items.filter { it.isVideoMedia() }
}

@Composable
private fun MediaTypeFilterRow(
  selected: MediaTypeFilter,
  items: List<PhotoEntity>,
  onSelect: (MediaTypeFilter) -> Unit,
) {
  val photoCount = remember(items) { items.count { !it.isVideoMedia() } }
  val videoCount = remember(items) { items.count { it.isVideoMedia() } }
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    FilterChip(
      selected = selected == MediaTypeFilter.ALL,
      onClick = { onSelect(MediaTypeFilter.ALL) },
      label = { Text("All (${items.size})", maxLines = 1) },
      modifier = Modifier.testTag("media_filter_all"),
    )
    FilterChip(
      selected = selected == MediaTypeFilter.PHOTOS,
      onClick = {
        onSelect(if (selected == MediaTypeFilter.PHOTOS) MediaTypeFilter.ALL else MediaTypeFilter.PHOTOS)
      },
      label = { Text("Photos ($photoCount)", maxLines = 1) },
      modifier = Modifier.testTag("media_filter_photos"),
    )
    FilterChip(
      selected = selected == MediaTypeFilter.VIDEOS,
      onClick = {
        onSelect(if (selected == MediaTypeFilter.VIDEOS) MediaTypeFilter.ALL else MediaTypeFilter.VIDEOS)
      },
      label = { Text("Videos ($videoCount)", maxLines = 1) },
      modifier = Modifier.testTag("media_filter_videos"),
    )
  }
}

@Composable
fun LockedVaultCard(onUnlock: () -> Unit) {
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
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
      Text("Hidden Section Locked", style = MaterialTheme.typography.titleMedium)
      Text("Enter your 4-digit Vault PIN to view hidden photos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Button(onClick = onUnlock, modifier = Modifier.testTag("unlock_vault_card_button")) { Text("Unlock with PIN") }
    }
  }
}

@Composable
internal fun EmptySectionCard(
  title: String,
  message: String,
  actionLabel: String,
  onAction: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 16.dp),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(title, style = MaterialTheme.typography.titleMedium)
      Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      TextButton(onClick = onAction) { Text(actionLabel) }
    }
  }
}

@Composable
internal fun PhotoBatchBar(
  count: Int,
  isHiddenTab: Boolean,
  onToggleHidden: () -> Unit,
  onMove: () -> Unit,
  onClear: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    shadowElevation = 6.dp,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("$count", style = MaterialTheme.typography.titleSmall)
      Button(onClick = onToggleHidden) {
        Icon(if (isHiddenTab) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(if (isHiddenTab) "Unhide" else "Hide")
      }
      OutlinedButton(onClick = onMove) { Text("Move") }
      TextButton(onClick = onClear) { Text("Done") }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickLibraryPhotosToMoveSheet(
  title: String,
  candidates: List<PhotoEntity>,
  onDismiss: () -> Unit,
  onConfirm: (List<Long>) -> Unit,
) {
  var picked by remember { mutableStateOf(emptySet<Long>()) }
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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(title, style = MaterialTheme.typography.headlineSmall)
      Text(
        "Selected photos will be moved out of their previous album into this one.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (candidates.isEmpty()) {
        Text("No other visible photos available to move.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      } else {
        LazyVerticalGrid(
          columns = GridCells.Fixed(4),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(220.dp),
        ) {
          items(candidates, key = { it.id }) { photo ->
            val selected = photo.id in picked
            Box(
              modifier = Modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .border(
                  width = if (selected) 3.dp else 0.dp,
                  color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                  shape = RoundedCornerShape(10.dp),
                )
                .clickable { picked = if (selected) picked - photo.id else picked + photo.id }
            ) {
              PhotoThumbnail(photo = photo, contentDescription = photo.title)
              if (selected) {
                SelectionCircleBadge(order = 0, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp))
              }
            }
          }
        }
        Button(
          onClick = { onConfirm(picked.toList()) },
          enabled = picked.isNotEmpty(),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Move ${picked.size} ${if (picked.size == 1) "photo" else "photos"} here")
        }
      }
    }
  }
}
