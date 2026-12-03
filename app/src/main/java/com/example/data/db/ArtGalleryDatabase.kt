package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [FavoriteArtworkEntity::class, CachedArtworkEntity::class],
    version = 3,
    exportSchema = false
)
abstract class ArtGalleryDatabase : RoomDatabase() {

    abstract fun favoriteArtworkDao(): FavoriteArtworkDao

    companion object {
        @Volatile
        private var INSTANCE: ArtGalleryDatabase? = null

        // Preserve favorite_artworks when migrating cached_artworks to composite primary key (id, categoryId)
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `cached_artworks`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_artworks` (
                        `id` INTEGER NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artistDisplayName` TEXT NOT NULL,
                        `artistDisplayBio` TEXT NOT NULL,
                        `objectDate` TEXT NOT NULL,
                        `medium` TEXT NOT NULL,
                        `dimensions` TEXT NOT NULL,
                        `department` TEXT NOT NULL,
                        `creditLine` TEXT NOT NULL,
                        `accessionNumber` TEXT NOT NULL,
                        `imageUrl` TEXT NOT NULL,
                        `thumbnailUrl` TEXT NOT NULL,
                        `culture` TEXT NOT NULL,
                        `period` TEXT NOT NULL,
                        `isHighlight` INTEGER NOT NULL,
                        `description` TEXT NOT NULL,
                        `cachedTimestamp` INTEGER NOT NULL,
                        PRIMARY KEY(`id`, `categoryId`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ArtGalleryDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ArtGalleryDatabase::class.java,
                    "art_gallery_database"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
