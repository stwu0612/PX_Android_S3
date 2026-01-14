package com.ezcaring.px.ui.screens.device

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezcaring.px.data.model.DeviceResource
import com.ezcaring.px.data.model.IsTestingDeviceResponse
import com.ezcaring.px.ui.components.*
import com.ezcaring.px.ui.theme.*

data class DeviceManagementState(
    val devices: List<DeviceResource> = emptyList(),
    val testingDevice: IsTestingDeviceResponse? = null,
    val selectedDeviceForMenu: DeviceResource? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceManagementScreen(
    state: DeviceManagementState,
    onAddDeviceClick: () -> Unit,
    onDeviceClick: (DeviceResource) -> Unit,
    onDeviceMenuClick: (DeviceResource) -> Unit,
    onSetTestingDevice: (DeviceResource) -> Unit,
    onEditDevice: (DeviceResource) -> Unit,
    onDeleteDevice: (DeviceResource) -> Unit,
    onDismissMenu: () -> Unit,
    onRefresh: () -> Unit,
    onMqttTestClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(title = "裝置管理")
        },
        containerColor = Grey50
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // 背景圖片
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .height(200.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Primary50)
                        )
                    )
            )
            
            // 主要內容
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "裝置列表",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Grey900
                        )
                        
                        Row {
                            // MQTT 測試按鈕
                            TextButton(onClick = onMqttTestClick) {
                                Icon(
                                    imageVector = Icons.Default.SettingsRemote,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = Color(0xFF9C27B0)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "MQTT",
                                    color = Color(0xFF9C27B0),
                                    fontSize = 14.sp
                                )
                            }
                            
                            TextButton(onClick = onAddDeviceClick) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = Primary600
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "新增裝置",
                                    color = Primary600,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
                
                // Device List
                if (state.devices.isEmpty() && !state.isLoading) {
                    item {
                        EmptyDeviceCard(onAddClick = onAddDeviceClick)
                    }
                } else {
                    items(state.devices) { device ->
                        DeviceCard(
                            device = device,
                            isTestingDevice = state.testingDevice?.ulid == device.ulid,
                            isMenuOpen = state.selectedDeviceForMenu?.ulid == device.ulid,
                            onMenuClick = { onDeviceMenuClick(device) },
                            onSetTestingDevice = { onSetTestingDevice(device) },
                            onEdit = { onEditDevice(device) },
                            onDelete = { onDeleteDevice(device) },
                            onDismissMenu = onDismissMenu
                        )
                    }
                }
                
                // Loading
                if (state.isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(all = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Primary600)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceCard(
    device: DeviceResource,
    isTestingDevice: Boolean,
    isMenuOpen: Boolean,
    onMenuClick: () -> Unit,
    onSetTestingDevice: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismissMenu: () -> Unit
) {
    Box {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isTestingDevice) {
                        Modifier.border(2.dp, Primary600, RoundedCornerShape(size = 12.dp))
                    } else Modifier
                ),
            shape = RoundedCornerShape(size = 12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(all = 16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = device.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Grey900
                    )
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isTestingDevice) {
                            Box(
                                modifier = Modifier
                                    .background(Primary600, RoundedCornerShape(size = 12.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "測試中裝置",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        
                        IconButton(onClick = onMenuClick) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "選單",
                                tint = if (isMenuOpen) Primary600 else Grey400
                            )
                        }
                    }
                }
                
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = Grey100
                )
                
                // Device Info
                Text(
                    text = device.deviceModelCode.displayName,
                    fontSize = 14.sp,
                    color = Primary600
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = device.deviceId,
                    fontSize = 14.sp,
                    color = Grey500
                )
            }
        }
        
        // Dropdown Menu
        DropdownMenu(
            expanded = isMenuOpen,
            onDismissRequest = onDismissMenu,
            modifier = Modifier.background(Color.White)
        ) {
            if (!isTestingDevice) {
                DropdownMenuItem(
                    text = { Text("設為測試裝置") },
                    onClick = {
                        onSetTestingDevice()
                        onDismissMenu()
                    },
                    leadingIcon = {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Grey500)
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("編輯") },
                onClick = {
                    onEdit()
                    onDismissMenu()
                },
                leadingIcon = {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = Grey500)
                }
            )
            if (!isTestingDevice) {
                DropdownMenuItem(
                    text = { Text("刪除", color = Error500) },
                    onClick = {
                        onDelete()
                        onDismissMenu()
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Error500)
                    }
                )
            }
        }
    }
}

@Composable
private fun EmptyDeviceCard(onAddClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(size = 12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 20.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "尚未設定測試裝置",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Grey900
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "請先新增並設定一個測試裝置",
                fontSize = 14.sp,
                color = Grey500
            )
            Spacer(modifier = Modifier.height(16.dp))
            PrimaryButton(
                text = "新增裝置",
                onClick = onAddClick,
                style = ButtonStyle.Outlined
            )
        }
    }
}

// ============== 新增裝置頁面 ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDeviceScreen(
    step: AddDeviceStep,
    scannedDevices: List<com.ezcaring.px.ble.BLEDeviceInfo>,
    isScanning: Boolean,
    wifiSsid: String,
    wifiPassword: String,
    isConnecting: Boolean,
    onBackClick: () -> Unit,
    onScanClick: () -> Unit,
    onDeviceSelect: (com.ezcaring.px.ble.BLEDeviceInfo) -> Unit,
    onSsidChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConnectWifi: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            PrimaryToolbar(
                title = when (step) {
                    AddDeviceStep.SCAN_QR -> "掃描 QR Code"
                    AddDeviceStep.SCAN_BLE -> "搜尋裝置"
                    AddDeviceStep.WIFI_SETUP -> "WiFi 設定"
                    AddDeviceStep.COMPLETE -> "完成"
                },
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
        ) {
            when (step) {
                AddDeviceStep.SCAN_BLE -> {
                    BLEScanContent(
                        devices = scannedDevices,
                        isScanning = isScanning,
                        onScanClick = onScanClick,
                        onDeviceSelect = onDeviceSelect
                    )
                }
                AddDeviceStep.WIFI_SETUP -> {
                    WiFiSetupContent(
                        ssid = wifiSsid,
                        password = wifiPassword,
                        isConnecting = isConnecting,
                        onSsidChange = onSsidChange,
                        onPasswordChange = onPasswordChange,
                        onConnect = onConnectWifi
                    )
                }
                else -> {
                    // QR Code Scanner or Complete
                }
            }
        }
    }
}

@Composable
private fun BLEScanContent(
    devices: List<com.ezcaring.px.ble.BLEDeviceInfo>,
    isScanning: Boolean,
    onScanClick: () -> Unit,
    onDeviceSelect: (com.ezcaring.px.ble.BLEDeviceInfo) -> Unit
) {
    Column {
        PrimaryButton(
            text = if (isScanning) "掃描中..." else "開始掃描",
            onClick = onScanClick,
            isLoading = isScanning
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        if (devices.isNotEmpty()) {
            Text(
                text = "找到 ${devices.size} 個裝置",
                fontSize = 14.sp,
                color = Grey500
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            devices.forEach { device ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onDeviceSelect(device) },
                    shape = RoundedCornerShape(size = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(all = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = device.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Grey900
                            )
                            Text(
                                text = device.address,
                                fontSize = 12.sp,
                                color = Grey500
                            )
                        }
                        Text(
                            text = "${device.rssi} dBm",
                            fontSize = 12.sp,
                            color = Grey400
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WiFiSetupContent(
    ssid: String,
    password: String,
    isConnecting: Boolean,
    onSsidChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConnect: () -> Unit
) {
    Column {
        PrimaryTextField(
            value = ssid,
            onValueChange = onSsidChange,
            label = "WiFi 名稱",
            placeholder = "請輸入 WiFi SSID"
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        PrimaryTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = "WiFi 密碼",
            placeholder = "請輸入密碼",
            isPassword = true
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        PrimaryButton(
            text = "連接",
            onClick = onConnect,
            isLoading = isConnecting,
            enabled = ssid.isNotEmpty() && password.isNotEmpty()
        )
    }
}

enum class AddDeviceStep {
    SCAN_QR, SCAN_BLE, WIFI_SETUP, COMPLETE
}
