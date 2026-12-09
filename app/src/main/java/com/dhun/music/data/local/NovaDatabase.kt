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

@Entity(tableName = "play_counts")
data class PlayCountEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val imageUrl: String,
    val streamUrl: String,
    val durationSec: Int,
    val provider: String,
    val count: Int,
    val lastPlayedAt: Long
)

data class PlayStats(
    val plays: Int? = null,
    val seconds: Long? = null,
    val firstAt: Long? = null
)

@Dao
interface PlayCountDao {

    @Query("SELECT SUM(count) AS plays, SUM(count * durationSec) AS seconds, MIN(lastPlayedAt) AS firstAt FROM play_counts")
    suspend fun stats(): PlayStats?

    @Query("SELECT * FROM play_counts ORDER BY count DESC, lastPlayedAt DESC LIMIT :limit")
    suspend fun mostPlayed(limit: Int): List<PlayCountEntity>

    @Query("SELECT * FROM play_counts WHERE trackId = :trackId LIMIT 1")
    suspend fun find(trackId: String): PlayCountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PlayCountEntity)

    @Query("DELETE FROM play_counts")
    suspend fun clear()
}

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

@Database(
    entities = [RecentPlayEntity::class, PlayCountEntity::class],
    version = 2,
    exportSchema = false
)
abstract class NovaDatabase : RoomDatabase() {
    abstract fun recentPlayDao(): RecentPlayDao
    abstract fun playCountDao(): PlayCountDao
}
