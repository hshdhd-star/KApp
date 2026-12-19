package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.AlbumSortOrder
import com.example.data.GalleryLibraryState
import com.example.data.KpopGroupSummary
import com.example.data.MediaTypeFilter
import com.example.data.PhotoEntity
import com.example.data.PhotoSortOrder
import com.example.data.formatBirthdayDisplay
import com.example.data.normalizeBirthdayValue
import com.example.data.parseBirthday
import com.example.data.sortPhotosByOrder
import com.example.ui.FolioUiState
import com.example.ui.components.BirthdayPickerFields
import com.example.ui.components.GridDragReorderState
import com.example.ui.components.KpopGroupAlbumCard
import com.example.ui.components.MediaTypeFilterMenuButton
import com.example.ui.components.dragReorderItem
import com.example.ui.components.gridLongPressReorder
import com.example.ui.components.pinchGridZoom
import com.example.ui.components.rememberActiveVideoPreviewIds
import com.example.ui.components.rememberPinchGridZoomState
import com.example.ui.components.swapByKey

@Composable
fun SoloistsScreen(
  library: GalleryLibraryState,
  uiState: FolioUiState,
  columns: Int,
  onSelectSort: (AlbumSortOrder) -> Unit,
  onToggleSearch: (Boolean) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onOpenSoloist: (Long) -> Unit,
  onOpenHiddenVault: () -> Unit,
  onCreateSoloist: () -> Unit,
  onLoadLocalPhotos: () -> Unit,
  onLoadFolderFromFiles: () -> Unit,
  onReorderSoloists: (List<Long>) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showMoreMenu by remember { mutableStateOf(false) }
  var headerRevealed by remember { mutableStateOf(false) }
  var pullDownAccumulated by remember { mutableFloatStateOf(0f) }
  var pullUpAccumulated by remember { mutableFloatStateOf(0f) }
  val gridState = rememberLazyGridState()
  val density = LocalDensity.current
  val revealThresholdPx = remember(density) { with(density) { 42.dp.toPx() } }
  val hideThresholdPx = remember(density) { with(density) { 28.dp.toPx() } }

  val showHeader = headerRevealed || uiState.isSearchActive

  LaunchedEffect(gridState.firstVisibleItemIndex) {
    if (gridState.firstVisibleItemIndex > 0 && !uiState.isSearchActive) {
      headerRevealed = false
    }
  }

  val nestedScrollConnection = remember(revealThresholdPx, hideThresholdPx, uiState.isSearchActive) {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y < 0f) {
          pullDownAccumulated = 0f
          if (headerRevealed && !uiState.isSearchActive) {
            pullUpAccumulated += -available.y
            if (pullUpAccumulated >= hideThresholdPx) {
              headerRevealed = false
              pullUpAccumulated = 0f
            }
          }
        } else if (available.y > 0f) {
          pullUpAccumulated = 0f
        }
        return Offset.Zero
      }

      override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f) {
          val atTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
          if (atTop && !headerRevealed) {
            pullDownAccumulated += available.y
            if (pullDownAccumulated >= revealThresholdPx) {
              headerRevealed = true
              pullDownAccumulated = 0f
            }
          }
        }
        return Offset.Zero
      }
    }
  }

  val query = uiState.searchQuery.trim().lowercase()

  val filteredSoloists = remember(library.soloists, uiState.albumSortOrder, query) {
    val searched = if (query.isEmpty()) library.soloists
    else library.soloists.filter { s ->
      s.name.lowercase().contains(query) ||
        s.fullName.lowercase().contains(query) ||
        s.fandomName.lowercase().contains(query) ||
        s.group.agency.lowercase().contains(query)
    }
    when (uiState.albumSortOrder) {
      AlbumSortOrder.MANUAL -> searched
      AlbumSortOrder.NAME_ASC -> searched.sortedBy { it.name.lowercase() }
      AlbumSortOrder.MOST_ITEMS -> searched.sortedByDescending { it.visibleCount }
      AlbumSortOrder.NEWEST -> searched.sortedByDescending { it.group.createdAt }
    }
  }

  val haptic = LocalHapticFeedback.current
  val displayedSoloists = remember { mutableStateListOf<KpopGroupSummary>() }
  val canReorderSoloists = query.isEmpty() && filteredSoloists.size > 1

  val soloistDragState = remember(gridState, haptic) {
    GridDragReorderState(
      gridState = gridState,
      haptic = haptic,
      isDraggableKey = { key -> key is Long },
      onSwap = { fromKey, toKey ->
        displayedSoloists.swapByKey(fromKey, toKey) { it.id }
      },
      onDragComplete = {
        onReorderSoloists(displayedSoloists.map { it.id })
      },
    )
  }

  LaunchedEffect(filteredSoloists, soloistDragState.draggingKey) {
    if (soloistDragState.draggingKey == null) {
      displayedSoloists.clear()
      displayedSoloists.addAll(filteredSoloists)
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .nestedScroll(nestedScrollConnection),
  ) {
    // Hidden by default; pulling down at the top reveals the title and options bar.
    AnimatedVisibility(
      visible = showHeader,
      enter = expandVertically(
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        expandFrom = Alignment.Top,
      ) + fadeIn(),
      exit = shrinkVertically(
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        shrinkTowards = Alignment.Top,
      ) + fadeOut(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp)
          .testTag("soloists_revealed_header"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Soloists",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
          )

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onCreateSoloist,
              modifier = Modifier.testTag("soloists_new_button"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "New soloist")
            }

            IconButton(
              onClick = { onToggleSearch(!uiState.isSearchActive) },
              modifier = Modifier.testTag("soloists_search_button"),
            ) {
              Icon(
                if (uiState.isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription = if (uiState.isSearchActive) "Close search" else "Search soloists",
              )
            }

            Box {
              IconButton(
                onClick = { showMoreMenu = true },
                modifier = Modifier.testTag("soloists_more_menu_button"),
              ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
              }
              DropdownMenu(
                expanded = showMoreMenu,
                onDismissRequest = { showMoreMenu = false },
              ) {
                DropdownMenuItem(
                  text = { Text("Private") },
                  leadingIcon = {
                    Icon(
                      if (uiState.hasVaultPin && !uiState.isVaultUnlocked) Icons.Rounded.Lock else Icons.Rounded.VisibilityOff,
                      null,
                    )
                  },
                  onClick = {
                    showMoreMenu = false
                    onOpenHiddenVault()
                  },
                )
                DropdownMenuItem(
                  text = { Text("Select device photos") },
                  leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null) },
                  onClick = {
                    showMoreMenu = false
                    onLoadLocalPhotos()
                  },
                )
                DropdownMenuItem(
                  text = { Text("Load folder from Files") },
                  leadingIcon = { Icon(Icons.Rounded.FolderOpen, null) },
                  onClick = {
                    showMoreMenu = false
                    onLoadFolderFromFiles()
                  },
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                AlbumSortOrder.entries.forEach { order ->
                  DropdownMenuItem(
                    text = {
                      Text(
                        order.label,
                        fontWeight = if (uiState.albumSortOrder == order) FontWeight.SemiBold else FontWeight.Normal,
                      )
                    },
                    trailingIcon = {
                      if (uiState.albumSortOrder == order) {
                        Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                      }
                    },
                    onClick = {
                      showMoreMenu = false
                      onSelectSort(order)
                    },
                  )
                }
              }
            }
          }
        }

        AnimatedVisibility(visible = uiState.isSearchActive) {
          OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search soloists") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(end = 8.dp)
              .testTag("soloists_search_input"),
          )
        }
      }
    }

    // Minimal subtle grab handle when the header is tucked away
    if (!showHeader) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 8.dp, bottom = 2.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .width(34.dp)
            .height(3.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)),
        )
      }
    }

    LazyVerticalGrid(
      state = gridState,
      columns = GridCells.Fixed(columns),
      contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = if (showHeader) 8.dp else 10.dp,
        bottom = 104.dp,
      ),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .gridLongPressReorder(soloistDragState, enabled = canReorderSoloists),
    ) {
      if (displayedSoloists.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "soloists_empty") {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 24.dp),
          ) {
            Column(
              modifier = Modifier.padding(32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                Icons.Rounded.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(38.dp),
              )
              Text(
                text = if (query.isNotEmpty()) "No matching soloists" else "No soloists yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = if (query.isNotEmpty()) {
                  "Try a different soloist name."
                } else {
                  "Pull down for options or add a soloist album for photos, videos, and profile details."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (query.isEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = onCreateSoloist,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("soloists_empty_create_button"),
                  ) {
                    Text("New soloist")
                  }
                  if (library.allPhotos.isEmpty()) {
                    OutlinedButton(
                      onClick = onLoadLocalPhotos,
                      shape = RoundedCornerShape(14.dp),
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                      Text("Device photos")
                    }
                  }
                }
              }
            }
          }
        }
      } else {
        items(displayedSoloists, key = { it.id }) { soloist ->
          val isDragged = soloistDragState.draggingKey == soloist.id
          KpopGroupAlbumCard(
            group = soloist,
            onClick = {
              if (soloistDragState.draggingKey == null) {
                onOpenSoloist(soloist.id)
              }
            },
            modifier = Modifier
              .then(if (!isDragged) Modifier.animateItem() else Modifier)
              .dragReorderItem(soloist.id, soloistDragState),
          )
        }
      }
    }
  }
}

@Composable
fun SoloistDetailScreen(
  soloist: KpopGroupSummary,
  allVisiblePhotos: List<PhotoEntity>,
  hasVaultPin: Boolean,
  isVaultUnlocked: Boolean,
  onRequestUnlockVault: () -> Unit,
  onBack: () -> Unit,
  onOpenPhoto: (photoIds: List<Long>, index: Int, albumId: Long?, isHidden: Boolean) -> Unit,
  onImportToAlbum: (albumId: Long, markHidden: Boolean) -> Unit,
  onLoadFolderToAlbum: (albumId: Long, markHidden: Boolean) -> Unit,
  onMovePhotosSheet: (photoIds: List<Long>) -> Unit,
  onSetBannerCover: (photoId: Long?) -> Unit,
  onPickDeviceBannerCover: () -> Unit,
  onUpdateSoloist: (
    stageName: String,
    fullName: String,
    fandomName: String,
    agency: String,
    birthday: String,
    mbti: String,
    nationality: String,
    notes: String,
  ) -> Unit,
  onDeleteSoloist: () -> Unit,
  onSetPhotosHidden: (List<Long>, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showingHidden by remember { mutableStateOf(false) }
  var showMoreMenu by remember { mutableStateOf(false) }
  var mediaFilter by remember { mutableStateOf(MediaTypeFilter.ALL) }
  var sortOrder by remember { mutableStateOf(PhotoSortOrder.RECENT) }
  var showBannerCoverPicker by remember { mutableStateOf(false) }
  var showEditSheet by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var selectedPhotoIds by remember { mutableStateOf(emptySet<Long>()) }

  BackHandler {
    if (showingHidden) {
      showingHidden = false
      selectedPhotoIds = emptySet()
    } else {
      onBack()
    }
  }

  val haptic = LocalHapticFeedback.current
  val gridState = rememberLazyGridState()
  val isLockedHidden = showingHidden && hasVaultPin && !isVaultUnlocked

  val filteredVisible = remember(soloist.teamVisiblePhotos, mediaFilter, sortOrder) {
    sortPhotosByOrder(filterByMediaType(soloist.teamVisiblePhotos, mediaFilter), sortOrder)
  }
  val filteredHidden = remember(soloist.teamHiddenPhotos, mediaFilter, sortOrder) {
    sortPhotosByOrder(filterByMediaType(soloist.teamHiddenPhotos, mediaFilter), sortOrder)
  }
  val activeItems = if (showingHidden) filteredHidden else filteredVisible
  val activeVideoIds by rememberActiveVideoPreviewIds(gridState, activeItems, maxConcurrent = 4)
  val soloistZoomState = rememberPinchGridZoomState(initialColumns = 3, minColumns = 2, maxColumns = 5)
  val soloistSpacing = if (soloistZoomState.columns >= 4) 4.dp else 6.dp

  Box(modifier = modifier.fillMaxSize()) {
    LazyVerticalGrid(
      state = gridState,
      columns = GridCells.Fixed(soloistZoomState.columns),
      contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 104.dp),
      horizontalArrangement = Arrangement.spacedBy(soloistSpacing),
      verticalArrangement = Arrangement.spacedBy(soloistSpacing),
      modifier = Modifier
        .fillMaxSize()
        .pinchGridZoom(soloistZoomState, enabled = !isLockedHidden, haptic = haptic),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }, key = "soloist_hero") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(184.dp)
              .clip(RoundedCornerShape(24.dp))
              .background(Brush.linearGradient(listOf(Color(0xFF565B64), Color(0xFF2D3138))))
              .testTag("soloist_banner"),
          ) {
            if (soloist.coverPhoto != null) {
              com.example.ui.components.PhotoThumbnail(
                photo = soloist.coverPhoto,
                contentDescription = soloist.name,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.32f), Color.Black.copy(alpha = 0.72f)))
                  ),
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
                  if (showingHidden) {
                    showingHidden = false
                    selectedPhotoIds = emptySet()
                  } else {
                    onBack()
                  }
                },
                modifier = Modifier.testTag("soloist_back"),
              ) {
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.4f)) {
                  Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White, modifier = Modifier.padding(8.dp))
                }
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isLockedHidden) {
                  MediaTypeFilterMenuButton(
                    selected = mediaFilter,
                    items = if (showingHidden) soloist.teamHiddenPhotos else soloist.teamVisiblePhotos,
                    onSelect = { mediaFilter = it },
                    sortOrder = sortOrder,
                    onSelectSort = { sortOrder = it },
                    onDarkScrim = true,
                    testTag = if (showingHidden) "soloist_hidden_filter" else "soloist_filter",
                  )
                }
                Box {
                  IconButton(
                    onClick = { showMoreMenu = true },
                    modifier = Modifier.testTag("soloist_more_menu"),
                  ) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.4f)) {
                      Icon(Icons.Rounded.MoreVert, "More options", tint = Color.White, modifier = Modifier.padding(8.dp))
                    }
                  }
                  DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                    DropdownMenuItem(
                      text = { Text(if (showingHidden) "Back to photos" else "Private") },
                      leadingIcon = {
                        Icon(if (showingHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, null)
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
                    )
                    soloist.teamAlbumId?.let { aId ->
                      DropdownMenuItem(
                        text = { Text("Add from device") },
                        leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, null) },
                        onClick = {
                          showMoreMenu = false
                          onImportToAlbum(aId, showingHidden)
                        },
                      )
                      DropdownMenuItem(
                        text = { Text("Load folder from Files") },
                        leadingIcon = { Icon(Icons.Rounded.FolderOpen, null) },
                        onClick = {
                          showMoreMenu = false
                          onLoadFolderToAlbum(aId, showingHidden)
                        },
                      )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    DropdownMenuItem(
                      text = { Text("Edit soloist") },
                      leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                      onClick = {
                        showMoreMenu = false
                        showEditSheet = true
                      },
                    )
                    DropdownMenuItem(
                      text = { Text("Remove soloist") },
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
              } else {
                val meta = listOf(
                  soloist.fullName,
                  soloist.fandomName,
                  soloist.group.agency,
                ).filter { it.isNotBlank() }.joinToString(" · ")
                if (meta.isNotBlank()) {
                  Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.88f),
                  )
                }
              }
              Text(soloist.name, style = MaterialTheme.typography.headlineLarge, color = Color.White)
              val subParts = buildList {
                if (showingHidden) {
                  add("${soloist.teamHiddenPhotos.size} ${if (soloist.teamHiddenPhotos.size == 1) "item" else "items"}")
                } else {
                  add("${soloist.teamVisiblePhotos.size} ${if (soloist.teamVisiblePhotos.size == 1) "item" else "items"}")
                  formatBirthdayDisplay(soloist.birthday).takeIf { it.isNotBlank() }?.let { add(it) }
                  if (soloist.mbti.isNotBlank()) add(soloist.mbti)
                  if (soloist.nationality.isNotBlank()) add(soloist.nationality)
                }
              }
              Text(
                text = subParts.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f),
              )
            }
          }

          if (!showingHidden && soloist.notes.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = soloist.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
                "Private media for ${soloist.name}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              soloist.teamAlbumId?.let { aId ->
                TextButton(onClick = { onImportToAlbum(aId, true) }) { Text("+ Device") }
              }
            }
          }
        }
      }

      if (showingHidden && isLockedHidden) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "soloist_hidden_locked") {
          LockedVaultCard(onUnlock = onRequestUnlockVault)
        }
      } else if (activeItems.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "soloist_empty_media") {
          EmptySectionCard(
            title = when {
              mediaFilter != MediaTypeFilter.ALL -> "No matching ${mediaFilter.label.lowercase()}"
              showingHidden -> "No private items"
              else -> "${soloist.name} is empty"
            },
            message = when {
              mediaFilter != MediaTypeFilter.ALL -> "Try turning off the filter to see all items."
              showingHidden -> "Hide photos or videos from ${soloist.name} to keep them private."
              else -> "Move items here from Organize, pick device photos, or load a Files folder."
            },
            actionLabel = if (mediaFilter == MediaTypeFilter.ALL) "Add from device" else "Turn off filter",
            onAction = {
              if (mediaFilter == MediaTypeFilter.ALL) {
                soloist.teamAlbumId?.let { onImportToAlbum(it, showingHidden) }
              } else {
                mediaFilter = MediaTypeFilter.ALL
              }
            },
          )
        }
      } else {
        val ids = activeItems.map { it.id }
        items(activeItems, key = { it.id }) { photo ->
          val selected = photo.id in selectedPhotoIds
          PhotoTagTile(
            photo = photo,
            badge = null,
            selected = selected,
            inSelectMode = selectedPhotoIds.isNotEmpty(),
            playVideoPreview = photo.id in activeVideoIds,
            onClick = {
              if (selectedPhotoIds.isNotEmpty()) {
                selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
              } else {
                onOpenPhoto(ids, ids.indexOf(photo.id).coerceAtLeast(0), soloist.teamAlbumId, showingHidden)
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

  if (showBannerCoverPicker) {
    PickCoverPhotoSheet(
      title = "${soloist.name} banner",
      preferredPhotos = soloist.teamVisiblePhotos,
      allPhotos = allVisiblePhotos,
      onDismiss = { showBannerCoverPicker = false },
      onSelectPhoto = { photoId ->
        onSetBannerCover(photoId)
        showBannerCoverPicker = false
      },
      onPickFromDevice = {
        showBannerCoverPicker = false
        onPickDeviceBannerCover()
      },
      onClearCover = if (soloist.coverPhoto != null) {
        {
          onSetBannerCover(null)
          showBannerCoverPicker = false
        }
      } else null,
      clearLabel = "Use grey banner",
    )
  }

  if (showEditSheet) {
    SoloistProfileSheet(
      title = "Edit soloist",
      confirmLabel = "Save",
      initialStageName = soloist.name,
      initialFullName = soloist.fullName,
      initialFandomName = soloist.fandomName,
      initialAgency = soloist.group.agency,
      initialBirthday = soloist.birthday,
      initialMbti = soloist.mbti,
      initialNationality = soloist.nationality,
      initialNotes = soloist.notes,
      onDismiss = { showEditSheet = false },
      onConfirm = { stage, full, fandom, agency, birthday, mbti, nationality, notes ->
        onUpdateSoloist(stage, full, fandom, agency, birthday, mbti, nationality, notes)
        showEditSheet = false
      },
    )
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Remove ${soloist.name}?") },
      text = { Text("This soloist album will be removed. Your photos and videos stay safely on device.") },
      confirmButton = {
        Button(onClick = { showDeleteConfirm = false; onDeleteSoloist() }) { Text("Remove") }
      },
      dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
    )
  }
}

@Composable
fun CreateSoloistSheet(
  onDismiss: () -> Unit,
  onCreate: (
    stageName: String,
    fullName: String,
    fandomName: String,
    agency: String,
    birthday: String,
    mbti: String,
    nationality: String,
    notes: String,
  ) -> Unit,
) {
  SoloistProfileSheet(
    title = "New soloist",
    confirmLabel = "Create soloist",
    initialStageName = "",
    initialFullName = "",
    initialFandomName = "",
    initialAgency = "",
    initialBirthday = "",
    initialMbti = "",
    initialNationality = "",
    initialNotes = "",
    onDismiss = onDismiss,
    onConfirm = onCreate,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SoloistProfileSheet(
  title: String,
  confirmLabel: String,
  initialStageName: String,
  initialFullName: String,
  initialFandomName: String,
  initialAgency: String,
  initialBirthday: String,
  initialMbti: String,
  initialNationality: String,
  initialNotes: String,
  onDismiss: () -> Unit,
  onConfirm: (
    stageName: String,
    fullName: String,
    fandomName: String,
    agency: String,
    birthday: String,
    mbti: String,
    nationality: String,
    notes: String,
  ) -> Unit,
) {
  val parsed = remember(initialBirthday) { parseBirthday(initialBirthday) }
  var stageName by remember { mutableStateOf(initialStageName) }
  var fullName by remember { mutableStateOf(initialFullName) }
  var fandomName by remember { mutableStateOf(initialFandomName) }
  var agency by remember { mutableStateOf(initialAgency) }
  var bMonth by remember { mutableStateOf(parsed?.month) }
  var bDayText by remember { mutableStateOf(parsed?.day?.toString().orEmpty()) }
  var bYearText by remember { mutableStateOf(parsed?.year?.toString().orEmpty()) }
  var mbti by remember { mutableStateOf(initialMbti) }
  var nationality by remember { mutableStateOf(initialNationality) }
  var notes by remember { mutableStateOf(initialNotes) }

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
      Text(title, style = MaterialTheme.typography.headlineSmall)
      OutlinedTextField(
        value = stageName,
        onValueChange = { stageName = it },
        label = { Text("Stage name") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("soloist_stage_name_input"),
      )
      OutlinedTextField(
        value = fullName,
        onValueChange = { fullName = it },
        label = { Text("Full name") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
          value = fandomName,
          onValueChange = { fandomName = it },
          label = { Text("Fandom") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = agency,
          onValueChange = { agency = it },
          label = { Text("Agency") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f),
        )
      }
      BirthdayPickerFields(
        selectedMonth = bMonth,
        dayText = bDayText,
        yearText = bYearText,
        onMonthChange = { bMonth = it },
        onDayChange = { bDayText = it },
        onYearChange = { bYearText = it },
        onClear = {
          bMonth = null
          bDayText = ""
          bYearText = ""
        },
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
          value = mbti,
          onValueChange = { mbti = it.uppercase().take(4) },
          label = { Text("MBTI") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = nationality,
          onValueChange = { nationality = it },
          label = { Text("Nationality") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f),
        )
      }
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Notes") },
        minLines = 2,
        maxLines = 4,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      )
      Button(
        onClick = {
          val normalizedBirthday = normalizeBirthdayValue(bMonth, bDayText.toIntOrNull(), bYearText)
          onConfirm(stageName, fullName, fandomName, agency, normalizedBirthday, mbti, nationality, notes)
        },
        enabled = stageName.isNotBlank(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("soloist_save_button"),
      ) {
        Text(confirmLabel)
      }
    }
  }
}
