package com.ezcaring.px.data.repository

import android.util.Log
import com.ezcaring.px.data.api.*
import com.ezcaring.px.data.model.ApiResult
import com.ezcaring.px.data.model.ExamItem
import com.ezcaring.px.data.model.TestTakerResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

/**
 * 同步 Repository
 * 負責將本地資料同步到 Web 管理後台
 */
class SyncRepository {
    
    companion object {
        private const val TAG = "SyncRepository"
    }
    
    private val syncApi: SyncApiService by lazy {
        SyncConfig.getSyncApiService()
    }
    
    /**
     * 同步單個測試結果到 Web
     */
    suspend fun syncTestResult(
        testResultUlid: String,
        subjectUlid: String,
        subjectName: String? = null,
        subjectAge: Int? = null,
        subjectGender: String? = null,
        testType: String,
        testName: String,
        resultValue: Double,
        resultUnit: String,
        s3VideoUrl: String? = null,
        recordingStartTime: String? = null,
        recordingEndTime: String? = null,
        testedAt: String? = null
    ): ApiResult<SyncResponse> = withContext(Dispatchers.IO) {
        try {
            val deviceId = SyncConfig.getDeviceId()
            val now = testedAt ?: getCurrentISOTime()
            
            val request = SyncResultsRequest(
                device_id = deviceId,
                results = listOf(
                    TestResultSyncData(
                        ulid = testResultUlid,
                        subject_ulid = subjectUlid,
                        subject_name = subjectName,
                        subject_age = subjectAge,
                        subject_gender = subjectGender,
                        test_type = testType,
                        test_name = testName,
                        result_value = resultValue,
                        result_unit = resultUnit,
                        s3_video_url = s3VideoUrl,
                        recording_start_time = recordingStartTime,
                        recording_end_time = recordingEndTime,
                        device_id = deviceId,
                        tested_at = now
                    )
                )
            )
            
            Log.d(TAG, "同步測試結果: $testType = $resultValue $resultUnit")
            Log.d(TAG, "  受測者: $subjectName (${subjectAge}歲, $subjectGender)")
            Log.d(TAG, "  S3 Video: $s3VideoUrl")
            
            val response = syncApi.syncResults(request)
            
            if (response.isSuccessful && response.body()?.success == true) {
                Log.d(TAG, "✓ 測試結果同步成功")
                SyncConfig.saveLastSyncTime(System.currentTimeMillis())
                ApiResult.Success(response.body()!!)
            } else {
                val errorMsg = response.body()?.error ?: response.message()
                Log.e(TAG, "✗ 測試結果同步失敗: $errorMsg")
                ApiResult.Error(errorMsg)
            }
        } catch (e: Exception) {
            Log.e(TAG, "✗ 測試結果同步異常: ${e.message}", e)
            ApiResult.Error(e.message ?: "同步失敗")
        }
    }
    
    /**
     * 批量同步測試結果
     */
    suspend fun syncTestResults(results: List<TestResultSyncData>): ApiResult<SyncResponse> = 
        withContext(Dispatchers.IO) {
            try {
                if (results.isEmpty()) {
                    return@withContext ApiResult.Success(SyncResponse(success = true, synced = 0, total = 0))
                }
                
                val deviceId = SyncConfig.getDeviceId()
                val request = SyncResultsRequest(
                    device_id = deviceId,
                    results = results
                )
                
                Log.d(TAG, "批量同步 ${results.size} 筆測試結果")
                
                val response = syncApi.syncResults(request)
                
                if (response.isSuccessful && response.body()?.success == true) {
                    Log.d(TAG, "✓ 批量同步成功: ${response.body()?.synced}/${response.body()?.total}")
                    SyncConfig.saveLastSyncTime(System.currentTimeMillis())
                    ApiResult.Success(response.body()!!)
                } else {
                    val errorMsg = response.body()?.error ?: response.message()
                    Log.e(TAG, "✗ 批量同步失敗: $errorMsg")
                    ApiResult.Error(errorMsg)
                }
            } catch (e: Exception) {
                Log.e(TAG, "✗ 批量同步異常: ${e.message}", e)
                ApiResult.Error(e.message ?: "同步失敗")
            }
        }
    
    /**
     * 同步受測者資料
     */
    suspend fun syncSubject(subject: TestTakerResource): ApiResult<SyncResponse> = 
        withContext(Dispatchers.IO) {
            try {
                val deviceId = SyncConfig.getDeviceId()
                
                val request = SyncSubjectsRequest(
                    device_id = deviceId,
                    subjects = listOf(
                        SubjectSyncData(
                            ulid = subject.ulid,
                            name = subject.name,
                            gender = subject.genderType,
                            birth_date = subject.birthDate,
                            age = subject.age,
                            height = subject.height,
                            weight = subject.weight
                        )
                    )
                )
                
                Log.d(TAG, "同步受測者: ${subject.name}")
                
                val response = syncApi.syncSubjects(request)
                
                if (response.isSuccessful && response.body()?.success == true) {
                    Log.d(TAG, "✓ 受測者同步成功")
                    ApiResult.Success(response.body()!!)
                } else {
                    val errorMsg = response.body()?.error ?: response.message()
                    Log.e(TAG, "✗ 受測者同步失敗: $errorMsg")
                    ApiResult.Error(errorMsg)
                }
            } catch (e: Exception) {
                Log.e(TAG, "✗ 受測者同步異常: ${e.message}", e)
                ApiResult.Error(e.message ?: "同步失敗")
            }
        }
    
    /**
     * 批量同步受測者
     */
    suspend fun syncSubjects(subjects: List<SubjectSyncData>): ApiResult<SyncResponse> = 
        withContext(Dispatchers.IO) {
            try {
                if (subjects.isEmpty()) {
                    return@withContext ApiResult.Success(SyncResponse(success = true, synced = 0, total = 0))
                }
                
                val deviceId = SyncConfig.getDeviceId()
                val request = SyncSubjectsRequest(
                    device_id = deviceId,
                    subjects = subjects
                )
                
                Log.d(TAG, "批量同步 ${subjects.size} 位受測者")
                
                val response = syncApi.syncSubjects(request)
                
                if (response.isSuccessful && response.body()?.success == true) {
                    Log.d(TAG, "✓ 受測者批量同步成功")
                    ApiResult.Success(response.body()!!)
                } else {
                    val errorMsg = response.body()?.error ?: response.message()
                    Log.e(TAG, "✗ 受測者批量同步失敗: $errorMsg")
                    ApiResult.Error(errorMsg)
                }
            } catch (e: Exception) {
                Log.e(TAG, "✗ 受測者批量同步異常: ${e.message}", e)
                ApiResult.Error(e.message ?: "同步失敗")
            }
        }
    
    /**
     * 從 ExamItem 轉換為同步用的 test_type
     */
    fun examItemToTestType(examItem: ExamItem): String {
        return when (examItem) {
            ExamItem.CHAIR_STAND -> "sit_stand"
            ExamItem.WALKING_SPEED -> "walk_speed"
            ExamItem.BALANCE -> "balance_foot"
            ExamItem.BALANCE_SEMI_TANDEM -> "balance_half_foot"
            ExamItem.BALANCE_FULL_TANDEM -> "balance_heel_toe"
            ExamItem.SINGLE_LEG_STAND -> "one_leg_stand"
            ExamItem.FUNCTIONAL_REACH -> "functional_reach"
            ExamItem.GAIT_ANALYSIS -> "gait_standing"
        }
    }
    
    /**
     * 從 ExamItem 取得單位
     */
    fun examItemToUnit(examItem: ExamItem): String {
        return when (examItem) {
            ExamItem.CHAIR_STAND -> "秒"
            ExamItem.WALKING_SPEED -> "m/s"
            ExamItem.BALANCE, ExamItem.BALANCE_SEMI_TANDEM, ExamItem.BALANCE_FULL_TANDEM -> "秒"
            ExamItem.SINGLE_LEG_STAND -> "秒"
            ExamItem.FUNCTIONAL_REACH -> "cm"
            ExamItem.GAIT_ANALYSIS -> "度"
        }
    }
    
    /**
     * 取得當前 ISO 時間格式
     */
    private fun getCurrentISOTime(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
    
    /**
     * 產生 ULID
     */
    fun generateUlid(): String {
        // 簡化版 ULID：時間戳 + 隨機字串
        val timestamp = System.currentTimeMillis().toString(32).uppercase()
        val random = (1..10)
            .map { "0123456789ABCDEFGHJKMNPQRSTVWXYZ".random() }
            .joinToString("")
        return (timestamp + random).take(26).padStart(26, '0')
    }
}
