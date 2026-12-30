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
    @androidx.room.ColumnInfo(defaultValue = "0") val reviewed: Boolean = false,
    @androidx.room.ColumnInfo(defaultValue = "'SMS'") val source: String = "SMS",
    val importNote: String? = null,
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

@Entity(tableName = "merchant_rules", primaryKeys = ["sourceKey", "direction"])
data class MerchantRule(
    val sourceKey: String,
    val direction: String,
    val name: String,
    val tag: String,
)

@Entity(tableName = "email_imports")
data class EmailImport(
    @PrimaryKey val key: String,
    val mailbox: String,
    val messageId: String,
    val state: String,
    val transactionId: Long?,
    val reason: String?,
)

@Dao
interface TransactionDao {
    @Query("SELECT * FROM email_imports WHERE `key` = :key LIMIT 1")
    suspend fun emailImport(key: String): EmailImport?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordEmail(value: EmailImport)

    @Query("SELECT * FROM merchant_rules ORDER BY sourceKey, direction")
    fun observeRules(): Flow<List<MerchantRule>>
    @Query("SELECT * FROM merchant_rules")
    suspend fun rulesSnapshot(): List<MerchantRule>
    @Query("SELECT * FROM transactions WHERE tag = 'Uncategorized'")
    suspend fun uncategorized(): List<TransactionEntity>
    @Query("UPDATE transactions SET tag = :tag WHERE id = :id AND tag = 'Uncategorized'")
    suspend fun assignRuleTag(id: Long, tag: String): Int
    @Query("SELECT * FROM merchant_rules WHERE sourceKey = :sourceKey AND direction = :direction LIMIT 1")
    suspend fun rule(sourceKey: String, direction: String): MerchantRule?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveRule(rule: MerchantRule)
    @Query("DELETE FROM merchant_rules WHERE sourceKey = :sourceKey AND direction = :direction")
    suspend fun deleteRule(sourceKey: String, direction: String)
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
    @Query("UPDATE transactions SET reviewed = 1 WHERE id = :id")
    suspend fun markReviewed(id: Long)
    @Delete
    suspend fun delete(transaction: TransactionEntity)
}

@Database(entities = [TransactionEntity::class, SmsReview::class, TagEntity::class, MerchantRule::class, EmailImport::class], version = 6, exportSchema = true)
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun transactions(): TransactionDao

    companion object {
        val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN source TEXT NOT NULL DEFAULT 'SMS'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN importNote TEXT")
                db.execSQL("UPDATE transactions SET source = 'MANUAL' WHERE originalMessage = 'Added manually'")
                db.execSQL("CREATE TABLE IF NOT EXISTS email_imports (`key` TEXT NOT NULL, mailbox TEXT NOT NULL, messageId TEXT NOT NULL, state TEXT NOT NULL, transactionId INTEGER, reason TEXT, PRIMARY KEY(`key`))")
            }
        }

        val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN reviewed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE transactions SET reviewed = 1")
            }
        }
        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS merchant_rules (sourceKey TEXT NOT NULL, direction TEXT NOT NULL, name TEXT NOT NULL, tag TEXT NOT NULL, PRIMARY KEY(sourceKey, direction))")
            }
        }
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
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6).build().also { instance = it }
        }
    }
}
