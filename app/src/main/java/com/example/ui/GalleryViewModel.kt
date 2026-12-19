package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlbumFilter
import com.example.data.AlbumSortOrder
import com.example.data.FolioDatabase
import com.example.data.GalleryLibraryState
import com.example.data.GalleryRepository
import com.example.data.MergeActionType
import com.example.data.MergeSuggestion
import com.example.data.PhotoSortOrder
import com.example.data.SelectionTarget
import com.example.ui.theme.ThemeMode
import java.security.MessageDigest
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
  GROUPS("Groups"),
  SOLOISTS("Soloists"),
  ORGANIZE("Organize"),
  STUDIO("Studio"),
}

sealed interface AppScreen {
  data object Home : AppScreen
  data class GroupDetail(val groupId: Long) : AppScreen
  data class AlbumDetail(val albumId: Long) : AppScreen
  data class KpopGroupDetail(val groupId: Long) : AppScreen
  data class SoloistDetail(val soloistId: Long) : AppScreen
  data class KpopMemberDetail(val memberId: Long) : AppScreen
  data class KpopSubUnitDetail(val subUnitId: Long) : AppScreen
  data object HiddenVault : AppScreen
  data class PhotoViewer(
    val photoIds: List<Long>,
    val initialIndex: Int,
    val albumId: Long? = null,
    val kpopGroupId: Long? = null,
    val kpopMemberId: Long? = null,
    val isHiddenContext: Boolean = false,
  ) : AppScreen
}

sealed interface PinDialogMode {
  data object Unlock : PinDialogMode
  data object SetPin : PinDialogMode
  data object RemovePin : PinDialogMode
}

data class SnackbarEvent(
  val message: String,
  val undoHistoryId: Long? = null,
)

data class FolioUiState(
  val activeTab: MainTab = MainTab.GROUPS,
  val screenStack: List<AppScreen> = listOf(AppScreen.Home),
  val searchQuery: String = "",
  val isSearchActive: Boolean = false,
  val albumFilter: AlbumFilter = AlbumFilter.ALL,
  val albumSortOrder: AlbumSortOrder = AlbumSortOrder.MANUAL,
  val photoSortOrder: PhotoSortOrder = PhotoSortOrder.RECENT,
  val photoGridColumns: Int = 3,
  val isMergeMode: Boolean = false,
  val selectedTargets: List<SelectionTarget> = emptyList(),
  val isPhotoSelectMode: Boolean = false,
  val selectedPhotoIds: Set<Long> = emptySet(),
  val showCreateAlbumSheet: Boolean = false,
  val showCreateKpopGroupSheet: Boolean = false,
  val showCreateSoloistSheet: Boolean = false,
  val createAlbumInitialGroupId: Long? = null,
  val createAlbumInitialPhotoIds: List<Long> = emptyList(),
  val showMergeDialog: MergeDialogMode? = null,
  val moveSheetAlbumId: Long? = null,
  val addToAlbumPhotoIds: List<Long>? = null,
  val movePhotoIdsToAlbum: List<Long>? = null,
  val showHistorySheet: Boolean = false,
  val hasVaultPin: Boolean = false,
  val isVaultUnlocked: Boolean = true,
  val pinDialogMode: PinDialogMode? = null,
  val pinError: String? = null,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val customAccentHex: String? = null,
) {
  val currentScreen: AppScreen get() = screenStack.lastOrNull() ?: AppScreen.Home

  val selectedAlbumIds: List<Long>
    get() = selectedTargets.filterIsInstance<SelectionTarget.AlbumTarget>().map { it.albumId }

  val selectedGroupIds: List<Long>
    get() = selectedTargets.filterIsInstance<SelectionTarget.GroupTarget>().map { it.groupId }
}

sealed interface MergeDialogMode {
  data class Group(val suggestedName: String = "", val suggestedAccent: String = "#2563EB") : MergeDialogMode
  data class Flatten(val suggestedName: String = "", val suggestedAccent: String = "#D9583B") : MergeDialogMode
}

class GalleryViewModel(application: Application) : AndroidViewModel(application) {
  private val database = FolioDatabase.getInstance(application)
  private val repository = GalleryRepository(database)
  private val vaultPrefs = application.getSharedPreferences("folio_vault_prefs", Context.MODE_PRIVATE)
  private val themePrefs = application.getSharedPreferences("folio_theme_prefs", Context.MODE_PRIVATE)

  val library: StateFlow<GalleryLibraryState> = repository.libraryState
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = GalleryLibraryState(),
    )

  private val initialHasPin = vaultPrefs.getString("pin_hash", null) != null
  private val initialThemeMode = themePrefs.getString("theme_mode", ThemeMode.SYSTEM.name)
    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
    ?: ThemeMode.SYSTEM
  private val initialAccentHex = themePrefs.getString("custom_accent_hex", null)?.takeIf { it.isNotBlank() }
  private val _uiState = MutableStateFlow(
    FolioUiState(
      hasVaultPin = initialHasPin,
      isVaultUnlocked = !initialHasPin,
      themeMode = initialThemeMode,
      customAccentHex = initialAccentHex,
    )
  )
  val uiState: StateFlow<FolioUiState> = _uiState.asStateFlow()

  private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 4)
  val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

  init {
    viewModelScope.launch {
      repository.backfillMissingKpopAlbums()
      repository.backfillMissingContentHashes(getApplication())
    }
  }

  fun selectTab(tab: MainTab) {
    _uiState.update {
      it.copy(
        activeTab = tab,
        screenStack = listOf(AppScreen.Home),
        isMergeMode = false,
        selectedTargets = emptyList(),
        isPhotoSelectMode = false,
        selectedPhotoIds = emptySet(),
      )
    }
  }

  fun navigateTo(screen: AppScreen) {
    _uiState.update { it.copy(screenStack = it.screenStack + screen) }
  }

  fun navigateBack(): Boolean {
    val state = _uiState.value
    return when {
      state.isMergeMode -> {
        exitMergeMode()
        true
      }
      state.isPhotoSelectMode -> {
        exitPhotoSelectMode()
        true
      }
      state.isSearchActive -> {
        _uiState.update { it.copy(isSearchActive = false, searchQuery = "") }
        true
      }
      state.screenStack.size > 1 -> {
        _uiState.update { it.copy(screenStack = it.screenStack.dropLast(1)) }
        true
      }
      else -> false
    }
  }

  fun setSearchActive(active: Boolean) {
    _uiState.update { it.copy(isSearchActive = active, searchQuery = if (active) it.searchQuery else "") }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun setAlbumFilter(filter: AlbumFilter) {
    _uiState.update { it.copy(albumFilter = filter) }
  }

  fun setAlbumSortOrder(order: AlbumSortOrder) {
    _uiState.update { it.copy(albumSortOrder = order) }
  }

  fun setPhotoSortOrder(order: PhotoSortOrder) {
    _uiState.update { it.copy(photoSortOrder = order) }
  }

  fun cyclePhotoGridColumns() {
    _uiState.update {
      val next = when (it.photoGridColumns) {
        2 -> 3
        3 -> 4
        else -> 2
      }
      it.copy(photoGridColumns = next)
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    themePrefs.edit().putString("theme_mode", mode.name).apply()
    _uiState.update { it.copy(themeMode = mode) }
  }

  fun setCustomAccentHex(hex: String?) {
    val normalized = hex?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
    if (normalized == null) {
      themePrefs.edit().remove("custom_accent_hex").apply()
    } else {
      themePrefs.edit().putString("custom_accent_hex", normalized).apply()
    }
    _uiState.update { it.copy(customAccentHex = normalized) }
  }

  fun enterMergeMode(initialTarget: SelectionTarget? = null) {
    _uiState.update {
      val next = if (initialTarget != null) listOf(initialTarget) else emptyList()
      it.copy(isMergeMode = true, selectedTargets = next)
    }
  }

  fun exitMergeMode() {
    _uiState.update { it.copy(isMergeMode = false, selectedTargets = emptyList()) }
  }

  fun toggleMergeTarget(target: SelectionTarget) {
    _uiState.update { state ->
      val current = state.selectedTargets
      val exists = current.any { it.selectionKey == target.selectionKey }
      val updated = if (exists) {
        current.filterNot { it.selectionKey == target.selectionKey }
      } else {
        current + target
      }
      state.copy(isMergeMode = true, selectedTargets = updated)
    }
  }

  fun togglePhotoSelection(photoId: Long) {
    _uiState.update { state ->
      val next = if (photoId in state.selectedPhotoIds) {
        state.selectedPhotoIds - photoId
      } else {
        state.selectedPhotoIds + photoId
      }
      state.copy(
        isPhotoSelectMode = next.isNotEmpty(),
        selectedPhotoIds = next,
      )
    }
  }

  fun enterPhotoSelectMode(initialPhotoId: Long) {
    _uiState.update {
      it.copy(isPhotoSelectMode = true, selectedPhotoIds = setOf(initialPhotoId))
    }
  }

  fun exitPhotoSelectMode() {
    _uiState.update { it.copy(isPhotoSelectMode = false, selectedPhotoIds = emptySet()) }
  }

  fun openCreateAlbumSheet(groupId: Long? = null, initialPhotoIds: List<Long> = emptyList()) {
    _uiState.update {
      it.copy(
        showCreateAlbumSheet = true,
        createAlbumInitialGroupId = groupId,
        createAlbumInitialPhotoIds = initialPhotoIds,
      )
    }
  }

  fun closeCreateAlbumSheet() {
    _uiState.update {
      it.copy(
        showCreateAlbumSheet = false,
        createAlbumInitialGroupId = null,
        createAlbumInitialPhotoIds = emptyList(),
      )
    }
  }

  fun openMergeDialog(mode: MergeDialogMode) {
    _uiState.update { it.copy(showMergeDialog = mode) }
  }

  fun closeMergeDialog() {
    _uiState.update { it.copy(showMergeDialog = null) }
  }

  fun openMoveSheet(albumId: Long) {
    _uiState.update { it.copy(moveSheetAlbumId = albumId) }
  }

  fun closeMoveSheet() {
    _uiState.update { it.copy(moveSheetAlbumId = null) }
  }

  fun openAddToAlbumSheet(photoIds: List<Long>) {
    if (photoIds.isEmpty()) return
    _uiState.update { it.copy(addToAlbumPhotoIds = photoIds) }
  }

  fun closeAddToAlbumSheet() {
    _uiState.update { it.copy(addToAlbumPhotoIds = null) }
  }

  fun setHistorySheetVisible(visible: Boolean) {
    _uiState.update { it.copy(showHistorySheet = visible) }
  }

  fun createAlbum(
    name: String,
    accentHex: String,
    categoryTag: String,
    groupId: Long?,
    newGroupName: String?,
    photoIds: List<Long>,
    openAfterCreate: Boolean = false,
  ) {
    if (name.isBlank()) return
    viewModelScope.launch {
      val id = repository.createAlbum(
        name = name,
        accentHex = accentHex,
        categoryTag = categoryTag,
        groupId = groupId,
        newGroupName = newGroupName,
        photoIds = photoIds,
      )
      closeCreateAlbumSheet()
      exitPhotoSelectMode()
      _snackbarEvents.tryEmit(SnackbarEvent("Created album \"${name.trim()}\""))
      if (openAfterCreate) {
        navigateTo(AppScreen.AlbumDetail(id))
      }
    }
  }

  fun createGroup(name: String, accentHex: String) {
    if (name.isBlank()) return
    viewModelScope.launch {
      repository.createGroup(name, accentHex)
      _snackbarEvents.tryEmit(SnackbarEvent("Created group \"${name.trim()}\""))
    }
  }

  fun renameAlbum(albumId: Long, newName: String, accentHex: String, categoryTag: String) {
    viewModelScope.launch {
      repository.renameAlbum(albumId, newName, accentHex, categoryTag)
      _snackbarEvents.tryEmit(SnackbarEvent("Updated \"${newName.trim()}\""))
    }
  }

  fun toggleAlbumPinned(albumId: Long) {
    viewModelScope.launch { repository.toggleAlbumPinned(albumId) }
  }

  fun setAlbumCover(albumId: Long, photoId: Long) {
    viewModelScope.launch {
      repository.setAlbumCover(albumId, photoId)
      _snackbarEvents.tryEmit(SnackbarEvent("Album cover updated"))
    }
  }

  fun deleteAlbum(albumId: Long, navigateBackAfter: Boolean = false) {
    viewModelScope.launch {
      repository.deleteAlbum(albumId)
      if (navigateBackAfter) {
        _uiState.update { it.copy(screenStack = it.screenStack.dropLast(1).ifEmpty { listOf(AppScreen.Home) }) }
      }
      _snackbarEvents.tryEmit(SnackbarEvent("Removed (photos kept on device)"))
    }
  }

  fun createBatchFolder(name: String, photoIds: List<Long> = emptyList(), onCreated: ((Long) -> Unit)? = null) {
    val clean = name.trim()
    if (clean.isEmpty()) return
    viewModelScope.launch {
      val id = repository.createAlbum(
        name = clean,
        accentHex = "#4A4F58",
        categoryTag = "Batch",
        groupId = null,
        newGroupName = null,
        photoIds = photoIds,
      )
      _snackbarEvents.tryEmit(SnackbarEvent("Created batch \"$clean\""))
      onCreated?.invoke(id)
    }
  }

  fun renameBatchFolder(albumId: Long, newName: String) {
    val clean = newName.trim()
    if (clean.isEmpty()) return
    viewModelScope.launch {
      repository.renameAlbum(albumId, clean, "#4A4F58", "Batch")
      _snackbarEvents.tryEmit(SnackbarEvent("Renamed batch to \"$clean\""))
    }
  }

  fun deleteBatchFolder(albumId: Long) {
    viewModelScope.launch {
      repository.deleteAlbum(albumId)
      _snackbarEvents.tryEmit(SnackbarEvent("Batch removed (photos stay unsorted)"))
    }
  }

  fun renameGroup(groupId: Long, newName: String, accentHex: String) {
    viewModelScope.launch {
      repository.renameGroup(groupId, newName, accentHex)
      _snackbarEvents.tryEmit(SnackbarEvent("Updated group \"${newName.trim()}\""))
    }
  }

  fun performCombineIntoGroup(groupName: String, accentHex: String) {
    val state = _uiState.value
    val albumIds = state.selectedAlbumIds
    val groupIds = state.selectedGroupIds
    viewModelScope.launch {
      val historyId = repository.combineIntoGroup(albumIds, groupIds, groupName, accentHex)
      closeMergeDialog()
      exitMergeMode()
      if (historyId != null) {
        _snackbarEvents.tryEmit(SnackbarEvent("Grouped into \"${groupName.trim()}\"", undoHistoryId = historyId))
      }
    }
  }

  fun performFlattenMerge(targetName: String, accentHex: String, categoryTag: String = "Collection") {
    val state = _uiState.value
    val albumIds = state.selectedAlbumIds
    val groupIds = state.selectedGroupIds
    viewModelScope.launch {
      val result = repository.flattenMergeAlbums(albumIds, groupIds, targetName, accentHex, categoryTag)
      closeMergeDialog()
      exitMergeMode()
      if (result != null) {
        _snackbarEvents.tryEmit(
          SnackbarEvent("Merged into \"${targetName.trim()}\"", undoHistoryId = result.second)
        )
      }
    }
  }

  fun flattenGroupIntoAlbum(groupId: Long, targetName: String, accentHex: String) {
    viewModelScope.launch {
      val result = repository.flattenMergeAlbums(
        albumIds = emptyList(),
        sourceGroupIds = listOf(groupId),
        targetName = targetName,
        accentHex = accentHex,
      )
      if (result != null) {
        _uiState.update {
          it.copy(screenStack = listOf(AppScreen.Home, AppScreen.AlbumDetail(result.first)))
        }
        _snackbarEvents.tryEmit(
          SnackbarEvent("Flattened group into \"${targetName.trim()}\"", undoHistoryId = result.second)
        )
      }
    }
  }

  fun moveAlbumToGroup(albumId: Long, targetGroupId: Long?) {
    viewModelScope.launch {
      val historyId = repository.moveAlbumToGroup(albumId, targetGroupId)
      closeMoveSheet()
      if (historyId != null) {
        val label = if (targetGroupId == null) "Moved album out of group" else "Moved album into group"
        _snackbarEvents.tryEmit(SnackbarEvent(label, undoHistoryId = historyId))
      }
    }
  }

  fun ungroup(groupId: Long, navigateBackAfter: Boolean = false) {
    viewModelScope.launch {
      val historyId = repository.ungroup(groupId)
      if (navigateBackAfter) {
        _uiState.update { it.copy(screenStack = it.screenStack.dropLast(1).ifEmpty { listOf(AppScreen.Home) }) }
      }
      if (historyId != null) {
        _snackbarEvents.tryEmit(SnackbarEvent("Albums ungrouped", undoHistoryId = historyId))
      }
    }
  }

  fun applySuggestion(suggestion: MergeSuggestion) {
    viewModelScope.launch {
      when (suggestion.recommendedAction) {
        MergeActionType.FLATTEN_MERGE -> {
          val res = repository.flattenMergeAlbums(
            albumIds = suggestion.albumIds,
            sourceGroupIds = emptyList(),
            targetName = suggestion.targetName,
            accentHex = suggestion.accentHex,
          )
          if (res != null) {
            _snackbarEvents.tryEmit(
              SnackbarEvent("Merged into \"${suggestion.targetName}\"", undoHistoryId = res.second)
            )
          }
        }
        MergeActionType.GROUP_MOVE -> {
          if (suggestion.albumIds.size >= 2) {
            val historyId = repository.moveAlbumToGroup(suggestion.albumIds[0], suggestion.albumIds[1])
            if (historyId != null) {
              _snackbarEvents.tryEmit(
                SnackbarEvent("Added to \"${suggestion.targetName}\"", undoHistoryId = historyId)
              )
            }
          }
        }
        else -> {
          val historyId = repository.combineIntoGroup(
            albumIds = suggestion.albumIds,
            sourceGroupIds = emptyList(),
            groupName = suggestion.targetName,
            accentHex = suggestion.accentHex,
          )
          if (historyId != null) {
            _snackbarEvents.tryEmit(
              SnackbarEvent("Grouped into \"${suggestion.targetName}\"", undoHistoryId = historyId)
            )
          }
        }
      }
    }
  }

  fun undoMerge(historyId: Long) {
    viewModelScope.launch {
      val ok = repository.undoMerge(historyId)
      if (ok) {
        _snackbarEvents.tryEmit(SnackbarEvent("Restored previous album layout"))
      }
    }
  }

  fun toggleFavorite(photoId: Long) {
    viewModelScope.launch { repository.toggleFavorite(photoId) }
  }

  fun favoriteSelectedPhotos() {
    val ids = _uiState.value.selectedPhotoIds.toList()
    if (ids.isEmpty()) return
    viewModelScope.launch {
      repository.setFavorites(ids, true)
      exitPhotoSelectMode()
      _snackbarEvents.tryEmit(SnackbarEvent("Added ${ids.size} to Favorites"))
    }
  }

  fun updatePhotoDetails(photoId: Long, title: String, note: String) {
    viewModelScope.launch {
      repository.updatePhotoNote(photoId, title, note)
      _snackbarEvents.tryEmit(SnackbarEvent("Saved photo details"))
    }
  }

  fun addPhotosToAlbum(albumId: Long, photoIds: List<Long>) {
    viewModelScope.launch {
      repository.addPhotosToAlbum(albumId, photoIds)
      closeAddToAlbumSheet()
      exitPhotoSelectMode()
      _snackbarEvents.tryEmit(SnackbarEvent("Added ${photoIds.size} ${if (photoIds.size == 1) "photo" else "photos"}"))
    }
  }

  fun removePhotosFromAlbum(albumId: Long, photoIds: List<Long>) {
    viewModelScope.launch {
      repository.removePhotosFromAlbum(albumId, photoIds)
      exitPhotoSelectMode()
      _snackbarEvents.tryEmit(SnackbarEvent("Removed ${photoIds.size} from album"))
    }
  }

  fun deletePhotos(photoIds: List<Long>, silent: Boolean = false) {
    viewModelScope.launch {
      repository.deletePhotos(photoIds)
      exitPhotoSelectMode()
      if (!silent) {
        _snackbarEvents.tryEmit(SnackbarEvent("Deleted ${photoIds.size} ${if (photoIds.size == 1) "photo" else "photos"}"))
      }
    }
  }

  fun importDevicePhotos(
    uris: List<Uri>,
    targetAlbumId: Long? = null,
    kpopGroupId: Long? = null,
    kpopMemberId: Long? = null,
    markHidden: Boolean = false,
    onImported: ((List<Long>) -> Unit)? = null,
  ) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      val result = repository.importDevicePhotos(
        context = getApplication(),
        uris = uris,
        targetAlbumId = targetAlbumId,
        kpopGroupId = kpopGroupId,
        kpopMemberId = kpopMemberId,
        markHidden = markHidden,
      )
      val addedCount = result.addedIds.size
      val skipped = result.skippedDuplicates
      val msg = when {
        addedCount > 0 && skipped > 0 ->
          "Added $addedCount ${if (addedCount == 1) "item" else "items"} ($skipped ${if (skipped == 1) "duplicate" else "duplicates"} skipped)"
        addedCount > 0 && markHidden ->
          "Added $addedCount ${if (addedCount == 1) "item" else "items"} to Hidden"
        addedCount > 0 && kpopMemberId != null ->
          "Added $addedCount ${if (addedCount == 1) "item" else "items"} to member"
        addedCount > 0 && kpopGroupId != null ->
          "Added $addedCount ${if (addedCount == 1) "item" else "items"} to group"
        addedCount > 0 && targetAlbumId != null ->
          "Added $addedCount ${if (addedCount == 1) "item" else "items"} from device"
        addedCount > 0 ->
          "Loaded $addedCount on-device ${if (addedCount == 1) "item" else "items"}"
        skipped > 0 ->
          if (skipped == 1) "Duplicate already in Folio — skipped"
          else "All $skipped items are already in Folio"
        else -> null
      }
      if (msg != null) {
        _snackbarEvents.tryEmit(SnackbarEvent(msg))
      }
      if (result.addedIds.isNotEmpty()) {
        onImported?.invoke(result.addedIds)
      }
    }
  }

  fun importDeviceFolder(
    treeUri: Uri,
    targetAlbumId: Long? = null,
    markHidden: Boolean = false,
    silent: Boolean = false,
  ) {
    viewModelScope.launch {
      val result = repository.importDeviceFolder(
        context = getApplication(),
        treeUri = treeUri,
        targetAlbumId = targetAlbumId,
        markHidden = markHidden,
      )
      if (!silent) {
        val msg = when {
          result.addedIds.isNotEmpty() && result.skippedDuplicates > 0 ->
            "Loaded ${result.addedIds.size} items (${result.skippedDuplicates} duplicates skipped)"
          result.addedIds.isNotEmpty() ->
            "Loaded ${result.addedIds.size} ${if (result.addedIds.size == 1) "item" else "items"} from folder"
          result.skippedDuplicates > 0 ->
            "All ${result.skippedDuplicates} items in folder already added"
          else ->
            "No photos or videos found in folder"
        }
        _snackbarEvents.tryEmit(SnackbarEvent(msg))
      }
    }
  }

  // Unified Move Photos to Album (regular album, full team, sub-unit, soloist, or member album)
  fun openCreateKpopGroupSheet() {
    _uiState.update { it.copy(showCreateKpopGroupSheet = true) }
  }

  fun closeCreateKpopGroupSheet() {
    _uiState.update { it.copy(showCreateKpopGroupSheet = false) }
  }

  fun openCreateSoloistSheet() {
    _uiState.update { it.copy(showCreateSoloistSheet = true) }
  }

  fun closeCreateSoloistSheet() {
    _uiState.update { it.copy(showCreateSoloistSheet = false) }
  }

  fun openMovePhotosToAlbumSheet(photoIds: List<Long>) {
    if (photoIds.isEmpty()) return
    _uiState.update { it.copy(movePhotoIdsToAlbum = photoIds) }
  }

  fun closeMovePhotosToAlbumSheet() {
    _uiState.update { it.copy(movePhotoIdsToAlbum = null) }
  }

  fun movePhotosToAlbum(
    photoIds: List<Long>,
    targetAlbumId: Long,
    albumLabel: String,
    markHidden: Boolean? = null,
    silent: Boolean = false,
  ) {
    if (photoIds.isEmpty()) return
    viewModelScope.launch {
      repository.movePhotosToAlbum(photoIds, targetAlbumId, markHidden)
      closeMovePhotosToAlbumSheet()
      exitPhotoSelectMode()
      if (!silent) {
        val countText = "${photoIds.size} ${if (photoIds.size == 1) "photo" else "photos"}"
        val msg = "Moved $countText to $albumLabel"
        _snackbarEvents.tryEmit(SnackbarEvent(msg))
      }
    }
  }

  fun createKpopGroup(
    name: String,
    fandomName: String,
    agency: String,
    accentHex: String,
    memberNamesRaw: String,
  ) {
    if (name.isBlank()) return
    val memberNames = memberNamesRaw
      .split(",", "\n", ";")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
    viewModelScope.launch {
      val id = repository.createKpopGroup(name, fandomName, agency, accentHex, memberNames)
      closeCreateKpopGroupSheet()
      _snackbarEvents.tryEmit(
        SnackbarEvent(
          if (memberNames.isNotEmpty()) "Created \"${name.trim()}\" with ${memberNames.size} members"
          else "Created \"${name.trim()}\""
        )
      )
      navigateTo(AppScreen.KpopGroupDetail(id))
    }
  }

  fun updateKpopGroup(groupId: Long, name: String, fandomName: String, agency: String, accentHex: String) {
    viewModelScope.launch {
      repository.updateKpopGroup(groupId, name, fandomName, agency, accentHex)
      _snackbarEvents.tryEmit(SnackbarEvent("Updated \"${name.trim()}\""))
    }
  }

  fun setKpopGroupCover(groupId: Long, photoId: Long?) {
    viewModelScope.launch {
      repository.setKpopGroupCover(groupId, photoId)
      _snackbarEvents.tryEmit(
        SnackbarEvent(if (photoId != null) "Banner photo updated" else "Banner set to grey")
      )
    }
  }

  fun deleteKpopGroup(groupId: Long, navigateBackAfter: Boolean = false) {
    viewModelScope.launch {
      repository.deleteKpopGroup(groupId)
      if (navigateBackAfter) {
        _uiState.update { it.copy(screenStack = it.screenStack.dropLast(1).ifEmpty { listOf(AppScreen.Home) }) }
      }
      _snackbarEvents.tryEmit(SnackbarEvent("Group removed (photos kept on device)"))
    }
  }

  fun createSoloist(
    stageName: String,
    fullName: String,
    fandomName: String,
    agency: String,
    birthday: String,
    mbti: String,
    nationality: String,
    notes: String,
  ) {
    if (stageName.isBlank()) return
    viewModelScope.launch {
      val id = repository.createSoloist(
        stageName = stageName,
        fullName = fullName,
        fandomName = fandomName,
        agency = agency,
        birthday = birthday,
        mbti = mbti,
        nationality = nationality,
        notes = notes,
      )
      closeCreateSoloistSheet()
      _snackbarEvents.tryEmit(SnackbarEvent("Created \"${stageName.trim()}\""))
      navigateTo(AppScreen.SoloistDetail(id))
    }
  }

  fun updateSoloist(
    soloistId: Long,
    stageName: String,
    fullName: String,
    fandomName: String,
    agency: String,
    birthday: String,
    mbti: String,
    nationality: String,
    notes: String,
  ) {
    viewModelScope.launch {
      repository.updateSoloist(
        soloistId = soloistId,
        stageName = stageName,
        fullName = fullName,
        fandomName = fandomName,
        agency = agency,
        birthday = birthday,
        mbti = mbti,
        nationality = nationality,
        notes = notes,
      )
      _snackbarEvents.tryEmit(SnackbarEvent("Saved \"${stageName.trim()}\""))
    }
  }

  fun deleteSoloist(soloistId: Long, navigateBackAfter: Boolean = false) {
    viewModelScope.launch {
      repository.deleteKpopGroup(soloistId)
      if (navigateBackAfter) {
        _uiState.update { it.copy(screenStack = it.screenStack.dropLast(1).ifEmpty { listOf(AppScreen.Home) }) }
      }
      _snackbarEvents.tryEmit(SnackbarEvent("Soloist removed (photos kept on device)"))
    }
  }

  fun reorderSoloists(orderedSoloistIds: List<Long>) {
    if (orderedSoloistIds.size < 2) return
    _uiState.update { it.copy(albumSortOrder = AlbumSortOrder.MANUAL) }
    viewModelScope.launch {
      repository.reorderKpopGroups(orderedSoloistIds)
    }
  }

  fun addKpopMember(
    groupId: Long,
    stageName: String,
    fullName: String,
    position: String,
    accentHex: String = "#181B22",
    isBias: Boolean = false,
    birthday: String = "",
    mbti: String = "",
    nationality: String = "",
    notes: String = "",
  ) {
    if (stageName.isBlank()) return
    viewModelScope.launch {
      repository.addKpopMember(
        groupId = groupId,
        stageName = stageName,
        fullName = fullName,
        position = position,
        accentHex = accentHex,
        isBias = isBias,
        birthday = birthday,
        mbti = mbti,
        nationality = nationality,
        notes = notes,
      )
      _snackbarEvents.tryEmit(SnackbarEvent("Added ${stageName.trim()}"))
    }
  }

  fun batchAddKpopMembers(groupId: Long, rawNames: String) {
    if (rawNames.isBlank()) return
    viewModelScope.launch {
      repository.batchAddKpopMembers(groupId, rawNames)
      _snackbarEvents.tryEmit(SnackbarEvent("Added members"))
    }
  }

  fun updateKpopMember(
    memberId: Long,
    stageName: String,
    fullName: String,
    position: String,
    accentHex: String = "#181B22",
    isBias: Boolean = false,
    birthday: String = "",
    mbti: String = "",
    nationality: String = "",
    notes: String = "",
  ) {
    viewModelScope.launch {
      repository.updateKpopMember(
        memberId = memberId,
        stageName = stageName,
        fullName = fullName,
        position = position,
        accentHex = accentHex,
        isBias = isBias,
        birthday = birthday,
        mbti = mbti,
        nationality = nationality,
        notes = notes,
      )
      _snackbarEvents.tryEmit(SnackbarEvent("Saved ${stageName.trim()}"))
    }
  }

  fun toggleMemberBias(memberId: Long) {
    viewModelScope.launch { repository.toggleMemberBias(memberId) }
  }

  fun setMemberAvatar(memberId: Long, photoId: Long) {
    viewModelScope.launch {
      repository.setMemberAvatar(memberId, photoId)
      _snackbarEvents.tryEmit(SnackbarEvent("Member cover updated"))
    }
  }

  fun deleteKpopMember(memberId: Long, navigateBackAfter: Boolean = false) {
    viewModelScope.launch {
      repository.deleteKpopMember(memberId)
      if (navigateBackAfter) {
        _uiState.update { it.copy(screenStack = it.screenStack.dropLast(1).ifEmpty { listOf(AppScreen.Home) }) }
      }
      _snackbarEvents.tryEmit(SnackbarEvent("Member removed (photos kept safe)"))
    }
  }

  fun reorderKpopGroups(orderedGroupIds: List<Long>) {
    if (orderedGroupIds.size < 2) return
    _uiState.update { it.copy(albumSortOrder = AlbumSortOrder.MANUAL) }
    viewModelScope.launch {
      repository.reorderKpopGroups(orderedGroupIds)
    }
  }

  fun reorderKpopMembers(orderedMemberIds: List<Long>) {
    if (orderedMemberIds.size < 2) return
    viewModelScope.launch {
      repository.reorderKpopMembers(orderedMemberIds)
    }
  }

  fun createKpopSubUnit(groupId: Long, name: String, accentHex: String, memberIds: List<Long>) {
    if (name.isBlank()) return
    viewModelScope.launch {
      repository.createKpopSubUnit(groupId, name, accentHex, memberIds)
      _snackbarEvents.tryEmit(SnackbarEvent("Created sub-unit \"${name.trim()}\""))
    }
  }

  fun updateKpopSubUnit(subUnitId: Long, name: String, accentHex: String, memberIds: List<Long>) {
    viewModelScope.launch {
      repository.updateKpopSubUnit(subUnitId, name, accentHex, memberIds)
      _snackbarEvents.tryEmit(SnackbarEvent("Updated \"${name.trim()}\""))
    }
  }

  fun deleteKpopSubUnit(subUnitId: Long, navigateBackAfter: Boolean = false) {
    viewModelScope.launch {
      repository.deleteKpopSubUnit(subUnitId)
      if (navigateBackAfter) {
        _uiState.update { it.copy(screenStack = it.screenStack.dropLast(1).ifEmpty { listOf(AppScreen.Home) }) }
      }
      _snackbarEvents.tryEmit(SnackbarEvent("Sub-unit removed (photos kept safe)"))
    }
  }

  fun setPhotosHidden(photoIds: List<Long>, hidden: Boolean, silent: Boolean = false) {
    if (photoIds.isEmpty()) return
    viewModelScope.launch {
      repository.setPhotosHidden(photoIds, hidden)
      exitPhotoSelectMode()
      if (!silent) {
        val msg = if (hidden) {
          "Hidden ${photoIds.size} ${if (photoIds.size == 1) "photo" else "photos"}"
        } else {
          "Restored ${photoIds.size} ${if (photoIds.size == 1) "photo" else "photos"} to album"
        }
        _snackbarEvents.tryEmit(SnackbarEvent(msg))
      }
    }
  }

  // Optional 4-digit Vault Privacy PIN
  fun requestOpenHiddenVault() {
    val state = _uiState.value
    if (state.hasVaultPin && !state.isVaultUnlocked) {
      _uiState.update { it.copy(pinDialogMode = PinDialogMode.Unlock, pinError = null) }
    } else {
      navigateTo(AppScreen.HiddenVault)
    }
  }

  fun openPinDialog(mode: PinDialogMode) {
    _uiState.update { it.copy(pinDialogMode = mode, pinError = null) }
  }

  fun dismissPinDialog() {
    _uiState.update { it.copy(pinDialogMode = null, pinError = null) }
  }

  fun lockVault() {
    if (_uiState.value.hasVaultPin) {
      _uiState.update { it.copy(isVaultUnlocked = false) }
      _snackbarEvents.tryEmit(SnackbarEvent("Hidden Vault locked"))
    }
  }

  fun submitVaultPin(pin: String, openVaultOnUnlock: Boolean = false) {
    val mode = _uiState.value.pinDialogMode ?: return
    val hashed = hashPin(pin)
    when (mode) {
      PinDialogMode.SetPin -> {
        vaultPrefs.edit().putString("pin_hash", hashed).apply()
        _uiState.update {
          it.copy(
            hasVaultPin = true,
            isVaultUnlocked = true,
            pinDialogMode = null,
            pinError = null,
          )
        }
        _snackbarEvents.tryEmit(SnackbarEvent("Vault PIN enabled"))
      }
      PinDialogMode.Unlock -> {
        val saved = vaultPrefs.getString("pin_hash", null)
        if (saved == hashed) {
          _uiState.update {
            it.copy(isVaultUnlocked = true, pinDialogMode = null, pinError = null)
          }
          if (openVaultOnUnlock) {
            navigateTo(AppScreen.HiddenVault)
          }
        } else {
          _uiState.update { it.copy(pinError = "Incorrect PIN. Try again.") }
        }
      }
      PinDialogMode.RemovePin -> {
        val saved = vaultPrefs.getString("pin_hash", null)
        if (saved == hashed) {
          vaultPrefs.edit().remove("pin_hash").apply()
          _uiState.update {
            it.copy(
              hasVaultPin = false,
              isVaultUnlocked = true,
              pinDialogMode = null,
              pinError = null,
            )
          }
          _snackbarEvents.tryEmit(SnackbarEvent("Vault PIN removed"))
        } else {
          _uiState.update { it.copy(pinError = "Incorrect PIN. Try again.") }
        }
      }
    }
  }

  private fun hashPin(pin: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }
}
