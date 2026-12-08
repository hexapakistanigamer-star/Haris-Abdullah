package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "debate_sessions")
data class DebateSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val topicTag: String,
    val debateMode: String,
    val language: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "debate_messages",
    foreignKeys = [
        ForeignKey(
            entity = DebateSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class DebateMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val isUser: Boolean,
    val content: String,
    val isBookmarked: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface MunazraDao {
    @Query("SELECT * FROM debate_sessions ORDER BY updatedAt DESC")
    fun observeAllSessions(): Flow<List<DebateSessionEntity>>

    @Query("SELECT * FROM debate_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: Long): DebateSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: DebateSessionEntity): Long

    @Query("UPDATE debate_sessions SET updatedAt = :updatedAt, debateMode = :mode, language = :language WHERE id = :sessionId")
    suspend fun updateSessionMeta(sessionId: Long, updatedAt: Long, mode: String, language: String)

    @Query("DELETE FROM debate_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    @Query("SELECT * FROM debate_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    fun observeMessagesForSession(sessionId: Long): Flow<List<DebateMessageEntity>>

    @Query("SELECT * FROM debate_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC, id ASC")
    suspend fun getMessagesForSessionOnce(sessionId: Long): List<DebateMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: DebateMessageEntity): Long

    @Query("UPDATE debate_messages SET isBookmarked = :bookmarked WHERE id = :messageId")
    suspend fun setMessageBookmarked(messageId: Long, bookmarked: Boolean)

    @Query("SELECT * FROM debate_messages WHERE isBookmarked = 1 AND isUser = 0 ORDER BY timestamp DESC")
    fun observeBookmarkedMessages(): Flow<List<DebateMessageEntity>>
}

@Database(
    entities = [DebateSessionEntity::class, DebateMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MunazraDatabase : RoomDatabase() {
    abstract fun munazraDao(): MunazraDao

    companion object {
        @Volatile
        private var instance: MunazraDatabase? = null

        fun getInstance(context: Context): MunazraDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MunazraDatabase::class.java,
                    "haris_munazra_db"
                ).build().also { instance = it }
            }
        }
    }
}
