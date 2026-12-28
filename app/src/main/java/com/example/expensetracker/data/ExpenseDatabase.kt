package com.example.expensetracker.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "transactions", indices = [Index(value = ["messageHash"], unique = true)])
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMinor: Long,
    val direction: String,
    val merchant: String?,
    val accountSuffix: String?,
    val reference: String?,
    val messageHash: String,
    val originalMessage: String,
    @androidx.room.ColumnInfo(defaultValue = "'NORMAL'") val treatment: String = "NORMAL",
    @androidx.room.ColumnInfo(defaultValue = "'Uncategorized'") val tag: String = "Uncategorized",
    val recordedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "sms_review")
data class SmsReview(
    @PrimaryKey val key: String,
    val body: String,
    val sender: String,
    val receivedAt: Long,
    val reason: String,
    val resolved: Boolean = false,
)

@Entity(tableName = "tags")
data class TagEntity(@PrimaryKey val name: String)

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY recordedAt DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Query("SELECT * FROM sms_review WHERE resolved = 0 ORDER BY receivedAt DESC")
    fun observeReview(): Flow<List<SmsReview>>
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun stage(message: SmsReview): Long
    @Query("SELECT `key` FROM sms_review WHERE sender = :sender AND body = :body AND receivedAt BETWEEN (:date - 60000) AND (:date + 60000) LIMIT 1")
    suspend fun nearbyReview(sender: String, body: String, date: Long): String?
    @Query("SELECT * FROM sms_review WHERE `key` = :key LIMIT 1")
    suspend fun reviewByKey(key: String): SmsReview?
    @Query("UPDATE sms_review SET resolved = 1 WHERE `key` = :key")
    suspend fun resolve(key: String)
    @Query("UPDATE transactions SET treatment = :treatment WHERE id = :id")
    suspend fun setTreatment(id: Long, treatment: String)
    @Query("SELECT * FROM transactions")
    suspend fun snapshot(): List<TransactionEntity>
    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE")
    fun observeTags(): Flow<List<TagEntity>>
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTag(tag: TagEntity)
    @Query("UPDATE transactions SET merchant = :name, tag = :tag, direction = :direction, treatment = CASE WHEN :direction = 'OUT' AND treatment = 'REFUND' THEN 'NORMAL' ELSE treatment END WHERE id = :id")
    suspend fun updateDetails(id: Long, name: String, tag: String, direction: String)
    @Query("UPDATE transactions SET tag = :tag WHERE id = :id")
    suspend fun setTag(id: Long, tag: String)
    @Delete
    suspend fun delete(transaction: TransactionEntity)
}

@Database(entities = [TransactionEntity::class, SmsReview::class, TagEntity::class], version = 3, exportSchema = true)
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun transactions(): TransactionDao

    companion object {
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN treatment TEXT NOT NULL DEFAULT 'NORMAL'")
                db.execSQL("CREATE TABLE IF NOT EXISTS sms_review (`key` TEXT NOT NULL PRIMARY KEY, body TEXT NOT NULL, sender TEXT NOT NULL, receivedAt INTEGER NOT NULL, reason TEXT NOT NULL, resolved INTEGER NOT NULL)")
            }
        }

        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN tag TEXT NOT NULL DEFAULT 'Uncategorized'")
                db.execSQL("CREATE TABLE IF NOT EXISTS tags (name TEXT NOT NULL PRIMARY KEY)")
            }
        }
        @Volatile private var instance: ExpenseDatabase? = null
        fun get(context: Context): ExpenseDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, ExpenseDatabase::class.java, "expenses.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
        }
    }
}
