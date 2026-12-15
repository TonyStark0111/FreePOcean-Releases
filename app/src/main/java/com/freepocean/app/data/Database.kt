package com.freepocean.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val embedUrl: String,
    val thumbnailUrl: String = "",
    val source: String = "Other",
    val category: String = "General",
    val channel: String = "",
    val duration: String = "",
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val viewCount: Int = 0
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val videoId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val videoId: String,
    val watchedAt: Long = System.currentTimeMillis(),
    // Kept for a future hosted-video version. Cross-origin embed players do
    // not expose a reliable playback position to the app.
    val resumePositionMs: Long = 0
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Dao
interface AppDao {
    @Query("SELECT * FROM videos ORDER BY createdAt DESC")
    fun videos(): Flow<List<VideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideo(video: VideoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideos(videos: List<VideoEntity>)

    @Query("DELETE FROM videos WHERE id = :id")
    suspend fun deleteVideo(id: String)

    @Query("UPDATE videos SET viewCount = viewCount + 1 WHERE id = :id")
    suspend fun incrementViews(id: String)

    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun favorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE videoId = :videoId")
    suspend fun removeFavorite(videoId: String)

    @Query("SELECT * FROM history ORDER BY watchedAt DESC")
    fun history(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(history: HistoryEntity)

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 20")
    fun searchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addSearch(item: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Query("SELECT * FROM settings")
    fun settings(): Flow<List<SettingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSetting(setting: SettingEntity)
}

@Database(
    entities = [
        VideoEntity::class,
        FavoriteEntity::class,
        HistoryEntity::class,
        SearchHistoryEntity::class,
        SettingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "freepocean.db"
                ).build().also { instance = it }
            }
    }
}

object CatalogueImport {
    /**
     * Parses the manual catalogue format. This is intentionally not a
     * scraper: every entry must already contain an official embed URL that
     * the catalogue owner added themselves.
     *
     * { "videos": [ { "title": "...", "embedUrl": "https://.../embed/...",
     *   "thumbnailUrl": "https://...", "source": "xHamster",
     *   "category": "General", "channel": "Studio", "duration": "12:34" } ] }
     */
    fun parse(json: String): List<VideoEntity> {
        val root = JSONObject(json)
        val array = root.optJSONArray("videos") ?: return emptyList()
        val now = System.currentTimeMillis()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val title = item.optString("title").trim()
                val embedUrl = item.optString("embedUrl").trim()
                if (title.isEmpty() || !embedUrl.startsWith("https://")) continue
                add(
                    VideoEntity(
                        id = item.optString("id").trim().ifEmpty { UUID.randomUUID().toString() },
                        title = title,
                        embedUrl = embedUrl,
                        thumbnailUrl = item.optString("thumbnailUrl").trim(),
                        source = item.optString("source", "Other").trim().ifEmpty { "Other" },
                        category = item.optString("category", "General").trim().ifEmpty { "General" },
                        channel = item.optString("channel").trim(),
                        duration = item.optString("duration").trim(),
                        description = item.optString("description").trim(),
                        createdAt = now - i
                    )
                )
            }
        }
    }

    fun fetch(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 15_000
        connection.setRequestProperty("Accept", "application/json")
        return try {
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}

val PRESET_SOURCES = listOf(
    "FreshPorno",
    "FreePorn.GG",
    "WatchPorn",
    "xHamster",
    "XVIDAPI",
    "Other"
)
