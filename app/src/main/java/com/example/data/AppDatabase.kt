package com.example.data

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

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val imagePath: String? = null,
    val modelUsed: String? = null,
    val isError: Boolean = false
)

@Entity(tableName = "activity_events")
data class ActivityEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "NOTIFICATION", "CALL", "ACTION", "SCREEN"
    val title: String,
    val detail: String,
    val sourcePackage: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "admin_settings")
data class AdminSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val ownerName: String = "Aman Chipher",
    val assistantName: String = "Aman Chipher",
    val adminEmail: String = "alishanaman13@gmail.com",
    val language: String = "Hinglish", // "Hinglish", "English", "Hindi"
    val speakReplies: Boolean = true,
    val customSystemPrompt: String = "Always address the owner respectfully as Aman Chipher (Admin). Be sharp, concise, helpful, and reply in the selected language.",
    val adminPin: String? = null // optional 4-digit local lock
)

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC, id ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 16): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("UPDATE chat_messages SET content = :content, modelUsed = :modelUsed, isError = :isError WHERE id = :id")
    suspend fun updateMessage(id: Long, content: String, modelUsed: String?, isError: Boolean)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Dao
interface ActivityEventDao {
    @Query("SELECT * FROM activity_events ORDER BY timestamp DESC, id DESC LIMIT 200")
    fun observeAll(): Flow<List<ActivityEventEntity>>

    @Query("SELECT * FROM activity_events WHERE category = :category ORDER BY timestamp DESC, id DESC LIMIT 50")
    suspend fun getByCategory(category: String): List<ActivityEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: ActivityEventEntity): Long

    @Query("DELETE FROM activity_events")
    suspend fun clearAll()
}

@Dao
interface AdminSettingsDao {
    @Query("SELECT * FROM admin_settings WHERE id = 1")
    fun observe(): Flow<AdminSettingsEntity?>

    @Query("SELECT * FROM admin_settings WHERE id = 1")
    suspend fun get(): AdminSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AdminSettingsEntity)
}

@Database(
    entities = [
        ChatMessageEntity::class,
        ActivityEventEntity::class,
        AdminSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun activityEventDao(): ActivityEventDao
    abstract fun adminSettingsDao(): AdminSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aman_chipher_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
