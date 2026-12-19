package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppScreen
import com.example.ui.GalleryViewModel
import com.example.ui.MainTab
import com.example.ui.PinDialogMode
import com.example.ui.components.CreateKpopGroupSheet
import com.example.ui.components.MovePhotosToAlbumSheet
import com.example.ui.components.VaultPinDialog
import com.example.ui.screens.CreateSoloistSheet
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HiddenVaultScreen
import com.example.ui.screens.KpopGroupDetailScreen
import com.example.ui.screens.KpopMemberDetailScreen
import com.example.ui.screens.KpopSubUnitDetailScreen
import com.example.ui.screens.OrganizeScreen
import com.example.ui.screens.PhotoViewerScreen
import com.example.ui.screens.SoloistDetailScreen
import com.example.ui.screens.SoloistsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.FolioTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Zero-permission, strictly local-only photo & video picker contract.
 * Uses ACTION_OPEN_DOCUMENT with EXTRA_LOCAL_ONLY so cloud providers are excluded.
 */
private class LocalOnlyMediaContract : ActivityResultContract<Unit, List<Uri>>() {
  override fun createIntent(context: Context, input: Unit): Intent {
    return Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
      addCategory(Intent.CATEGORY_OPENABLE)
      type = "*/*"
      putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
      putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
      putExtra(Intent.EXTRA_LOCAL_ONLY, true)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
    }
  }

  override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
    if (resultCode != Activity.RESULT_OK || intent == null) return emptyList()
    val result = mutableListOf<Uri>()
    intent.clipData?.let { clip ->
      for (i in 0 until clip.itemCount) {
        clip.getItemAt(i)?.uri?.let { result += it }
      }
    }
    intent.data?.let { data ->
      if (data !in result) result += data
    }
    return result
  }
}

/**
 * Zero-permission Files folder picker using ACTION_OPEN_DOCUMENT_TREE so users
 * can load an entire local folder of photos & videos at once.
 */
private class LocalFolderTreeContract : ActivityResultContract<Unit, Uri?>() {
  override fun createIntent(context: Context, input: Unit): Intent {
    return Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
      putExtra(Intent.EXTRA_LOCAL_ONLY, true)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
    }
  }

  override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
    return if (resultCode == Activity.RESULT_OK) intent?.data else null
  }
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val vm: GalleryViewModel = viewModel()
      val uiState by vm.uiState.collectAsStateWithLifecycle()
      FolioTheme(
        themeMode = uiState.themeMode,
        customAccentHex = uiState.customAccentHex,
      ) {
        FolioApp(viewModel = vm)
      }
    }
  }
}

@Composable
fun FolioApp(viewModel: GalleryViewModel = viewModel()) {
  val library by viewModel.library.collectAsStateWithLifecycle()
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val pagerState = rememberPagerState(
    initialPage = uiState.activeTab.ordinal,
    pageCount = { MainTab.entries.size },
  )
  val coroutineScope = rememberCoroutineScope()

  var pendingAlbumId by remember { mutableStateOf<Long?>(null) }
  var pendingHidden by remember { mutableStateOf(false) }
  var pendingCallback by remember { mutableStateOf<((List<Long>) -> Unit)?>(null) }
  var openVaultAfterUnlock by remember { mutableStateOf(false) }
  var showPagerDots by remember { mutableStateOf(false) }
  var hasSeenInitialPage by remember { mutableStateOf(false) }

  // Show swipe dots while swiping or switching pages, then fade them out cleanly
  LaunchedEffect(pagerState.isScrollInProgress, pagerState.currentPage) {
    if (!hasSeenInitialPage && !pagerState.isScrollInProgress) {
      hasSeenInitialPage = true
      return@LaunchedEffect
    }
    if (pagerState.isScrollInProgress) {
      showPagerDots = true
    } else {
      showPagerDots = true
      delay(900L)
      showPagerDots = false
    }
  }

  // Keep ViewModel activeTab synced when user swipes pages
  LaunchedEffect(pagerState.currentPage) {
    val swipedTab = MainTab.entries.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
    if (uiState.activeTab != swipedTab) {
      viewModel.selectTab(swipedTab)
    }
  }

  // Smoothly scroll pager when a button selects a tab programmatically
  LaunchedEffect(uiState.activeTab) {
    if (pagerState.currentPage != uiState.activeTab.ordinal) {
      pagerState.animateScrollToPage(uiState.activeTab.ordinal)
    }
  }

  val localMediaPickerLauncher = rememberLauncherForActivityResult(
    contract = LocalOnlyMediaContract(),
  ) { uris ->
    if (uris.isNotEmpty()) {
      viewModel.importDevicePhotos(
        uris = uris,
        targetAlbumId = pendingAlbumId,
        markHidden = pendingHidden,
        onImported = pendingCallback,
      )
    }
    pendingAlbumId = null
    pendingHidden = false
    pendingCallback = null
  }

  val localFolderPickerLauncher = rememberLauncherForActivityResult(
    contract = LocalFolderTreeContract(),
  ) { treeUri ->
    if (treeUri != null) {
      viewModel.importDeviceFolder(
        treeUri = treeUri,
        targetAlbumId = pendingAlbumId,
        markHidden = pendingHidden,
        silent = uiState.currentScreen is AppScreen.Home && uiState.activeTab == MainTab.ORGANIZE,
      )
    }
    pendingAlbumId = null
    pendingHidden = false
    pendingCallback = null
  }

  fun openLocalDeviceMedia(
    targetAlbumId: Long? = null,
    markHidden: Boolean = false,
    onLoaded: ((List<Long>) -> Unit)? = null,
  ) {
    pendingAlbumId = targetAlbumId
    pendingHidden = markHidden
    pendingCallback = onLoaded
    localMediaPickerLauncher.launch(Unit)
  }

  fun openLocalFolderFromFiles(
    targetAlbumId: Long? = null,
    markHidden: Boolean = false,
  ) {
    pendingAlbumId = targetAlbumId
    pendingHidden = markHidden
    pendingCallback = null
    localFolderPickerLauncher.launch(Unit)
  }

  LaunchedEffect(Unit) {
    viewModel.snackbarEvents.collect { event ->
      snackbarHostState.showSnackbar(
        message = event.message,
        duration = SnackbarDuration.Short,
      )
    }
  }

  BackHandler(
    enabled = uiState.isPhotoSelectMode || uiState.isSearchActive
  ) {
    viewModel.navigateBack()
  }

  val isViewer = uiState.currentScreen is AppScreen.PhotoViewer

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val groupColumns = when {
      maxWidth >= 840.dp -> 4
      maxWidth >= 600.dp -> 3
      else -> 2
    }

    if (isViewer) {
      val viewer = uiState.currentScreen as AppScreen.PhotoViewer
      val pool = remember(library.allPhotos, library.hiddenPhotos) {
        (library.allPhotos + library.hiddenPhotos).associateBy { it.id }
      }
      val viewerPhotos = remember(viewer.photoIds, pool) {
        viewer.photoIds.mapNotNull { pool[it] }
      }
      PhotoViewerScreen(
        photos = viewerPhotos,
        initialIndex = viewer.initialIndex,
        albumId = viewer.albumId,
        kpopMemberId = viewer.kpopMemberId,
        isHiddenContext = viewer.isHiddenContext,
        onBack = { viewModel.navigateBack() },
        onToggleFavorite = { viewModel.toggleFavorite(it) },
        onAddToAlbum = { photoId -> viewModel.openMovePhotosToAlbumSheet(listOf(photoId)) },
        onMoveToAlbum = { photoId -> viewModel.openMovePhotosToAlbumSheet(listOf(photoId)) },
        onToggleHidden = { photoId, hidden -> viewModel.setPhotosHidden(listOf(photoId), hidden) },
        onSetAsCover = { aId, pId -> viewModel.setAlbumCover(aId, pId) },
        onSetAsMemberAvatar = { mId, pId -> viewModel.setMemberAvatar(mId, pId) },
        onUpdateDetails = { pId, title, note -> viewModel.updatePhotoDetails(pId, title, note) },
        onDeletePhoto = { pId -> viewModel.deletePhotos(listOf(pId)) },
      )
    } else {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
          SnackbarHost(hostState = snackbarHostState)
        },
      ) { innerPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        ) {
          AnimatedContent(
            targetState = uiState.currentScreen,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "screen_transition",
          ) { screen ->
            when (screen) {
              is AppScreen.Home -> {
                Box(modifier = Modifier.fillMaxSize()) {
                  HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                  ) { page ->
                    when (MainTab.entries[page]) {
                      MainTab.GROUPS -> GroupsScreen(
                        library = library,
                        uiState = uiState,
                        columns = groupColumns,
                        onSelectSort = viewModel::setAlbumSortOrder,
                        onToggleSearch = viewModel::setSearchActive,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onOpenKpopGroup = { gId -> viewModel.navigateTo(AppScreen.KpopGroupDetail(gId)) },
                        onOpenMember = { mId -> viewModel.navigateTo(AppScreen.KpopMemberDetail(mId)) },
                        onOpenHiddenVault = {
                          openVaultAfterUnlock = uiState.hasVaultPin && !uiState.isVaultUnlocked
                          viewModel.requestOpenHiddenVault()
                        },
                        onCreateKpopGroup = { viewModel.openCreateKpopGroupSheet() },
                        onLoadLocalPhotos = { openLocalDeviceMedia() },
                        onLoadFolderFromFiles = { openLocalFolderFromFiles() },
                        onReorderGroups = viewModel::reorderKpopGroups,
                      )
                      MainTab.SOLOISTS -> SoloistsScreen(
                        library = library,
                        uiState = uiState,
                        columns = groupColumns,
                        onSelectSort = viewModel::setAlbumSortOrder,
                        onToggleSearch = viewModel::setSearchActive,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onOpenSoloist = { sId -> viewModel.navigateTo(AppScreen.SoloistDetail(sId)) },
                        onOpenHiddenVault = {
                          openVaultAfterUnlock = uiState.hasVaultPin && !uiState.isVaultUnlocked
                          viewModel.requestOpenHiddenVault()
                        },
                        onCreateSoloist = { viewModel.openCreateSoloistSheet() },
                        onLoadLocalPhotos = { openLocalDeviceMedia() },
                        onLoadFolderFromFiles = { openLocalFolderFromFiles() },
                        onReorderSoloists = viewModel::reorderSoloists,
                      )
                      MainTab.ORGANIZE -> OrganizeScreen(
                        library = library,
                        onImportFromDevice = { targetAlbumId -> openLocalDeviceMedia(targetAlbumId = targetAlbumId) },
                        onLoadFolderFromFiles = { targetAlbumId -> openLocalFolderFromFiles(targetAlbumId = targetAlbumId) },
                        onOpenPhoto = { ids, idx ->
                          viewModel.navigateTo(AppScreen.PhotoViewer(ids, idx))
                        },
                        onQuickMovePhotos = { ids, targetAlbumId, label ->
                          viewModel.movePhotosToAlbum(ids, targetAlbumId, label, silent = true)
                        },
                        onOpenMoveSheet = viewModel::openMovePhotosToAlbumSheet,
                        onCreateNewAlbumWithPhotos = { _ -> viewModel.openCreateKpopGroupSheet() },
                        onCreateBatchFolder = { name, photoIds, onCreated ->
                          viewModel.createBatchFolder(name, photoIds, onCreated)
                        },
                        onRenameBatchFolder = viewModel::renameBatchFolder,
                        onDeleteBatchFolder = viewModel::deleteBatchFolder,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onHidePhotos = { ids -> viewModel.setPhotosHidden(ids, true, silent = true) },
                        onDeletePhotos = { ids -> viewModel.deletePhotos(ids, silent = true) },
                      )
                      MainTab.STUDIO -> StudioScreen(
                        library = library,
                        themeMode = uiState.themeMode,
                        customAccentHex = uiState.customAccentHex,
                        onSelectThemeMode = viewModel::setThemeMode,
                        onSelectCustomAccentHex = viewModel::setCustomAccentHex,
                        onStartOrganizing = {
                          coroutineScope.launch {
                            pagerState.animateScrollToPage(MainTab.ORGANIZE.ordinal)
                          }
                        },
                        onOpenPhoto = { ids, idx ->
                          viewModel.navigateTo(AppScreen.PhotoViewer(ids, idx))
                        },
                        onOpenKpopGroup = { gId -> viewModel.navigateTo(AppScreen.KpopGroupDetail(gId)) },
                        onOpenSoloist = { sId -> viewModel.navigateTo(AppScreen.SoloistDetail(sId)) },
                        onOpenMember = { mId -> viewModel.navigateTo(AppScreen.KpopMemberDetail(mId)) },
                        onCreateKpopGroup = { viewModel.openCreateKpopGroupSheet() },
                        onLoadLocalPhotos = { openLocalDeviceMedia() },
                        onLoadFolderFromFiles = { openLocalFolderFromFiles() },
                        onOpenHiddenVault = {
                          openVaultAfterUnlock = uiState.hasVaultPin && !uiState.isVaultUnlocked
                          viewModel.requestOpenHiddenVault()
                        },
                      )
                    }
                  }

                  // Minimal subtle swipe position dots — hidden until user swipes
                  AnimatedVisibility(
                    visible = showPagerDots,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                      .align(Alignment.BottomCenter)
                      .padding(bottom = 10.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      MainTab.entries.forEachIndexed { idx, _ ->
                        val selected = pagerState.currentPage == idx
                        val dotWidth by animateDpAsState(
                          targetValue = if (selected) 18.dp else 5.dp,
                          label = "pager_dot_width",
                        )
                        Box(
                          modifier = Modifier
                            .height(5.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(
                              if (selected) {
                                MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
                              } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                              }
                            )
                        )
                      }
                    }
                  }
                }
              }
              is AppScreen.KpopGroupDetail -> {
                val kGroup = library.kpopGroups.firstOrNull { it.id == screen.groupId }
                if (kGroup != null) {
                  KpopGroupDetailScreen(
                    group = kGroup,
                    allVisiblePhotos = library.allPhotos,
                    hasVaultPin = uiState.hasVaultPin,
                    isVaultUnlocked = uiState.isVaultUnlocked,
                    onRequestUnlockVault = {
                      openVaultAfterUnlock = false
                      viewModel.openPinDialog(PinDialogMode.Unlock)
                    },
                    onBack = { viewModel.navigateBack() },
                    onOpenMember = { mId -> viewModel.navigateTo(AppScreen.KpopMemberDetail(mId)) },
                    onOpenSubUnit = { uId -> viewModel.navigateTo(AppScreen.KpopSubUnitDetail(uId)) },
                    onOpenPhoto = { ids, idx, aId, isHidden ->
                      viewModel.navigateTo(
                        AppScreen.PhotoViewer(
                          photoIds = ids,
                          initialIndex = idx,
                          albumId = aId,
                          kpopGroupId = kGroup.id,
                          isHiddenContext = isHidden,
                        )
                      )
                    },
                    onImportToAlbum = { aId, markHidden ->
                      openLocalDeviceMedia(targetAlbumId = aId, markHidden = markHidden)
                    },
                    onMoveExistingToAlbum = { ids, aId, label ->
                      viewModel.movePhotosToAlbum(ids, aId, label)
                    },
                    onMovePhotosSheet = viewModel::openMovePhotosToAlbumSheet,
                    onAddMember = { stage, full, pos, accent, bias, birthday, mbti, nationality, notes ->
                      viewModel.addKpopMember(
                        groupId = kGroup.id,
                        stageName = stage,
                        fullName = full,
                        position = pos,
                        accentHex = accent,
                        isBias = bias,
                        birthday = birthday,
                        mbti = mbti,
                        nationality = nationality,
                        notes = notes,
                      )
                    },
                    onBatchAddMembers = { raw -> viewModel.batchAddKpopMembers(kGroup.id, raw) },
                    onToggleMemberBias = viewModel::toggleMemberBias,
                    onSetMemberCover = viewModel::setMemberAvatar,
                    onPickDeviceCoverForMember = { memberId ->
                      val targetAlbumId = kGroup.members.firstOrNull { it.id == memberId }?.albumId
                      openLocalDeviceMedia(
                        targetAlbumId = targetAlbumId,
                        onLoaded = { ids ->
                          ids.firstOrNull()?.let { viewModel.setMemberAvatar(memberId, it) }
                        },
                      )
                    },
                    onSetGroupCover = { photoId ->
                      viewModel.setKpopGroupCover(kGroup.id, photoId)
                    },
                    onPickDeviceGroupCover = {
                      openLocalDeviceMedia(
                        targetAlbumId = kGroup.teamAlbumId,
                        onLoaded = { ids ->
                          ids.firstOrNull()?.let { viewModel.setKpopGroupCover(kGroup.id, it) }
                        },
                      )
                    },
                    onCreateSubUnit = { name, accent, memberIds ->
                      viewModel.createKpopSubUnit(kGroup.id, name, accent, memberIds)
                    },
                    onUpdateGroup = { name, fandom, agency, accent ->
                      viewModel.updateKpopGroup(kGroup.id, name, fandom, agency, accent)
                    },
                    onDeleteGroup = { viewModel.deleteKpopGroup(kGroup.id, navigateBackAfter = true) },
                    onSetPhotosHidden = viewModel::setPhotosHidden,
                    onReorderMembers = viewModel::reorderKpopMembers,
                  )
                } else {
                  LaunchedEffect(screen.groupId) { viewModel.navigateBack() }
                }
              }
              is AppScreen.SoloistDetail -> {
                val soloist = library.soloists.firstOrNull { it.id == screen.soloistId }
                if (soloist != null) {
                  SoloistDetailScreen(
                    soloist = soloist,
                    allVisiblePhotos = library.allPhotos,
                    hasVaultPin = uiState.hasVaultPin,
                    isVaultUnlocked = uiState.isVaultUnlocked,
                    onRequestUnlockVault = {
                      openVaultAfterUnlock = false
                      viewModel.openPinDialog(PinDialogMode.Unlock)
                    },
                    onBack = { viewModel.navigateBack() },
                    onOpenPhoto = { ids, idx, aId, isHidden ->
                      viewModel.navigateTo(
                        AppScreen.PhotoViewer(
                          photoIds = ids,
                          initialIndex = idx,
                          albumId = aId,
                          kpopGroupId = soloist.id,
                          isHiddenContext = isHidden,
                        )
                      )
                    },
                    onImportToAlbum = { aId, markHidden ->
                      openLocalDeviceMedia(targetAlbumId = aId, markHidden = markHidden)
                    },
                    onLoadFolderToAlbum = { aId, markHidden ->
                      openLocalFolderFromFiles(targetAlbumId = aId, markHidden = markHidden)
                    },
                    onMovePhotosSheet = viewModel::openMovePhotosToAlbumSheet,
                    onSetBannerCover = { photoId ->
                      viewModel.setKpopGroupCover(soloist.id, photoId)
                    },
                    onPickDeviceBannerCover = {
                      openLocalDeviceMedia(
                        targetAlbumId = soloist.teamAlbumId,
                        onLoaded = { ids ->
                          ids.firstOrNull()?.let { viewModel.setKpopGroupCover(soloist.id, it) }
                        },
                      )
                    },
                    onUpdateSoloist = { stage, full, fandom, agency, birthday, mbti, nationality, notes ->
                      viewModel.updateSoloist(
                        soloistId = soloist.id,
                        stageName = stage,
                        fullName = full,
                        fandomName = fandom,
                        agency = agency,
                        birthday = birthday,
                        mbti = mbti,
                        nationality = nationality,
                        notes = notes,
                      )
                    },
                    onDeleteSoloist = { viewModel.deleteSoloist(soloist.id, navigateBackAfter = true) },
                    onSetPhotosHidden = viewModel::setPhotosHidden,
                  )
                } else {
                  LaunchedEffect(screen.soloistId) { viewModel.navigateBack() }
                }
              }
              is AppScreen.KpopMemberDetail -> {
                val member = library.kpopGroups.flatMap { it.members }.firstOrNull { it.id == screen.memberId }
                if (member != null) {
                  KpopMemberDetailScreen(
                    member = member,
                    allVisiblePhotos = library.allPhotos,
                    hasVaultPin = uiState.hasVaultPin,
                    isVaultUnlocked = uiState.isVaultUnlocked,
                    onRequestUnlockVault = {
                      openVaultAfterUnlock = false
                      viewModel.openPinDialog(PinDialogMode.Unlock)
                    },
                    onBack = { viewModel.navigateBack() },
                    onOpenPhoto = { ids, idx, aId, isHidden ->
                      viewModel.navigateTo(
                        AppScreen.PhotoViewer(
                          photoIds = ids,
                          initialIndex = idx,
                          albumId = aId,
                          kpopGroupId = member.groupId,
                          kpopMemberId = member.id,
                          isHiddenContext = isHidden,
                        )
                      )
                    },
                    onImportToAlbum = { markHidden ->
                      openLocalDeviceMedia(targetAlbumId = member.albumId, markHidden = markHidden)
                    },
                    onMoveExistingHere = { ids ->
                      member.albumId?.let { aId ->
                        viewModel.movePhotosToAlbum(ids, aId, member.stageName)
                      }
                    },
                    onMovePhotosSheet = viewModel::openMovePhotosToAlbumSheet,
                    onToggleBias = { viewModel.toggleMemberBias(member.id) },
                    onSetCoverPhoto = { photoId -> viewModel.setMemberAvatar(member.id, photoId) },
                    onPickDeviceCover = {
                      openLocalDeviceMedia(
                        targetAlbumId = member.albumId,
                        onLoaded = { ids ->
                          ids.firstOrNull()?.let { viewModel.setMemberAvatar(member.id, it) }
                        },
                      )
                    },
                    onUpdateMember = { stage, full, pos, accent, bias, birthday, mbti, nationality, notes ->
                      viewModel.updateKpopMember(
                        memberId = member.id,
                        stageName = stage,
                        fullName = full,
                        position = pos,
                        accentHex = accent,
                        isBias = bias,
                        birthday = birthday,
                        mbti = mbti,
                        nationality = nationality,
                        notes = notes,
                      )
                    },
                    onDeleteMember = { viewModel.deleteKpopMember(member.id, navigateBackAfter = true) },
                    onSetPhotosHidden = viewModel::setPhotosHidden,
                  )
                } else {
                  LaunchedEffect(screen.memberId) { viewModel.navigateBack() }
                }
              }
              is AppScreen.KpopSubUnitDetail -> {
                val pair = library.kpopGroups.firstNotNullOfOrNull { g ->
                  g.subUnits.firstOrNull { it.id == screen.subUnitId }?.let { g to it }
                }
                if (pair != null) {
                  val (parentGroup, subUnit) = pair
                  KpopSubUnitDetailScreen(
                    subUnit = subUnit,
                    groupMembers = parentGroup.members,
                    allVisiblePhotos = library.allPhotos,
                    hasVaultPin = uiState.hasVaultPin,
                    isVaultUnlocked = uiState.isVaultUnlocked,
                    onRequestUnlockVault = {
                      openVaultAfterUnlock = false
                      viewModel.openPinDialog(PinDialogMode.Unlock)
                    },
                    onBack = { viewModel.navigateBack() },
                    onOpenPhoto = { ids, idx, aId, isHidden ->
                      viewModel.navigateTo(
                        AppScreen.PhotoViewer(
                          photoIds = ids,
                          initialIndex = idx,
                          albumId = aId,
                          kpopGroupId = parentGroup.id,
                          isHiddenContext = isHidden,
                        )
                      )
                    },
                    onImportToAlbum = { markHidden ->
                      openLocalDeviceMedia(targetAlbumId = subUnit.albumId, markHidden = markHidden)
                    },
                    onMoveExistingHere = { ids ->
                      subUnit.albumId?.let { aId ->
                        viewModel.movePhotosToAlbum(ids, aId, subUnit.name)
                      }
                    },
                    onMovePhotosSheet = viewModel::openMovePhotosToAlbumSheet,
                    onUpdateSubUnit = { name, accent, memberIds ->
                      viewModel.updateKpopSubUnit(subUnit.id, name, accent, memberIds)
                    },
                    onDeleteSubUnit = { viewModel.deleteKpopSubUnit(subUnit.id, navigateBackAfter = true) },
                    onSetPhotosHidden = viewModel::setPhotosHidden,
                  )
                } else {
                  LaunchedEffect(screen.subUnitId) { viewModel.navigateBack() }
                }
              }
              is AppScreen.HiddenVault -> HiddenVaultScreen(
                library = library,
                hasVaultPin = uiState.hasVaultPin,
                isVaultUnlocked = uiState.isVaultUnlocked,
                onRequestUnlock = {
                  openVaultAfterUnlock = false
                  viewModel.openPinDialog(PinDialogMode.Unlock)
                },
                onSetPin = { viewModel.openPinDialog(PinDialogMode.SetPin) },
                onRemovePin = { viewModel.openPinDialog(PinDialogMode.RemovePin) },
                onLockNow = viewModel::lockVault,
                onBack = { viewModel.navigateBack() },
                onImportHidden = { openLocalDeviceMedia(markHidden = true) },
                onOpenPhoto = { ids, idx ->
                  viewModel.navigateTo(AppScreen.PhotoViewer(ids, idx, isHiddenContext = true))
                },
                onUnhide = { ids -> viewModel.setPhotosHidden(ids, false) },
                onMoveToAlbum = viewModel::openMovePhotosToAlbumSheet,
              )
              is AppScreen.GroupDetail,
              is AppScreen.AlbumDetail,
              is AppScreen.PhotoViewer -> Unit
            }
          }
        }
      }
    }
  }

  uiState.movePhotoIdsToAlbum?.let { photoIds ->
    val suppressSnackbar = uiState.currentScreen is AppScreen.Home && uiState.activeTab == MainTab.ORGANIZE
    MovePhotosToAlbumSheet(
      photoCount = photoIds.size,
      kpopGroups = library.kpopGroups,
      regularAlbums = emptyList(),
      soloists = library.soloists,
      onDismiss = viewModel::closeMovePhotosToAlbumSheet,
      onMoveToAlbum = { aId, label, hideOnMove ->
        viewModel.movePhotosToAlbum(
          photoIds = photoIds,
          targetAlbumId = aId,
          albumLabel = label,
          markHidden = if (hideOnMove) true else null,
          silent = suppressSnackbar,
        )
      },
      onCreateNewAlbum = { viewModel.openCreateKpopGroupSheet() },
      onCreateKpopGroup = { viewModel.openCreateKpopGroupSheet() },
    )
  }

  if (uiState.showCreateKpopGroupSheet) {
    CreateKpopGroupSheet(
      onDismiss = viewModel::closeCreateKpopGroupSheet,
      onCreate = { name, fandom, agency, accent, rawMembers ->
        viewModel.createKpopGroup(name, fandom, agency, accent, rawMembers)
        viewModel.closeCreateKpopGroupSheet()
      },
    )
  }

  if (uiState.showCreateSoloistSheet) {
    CreateSoloistSheet(
      onDismiss = viewModel::closeCreateSoloistSheet,
      onCreate = { stage, full, fandom, agency, birthday, mbti, nationality, notes ->
        viewModel.createSoloist(stage, full, fandom, agency, birthday, mbti, nationality, notes)
      },
    )
  }

  uiState.pinDialogMode?.let { mode ->
    VaultPinDialog(
      mode = mode,
      errorMessage = uiState.pinError,
      onDismiss = {
        openVaultAfterUnlock = false
        viewModel.dismissPinDialog()
      },
      onSubmit = { pin ->
        viewModel.submitVaultPin(pin, openVaultOnUnlock = openVaultAfterUnlock)
        if (mode != PinDialogMode.Unlock || viewModel.uiState.value.pinError == null) {
          openVaultAfterUnlock = false
        }
      },
    )
  }
}
