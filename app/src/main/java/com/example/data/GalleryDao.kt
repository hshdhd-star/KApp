package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GalleryDao {

  @Query("SELECT * FROM album_groups ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
  fun observeGroups(): Flow<List<AlbumGroupEntity>>

  @Query("SELECT * FROM album_groups ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
  suspend fun getGroupsSnapshot(): List<AlbumGroupEntity>

  @Query("SELECT * FROM album_groups WHERE id = :id")
  suspend fun getGroupById(id: Long): AlbumGroupEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertGroup(group: AlbumGroupEntity): Long

  @Update
  suspend fun updateGroup(group: AlbumGroupEntity)

  @Query("DELETE FROM album_groups WHERE id = :id")
  suspend fun deleteGroupById(id: Long)

  @Query("SELECT * FROM albums ORDER BY isPinned DESC, sortOrder ASC, name COLLATE NOCASE ASC")
  fun observeAlbums(): Flow<List<AlbumEntity>>

  @Query("SELECT * FROM albums ORDER BY isPinned DESC, sortOrder ASC, name COLLATE NOCASE ASC")
  suspend fun getAlbumsSnapshot(): List<AlbumEntity>

  @Query("SELECT * FROM albums WHERE id = :id")
  suspend fun getAlbumById(id: Long): AlbumEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAlbum(album: AlbumEntity): Long

  @Update
  suspend fun updateAlbum(album: AlbumEntity)

  @Query("DELETE FROM albums WHERE id = :id")
  suspend fun deleteAlbumById(id: Long)

  @Query("UPDATE albums SET groupId = :targetGroupId WHERE id IN (:albumIds)")
  suspend fun updateAlbumsGroup(albumIds: List<Long>, targetGroupId: Long?)

  @Query("UPDATE albums SET groupId = NULL WHERE groupId = :groupId")
  suspend fun clearGroupFromAlbums(groupId: Long)

  @Query("SELECT * FROM photos ORDER BY dateTaken DESC, id DESC")
  fun observePhotos(): Flow<List<PhotoEntity>>

  @Query("SELECT * FROM photos WHERE id = :id")
  suspend fun getPhotoById(id: Long): PhotoEntity?

  @Query("SELECT uriString FROM photos WHERE uriString IS NOT NULL")
  suspend fun getExistingPhotoUris(): List<String>

  @Query("SELECT contentHash FROM photos WHERE contentHash IS NOT NULL")
  suspend fun getExistingPhotoHashes(): List<String>

  @Query("SELECT * FROM photos WHERE contentHash IS NULL AND uriString IS NOT NULL")
  suspend fun getPhotosMissingHash(): List<PhotoEntity>

  @Query("UPDATE photos SET contentHash = :hash WHERE id = :photoId")
  suspend fun updatePhotoContentHash(photoId: Long, hash: String)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPhoto(photo: PhotoEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPhotos(photos: List<PhotoEntity>): List<Long>

  @Update
  suspend fun updatePhoto(photo: PhotoEntity)

  @Query("UPDATE photos SET isFavorite = :isFavorite WHERE id = :photoId")
  suspend fun setFavorite(photoId: Long, isFavorite: Boolean)

  @Query("DELETE FROM photos WHERE id IN (:photoIds)")
  suspend fun deletePhotosByIds(photoIds: List<Long>)

  @Query("SELECT * FROM album_photo_cross_ref")
  fun observeCrossRefs(): Flow<List<AlbumPhotoCrossRef>>

  @Query("SELECT * FROM album_photo_cross_ref")
  suspend fun getCrossRefsSnapshot(): List<AlbumPhotoCrossRef>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertCrossRef(ref: AlbumPhotoCrossRef)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertCrossRefs(refs: List<AlbumPhotoCrossRef>)

  @Query("DELETE FROM album_photo_cross_ref WHERE albumId = :albumId AND photoId IN (:photoIds)")
  suspend fun removePhotosFromAlbum(albumId: Long, photoIds: List<Long>)

  @Query("DELETE FROM album_photo_cross_ref WHERE albumId = :albumId")
  suspend fun clearAlbumCrossRefs(albumId: Long)

  @Query("SELECT * FROM merge_history ORDER BY createdAt DESC LIMIT 25")
  fun observeMergeHistory(): Flow<List<MergeHistoryEntity>>

  @Query("SELECT * FROM merge_history WHERE id = :id")
  suspend fun getMergeHistoryById(id: Long): MergeHistoryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMergeHistory(entry: MergeHistoryEntity): Long

  @Query("UPDATE merge_history SET isUndone = :undone WHERE id = :id")
  suspend fun markMergeHistoryUndone(id: Long, undone: Boolean)

  // K-pop Groups & Members
  @Query("SELECT * FROM kpop_groups ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
  fun observeKpopGroups(): Flow<List<KpopGroupEntity>>

  @Query("SELECT * FROM kpop_groups WHERE id = :id")
  suspend fun getKpopGroupById(id: Long): KpopGroupEntity?

  @Query("SELECT COUNT(*) FROM kpop_groups")
  suspend fun getKpopGroupCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertKpopGroup(group: KpopGroupEntity): Long

  @Update
  suspend fun updateKpopGroup(group: KpopGroupEntity)

  @Query("DELETE FROM kpop_groups WHERE id = :id")
  suspend fun deleteKpopGroupById(id: Long)

  @Query("SELECT * FROM kpop_members ORDER BY sortOrder ASC, stageName COLLATE NOCASE ASC")
  fun observeKpopMembers(): Flow<List<KpopMemberEntity>>

  @Query("SELECT * FROM kpop_members WHERE id = :id")
  suspend fun getKpopMemberById(id: Long): KpopMemberEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertKpopMember(member: KpopMemberEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertKpopMembers(members: List<KpopMemberEntity>): List<Long>

  @Update
  suspend fun updateKpopMember(member: KpopMemberEntity)

  @Query("DELETE FROM kpop_members WHERE id = :id")
  suspend fun deleteKpopMemberById(id: Long)

  @Query("UPDATE kpop_groups SET sortOrder = :sortOrder WHERE id = :id")
  suspend fun updateKpopGroupSortOrder(id: Long, sortOrder: Int)

  @Query("UPDATE kpop_members SET sortOrder = :sortOrder WHERE id = :id")
  suspend fun updateKpopMemberSortOrder(id: Long, sortOrder: Int)

  @Query("UPDATE photos SET isHidden = :hidden WHERE id IN (:photoIds)")
  suspend fun setPhotosHidden(photoIds: List<Long>, hidden: Boolean)

  @Query("UPDATE photos SET kpopGroupId = :groupId, kpopMemberId = :memberId WHERE id IN (:photoIds)")
  suspend fun assignPhotosToKpop(photoIds: List<Long>, groupId: Long?, memberId: Long?)

  @Query("UPDATE photos SET kpopGroupId = NULL, kpopMemberId = NULL WHERE kpopGroupId = :groupId")
  suspend fun clearKpopGroupFromPhotos(groupId: Long)

  @Query("DELETE FROM album_photo_cross_ref WHERE photoId IN (:photoIds)")
  suspend fun removeAllAlbumRefsForPhotos(photoIds: List<Long>)

  @Query("DELETE FROM albums WHERE kpopGroupId = :groupId")
  suspend fun deleteAlbumsByKpopGroup(groupId: Long)

  @Query("SELECT * FROM kpop_subunits ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
  fun observeKpopSubUnits(): Flow<List<KpopSubUnitEntity>>

  @Query("SELECT * FROM kpop_subunits WHERE id = :id")
  suspend fun getKpopSubUnitById(id: Long): KpopSubUnitEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertKpopSubUnit(subUnit: KpopSubUnitEntity): Long

  @Update
  suspend fun updateKpopSubUnit(subUnit: KpopSubUnitEntity)

  @Query("DELETE FROM kpop_subunits WHERE id = :id")
  suspend fun deleteKpopSubUnitById(id: Long)

  @Query("SELECT * FROM kpop_groups")
  suspend fun getKpopGroupsSnapshot(): List<KpopGroupEntity>

  @Query("SELECT * FROM kpop_members")
  suspend fun getKpopMembersSnapshot(): List<KpopMemberEntity>

  @Query("SELECT * FROM kpop_subunits")
  suspend fun getKpopSubUnitsSnapshot(): List<KpopSubUnitEntity>
}
