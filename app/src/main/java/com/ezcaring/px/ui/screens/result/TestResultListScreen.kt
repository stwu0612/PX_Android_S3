package com.ezcaring.px.ui.screens.result

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezcaring.px.data.model.*
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

/**
 * 測試結果記錄
 */
data class TestResultRecord(
    val ulid: String,
    val subjectName: String,
    val subjectAge: Int,
    val gender: Gender,
    val testDate: String,
    val sppbScore: Int?,
    val riskLevel: RiskLevel?,
    val hasVideo: Boolean = true,
    val results: Map<ExamItem, List<ExamResultData>> = emptyMap()  // 改為 List 支持多次測試
)

/**
 * 單項測試結果數據
 */
data class ExamResultData(
    val id: Long = 0L,                 // 資料庫 ID，用於刪除
    val value: Double?,
    val score: Int?,
    val unit: String,
    val s3VideoUrl: String? = null,    // S3 影片 URL（優先使用）
    val hlsUrl: String? = null,        // HLS stream name（向後兼容）
    val thumbnailUrl: String? = null,
    val duration: String? = null,
    val testDate: String? = null,      // 測試日期
    val testTime: String? = null,      // 測試時間
    val createdAt: Long = 0L,          // 用於排序
    val recordingStartTime: String? = null,
    val recordingEndTime: String? = null
)

/**
 * 測試結果列表狀態
 */
data class TestResultListState(
    val records: List<TestResultRecord> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selectedDateRange: Pair<String?, String?>? = null
)

/**
 * 測試結果回放 - 列表頁面 (對應設計稿 A-13-1)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestResultListScreen(
    state: TestResultListState,
    onSearchChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    onRecordClick: (TestResultRecord) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = "測試結果回放",
                onBackClick = onBackClick
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 搜尋區域
            SearchSection(
                query = state.searchQuery,
                onQueryChange = onSearchChange,
                onSearchClick = onSearchClick
            )
            
            // 表頭
            TableHeader()
            
            // 結果列表
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Primary600)
                }
            } else if (state.records.isEmpty()) {
                EmptyResultView(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    items(state.records) { record ->
                        TestResultRow(
                            record = record,
                            onClick = { onRecordClick(record) }
                        )
                        HorizontalDivider(color = Grey200)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSection(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "名單列表",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Grey900
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("請輸入關鍵字", color = Grey400) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Grey400
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary600,
                        unfocusedBorderColor = Grey300
                    ),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                
                Button(
                    onClick = onSearchClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Primary600),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Text("搜尋")
                }
            }
        }
    }
}

@Composable
private fun TableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Grey100)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "受測者",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Grey600,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "性別",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Grey600,
            modifier = Modifier.width(50.dp)
        )
        Text(
            text = "生日",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Grey600,
            modifier = Modifier.width(90.dp)
        )
        Text(
            text = "年齡",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Grey600,
            modifier = Modifier.width(40.dp)
        )
        Text(
            text = "協助測試者",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Grey600,
            modifier = Modifier.width(80.dp)
        )
        Spacer(modifier = Modifier.width(24.dp))
    }
}

@Composable
private fun TestResultRow(
    record: TestResultRecord,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 受測者姓名
        Text(
            text = record.subjectName,
            fontSize = 14.sp,
            color = Primary600,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        
        // 性別
        Text(
            text = if (record.gender == Gender.FEMALE) "女" else "男",
            fontSize = 14.sp,
            color = Grey900,
            modifier = Modifier.width(50.dp)
        )
        
        // 生日（從測試日期模擬）
        Text(
            text = "1956/11/11",
            fontSize = 14.sp,
            color = Grey900,
            modifier = Modifier.width(90.dp)
        )
        
        // 年齡
        Text(
            text = "${record.subjectAge}",
            fontSize = 14.sp,
            color = Grey900,
            modifier = Modifier.width(40.dp)
        )
        
        // 協助測試者
        Text(
            text = "陳O立",
            fontSize = 14.sp,
            color = Primary600,
            modifier = Modifier.width(80.dp)
        )
        
        // 箭頭
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Grey400,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun EmptyResultView(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.SearchOff,
            contentDescription = null,
            tint = Grey300,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "尚無測試結果",
            fontSize = 16.sp,
            color = Grey500
        )
    }
}

// ============== 測試結果總覽彈窗 (對應 A-13-2) ==============

@Composable
fun TestResultSummaryDialog(
    record: TestResultRecord,
    onDismiss: () -> Unit,
    onViewDetail: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "受測者：${record.subjectName}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Grey900
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "關閉")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // 測試日期列表
                TestDateItem(
                    date = record.testDate,
                    sppbScore = record.sppbScore,
                    isSelected = true,
                    onClick = { onViewDetail(record.ulid) }
                )
                
                // 可以添加更多歷史日期...
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun TestDateItem(
    date: String,
    sppbScore: Int?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Primary50 else Grey50
        ),
        border = if (isSelected) BorderStroke(1.dp, Primary600) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = date,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isSelected) Primary600 else Grey900
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "SPPB(分)", fontSize = 12.sp, color = Grey500)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = sppbScore?.toString() ?: "-",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Grey900
                    )
                }
            }
            
            if (isSelected) {
                Text(
                    text = "檢視",
                    fontSize = 14.sp,
                    color = Primary600,
                    fontWeight = FontWeight.Medium
                )
            }
            
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Grey400
            )
        }
    }
}
