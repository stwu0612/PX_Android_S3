package com.ezcaring.px.data.api

import android.content.Context
import android.content.SharedPreferences
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Web 同步 API 的網路配置
 */
object SyncConfig {
    
    // Web 管理後台網址
    private const val SYNC_BASE_URL = "https://ez-caring.vercel.app/"
    
    private const val PREFS_NAME = "px_sync_prefs"
    private const val KEY_LAST_SYNC_TIME = "last_sync_time"
    private const val KEY_DEVICE_ID = "sync_device_id"
    
    private var retrofit: Retrofit? = null
    private var sharedPreferences: SharedPreferences? = null
    
    fun init(context: Context) {
        sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    
    fun getSyncApiService(): SyncApiService {
        return getRetrofit().create(SyncApiService::class.java)
    }
    
    private fun getRetrofit(): Retrofit {
        if (retrofit == null) {
            retrofit = Retrofit.Builder()
                .baseUrl(SYNC_BASE_URL)
                .client(getOkHttpClient())
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }
        return retrofit!!
    }
    
    private fun getOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        
        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }
    
    // ============== 同步狀態管理 ==============
    
    fun saveLastSyncTime(timestamp: Long) {
        sharedPreferences?.edit()?.apply {
            putLong(KEY_LAST_SYNC_TIME, timestamp)
            apply()
        }
    }
    
    fun getLastSyncTime(): Long {
        return sharedPreferences?.getLong(KEY_LAST_SYNC_TIME, 0L) ?: 0L
    }
    
    fun saveDeviceId(deviceId: String) {
        sharedPreferences?.edit()?.apply {
            putString(KEY_DEVICE_ID, deviceId)
            apply()
        }
    }
    
    fun getDeviceId(): String {
        return sharedPreferences?.getString(KEY_DEVICE_ID, "px-device-001") ?: "px-device-001"
    }
    
    /**
     * 取得上次同步時間的 ISO 格式字串
     */
    fun getLastSyncTimeISO(): String? {
        val timestamp = getLastSyncTime()
        if (timestamp == 0L) return null
        
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
        sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
        return sdf.format(java.util.Date(timestamp))
    }
}
