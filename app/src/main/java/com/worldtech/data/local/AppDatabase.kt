package com.worldtech.data.local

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
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.worldtech.data.ai.AiJsonCodec
import com.worldtech.data.ai.AiModelChoice
import com.worldtech.data.ai.AiPersonalizationConfig
import com.worldtech.data.ai.AiReasoningMode
import com.worldtech.data.ai.AiResponseLength
import com.worldtech.data.ai.AiResponseStyle
import com.worldtech.data.model.CalculationRecord
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Entity(tableName = "local_calculations")
data class LocalCalculationEntity(
    @PrimaryKey val id: String,
    val category: String,
    val toolId: String,
    val toolName: String,
    val expression: String,
    val result: String,
    val note: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toRecord(): CalculationRecord {
        val ts = Timestamp(Date(createdAtMillis))
        return CalculationRecord(
            id = id,
            userId = "offline_local",
            category = category,
            toolId = toolId,
            toolName = toolName,
            expression = expression,
            result = result,
            note = note,
            createdAt = ts,
            updatedAt = ts
        )
    }
}

@Entity(tableName = "translation_cache")
data class TranslationCacheEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceLangCode: String,
    val targetLangCode: String,
    val sourceLangName: String,
    val targetLangName: String,
    val sourceText: String,
    val translatedText: String,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_conversations")
data class AiConversationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val modeName: String = AiReasoningMode.QUICK_ANSWER.name,
    val archived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val userId: String,
    val role: String,
    val text: String,
    val engineLabel: String = "",
    val modelId: String = "",
    val citationsJson: String = "[]",
    val searchSuggestionsHtml: String = "",
    val executedCodeJson: String = "[]",
    val attachmentNamesJson: String = "[]",
    val verificationNote: String = "",
    val savedToHistory: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_preferences")
data class AiPreferencesEntity(
    @PrimaryKey val userId: String,
    val modelChoiceName: String = AiModelChoice.AUTO.name,
    val defaultModeName: String = AiReasoningMode.QUICK_ANSWER.name,
    val responseLengthName: String = AiResponseLength.BALANCED.name,
    val responseStyleName: String = AiResponseStyle.STRUCTURED.name,
    val memoryEnabled: Boolean = true,
    val autoVerifyMath: Boolean = true,
    val ttsAutoSpeak: Boolean = false,
    val memoryNotesJson: String = "[]",
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toConfig(): AiPersonalizationConfig = AiPersonalizationConfig(
        modelChoice = AiModelChoice.fromWireName(modelChoiceName),
        defaultMode = AiReasoningMode.fromWireName(defaultModeName),
        responseLength = AiResponseLength.fromWireName(responseLengthName),
        responseStyle = AiResponseStyle.fromWireName(responseStyleName),
        memoryEnabled = memoryEnabled,
        autoVerifyMath = autoVerifyMath,
        ttsAutoSpeak = ttsAutoSpeak,
        memoryNotes = AiJsonCodec.decodeStringList(memoryNotesJson)
    )
}

@Dao
interface LocalCalculationDao {
    @Query("SELECT * FROM local_calculations ORDER BY createdAtMillis DESC LIMIT 200")
    fun observeAll(): Flow<List<LocalCalculationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LocalCalculationEntity)

    @Query("DELETE FROM local_calculations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM local_calculations")
    suspend fun clearAll()
}

@Dao
interface TranslationCacheDao {
    @Query("SELECT * FROM translation_cache ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeRecent(): Flow<List<TranslationCacheEntity>>

    @Query(
        "SELECT * FROM translation_cache " +
            "WHERE LOWER(sourceText) = LOWER(:query) " +
            "AND targetLangCode = :targetLangCode " +
            "AND (:sourceLangCode = 'auto' OR sourceLangCode = :sourceLangCode) " +
            "ORDER BY createdAtMillis DESC LIMIT 1"
    )
    suspend fun findCached(sourceLangCode: String, targetLangCode: String, query: String): TranslationCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TranslationCacheEntity)

    @Query("DELETE FROM translation_cache WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM translation_cache")
    suspend fun clearAll()
}

@Dao
interface AiChatDao {
    @Query("SELECT * FROM ai_conversations WHERE userId = :userId ORDER BY archived ASC, updatedAtMillis DESC LIMIT 100")
    fun observeConversations(userId: String): Flow<List<AiConversationEntity>>

    @Query("SELECT * FROM ai_conversations WHERE id = :conversationId LIMIT 1")
    suspend fun getConversation(conversationId: String): AiConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: AiConversationEntity)

    @Query("UPDATE ai_conversations SET title = :title, updatedAtMillis = :updatedAt WHERE id = :conversationId")
    suspend fun renameConversation(conversationId: String, title: String, updatedAt: Long)

    @Query("UPDATE ai_conversations SET archived = :archived, updatedAtMillis = :updatedAt WHERE id = :conversationId")
    suspend fun setConversationArchived(conversationId: String, archived: Boolean, updatedAt: Long)

    @Query("DELETE FROM ai_messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: String)

    @Query("DELETE FROM ai_conversations WHERE id = :conversationId")
    suspend fun deleteConversation(conversationId: String)

    @Query("DELETE FROM ai_messages WHERE userId = :userId")
    suspend fun deleteAllMessagesForUser(userId: String)

    @Query("DELETE FROM ai_conversations WHERE userId = :userId")
    suspend fun deleteAllConversationsForUser(userId: String)

    @Transaction
    suspend fun deleteConversationWithMessages(conversationId: String) {
        deleteMessagesForConversation(conversationId)
        deleteConversation(conversationId)
    }

    @Transaction
    suspend fun deleteAllForUser(userId: String) {
        deleteAllMessagesForUser(userId)
        deleteAllConversationsForUser(userId)
    }

    @Query("SELECT * FROM ai_messages WHERE conversationId = :conversationId ORDER BY createdAtMillis ASC LIMIT 300")
    fun observeMessages(conversationId: String): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: AiMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(messages: List<AiMessageEntity>)

    @Query("DELETE FROM ai_messages WHERE conversationId = :conversationId AND createdAtMillis >= :fromMillis")
    suspend fun deleteMessagesFrom(conversationId: String, fromMillis: Long)

    @Query("UPDATE ai_messages SET savedToHistory = 1 WHERE id = :messageId")
    suspend fun markMessageSaved(messageId: String)

    @Query("SELECT * FROM ai_preferences WHERE userId = :userId LIMIT 1")
    fun observePreferences(userId: String): Flow<AiPreferencesEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreferences(prefs: AiPreferencesEntity)
}

@Database(
    entities = [
        LocalCalculationEntity::class,
        TranslationCacheEntity::class,
        AiConversationEntity::class,
        AiMessageEntity::class,
        AiPreferencesEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun localCalculationDao(): LocalCalculationDao
    abstract fun translationCacheDao(): TranslationCacheDao
    abstract fun aiChatDao(): AiChatDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_conversations` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `modeName` TEXT NOT NULL,
                        `archived` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_messages` (
                        `id` TEXT NOT NULL,
                        `conversationId` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `engineLabel` TEXT NOT NULL,
                        `modelId` TEXT NOT NULL,
                        `citationsJson` TEXT NOT NULL,
                        `searchSuggestionsHtml` TEXT NOT NULL,
                        `executedCodeJson` TEXT NOT NULL,
                        `attachmentNamesJson` TEXT NOT NULL,
                        `verificationNote` TEXT NOT NULL,
                        `savedToHistory` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_preferences` (
                        `userId` TEXT NOT NULL,
                        `modelChoiceName` TEXT NOT NULL,
                        `defaultModeName` TEXT NOT NULL,
                        `responseLengthName` TEXT NOT NULL,
                        `responseStyleName` TEXT NOT NULL,
                        `memoryEnabled` INTEGER NOT NULL,
                        `autoVerifyMath` INTEGER NOT NULL,
                        `ttsAutoSpeak` INTEGER NOT NULL,
                        `memoryNotesJson` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "world_tech_calc_offline.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
