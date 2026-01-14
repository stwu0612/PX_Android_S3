package com.ezcaring.px.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ezcaring.px.data.local.dao.SubjectDao
import com.ezcaring.px.data.local.dao.TestResultDao
import com.ezcaring.px.data.local.dao.TestSessionDao
import com.ezcaring.px.data.local.entity.SubjectEntity
import com.ezcaring.px.data.local.entity.TestResultConverters
import com.ezcaring.px.data.local.entity.TestResultEntity
import com.ezcaring.px.data.local.entity.TestSessionEntity

/**
 * EZcaring PX 本地資料庫
 * 
 * 存儲：
 * - 測試結果（從 MQTT 收到）
 * - 測試會話
 * - 受測者資料緩存
 */
@Database(
    entities = [
        TestResultEntity::class,
        TestSessionEntity::class,
        SubjectEntity::class
    ],
    version = 3,  // 升級版本：加入 s3VideoUrl 欄位
    exportSchema = true
)
@TypeConverters(TestResultConverters::class)
abstract class AppDatabase : RoomDatabase() {
    
    abstract fun testResultDao(): TestResultDao
    abstract fun testSessionDao(): TestSessionDao
    abstract fun subjectDao(): SubjectDao
    
    companion object {
        private const val DATABASE_NAME = "ezcaring_px.db"
        
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        // 資料庫升級：v1 -> v2（加入 syncedAt 欄位）
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE test_results ADD COLUMN syncedAt TEXT DEFAULT NULL"
                )
            }
        }
        
        // 資料庫升級：v2 -> v3（加入 s3VideoUrl 欄位）
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE test_results ADD COLUMN s3VideoUrl TEXT DEFAULT NULL"
                )
            }
        }
        
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)  // 加入所有 Migration
                    .fallbackToDestructiveMigration() // 開發階段使用，正式版需要寫 Migration
                    .build()
                INSTANCE = instance
                instance
            }
        }
        
        /**
         * 用於測試的 in-memory database
         */
        fun getInMemoryInstance(context: Context): AppDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                AppDatabase::class.java
            ).build()
        }
    }
}
