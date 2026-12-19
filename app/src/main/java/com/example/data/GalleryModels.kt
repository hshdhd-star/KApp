package com.example.data

enum class AlbumSortOrder(val label: String) {
  MANUAL("Custom"),
  NAME_ASC("A–Z"),
  MOST_ITEMS("Most Photos"),
  NEWEST("Newest"),
}

enum class PhotoSortOrder(val label: String) {
  RECENT("Recent"),
  DATE("Date"),
  ALPHABETICAL("Alphabetical"),
}

fun sortPhotosByOrder(items: List<PhotoEntity>, order: PhotoSortOrder): List<PhotoEntity> = when (order) {
  PhotoSortOrder.RECENT -> items.sortedByDescending { it.dateTaken }
  PhotoSortOrder.DATE -> items.sortedBy { it.dateTaken }
  PhotoSortOrder.ALPHABETICAL -> items.sortedBy { it.title.lowercase() }
}

enum class AlbumFilter(val label: String) {
  ALL("All"),
  KPOP("K-pop"),
  GROUPS("Groups"),
  STANDALONE("Albums"),
  PINNED("Pinned"),
  FAVORITES("Favorites"),
}

enum class MergeActionType(val label: String) {
  GROUP_CREATE("Grouped"),
  GROUP_MOVE("Moved to Group"),
  GROUP_MERGE("Merged Groups"),
  FLATTEN_MERGE("Flattened"),
  UNGROUP("Ungrouped"),
}

data class AlbumSummary(
  val album: AlbumEntity,
  val photos: List<PhotoEntity>,
  val coverPhoto: PhotoEntity?,
  val groupName: String? = null,
) {
  val id: Long get() = album.id
  val name: String get() = album.name
  val photoCount: Int get() = photos.size
  val isPinned: Boolean get() = album.isPinned
  val accentHex: String get() = album.accentHex
  val hasFavorite: Boolean get() = photos.any { it.isFavorite }
  val isKpopAlbum: Boolean get() = album.kpopGroupId != null
}

data class AlbumGroupSummary(
  val group: AlbumGroupEntity,
  val albums: List<AlbumSummary>,
) {
  val id: Long get() = group.id
  val name: String get() = group.name
  val accentHex: String get() = group.accentHex
  val albumCount: Int get() = albums.size
  val allUniquePhotos: List<PhotoEntity>
    get() = albums.flatMap { it.photos }.distinctBy { it.id }.sortedByDescending { it.dateTaken }
  val totalUniquePhotoCount: Int get() = allUniquePhotos.size
  val previewPhotos: List<PhotoEntity>
    get() = albums.mapNotNull { it.coverPhoto ?: it.photos.firstOrNull() }
      .plus(allUniquePhotos)
      .distinctBy { it.id }
      .take(4)
}

data class MergeSuggestion(
  val id: String,
  val title: String,
  val reason: String,
  val recommendedAction: MergeActionType,
  val targetName: String,
  val accentHex: String,
  val albumIds: List<Long>,
  val previewPhotos: List<PhotoEntity>,
  val duplicateCount: Int = 0,
)

enum class MediaTypeFilter(val label: String) {
  ALL("All"),
  PHOTOS("Photos"),
  VIDEOS("Videos"),
}

private val VIDEO_EXTENSIONS = listOf(".mp4", ".mov", ".mkv", ".webm", ".avi", ".3gp", ".m4v")

fun PhotoEntity.isVideoMedia(): Boolean {
  if (dimensionsLabel.equals("Video", ignoreCase = true)) return true
  val lowerUri = uriString.orEmpty().lowercase()
  if (lowerUri.contains("/video/") || VIDEO_EXTENSIONS.any { lowerUri.endsWith(it) || lowerUri.contains("$it?") }) {
    return true
  }
  val lowerTitle = title.lowercase()
  return VIDEO_EXTENSIONS.any { lowerTitle.endsWith(it) }
}

fun parseSizeLabelToBytes(label: String): Long {
  val trimmed = label.trim().uppercase()
  val numberPart = trimmed.takeWhile { it.isDigit() || it == '.' || it == ',' }.replace(",", "")
  val value = numberPart.toDoubleOrNull() ?: return 0L
  return when {
    trimmed.endsWith("GB") -> (value * 1024.0 * 1024.0 * 1024.0).toLong()
    trimmed.endsWith("MB") -> (value * 1024.0 * 1024.0).toLong()
    trimmed.endsWith("KB") -> (value * 1024.0).toLong()
    trimmed.endsWith("B") -> value.toLong()
    else -> 0L
  }
}

fun formatStorageBytes(bytes: Long): String = when {
  bytes <= 0L -> "0 KB"
  bytes < 1024L -> "$bytes B"
  bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
  bytes < 1024L * 1024L * 1024L -> String.format(java.util.Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
  else -> String.format(java.util.Locale.getDefault(), "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}

data class KpopMemberSummary(
  val member: KpopMemberEntity,
  val groupName: String,
  val albumId: Long?,
  val avatarPhoto: PhotoEntity?,
  val visiblePhotos: List<PhotoEntity>,
  val hiddenPhotos: List<PhotoEntity>,
) {
  val id: Long get() = member.id
  val groupId: Long get() = member.groupId
  val stageName: String get() = member.stageName
  val accentHex: String get() = member.accentHex
  val isBias: Boolean get() = member.isBias
  val visibleCount: Int get() = visiblePhotos.size
  val hiddenCount: Int get() = hiddenPhotos.size
  val storageBytes: Long
    get() = (visiblePhotos + hiddenPhotos).distinctBy { it.id }.sumOf { parseSizeLabelToBytes(it.sizeLabel) }
  val birthday: String get() = member.birthday
  val mbti: String get() = member.mbti
  val nationality: String get() = member.nationality
  val notes: String get() = member.notes
}

data class ParsedBirthday(
  val month: Int, // 1..12
  val day: Int,   // 1..31
  val year: Int? = null,
)

data class MemberBirthdayEntry(
  val member: KpopMemberSummary? = null,
  val soloist: KpopGroupSummary? = null,
  val parsed: ParsedBirthday,
  val daysUntil: Int, // 0 = today
  val turnsAge: Int?,
) {
  val stageName: String get() = soloist?.name ?: member?.stageName.orEmpty()
  val groupLabel: String get() = if (soloist != null) "Soloist" else member?.groupName.orEmpty()
  val rawBirthday: String get() = soloist?.birthday ?: member?.birthday.orEmpty()
  val previewPhoto: PhotoEntity?
    get() = if (soloist != null) {
      soloist.coverPhoto ?: soloist.teamVisiblePhotos.firstOrNull()
    } else {
      member?.avatarPhoto ?: member?.visiblePhotos?.firstOrNull()
    }
  val entryKey: String
    get() = if (soloist != null) "soloist_${soloist.id}" else "member_${member?.id ?: 0L}"
}

private val MONTH_NAMES_SHORT = arrayOf(
  "Jan", "Feb", "Mar", "Apr", "May", "Jun",
  "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

val MONTH_NAMES_FULL: List<String> = listOf(
  "January", "February", "March", "April", "May", "June",
  "July", "August", "September", "October", "November", "December",
)

fun maxDaysInMonth(month: Int, year: Int? = null): Int {
  val cal = java.util.Calendar.getInstance()
  cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
  cal.set(java.util.Calendar.MONTH, (month - 1).coerceIn(0, 11))
  if (year != null && year in 1900..2100) {
    cal.set(java.util.Calendar.YEAR, year)
  } else {
    // Allow Feb 29 when year is omitted
    cal.set(java.util.Calendar.YEAR, 2024)
  }
  return cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
}

fun normalizeBirthdayValue(month: Int?, day: Int?, yearText: String): String {
  if (month == null || month !in 1..12 || day == null || day < 1) return ""
  val parsedYear = yearText.trim().toIntOrNull()?.takeIf { it in 1900..2100 }
  val safeDay = day.coerceIn(1, maxDaysInMonth(month, parsedYear))
  val mm = month.toString().padStart(2, '0')
  val dd = safeDay.toString().padStart(2, '0')
  return if (parsedYear != null) "$parsedYear-$mm-$dd" else "--$mm-$dd"
}

fun parseBirthday(raw: String): ParsedBirthday? {
  val trimmed = raw.trim()
  if (trimmed.isEmpty()) return null
  if (trimmed.startsWith("--")) {
    val parts = trimmed.removePrefix("--").split("-", "/")
    if (parts.size == 2) {
      val m = parts[0].toIntOrNull() ?: return null
      val d = parts[1].toIntOrNull() ?: return null
      if (m in 1..12 && d in 1..maxDaysInMonth(m, null)) {
        return ParsedBirthday(m, d, null)
      }
    }
    return null
  }
  val parts = trimmed.split("-", "/")
  return when (parts.size) {
    3 -> {
      val p0 = parts[0].toIntOrNull() ?: return null
      val p1 = parts[1].toIntOrNull() ?: return null
      val p2 = parts[2].toIntOrNull() ?: return null
      val (year, month, day) = when {
        parts[0].length == 4 -> Triple(p0, p1, p2)
        parts[2].length == 4 -> Triple(p2, p0, p1)
        else -> return null
      }
      if (year in 1900..2100 && month in 1..12 && day in 1..maxDaysInMonth(month, year)) {
        ParsedBirthday(month, day, year)
      } else null
    }
    2 -> {
      val m = parts[0].toIntOrNull() ?: return null
      val d = parts[1].toIntOrNull() ?: return null
      if (m in 1..12 && d in 1..maxDaysInMonth(m, null)) {
        ParsedBirthday(m, d, null)
      } else null
    }
    else -> null
  }
}

fun formatBirthdayDisplay(raw: String): String {
  val parsed = parseBirthday(raw) ?: return ""
  val mName = MONTH_NAMES_SHORT[parsed.month - 1]
  return if (parsed.year != null) "$mName ${parsed.day}, ${parsed.year}" else "$mName ${parsed.day}"
}

fun computeDaysUntilBirthday(parsed: ParsedBirthday): Pair<Int, Int?> {
  val today = java.util.Calendar.getInstance().apply {
    set(java.util.Calendar.HOUR_OF_DAY, 0)
    set(java.util.Calendar.MINUTE, 0)
    set(java.util.Calendar.SECOND, 0)
    set(java.util.Calendar.MILLISECOND, 0)
  }
  val currentYear = today.get(java.util.Calendar.YEAR)

  fun nextOccurrenceForYear(year: Int): java.util.Calendar {
    val safeDay = parsed.day.coerceIn(1, maxDaysInMonth(parsed.month, year))
    return java.util.Calendar.getInstance().apply {
      set(java.util.Calendar.YEAR, year)
      set(java.util.Calendar.MONTH, parsed.month - 1)
      set(java.util.Calendar.DAY_OF_MONTH, safeDay)
      set(java.util.Calendar.HOUR_OF_DAY, 0)
      set(java.util.Calendar.MINUTE, 0)
      set(java.util.Calendar.SECOND, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
  }

  var target = nextOccurrenceForYear(currentYear)
  if (target.before(today)) {
    target = nextOccurrenceForYear(currentYear + 1)
  }
  val diffMillis = target.timeInMillis - today.timeInMillis
  val days = ((diffMillis + 43_200_000L) / 86_400_000L).toInt().coerceAtLeast(0)
  val turnsAge = parsed.year?.let { birthYear ->
    val age = target.get(java.util.Calendar.YEAR) - birthYear
    if (age >= 0) age else null
  }
  return days to turnsAge
}

fun GalleryLibraryState.memberBirthdays(): List<MemberBirthdayEntry> {
  val memberEntries = kpopGroups.flatMap { it.members }
    .mapNotNull { member ->
      val parsed = parseBirthday(member.birthday) ?: return@mapNotNull null
      val (daysUntil, turnsAge) = computeDaysUntilBirthday(parsed)
      MemberBirthdayEntry(
        member = member,
        parsed = parsed,
        daysUntil = daysUntil,
        turnsAge = turnsAge,
      )
    }
  val soloistEntries = soloists.mapNotNull { soloist ->
    val parsed = parseBirthday(soloist.birthday) ?: return@mapNotNull null
    val (daysUntil, turnsAge) = computeDaysUntilBirthday(parsed)
    MemberBirthdayEntry(
      soloist = soloist,
      parsed = parsed,
      daysUntil = daysUntil,
      turnsAge = turnsAge,
    )
  }
  return (memberEntries + soloistEntries)
    .sortedWith(compareBy<MemberBirthdayEntry> { it.daysUntil }.thenBy { it.stageName.lowercase() })
}

data class KpopSubUnitSummary(
  val subUnit: KpopSubUnitEntity,
  val groupName: String,
  val albumId: Long?,
  val memberNames: List<String>,
  val coverPhoto: PhotoEntity?,
  val visiblePhotos: List<PhotoEntity>,
  val hiddenPhotos: List<PhotoEntity>,
) {
  val id: Long get() = subUnit.id
  val groupId: Long get() = subUnit.groupId
  val name: String get() = subUnit.name
  val accentHex: String get() = subUnit.accentHex
  val visibleCount: Int get() = visiblePhotos.size
  val hiddenCount: Int get() = hiddenPhotos.size
  val storageBytes: Long
    get() = (visiblePhotos + hiddenPhotos).distinctBy { it.id }.sumOf { parseSizeLabelToBytes(it.sizeLabel) }
}

data class KpopGroupSummary(
  val group: KpopGroupEntity,
  val teamAlbumId: Long?,
  val teamVisiblePhotos: List<PhotoEntity>,
  val teamHiddenPhotos: List<PhotoEntity>,
  val subUnits: List<KpopSubUnitSummary>,
  val members: List<KpopMemberSummary>,
  val coverPhoto: PhotoEntity?,
  val allVisiblePhotos: List<PhotoEntity>,
  val allHiddenPhotos: List<PhotoEntity>,
) {
  val id: Long get() = group.id
  val name: String get() = group.name
  val fandomName: String get() = group.fandomName
  val accentHex: String get() = group.accentHex
  val isSoloist: Boolean get() = group.isSoloist
  val fullName: String get() = group.fullName
  val birthday: String get() = group.birthday
  val mbti: String get() = group.mbti
  val nationality: String get() = group.nationality
  val notes: String get() = group.notes
  val memberCount: Int get() = members.size
  val subUnitCount: Int get() = subUnits.size
  val visibleCount: Int get() = allVisiblePhotos.size
  val hiddenCount: Int get() = allHiddenPhotos.size
  val hasBias: Boolean get() = members.any { it.isBias }
  val teamStorageBytes: Long
    get() = (teamVisiblePhotos + teamHiddenPhotos).distinctBy { it.id }.sumOf { parseSizeLabelToBytes(it.sizeLabel) }
  val storageBytes: Long
    get() = (allVisiblePhotos + allHiddenPhotos).distinctBy { it.id }.sumOf { parseSizeLabelToBytes(it.sizeLabel) }
  val previewPhotos: List<PhotoEntity>
    get() = (members.mapNotNull { it.avatarPhoto } + subUnits.mapNotNull { it.coverPhoto } + allVisiblePhotos)
      .distinctBy { it.id }
      .take(4)
}

data class GalleryLibraryState(
  val groups: List<AlbumGroupSummary> = emptyList(),
  val allAlbums: List<AlbumSummary> = emptyList(),
  val standaloneAlbums: List<AlbumSummary> = emptyList(),
  val allPhotos: List<PhotoEntity> = emptyList(),
  val unsortedPhotos: List<PhotoEntity> = emptyList(),
  val hiddenPhotos: List<PhotoEntity> = emptyList(),
  val kpopGroups: List<KpopGroupSummary> = emptyList(),
  val soloists: List<KpopGroupSummary> = emptyList(),
  val suggestions: List<MergeSuggestion> = emptyList(),
  val mergeHistory: List<MergeHistoryEntity> = emptyList(),
) {
  val allArtists: List<KpopGroupSummary> get() = kpopGroups + soloists
  val favoriteCount: Int get() = allPhotos.count { it.isFavorite }
  val totalGroupCount: Int get() = groups.size
  val totalAlbumCount: Int get() = allAlbums.size
  val totalKpopGroupCount: Int get() = kpopGroups.size
  val totalSoloistCount: Int get() = soloists.size
  val totalKpopMemberCount: Int get() = kpopGroups.sumOf { it.memberCount }
  val totalHiddenCount: Int get() = hiddenPhotos.size
  val totalKpopStorageBytes: Long
    get() = allArtists.flatMap { it.allVisiblePhotos + it.allHiddenPhotos }
      .distinctBy { it.id }
      .sumOf { parseSizeLabelToBytes(it.sizeLabel) }
}

sealed interface SelectionTarget {
  val selectionKey: String

  data class AlbumTarget(val albumId: Long) : SelectionTarget {
    override val selectionKey: String = "album:$albumId"
  }

  data class GroupTarget(val groupId: Long) : SelectionTarget {
    override val selectionKey: String = "group:$groupId"
  }
}

val AlbumCategories: List<String> = listOf(
  "Travel",
  "Places",
  "Food & Drink",
  "Design",
  "Nature",
  "People",
  "Events",
  "Screenshots",
  "Collection",
)

val KpopPositions: List<String> = listOf(
  "Leader",
  "Vocalist",
  "Rapper",
  "Dancer",
  "Visual",
  "Maknae",
  "Producer",
  "All-Rounder",
)
