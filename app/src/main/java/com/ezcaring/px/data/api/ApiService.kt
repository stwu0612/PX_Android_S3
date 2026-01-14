package com.ezcaring.px.data.api

import com.ezcaring.px.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    
    // ============== 認證 ==============
    
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>
    
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<RegisterResponse>
    
    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<LoginResponse>
    
    @POST("auth/logout")
    suspend fun logout(): Response<Unit>
    
    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<Unit>
    
    @POST("auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<Unit>
    
    // ============== 使用者 ==============
    
    @GET("users/profile")
    suspend fun getProfile(): Response<ProfileResource>
    
    @PUT("users/profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): Response<ProfileResource>
    
    @PUT("users/password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<Unit>
    
    @DELETE("users/account")
    suspend fun deleteAccount(): Response<Unit>
    
    // ============== 設備 ==============
    
    @GET("devices")
    suspend fun getDevices(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): Response<PaginatedResponse<DeviceResource>>
    
    @POST("devices")
    suspend fun addDevice(@Body request: AddDeviceRequest): Response<AddDeviceResponse>
    
    @PUT("devices/{ulid}/provisioning-completed")
    suspend fun provisioningCompleted(@Path("ulid") ulid: String): Response<Unit>
    
    @PUT("devices/{ulid}")
    suspend fun updateDevice(
        @Path("ulid") ulid: String,
        @Body request: UpdateDeviceRequest
    ): Response<DeviceResource>
    
    @DELETE("devices/{ulid}")
    suspend fun deleteDevice(@Path("ulid") ulid: String): Response<Unit>
    
    @GET("devices/testing")
    suspend fun getTestingDevice(): Response<IsTestingDeviceResponse?>
    
    @PUT("devices/{ulid}/set-testing")
    suspend fun setTestingDevice(@Path("ulid") ulid: String): Response<Unit>
    
    // ============== 受測者 ==============
    
    @GET("test-takers")
    suspend fun getTestTakers(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20,
        @Query("search") search: String? = null
    ): Response<PaginatedResponse<TestTakerResource>>
    
    @GET("test-takers/{ulid}")
    suspend fun getTestTaker(@Path("ulid") ulid: String): Response<TestTakerResource>
    
    @POST("test-takers")
    suspend fun addTestTaker(@Body request: AddTestTakerRequest): Response<TestTakerResource>
    
    @PUT("test-takers/{ulid}")
    suspend fun updateTestTaker(
        @Path("ulid") ulid: String,
        @Body request: UpdateTestTakerRequest
    ): Response<TestTakerResource>
    
    @DELETE("test-takers/{ulid}")
    suspend fun deleteTestTaker(@Path("ulid") ulid: String): Response<Unit>
    
    // ============== 測試人員 ==============
    
    @GET("test-assistants")
    suspend fun getTestAssistants(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20,
        @Query("search") search: String? = null
    ): Response<PaginatedResponse<TestAssistantResource>>
    
    @POST("test-assistants")
    suspend fun addTestAssistant(@Body request: AddTestAssistantRequest): Response<TestAssistantResource>
    
    @DELETE("test-assistants/{ulid}")
    suspend fun deleteTestAssistant(@Path("ulid") ulid: String): Response<Unit>
    
    // ============== 測試流程 ==============
    
    @POST("exams")
    suspend fun createExam(@Body request: CreateExamRequest): Response<ExamResponse>
    
    @GET("exams/{ulid}")
    suspend fun getExam(@Path("ulid") ulid: String): Response<ExamResponse>
    
    @POST("exams/{ulid}/enter-testing-unit")
    suspend fun enterTestingUnit(
        @Path("ulid") ulid: String,
        @Body request: TestingUnitRequest
    ): Response<Unit>
    
    @POST("exams/{ulid}/start-testing-unit")
    suspend fun startTestingUnit(
        @Path("ulid") ulid: String,
        @Body request: TestingUnitRequest
    ): Response<Unit>
    
    @GET("exams/{ulid}/testing-unit-webrtc")
    suspend fun getTestingUnitWebRTC(
        @Path("ulid") ulid: String,
        @Query("testingUnit") testingUnit: String
    ): Response<TestingUnitWebRTCResource>
    
    @GET("exams/{ulid}/testing-unit-completion")
    suspend fun getTestingUnitCompletion(
        @Path("ulid") ulid: String,
        @Query("testingUnit") testingUnit: String
    ): Response<CompletionResult>
    
    @POST("exams/{ulid}/mark-uncompleted")
    suspend fun markTestingUnitUncompleted(
        @Path("ulid") ulid: String,
        @Body request: TestingUnitRequest
    ): Response<Unit>
    
    @POST("exams/{ulid}/complete")
    suspend fun completeExam(@Path("ulid") ulid: String): Response<ExamResponse>
    
    // ============== 生理量測 ==============
    
    @GET("test-takers/{ulid}/biometric-records")
    suspend fun getBiometricRecords(
        @Path("ulid") testTakerUlid: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): Response<PaginatedResponse<BiometricRecord>>
    
    @POST("test-takers/{ulid}/biometric-records")
    suspend fun addBiometricRecord(
        @Path("ulid") testTakerUlid: String,
        @Body request: AddBiometricRecordRequest
    ): Response<BiometricRecord>
}

// ============== Request DTOs ==============

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
    val user: ProfileResource
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

data class RegisterResponse(
    val token: String
)

data class RefreshTokenRequest(
    val refreshToken: String
)

data class ForgotPasswordRequest(
    val email: String
)

data class ResetPasswordRequest(
    val token: String,
    val newPassword: String
)

data class UpdateProfileRequest(
    val name: String
)

data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String
)

data class AddDeviceRequest(
    val deviceModelCode: String,
    val name: String,
    val wifiSsid: String
)

// POST /devices 回傳（包含 AWS 憑證）
data class AddDeviceResponse(
    val ulid: String,
    val deviceId: String,
    val awsIotEndpoint: String,
    val certificatePem: String,
    val privateKey: String
)

data class UpdateDeviceRequest(
    val name: String
)

data class AddTestTakerRequest(
    val name: String,
    val genderType: String,
    val birthDate: String
)

data class UpdateTestTakerRequest(
    val name: String? = null,
    val genderType: String? = null,
    val birthDate: String? = null,
    val height: Double? = null,
    val weight: Double? = null
)

data class AddTestAssistantRequest(
    val name: String,
    val employeeIdNumber: String
)

data class CreateExamRequest(
    val testTakerUlid: String,
    val testAssistantUlid: String?
)

data class ExamResponse(
    val ulid: String,
    val testTakerUlid: String,
    val testAssistantUlid: String?,
    val status: String,
    val results: Map<String, ExamExecutionData>
)

data class TestingUnitRequest(
    val testingUnit: String
)

data class AddBiometricRecordRequest(
    val height: Double?,
    val weight: Double?,
    val bloodPressureSystolic: Int?,
    val bloodPressureDiastolic: Int?,
    val heartRate: Int?,
    val recordDate: String
)

// ============== Paginated Response ==============

data class PaginatedResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
    val last: Boolean
)
