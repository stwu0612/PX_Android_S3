package com.ezcaring.px.ui.screens.device

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezcaring.px.aws.AWSConfig
import com.ezcaring.px.aws.AWSIoTMqttClient
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

data class MqttLogEntry(
    val timestamp: Long = System.currentTimeMillis(),
    val type: LogType,
    val message: String
) {
    enum class LogType { INFO, SEND, RECEIVE, ERROR, SUCCESS }
    
    fun getFormattedTime(): String {
        return SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date(timestamp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MqttTestScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var mqttClient by remember { mutableStateOf<AWSIoTMqttClient?>(null) }
    var connectionState by remember { mutableStateOf("未連線") }
    var isConnected by remember { mutableStateOf(false) }
    var isConnecting by remember { mutableStateOf(false) }
    var logs by remember { mutableStateOf(listOf<MqttLogEntry>()) }
    
    // 命令參數
    var deviceId by remember { mutableStateOf(AWSConfig.DEVICE_THING_NAME) }
    var testType by remember { mutableStateOf(AWSConfig.TestType.SIT_STAND) }
    var streamName by remember { mutableStateOf("test-session-${System.currentTimeMillis() % 10000}") }
    var testUlid by remember { mutableStateOf("test-${System.currentTimeMillis() % 10000}") }
    
    // 串流模式選擇
    var selectedStreamMode by remember { mutableStateOf(AWSConfig.StreamMode.WEBRTC) }
    var streamModeExpanded by remember { mutableStateOf(false) }
    
    val listState = rememberLazyListState()
    
    fun addLog(type: MqttLogEntry.LogType, message: String) {
        logs = logs + MqttLogEntry(type = type, message = message)
    }
    
    // 發送 MQTT 訊息的通用函數
    fun publishMessage(action: String, payload: JSONObject) {
        scope.launch {
            val topic = AWSConfig.getCommandTopic(
                deviceId = deviceId,
                testType = testType,
                action = action
            )
            
            val payloadStr = payload.toString(2)
            addLog(MqttLogEntry.LogType.SEND, "Topic: $topic\n$payloadStr")
            
            val result = mqttClient?.publish(topic, payloadStr)
            if (result?.isSuccess == true) {
                addLog(MqttLogEntry.LogType.SUCCESS, "已發送 $action")
            } else {
                addLog(MqttLogEntry.LogType.ERROR, "發送失敗: ${result?.exceptionOrNull()?.message}")
            }
        }
    }
    
    // 監聽連線狀態
    LaunchedEffect(mqttClient) {
        mqttClient?.connectionState?.collect { state ->
            connectionState = when (state) {
                AWSIoTMqttClient.MqttConnectionState.DISCONNECTED -> "未連線"
                AWSIoTMqttClient.MqttConnectionState.CONNECTING -> "連線中..."
                AWSIoTMqttClient.MqttConnectionState.CONNECTED -> "已連線"
                AWSIoTMqttClient.MqttConnectionState.CONNECTION_LOST -> "連線中斷"
            }
            isConnected = state == AWSIoTMqttClient.MqttConnectionState.CONNECTED
            isConnecting = state == AWSIoTMqttClient.MqttConnectionState.CONNECTING
        }
    }
    
    // 監聽訊息
    LaunchedEffect(mqttClient) {
        mqttClient?.messages?.collect { msg ->
            addLog(MqttLogEntry.LogType.RECEIVE, "[${msg.topic}]\n${msg.payload}")
        }
    }
    
    // 自動滾動到底部
    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.size - 1)
        }
    }
    
    DisposableEffect(Unit) {
        onDispose {
            mqttClient?.disconnect()
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MQTT 測試") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回")
                    }
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 16.dp)
                    ) {
                        Icon(
                            Icons.Default.Circle,
                            contentDescription = null,
                            tint = when {
                                isConnected -> Color(0xFF4CAF50)
                                isConnecting -> Color(0xFFFFC107)
                                else -> Color(0xFFE0E0E0)
                            },
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(connectionState, fontSize = 14.sp)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }
            
            // 配置檢查
            if (!AWSConfig.isIoTConfigured()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, "警告", tint = Color(0xFFD32F2F))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("AWS IoT 尚未配置", fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F))
                                Text("請在 AWSConfig.kt 填入憑證", fontSize = 12.sp, color = Color(0xFF666666))
                            }
                        }
                    }
                }
            }
            
            // 連線控制
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("連線控制", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Endpoint: ${AWSConfig.IOT_ENDPOINT}", fontSize = 11.sp, color = Color.Gray)
                        Spacer(Modifier.height(12.dp))
                        
                        Row {
                            Button(
                                onClick = {
                                    scope.launch {
                                        if (mqttClient == null) {
                                            mqttClient = AWSIoTMqttClient(context)
                                        }
                                        addLog(MqttLogEntry.LogType.INFO, "正在連接 MQTT...")
                                        val result = mqttClient?.connect()
                                        if (result?.isSuccess == true) {
                                            addLog(MqttLogEntry.LogType.SUCCESS, "MQTT 連接成功!")
                                            
                                            // 訂閱裝置所有訊息
                                            val wildcardTopic = AWSConfig.getDeviceWildcardTopic(deviceId)
                                            addLog(MqttLogEntry.LogType.INFO, "訂閱: $wildcardTopic")
                                            mqttClient?.subscribe(wildcardTopic)
                                        } else {
                                            addLog(MqttLogEntry.LogType.ERROR, "連接失敗: ${result?.exceptionOrNull()?.message}")
                                        }
                                    }
                                },
                                enabled = !isConnected && !isConnecting,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Link, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("連線")
                            }
                            
                            Spacer(Modifier.width(8.dp))
                            
                            Button(
                                onClick = {
                                    mqttClient?.disconnect()
                                    addLog(MqttLogEntry.LogType.INFO, "已斷開連線")
                                },
                                enabled = isConnected,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.LinkOff, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("斷線")
                            }
                        }
                    }
                }
            }
            
            // 參數設定
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("參數設定", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        
                        OutlinedTextField(
                            value = deviceId,
                            onValueChange = { deviceId = it },
                            label = { Text("Device ID") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        
                        Spacer(Modifier.height(8.dp))
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = streamName,
                                onValueChange = { streamName = it },
                                label = { Text("Stream Name") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = testUlid,
                                onValueChange = { testUlid = it },
                                label = { Text("Test ULID") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                        
                        Spacer(Modifier.height(8.dp))
                        
                        // 串流模式選擇
                        ExposedDropdownMenuBox(
                            expanded = streamModeExpanded,
                            onExpandedChange = { streamModeExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = when(selectedStreamMode) {
                                    AWSConfig.StreamMode.WEBRTC -> "WebRTC 即時觀看"
                                    AWSConfig.StreamMode.HLS -> "HLS 錄影"
                                    AWSConfig.StreamMode.DUAL -> "雙軌模式 (WebRTC+HLS)"
                                    else -> selectedStreamMode
                                },
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("串流模式") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = streamModeExpanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = streamModeExpanded,
                                onDismissRequest = { streamModeExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("WebRTC 即時觀看") },
                                    onClick = {
                                        selectedStreamMode = AWSConfig.StreamMode.WEBRTC
                                        streamModeExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("HLS 錄影") },
                                    onClick = {
                                        selectedStreamMode = AWSConfig.StreamMode.HLS
                                        streamModeExpanded = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("雙軌模式 (WebRTC+HLS)") },
                                    onClick = {
                                        selectedStreamMode = AWSConfig.StreamMode.DUAL
                                        streamModeExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
            
            // 串流控制
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("串流控制", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Enter (啟動串流)
                            Button(
                                onClick = {
                                    val payload = JSONObject().apply {
                                        put("action", AWSConfig.Action.ENTER)
                                        put("device_id", deviceId)
                                        put("stream_name", streamName)
                                        put("stream_mode", selectedStreamMode)
                                    }
                                    publishMessage(AWSConfig.Action.ENTER, payload)
                                },
                                enabled = isConnected,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Videocam, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("進入", fontSize = 14.sp)
                            }
                            
                            // Stream Off (關閉串流)
                            Button(
                                onClick = {
                                    val payload = JSONObject().apply {
                                        put("action", AWSConfig.Action.STREAM_OFF)
                                        put("device_id", deviceId)
                                    }
                                    publishMessage(AWSConfig.Action.STREAM_OFF, payload)
                                },
                                enabled = isConnected,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF757575)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.VideocamOff, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("關閉串流", fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
            
            // 測試控制
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("測試控制", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Start Test
                            Button(
                                onClick = {
                                    val payload = JSONObject().apply {
                                        put("action", AWSConfig.Action.START)
                                        put("device_id", deviceId)
                                        put("test_ulid", testUlid)
                                    }
                                    publishMessage(AWSConfig.Action.START, payload)
                                },
                                enabled = isConnected,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("開始測試", fontSize = 14.sp)
                            }
                            
                            // Stop Test
                            Button(
                                onClick = {
                                    val payload = JSONObject().apply {
                                        put("action", AWSConfig.Action.STOP)
                                        put("device_id", deviceId)
                                    }
                                    publishMessage(AWSConfig.Action.STOP, payload)
                                },
                                enabled = isConnected,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Stop, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("停止測試", fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
            
            // Topic 預覽
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Topic 格式預覽", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "px/$deviceId/$testType/{action}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = Color(0xFF795548)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "例: px/$deviceId/$testType/enter",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
            
            // 日誌區域
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("日誌", fontWeight = FontWeight.Bold)
                            TextButton(onClick = { logs = emptyList() }) {
                                Text("清除", fontSize = 12.sp)
                            }
                        }
                        
                        Spacer(Modifier.height(8.dp))
                        
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF1E1E1E), RoundedCornerShape(8.dp))
                        ) {
                            if (logs.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("等待日誌...", color = Color.Gray)
                                }
                            } else {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp)
                                ) {
                                    items(logs) { log ->
                                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                            Row {
                                                Text(
                                                    text = log.getFormattedTime(),
                                                    color = Color(0xFF808080),
                                                    fontSize = 10.sp,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = when(log.type) {
                                                        MqttLogEntry.LogType.INFO -> "[INFO]"
                                                        MqttLogEntry.LogType.SEND -> "[SEND]"
                                                        MqttLogEntry.LogType.RECEIVE -> "[RECV]"
                                                        MqttLogEntry.LogType.ERROR -> "[ERR]"
                                                        MqttLogEntry.LogType.SUCCESS -> "[OK]"
                                                    },
                                                    color = when (log.type) {
                                                        MqttLogEntry.LogType.INFO -> Color(0xFF64B5F6)
                                                        MqttLogEntry.LogType.SEND -> Color(0xFFFFB74D)
                                                        MqttLogEntry.LogType.RECEIVE -> Color(0xFF81C784)
                                                        MqttLogEntry.LogType.ERROR -> Color(0xFFE57373)
                                                        MqttLogEntry.LogType.SUCCESS -> Color(0xFF4CAF50)
                                                    },
                                                    fontSize = 10.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Text(
                                                text = log.message,
                                                color = Color(0xFFE0E0E0),
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
