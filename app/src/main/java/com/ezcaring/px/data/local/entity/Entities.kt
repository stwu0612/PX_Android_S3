package com.ezcaring.px.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * 測試結果 Entity
 * 存儲從 MQTT 收到的測試結果
 */
@Entity(tableName = "test_results")
@TypeConverters(TestResultConverters::class)
data class TestResultEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // 受測者資訊
    val subjectUlid: String,
    val subjectName: String,
    val subjectAge: Int,
    val gender: String,  // "male" or "female"
    
    // 測試資訊
    val testType: String,  // sit_stand, walk_speed, balance_foot, etc.
    val testUlid: String?,
    val deviceId: String,
    
    // 測試結果
    val resultValue: Double,
    val score: Int?,
    val unit: String,
    
    // 錄影資訊（S3 版本）
    val s3VideoUrl: String?,  // 完整的 S3 影片 URL
    val recordingStartTime: String?,
    val recordingEndTime: String?,
    
    // 向後兼容：舊版 HLS 欄位（將被棄用）
    val hlsStreamName: String? = null,
    
    // 額外數據（JSON 格式存儲）
    val extraData: String? = null,
    
    // 時間戳
    val testDate: String,  // ISO 格式日期
    val createdAt: Long = System.currentTimeMillis(),
    
    // 【新增】同步狀態 - null 表示未同步到後台
    val syncedAt: String? = null
)

/**
 * 測試會話 Entity
 * 記錄一次完整的測試會話（可能包含多個測試項目）
 */
@Entity(tableName = "test_sessions")
data class TestSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // 受測者資訊
    val subjectUlid: String,
    val subjectName: String,
    
    // 會話資訊
    val sessionId: String,
    val deviceId: String,
    
    // SPPB 總分（自動計算）
    val sppbScore: Int? = null,
    
    // 風險等級
    val riskLevel: String? = null,  // "low", "medium", "high"
    
    // 時間戳
    val testDate: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * 受測者 Entity
 * 本地緩存受測者資料
 */
@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey
    val ulid: String,
    
    val name: String,
    val gender: String,
    val birthDate: String,
    val age: Int,
    val idNumber: String? = null,
    
    // 生理數據
    val height: Double? = null,
    val weight: Double? = null,
    val gripStrength: Double? = null,
    val calfCircumference: Double? = null,
    
    // 時間戳
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Type Converters for Room
 */
class TestResultConverters {
    private val gson = Gson()
    
    @TypeConverter
    fun fromStringList(value: List<String>?): String? {
        return value?.let { gson.toJson(it) }
    }
    
    @TypeConverter
    fun toStringList(value: String?): List<String>? {
        return value?.let {
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson(it, type)
        }
    }
    
    @TypeConverter
    fun fromMap(value: Map<String, Any>?): String? {
        return value?.let { gson.toJson(it) }
    }
    
    @TypeConverter
    fun toMap(value: String?): Map<String, Any>? {
        return value?.let {
            val type = object : TypeToken<Map<String, Any>>() {}.type
            gson.fromJson(it, type)
        }
    }
}
