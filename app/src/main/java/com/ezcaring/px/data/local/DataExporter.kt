package com.ezcaring.px.data.local

import android.content.Context
import android.os.Environment
import com.ezcaring.px.data.local.entity.TestResultEntity
import com.ezcaring.px.data.local.repository.TestResultRepository
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

/**
 * 數據匯出工具
 * 
 * 支援匯出格式：
 * - CSV
 * - JSON
 */
class DataExporter(private val context: Context) {
    
    private val repository = TestResultRepository.getInstance(context)
    private val gson = GsonBuilder().setPrettyPrinting().create()
    private val dateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
    
    /**
     * 匯出所有測試結果為 CSV
     * 
     * @return 匯出的檔案路徑
     */
    suspend fun exportToCsv(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val results = repository.getAllResults().first()
            
            if (results.isEmpty()) {
                return@withContext Result.failure(Exception("沒有可匯出的數據"))
            }
            
            val fileName = "test_results_${dateFormat.format(Date())}.csv"
            val file = getExportFile(fileName)
            
            FileWriter(file).use { writer ->
                // 寫入 CSV 標頭
                writer.append(CSV_HEADER)
                writer.append("\n")
                
                // 寫入數據
                results.forEach { entity ->
                    writer.append(entityToCsvRow(entity))
                    writer.append("\n")
                }
            }
            
            Result.success(file.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 匯出所有測試結果為 JSON
     * 
     * @return 匯出的檔案路徑
     */
    suspend fun exportToJson(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val results = repository.getAllResults().first()
            
            if (results.isEmpty()) {
                return@withContext Result.failure(Exception("沒有可匯出的數據"))
            }
            
            val fileName = "test_results_${dateFormat.format(Date())}.json"
            val file = getExportFile(fileName)
            
            val exportData = ExportData(
                exportTime = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
                    .apply { timeZone = TimeZone.getTimeZone("UTC") }
                    .format(Date()),
                totalCount = results.size,
                results = results.map { entityToExportResult(it) }
            )
            
            FileWriter(file).use { writer ->
                gson.toJson(exportData, writer)
            }
            
            Result.success(file.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 匯出特定受測者的測試結果
     */
    suspend fun exportBySubject(subjectUlid: String, format: ExportFormat): Result<String> = 
        withContext(Dispatchers.IO) {
            try {
                val results = repository.getResultsBySubject(subjectUlid).first()
                
                if (results.isEmpty()) {
                    return@withContext Result.failure(Exception("該受測者沒有測試記錄"))
                }
                
                val subjectName = results.first().subjectName
                val fileName = "${subjectName}_${dateFormat.format(Date())}.${format.extension}"
                val file = getExportFile(fileName)
                
                when (format) {
                    ExportFormat.CSV -> exportResultsToCsv(results, file)
                    ExportFormat.JSON -> exportResultsToJson(results, file)
                }
                
                Result.success(file.absolutePath)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    
    private fun exportResultsToCsv(results: List<TestResultEntity>, file: File) {
        FileWriter(file).use { writer ->
            writer.append(CSV_HEADER)
            writer.append("\n")
            results.forEach { entity ->
                writer.append(entityToCsvRow(entity))
                writer.append("\n")
            }
        }
    }
    
    private fun exportResultsToJson(results: List<TestResultEntity>, file: File) {
        val exportData = ExportData(
            exportTime = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
                .apply { timeZone = TimeZone.getTimeZone("UTC") }
                .format(Date()),
            totalCount = results.size,
            results = results.map { entityToExportResult(it) }
        )
        FileWriter(file).use { writer ->
            gson.toJson(exportData, writer)
        }
    }
    
    private fun getExportFile(fileName: String): File {
        val exportDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
            "exports"
        )
        if (!exportDir.exists()) {
            exportDir.mkdirs()
        }
        return File(exportDir, fileName)
    }
    
    private fun entityToCsvRow(entity: TestResultEntity): String {
        return listOf(
            entity.id.toString(),
            entity.subjectUlid,
            entity.subjectName,
            entity.subjectAge.toString(),
            entity.gender,
            entity.testType,
            entity.resultValue.toString(),
            entity.score?.toString() ?: "",
            entity.unit,
            entity.deviceId,
            entity.testDate,
            entity.hlsStreamName ?: "",
            entity.recordingStartTime ?: "",
            entity.recordingEndTime ?: "",
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(Date(entity.createdAt))
        ).joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" }
    }
    
    private fun entityToExportResult(entity: TestResultEntity): ExportResult {
        return ExportResult(
            id = entity.id,
            subjectUlid = entity.subjectUlid,
            subjectName = entity.subjectName,
            subjectAge = entity.subjectAge,
            gender = entity.gender,
            testType = entity.testType,
            testUlid = entity.testUlid,
            deviceId = entity.deviceId,
            resultValue = entity.resultValue,
            score = entity.score,
            unit = entity.unit,
            hlsStreamName = entity.hlsStreamName,
            recordingStartTime = entity.recordingStartTime,
            recordingEndTime = entity.recordingEndTime,
            testDate = entity.testDate,
            createdAt = entity.createdAt
        )
    }
    
    companion object {
        private const val CSV_HEADER = 
            "ID,受測者ID,姓名,年齡,性別,測試類型,結果值,分數,單位,設備ID,測試日期,HLS串流名稱,錄影開始時間,錄影結束時間,創建時間"
    }
}

enum class ExportFormat(val extension: String) {
    CSV("csv"),
    JSON("json")
}

data class ExportData(
    val exportTime: String,
    val totalCount: Int,
    val results: List<ExportResult>
)

data class ExportResult(
    val id: Long,
    val subjectUlid: String,
    val subjectName: String,
    val subjectAge: Int,
    val gender: String,
    val testType: String,
    val testUlid: String?,
    val deviceId: String,
    val resultValue: Double,
    val score: Int?,
    val unit: String,
    val hlsStreamName: String?,
    val recordingStartTime: String?,
    val recordingEndTime: String?,
    val testDate: String,
    val createdAt: Long
)
