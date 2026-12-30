package com.example.data.local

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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_questions")
data class SavedQuestionEntity(
    @PrimaryKey val questionId: Int,
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_books")
data class SavedBookEntity(
    @PrimaryKey val bookId: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "alert_rules")
data class AlertRuleEntity(
    @PrimaryKey val domainName: String,
    val enabled: Boolean,
    val absoluteThresholdPct: Double,
    val historicalZScoreThreshold: Double,
    val minPersistenceDays: Int,
    val minSeverityName: String,
    val includeIndonesia: Boolean,
    val includeInternational: Boolean,
    val minConfidencePct: Int
)

@Entity(tableName = "interest_prefs")
data class InterestPrefEntity(
    @PrimaryKey val topicId: String,
    val enabled: Boolean
)

@Entity(tableName = "api_cache")
data class ApiCacheEntity(
    @PrimaryKey val sourceKey: String,
    val rawJson: String,
    val fetchedAtMillis: Long
)

@Entity(tableName = "user_prefs")
data class UserPrefEntity(
    @PrimaryKey val prefKey: String,
    val prefValue: String
)

@Entity(tableName = "edition_history")
data class EditionHistoryEntity(
    @PrimaryKey val editionId: String,
    val dateLabel: String,
    val cycleLabel: String,
    val articleCount: Int,
    val suppressedCount: Int,
    val sourceMode: String,
    val syncedAtMillis: Long
)

@Entity(tableName = "research_notes")
data class ResearchNoteEntity(
    @PrimaryKey val itemId: String,
    val noteText: String,
    val linkedItemIdsCsv: String,
    val updatedAtMillis: Long
)

@Dao
interface MeridianDao {
    @Query("SELECT questionId FROM saved_questions ORDER BY savedAtMillis DESC")
    fun observeSavedQuestionIds(): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveQuestion(entity: SavedQuestionEntity)

    @Query("DELETE FROM saved_questions WHERE questionId = :questionId")
    suspend fun deleteSavedQuestion(questionId: Int)

    @Query("SELECT bookId FROM saved_books ORDER BY savedAtMillis DESC")
    fun observeSavedBookIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBook(entity: SavedBookEntity)

    @Query("DELETE FROM saved_books WHERE bookId = :bookId")
    suspend fun deleteSavedBook(bookId: String)

    @Query("SELECT * FROM alert_rules")
    fun observeAlertRules(): Flow<List<AlertRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlertRule(entity: AlertRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlertRules(entities: List<AlertRuleEntity>)

    @Query("DELETE FROM alert_rules")
    suspend fun clearAlertRules()

    @Query("SELECT * FROM interest_prefs")
    fun observeInterestPrefs(): Flow<List<InterestPrefEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInterestPref(entity: InterestPrefEntity)

    @Query("SELECT * FROM api_cache WHERE sourceKey = :sourceKey LIMIT 1")
    suspend fun getApiCache(sourceKey: String): ApiCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApiCache(entity: ApiCacheEntity)

    @Query("DELETE FROM api_cache WHERE sourceKey != :keepKey")
    suspend fun purgeLegacyCacheExcept(keepKey: String)

    @Query("SELECT * FROM user_prefs")
    fun observeUserPrefs(): Flow<List<UserPrefEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserPref(entity: UserPrefEntity)

    @Query("SELECT * FROM edition_history ORDER BY syncedAtMillis DESC LIMIT 30")
    fun observeEditionHistory(): Flow<List<EditionHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEditionHistory(entity: EditionHistoryEntity)

    @Query("SELECT * FROM research_notes ORDER BY updatedAtMillis DESC")
    fun observeResearchNotes(): Flow<List<ResearchNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResearchNote(entity: ResearchNoteEntity)

    @Query("DELETE FROM research_notes WHERE itemId = :itemId")
    suspend fun deleteResearchNote(itemId: String)
}

@Database(
    entities = [
        SavedQuestionEntity::class,
        SavedBookEntity::class,
        AlertRuleEntity::class,
        InterestPrefEntity::class,
        ApiCacheEntity::class,
        UserPrefEntity::class,
        EditionHistoryEntity::class,
        ResearchNoteEntity::class
    ],
    version = 5,
    exportSchema = true
)
abstract class MeridianDatabase : RoomDatabase() {
    abstract fun meridianDao(): MeridianDao

    companion object {
        @Volatile
        private var INSTANCE: MeridianDatabase? = null

        /**
         * Explicit non-destructive migration preserving all bookmarks, alert rules, and cached data.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_prefs` (
                        `prefKey` TEXT NOT NULL,
                        `prefValue` TEXT NOT NULL,
                        PRIMARY KEY(`prefKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Phase 6 explicit non-destructive migration adding local 8-hour edition history table.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `edition_history` (
                        `editionId` TEXT NOT NULL,
                        `dateLabel` TEXT NOT NULL,
                        `cycleLabel` TEXT NOT NULL,
                        `articleCount` INTEGER NOT NULL,
                        `suppressedCount` INTEGER NOT NULL,
                        `sourceMode` TEXT NOT NULL,
                        `syncedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`editionId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `research_notes` (
                        `itemId` TEXT NOT NULL,
                        `noteText` TEXT NOT NULL,
                        `linkedItemIdsCsv` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`itemId`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): MeridianDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MeridianDatabase::class.java,
                    "meridian_local.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
