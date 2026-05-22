package dev.triliumnova.android.data.local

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

@Entity(tableName = "recent_notes")
data class RecentNoteEntity(
    @PrimaryKey val noteId: String,
    val title: String,
    val type: String,
    val mime: String,
    val html: String,
    val updatedAt: Long,
    val utcDateModified: String,
)

@Entity(tableName = "expanded_nodes")
data class ExpandedNodeEntity(
    @PrimaryKey val noteId: String,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long,
)

@Dao
interface RecentNoteDao {
    @Query("SELECT * FROM recent_notes ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 30): Flow<List<RecentNoteEntity>>

    @Query("SELECT * FROM recent_notes WHERE noteId = :noteId")
    suspend fun getRecent(noteId: String): RecentNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: RecentNoteEntity)

    @Query("DELETE FROM recent_notes WHERE noteId = :noteId")
    suspend fun delete(noteId: String)

    @Query("DELETE FROM recent_notes")
    suspend fun clearAll()
}

@Dao
interface ExpandedNodeDao {
    @Query("SELECT * FROM expanded_nodes")
    fun observeExpanded(): Flow<List<ExpandedNodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun expand(node: ExpandedNodeEntity)

    @Query("DELETE FROM expanded_nodes WHERE noteId = :noteId")
    suspend fun collapse(noteId: String)

    @Query("DELETE FROM expanded_nodes")
    suspend fun collapseAll()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT :limit")
    fun observeHistory(limit: Int = 12): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(query: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Database(
    entities = [
        RecentNoteEntity::class,
        ExpandedNodeEntity::class,
        SearchHistoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class TriliumDatabase : RoomDatabase() {
    abstract fun recentNoteDao(): RecentNoteDao
    abstract fun expandedNodeDao(): ExpandedNodeDao
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        @Volatile
        private var instance: TriliumDatabase? = null

        fun get(context: Context): TriliumDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TriliumDatabase::class.java,
                    "trilium_nova.db",
                ).build().also { instance = it }
            }
        }
    }
}
