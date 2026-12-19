package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

import androidx.room.migration.Migration

@Database(
  entities = [
    AlbumGroupEntity::class,
    AlbumEntity::class,
    PhotoEntity::class,
    AlbumPhotoCrossRef::class,
    MergeHistoryEntity::class,
    KpopGroupEntity::class,
    KpopMemberEntity::class,
    KpopSubUnitEntity::class,
  ],
  version = 6,
  exportSchema = false,
)
abstract class FolioDatabase : RoomDatabase() {
  abstract fun galleryDao(): GalleryDao

  companion object {
    @Volatile
    private var INSTANCE: FolioDatabase? = null
    private val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE photos ADD COLUMN isHidden INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE photos ADD COLUMN kpopGroupId INTEGER")
        db.execSQL("ALTER TABLE photos ADD COLUMN kpopMemberId INTEGER")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS kpop_groups (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            name TEXT NOT NULL,
            fandomName TEXT NOT NULL,
            agency TEXT NOT NULL,
            accentHex TEXT NOT NULL,
            coverPhotoId INTEGER,
            createdAt INTEGER NOT NULL,
            sortOrder INTEGER NOT NULL
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS kpop_members (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            groupId INTEGER NOT NULL,
            stageName TEXT NOT NULL,
            fullName TEXT NOT NULL,
            position TEXT NOT NULL,
            accentHex TEXT NOT NULL,
            avatarPhotoId INTEGER,
            isBias INTEGER NOT NULL,
            sortOrder INTEGER NOT NULL,
            FOREIGN KEY(groupId) REFERENCES kpop_groups(id) ON DELETE CASCADE
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_kpop_members_groupId ON kpop_members(groupId)")
      }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE albums ADD COLUMN kpopGroupId INTEGER")
        db.execSQL("ALTER TABLE albums ADD COLUMN kpopRole TEXT")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_albums_kpopGroupId ON albums(kpopGroupId)")
        db.execSQL("ALTER TABLE kpop_groups ADD COLUMN teamAlbumId INTEGER")
        db.execSQL("ALTER TABLE kpop_members ADD COLUMN albumId INTEGER")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS kpop_subunits (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            groupId INTEGER NOT NULL,
            name TEXT NOT NULL,
            accentHex TEXT NOT NULL,
            memberIdsCsv TEXT NOT NULL,
            albumId INTEGER,
            sortOrder INTEGER NOT NULL,
            FOREIGN KEY(groupId) REFERENCES kpop_groups(id) ON DELETE CASCADE
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_kpop_subunits_groupId ON kpop_subunits(groupId)")
      }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE kpop_members ADD COLUMN birthday TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE kpop_members ADD COLUMN mbti TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE kpop_members ADD COLUMN nationality TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE kpop_members ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
      }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE kpop_groups ADD COLUMN isSoloist INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE kpop_groups ADD COLUMN fullName TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE kpop_groups ADD COLUMN birthday TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE kpop_groups ADD COLUMN mbti TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE kpop_groups ADD COLUMN nationality TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE kpop_groups ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
      }
    }

    private val MIGRATION_5_6 = object : Migration(5, 6) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE photos ADD COLUMN contentHash TEXT")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_photos_contentHash ON photos(contentHash)")
      }
    }

    fun getInstance(context: Context): FolioDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          FolioDatabase::class.java,
          "folio_gallery.db",
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
          .addCallback(object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
              super.onCreate(db)
              seedScope.launch {
                INSTANCE?.let { seedStarterLibrary(it.galleryDao()) }
              }
            }
          })
          .build()
          .also { INSTANCE = it }
      }
    }

    private suspend fun seedStarterLibrary(@Suppress("UNUSED_PARAMETER") dao: GalleryDao) {
      // K-pop exclusive, on-device-only library: no pre-seeded regular albums or stock photos.
    }
  }
}
