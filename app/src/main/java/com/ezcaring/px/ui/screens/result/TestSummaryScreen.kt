package com.ezcaring.px.ui.screens.result

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezcaring.px.data.model.*
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

/**
 * 測試總覽 - 單次測試記錄
 */
data class TestSummaryRecord(
    val id: Long,
    val testDate: String,
    val riskLevel: RiskLevel,
    val sppbScore: Int?,                    // 可為 null（資料不齊全）
    val gripStrength: Double?,              // 可為 null（需要輸入）
    val calfCircumference: Double?,         // 可為 null（需要輸入）
    val walkingSpeedMps: Double? = null,    // 步行速度 m/s
    val isSPPBComplete: Boolean = false,    // SPPB 三項是否完整
    val missingItems: List<String> = emptyList()  // 缺少的測試項目
)

/**
 * 測試總覽狀態
 */
data class TestSummaryState(
    val subjectUlid: String = "",
    val subjectName: String = "",
    val subjectAge: Int = 0,
    val gender: Gender = Gender.MALE,
    val avatarUrl: String? = null,
    val records: List<TestSummaryRecord> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

/**
 * 測試總覽頁面
 * 顯示受測者的所有測試歷史記錄
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestSummaryScreen(
    state: TestSummaryState,
    onBackClick: () -> Unit,
    onViewSubjectDetail: () -> Unit,
    onRecordClick: (TestSummaryRecord) -> Unit,
    onUpdateGripStrength: (Long, Double) -> Unit = { _, _ -> },   // id, value
    onUpdateCalfCircumference: (Long, Double) -> Unit = { _, _ -> }, // id, value
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = "測試總覽",
                onBackClick = onBackClick
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 背景漸層
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Primary100, Grey50)
                        )
                    )
            )
            
            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Primary600)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 受測者資訊卡片
                    item {
                        SubjectHeaderCard(
                            name = state.subjectName,
                            age = state.subjectAge,
                            gender = state.gender,
                            onViewClick = onViewSubjectDetail
                        )
                    }
                    
                    // 測試記錄列表
                    if (state.records.isEmpty()) {
                        item {
                            EmptyRecordsView()
                        }
                    } else {
                        items(state.records) { record ->
                            TestRecordCard(
                                record = record,
                                gender = state.gender,
                                onClick = { onRecordClick(record) },
                                onUpdateGripStrength = { value ->
                                    onUpdateGripStrength(record.id, value)
                                },
                                onUpdateCalfCircumference = { value ->
                                    onUpdateCalfCircumference(record.id, value)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectHeaderCard(
    name: String,
    age: Int,
    gender: Gender,
    onViewClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 頭像
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            if (gender == Gender.MALE) Primary100 else Color(0xFFFCE7F3)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = if (gender == Gender.MALE) Primary600 else Color(0xFFEC4899),
                        modifier = Modifier.size(32.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column {
                    Text(
                        text = "受測者姓名（年齡）",
                        fontSize = 12.sp,
                        color = Grey500
                    )
                    Text(
                        text = "$name ($age)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Grey900
                    )
                }
            }
            
            // 查看按鈕
            TextButton(
                onClick = onViewClick
            ) {
                Text(
                    text = "查看",
                    fontSize = 14.sp,
                    color = Primary600
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Primary600,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TestRecordCard(
    record: TestSummaryRecord,
    gender: Gender,
    onClick: () -> Unit,
    onUpdateGripStrength: (Double) -> Unit,
    onUpdateCalfCircumference: (Double) -> Unit
) {
    // 輸入對話框狀態
    var showGripDialog by remember { mutableStateOf(false) }
    var showCalfDialog by remember { mutableStateOf(false) }
    
    // 根據風險等級設定卡片背景顏色
    val cardBgColor = when (record.riskLevel) {
        RiskLevel.LOW -> Color(0xFFD1FAE5)      // 淺綠
        RiskLevel.MEDIUM -> Color(0xFFFEF3C7)   // 淺黃
        RiskLevel.HIGH -> Color(0xFFFEE2E2)     // 淺紅
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 標題行：日期 + 風險等級 + 箭頭
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.testDate,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Grey900
                )
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 風險等級標籤
                    RiskLevelBadge(riskLevel = record.riskLevel)
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = Grey400,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // SPPB 分數
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SPPB",
                    fontSize = 14.sp,
                    color = Grey700
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!record.isSPPBComplete) {
                        Text(
                            text = "測試不完整",
                            fontSize = 12.sp,
                            color = Grey400,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                    Text(
                        text = record.sppbScore?.toString() ?: "-",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (record.sppbScore != null) Grey900 else Grey400
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // 握力（可編輯）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "握力 (kg)",
                    fontSize = 14.sp,
                    color = Grey700
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (record.gripStrength != null) {
                        Text(
                            text = String.format("%.0f", record.gripStrength),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Grey900
                        )
                        Text(
                            text = " kg",
                            fontSize = 14.sp,
                            color = Primary600
                        )
                    } else {
                        Text(
                            text = "-",
                            fontSize = 14.sp,
                            color = Grey400
                        )
                    }
                    IconButton(
                        onClick = { showGripDialog = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "編輯握力",
                            tint = Primary600,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // 小腿圍（可編輯）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "小腿圍 (cm)",
                    fontSize = 14.sp,
                    color = Grey700
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (record.calfCircumference != null) {
                        Text(
                            text = String.format("%.1f", record.calfCircumference),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Grey900
                        )
                        Text(
                            text = " cm",
                            fontSize = 14.sp,
                            color = Primary600
                        )
                    } else {
                        Text(
                            text = "-",
                            fontSize = 14.sp,
                            color = Grey400
                        )
                    }
                    IconButton(
                        onClick = { showCalfDialog = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "編輯小腿圍",
                            tint = Primary600,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            
            // 如果有缺少的項目，顯示提示
            if (record.missingItems.isNotEmpty() || record.gripStrength == null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = Grey500,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    val missingText = buildList {
                        if (record.missingItems.isNotEmpty()) {
                            add("SPPB(缺${record.missingItems.joinToString("、")})")
                        }
                        if (record.gripStrength == null) add("握力")
                    }.joinToString("、")
                    Text(
                        text = "缺少: $missingText",
                        fontSize = 12.sp,
                        color = Grey500
                    )
                }
            }
        }
    }
    
    // 握力輸入對話框
    if (showGripDialog) {
        NumberInputDialog(
            title = "輸入握力",
            unit = "kg",
            currentValue = record.gripStrength,
            hint = if (gender == Gender.MALE) "男性達標: ≥28 kg" else "女性達標: ≥18 kg",
            onConfirm = { value ->
                onUpdateGripStrength(value)
                showGripDialog = false
            },
            onDismiss = { showGripDialog = false }
        )
    }
    
    // 小腿圍輸入對話框
    if (showCalfDialog) {
        NumberInputDialog(
            title = "輸入小腿圍",
            unit = "cm",
            currentValue = record.calfCircumference,
            hint = "測量小腿最粗處的周長",
            onConfirm = { value ->
                onUpdateCalfCircumference(value)
                showCalfDialog = false
            },
            onDismiss = { showCalfDialog = false }
        )
    }
}

@Composable
private fun RiskLevelBadge(riskLevel: RiskLevel) {
    Box(
        modifier = Modifier
            .background(
                color = riskLevel.backgroundColor,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = riskLevel.displayText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = riskLevel.foregroundColor
        )
    }
}

@Composable
private fun EmptyRecordsView() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Assessment,
                contentDescription = null,
                tint = Grey300,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "尚無測試記錄",
                fontSize = 16.sp,
                color = Grey500
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "完成測試後，記錄將顯示於此",
                fontSize = 14.sp,
                color = Grey400
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NumberInputDialog(
    title: String,
    unit: String,
    currentValue: Double?,
    hint: String,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var inputText by remember { 
        mutableStateOf(currentValue?.let { String.format("%.1f", it) } ?: "") 
    }
    var isError by remember { mutableStateOf(false) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { 
                        inputText = it
                        isError = false
                    },
                    label = { Text(unit) },
                    placeholder = { Text("請輸入數值") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = isError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = hint,
                    fontSize = 12.sp,
                    color = Grey500
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val value = inputText.toDoubleOrNull()
                    if (value != null && value > 0) {
                        onConfirm(value)
                    } else {
                        isError = true
                    }
                }
            ) {
                Text("確定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
