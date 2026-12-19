package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AlbumFilter
import com.example.data.AlbumGroupSummary
import com.example.data.AlbumSortOrder
import com.example.data.AlbumSummary
import com.example.data.GalleryLibraryState
import com.example.data.KpopGroupSummary
import com.example.data.MergeSuggestion
import com.example.data.SelectionTarget
import com.example.ui.FolioUiState
import com.example.ui.components.AlbumTileCard
import com.example.ui.components.GroupMosaicCard
import com.example.ui.components.KpopGroupAlbumCard

private sealed interface AlbumGridEntry {
  val key: String
  data class KpopGroupEntry(val kpopGroup: KpopGroupSummary) : AlbumGridEntry {
    override val key: String = "kpop_${kpopGroup.id}"
  }
  data class GroupEntry(val group: AlbumGroupSummary) : AlbumGridEntry {
    override val key: String = "group_${group.id}"
  }
  data class AlbumEntry(val album: AlbumSummary) : AlbumGridEntry {
    override val key: String = "album_${album.id}"
  }
}

@Composable
fun AlbumsScreen(
  library: GalleryLibraryState,
  uiState: FolioUiState,
  columns: Int,
  @Suppress("UNUSED_PARAMETER") onSelectFilter: (AlbumFilter) -> Unit,
  onSelectSort: (AlbumSortOrder) -> Unit,
  onToggleSearch: (Boolean) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onOpenGroup: (Long) -> Unit,
  onOpenAlbum: (Long) -> Unit,
  onOpenKpopGroup: (Long) -> Unit,
  onOpenHiddenVault: () -> Unit,
  onCreateAlbum: () -> Unit,
  onCreateKpopGroup: () -> Unit,
  onToggleMergeMode: () -> Unit,
  onToggleTarget: (SelectionTarget) -> Unit,
  onOpenMoveSheet: (Long) -> Unit,
  onTogglePin: (Long) -> Unit,
  onDeleteAlbum: (Long) -> Unit,
  onUngroup: (Long) -> Unit,
  onFlattenGroup: (AlbumGroupSummary) -> Unit,
  @Suppress("UNUSED_PARAMETER") onApplySuggestion: (MergeSuggestion) -> Unit,
  onOpenHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showAddMenu by remember { mutableStateOf(false) }
  var showMoreMenu by remember { mutableStateOf(false) }

  val query = uiState.searchQuery.trim().lowercase()

  val filteredKpopGroups = remember(library.kpopGroups, uiState.isMergeMode, query) {
    if (uiState.isMergeMode) emptyList()
    else if (query.isEmpty()) library.kpopGroups
    else library.kpopGroups.filter { g ->
      g.name.lowercase().contains(query) ||
        g.fandomName.lowercase().contains(query) ||
        g.members.any { it.stageName.lowercase().contains(query) } ||
        g.subUnits.any { it.name.lowercase().contains(query) }
    }
  }

  val filteredGroups = remember(library.groups, query) {
    if (query.isEmpty()) library.groups
    else library.groups.filter { g ->
      g.name.lowercase().contains(query) || g.albums.any { it.name.lowercase().contains(query) }
    }
  }

  val filteredAlbums = remember(library.standaloneAlbums, uiState.albumSortOrder, query) {
    val searched = if (query.isEmpty()) library.standaloneAlbums
    else library.standaloneAlbums.filter {
      it.name.lowercase().contains(query) || it.album.categoryTag.lowercase().contains(query)
    }
    when (uiState.albumSortOrder) {
      AlbumSortOrder.MANUAL -> searched
      AlbumSortOrder.NAME_ASC -> searched.sortedBy { it.name.lowercase() }
      AlbumSortOrder.MOST_ITEMS -> searched.sortedByDescending { it.photoCount }
      AlbumSortOrder.NEWEST -> searched.sortedByDescending { it.album.createdAt }
    }
  }

  val entries = remember(filteredKpopGroups, filteredGroups, filteredAlbums) {
    buildList {
      filteredKpopGroups.forEach { add(AlbumGridEntry.KpopGroupEntry(it)) }
      filteredGroups.forEach { add(AlbumGridEntry.GroupEntry(it)) }
      filteredAlbums.forEach { add(AlbumGridEntry.AlbumEntry(it)) }
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    LazyVerticalGrid(
      columns = GridCells.Fixed(columns),
      contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = 12.dp,
        bottom = if (uiState.isMergeMode) 128.dp else 104.dp,
      ),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }, key = "header") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (uiState.isMergeMode) "Select albums" else "Albums",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
              )
              if (uiState.isMergeMode) {
                Spacer(Modifier.height(2.dp))
                Text(
                  text = "Tap items to group or merge",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              if (uiState.isMergeMode) {
                TextButton(
                  onClick = onToggleMergeMode,
                  modifier = Modifier.testTag("albums_merge_done_button"),
                ) { Text("Done") }
              } else {
                // Create menu (+)
                Box {
                  IconButton(
                    onClick = { showAddMenu = true },
                    modifier = Modifier.testTag("albums_new_button"),
                  ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create album or group")
                  }
                  DropdownMenu(
                    expanded = showAddMenu,
                    onDismissRequest = { showAddMenu = false },
                  ) {
                    DropdownMenuItem(
                      text = { Text("New album") },
                      leadingIcon = { Icon(Icons.Rounded.FolderCopy, null) },
                      onClick = {
                        showAddMenu = false
                        onCreateAlbum()
                      },
                    )
                    DropdownMenuItem(
                      text = { Text("New K-pop group") },
                      leadingIcon = { Icon(Icons.Rounded.Groups, null) },
                      onClick = {
                        showAddMenu = false
                        onCreateKpopGroup()
                      },
                    )
                  }
                }

                // Search
                IconButton(
                  onClick = { onToggleSearch(!uiState.isSearchActive) },
                  modifier = Modifier.testTag("albums_search_button"),
                ) {
                  Icon(
                    if (uiState.isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (uiState.isSearchActive) "Close search" else "Search albums",
                  )
                }

                // Overflow 3-dot menu (Hidden, Merge, Sort, History)
                Box {
                  IconButton(
                    onClick = { showMoreMenu = true },
                    modifier = Modifier.testTag("albums_more_menu_button"),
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
                      text = { Text("Merge albums") },
                      leadingIcon = { Icon(Icons.Rounded.Merge, null) },
                      onClick = {
                        showMoreMenu = false
                        onToggleMergeMode()
                      },
                    )
                    DropdownMenuItem(
                      text = { Text("Merge history") },
                      leadingIcon = { Icon(Icons.Rounded.History, null) },
                      onClick = {
                        showMoreMenu = false
                        onOpenHistory()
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
          }

          AnimatedVisibility(visible = uiState.isSearchActive) {
            OutlinedTextField(
              value = uiState.searchQuery,
              onValueChange = onSearchQueryChange,
              placeholder = { Text("Search albums") },
              leadingIcon = { Icon(Icons.Rounded.Search, null) },
              singleLine = true,
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("albums_search_input"),
            )
          }
        }
      }

      if (entries.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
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
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = if (query.isNotEmpty()) "No matching albums" else "No albums yet",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = if (query.isNotEmpty()) {
                  "Try a different search term."
                } else {
                  "Tap + to create an album."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (query.isEmpty()) {
                TextButton(onClick = onCreateAlbum) {
                  Text("Create album")
                }
              }
            }
          }
        }
      } else {
        items(entries, key = { it.key }) { entry ->
          when (entry) {
            is AlbumGridEntry.KpopGroupEntry -> KpopGroupAlbumCard(
              group = entry.kpopGroup,
              onClick = { onOpenKpopGroup(entry.kpopGroup.id) },
            )
            is AlbumGridEntry.GroupEntry -> {
              val target = SelectionTarget.GroupTarget(entry.group.id)
              val selIndex = uiState.selectedTargets.indexOfFirst { it.selectionKey == target.selectionKey }
              GroupMosaicCard(
                group = entry.group,
                isMergeMode = uiState.isMergeMode,
                selectionOrder = if (selIndex >= 0) selIndex + 1 else null,
                onClick = {
                  if (uiState.isMergeMode) onToggleTarget(target) else onOpenGroup(entry.group.id)
                },
                onLongClick = { onToggleTarget(target) },
                onUngroup = { onUngroup(entry.group.id) },
                onFlatten = { onFlattenGroup(entry.group) },
              )
            }
            is AlbumGridEntry.AlbumEntry -> {
              val target = SelectionTarget.AlbumTarget(entry.album.id)
              val selIndex = uiState.selectedTargets.indexOfFirst { it.selectionKey == target.selectionKey }
              AlbumTileCard(
                album = entry.album,
                isMergeMode = uiState.isMergeMode,
                selectionOrder = if (selIndex >= 0) selIndex + 1 else null,
                onClick = {
                  if (uiState.isMergeMode) onToggleTarget(target) else onOpenAlbum(entry.album.id)
                },
                onLongClick = { onToggleTarget(target) },
                onMoveToGroup = { onOpenMoveSheet(entry.album.id) },
                onTogglePin = { onTogglePin(entry.album.id) },
                onDelete = { onDeleteAlbum(entry.album.id) },
              )
            }
          }
        }
      }
    }
  }
}
