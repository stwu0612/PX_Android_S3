package com.ezcaring.px.data.api

import retrofit2.Response
import retrofit2.http.*

/**
 * 與 Web 管理後台同步的 API 服務
 * 後台網址: https://ez-caring.vercel.app
 */
interface SyncApiService {
    
    /**
     * 同步受測者資料
     */
    @POST("api/sync/subjects")
    suspend fun syncSubjects(@Body request: SyncSubjectsRequest): Response<SyncResponse>
    
    /**
     * 同步測試結果
     */
    @POST("api/sync/results")
    suspend fun syncResults(@Body request: SyncResultsRequest): Response<SyncResponse>
    
    /**
     * 取得受測者列表（從 Web 下載）
     */
    @GET("api/sync/subjects")
    suspend fun getSubjects(
        @Query("since") since: String? = null,
        @Query("limit") limit: Int = 100
    ): Response<SyncDataResponse<SubjectSyncData>>
    
    /**
     * 取得測試結果（從 Web 下載）
     */
    @GET("api/sync/results")
    suspend fun getResults(
        @Query("subject_ulid") subjectUlid: String? = null,
        @Query("since") since: String? = null,
        @Query("limit") limit: Int = 100
    ): Response<SyncDataResponse<TestResultSyncData>>
}

// ============== 請求 DTOs ==============

data class SyncSubjectsRequest(
    val device_id: String,
    val subjects: List<SubjectSyncData>
)

data class SyncResultsRequest(
    val device_id: String,
    val results: List<TestResultSyncData>
)

// ============== 同步資料格式 ==============

data class SubjectSyncData(
    val ulid: String,
    val name: String,
    val id_number: String? = null,
    val gender: String? = null,
    val birth_date: String? = null,
    val age: Int? = null,
    val height: Double? = null,
    val weight: Double? = null
)

data class TestResultSyncData(
    val ulid: String,
    val subject_ulid: String,
    val subject_name: String? = null,      // 受測者姓名
    val subject_age: Int? = null,          // 受測者年齡
    val subject_gender: String? = null,    // 受測者性別 (male/female)
    val test_type: String,
    val test_name: String? = null,
    val result_value: Double,
    val result_unit: String,
    val s3_video_url: String? = null,      // S3 影片 URL
    val recording_start_time: String? = null,
    val recording_end_time: String? = null,
    val device_id: String? = null,
    val tested_at: String
)

// ============== 回應 DTOs ==============

data class SyncResponse(
    val success: Boolean,
    val synced: Int? = null,
    val total: Int? = null,
    val errors: List<SyncError>? = null,
    val error: String? = null
)

data class SyncError(
    val ulid: String,
    val error: String
)

data class SyncDataResponse<T>(
    val success: Boolean,
    val data: List<T>? = null,
    val count: Int? = null,
    val error: String? = null
)
