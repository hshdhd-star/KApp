package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "album_groups")
data class AlbumGroupEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val accentHex: String = "#2563EB",
  val createdAt: Long = System.currentTimeMillis(),
  val sortOrder: Int = 0,
)

@Entity(
  tableName = "albums",
  foreignKeys = [
    ForeignKey(
      entity = AlbumGroupEntity::class,
      parentColumns = ["id"],
      childColumns = ["groupId"],
      onDelete = ForeignKey.SET_NULL,
    )
  ],
  indices = [Index("groupId"), Index("kpopGroupId")],
)
data class AlbumEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val groupId: Long? = null,
  val accentHex: String = "#2563EB",
  val coverPhotoId: Long? = null,
  val categoryTag: String = "Collection",
  val isPinned: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val sortOrder: Int = 0,
  val kpopGroupId: Long? = null,
  val kpopRole: String? = null, // "TEAM", "SUBUNIT", "MEMBER", or null
)

@Entity(
  tableName = "photos",
  indices = [Index("contentHash")],
)
data class PhotoEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val uriString: String? = null,
  val drawableResName: String? = null,
  val title: String,
  val dateTaken: Long = System.currentTimeMillis(),
  val sizeLabel: String = "2.4 MB",
  val dimensionsLabel: String = "4032 × 3024",
  val isFavorite: Boolean = false,
  val note: String = "",
  val isHidden: Boolean = false,
  val kpopGroupId: Long? = null,
  val kpopMemberId: Long? = null,
  val contentHash: String? = null,
)

@Entity(tableName = "kpop_groups")
data class KpopGroupEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val fandomName: String = "",
  val agency: String = "",
  val accentHex: String = "#C73E73",
  val coverPhotoId: Long? = null,
  val teamAlbumId: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val sortOrder: Int = 0,
  val isSoloist: Boolean = false,
  val fullName: String = "",
  val birthday: String = "",
  val mbti: String = "",
  val nationality: String = "",
  val notes: String = "",
)

@Entity(
  tableName = "kpop_members",
  foreignKeys = [
    ForeignKey(
      entity = KpopGroupEntity::class,
      parentColumns = ["id"],
      childColumns = ["groupId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("groupId")],
)
data class KpopMemberEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val groupId: Long,
  val stageName: String,
  val fullName: String = "",
  val position: String = "",
  val accentHex: String = "#181B22",
  val avatarPhotoId: Long? = null,
  val albumId: Long? = null,
  val isBias: Boolean = false,
  val sortOrder: Int = 0,
  val birthday: String = "",
  val mbti: String = "",
  val nationality: String = "",
  val notes: String = "",
)

@Entity(
  tableName = "kpop_subunits",
  foreignKeys = [
    ForeignKey(
      entity = KpopGroupEntity::class,
      parentColumns = ["id"],
      childColumns = ["groupId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("groupId")],
)
data class KpopSubUnitEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val groupId: Long,
  val name: String,
  val accentHex: String = "#0F829E",
  val memberIdsCsv: String = "",
  val albumId: Long? = null,
  val sortOrder: Int = 0,
)

@Entity(
  tableName = "album_photo_cross_ref",
  primaryKeys = ["albumId", "photoId"],
  foreignKeys = [
    ForeignKey(
      entity = AlbumEntity::class,
      parentColumns = ["id"],
      childColumns = ["albumId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = PhotoEntity::class,
      parentColumns = ["id"],
      childColumns = ["photoId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index("albumId"), Index("photoId")],
)
data class AlbumPhotoCrossRef(
  val albumId: Long,
  val photoId: Long,
  val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "merge_history")
data class MergeHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val actionType: String,
  val summary: String,
  val snapshotJson: String,
  val createdAt: Long = System.currentTimeMillis(),
  val isUndone: Boolean = false,
)
