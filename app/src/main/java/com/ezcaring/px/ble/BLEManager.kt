package com.ezcaring.px.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import org.json.JSONObject
import java.util.UUID

// ============== 資料類別 ==============

data class BLEDeviceInfo(
    val name: String,
    val address: String,
    val rssi: Int,
    val device: BluetoothDevice
)

enum class BLEConnectionState {
    DISCONNECTED, SCANNING, CONNECTING, CONNECTED, DISCONNECTING
}

// BLE 請求類型（對應 iOS BLERequestType）
enum class BLERequestType(val value: String) {
    WIFI_INFO("wifiInfo"),
    DATA_START("dataStart"),
    DATA_CHUNK("dataChunk"),
    DATA_EOF("dataEOF")
}

// BLE 資料類型（對應 iOS BLEDataType）
enum class BLEDataType(val value: String) {
    DEVICE_ID("deviceId"),
    AWS_IOT_ENDPOINT("awsIotEndpoint"),
    CERTIFICATE_PEM("certificatePem"),
    PRIVATE_KEY("privateKey")
}

// BLE 回應結果（對應 iOS BLEResult）
enum class BLEResult(val value: String) {
    WIFI_SUCCESS("wifiSuccess"),
    WIFI_FAILED("wifiFailed"),
    CREDENTIALS_SUCCESS("credentialsSuccess"),
    CREDENTIALS_FAILED("credentialsFailed"),
    PROVISIONING_COMPLETE("provisioningComplete"),
    DATA_RECEIVED("dataReceived"),
    DATA_START_ACK("dataStartAck"),
    CHUNK_ACK("chunkAck"),
    DATA_ERROR("dataError"),
    UNKNOWN("unknown");
    
    companion object {
        fun fromValue(value: String): BLEResult {
            return entries.find { it.value == value } ?: UNKNOWN
        }
    }
}

// BLE 回應（對應 iOS BLEResponse）
data class BLEResponse(
    val result: BLEResult,
    val dataType: BLEDataType? = null,
    val connectedSSID: String? = null,
    val deviceId: String? = null,
    val status: String? = null,
    val thingName: String? = null,
    val transmissionId: String? = null,
    val chunkIndex: Int? = null,
    val error: BLEError? = null
) {
    companion object {
        fun fromJson(json: String): BLEResponse? {
            return try {
                val obj = JSONObject(json)
                val resultStr = obj.optString("result", "unknown")
                BLEResponse(
                    result = BLEResult.fromValue(resultStr),
                    dataType = obj.optString("dataType", null)?.let { dt ->
                        BLEDataType.entries.find { it.value == dt }
                    },
                    connectedSSID = obj.optString("connectedSSID", null),
                    deviceId = obj.optString("deviceId", null),
                    status = obj.optString("status", null),
                    thingName = obj.optString("thingName", null),
                    transmissionId = obj.optString("transmissionId", null),
                    chunkIndex = if (obj.has("chunkIndex")) obj.getInt("chunkIndex") else null,
                    error = if (obj.has("error")) {
                        val errorObj = obj.getJSONObject("error")
                        BLEError(
                            type = errorObj.optString("type", "unknown"),
                            code = errorObj.optString("code", ""),
                            message = errorObj.optString("message", "")
                        )
                    } else null
                )
            } catch (e: Exception) {
                Log.e("BLEManager", "解析 BLE 回應失敗: $e")
                null
            }
        }
    }
}

data class BLEError(
    val type: String,
    val code: String,
    val message: String
)

// ============== BLE Manager ==============

@SuppressLint("MissingPermission")
class BLEManager(private val context: Context) {

    companion object {
        private const val TAG = "BLEManager"
        
        // EZCARING 裝置的 BLE Service UUID（需要確認實際值）
        private val SERVICE_UUID = UUID.fromString("12345678-1234-5678-1234-56789abcdef0")
        private val CHAR_WRITE_UUID = UUID.fromString("12345678-1234-5678-1234-56789abcdef1")
        private val CHAR_NOTIFY_UUID = UUID.fromString("12345678-1234-5678-1234-56789abcdef2")
        private val CCCD_UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        
        private const val CHUNK_SIZE = 180  // BLE MTU 通常是 20-512，保守使用 180
        private const val SCAN_TIMEOUT_MS = 15000L
        private const val CONNECTION_TIMEOUT_MS = 10000L
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private var bluetoothLeScanner: BluetoothLeScanner? = null
    private var bluetoothGatt: BluetoothGatt? = null
    
    private val _connectionState = MutableStateFlow(BLEConnectionState.DISCONNECTED)
    val connectionState: StateFlow<BLEConnectionState> = _connectionState.asStateFlow()
    
    private val _responses = MutableSharedFlow<BLEResponse>(replay = 0, extraBufferCapacity = 10)
    val responses: SharedFlow<BLEResponse> = _responses.asSharedFlow()
    
    private var writeCharacteristic: BluetoothGattCharacteristic? = null
    private var notifyCharacteristic: BluetoothGattCharacteristic? = null
    
    private var currentScanCallback: ScanCallback? = null

    // ============== 權限檢查 ==============
    
    fun checkBluetoothPermission(): Boolean {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN, 
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            listOf(
                Manifest.permission.BLUETOOTH, 
                Manifest.permission.BLUETOOTH_ADMIN, 
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
        return permissions.all { 
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED 
        }
    }

    fun isBluetoothAvailable(): Boolean = bluetoothAdapter?.isEnabled == true
    
    fun getRequiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    // ============== 掃描 ==============
    
    fun scanForDevice(targetName: String): Flow<BLEDeviceInfo> = callbackFlow {
        if (!checkBluetoothPermission()) {
            close(SecurityException("缺少藍牙權限"))
            return@callbackFlow
        }
        if (!isBluetoothAvailable()) {
            close(IllegalStateException("藍牙未開啟"))
            return@callbackFlow
        }
        
        _connectionState.value = BLEConnectionState.SCANNING
        bluetoothLeScanner = bluetoothAdapter?.bluetoothLeScanner
        
        val foundDevices = mutableSetOf<String>()
        
        val scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device
                val name = device.name ?: return
                
                // 檢查是否包含目標名稱
                if (name.contains(targetName, ignoreCase = true)) {
                    if (foundDevices.add(device.address)) {
                        Log.d(TAG, "找到裝置: $name (${device.address})")
                        trySend(BLEDeviceInfo(
                            name = name,
                            address = device.address,
                            rssi = result.rssi,
                            device = device
                        ))
                    }
                }
            }
            
            override fun onScanFailed(errorCode: Int) {
                Log.e(TAG, "掃描失敗: $errorCode")
                _connectionState.value = BLEConnectionState.DISCONNECTED
                close(Exception("BLE 掃描失敗: $errorCode"))
            }
        }
        
        currentScanCallback = scanCallback
        
        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        
        Log.d(TAG, "開始掃描 BLE 裝置，目標: $targetName")
        bluetoothLeScanner?.startScan(null, scanSettings, scanCallback)
        
        awaitClose {
            Log.d(TAG, "停止 BLE 掃描")
            bluetoothLeScanner?.stopScan(scanCallback)
            currentScanCallback = null
            if (_connectionState.value == BLEConnectionState.SCANNING) {
                _connectionState.value = BLEConnectionState.DISCONNECTED
            }
        }
    }
    
    fun stopScan() {
        currentScanCallback?.let {
            bluetoothLeScanner?.stopScan(it)
            currentScanCallback = null
        }
        if (_connectionState.value == BLEConnectionState.SCANNING) {
            _connectionState.value = BLEConnectionState.DISCONNECTED
        }
    }

    // ============== 連接 ==============
    
    suspend fun connect(device: BluetoothDevice): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "連接裝置: ${device.name} (${device.address})")
            _connectionState.value = BLEConnectionState.CONNECTING
            
            bluetoothGatt = device.connectGatt(
                context, 
                false, 
                createGattCallback(), 
                BluetoothDevice.TRANSPORT_LE
            )
            
            // 等待連接完成
            var attempts = 0
            val maxAttempts = (CONNECTION_TIMEOUT_MS / 100).toInt()
            while (_connectionState.value == BLEConnectionState.CONNECTING && attempts < maxAttempts) {
                delay(100)
                attempts++
            }
            
            if (_connectionState.value == BLEConnectionState.CONNECTED) {
                Log.d(TAG, "連接成功")
                Result.success(Unit)
            } else {
                Log.e(TAG, "連接超時")
                disconnect()
                Result.failure(Exception("連線超時"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "連接失敗: $e")
            _connectionState.value = BLEConnectionState.DISCONNECTED
            Result.failure(e)
        }
    }

    fun disconnect() {
        Log.d(TAG, "斷開連接")
        _connectionState.value = BLEConnectionState.DISCONNECTING
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
        writeCharacteristic = null
        notifyCharacteristic = null
        _connectionState.value = BLEConnectionState.DISCONNECTED
    }

    // ============== 發送 WiFi 資訊 ==============
    
    suspend fun sendWifiInfo(ssid: String, password: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (_connectionState.value != BLEConnectionState.CONNECTED) {
                return@withContext Result.failure(Exception("BLE 未連接"))
            }
            
            val writeChar = writeCharacteristic 
                ?: return@withContext Result.failure(Exception("找不到寫入 Characteristic"))
            
            // 建立 JSON 請求（對應 iOS BLEWifiInfoRequest）
            val request = JSONObject().apply {
                put("type", BLERequestType.WIFI_INFO.value)
                put("ssid", ssid)
                put("password", password)
            }
            
            val jsonString = request.toString()
            Log.d(TAG, "發送 WiFi 資訊: $jsonString")
            
            writeChar.value = jsonString.toByteArray(Charsets.UTF_8)
            val success = bluetoothGatt?.writeCharacteristic(writeChar) == true
            
            if (success) {
                delay(100)
                Result.success(Unit)
            } else {
                Result.failure(Exception("寫入 WiFi 資訊失敗"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "發送 WiFi 資訊失敗: $e")
            Result.failure(e)
        }
    }

    // ============== 發送憑證資料 ==============
    
    suspend fun sendData(
        data: ByteArray, 
        dataType: BLEDataType, 
        transmissionId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (_connectionState.value != BLEConnectionState.CONNECTED) {
                return@withContext Result.failure(Exception("BLE 未連接"))
            }
            
            val writeChar = writeCharacteristic 
                ?: return@withContext Result.failure(Exception("找不到寫入 Characteristic"))
            
            val totalChunks = (data.size + CHUNK_SIZE - 1) / CHUNK_SIZE
            
            Log.d(TAG, "開始發送 ${dataType.value}, 大小: ${data.size} bytes, 分片數: $totalChunks")
            
            // 1. 發送 dataStart
            val startRequest = JSONObject().apply {
                put("type", BLERequestType.DATA_START.value)
                put("transmissionId", transmissionId)
                put("dataType", dataType.value)
                put("totalChunks", totalChunks)
                put("totalSize", data.size)
            }
            
            writeChar.value = startRequest.toString().toByteArray(Charsets.UTF_8)
            if (bluetoothGatt?.writeCharacteristic(writeChar) != true) {
                return@withContext Result.failure(Exception("發送 dataStart 失敗"))
            }
            delay(50)
            
            // 2. 發送分片
            for (i in 0 until totalChunks) {
                val start = i * CHUNK_SIZE
                val end = minOf(start + CHUNK_SIZE, data.size)
                val chunk = data.copyOfRange(start, end)
                
                // Base64 編碼
                val base64Data = android.util.Base64.encodeToString(chunk, android.util.Base64.NO_WRAP)
                
                val chunkRequest = JSONObject().apply {
                    put("type", BLERequestType.DATA_CHUNK.value)
                    put("transmissionId", transmissionId)
                    put("chunkIndex", i)
                    put("data", base64Data)
                }
                
                writeChar.value = chunkRequest.toString().toByteArray(Charsets.UTF_8)
                if (bluetoothGatt?.writeCharacteristic(writeChar) != true) {
                    return@withContext Result.failure(Exception("發送分片 $i 失敗"))
                }
                
                Log.d(TAG, "發送分片 ${i + 1}/$totalChunks")
                delay(30)
            }
            
            // 3. 發送 dataEOF
            val eofRequest = JSONObject().apply {
                put("type", BLERequestType.DATA_EOF.value)
                put("transmissionId", transmissionId)
            }
            
            writeChar.value = eofRequest.toString().toByteArray(Charsets.UTF_8)
            if (bluetoothGatt?.writeCharacteristic(writeChar) != true) {
                return@withContext Result.failure(Exception("發送 dataEOF 失敗"))
            }
            delay(50)
            
            Log.d(TAG, "${dataType.value} 發送完成")
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "發送資料失敗: $e")
            Result.failure(e)
        }
    }

    // ============== GATT Callback ==============
    
    private fun createGattCallback() = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            Log.d(TAG, "連接狀態變更: status=$status, newState=$newState")
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "已連接，開始探索服務")
                    gatt.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "已斷開連接")
                    _connectionState.value = BLEConnectionState.DISCONNECTED
                }
            }
        }
        
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            Log.d(TAG, "服務探索完成: status=$status")
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val service = gatt.getService(SERVICE_UUID)
                if (service != null) {
                    Log.d(TAG, "找到目標服務")
                    writeCharacteristic = service.getCharacteristic(CHAR_WRITE_UUID)
                    notifyCharacteristic = service.getCharacteristic(CHAR_NOTIFY_UUID)
                    
                    // 啟用通知
                    notifyCharacteristic?.let { char ->
                        gatt.setCharacteristicNotification(char, true)
                        val descriptor = char.getDescriptor(CCCD_UUID)
                        descriptor?.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        gatt.writeDescriptor(descriptor)
                    }
                    
                    _connectionState.value = BLEConnectionState.CONNECTED
                } else {
                    Log.e(TAG, "找不到目標服務")
                    // 嘗試列出所有服務
                    gatt.services.forEach { svc ->
                        Log.d(TAG, "可用服務: ${svc.uuid}")
                    }
                    _connectionState.value = BLEConnectionState.DISCONNECTED
                }
            } else {
                Log.e(TAG, "服務探索失敗")
                _connectionState.value = BLEConnectionState.DISCONNECTED
            }
        }
        
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt, 
            characteristic: BluetoothGattCharacteristic
        ) {
            if (characteristic.uuid == CHAR_NOTIFY_UUID) {
                characteristic.value?.let { data ->
                    val jsonString = String(data, Charsets.UTF_8)
                    Log.d(TAG, "收到通知: $jsonString")
                    
                    BLEResponse.fromJson(jsonString)?.let { response ->
                        CoroutineScope(Dispatchers.Main).launch {
                            _responses.emit(response)
                        }
                    }
                }
            }
        }
        
        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                Log.e(TAG, "寫入失敗: status=$status")
            }
        }
    }
}
