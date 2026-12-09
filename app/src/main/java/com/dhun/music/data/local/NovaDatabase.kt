package com.dhun.music.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity(tableName = "recent_plays")
data class RecentPlayEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val imageUrl: String,
    val streamUrl: String,
    val durationSec: Int,
    val provider: String,
    val playedAt: Long
)

@Dao
interface RecentPlayDao {

    @Query("SELECT * FROM recent_plays ORDER BY playedAt DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<RecentPlayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RecentPlayEntity)

    @Query("DELETE FROM recent_plays WHERE trackId = :trackId")
    suspend fun delete(trackId: String)

    @Query("DELETE FROM recent_plays")
    suspend fun clear()
}

@Database(entities = [RecentPlayEntity::class], version = 1, exportSchema = false)
abstract class NovaDatabase : RoomDatabase() {
    abstract fun recentPlayDao(): RecentPlayDao
}
