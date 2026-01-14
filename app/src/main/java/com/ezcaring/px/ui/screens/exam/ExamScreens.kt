package com.ezcaring.px.ui.screens.exam

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ezcaring.px.data.model.*
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*
import com.ezcaring.px.webrtc.WebRTCViewer

data class ExamExecutionState(
    val examItem: ExamItem = ExamItem.CHAIR_STAND,
    val mode: ExamExecutionMode = ExamExecutionMode.PREPARATION,
    val webRTCConfig: WebRTCViewerConfig? = null,
    val recordingResult: Double? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val toolbarTitle: String? = null,
    val hlsStreamName: String? = null,
    val isUnableToComplete: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamExecutionScreen(
    state: ExamExecutionState,
    onBackClick: () -> Unit,
    onStartClick: (Float) -> Unit,  // 【v7 修改】傳遞校正值
    onNextStepClick: () -> Unit,
    onUnableToCompleteClick: () -> Unit,
    onViewResultClick: () -> Unit = {},
    onRedoClick: () -> Unit = {},
    onSaveClick: () -> Unit = {},
    onConfirmLeave: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var showLeaveDialog by remember { mutableStateOf(false) }
    var showUnableToCompleteDialog by remember { mutableStateOf(false) }
    
    // 【v7 新增】時間校正比例（每個測試獨立）
    var timeCorrection by remember { mutableStateOf(1.0f) }
    
    // 攔截返回鍵（只在測試未完成時）
    BackHandler(enabled = state.mode != ExamExecutionMode.COMPLETED && !state.isUnableToComplete) {
        showLeaveDialog = true
    }
    
    // 離開確認對話框
    if (showLeaveDialog) {
        ConfirmLeaveDialog(
            onConfirm = {
                showLeaveDialog = false
                onConfirmLeave()
            },
            onDismiss = { showLeaveDialog = false }
        )
    }
    
    // 無法完成確認對話框
    if (showUnableToCompleteDialog) {
        UnableToCompleteDialog(
            onConfirm = {
                showUnableToCompleteDialog = false
                onUnableToCompleteClick()
            },
            onDismiss = { showUnableToCompleteDialog = false }
        )
    }
    
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = state.toolbarTitle ?: state.examItem.title,
                onBackClick = {
                    if (state.mode == ExamExecutionMode.COMPLETED || state.isUnableToComplete) {
                        onBackClick()
                    } else {
                        showLeaveDialog = true
                    }
                }
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 測試結果狀態卡片
            if (state.mode == ExamExecutionMode.COMPLETED || state.isUnableToComplete) {
                ResultStatusCard(
                    isCompleted = state.mode == ExamExecutionMode.COMPLETED && !state.isUnableToComplete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            
            // 主要內容區
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(all = 16.dp)
            ) {
                VideoCard(
                    state = state,
                    modifier = Modifier.fillMaxWidth()
                )
                
                // 【v7 新增】時間校正滑桿（只在準備階段顯示）
                if (state.mode == ExamExecutionMode.PREPARATION) {
                    Spacer(modifier = Modifier.height(16.dp))
                    TimeCorrectionCard(
                        value = timeCorrection,
                        onValueChange = { timeCorrection = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            
            // 底部按鈕區
            ActionButtons(
                state = state,
                onStartClick = { onStartClick(timeCorrection) },  // 【v7 修改】傳遞校正值
                onNextStepClick = onNextStepClick,
                onUnableToCompleteClick = { showUnableToCompleteDialog = true },
                onViewResultClick = onViewResultClick,
                onRedoClick = onRedoClick,
                onSaveClick = onSaveClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Grey50)
                    .padding(all = 16.dp)
            )
        }
    }
}

@Composable
private fun ResultStatusCard(
    isCompleted: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) Primary50 else Color(0xFFFFF3E0)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "測試結果：",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Grey900
            )
            Spacer(modifier = Modifier.width(8.dp))
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Primary600,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "已完成",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Primary600
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    tint = Color(0xFFE65100),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "無法完成",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE65100)
                )
            }
        }
    }
}

@Composable
private fun ConfirmLeaveDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFFFA726),
                    modifier = Modifier.size(48.dp)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "確認要離開嗎？",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Grey900
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "此操作將會清除本次測試紀錄",
                    fontSize = 14.sp,
                    color = Grey500,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("確認")
                    }
                    
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary600)
                    ) {
                        Text("取消")
                    }
                }
            }
        }
    }
}

@Composable
private fun UnableToCompleteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Help,
                    contentDescription = null,
                    tint = Color(0xFFFFA726),
                    modifier = Modifier.size(48.dp)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "確認無法完成測試？",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Grey900
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "測試結果將標記為無法完成",
                    fontSize = 14.sp,
                    color = Grey500,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("取消")
                    }
                    
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100))
                    ) {
                        Text("確認")
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoCard(
    state: ExamExecutionState,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(size = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(all = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (state.mode == ExamExecutionMode.COMPLETED) "錄影畫面" else "影片",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Grey900
                )
                
                if (state.mode != ExamExecutionMode.COMPLETED && !state.isUnableToComplete) {
                    OutlinedButton(
                        onClick = { /* TODO: 播放示範影片 */ },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("觀看示範", fontSize = 12.sp)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(size = 12.dp))
                    .background(Color.Black)
            ) {
                when {
                    state.mode == ExamExecutionMode.COMPLETED && state.hlsStreamName != null -> {
                        KVSHLSPlayer(
                            streamName = state.hlsStreamName,
                            autoPlay = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    state.mode != ExamExecutionMode.COMPLETED && state.webRTCConfig != null -> {
                        WebRTCViewer(
                            config = state.webRTCConfig,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    state.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "等待連線...",
                                color = Color.Gray,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 測試說明
            if (state.mode == ExamExecutionMode.PREPARATION || state.mode == ExamExecutionMode.RECORDING) {
                ExamInstructions(examItem = state.examItem)
                Spacer(modifier = Modifier.height(12.dp))
            }
            
            // 測量結果區
            if (state.mode == ExamExecutionMode.RECORDING || state.mode == ExamExecutionMode.COMPLETED) {
                MetricDisplay(
                    examItem = state.examItem,
                    result = state.recordingResult
                )
            }
        }
    }
}

@Composable
private fun ExamInstructions(
    examItem: ExamItem,
    modifier: Modifier = Modifier
) {
    val instruction = when (examItem) {
        ExamItem.CHAIR_STAND -> "雙手交叉於胸前，從椅子上站起來再坐下，重複 5 次。"
        ExamItem.WALKING_SPEED -> "以正常步速直線行走 4 公尺。"
        ExamItem.BALANCE, ExamItem.BALANCE_SEMI_TANDEM, ExamItem.BALANCE_FULL_TANDEM -> 
            "雙腳平行站立，穩定維持 10 秒。"
        ExamItem.SINGLE_LEG_STAND -> "抬起任一隻腳，高於腳踝，維持站立姿勢 15 秒。"
        ExamItem.FUNCTIONAL_REACH -> "雙腳平行站立，將手指握拳或伸直，手臂抬高至 90 度左右的水平位置，穩定停留 2 秒，接著將身體往前伸展至能達到的最遠處，穩定停留至少 2 秒。"
        ExamItem.GAIT_ANALYSIS -> "自然站立，進行步態分析。"
    }
    
    Column(modifier = modifier) {
        Text(
            text = examItem.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Grey900
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = instruction,
            fontSize = 13.sp,
            color = Grey500,
            lineHeight = 18.sp
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = Grey200)
    }
}

@Composable
private fun MetricDisplay(
    examItem: ExamItem,
    result: Double?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Grey50, RoundedCornerShape(size = 8.dp))
            .padding(all = 12.dp)
    ) {
        Text(
            text = examItem.getMetricTitle(),
            fontSize = 12.sp,
            color = Grey500
        )
        
        Spacer(modifier = Modifier.height(4.dp))
        
        Text(
            text = result?.let { String.format("%.2f", it) } ?: "-",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = Grey900
        )
    }
    
    HorizontalDivider(
        modifier = Modifier.padding(top = 12.dp),
        color = Grey200
    )
}

// 【v7 新增】時間校正滑桿卡片
@Composable
private fun TimeCorrectionCard(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(size = 12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "時間校正比例",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Grey900
                )
                Text(
                    text = String.format("%.1f", value),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Primary600
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = 0.1f..2.0f,
                steps = 18,  // 0.1 間隔: (2.0 - 0.1) / 0.1 - 1 = 18
                colors = SliderDefaults.colors(
                    thumbColor = Primary600,
                    activeTrackColor = Primary600,
                    inactiveTrackColor = Grey200
                )
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "0.1", fontSize = 12.sp, color = Grey400)
                Text(text = "1.0", fontSize = 12.sp, color = Grey400)
                Text(text = "2.0", fontSize = 12.sp, color = Grey400)
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "預設值 1.0 表示不校正。小於 1.0 會縮短時間，大於 1.0 會延長時間。",
                fontSize = 12.sp,
                color = Grey500
            )
        }
    }
}

@Composable
private fun ActionButtons(
    state: ExamExecutionState,
    onStartClick: () -> Unit,
    onNextStepClick: () -> Unit,
    onUnableToCompleteClick: () -> Unit,
    onViewResultClick: () -> Unit,
    onRedoClick: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when {
            // 已完成測試（有結果）
            state.mode == ExamExecutionMode.COMPLETED && !state.isUnableToComplete -> {
                PrimaryButton(
                    text = "查看結果",
                    onClick = onViewResultClick,
                    leadingIcon = Icons.Default.Visibility
                )
                PrimaryButton(
                    text = "重新測試",
                    onClick = onRedoClick,
                    leadingIcon = Icons.Default.Refresh,
                    style = ButtonStyle.Outlined
                )
                PrimaryButton(
                    text = "儲存",
                    onClick = onSaveClick,
                    style = ButtonStyle.Filled
                )
            }
            // 無法完成
            state.isUnableToComplete -> {
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("無法完成")
                }
                PrimaryButton(
                    text = "儲存",
                    onClick = onSaveClick,
                    style = ButtonStyle.Filled
                )
            }
            // 準備階段
            state.mode == ExamExecutionMode.PREPARATION -> {
                PrimaryButton(
                    text = "開始",
                    onClick = onStartClick,
                    leadingIcon = Icons.Default.PlayArrow
                )
                PrimaryButton(
                    text = "無法完成",
                    onClick = onUnableToCompleteClick,
                    leadingIcon = Icons.Default.Close,
                    style = ButtonStyle.Outlined
                )
            }
            // 錄影中
            state.mode == ExamExecutionMode.RECORDING -> {
                PrimaryButton(
                    text = "下一步",
                    onClick = onNextStepClick,
                    enabled = state.recordingResult != null
                )
                PrimaryButton(
                    text = "無法完成",
                    onClick = onUnableToCompleteClick,
                    leadingIcon = Icons.Default.Close,
                    style = ButtonStyle.Outlined
                )
            }
        }
    }
}

// ============== 選擇受測者 ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamSubjectSelectScreen(
    subjects: List<TestTakerResource>,
    onSubjectClick: (TestTakerResource) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = "選擇受測者",
                onBackClick = onBackClick
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        if (subjects.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.PersonOff,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Grey400
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "尚無受測者資料",
                        fontSize = 16.sp,
                        color = Grey500
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "請先至「資料登錄」新增受測者",
                        fontSize = 14.sp,
                        color = Grey400
                    )
                }
            }
        } else {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(all = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                subjects.forEach { subject ->
                    SubjectCard(
                        subject = subject,
                        onClick = { onSubjectClick(subject) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectCard(
    subject: TestTakerResource,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(size = 12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Primary100, RoundedCornerShape(size = 24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Primary600,
                    modifier = Modifier.size(28.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subject.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Grey900
                )
                Text(
                    text = "${subject.genderType} · ${subject.birthDate}",
                    fontSize = 12.sp,
                    color = Grey500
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

// ============== 選擇測試項目 ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamItemMenuScreen(
    subjectName: String?,
    onItemClick: (ExamItem) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = subjectName ?: "選擇測試項目",
                onBackClick = onBackClick
            )
        },
        containerColor = Grey50
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(all = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExamItem.entries.forEach { item ->
                ExamItemCard(
                    item = item,
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

@Composable
private fun ExamItemCard(
    item: ExamItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(size = 12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Primary100, RoundedCornerShape(size = 12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (item) {
                        ExamItem.CHAIR_STAND -> Icons.Default.EventSeat
                        ExamItem.WALKING_SPEED -> Icons.Default.DirectionsWalk
                        ExamItem.BALANCE -> Icons.Default.Balance
                        ExamItem.BALANCE_SEMI_TANDEM -> Icons.Default.Balance
                        ExamItem.BALANCE_FULL_TANDEM -> Icons.Default.Balance
                        ExamItem.SINGLE_LEG_STAND -> Icons.Default.Accessibility
                        ExamItem.FUNCTIONAL_REACH -> Icons.Default.OpenWith
                        ExamItem.GAIT_ANALYSIS -> Icons.Default.DirectionsRun
                    },
                    contentDescription = null,
                    tint = Primary600,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Grey900
                )
                Text(
                    text = item.description,
                    fontSize = 12.sp,
                    color = Grey500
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

// ============== 測試流程頁面 ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamSessionScreen(
    subjectName: String,
    completedItems: Set<ExamItem>,
    currentItem: ExamItem?,
    onItemClick: (ExamItem) -> Unit,
    onCompleteClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = "測試流程",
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
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(all = 16.dp),
                shape = RoundedCornerShape(size = 12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(all = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Primary600,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "受測者：$subjectName",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Grey900
                    )
                }
            }
            
            Text(
                text = "已完成 ${completedItems.size}/${ExamItem.entries.size} 項測試",
                fontSize = 14.sp,
                color = Grey500,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExamItem.entries.forEach { item ->
                    ExamSessionItemCard(
                        item = item,
                        isCompleted = item in completedItems,
                        isCurrent = item == currentItem,
                        onClick = { onItemClick(item) }
                    )
                }
            }
            
            if (completedItems.size == ExamItem.entries.size) {
                PrimaryButton(
                    text = "完成測試",
                    onClick = onCompleteClick,
                    modifier = Modifier.padding(all = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun ExamSessionItemCard(
    item: ExamItem,
    isCompleted: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isCurrent) Modifier.border(2.dp, Primary600, RoundedCornerShape(size = 8.dp))
                else Modifier
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(size = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) Primary50 else Color.White
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isCompleted) Primary600 else Grey300,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Text(
                text = item.title,
                fontSize = 14.sp,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                color = Grey900,
                modifier = Modifier.weight(1f)
            )
            
            if (!isCompleted) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Grey400
                )
            }
        }
    }
}
