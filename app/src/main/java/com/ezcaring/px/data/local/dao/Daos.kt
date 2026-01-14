package com.ezcaring.px.data.local.dao

import androidx.room.*
import com.ezcaring.px.data.local.entity.SubjectEntity
import com.ezcaring.px.data.local.entity.TestResultEntity
import com.ezcaring.px.data.local.entity.TestSessionEntity
import kotlinx.coroutines.flow.Flow

/**
 * 測試結果 DAO
 */
@Dao
interface TestResultDao {
    
    // ============== 插入 ==============
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(result: TestResultEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(results: List<TestResultEntity>)
    
    // ============== 查詢 ==============
    
    @Query("SELECT * FROM test_results ORDER BY createdAt DESC")
    fun getAllResults(): Flow<List<TestResultEntity>>
    
    @Query("SELECT * FROM test_results ORDER BY createdAt DESC LIMIT :limit")
    fun getRecentResults(limit: Int): Flow<List<TestResultEntity>>
    
    @Query("SELECT * FROM test_results WHERE id = :id")
    suspend fun getResultById(id: Long): TestResultEntity?
    
    @Query("SELECT * FROM test_results WHERE subjectUlid = :subjectUlid ORDER BY createdAt DESC")
    fun getResultsBySubject(subjectUlid: String): Flow<List<TestResultEntity>>
    
    @Query("SELECT * FROM test_results WHERE testType = :testType ORDER BY createdAt DESC")
    fun getResultsByType(testType: String): Flow<List<TestResultEntity>>
    
    @Query("SELECT * FROM test_results WHERE subjectUlid = :subjectUlid AND testType = :testType ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestResult(subjectUlid: String, testType: String): TestResultEntity?
    
    @Query("SELECT * FROM test_results WHERE testDate = :date ORDER BY createdAt DESC")
    fun getResultsByDate(date: String): Flow<List<TestResultEntity>>
    
    @Query("SELECT * FROM test_results WHERE testDate BETWEEN :startDate AND :endDate ORDER BY createdAt DESC")
    fun getResultsByDateRange(startDate: String, endDate: String): Flow<List<TestResultEntity>>
    
    @Query("""
        SELECT * FROM test_results 
        WHERE subjectName LIKE '%' || :keyword || '%' 
        ORDER BY createdAt DESC
    """)
    fun searchResults(keyword: String): Flow<List<TestResultEntity>>
    
    // ============== 統計 ==============
    
    @Query("SELECT COUNT(*) FROM test_results")
    suspend fun getResultCount(): Int
    
    @Query("SELECT COUNT(*) FROM test_results WHERE subjectUlid = :subjectUlid")
    suspend fun getResultCountBySubject(subjectUlid: String): Int
    
    @Query("SELECT DISTINCT subjectUlid FROM test_results")
    suspend fun getAllTestedSubjectIds(): List<String>
    
    @Query("SELECT DISTINCT testDate FROM test_results ORDER BY testDate DESC")
    suspend fun getAllTestDates(): List<String>
    
    // ============== 刪除 ==============
    
    @Delete
    suspend fun delete(result: TestResultEntity)
    
    @Query("DELETE FROM test_results WHERE id = :id")
    suspend fun deleteById(id: Long)
    
    @Query("DELETE FROM test_results WHERE subjectUlid = :subjectUlid")
    suspend fun deleteBySubject(subjectUlid: String)
    
    @Query("DELETE FROM test_results")
    suspend fun deleteAll()
    
    // ============== 更新 ==============
    
    @Update
    suspend fun update(result: TestResultEntity)
    
    // ============== 【新增】同步相關 ==============
    
    /** 取得所有未同步的測試結果 */
    @Query("SELECT * FROM test_results WHERE syncedAt IS NULL ORDER BY createdAt DESC")
    suspend fun getUnsyncedResults(): List<TestResultEntity>
    
    /** 取得未同步的測試結果數量 */
    @Query("SELECT COUNT(*) FROM test_results WHERE syncedAt IS NULL")
    suspend fun getUnsyncedCount(): Int
    
    /** 觀察未同步的測試結果數量 */
    @Query("SELECT COUNT(*) FROM test_results WHERE syncedAt IS NULL")
    fun observeUnsyncedCount(): Flow<Int>
    
    /** 標記測試結果為已同步 */
    @Query("UPDATE test_results SET syncedAt = :syncedAt WHERE id IN (:ids)")
    suspend fun markAsSynced(ids: List<Long>, syncedAt: String)
    
    // ============== 【v11 新增】video_url 更新 ==============
    
    /** 取得最新一筆 s3VideoUrl 為 "uploading" 且 testType 匹配的記錄 */
    @Query("SELECT * FROM test_results WHERE testType = :testType AND s3VideoUrl = 'uploading' ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestUploadingResult(testType: String): TestResultEntity?
    
    /** 更新指定記錄的 s3VideoUrl */
    @Query("UPDATE test_results SET s3VideoUrl = :s3VideoUrl WHERE id = :id")
    suspend fun updateS3VideoUrl(id: Long, s3VideoUrl: String)
}

/**
 * 測試會話 DAO
 */
@Dao
interface TestSessionDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: TestSessionEntity): Long
    
    @Query("SELECT * FROM test_sessions ORDER BY createdAt DESC")
    fun getAllSessions(): Flow<List<TestSessionEntity>>
    
    @Query("SELECT * FROM test_sessions WHERE subjectUlid = :subjectUlid ORDER BY createdAt DESC")
    fun getSessionsBySubject(subjectUlid: String): Flow<List<TestSessionEntity>>
    
    @Query("SELECT * FROM test_sessions WHERE sessionId = :sessionId")
    suspend fun getSessionById(sessionId: String): TestSessionEntity?
    
    @Update
    suspend fun update(session: TestSessionEntity)
    
    @Query("DELETE FROM test_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)
    
    @Query("DELETE FROM test_sessions")
    suspend fun deleteAll()
}

/**
 * 受測者 DAO
 */
@Dao
interface SubjectDao {
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subject: SubjectEntity): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subjects: List<SubjectEntity>)
    
    @Query("SELECT * FROM subjects ORDER BY updatedAt DESC")
    fun getAllSubjects(): Flow<List<SubjectEntity>>
    
    @Query("SELECT * FROM subjects WHERE ulid = :ulid")
    suspend fun getSubjectById(ulid: String): SubjectEntity?
    
    @Query("SELECT * FROM subjects WHERE name LIKE '%' || :keyword || '%'")
    fun searchSubjects(keyword: String): Flow<List<SubjectEntity>>
    
    @Update
    suspend fun update(subject: SubjectEntity)
    
    @Delete
    suspend fun delete(subject: SubjectEntity)
    
    @Query("DELETE FROM subjects WHERE ulid = :ulid")
    suspend fun deleteById(ulid: String)
    
    @Query("DELETE FROM subjects")
    suspend fun deleteAll()
    
    // ============== 【新增】同步相關 ==============
    
    /** 取得所有受測者（用於同步） */
    @Query("SELECT * FROM subjects ORDER BY updatedAt DESC")
    suspend fun getAllSubjectsList(): List<SubjectEntity>
    
    /** 取得受測者數量 */
    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun getSubjectCount(): Int
}
