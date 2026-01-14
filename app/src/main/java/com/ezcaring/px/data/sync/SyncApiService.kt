package com.ezcaring.px.data.sync

import retrofit2.Response
import retrofit2.http.*

/**
 * 後台同步 API
 */
interface SyncApiService {
    
    /**
     * 上傳受測者資料
     */
    @POST("api/sync/subjects")
    suspend fun syncSubjects(
        @Body request: SyncSubjectsRequest
    ): Response<SyncResponse>
    
    /**
     * 上傳測試結果
     */
    @POST("api/sync/results")
    suspend fun syncResults(
        @Body request: SyncResultsRequest
    ): Response<SyncResponse>
    
    /**
     * 下載受測者資料
     */
    @GET("api/sync/subjects")
    suspend fun getSubjects(
        @Query("since") since: String? = null,
        @Query("limit") limit: Int = 100
    ): Response<GetSubjectsResponse>
    
    /**
     * 下載測試結果
     */
    @GET("api/sync/results")
    suspend fun getResults(
        @Query("subject_ulid") subjectUlid: String? = null,
        @Query("since") since: String? = null,
        @Query("limit") limit: Int = 100
    ): Response<GetResultsResponse>
}

// ==================== Request 資料類別 ====================

data class SyncSubjectsRequest(
    val device_id: String,
    val subjects: List<SubjectSyncData>
)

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

data class SyncResultsRequest(
    val device_id: String,
    val results: List<TestResultSyncData>
)

data class TestResultSyncData(
    val ulid: String,
    val subject_ulid: String,
    val subject_name: String? = null,
    val subject_age: Int? = null,
    val subject_gender: String? = null,
    val test_type: String,
    val test_name: String? = null,
    val result_value: Double,
    val result_unit: String,
    val s3_video_url: String? = null,
    val recording_start_time: String? = null,
    val recording_end_time: String? = null,
    val tested_at: String
)

// ==================== Response 資料類別 ====================

data class SyncResponse(
    val success: Boolean,
    val synced: Int = 0,
    val total: Int = 0,
    val errors: List<SyncError>? = null
)

data class SyncError(
    val ulid: String,
    val error: String
)

data class GetSubjectsResponse(
    val success: Boolean,
    val data: List<SubjectData>? = null,
    val count: Int = 0,
    val error: String? = null
)

data class SubjectData(
    val id: String,
    val ulid: String,
    val name: String,
    val id_number: String? = null,
    val gender: String? = null,
    val birth_date: String? = null,
    val age: Int? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val test_count: Int = 0,
    val created_at: String,
    val updated_at: String
)

data class GetResultsResponse(
    val success: Boolean,
    val data: List<TestResultData>? = null,
    val count: Int = 0,
    val error: String? = null
)

data class TestResultData(
    val id: String,
    val ulid: String,
    val subject_id: String? = null,
    val subject_ulid: String,
    val test_type: String,
    val test_name: String? = null,
    val result_value: Double,
    val result_unit: String,
    val s3_video_url: String? = null,
    val recording_start_time: String? = null,
    val recording_end_time: String? = null,
    val device_id: String? = null,
    val tested_at: String,
    val synced_at: String? = null,
    val created_at: String
)
