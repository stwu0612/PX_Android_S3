package com.ezcaring.px.data.sync

import android.content.Context
import android.util.Log
import com.ezcaring.px.data.local.AppDatabase
import com.ezcaring.px.data.local.entity.SubjectEntity
import com.ezcaring.px.data.local.entity.TestResultEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

/**
 * 同步 Repository
 * 
 * 使用方式：
 * val syncRepo = SyncRepository(context)
 * syncRepo.uploadAll()  // 上傳所有資料
 */
class SyncRepository(
    private val context: Context,
    private val baseUrl: String = "https://your-domain.com/"  // ⚠️ 改成你的後台網址
) {
    companion object {
        private const val TAG = "SyncRepository"
        private const val PREF_NAME = "px_sync_prefs"
        private const val KEY_LAST_SYNC_SUBJECTS = "last_sync_subjects"
        private const val KEY_LAST_SYNC_RESULTS = "last_sync_results"
        private const val KEY_DEVICE_ID = "device_id"
    }
    
    private val database = AppDatabase.getInstance(context)
    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    
    // Retrofit API Service
    private val apiService: SyncApiService by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
        
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SyncApiService::class.java)
    }
    
    // 設備 ID (自動生成並儲存)
    private val deviceId: String
        get() = prefs.getString(KEY_DEVICE_ID, null) ?: run {
            val id = "px-device-${UUID.randomUUID().toString().take(8)}"
            prefs.edit().putString(KEY_DEVICE_ID, id).apply()
            id
        }
    
    // ==================== 上傳功能 ====================
    
    /**
     * 上傳所有未同步的資料
     */
    suspend fun uploadAll(): SyncResult = withContext(Dispatchers.IO) {
        val subjectsResult = uploadSubjects()
        val resultsResult = uploadResults()
        
        val totalSynced = when {
            subjectsResult is SyncResult.Success && resultsResult is SyncResult.Success -> 
                subjectsResult.count + resultsResult.count
            subjectsResult is SyncResult.Success -> subjectsResult.count
            resultsResult is SyncResult.Success -> resultsResult.count
            else -> 0
        }
        
        val errors = mutableListOf<String>()
        if (subjectsResult is SyncResult.Error) errors.add("受測者: ${subjectsResult.message}")
        if (resultsResult is SyncResult.Error) errors.add("測試結果: ${resultsResult.message}")
        
        if (errors.isEmpty()) {
            SyncResult.Success(totalSynced, "全部同步完成")
        } else {
            SyncResult.PartialSuccess(totalSynced, errors.joinToString("; "))
        }
    }
    
    /**
     * 上傳受測者資料
     */
    suspend fun uploadSubjects(): SyncResult = withContext(Dispatchers.IO) {
        try {
            val subjects = database.subjectDao().getAllSubjectsList()
            
            if (subjects.isEmpty()) {
                return@withContext SyncResult.Success(0, "沒有需要同步的受測者")
            }
            
            val syncData = subjects.map { it.toSyncData() }
            val request = SyncSubjectsRequest(device_id = deviceId, subjects = syncData)
            
            val response = apiService.syncSubjects(request)
            
            if (response.isSuccessful && response.body()?.success == true) {
                val body = response.body()!!
                Log.i(TAG, "同步受測者成功: ${body.synced}/${body.total}")
                prefs.edit().putLong(KEY_LAST_SYNC_SUBJECTS, System.currentTimeMillis()).apply()
                SyncResult.Success(body.synced, "同步成功")
            } else {
                val error = response.body()?.errors?.firstOrNull()?.error ?: response.message()
                SyncResult.Error("同步失敗: $error")
            }
        } catch (e: Exception) {
            Log.e(TAG, "同步受測者失敗", e)
            SyncResult.Error("網路錯誤: ${e.message}")
        }
    }
    
    /**
     * 上傳測試結果
     */
    suspend fun uploadResults(): SyncResult = withContext(Dispatchers.IO) {
        try {
            val results = database.testResultDao().getUnsyncedResults()
            
            if (results.isEmpty()) {
                return@withContext SyncResult.Success(0, "沒有需要同步的測試結果")
            }
            
            val syncData = results.map { it.toSyncData() }
            val request = SyncResultsRequest(device_id = deviceId, results = syncData)
            
            val response = apiService.syncResults(request)
            
            if (response.isSuccessful && response.body()?.success == true) {
                val body = response.body()!!
                Log.i(TAG, "同步測試結果成功: ${body.synced}/${body.total}")
                
                // 標記已同步
                val syncedIds = results.map { it.id }
                database.testResultDao().markAsSynced(syncedIds, dateFormat.format(Date()))
                
                prefs.edit().putLong(KEY_LAST_SYNC_RESULTS, System.currentTimeMillis()).apply()
                SyncResult.Success(body.synced, "同步成功")
            } else {
                val error = response.body()?.errors?.firstOrNull()?.error ?: response.message()
                SyncResult.Error("同步失敗: $error")
            }
        } catch (e: Exception) {
            Log.e(TAG, "同步測試結果失敗", e)
            SyncResult.Error("網路錯誤: ${e.message}")
        }
    }
    
    // ==================== 下載功能 ====================
    
    /**
     * 從後台下載受測者（增量同步）
     */
    suspend fun downloadSubjects(): SyncResult = withContext(Dispatchers.IO) {
        try {
            val lastSync = prefs.getLong(KEY_LAST_SYNC_SUBJECTS, 0)
            val since = if (lastSync > 0) dateFormat.format(Date(lastSync)) else null
            
            val response = apiService.getSubjects(since = since)
            
            if (response.isSuccessful && response.body()?.success == true) {
                val subjects = response.body()!!.data ?: emptyList()
                
                subjects.forEach { data ->
                    database.subjectDao().insert(data.toEntity())
                }
                
                prefs.edit().putLong(KEY_LAST_SYNC_SUBJECTS, System.currentTimeMillis()).apply()
                SyncResult.Success(subjects.size, "下載 ${subjects.size} 筆受測者")
            } else {
                SyncResult.Error("下載失敗: ${response.message()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "下載受測者失敗", e)
            SyncResult.Error("網路錯誤: ${e.message}")
        }
    }
    
    /**
     * 取得未同步數量
     */
    suspend fun getUnsyncedCount(): Int = withContext(Dispatchers.IO) {
        database.testResultDao().getUnsyncedCount()
    }
    
    // ==================== 轉換函數 ====================
    
    /** SubjectEntity -> API 格式 */
    private fun SubjectEntity.toSyncData() = SubjectSyncData(
        ulid = ulid,
        name = name,
        id_number = idNumber,
        gender = gender,
        birth_date = birthDate,
        age = age,
        height = height,
        weight = weight
    )
    
    /** TestResultEntity -> API 格式 */
    private fun TestResultEntity.toSyncData() = TestResultSyncData(
        ulid = testUlid ?: "test-${id}",  // 使用 testUlid，如果沒有就用 id
        subject_ulid = subjectUlid,
        subject_name = subjectName,
        subject_age = subjectAge,
        subject_gender = gender,
        test_type = testType,
        test_name = getTestName(testType),
        result_value = resultValue,
        result_unit = unit,
        s3_video_url = s3VideoUrl,
        recording_start_time = recordingStartTime,
        recording_end_time = recordingEndTime,
        tested_at = testDate
    )
    
    /** API 格式 -> SubjectEntity */
    private fun SubjectData.toEntity() = SubjectEntity(
        ulid = ulid,
        name = name,
        idNumber = id_number,
        gender = gender ?: "male",
        birthDate = birth_date ?: "",
        age = age ?: 0,
        height = height,
        weight = weight,
        createdAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis()
    )
    
    /** 取得測試類型中文名稱 */
    private fun getTestName(testType: String): String {
        return when (testType) {
            "sit_stand", "chair_stand" -> "椅子坐站測試"
            "walk_speed" -> "步行速度測試"
            "balance_foot" -> "平衡測試-雙腳並排"
            "balance_half_foot" -> "平衡測試-半腳並排"
            "balance_heel_toe" -> "平衡測試-足跟對足尖"
            "one_leg_stand" -> "單腳站立測試"
            "functional_reach" -> "功能性前伸測試"
            "gait_standing" -> "步態分析"
            else -> testType
        }
    }
}

/**
 * 同步結果
 */
sealed class SyncResult {
    data class Success(val count: Int, val message: String) : SyncResult()
    data class PartialSuccess(val count: Int, val message: String) : SyncResult()
    data class Error(val message: String) : SyncResult()
    
    val isSuccess: Boolean get() = this is Success || this is PartialSuccess
}
