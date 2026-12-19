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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.AlbumSortOrder
import com.example.data.GalleryLibraryState
import com.example.data.KpopGroupSummary
import com.example.data.KpopMemberSummary
import com.example.ui.FolioUiState
import com.example.ui.components.GridDragReorderState
import com.example.ui.components.KpopGroupAlbumCard
import com.example.ui.components.PhotoThumbnail
import com.example.ui.components.dragReorderItem
import com.example.ui.components.gridLongPressReorder
import com.example.ui.components.swapByKey

@Composable
fun GroupsScreen(
  library: GalleryLibraryState,
  uiState: FolioUiState,
  columns: Int,
  onSelectSort: (AlbumSortOrder) -> Unit,
  onToggleSearch: (Boolean) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onOpenKpopGroup: (Long) -> Unit,
  onOpenMember: (Long) -> Unit,
  onOpenHiddenVault: () -> Unit,
  onCreateKpopGroup: () -> Unit,
  onLoadLocalPhotos: () -> Unit,
  onLoadFolderFromFiles: () -> Unit,
  onReorderGroups: (List<Long>) -> Unit,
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

  val filteredGroups = remember(library.kpopGroups, uiState.albumSortOrder, query) {
    val searched = if (query.isEmpty()) library.kpopGroups
    else library.kpopGroups.filter { g ->
      g.name.lowercase().contains(query) ||
        g.fandomName.lowercase().contains(query) ||
        g.group.agency.lowercase().contains(query)
    }
    when (uiState.albumSortOrder) {
      AlbumSortOrder.MANUAL -> searched
      AlbumSortOrder.NAME_ASC -> searched.sortedBy { it.name.lowercase() }
      AlbumSortOrder.MOST_ITEMS -> searched.sortedByDescending { it.visibleCount }
      AlbumSortOrder.NEWEST -> searched.sortedByDescending { it.group.createdAt }
    }
  }

  val matchingMembers = remember(library.kpopGroups, query) {
    if (query.isEmpty()) emptyList()
    else library.kpopGroups
      .flatMap { it.members }
      .filter { m ->
        m.stageName.lowercase().contains(query) ||
          m.member.fullName.lowercase().contains(query) ||
          m.groupName.lowercase().contains(query)
      }
      .sortedBy { it.stageName.lowercase() }
  }

  val haptic = LocalHapticFeedback.current
  val displayedGroups = remember { mutableStateListOf<KpopGroupSummary>() }
  val canReorderGroups = query.isEmpty() && filteredGroups.size > 1

  val groupDragState = remember(gridState, haptic) {
    GridDragReorderState(
      gridState = gridState,
      haptic = haptic,
      isDraggableKey = { key -> key is Long },
      onSwap = { fromKey, toKey ->
        displayedGroups.swapByKey(fromKey, toKey) { it.id }
      },
      onDragComplete = {
        onReorderGroups(displayedGroups.map { it.id })
      },
    )
  }

  LaunchedEffect(filteredGroups, groupDragState.draggingKey) {
    if (groupDragState.draggingKey == null) {
      displayedGroups.clear()
      displayedGroups.addAll(filteredGroups)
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
          .testTag("groups_revealed_header"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Groups",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
          )

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onCreateKpopGroup,
              modifier = Modifier.testTag("groups_new_button"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "New K-pop group")
            }

            IconButton(
              onClick = { onToggleSearch(!uiState.isSearchActive) },
              modifier = Modifier.testTag("groups_search_button"),
            ) {
              Icon(
                if (uiState.isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription = if (uiState.isSearchActive) "Close search" else "Search groups",
              )
            }

            Box {
              IconButton(
                onClick = { showMoreMenu = true },
                modifier = Modifier.testTag("groups_more_menu_button"),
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
            placeholder = { Text("Search groups or members") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(end = 8.dp)
              .testTag("groups_search_input"),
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
        .gridLongPressReorder(groupDragState, enabled = canReorderGroups),
    ) {
      if (displayedGroups.isEmpty() && matchingMembers.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "groups_empty") {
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
                Icons.Rounded.Groups,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(38.dp),
              )
              Text(
                text = if (query.isNotEmpty()) "No matching results" else "No groups yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = if (query.isNotEmpty()) {
                  "Try a different group or member name."
                } else {
                  "Pull down for options or create a K-pop group to organize media on your device."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (query.isEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = onCreateKpopGroup,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("groups_empty_create_button"),
                  ) {
                    Text("New group")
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
        if (displayedGroups.isNotEmpty()) {
          if (matchingMembers.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "search_groups_header") {
              Text(
                text = "Groups",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          items(displayedGroups, key = { it.id }) { group ->
            val isDragged = groupDragState.draggingKey == group.id
            KpopGroupAlbumCard(
              group = group,
              onClick = {
                if (groupDragState.draggingKey == null) {
                  onOpenKpopGroup(group.id)
                }
              },
              modifier = Modifier
                .then(if (!isDragged) Modifier.animateItem() else Modifier)
                .dragReorderItem(group.id, groupDragState),
            )
          }
        }

        if (matchingMembers.isNotEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }, key = "search_members_header") {
            Text(
              text = "Members",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = if (displayedGroups.isNotEmpty()) 4.dp else 0.dp),
            )
          }
          items(matchingMembers, key = { "search_member_${it.id}" }) { member ->
            SearchMemberCard(
              member = member,
              onClick = { onOpenMember(member.id) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SearchMemberCard(
  member: KpopMemberSummary,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag("search_member_card_${member.id}"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .clip(RoundedCornerShape(18.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
      val cover = member.avatarPhoto ?: member.visiblePhotos.firstOrNull()
      if (cover != null) {
        PhotoThumbnail(
          photo = cover,
          contentDescription = member.stageName,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(
            text = member.stageName.firstOrNull()?.uppercaseChar()?.toString() ?: "M",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
      Text(
        text = member.stageName,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${member.groupName} · ${member.visibleCount} ${if (member.visibleCount == 1) "item" else "items"}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
