package com.example.data

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.room.withTransaction
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class FolderImportResult(
  val addedIds: List<Long>,
  val skippedDuplicates: Int,
)

class GalleryRepository(
  private val database: FolioDatabase,
  private val dao: GalleryDao = database.galleryDao(),
) {

  private data class CoreGalleryData(
    val groups: List<AlbumGroupEntity>,
    val albums: List<AlbumEntity>,
    val photos: List<PhotoEntity>,
    val crossRefs: List<AlbumPhotoCrossRef>,
    val history: List<MergeHistoryEntity>,
  )

  private data class KpopRawData(
    val groups: List<KpopGroupEntity>,
    val members: List<KpopMemberEntity>,
    val subUnits: List<KpopSubUnitEntity>,
  )

  val libraryState: Flow<GalleryLibraryState> = combine(
    combine(
      dao.observeGroups(),
      dao.observeAlbums(),
      dao.observePhotos(),
      dao.observeCrossRefs(),
      dao.observeMergeHistory(),
    ) { groups, albums, photos, crossRefs, history ->
      CoreGalleryData(groups, albums, photos, crossRefs, history)
    },
    combine(
      dao.observeKpopGroups(),
      dao.observeKpopMembers(),
      dao.observeKpopSubUnits(),
    ) { kGroups, kMembers, kSubUnits ->
      KpopRawData(kGroups, kMembers, kSubUnits)
    },
  ) { core, kpopRaw ->
    val visiblePhotos = core.photos.filterNot { it.isHidden }
    val hiddenPhotos = core.photos.filter { it.isHidden }
    val allPhotosById = core.photos.associateBy { it.id }
    val visiblePhotosById = visiblePhotos.associateBy { it.id }
    val groupNameById = core.groups.associate { it.id to it.name }
    val photoIdsByAlbum = core.crossRefs.groupBy({ it.albumId }, { it.photoId })
    val kpopAlbumIds = core.albums.filter { it.kpopGroupId != null }.map { it.id }.toSet()
    val assignedKpopPhotoIds = core.crossRefs
      .filter { it.albumId in kpopAlbumIds }
      .map { it.photoId }
      .toSet()

    // Regular albums exclude K-pop internal member/team/subunit albums
    val regularAlbums = core.albums.filter { it.kpopGroupId == null }
    val albumSummaries = regularAlbums.map { album ->
      val albumPhotos = photoIdsByAlbum[album.id]
        .orEmpty()
        .mapNotNull { visiblePhotosById[it] }
        .sortedByDescending { it.dateTaken }
      val cover = album.coverPhotoId?.let { visiblePhotosById[it] } ?: albumPhotos.firstOrNull()
      AlbumSummary(
        album = album,
        photos = albumPhotos,
        coverPhoto = cover,
        groupName = album.groupId?.let { groupNameById[it] },
      )
    }

    val albumsByGroup = albumSummaries.groupBy { it.album.groupId }
    val groupSummaries = core.groups.map { group ->
      AlbumGroupSummary(
        group = group,
        albums = albumsByGroup[group.id].orEmpty(),
      )
    }
    val standalone = albumsByGroup[null].orEmpty()
    val unsorted = visiblePhotos.filter { it.id !in assignedKpopPhotoIds }

    val albumsById = core.albums.associateBy { it.id }
    val kpopGroupSummaries = kpopRaw.groups.map { kGroup ->
      val teamPhotosAll = kGroup.teamAlbumId
        ?.let { photoIdsByAlbum[it].orEmpty().mapNotNull { pid -> allPhotosById[pid] } }
        .orEmpty()
        .sortedByDescending { it.dateTaken }
      val teamVisible = teamPhotosAll.filterNot { it.isHidden }
      val teamHidden = teamPhotosAll.filter { it.isHidden }

      val membersForGroup = kpopRaw.members.filter { it.groupId == kGroup.id }.map { member ->
        val mAll = member.albumId
          ?.let { photoIdsByAlbum[it].orEmpty().mapNotNull { pid -> allPhotosById[pid] } }
          .orEmpty()
          .sortedByDescending { it.dateTaken }
        val mVisible = mAll.filterNot { it.isHidden }
        val mHidden = mAll.filter { it.isHidden }
        val avatar = member.avatarPhotoId?.let { allPhotosById[it] } ?: mVisible.firstOrNull()
        KpopMemberSummary(
          member = member,
          groupName = kGroup.name,
          albumId = member.albumId,
          avatarPhoto = avatar,
          visiblePhotos = mVisible,
          hiddenPhotos = mHidden,
        )
      }
      val memberNamesById = membersForGroup.associate { it.id to it.stageName }

      val subUnitsForGroup = kpopRaw.subUnits.filter { it.groupId == kGroup.id }.map { unit ->
        val uAll = unit.albumId
          ?.let { photoIdsByAlbum[it].orEmpty().mapNotNull { pid -> allPhotosById[pid] } }
          .orEmpty()
          .sortedByDescending { it.dateTaken }
        val uVisible = uAll.filterNot { it.isHidden }
        val uHidden = uAll.filter { it.isHidden }
        val linkedNames = unit.memberIdsCsv
          .split(",")
          .mapNotNull { it.trim().toLongOrNull() }
          .mapNotNull { memberNamesById[it] }
        val unitCover = unit.albumId?.let { albumsById[it]?.coverPhotoId }?.let { visiblePhotosById[it] }
          ?: uVisible.firstOrNull()
        KpopSubUnitSummary(
          subUnit = unit,
          groupName = kGroup.name,
          albumId = unit.albumId,
          memberNames = linkedNames,
          coverPhoto = unitCover,
          visiblePhotos = uVisible,
          hiddenPhotos = uHidden,
        )
      }

      val allGroupVisible = (teamVisible + subUnitsForGroup.flatMap { it.visiblePhotos } + membersForGroup.flatMap { it.visiblePhotos })
        .distinctBy { it.id }
        .sortedByDescending { it.dateTaken }
      val allGroupHidden = (teamHidden + subUnitsForGroup.flatMap { it.hiddenPhotos } + membersForGroup.flatMap { it.hiddenPhotos })
        .distinctBy { it.id }
        .sortedByDescending { it.dateTaken }
      val cover = kGroup.coverPhotoId?.let { visiblePhotosById[it] }
        ?: allGroupVisible.firstOrNull()

      KpopGroupSummary(
        group = kGroup,
        teamAlbumId = kGroup.teamAlbumId,
        teamVisiblePhotos = teamVisible,
        teamHiddenPhotos = teamHidden,
        subUnits = subUnitsForGroup,
        members = membersForGroup,
        coverPhoto = cover,
        allVisiblePhotos = allGroupVisible,
        allHiddenPhotos = allGroupHidden,
      )
    }

    val groupsOnly = kpopGroupSummaries.filterNot { it.group.isSoloist }
    val soloistsOnly = kpopGroupSummaries.filter { it.group.isSoloist }
    val suggestions = computeMergeSuggestions(groupSummaries, albumSummaries)

    GalleryLibraryState(
      groups = groupSummaries,
      allAlbums = albumSummaries,
      standaloneAlbums = standalone,
      allPhotos = visiblePhotos,
      unsortedPhotos = unsorted,
      hiddenPhotos = hiddenPhotos,
      kpopGroups = groupsOnly,
      soloists = soloistsOnly,
      suggestions = suggestions,
      mergeHistory = core.history,
    )
  }

  suspend fun createAlbum(
    name: String,
    accentHex: String,
    categoryTag: String,
    groupId: Long?,
    newGroupName: String?,
    photoIds: List<Long>,
  ): Long = database.withTransaction {
    val resolvedGroupId = when {
      !newGroupName.isNullOrBlank() -> dao.insertGroup(
        AlbumGroupEntity(
          name = newGroupName.trim(),
          accentHex = accentHex,
          sortOrder = dao.getGroupsSnapshot().size,
        )
      )
      else -> groupId
    }
    val albumId = dao.insertAlbum(
      AlbumEntity(
        name = name.trim(),
        groupId = resolvedGroupId,
        accentHex = accentHex,
        coverPhotoId = null,
        categoryTag = categoryTag,
        sortOrder = dao.getAlbumsSnapshot().size,
      )
    )
    if (photoIds.isNotEmpty()) {
      val now = System.currentTimeMillis()
      dao.insertCrossRefs(photoIds.distinct().map { AlbumPhotoCrossRef(albumId, it, now) })
    }
    albumId
  }

  suspend fun renameAlbum(albumId: Long, newName: String, accentHex: String, categoryTag: String) {
    val existing = dao.getAlbumById(albumId) ?: return
    dao.updateAlbum(
      existing.copy(
        name = newName.trim().ifEmpty { existing.name },
        accentHex = accentHex,
        categoryTag = categoryTag,
      )
    )
  }

  suspend fun toggleAlbumPinned(albumId: Long) {
    val existing = dao.getAlbumById(albumId) ?: return
    dao.updateAlbum(existing.copy(isPinned = !existing.isPinned))
  }

  suspend fun setAlbumCover(albumId: Long, photoId: Long) {
    val existing = dao.getAlbumById(albumId) ?: return
    dao.updateAlbum(existing.copy(coverPhotoId = photoId))
  }

  suspend fun deleteAlbum(albumId: Long) {
    dao.deleteAlbumById(albumId)
  }

  suspend fun renameGroup(groupId: Long, newName: String, accentHex: String) {
    val existing = dao.getGroupById(groupId) ?: return
    dao.updateGroup(existing.copy(name = newName.trim().ifEmpty { existing.name }, accentHex = accentHex))
  }

  suspend fun createGroup(name: String, accentHex: String): Long {
    return dao.insertGroup(
      AlbumGroupEntity(
        name = name.trim(),
        accentHex = accentHex,
        sortOrder = dao.getGroupsSnapshot().size,
      )
    )
  }

  suspend fun toggleFavorite(photoId: Long) {
    val existing = dao.getPhotoById(photoId) ?: return
    dao.setFavorite(photoId, !existing.isFavorite)
  }

  suspend fun setFavorites(photoIds: List<Long>, favorite: Boolean) {
    photoIds.forEach { dao.setFavorite(it, favorite) }
  }

  suspend fun updatePhotoNote(photoId: Long, title: String, note: String) {
    val existing = dao.getPhotoById(photoId) ?: return
    dao.updatePhoto(existing.copy(title = title.trim().ifEmpty { existing.title }, note = note.trim()))
  }

  suspend fun addPhotosToAlbum(albumId: Long, photoIds: List<Long>) = database.withTransaction {
    if (photoIds.isEmpty()) return@withTransaction
    val distinct = photoIds.distinct()
    dao.removeAllAlbumRefsForPhotos(distinct)
    val now = System.currentTimeMillis()
    dao.insertCrossRefs(distinct.map { AlbumPhotoCrossRef(albumId, it, now) })
  }

  suspend fun removePhotosFromAlbum(albumId: Long, photoIds: List<Long>) {
    if (photoIds.isEmpty()) return
    dao.removePhotosFromAlbum(albumId, photoIds)
  }

  suspend fun deletePhotos(photoIds: List<Long>) {
    if (photoIds.isEmpty()) return
    dao.deletePhotosByIds(photoIds)
  }

  suspend fun backfillMissingContentHashes(context: Context) = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val missing = dao.getPhotosMissingHash()
    missing.forEach { photo ->
      val uriStr = photo.uriString ?: return@forEach
      val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return@forEach
      val hash = computeUriSha256(resolver, uri) ?: return@forEach
      dao.updatePhotoContentHash(photo.id, hash)
    }
  }

  private fun computeUriSha256(resolver: ContentResolver, uri: Uri): String? {
    return try {
      val digest = MessageDigest.getInstance("SHA-256")
      val buffer = ByteArray(32 * 1024)
      var totalRead = 0L
      resolver.openInputStream(uri)?.use { stream ->
        while (true) {
          val read = stream.read(buffer)
          if (read <= 0) break
          digest.update(buffer, 0, read)
          totalRead += read
        }
      } ?: return null
      if (totalRead == 0L) return null
      digest.digest().joinToString("") { "%02x".format(it) }
    } catch (_: Exception) {
      null
    }
  }

  suspend fun importDevicePhotos(
    context: Context,
    uris: List<Uri>,
    targetAlbumId: Long? = null,
    kpopGroupId: Long? = null,
    kpopMemberId: Long? = null,
    markHidden: Boolean = false,
  ): FolderImportResult = withContext(Dispatchers.IO) {
    if (uris.isEmpty()) return@withContext FolderImportResult(emptyList(), 0)
    val resolver = context.contentResolver
    val now = System.currentTimeMillis()
    val insertedIds = mutableListOf<Long>()
    val existingUris = dao.getExistingPhotoUris().toMutableSet()
    val existingHashes = dao.getExistingPhotoHashes().toMutableSet()
    var skippedDuplicates = 0
    val videoExts = setOf("mp4", "mkv", "mov", "webm", "3gp", "avi", "m4v")

    uris.forEachIndexed { index, uri ->
      try {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
      } catch (_: SecurityException) {
        // Picker grants temporary read access when persistable flag isn't offered by the provider
      } catch (_: Exception) {
        // Ignore gracefully
      }

      val uriStr = uri.toString()
      if (uriStr in existingUris) {
        skippedDuplicates++
        return@forEachIndexed
      }

      val contentHash = computeUriSha256(resolver, uri)
      if (contentHash != null && contentHash in existingHashes) {
        skippedDuplicates++
        return@forEachIndexed
      }

      var rawFileName: String? = null
      var displayName = "Photo ${index + 1}"
      var sizeLabel = "Device"
      try {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
          if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (nameIdx >= 0) {
              rawFileName = cursor.getString(nameIdx)
              rawFileName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }?.let {
                displayName = it.replace('_', ' ').replace('-', ' ').trim()
              }
            }
            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
              val bytes = cursor.getLong(sizeIdx)
              sizeLabel = formatFileSize(bytes)
            }
          }
        }
      } catch (_: Exception) {
        // Fallback label already set
      }

      val ext = rawFileName?.substringAfterLast('.', "")?.lowercase().orEmpty()
      val isVideo = try {
        resolver.getType(uri)?.startsWith("video/") == true || ext in videoExts
      } catch (_: Exception) {
        ext in videoExts
      }
      if (isVideo && displayName == "Photo ${index + 1}") {
        displayName = "Video ${index + 1}"
      }

      existingUris += uriStr
      if (contentHash != null) existingHashes += contentHash

      val id = dao.insertPhoto(
        PhotoEntity(
          uriString = uriStr,
          drawableResName = null,
          title = displayName,
          dateTaken = now - (index * 1000L),
          sizeLabel = sizeLabel,
          dimensionsLabel = if (isVideo) "Video" else "Original",
          isHidden = markHidden,
          kpopGroupId = kpopGroupId,
          kpopMemberId = kpopMemberId,
          contentHash = contentHash,
        )
      )
      insertedIds += id
    }

    if (targetAlbumId != null && insertedIds.isNotEmpty()) {
      addPhotosToAlbum(targetAlbumId, insertedIds)
    }
    FolderImportResult(insertedIds, skippedDuplicates)
  }

  suspend fun importDeviceFolder(
    context: Context,
    treeUri: Uri,
    targetAlbumId: Long? = null,
    markHidden: Boolean = false,
    maxDepth: Int = 6,
    maxItems: Int = 500,
  ): FolderImportResult = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    try {
      resolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (_: SecurityException) {
      // Some providers only grant session read access
    } catch (_: Exception) {
      // Ignore gracefully
    }

    val existingUris = dao.getExistingPhotoUris().toMutableSet()
    val discovered = mutableListOf<Triple<Uri, String, Pair<Long, Boolean>>>()
    var skippedDuplicates = 0

    val imageExts = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp")
    val videoExts = setOf("mp4", "mkv", "mov", "webm", "3gp", "avi", "m4v")

    val rootDocId = try {
      DocumentsContract.getTreeDocumentId(treeUri)
    } catch (_: Exception) {
      return@withContext FolderImportResult(emptyList(), 0)
    }

    val projection = arrayOf(
      DocumentsContract.Document.COLUMN_DOCUMENT_ID,
      DocumentsContract.Document.COLUMN_DISPLAY_NAME,
      DocumentsContract.Document.COLUMN_MIME_TYPE,
      DocumentsContract.Document.COLUMN_SIZE,
    )

    fun walk(parentDocId: String, depth: Int) {
      if (depth > maxDepth || discovered.size >= maxItems) return
      val childrenUri = try {
        DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
      } catch (_: Exception) {
        return
      }
      try {
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
          val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
          val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
          val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
          val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
          while (cursor.moveToNext() && discovered.size < maxItems) {
            if (idIdx < 0) continue
            val docId = cursor.getString(idIdx) ?: continue
            val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
            val rawName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
              walk(docId, depth + 1)
              continue
            }
            val ext = rawName.substringAfterLast('.', "").lowercase()
            val isVideo = mime.startsWith("video/") || ext in videoExts
            val isImage = mime.startsWith("image/") || ext in imageExts
            if (!isImage && !isVideo) continue

            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val uriStr = docUri.toString()
            if (uriStr in existingUris) {
              skippedDuplicates++
              continue
            }
            existingUris += uriStr
            val displayName = rawName.substringBeforeLast('.')
              .replace('_', ' ')
              .replace('-', ' ')
              .trim()
              .ifEmpty { if (isVideo) "Video ${discovered.size + 1}" else "Photo ${discovered.size + 1}" }
            val sizeBytes = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
            discovered += Triple(docUri, displayName, sizeBytes to isVideo)
          }
        }
      } catch (_: Exception) {
        // Skip unreadable folders cleanly
      }
    }

    walk(rootDocId, 0)

    if (discovered.isEmpty()) {
      return@withContext FolderImportResult(emptyList(), skippedDuplicates)
    }

    val existingHashes = dao.getExistingPhotoHashes().toMutableSet()
    val now = System.currentTimeMillis()
    val insertedIds = mutableListOf<Long>()
    discovered.forEachIndexed { index, (docUri, displayName, meta) ->
      val (sizeBytes, isVideo) = meta
      val contentHash = computeUriSha256(resolver, docUri)
      if (contentHash != null && contentHash in existingHashes) {
        skippedDuplicates++
        return@forEachIndexed
      }
      if (contentHash != null) existingHashes += contentHash
      val id = dao.insertPhoto(
        PhotoEntity(
          uriString = docUri.toString(),
          drawableResName = null,
          title = displayName,
          dateTaken = now - (index * 1000L),
          sizeLabel = if (sizeBytes > 0L) formatFileSize(sizeBytes) else "Device",
          dimensionsLabel = if (isVideo) "Video" else "Original",
          isHidden = markHidden,
          contentHash = contentHash,
        )
      )
      insertedIds += id
    }

    if (targetAlbumId != null && insertedIds.isNotEmpty()) {
      addPhotosToAlbum(targetAlbumId, insertedIds)
    }
    FolderImportResult(insertedIds, skippedDuplicates)
  }

  suspend fun backfillMissingKpopAlbums() = database.withTransaction {
    dao.getKpopGroupsSnapshot().forEach { group ->
      if (group.teamAlbumId == null) {
        val teamAlbumId = dao.insertAlbum(
          AlbumEntity(
            name = if (group.isSoloist) group.name else "${group.name} — Full Team",
            accentHex = group.accentHex,
            categoryTag = if (group.isSoloist) "Soloist" else "Full Team",
            kpopGroupId = group.id,
            kpopRole = "TEAM",
          )
        )
        dao.updateKpopGroup(group.copy(teamAlbumId = teamAlbumId))
      }
    }
    dao.getKpopMembersSnapshot().forEach { member ->
      if (member.albumId == null) {
        val albumId = dao.insertAlbum(
          AlbumEntity(
            name = member.stageName,
            accentHex = member.accentHex,
            categoryTag = "Member",
            kpopGroupId = member.groupId,
            kpopRole = "MEMBER",
          )
        )
        dao.updateKpopMember(member.copy(albumId = albumId))
      }
    }
  }

  /**
   * Moves photos exclusively into a destination album (regular album, full team album,
   * sub-unit album, or member album) so each photo lives in its own album.
   */
  suspend fun movePhotosToAlbum(
    photoIds: List<Long>,
    targetAlbumId: Long,
    markHidden: Boolean? = null,
  ) = database.withTransaction {
    if (photoIds.isEmpty()) return@withTransaction
    val distinct = photoIds.distinct()
    dao.removeAllAlbumRefsForPhotos(distinct)
    val now = System.currentTimeMillis()
    dao.insertCrossRefs(distinct.map { AlbumPhotoCrossRef(targetAlbumId, it, now) })
    if (markHidden != null) {
      dao.setPhotosHidden(distinct, markHidden)
    }
  }

  // K-pop Group, Full Team, Sub-Unit & Member Management (backed by real Albums)
  suspend fun createKpopGroup(
    name: String,
    fandomName: String,
    agency: String,
    accentHex: String,
    initialMemberNames: List<String> = emptyList(),
  ): Long = database.withTransaction {
    val cleanName = name.trim()
    val groupId = dao.insertKpopGroup(
      KpopGroupEntity(
        name = cleanName,
        fandomName = fandomName.trim(),
        agency = agency.trim(),
        accentHex = accentHex,
        sortOrder = dao.getKpopGroupCount(),
      )
    )
    // Auto-create the Full Team real album for this group
    val teamAlbumId = dao.insertAlbum(
      AlbumEntity(
        name = "$cleanName — Full Team",
        accentHex = accentHex,
        categoryTag = "Full Team",
        kpopGroupId = groupId,
        kpopRole = "TEAM",
      )
    )
    dao.updateKpopGroup(
      dao.getKpopGroupById(groupId)!!.copy(teamAlbumId = teamAlbumId)
    )

    val neutralColor = "#181B22"
    initialMemberNames
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .distinct()
      .forEachIndexed { idx, stageName ->
        val memberAlbumId = dao.insertAlbum(
          AlbumEntity(
            name = stageName,
            accentHex = neutralColor,
            categoryTag = "Member",
            kpopGroupId = groupId,
            kpopRole = "MEMBER",
          )
        )
        dao.insertKpopMember(
          KpopMemberEntity(
            groupId = groupId,
            stageName = stageName,
            position = "",
            accentHex = neutralColor,
            albumId = memberAlbumId,
            sortOrder = idx,
          )
        )
      }
    groupId
  }

  suspend fun updateKpopGroup(
    groupId: Long,
    name: String,
    fandomName: String,
    agency: String,
    accentHex: String,
  ) = database.withTransaction {
    val existing = dao.getKpopGroupById(groupId) ?: return@withTransaction
    val cleanName = name.trim().ifEmpty { existing.name }
    dao.updateKpopGroup(
      existing.copy(
        name = cleanName,
        fandomName = fandomName.trim(),
        agency = agency.trim(),
        accentHex = accentHex,
      )
    )
    existing.teamAlbumId?.let { aId ->
      dao.getAlbumById(aId)?.let { album ->
        dao.updateAlbum(album.copy(name = "$cleanName — Full Team", accentHex = accentHex))
      }
    }
  }

  suspend fun setKpopGroupCover(groupId: Long, photoId: Long?) {
    val existing = dao.getKpopGroupById(groupId) ?: return
    dao.updateKpopGroup(existing.copy(coverPhotoId = photoId))
  }

  suspend fun deleteKpopGroup(groupId: Long) = database.withTransaction {
    dao.deleteAlbumsByKpopGroup(groupId)
    dao.clearKpopGroupFromPhotos(groupId)
    dao.deleteKpopGroupById(groupId)
  }

  suspend fun createSoloist(
    stageName: String,
    fullName: String,
    fandomName: String,
    agency: String,
    birthday: String,
    mbti: String,
    nationality: String,
    notes: String,
    accentHex: String = "#181B22",
  ): Long = database.withTransaction {
    val cleanName = stageName.trim()
    val existingCount = dao.getKpopGroupsSnapshot().count { it.isSoloist }
    val soloistId = dao.insertKpopGroup(
      KpopGroupEntity(
        name = cleanName,
        fandomName = fandomName.trim(),
        agency = agency.trim(),
        accentHex = accentHex,
        sortOrder = existingCount,
        isSoloist = true,
        fullName = fullName.trim(),
        birthday = birthday.trim(),
        mbti = mbti.trim().uppercase(),
        nationality = nationality.trim(),
        notes = notes.trim(),
      )
    )
    val albumId = dao.insertAlbum(
      AlbumEntity(
        name = cleanName,
        accentHex = accentHex,
        categoryTag = "Soloist",
        kpopGroupId = soloistId,
        kpopRole = "TEAM",
      )
    )
    dao.updateKpopGroup(dao.getKpopGroupById(soloistId)!!.copy(teamAlbumId = albumId))
    soloistId
  }

  suspend fun updateSoloist(
    soloistId: Long,
    stageName: String,
    fullName: String,
    fandomName: String,
    agency: String,
    birthday: String,
    mbti: String,
    nationality: String,
    notes: String,
  ) = database.withTransaction {
    val existing = dao.getKpopGroupById(soloistId) ?: return@withTransaction
    val cleanName = stageName.trim().ifEmpty { existing.name }
    dao.updateKpopGroup(
      existing.copy(
        name = cleanName,
        fandomName = fandomName.trim(),
        agency = agency.trim(),
        fullName = fullName.trim(),
        birthday = birthday.trim(),
        mbti = mbti.trim().uppercase(),
        nationality = nationality.trim(),
        notes = notes.trim(),
      )
    )
    existing.teamAlbumId?.let { aId ->
      dao.getAlbumById(aId)?.let { album ->
        dao.updateAlbum(album.copy(name = cleanName, categoryTag = "Soloist"))
      }
    }
  }

  suspend fun addKpopMember(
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
  ): Long = database.withTransaction {
    val cleanStage = stageName.trim()
    val albumId = dao.insertAlbum(
      AlbumEntity(
        name = cleanStage,
        accentHex = accentHex,
        categoryTag = "Member",
        kpopGroupId = groupId,
        kpopRole = "MEMBER",
      )
    )
    dao.insertKpopMember(
      KpopMemberEntity(
        groupId = groupId,
        stageName = cleanStage,
        fullName = fullName.trim(),
        position = position.trim(),
        accentHex = accentHex,
        albumId = albumId,
        isBias = isBias,
        birthday = birthday.trim(),
        mbti = mbti.trim().uppercase(),
        nationality = nationality.trim(),
        notes = notes.trim(),
      )
    )
  }

  suspend fun batchAddKpopMembers(groupId: Long, rawNames: String) = database.withTransaction {
    val names = rawNames
      .split(",", "\n", ";")
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .distinct()
    if (names.isEmpty()) return@withTransaction
    val neutralColor = "#181B22"
    names.forEachIndexed { idx, stageName ->
      val albumId = dao.insertAlbum(
        AlbumEntity(
          name = stageName,
          accentHex = neutralColor,
          categoryTag = "Member",
          kpopGroupId = groupId,
          kpopRole = "MEMBER",
        )
      )
      dao.insertKpopMember(
        KpopMemberEntity(
          groupId = groupId,
          stageName = stageName,
          position = "",
          accentHex = neutralColor,
          albumId = albumId,
          sortOrder = idx + 100,
        )
      )
    }
  }

  suspend fun updateKpopMember(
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
  ) = database.withTransaction {
    val existing = dao.getKpopMemberById(memberId) ?: return@withTransaction
    val cleanStage = stageName.trim().ifEmpty { existing.stageName }
    dao.updateKpopMember(
      existing.copy(
        stageName = cleanStage,
        fullName = fullName.trim(),
        position = position.trim(),
        accentHex = accentHex,
        isBias = isBias,
        birthday = birthday.trim(),
        mbti = mbti.trim().uppercase(),
        nationality = nationality.trim(),
        notes = notes.trim(),
      )
    )
    existing.albumId?.let { aId ->
      dao.getAlbumById(aId)?.let { album ->
        dao.updateAlbum(album.copy(name = cleanStage, accentHex = accentHex))
      }
    }
  }

  suspend fun toggleMemberBias(memberId: Long) {
    val existing = dao.getKpopMemberById(memberId) ?: return
    dao.updateKpopMember(existing.copy(isBias = !existing.isBias))
  }

  suspend fun setMemberAvatar(memberId: Long, photoId: Long) {
    val existing = dao.getKpopMemberById(memberId) ?: return
    dao.updateKpopMember(existing.copy(avatarPhotoId = photoId))
  }

  suspend fun deleteKpopMember(memberId: Long) = database.withTransaction {
    val existing = dao.getKpopMemberById(memberId) ?: return@withTransaction
    existing.albumId?.let { dao.deleteAlbumById(it) }
    dao.deleteKpopMemberById(memberId)
  }

  suspend fun reorderKpopGroups(orderedGroupIds: List<Long>) = database.withTransaction {
    orderedGroupIds.forEachIndexed { index, groupId ->
      dao.updateKpopGroupSortOrder(groupId, index)
    }
  }

  suspend fun reorderKpopMembers(orderedMemberIds: List<Long>) = database.withTransaction {
    orderedMemberIds.forEachIndexed { index, memberId ->
      dao.updateKpopMemberSortOrder(memberId, index)
    }
  }

  // K-pop Sub-Units (each with its own real Album & Hidden section)
  suspend fun createKpopSubUnit(
    groupId: Long,
    name: String,
    accentHex: String,
    memberIds: List<Long>,
  ): Long = database.withTransaction {
    val cleanName = name.trim()
    val albumId = dao.insertAlbum(
      AlbumEntity(
        name = cleanName,
        accentHex = accentHex,
        categoryTag = "Sub-Unit",
        kpopGroupId = groupId,
        kpopRole = "SUBUNIT",
      )
    )
    dao.insertKpopSubUnit(
      KpopSubUnitEntity(
        groupId = groupId,
        name = cleanName,
        accentHex = accentHex,
        memberIdsCsv = memberIds.distinct().joinToString(","),
        albumId = albumId,
      )
    )
  }

  suspend fun updateKpopSubUnit(
    subUnitId: Long,
    name: String,
    accentHex: String,
    memberIds: List<Long>,
  ) = database.withTransaction {
    val existing = dao.getKpopSubUnitById(subUnitId) ?: return@withTransaction
    val cleanName = name.trim().ifEmpty { existing.name }
    dao.updateKpopSubUnit(
      existing.copy(
        name = cleanName,
        accentHex = accentHex,
        memberIdsCsv = memberIds.distinct().joinToString(","),
      )
    )
    existing.albumId?.let { aId ->
      dao.getAlbumById(aId)?.let { album ->
        dao.updateAlbum(album.copy(name = cleanName, accentHex = accentHex))
      }
    }
  }

  suspend fun deleteKpopSubUnit(subUnitId: Long) = database.withTransaction {
    val existing = dao.getKpopSubUnitById(subUnitId) ?: return@withTransaction
    existing.albumId?.let { dao.deleteAlbumById(it) }
    dao.deleteKpopSubUnitById(subUnitId)
  }

  suspend fun setPhotosHidden(photoIds: List<Long>, hidden: Boolean) {
    if (photoIds.isEmpty()) return
    dao.setPhotosHidden(photoIds, hidden)
  }

  suspend fun assignPhotosToKpop(photoIds: List<Long>, groupId: Long?, memberId: Long?) {
    if (photoIds.isEmpty()) return
    dao.assignPhotosToKpop(photoIds, groupId, memberId)
  }

  /**
   * Seamless Group Merge: wraps selected albums (and all albums inside any selected groups)
   * into a single unified Album Group, keeping sub-albums neatly browsable inside.
   */
  suspend fun combineIntoGroup(
    albumIds: List<Long>,
    sourceGroupIds: List<Long>,
    groupName: String,
    accentHex: String,
  ): Long? = database.withTransaction {
    val allGroups = dao.getGroupsSnapshot()
    val allAlbums = dao.getAlbumsSnapshot()
    val affectedAlbumIds = buildSet {
      addAll(albumIds)
      allAlbums.filter { it.groupId in sourceGroupIds }.forEach { add(it.id) }
    }.toList()

    if (affectedAlbumIds.isEmpty()) return@withTransaction null

    val snapshot = captureSnapshot()
    val newGroupId = dao.insertGroup(
      AlbumGroupEntity(
        name = groupName.trim().ifEmpty { "New Group" },
        accentHex = accentHex,
        sortOrder = allGroups.size,
      )
    )
    dao.updateAlbumsGroup(affectedAlbumIds, newGroupId)

    // Remove now-empty source groups cleanly
    sourceGroupIds.forEach { oldGroupId ->
      if (oldGroupId != newGroupId) {
        dao.deleteGroupById(oldGroupId)
      }
    }

    val summary = "Grouped ${affectedAlbumIds.size} albums into \"${groupName.trim()}\""
    val historyId = dao.insertMergeHistory(
      MergeHistoryEntity(
        actionType = if (sourceGroupIds.isNotEmpty()) MergeActionType.GROUP_MERGE.name else MergeActionType.GROUP_CREATE.name,
        summary = summary,
        snapshotJson = snapshot,
      )
    )
    historyId
  }

  /**
   * Quick single-album move into an existing group (or null for standalone top-level).
   */
  suspend fun moveAlbumToGroup(albumId: Long, targetGroupId: Long?): Long? = database.withTransaction {
    val album = dao.getAlbumById(albumId) ?: return@withTransaction null
    if (album.groupId == targetGroupId) return@withTransaction null
    val snapshot = captureSnapshot()
    val targetGroupName = targetGroupId?.let { dao.getGroupById(it)?.name }
    dao.updateAlbum(album.copy(groupId = targetGroupId))
    val summary = if (targetGroupName != null) {
      "Moved \"${album.name}\" into \"$targetGroupName\""
    } else {
      "Moved \"${album.name}\" out to standalone"
    }
    dao.insertMergeHistory(
      MergeHistoryEntity(
        actionType = MergeActionType.GROUP_MOVE.name,
        summary = summary,
        snapshotJson = snapshot,
      )
    )
  }

  /**
   * Flatten & Merge: combines photos from multiple albums (and any selected groups)
   * into one unified album with automatic photo deduplication.
   */
  suspend fun flattenMergeAlbums(
    albumIds: List<Long>,
    sourceGroupIds: List<Long>,
    targetName: String,
    accentHex: String,
    categoryTag: String = "Collection",
    targetGroupId: Long? = null,
  ): Pair<Long, Long>? = database.withTransaction {
    val allAlbums = dao.getAlbumsSnapshot()
    val allRefs = dao.getCrossRefsSnapshot()
    val affectedAlbumIds = buildSet {
      addAll(albumIds)
      allAlbums.filter { it.groupId in sourceGroupIds }.forEach { add(it.id) }
    }.toList()

    if (affectedAlbumIds.size < 2 && sourceGroupIds.isEmpty()) return@withTransaction null

    val snapshot = captureSnapshot()
    val uniquePhotoIds = allRefs
      .filter { it.albumId in affectedAlbumIds }
      .map { it.photoId }
      .distinct()
    val duplicateCount = allRefs.count { it.albumId in affectedAlbumIds } - uniquePhotoIds.size

    val preferredCover = allAlbums
      .firstOrNull { it.id in affectedAlbumIds && it.coverPhotoId != null }
      ?.coverPhotoId
      ?: uniquePhotoIds.firstOrNull()

    val resolvedGroupId = targetGroupId ?: allAlbums
      .filter { it.id in affectedAlbumIds && it.groupId !in sourceGroupIds }
      .mapNotNull { it.groupId }
      .distinct()
      .singleOrNull()

    val mergedAlbumId = dao.insertAlbum(
      AlbumEntity(
        name = targetName.trim().ifEmpty { "Merged Album" },
        groupId = resolvedGroupId,
        accentHex = accentHex,
        coverPhotoId = preferredCover,
        categoryTag = categoryTag,
        isPinned = allAlbums.any { it.id in affectedAlbumIds && it.isPinned },
        sortOrder = 0,
      )
    )
    if (uniquePhotoIds.isNotEmpty()) {
      val now = System.currentTimeMillis()
      dao.insertCrossRefs(uniquePhotoIds.map { AlbumPhotoCrossRef(mergedAlbumId, it, now) })
    }

    affectedAlbumIds.forEach { dao.deleteAlbumById(it) }
    sourceGroupIds.forEach { dao.deleteGroupById(it) }

    val dupLabel = if (duplicateCount > 0) " ($duplicateCount duplicates skipped)" else ""
    val historyId = dao.insertMergeHistory(
      MergeHistoryEntity(
        actionType = MergeActionType.FLATTEN_MERGE.name,
        summary = "Merged ${affectedAlbumIds.size} albums into \"${targetName.trim()}\"$dupLabel",
        snapshotJson = snapshot,
      )
    )
    mergedAlbumId to historyId
  }

  /**
   * Releases all albums inside a group back to standalone level.
   */
  suspend fun ungroup(groupId: Long): Long? = database.withTransaction {
    val group = dao.getGroupById(groupId) ?: return@withTransaction null
    val snapshot = captureSnapshot()
    val childCount = dao.getAlbumsSnapshot().count { it.groupId == groupId }
    dao.clearGroupFromAlbums(groupId)
    dao.deleteGroupById(groupId)
    dao.insertMergeHistory(
      MergeHistoryEntity(
        actionType = MergeActionType.UNGROUP.name,
        summary = "Ungrouped \"${group.name}\" ($childCount albums released)",
        snapshotJson = snapshot,
      )
    )
  }

  /**
   * Restores album groups, albums, and album-photo links from a reversible merge snapshot.
   */
  suspend fun undoMerge(historyId: Long): Boolean = database.withTransaction {
    val entry = dao.getMergeHistoryById(historyId) ?: return@withTransaction false
    if (entry.isUndone) return@withTransaction false
    restoreSnapshot(entry.snapshotJson)
    dao.markMergeHistoryUndone(historyId, true)
    true
  }

  private suspend fun captureSnapshot(): String {
    val groups = dao.getGroupsSnapshot()
    val albums = dao.getAlbumsSnapshot()
    val refs = dao.getCrossRefsSnapshot()

    val root = JSONObject()
    val groupsArray = JSONArray()
    groups.forEach { g ->
      groupsArray.put(
        JSONObject()
          .put("id", g.id)
          .put("name", g.name)
          .put("accentHex", g.accentHex)
          .put("createdAt", g.createdAt)
          .put("sortOrder", g.sortOrder)
      )
    }

    val albumsArray = JSONArray()
    albums.forEach { a ->
      albumsArray.put(
        JSONObject()
          .put("id", a.id)
          .put("name", a.name)
          .put("groupId", a.groupId ?: JSONObject.NULL)
          .put("accentHex", a.accentHex)
          .put("coverPhotoId", a.coverPhotoId ?: JSONObject.NULL)
          .put("categoryTag", a.categoryTag)
          .put("isPinned", a.isPinned)
          .put("createdAt", a.createdAt)
          .put("sortOrder", a.sortOrder)
      )
    }

    val refsArray = JSONArray()
    refs.forEach { r ->
      refsArray.put(
        JSONObject()
          .put("albumId", r.albumId)
          .put("photoId", r.photoId)
          .put("addedAt", r.addedAt)
      )
    }

    return root
      .put("groups", groupsArray)
      .put("albums", albumsArray)
      .put("refs", refsArray)
      .toString()
  }

  private suspend fun restoreSnapshot(snapshotJson: String) {
    val root = JSONObject(snapshotJson)
    val groupsArray = root.getJSONArray("groups")
    val albumsArray = root.getJSONArray("albums")
    val refsArray = root.getJSONArray("refs")

    // Wipe current structure cleanly (photos themselves remain completely safe)
    dao.getAlbumsSnapshot().forEach { dao.deleteAlbumById(it.id) }
    dao.getGroupsSnapshot().forEach { dao.deleteGroupById(it.id) }

    val restoredGroups = mutableListOf<AlbumGroupEntity>()
    for (i in 0 until groupsArray.length()) {
      val o = groupsArray.getJSONObject(i)
      restoredGroups += AlbumGroupEntity(
        id = o.getLong("id"),
        name = o.getString("name"),
        accentHex = o.optString("accentHex", "#2563EB"),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        sortOrder = o.optInt("sortOrder", i),
      )
    }
    restoredGroups.forEach { dao.insertGroup(it) }

    val existingPhotoIds = mutableSetOf<Long>()
    for (i in 0 until albumsArray.length()) {
      val o = albumsArray.getJSONObject(i)
      val groupIdVal = if (o.isNull("groupId")) null else o.getLong("groupId")
      val coverVal = if (o.isNull("coverPhotoId")) null else o.getLong("coverPhotoId")
      val safeCover = coverVal?.takeIf { dao.getPhotoById(it) != null }
      if (safeCover != null) existingPhotoIds += safeCover
      dao.insertAlbum(
        AlbumEntity(
          id = o.getLong("id"),
          name = o.getString("name"),
          groupId = groupIdVal,
          accentHex = o.optString("accentHex", "#2563EB"),
          coverPhotoId = safeCover,
          categoryTag = o.optString("categoryTag", "Collection"),
          isPinned = o.optBoolean("isPinned", false),
          createdAt = o.optLong("createdAt", System.currentTimeMillis()),
          sortOrder = o.optInt("sortOrder", i),
        )
      )
    }

    val validRefs = mutableListOf<AlbumPhotoCrossRef>()
    for (i in 0 until refsArray.length()) {
      val o = refsArray.getJSONObject(i)
      val pId = o.getLong("photoId")
      if (pId in existingPhotoIds || dao.getPhotoById(pId) != null) {
        existingPhotoIds += pId
        validRefs += AlbumPhotoCrossRef(
          albumId = o.getLong("albumId"),
          photoId = pId,
          addedAt = o.optLong("addedAt", System.currentTimeMillis()),
        )
      }
    }
    if (validRefs.isNotEmpty()) {
      dao.insertCrossRefs(validRefs)
    }
  }

  private fun computeMergeSuggestions(
    groups: List<AlbumGroupSummary>,
    albums: List<AlbumSummary>,
  ): List<MergeSuggestion> {
    val suggestions = mutableListOf<MergeSuggestion>()
    val usedAlbumPairs = mutableSetOf<String>()

    // 1. Overlapping photos across standalone/different albums
    for (i in albums.indices) {
      for (j in i + 1 until albums.size) {
        val a = albums[i]
        val b = albums[j]
        if (a.album.groupId != null && a.album.groupId == b.album.groupId) continue
        val overlap = a.photos.map { it.id }.intersect(b.photos.map { it.id }.toSet())
        if (overlap.isNotEmpty()) {
          val key = "${a.id}-${b.id}"
          usedAlbumPairs += key
          val preview = (a.photos + b.photos).distinctBy { it.id }.take(4)
          val sameCategory = a.album.categoryTag == b.album.categoryTag
          val suggestedName = if (sameCategory) "${a.album.categoryTag} Collection" else "${a.name} & ${b.name}"
          suggestions += MergeSuggestion(
            id = "overlap_$key",
            title = "Combine ${a.name} + ${b.name}",
            reason = "${overlap.size} shared ${if (overlap.size == 1) "photo" else "photos"} detected" +
              if (sameCategory) " · Both tagged ${a.album.categoryTag}" else "",
            recommendedAction = if (sameCategory) MergeActionType.FLATTEN_MERGE else MergeActionType.GROUP_CREATE,
            targetName = suggestedName,
            accentHex = a.accentHex,
            albumIds = listOf(a.id, b.id),
            previewPhotos = preview,
            duplicateCount = overlap.size,
          )
        }
      }
    }

    // 2. Small standalone albums (<= 2 photos) that can be grouped cleanly
    val smallStandalone = albums.filter { it.album.groupId == null && it.photoCount <= 2 }
    if (smallStandalone.size >= 2) {
      val candidate = smallStandalone.take(3)
      val candidateIds = candidate.map { it.id }
      val pairAlreadySuggested = usedAlbumPairs.any { key ->
        val (id1, id2) = key.split("-").map { it.toLong() }
        id1 in candidateIds && id2 in candidateIds
      }
      if (!pairAlreadySuggested || smallStandalone.size >= 3) {
        suggestions += MergeSuggestion(
          id = "tidy_small_${candidateIds.joinToString("_")}",
          title = "Tidy ${candidate.size} compact albums",
          reason = "Group ${candidate.joinToString(", ") { it.name }} into one clean folder",
          recommendedAction = MergeActionType.GROUP_CREATE,
          targetName = "Quick Collections",
          accentHex = "#168366",
          albumIds = candidateIds,
          previewPhotos = candidate.flatMap { it.photos }.distinctBy { it.id }.take(4),
        )
      }
    }

    // 3. Matching category standalone album -> existing group
    groups.forEach { group ->
      val groupCategories = group.albums.map { it.album.categoryTag }.toSet()
      val match = albums.firstOrNull {
        it.album.groupId == null && it.album.categoryTag in groupCategories
      }
      if (match != null) {
        suggestions += MergeSuggestion(
          id = "group_match_${group.id}_${match.id}",
          title = "Add \"${match.name}\" to ${group.name}",
          reason = "Matches the ${match.album.categoryTag} theme inside ${group.name}",
          recommendedAction = MergeActionType.GROUP_MOVE,
          targetName = group.name,
          accentHex = group.accentHex,
          albumIds = listOf(match.id, group.id),
          previewPhotos = (group.previewPhotos + match.photos).distinctBy { it.id }.take(4),
        )
      }
    }

    return suggestions.distinctBy { it.id }.take(4)
  }

  private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> String.format("%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "Original"
  }
}
