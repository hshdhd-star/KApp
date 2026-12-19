package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GalleryLibraryState
import com.example.data.PhotoEntity
import com.example.data.PhotoSortOrder
import com.example.data.isVideoMedia
import com.example.data.sortPhotosByOrder
import com.example.ui.components.MutedVideoPreview
import com.example.ui.components.PhotoThumbnail
import com.example.ui.components.SelectionCircleBadge
import com.example.ui.components.pinchGridZoom
import com.example.ui.components.rememberActiveVideoPreviewIds
import com.example.ui.components.rememberPinchGridZoomState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class OrganizeTargetFilter(val label: String) {
  ALL("All"),
  GROUPS("Groups"),
  SOLOISTS("Soloists"),
  MEMBERS("Members"),
}

private enum class OrganizeViewScope(val label: String) {
  ALL("All"),
  FOLDERS("Batch"),
}

private sealed interface ActiveBatch {
  val key: String
  val title: String

  data class Custom(val albumId: Long, override val title: String) : ActiveBatch {
    override val key: String = "custom:$albumId"
  }

  data class DateGroup(val dateKey: String, override val title: String) : ActiveBatch {
    override val key: String = "date:$dateKey"
  }
}

private data class BatchFolderCardData(
  val batch: ActiveBatch,
  val photos: List<PhotoEntity>,
  val isCustom: Boolean,
)

private data class OrganizeDestination(
  val albumId: Long,
  val label: String,
  val sublabel: String?,
  val coverPhoto: PhotoEntity?,
  val groupId: Long? = null,
  val isGroupLevel: Boolean = false,
  val isSoloist: Boolean = false,
  val isMember: Boolean = false,
)

private const val ORGANIZE_PREFS = "folio_organize_prefs"
private const val KEY_DEST_ORDER = "dest_order_csv"
private const val KEY_PHOTO_ORDER = "photo_order"

private fun parseSavedPhotoSort(saved: String?): PhotoSortOrder = when (saved) {
  "RECENT", "NEWEST" -> PhotoSortOrder.RECENT
  "DATE", "OLDEST" -> PhotoSortOrder.DATE
  "ALPHABETICAL", "TITLE" -> PhotoSortOrder.ALPHABETICAL
  else -> PhotoSortOrder.RECENT
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OrganizeScreen(
  library: GalleryLibraryState,
  onImportFromDevice: (targetAlbumId: Long?) -> Unit,
  onLoadFolderFromFiles: (targetAlbumId: Long?) -> Unit,
  onOpenPhoto: (photoIds: List<Long>, index: Int) -> Unit,
  onQuickMovePhotos: (photoIds: List<Long>, targetAlbumId: Long, albumLabel: String) -> Unit,
  onOpenMoveSheet: (photoIds: List<Long>) -> Unit,
  @Suppress("UNUSED_PARAMETER") onCreateNewAlbumWithPhotos: (photoIds: List<Long>) -> Unit,
  onCreateBatchFolder: (name: String, photoIds: List<Long>, onCreated: (Long) -> Unit) -> Unit,
  onRenameBatchFolder: (albumId: Long, newName: String) -> Unit,
  onDeleteBatchFolder: (albumId: Long) -> Unit,
  onToggleFavorite: (Long) -> Unit,
  onHidePhotos: (List<Long>) -> Unit,
  onDeletePhotos: (List<Long>) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val prefs = remember(context) { context.getSharedPreferences(ORGANIZE_PREFS, Context.MODE_PRIVATE) }
  val haptic = LocalHapticFeedback.current

  var viewScope by remember { mutableStateOf(OrganizeViewScope.ALL) }
  var activeBatch by remember { mutableStateOf<ActiveBatch?>(null) }
  var isGridMode by remember { mutableStateOf(false) }
  var includeAllPhotos by remember { mutableStateOf(false) }
  var targetFilter by remember { mutableStateOf(OrganizeTargetFilter.ALL) }
  var selectedMemberGroupId by remember { mutableStateOf<Long?>(null) }
  var deckIndex by remember { mutableIntStateOf(0) }
  var selectedPhotoIds by remember { mutableStateOf(emptySet<Long>()) }
  var showMoreMenu by remember { mutableStateOf(false) }
  var showReorderSheet by remember { mutableStateOf(false) }
  var showCreateBatchDialog by remember { mutableStateOf(false) }
  var renameBatchTarget by remember { mutableStateOf<ActiveBatch.Custom?>(null) }
  var deleteBatchTarget by remember { mutableStateOf<ActiveBatch.Custom?>(null) }

  var photoOrder by remember {
    mutableStateOf(parseSavedPhotoSort(prefs.getString(KEY_PHOTO_ORDER, null)))
  }

  var customDestOrder by remember {
    val raw = prefs.getString(KEY_DEST_ORDER, "").orEmpty()
    mutableStateOf(raw.split(",").mapNotNull { it.trim().toLongOrNull() })
  }

  BackHandler(enabled = activeBatch != null) {
    activeBatch = null
    selectedPhotoIds = emptySet()
    deckIndex = 0
  }

  fun savePhotoOrder(next: PhotoSortOrder) {
    photoOrder = next
    prefs.edit().putString(KEY_PHOTO_ORDER, next.name).apply()
    deckIndex = 0
  }

  fun saveDestOrder(ids: List<Long>) {
    customDestOrder = ids
    prefs.edit().putString(KEY_DEST_ORDER, ids.joinToString(",")).apply()
  }

  val customBatchAlbums = remember(library.standaloneAlbums) {
    library.standaloneAlbums.filter { it.album.categoryTag.equals("Batch", ignoreCase = true) }
  }

  val dateKeyFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
  val dateLabelFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

  val unsortedPhotoIdSet = remember(library.unsortedPhotos) {
    library.unsortedPhotos.map { it.id }.toSet()
  }

  val customBatchFolders = remember(customBatchAlbums, unsortedPhotoIdSet, photoOrder) {
    customBatchAlbums.map { summary ->
      val remaining = summary.photos.filter { it.id in unsortedPhotoIdSet }
      BatchFolderCardData(
        batch = ActiveBatch.Custom(summary.id, summary.name),
        photos = sortPhotosByOrder(remaining, photoOrder),
        isCustom = true,
      )
    }
  }

  val customAssignedIds = remember(customBatchFolders) {
    customBatchFolders.flatMap { folder -> folder.photos.map { it.id } }.toSet()
  }

  val dateBatchFolders = remember(library.unsortedPhotos, customAssignedIds, photoOrder) {
    val remaining = library.unsortedPhotos.filter { it.id !in customAssignedIds }
    remaining
      .groupBy { photo -> dateKeyFormatter.format(Date(photo.dateTaken)) }
      .entries
      .sortedByDescending { it.key }
      .map { (dateKey, photos) ->
        val newestDate = photos.maxOfOrNull { it.dateTaken } ?: 0L
        BatchFolderCardData(
          batch = ActiveBatch.DateGroup(
            dateKey = dateKey,
            title = dateLabelFormatter.format(Date(newestDate)),
          ),
          photos = sortPhotosByOrder(photos, photoOrder),
          isCustom = false,
        )
      }
  }

  val allBatchFolders = remember(customBatchFolders, dateBatchFolders) {
    customBatchFolders + dateBatchFolders
  }

  val showingFolderOverview = viewScope == OrganizeViewScope.FOLDERS && activeBatch == null

  val sourcePhotos = remember(
    library.unsortedPhotos,
    library.allPhotos,
    includeAllPhotos,
    photoOrder,
    activeBatch,
    allBatchFolders,
  ) {
    val current = activeBatch
    if (current != null) {
      val matchingFolder = allBatchFolders.firstOrNull { it.batch.key == current.key }
      matchingFolder?.photos.orEmpty()
    } else {
      val base = if (includeAllPhotos) library.allPhotos else library.unsortedPhotos
      sortPhotosByOrder(base, photoOrder)
    }
  }

  val rawDestinations = remember(library.kpopGroups, library.soloists) {
    buildList {
      library.kpopGroups.forEach { group ->
        group.teamAlbumId?.let { aId ->
          add(
            OrganizeDestination(
              albumId = aId,
              label = group.name,
              sublabel = "Team",
              coverPhoto = group.teamVisiblePhotos.firstOrNull() ?: group.coverPhoto,
              groupId = group.id,
              isGroupLevel = true,
            )
          )
        }
        group.members.forEach { member ->
          member.albumId?.let { aId ->
            add(
              OrganizeDestination(
                albumId = aId,
                label = member.stageName,
                sublabel = group.name,
                coverPhoto = member.avatarPhoto ?: member.visiblePhotos.firstOrNull(),
                groupId = group.id,
                isMember = true,
              )
            )
          }
        }
      }
      library.soloists.forEach { soloist ->
        soloist.teamAlbumId?.let { aId ->
          add(
            OrganizeDestination(
              albumId = aId,
              label = soloist.name,
              sublabel = "Soloist",
              coverPhoto = soloist.coverPhoto ?: soloist.teamVisiblePhotos.firstOrNull(),
              groupId = soloist.id,
              isSoloist = true,
            )
          )
        }
      }
    }
  }

  val orderedAllDestinations = remember(rawDestinations, customDestOrder) {
    if (customDestOrder.isEmpty()) rawDestinations
    else {
      val indexById = customDestOrder.withIndex().associate { it.value to it.index }
      rawDestinations.sortedBy { indexById[it.albumId] ?: Int.MAX_VALUE }
    }
  }

  val visibleDestinations = remember(orderedAllDestinations, targetFilter, selectedMemberGroupId) {
    when (targetFilter) {
      OrganizeTargetFilter.ALL -> orderedAllDestinations
      OrganizeTargetFilter.GROUPS -> orderedAllDestinations.filter { it.isGroupLevel }
      OrganizeTargetFilter.SOLOISTS -> orderedAllDestinations.filter { it.isSoloist }
      OrganizeTargetFilter.MEMBERS -> orderedAllDestinations.filter { dest ->
        dest.isMember && (selectedMemberGroupId == null || dest.groupId == selectedMemberGroupId)
      }
    }
  }

  val safeIndex = if (sourcePhotos.isEmpty()) 0 else deckIndex.coerceIn(0, sourcePhotos.lastIndex)
  val currentPhoto = sourcePhotos.getOrNull(safeIndex)
  val flatIds = remember(sourcePhotos) { sourcePhotos.map { it.id } }
  val activeCustomBatch = activeBatch as? ActiveBatch.Custom

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(top = 12.dp),
    ) {
      // Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (activeBatch != null) {
          IconButton(
            onClick = {
              activeBatch = null
              selectedPhotoIds = emptySet()
              deckIndex = 0
            },
            modifier = Modifier.testTag("organize_batch_back"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to folders")
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = when {
              selectedPhotoIds.isNotEmpty() -> "${selectedPhotoIds.size} selected"
              activeBatch != null -> activeBatch?.title.orEmpty()
              else -> "Organize"
            },
            style = if (activeBatch != null) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = when {
              showingFolderOverview -> "${allBatchFolders.size} ${if (allBatchFolders.size == 1) "folder" else "folders"} · ${library.unsortedPhotos.size} unsorted"
              activeBatch != null -> "${sourcePhotos.size} in batch · ${photoOrder.label}"
              includeAllPhotos -> "${sourcePhotos.size} items · ${photoOrder.label}"
              else -> "${library.unsortedPhotos.size} unsorted · ${photoOrder.label}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (selectedPhotoIds.isNotEmpty()) {
            TextButton(
              onClick = {
                selectedPhotoIds = if (selectedPhotoIds.size == sourcePhotos.size) emptySet()
                else sourcePhotos.map { it.id }.toSet()
              },
            ) {
              Text(if (selectedPhotoIds.size == sourcePhotos.size) "None" else "All")
            }
            IconButton(onClick = { selectedPhotoIds = emptySet() }) {
              Icon(Icons.Rounded.Close, contentDescription = "Clear selection")
            }
          } else {
            if (showingFolderOverview) {
              TextButton(
                onClick = { showCreateBatchDialog = true },
                modifier = Modifier.testTag("organize_new_batch_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Batch")
              }
            }
            Box {
              IconButton(
                onClick = { showMoreMenu = true },
                modifier = Modifier.testTag("organize_more_menu"),
              ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Organize options")
              }
              DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                if (activeCustomBatch != null) {
                  DropdownMenuItem(
                    text = { Text("Add device photos to batch") },
                    leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null) },
                    onClick = {
                      showMoreMenu = false
                      onImportFromDevice(activeCustomBatch.albumId)
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Load folder to batch") },
                    leadingIcon = { Icon(Icons.Rounded.FolderOpen, null) },
                    onClick = {
                      showMoreMenu = false
                      onLoadFolderFromFiles(activeCustomBatch.albumId)
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Rename batch") },
                    leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                    onClick = {
                      showMoreMenu = false
                      renameBatchTarget = activeCustomBatch
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Delete batch") },
                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                    onClick = {
                      showMoreMenu = false
                      deleteBatchTarget = activeCustomBatch
                    },
                  )
                  HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                } else {
                  DropdownMenuItem(
                    text = { Text("New batch folder") },
                    leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null) },
                    onClick = {
                      showMoreMenu = false
                      showCreateBatchDialog = true
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Select device photos") },
                    leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null) },
                    onClick = {
                      showMoreMenu = false
                      onImportFromDevice(null)
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Load folder from Files") },
                    leadingIcon = { Icon(Icons.Rounded.FolderOpen, null) },
                    onClick = {
                      showMoreMenu = false
                      onLoadFolderFromFiles(null)
                    },
                  )
                }
                DropdownMenuItem(
                  text = { Text("Reorder groups & members") },
                  leadingIcon = { Icon(Icons.Rounded.SwapVert, null) },
                  onClick = {
                    showMoreMenu = false
                    showReorderSheet = true
                  },
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                  text = "Sort by",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
                PhotoSortOrder.entries.forEach { order ->
                  DropdownMenuItem(
                    text = {
                      Text(
                        order.label,
                        fontWeight = if (photoOrder == order) FontWeight.SemiBold else FontWeight.Normal,
                      )
                    },
                    trailingIcon = {
                      if (photoOrder == order) {
                        Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                      }
                    },
                    onClick = {
                      showMoreMenu = false
                      savePhotoOrder(order)
                    },
                  )
                }
                if (activeBatch == null && viewScope == OrganizeViewScope.ALL) {
                  HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                  DropdownMenuItem(
                    text = { Text(if (includeAllPhotos) "Show unsorted only" else "Include all photos") },
                    onClick = {
                      showMoreMenu = false
                      includeAllPhotos = !includeAllPhotos
                      deckIndex = 0
                      selectedPhotoIds = emptySet()
                    },
                  )
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      if (activeBatch == null) {
        // Scope selector: Folders (default batch mode) vs All
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          OrganizeViewScope.entries.forEachIndexed { idx, option ->
            SegmentedButton(
              selected = viewScope == option,
              onClick = {
                viewScope = option
                activeBatch = null
                selectedPhotoIds = emptySet()
                deckIndex = 0
              },
              shape = SegmentedButtonDefaults.itemShape(idx, OrganizeViewScope.entries.size),
              modifier = Modifier.testTag("organize_scope_${option.name.lowercase()}"),
            ) {
              Text(option.label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
            }
          }
        }
        Spacer(Modifier.height(10.dp))
      }

      if (showingFolderOverview) {
        if (allBatchFolders.isEmpty()) {
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onBackground,
                  modifier = Modifier.size(40.dp),
                )
                Text("All caught up", style = MaterialTheme.typography.titleMedium)
                Text(
                  "Create a batch folder or select photos from your device to start sorting in small groups.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(onClick = { onImportFromDevice(null) }) {
                    Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Device photos")
                  }
                  OutlinedButton(onClick = { showCreateBatchDialog = true }) {
                    Text("New batch")
                  }
                }
              }
            }
          }
        } else {
          LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f),
          ) {
            if (customBatchFolders.isNotEmpty()) {
              item(span = { GridItemSpan(maxLineSpan) }, key = "custom_batches_header") {
                Text(
                  text = "Custom batches",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              items(customBatchFolders, key = { it.batch.key }) { folder ->
                val custom = folder.batch as ActiveBatch.Custom
                BatchFolderCard(
                  folder = folder,
                  onClick = {
                    activeBatch = folder.batch
                    deckIndex = 0
                    selectedPhotoIds = emptySet()
                  },
                  onAddDevicePhotos = { onImportFromDevice(custom.albumId) },
                  onRename = { renameBatchTarget = custom },
                  onDelete = { deleteBatchTarget = custom },
                )
              }
            }

            if (dateBatchFolders.isNotEmpty()) {
              item(span = { GridItemSpan(maxLineSpan) }, key = "date_batches_header") {
                Text(
                  text = "By date",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(top = if (customBatchFolders.isNotEmpty()) 6.dp else 0.dp),
                )
              }
              items(dateBatchFolders, key = { it.batch.key }) { folder ->
                BatchFolderCard(
                  folder = folder,
                  onClick = {
                    activeBatch = folder.batch
                    deckIndex = 0
                    selectedPhotoIds = emptySet()
                  },
                )
              }
            }
          }
        }
      } else {
        // Active sorting workspace (inside a batch folder OR All scope)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LazyRow(
            modifier = Modifier
              .weight(1f)
              .padding(end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            items(OrganizeTargetFilter.entries) { option ->
              FilterChip(
                selected = targetFilter == option,
                onClick = {
                  targetFilter = option
                  if (option != OrganizeTargetFilter.MEMBERS) selectedMemberGroupId = null
                },
                label = { Text(option.label, maxLines = 1, softWrap = false) },
                modifier = Modifier.testTag("organize_target_${option.name.lowercase()}"),
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row {
              IconButton(
                onClick = { isGridMode = false; selectedPhotoIds = emptySet() },
                modifier = Modifier.testTag("organize_mode_deck"),
              ) {
                Icon(
                  Icons.Rounded.Style,
                  contentDescription = "Card sort view",
                  tint = if (!isGridMode) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                  modifier = Modifier.size(18.dp),
                )
              }
              IconButton(
                onClick = { isGridMode = true },
                modifier = Modifier.testTag("organize_mode_grid"),
              ) {
                Icon(
                  Icons.Rounded.GridView,
                  contentDescription = "Grid multi-select view",
                  tint = if (isGridMode) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        if (targetFilter == OrganizeTargetFilter.MEMBERS && library.kpopGroups.size > 1) {
          Spacer(Modifier.height(8.dp))
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            item {
              FilterChip(
                selected = selectedMemberGroupId == null,
                onClick = { selectedMemberGroupId = null },
                label = { Text("All groups") },
              )
            }
            items(library.kpopGroups, key = { it.id }) { group ->
              FilterChip(
                selected = selectedMemberGroupId == group.id,
                onClick = { selectedMemberGroupId = group.id },
                label = { Text(group.name) },
              )
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        if (sourcePhotos.isEmpty()) {
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onBackground,
                  modifier = Modifier.size(40.dp),
                )
                Text(
                  text = when {
                    activeBatch != null -> "Batch complete"
                    includeAllPhotos -> "No photos yet"
                    else -> "All caught up"
                  },
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = when {
                    activeBatch != null -> "Every photo in this batch is organized."
                    includeAllPhotos -> "Select local photos from your device to start sorting."
                    else -> "Every photo is already sorted into a K-pop group or member."
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  if (activeCustomBatch != null) {
                    Button(onClick = { onImportFromDevice(activeCustomBatch.albumId) }) {
                      Text("Add from device")
                    }
                    OutlinedButton(onClick = { activeBatch = null }) {
                      Text("Folders")
                    }
                  } else if (activeBatch != null) {
                    Button(onClick = { activeBatch = null }) {
                      Text("Back to folders")
                    }
                  } else if (library.allPhotos.isEmpty()) {
                    Button(onClick = { onImportFromDevice(null) }) {
                      Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Device photos")
                    }
                  } else if (!includeAllPhotos) {
                    OutlinedButton(onClick = { includeAllPhotos = true }) {
                      Text("Sort all")
                    }
                  }
                }
              }
            }
          }
        } else if (!isGridMode && currentPhoto != null) {
          LazyColumn(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            item(key = "deck_photo_card") {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AnimatedContent(
                  targetState = currentPhoto,
                  transitionSpec = { fadeIn() togetherWith fadeOut() },
                  label = "organize_photo_transition",
                ) { photo ->
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .aspectRatio(1.06f)
                      .clip(RoundedCornerShape(22.dp))
                      .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                      .clickable { onOpenPhoto(flatIds, safeIndex) }
                      .testTag("organize_current_photo"),
                  ) {
                    if (photo.isVideoMedia()) {
                      MutedVideoPreview(
                        photo = photo,
                        playPreview = true,
                        contentDescription = photo.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    } else {
                      PhotoThumbnail(
                        photo = photo,
                        contentDescription = photo.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                      )
                    }
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = Color.Black.copy(alpha = 0.5f),
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    ) {
                      Text(
                        text = "${safeIndex + 1} / ${sourcePhotos.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      )
                    }
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  FilledTonalIconButton(
                    onClick = { deckIndex = if (safeIndex > 0) safeIndex - 1 else sourcePhotos.lastIndex },
                    enabled = sourcePhotos.size > 1,
                  ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous photo")
                  }

                  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { onToggleFavorite(currentPhoto.id) }) {
                      Icon(
                        if (currentPhoto.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (currentPhoto.isFavorite) Color(0xFFD96459) else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    IconButton(
                      onClick = {
                        onHidePhotos(listOf(currentPhoto.id))
                        deckIndex = safeIndex.coerceAtMost((sourcePhotos.size - 2).coerceAtLeast(0))
                      },
                    ) {
                      Icon(Icons.Rounded.VisibilityOff, contentDescription = "Move to private")
                    }
                    IconButton(
                      onClick = {
                        onDeletePhotos(listOf(currentPhoto.id))
                        deckIndex = safeIndex.coerceAtMost((sourcePhotos.size - 2).coerceAtLeast(0))
                      },
                    ) {
                      Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete photo")
                    }
                  }

                  FilledTonalIconButton(
                    onClick = { deckIndex = if (safeIndex < sourcePhotos.lastIndex) safeIndex + 1 else 0 },
                    enabled = sourcePhotos.size > 1,
                  ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next photo")
                  }
                }
              }
            }

            item(key = "move_targets_header") {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = when (targetFilter) {
                    OrganizeTargetFilter.ALL -> "Move to"
                    OrganizeTargetFilter.GROUPS -> "Move to group"
                    OrganizeTargetFilter.SOLOISTS -> "Move to soloist"
                    OrganizeTargetFilter.MEMBERS -> "Move to member"
                  },
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onBackground,
                )
                TextButton(
                  onClick = { showReorderSheet = true },
                  modifier = Modifier.testTag("organize_reorder_button"),
                ) {
                  Icon(Icons.Rounded.SwapVert, null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Order", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }

            if (visibleDestinations.isEmpty()) {
              item(key = "no_destinations") {
                Surface(
                  shape = RoundedCornerShape(18.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = when (targetFilter) {
                      OrganizeTargetFilter.MEMBERS -> "No members yet. Add members inside a group from Groups."
                      OrganizeTargetFilter.SOLOISTS -> "No soloists yet. Create one from the Soloists tab."
                      OrganizeTargetFilter.GROUPS -> "No K-pop groups yet. Create one from the Groups tab."
                      OrganizeTargetFilter.ALL -> "No groups or soloists yet. Create one first."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp),
                  )
                }
              }
            } else {
              item(key = "destination_strip") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                  items(visibleDestinations, key = { it.albumId }) { dest ->
                    DestinationAlbumTile(
                      destination = dest,
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickMovePhotos(listOf(currentPhoto.id), dest.albumId, dest.label)
                        deckIndex = safeIndex.coerceAtMost((sourcePhotos.size - 2).coerceAtLeast(0))
                      },
                    )
                  }
                }
              }

              item(key = "more_destinations_button") {
                OutlinedButton(
                  onClick = { onOpenMoveSheet(listOf(currentPhoto.id)) },
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("organize_all_albums_button"),
                ) {
                  Icon(Icons.Rounded.DriveFileMove, null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("All groups & members")
                }
              }
            }
          }
        } else {
          val organizeGridState = rememberLazyGridState()
          val organizeZoomState = rememberPinchGridZoomState(initialColumns = 3, minColumns = 2, maxColumns = 5)
          val organizeSpacing = if (organizeZoomState.columns >= 4) 4.dp else 6.dp
          val activeOrganizeVideoIds by rememberActiveVideoPreviewIds(organizeGridState, sourcePhotos, maxConcurrent = 4)

          LazyVerticalGrid(
            state = organizeGridState,
            columns = GridCells.Fixed(organizeZoomState.columns),
            contentPadding = PaddingValues(
              start = 14.dp,
              end = 14.dp,
              bottom = if (selectedPhotoIds.isNotEmpty()) 128.dp else 104.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(organizeSpacing),
            verticalArrangement = Arrangement.spacedBy(organizeSpacing),
            modifier = Modifier
              .weight(1f)
              .pinchGridZoom(organizeZoomState, haptic = haptic),
          ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "grid_hint") {
              Text(
                text = "Tap to select multiple photos, then move them together.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
              )
            }
            items(sourcePhotos, key = { it.id }) { photo ->
              val selected = photo.id in selectedPhotoIds
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .aspectRatio(1f)
                  .clip(RoundedCornerShape(12.dp))
                  .border(
                    width = if (selected) 3.dp else 0.dp,
                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                  )
                  .testTag("organize_tile_${photo.id}")
                  .combinedClickable(
                    onClick = {
                      selectedPhotoIds = if (selected) selectedPhotoIds - photo.id else selectedPhotoIds + photo.id
                    },
                    onLongClick = {
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      onOpenPhoto(flatIds, flatIds.indexOf(photo.id).coerceAtLeast(0))
                    },
                  ),
              ) {
                if (photo.isVideoMedia() && photo.id in activeOrganizeVideoIds) {
                  MutedVideoPreview(
                    photo = photo,
                    playPreview = true,
                    contentDescription = photo.title,
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  PhotoThumbnail(photo = photo, contentDescription = photo.title)
                }
                if (selectedPhotoIds.isNotEmpty()) {
                  SelectionCircleBadge(
                    order = if (selected) 0 else null,
                    modifier = Modifier
                      .align(Alignment.TopStart)
                      .padding(6.dp)
                      .size(24.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    if (isGridMode && selectedPhotoIds.isNotEmpty() && !showingFolderOverview) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 6.dp,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 14.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = {
              onOpenMoveSheet(selectedPhotoIds.toList())
              selectedPhotoIds = emptySet()
            },
            modifier = Modifier.testTag("organize_batch_move_button"),
          ) {
            Icon(Icons.Rounded.DriveFileMove, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Move (${selectedPhotoIds.size})")
          }
          IconButton(
            onClick = {
              onHidePhotos(selectedPhotoIds.toList())
              selectedPhotoIds = emptySet()
            },
          ) {
            Icon(Icons.Rounded.VisibilityOff, contentDescription = "Move selected to private")
          }
          IconButton(
            onClick = {
              onDeletePhotos(selectedPhotoIds.toList())
              selectedPhotoIds = emptySet()
            },
          ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete selected")
          }
        }
      }
    }
  }

  if (showCreateBatchDialog) {
    CreateBatchFolderDialog(
      candidates = library.unsortedPhotos.filter { it.id !in customAssignedIds },
      onDismiss = { showCreateBatchDialog = false },
      onCreate = { name, pickedIds, openDevicePicker ->
        showCreateBatchDialog = false
        onCreateBatchFolder(name, pickedIds) { createdId ->
          activeBatch = ActiveBatch.Custom(createdId, name.trim())
          viewScope = OrganizeViewScope.FOLDERS
          deckIndex = 0
          selectedPhotoIds = emptySet()
          if (openDevicePicker) {
            onImportFromDevice(createdId)
          }
        }
      },
    )
  }

  renameBatchTarget?.let { target ->
    var newName by remember(target.albumId) { mutableStateOf(target.title) }
    AlertDialog(
      onDismissRequest = { renameBatchTarget = null },
      title = { Text("Rename batch") },
      text = {
        OutlinedTextField(
          value = newName,
          onValueChange = { newName = it },
          label = { Text("Batch name") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val clean = newName.trim()
            if (clean.isNotEmpty()) {
              onRenameBatchFolder(target.albumId, clean)
              if (activeBatch?.key == target.key) {
                activeBatch = ActiveBatch.Custom(target.albumId, clean)
              }
            }
            renameBatchTarget = null
          },
          enabled = newName.isNotBlank(),
        ) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { renameBatchTarget = null }) { Text("Cancel") }
      },
    )
  }

  deleteBatchTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteBatchTarget = null },
      title = { Text("Delete \"${target.title}\"?") },
      text = { Text("Photos in this batch will stay unsorted on your device.") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteBatchFolder(target.albumId)
            if (activeBatch?.key == target.key) {
              activeBatch = null
              deckIndex = 0
            }
            deleteBatchTarget = null
          },
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { deleteBatchTarget = null }) { Text("Cancel") }
      },
    )
  }

  if (showReorderSheet) {
    ReorderDestinationsSheet(
      destinations = orderedAllDestinations,
      onDismiss = { showReorderSheet = false },
      onSaveOrder = { nextIds ->
        saveDestOrder(nextIds)
        showReorderSheet = false
      },
      onResetOrder = {
        saveDestOrder(emptyList())
        showReorderSheet = false
      },
    )
  }
}

@Composable
private fun BatchFolderCard(
  folder: BatchFolderCardData,
  onClick: () -> Unit,
  onAddDevicePhotos: (() -> Unit)? = null,
  onRename: (() -> Unit)? = null,
  onDelete: (() -> Unit)? = null,
) {
  var menuExpanded by remember { mutableStateOf(false) }
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag("batch_folder_${folder.batch.key}"),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .clip(RoundedCornerShape(18.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
      val cover = remember(folder.photos) { folder.photos.maxByOrNull { it.dateTaken } }
      if (cover != null) {
        PhotoThumbnail(
          photo = cover,
          contentDescription = folder.batch.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Icon(
            Icons.Rounded.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(40.dp),
          )
        }
      }

      if (folder.isCustom && (onAddDevicePhotos != null || onRename != null || onDelete != null)) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(4.dp),
        ) {
          IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.testTag("batch_folder_menu_${folder.batch.key}"),
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color.Black.copy(alpha = 0.45f),
            ) {
              Icon(
                Icons.Rounded.MoreVert,
                contentDescription = "Batch options",
                tint = Color.White,
                modifier = Modifier.padding(5.dp).size(18.dp),
              )
            }
          }
          DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            onAddDevicePhotos?.let { action ->
              DropdownMenuItem(
                text = { Text("Add device photos") },
                leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null) },
                onClick = {
                  menuExpanded = false
                  action()
                },
              )
            }
            onRename?.let { action ->
              DropdownMenuItem(
                text = { Text("Rename") },
                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                onClick = {
                  menuExpanded = false
                  action()
                },
              )
            }
            onDelete?.let { action ->
              DropdownMenuItem(
                text = { Text("Delete batch") },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                onClick = {
                  menuExpanded = false
                  action()
                },
              )
            }
          }
        }
      }
    }

    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
      Text(
        text = folder.batch.title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${folder.photos.size} ${if (folder.photos.size == 1) "item" else "items"}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateBatchFolderDialog(
  candidates: List<PhotoEntity>,
  onDismiss: () -> Unit,
  onCreate: (name: String, photoIds: List<Long>, openDevicePicker: Boolean) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var pickedIds by remember { mutableStateOf(emptySet<Long>()) }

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
      Text("New batch folder", style = MaterialTheme.typography.headlineSmall)
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Folder name (e.g. Concert, Fanclub)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("create_batch_name_input"),
      )

      if (candidates.isNotEmpty()) {
        Text(
          text = if (pickedIds.isEmpty()) "Optionally pick unsorted photos for this batch:" else "${pickedIds.size} selected",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyVerticalGrid(
          columns = GridCells.Fixed(4),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
        ) {
          items(candidates, key = { it.id }) { photo ->
            val selected = photo.id in pickedIds
            Box(
              modifier = Modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .border(
                  width = if (selected) 3.dp else 0.dp,
                  color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                  shape = RoundedCornerShape(10.dp),
                )
                .clickable {
                  pickedIds = if (selected) pickedIds - photo.id else pickedIds + photo.id
                },
            ) {
              PhotoThumbnail(photo = photo, contentDescription = photo.title)
              if (selected) {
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = { onCreate(name, pickedIds.toList(), true) },
          enabled = name.isNotBlank(),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text("Add from device", maxLines = 1)
        }
        Button(
          onClick = { onCreate(name, pickedIds.toList(), false) },
          enabled = name.isNotBlank(),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("create_batch_confirm_button"),
        ) {
          Text(if (pickedIds.isEmpty()) "Create" else "Create (${pickedIds.size})")
        }
      }
    }
  }
}

@Composable
private fun DestinationAlbumTile(
  destination: OrganizeDestination,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .width(84.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .testTag("organize_dest_${destination.albumId}"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(82.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
      if (destination.coverPhoto != null) {
        PhotoThumbnail(
          photo = destination.coverPhoto,
          contentDescription = destination.label,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = destination.label.firstOrNull()?.uppercaseChar()?.toString() ?: "A",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = destination.label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onBackground,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    if (!destination.sublabel.isNullOrBlank()) {
      Text(
        text = destination.sublabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReorderDestinationsSheet(
  destinations: List<OrganizeDestination>,
  onDismiss: () -> Unit,
  onSaveOrder: (List<Long>) -> Unit,
  onResetOrder: () -> Unit,
) {
  var working by remember(destinations) { mutableStateOf(destinations) }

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
        Text("Reorder order", style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = onResetOrder) {
          Text("Reset")
        }
      }

      if (working.isEmpty()) {
        Text(
          "No groups or members to reorder yet.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 16.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .height(340.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          itemsIndexed(working, key = { _, item -> item.albumId }) { index, item ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                  PhotoThumbnail(photo = item.coverPhoto, contentDescription = item.label)
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    item.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (!item.sublabel.isNullOrBlank()) {
                    Text(
                      item.sublabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                IconButton(
                  onClick = {
                    if (index > 0) {
                      val list = working.toMutableList()
                      val moved = list.removeAt(index)
                      list.add(index - 1, moved)
                      working = list
                    }
                  },
                  enabled = index > 0,
                  modifier = Modifier.testTag("reorder_up_${item.albumId}"),
                ) {
                  Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                }
                IconButton(
                  onClick = {
                    if (index < working.lastIndex) {
                      val list = working.toMutableList()
                      val moved = list.removeAt(index)
                      list.add(index + 1, moved)
                      working = list
                    }
                  },
                  enabled = index < working.lastIndex,
                  modifier = Modifier.testTag("reorder_down_${item.albumId}"),
                ) {
                  Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                }
              }
            }
          }
        }
      }

      Button(
        onClick = { onSaveOrder(working.map { it.albumId }) },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("reorder_save_button"),
      ) {
        Text("Save order")
      }
    }
  }
}
