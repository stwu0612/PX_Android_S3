package com.ezcaring.px.data.repository

import com.ezcaring.px.data.api.*
import com.ezcaring.px.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(
    private val apiService: ApiService = NetworkConfig.getApiService()
) {
    
    // ============== 認證 ==============
    
    suspend fun login(email: String, password: String): ApiResult<ProfileResource> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.login(LoginRequest(email, password))
            if (response.isSuccessful) {
                response.body()?.let { loginResponse ->
                    NetworkConfig.saveTokens(loginResponse.accessToken, loginResponse.refreshToken)
                    ApiResult.Success(loginResponse.user)
                } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun register(name: String, email: String, password: String): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.register(RegisterRequest(name, email, password))
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun logout(): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            apiService.logout()
            NetworkConfig.clearTokens()
            ApiResult.Success(Unit)
        } catch (e: Exception) {
            NetworkConfig.clearTokens()
            ApiResult.Success(Unit) // 即使 API 失敗也清除本地 token
        }
    }
    
    suspend fun forgotPassword(email: String): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.forgotPassword(ForgotPasswordRequest(email))
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    // ============== 使用者 ==============
    
    suspend fun getProfile(): ApiResult<ProfileResource> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getProfile()
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun updateProfile(name: String): ApiResult<ProfileResource> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.updateProfile(UpdateProfileRequest(name))
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun changePassword(currentPassword: String, newPassword: String): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.changePassword(ChangePasswordRequest(currentPassword, newPassword))
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    // ============== 設備 ==============
    
    suspend fun getDevices(page: Int = 0, size: Int = 20): ApiResult<PaginatedResponse<DeviceResource>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getDevices(page, size)
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun addDevice(modelCode: String, name: String, wifiSsid: String): ApiResult<AddDeviceResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.addDevice(AddDeviceRequest(modelCode, name, wifiSsid))
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun updateDevice(ulid: String, name: String): ApiResult<DeviceResource> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.updateDevice(ulid, UpdateDeviceRequest(name))
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun deleteDevice(ulid: String): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.deleteDevice(ulid)
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun getTestingDevice(): ApiResult<IsTestingDeviceResponse?> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getTestingDevice()
            if (response.isSuccessful) {
                ApiResult.Success(response.body())
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun setTestingDevice(ulid: String): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.setTestingDevice(ulid)
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    // ============== 受測者 ==============
    
    suspend fun getTestTakers(page: Int = 0, size: Int = 20, search: String? = null): ApiResult<PaginatedResponse<TestTakerResource>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getTestTakers(page, size, search)
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun getTestTaker(ulid: String): ApiResult<TestTakerResource> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getTestTaker(ulid)
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun addTestTaker(name: String, genderType: String, birthDate: String): ApiResult<TestTakerResource> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.addTestTaker(AddTestTakerRequest(name, genderType, birthDate))
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    // ============== 測試人員 ==============
    
    suspend fun getTestAssistants(page: Int = 0, size: Int = 20, search: String? = null): ApiResult<PaginatedResponse<TestAssistantResource>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getTestAssistants(page, size, search)
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun addTestAssistant(name: String, employeeIdNumber: String): ApiResult<TestAssistantResource> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.addTestAssistant(AddTestAssistantRequest(name, employeeIdNumber))
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun deleteTestAssistant(ulid: String): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.deleteTestAssistant(ulid)
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    // ============== 測試流程 ==============
    
    suspend fun createExam(testTakerUlid: String, testAssistantUlid: String?): ApiResult<ExamResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.createExam(CreateExamRequest(testTakerUlid, testAssistantUlid))
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun enterTestingUnit(examUlid: String, testingUnit: TestingUnit): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.enterTestingUnit(examUlid, TestingUnitRequest(testingUnit.id))
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun startTestingUnit(examUlid: String, testingUnit: TestingUnit): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.startTestingUnit(examUlid, TestingUnitRequest(testingUnit.id))
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun getTestingUnitWebRTC(examUlid: String, testingUnit: TestingUnit): ApiResult<TestingUnitWebRTCResource> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getTestingUnitWebRTC(examUlid, testingUnit.id)
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun getTestingUnitCompletion(examUlid: String, testingUnit: TestingUnit): ApiResult<CompletionResult> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getTestingUnitCompletion(examUlid, testingUnit.id)
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun markTestingUnitUncompleted(examUlid: String, testingUnit: TestingUnit): ApiResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.markTestingUnitUncompleted(examUlid, TestingUnitRequest(testingUnit.id))
            if (response.isSuccessful) {
                ApiResult.Success(Unit)
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
    
    suspend fun completeExam(examUlid: String): ApiResult<ExamResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.completeExam(examUlid)
            if (response.isSuccessful) {
                response.body()?.let { ApiResult.Success(it) } ?: ApiResult.Error("回應為空")
            } else {
                ApiResult.Error(response.message(), response.code())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "未知錯誤")
        }
    }
}
