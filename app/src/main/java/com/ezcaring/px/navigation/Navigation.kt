package com.ezcaring.px.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.ezcaring.px.data.api.*
import com.ezcaring.px.data.model.*
import com.ezcaring.px.ui.screens.device.*
import com.ezcaring.px.ui.screens.exam.*
import com.ezcaring.px.ui.screens.login.*
import com.ezcaring.px.ui.screens.settings.*
import com.ezcaring.px.ui.screens.subject.*
import com.ezcaring.px.ui.screens.result.*
import com.ezcaring.px.ui.theme.*
import com.ezcaring.px.aws.AWSConfig
import com.ezcaring.px.aws.AWSIoTMqttClient
import com.ezcaring.px.EzcaringApp
import com.ezcaring.px.data.local.AppDatabase
import com.ezcaring.px.data.local.entity.SubjectEntity
import com.ezcaring.px.data.local.repository.TestResultRepository
import com.ezcaring.px.data.local.MqttResultHandler
import com.ezcaring.px.data.local.SubjectInfo
import com.ezcaring.px.data.repository.SyncRepository
import kotlinx.coroutines.launch
import org.json.JSONObject

// 導航路由
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    
    const val MAIN = "main"
    const val DEVICE_MANAGEMENT = "device_management"
    const val ADD_DEVICE = "add_device"
    const val MQTT_TEST = "mqtt_test"
    
    const val DATA_MANAGEMENT = "data_management"
    const val ADD_SUBJECT = "add_subject"
    const val SUBJECT_DETAIL = "subject_detail/{subjectId}"
    const val BIOMETRIC = "biometric/{subjectId}"
    
    const val EXAM_MENU = "exam_menu"  // 選擇受測者
    const val EXAM_ITEM_MENU = "exam_item_menu/{subjectId}"  // 選擇測試項目
    const val EXAM_SESSION = "exam_session/{subjectId}"
    const val EXAM_EXECUTION = "exam_execution/{subjectId}/{examItem}"  // 執行測試
    const val EXAM_RESULT = "exam_result/{subjectId}/{examItem}/{isCompleted}/{resultValue}/{hlsStreamName}/{startTime}/{endTime}/{s3VideoUrl}"  // 測試結果頁面（v15: 添加 S3 URL）
    
    // 測試結果回放 (新增)
    const val TEST_RESULT_LIST = "test_result_list"
    const val TEST_SUMMARY = "test_summary/{subjectUlid}"  // 測試總覽
    const val TEST_RESULT_DETAIL = "test_result_detail/{recordId}"
    const val SINGLE_TEST_RESULT = "single_test_result/{recordId}/{examItem}"
    
    const val SETTINGS = "settings"
    const val EDIT_PROFILE = "edit_profile"
    const val CHANGE_PASSWORD = "change_password"
    const val ABOUT_US = "about_us"
}

// 底部導航項目
sealed class BottomNavItem(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    data object Device : BottomNavItem(Routes.DEVICE_MANAGEMENT, "裝置管理", Icons.Default.Devices)
    data object Data : BottomNavItem(Routes.DATA_MANAGEMENT, "資料登錄", Icons.Default.Assignment)
    data object Exam : BottomNavItem(Routes.EXAM_MENU, "測試單元", Icons.Default.Science)
    data object Result : BottomNavItem(Routes.TEST_RESULT_LIST, "測試結果", Icons.Default.PlayCircle)
    data object Settings : BottomNavItem(Routes.SETTINGS, "個人設定", Icons.Default.Person)
}

@Composable
fun AppNavigation(
    isLoggedIn: Boolean,
    onLoginSuccess: () -> Unit,
    onLogout: () -> Unit
) {
    val navController = rememberNavController()
    
    if (isLoggedIn) {
        MainNavigation(
            navController = navController,
            onLogout = onLogout
        )
    } else {
        AuthNavigation(
            navController = navController,
            onLoginSuccess = onLoginSuccess
        )
    }
}

@Composable
private fun AuthNavigation(
    navController: NavHostController,
    onLoginSuccess: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val apiService = remember { NetworkConfig.getApiService() }
    
    // Demo 模式：API 無法連線時允許任意帳號登入
    val demoMode = true
    
    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN
    ) {
        composable(Routes.LOGIN) {
            var state by remember { mutableStateOf(LoginState()) }
            
            LoginScreen(
                state = state,
                onEmailChange = { state = state.copy(email = it) },
                onPasswordChange = { state = state.copy(password = it) },
                onRememberMeChange = { state = state.copy(rememberMe = it) },
                onLoginClick = {
                    // 基本驗證
                    if (state.email.isBlank() || state.password.isBlank()) {
                        state = state.copy(errorMessage = "請輸入帳號和密碼")
                        return@LoginScreen
                    }
                    
                    state = state.copy(isLoading = true, errorMessage = null)
                    scope.launch {
                        try {
                            val response = apiService.login(
                                LoginRequest(
                                    email = state.email,
                                    password = state.password
                                )
                            )
                            if (response.isSuccessful && response.body() != null) {
                                val loginResponse = response.body()!!
                                NetworkConfig.saveTokens(
                                    loginResponse.accessToken,
                                    loginResponse.refreshToken
                                )
                                onLoginSuccess()
                            } else {
                                if (demoMode) {
                                    // Demo 模式：API 回應錯誤也允許登入
                                    onLoginSuccess()
                                } else {
                                    state = state.copy(
                                        isLoading = false,
                                        errorMessage = "登入失敗，請檢查帳號密碼"
                                    )
                                }
                            }
                        } catch (e: Exception) {
                            if (demoMode) {
                                // Demo 模式：網路錯誤也允許登入
                                onLoginSuccess()
                            } else {
                                state = state.copy(
                                    isLoading = false,
                                    errorMessage = "網路錯誤，請稍後再試"
                                )
                            }
                        }
                    }
                },
                onRegisterClick = { navController.navigate(Routes.REGISTER) },
                onForgotPasswordClick = { navController.navigate(Routes.FORGOT_PASSWORD) },
                onSocialLoginClick = { /* TODO */ }
            )
        }
        
        composable(Routes.REGISTER) {
            var state by remember { mutableStateOf(RegisterState()) }
            
            RegisterScreen(
                state = state,
                onNameChange = { state = state.copy(name = it) },
                onEmailChange = { state = state.copy(email = it) },
                onPasswordChange = { state = state.copy(password = it) },
                onConfirmPasswordChange = { state = state.copy(confirmPassword = it) },
                onRegisterClick = {
                    // 基本驗證
                    if (state.name.isBlank() || state.email.isBlank() || state.password.isBlank()) {
                        state = state.copy(errorMessage = "請填寫所有欄位")
                        return@RegisterScreen
                    }
                    if (state.password != state.confirmPassword) {
                        state = state.copy(errorMessage = "密碼不一致")
                        return@RegisterScreen
                    }
                    
                    state = state.copy(isLoading = true, errorMessage = null)
                    scope.launch {
                        try {
                            val response = apiService.register(
                                RegisterRequest(
                                    name = state.name,
                                    email = state.email,
                                    password = state.password
                                )
                            )
                            if (response.isSuccessful && response.body() != null) {
                                val registerResponse = response.body()!!
                                NetworkConfig.saveTokens(registerResponse.token, "")
                                onLoginSuccess()
                            } else {
                                if (demoMode) {
                                    // Demo 模式：註冊失敗也直接登入
                                    onLoginSuccess()
                                } else {
                                    val errorMsg = when {
                                        response.code() == 409 -> "此信箱已被註冊"
                                        response.code() == 400 -> "資料格式錯誤"
                                        else -> "註冊失敗，請稍後再試"
                                    }
                                    state = state.copy(
                                        isLoading = false,
                                        errorMessage = errorMsg
                                    )
                                }
                            }
                        } catch (e: Exception) {
                            if (demoMode) {
                                // Demo 模式：網路錯誤也直接登入
                                onLoginSuccess()
                            } else {
                                state = state.copy(
                                    isLoading = false,
                                    errorMessage = "網路錯誤，請稍後再試"
                                )
                            }
                        }
                    }
                },
                onBackToLoginClick = { navController.popBackStack() }
            )
        }
        
        composable(Routes.FORGOT_PASSWORD) {
            var state by remember { mutableStateOf(ForgotPasswordState()) }
            
            ForgotPasswordScreen(
                state = state,
                onEmailChange = { state = state.copy(email = it) },
                onSubmitClick = {
                    if (state.email.isBlank()) {
                        state = state.copy(errorMessage = "請輸入電子信箱")
                        return@ForgotPasswordScreen
                    }
                    
                    state = state.copy(isLoading = true, errorMessage = null)
                    scope.launch {
                        try {
                            val response = apiService.forgotPassword(
                                ForgotPasswordRequest(email = state.email)
                            )
                            if (response.isSuccessful) {
                                state = state.copy(isLoading = false, isSuccess = true)
                            } else {
                                if (demoMode) {
                                    // Demo 模式：直接顯示成功
                                    state = state.copy(isLoading = false, isSuccess = true)
                                } else {
                                    state = state.copy(
                                        isLoading = false,
                                        errorMessage = "發送失敗，請確認信箱是否正確"
                                    )
                                }
                            }
                        } catch (e: Exception) {
                            if (demoMode) {
                                // Demo 模式：直接顯示成功
                                state = state.copy(isLoading = false, isSuccess = true)
                            } else {
                                state = state.copy(
                                    isLoading = false,
                                    errorMessage = "網路錯誤，請稍後再試"
                                )
                            }
                        }
                    }
                },
                onBackToLoginClick = { navController.popBackStack() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainNavigation(
    navController: NavHostController,
    onLogout: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val app = remember { EzcaringApp.getInstance() }
    
    // MQTT 連接狀態
    val mqttState by app.mqttClient.connectionState.collectAsState()
    
    // 啟動時連接 MQTT
    LaunchedEffect(Unit) {
        app.connectMqtt()
    }
    
    val bottomNavItems = listOf(
        BottomNavItem.Device,
        BottomNavItem.Data,
        BottomNavItem.Exam,
        BottomNavItem.Result,
        BottomNavItem.Settings
    )
    
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    
    // 判斷是否顯示底部導航
    val showBottomBar = currentDestination?.hierarchy?.any { dest ->
        bottomNavItems.any { it.route == dest.route }
    } == true
    
    // 資料庫
    val database = remember { AppDatabase.getInstance(context) }
    val subjectDao = remember { database.subjectDao() }
    
    // 年齡計算函數（支援多種日期格式）
    fun calculateAge(birthDate: String): Int {
        return try {
            // 統一日期格式：支援 yyyy-MM-dd 和 yyyy/MM/dd
            val normalizedDate = birthDate.replace("/", "-")
            val birth = java.time.LocalDate.parse(normalizedDate)
            java.time.Period.between(birth, java.time.LocalDate.now()).years
        } catch (e: Exception) {
            android.util.Log.e("calculateAge", "無法解析日期: $birthDate", e)
            0
        }
    }
    
    // 標準化日期格式（統一使用 yyyy-MM-dd）
    fun normalizeDate(date: String): String {
        return date.replace("/", "-")
    }
    
    // 從資料庫載入受測者
    val subjectsFromDb by subjectDao.getAllSubjects().collectAsState(initial = emptyList())
    
    // 標記是否已初始化預設資料
    var hasInitializedDefaults by remember { mutableStateOf(false) }
    
    // 轉換為 TestTakerResource 並計算年齡
    var subjects by remember { mutableStateOf<List<TestTakerResource>>(emptyList()) }
    
    // 當資料庫資料變更時更新 subjects
    LaunchedEffect(subjectsFromDb, hasInitializedDefaults) {
        android.util.Log.d("Navigation", "subjectsFromDb 更新: ${subjectsFromDb.size} 筆資料, hasInitializedDefaults=$hasInitializedDefaults")
        
        if (subjectsFromDb.isEmpty() && !hasInitializedDefaults) {
            // 只有在資料庫真的是空的，且尚未初始化過預設資料時才插入
            hasInitializedDefaults = true
            android.util.Log.d("Navigation", "資料庫為空，插入預設測試資料")
            
            val defaultSubjects = listOf(
                SubjectEntity(
                    ulid = "01HXYZ123",
                    name = "王小明",
                    gender = "male",
                    birthDate = "1990-05-15",
                    age = calculateAge("1990-05-15")
                ),
                SubjectEntity(
                    ulid = "01HXYZ456", 
                    name = "李小華",
                    gender = "female",
                    birthDate = "1985-08-20",
                    age = calculateAge("1985-08-20")
                )
            )
            subjectDao.insertAll(defaultSubjects)
            
            subjects = defaultSubjects.map { entity ->
                TestTakerResource(
                    ulid = entity.ulid,
                    name = entity.name,
                    genderType = entity.gender,
                    birthDate = entity.birthDate,
                    age = entity.age,
                    height = entity.height,
                    weight = entity.weight
                )
            }
        } else if (subjectsFromDb.isNotEmpty()) {
            // 資料庫有資料，直接使用（不論是預設的還是用戶新增的）
            hasInitializedDefaults = true
            subjects = subjectsFromDb.map { entity ->
                TestTakerResource(
                    ulid = entity.ulid,
                    name = entity.name,
                    genderType = entity.gender,
                    birthDate = entity.birthDate,
                    age = calculateAge(entity.birthDate), // 重新計算年齡確保正確
                    height = entity.height,
                    weight = entity.weight
                )
            }
            android.util.Log.d("Navigation", "已載入 ${subjects.size} 筆受測者資料")
        }
    }
    
    var assistants by remember {
        mutableStateOf(listOf(
            TestAssistantResource(
                ulid = "01HXYZ789",
                name = "測試人員A",
                employeeIdNumber = "EMP001"
            )
        ))
    }
    
    var devices by remember {
        mutableStateOf(listOf(
            // 預設測試裝置
            DeviceResource(
                ulid = "01HDEVICE001",
                deviceId = "PX-TEST-001",
                name = "測試裝置 1",
                deviceModelCode = DeviceModelCode.PX,
                isOnline = true,
                firmwareVersion = "1.0.0"
            )
        ))
    }
    
    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = androidx.compose.ui.graphics.Color.White
                ) {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            icon = { Icon(item.icon, contentDescription = item.title) },
                            label = { Text(item.title) },
                            selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Primary600,
                                selectedTextColor = Primary600,
                                indicatorColor = Primary100,
                                unselectedIconColor = Grey400,
                                unselectedTextColor = Grey400
                            )
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = Routes.DEVICE_MANAGEMENT,
            modifier = Modifier.padding(paddingValues)
        ) {
            // 設備管理
            composable(Routes.DEVICE_MANAGEMENT) {
                var selectedDeviceForMenu by remember { mutableStateOf<DeviceResource?>(null) }
                
                val state = DeviceManagementState(
                    devices = devices,
                    selectedDeviceForMenu = selectedDeviceForMenu
                )
                
                DeviceManagementScreen(
                    state = state,
                    onAddDeviceClick = { navController.navigate(Routes.ADD_DEVICE) },
                    onMqttTestClick = { navController.navigate(Routes.MQTT_TEST) },
                    onDeviceClick = { /* TODO */ },
                    onDeviceMenuClick = { device -> 
                        selectedDeviceForMenu = device
                    },
                    onSetTestingDevice = { /* TODO */ },
                    onEditDevice = { /* TODO */ },
                    onDeleteDevice = { device ->
                        devices = devices.filter { it.ulid != device.ulid }
                        selectedDeviceForMenu = null
                    },
                    onDismissMenu = { selectedDeviceForMenu = null },
                    onRefresh = { /* TODO */ }
                )
            }
            
            composable(Routes.ADD_DEVICE) {
                var step by remember { mutableStateOf(AddDeviceStep.SCAN_BLE) }
                var scannedDevices by remember { mutableStateOf(emptyList<com.ezcaring.px.ble.BLEDeviceInfo>()) }
                var isScanning by remember { mutableStateOf(false) }
                var wifiSsid by remember { mutableStateOf("") }
                var wifiPassword by remember { mutableStateOf("") }
                
                AddDeviceScreen(
                    step = step,
                    scannedDevices = scannedDevices,
                    isScanning = isScanning,
                    wifiSsid = wifiSsid,
                    wifiPassword = wifiPassword,
                    isConnecting = false,
                    onBackClick = { navController.popBackStack() },
                    onScanClick = { 
                        // 直接強制新增一個測試裝置
                        val newDevice = DeviceResource(
                            ulid = "01HDEV${System.currentTimeMillis()}",
                            deviceId = "PX-${(1000..9999).random()}",
                            name = "新裝置 ${devices.size + 1}",
                            deviceModelCode = DeviceModelCode.PX,
                            isOnline = true,
                            firmwareVersion = "1.0.0"
                        )
                        devices = devices + newDevice
                        navController.popBackStack()
                    },
                    onDeviceSelect = { step = AddDeviceStep.WIFI_SETUP },
                    onSsidChange = { wifiSsid = it },
                    onPasswordChange = { wifiPassword = it },
                    onConnectWifi = { /* TODO */ }
                )
            }
            
            // MQTT 測試
            composable(Routes.MQTT_TEST) {
                MqttTestScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }
            
            // 資料管理
            composable(Routes.DATA_MANAGEMENT) {
                var selectedTab by remember { mutableStateOf(DataTab.SUBJECTS) }
                var searchText by remember { mutableStateOf("") }
                
                val state = DataManagementState(
                    selectedTab = selectedTab,
                    searchText = searchText,
                    subjects = subjects,
                    assistants = assistants
                )
                
                DataManagementScreen(
                    state = state,
                    onTabSelect = { selectedTab = it },
                    onSearchTextChange = { searchText = it },
                    onSearchClick = { /* 搜尋邏輯 */ },
                    onAddClick = { navController.navigate(Routes.ADD_SUBJECT) },
                    onSubjectClick = { subject ->
                        navController.navigate("subject_detail/${subject.ulid}")
                    },
                    onAssistantDelete = { assistant ->
                        assistants = assistants.filter { it.ulid != assistant.ulid }
                    }
                )
            }
            
            composable(Routes.ADD_SUBJECT) {
                var name by remember { mutableStateOf("") }
                var gender by remember { mutableStateOf<Gender?>(null) }
                var birthDate by remember { mutableStateOf("") }
                
                AddSubjectScreen(
                    name = name,
                    gender = gender,
                    birthDate = birthDate,
                    onNameChange = { name = it },
                    onGenderChange = { gender = it },
                    onBirthDateChange = { birthDate = it },
                    onSaveClick = {
                        // 新增受測者
                        if (name.isNotBlank() && gender != null) {
                            val ulid = "01H${System.currentTimeMillis()}"
                            // 標準化日期格式：支援 yyyy/MM/dd 和 yyyy-MM-dd
                            val normalizedBirthDate = normalizeDate(birthDate.ifBlank { "1990-01-01" })
                            val calculatedAge = calculateAge(normalizedBirthDate)
                            
                            android.util.Log.d("AddSubject", "新增受測者: name=$name, birthDate=$normalizedBirthDate, age=$calculatedAge")
                            
                            // 存入資料庫
                            scope.launch {
                                val newEntity = SubjectEntity(
                                    ulid = ulid,
                                    name = name,
                                    gender = gender!!.value,
                                    birthDate = normalizedBirthDate,
                                    age = calculatedAge
                                )
                                subjectDao.insert(newEntity)
                                android.util.Log.d("AddSubject", "已存入資料庫: $newEntity")
                            }
                        }
                        navController.popBackStack()
                    },
                    onBackClick = { navController.popBackStack() }
                )
            }
            
            // 受測者詳細頁面
            composable("subject_detail/{subjectId}") { backStackEntry ->
                val subjectId = backStackEntry.arguments?.getString("subjectId") ?: ""
                val subject = subjects.find { it.ulid == subjectId }
                
                val detailResource = subject?.let {
                    TestTakerDetailResource(
                        ulid = it.ulid,
                        name = it.name,
                        idNumber = "",
                        genderType = it.genderType,
                        birthDate = it.birthDate,
                        age = it.age,
                        height = it.height ?: 0.0,
                        weight = it.weight ?: 0.0
                    )
                }
                
                val state = SubjectDetailState(
                    subjectDetail = detailResource,
                    viewMode = SubjectViewMode.EDITABLE
                )
                
                SubjectDetailScreen(
                    state = state,
                    onBackClick = { navController.popBackStack() },
                    onEditClick = { /* TODO */ },
                    onDeleteClick = {
                        // 從資料庫刪除
                        scope.launch {
                            subjectDao.deleteById(subjectId)
                        }
                        navController.popBackStack()
                    },
                    onSarcfClick = { /* TODO */ },
                    onBiometricClick = { 
                        navController.navigate("biometric/$subjectId")
                    },
                    onStartExamClick = { 
                        navController.navigate(Routes.EXAM_MENU)
                    },
                    onEditAssistantClick = { /* TODO */ }
                )
            }
            
            // 生理量測頁面
            composable("biometric/{subjectId}") { backStackEntry ->
                val subjectId = backStackEntry.arguments?.getString("subjectId") ?: ""
                val subject = subjects.find { it.ulid == subjectId }
                
                var biometricState by remember { mutableStateOf(BiometricState()) }
                
                BiometricScreen(
                    subjectName = subject?.name ?: "未知",
                    state = biometricState,
                    onHeightChange = { biometricState = biometricState.copy(height = it) },
                    onWeightChange = { biometricState = biometricState.copy(weight = it) },
                    onSystolicChange = { biometricState = biometricState.copy(bloodPressureSystolic = it) },
                    onDiastolicChange = { biometricState = biometricState.copy(bloodPressureDiastolic = it) },
                    onHeartRateChange = { biometricState = biometricState.copy(heartRate = it) },
                    onGripStrengthChange = { biometricState = biometricState.copy(gripStrength = it) },
                    onCalfCircumferenceChange = { biometricState = biometricState.copy(calfCircumference = it) },
                    onSaveClick = {
                        // Demo 模式：直接顯示儲存成功
                        biometricState = biometricState.copy(isLoading = true)
                        scope.launch {
                            kotlinx.coroutines.delay(500)
                            biometricState = biometricState.copy(
                                isLoading = false,
                                isSaved = true
                            )
                        }
                    },
                    onBackClick = { navController.popBackStack() }
                )
            }
            
            // 測試 - 先選擇受測者
            composable(Routes.EXAM_MENU) {
                // 顯示受測者選擇列表
                ExamSubjectSelectScreen(
                    subjects = subjects,
                    onSubjectClick = { subject ->
                        android.util.Log.d("Navigation", "選擇受測者: ${subject.ulid} - ${subject.name}")
                        navController.navigate("exam_item_menu/${subject.ulid}")
                    },
                    onBackClick = { navController.popBackStack() }
                )
            }
            
            // 選擇測試項目
            composable("exam_item_menu/{subjectId}") { backStackEntry ->
                val subjectId = backStackEntry.arguments?.getString("subjectId") ?: ""
                val subject = subjects.find { it.ulid == subjectId }
                
                android.util.Log.d("Navigation", "進入測試項目選單, subjectId: $subjectId, subject: ${subject?.name}")
                
                ExamItemMenuScreen(
                    subjectName = subject?.name,
                    onItemClick = { item ->
                        android.util.Log.d("Navigation", "準備導航到: exam_execution/$subjectId/${item.id}")
                        navController.navigate("exam_execution/$subjectId/${item.id}")
                        android.util.Log.d("Navigation", "導航完成")
                    },
                    onBackClick = { navController.popBackStack() }
                )
            }
            
            composable("exam_execution/{subjectId}/{examItem}") { backStackEntry ->
                val context = androidx.compose.ui.platform.LocalContext.current
                val subjectId = backStackEntry.arguments?.getString("subjectId") ?: ""
                val examItemId = backStackEntry.arguments?.getString("examItem") ?: "chair_stand"
                val examItem = ExamItem.entries.find { it.id == examItemId } ?: ExamItem.CHAIR_STAND
                
                // ★ 修復：使用 remember 保存受測者資訊，避免 subjects 列表重置導致丟失
                val rememberedSubject = remember(subjectId) {
                    subjects.find { it.ulid == subjectId }
                }
                
                // ★ 如果 remember 的值為空，嘗試直接從資料庫查詢（備份方案）
                var subjectFromDbDirect by remember { mutableStateOf<TestTakerResource?>(null) }
                LaunchedEffect(subjectId) {
                    if (rememberedSubject == null) {
                        val entity = subjectDao.getSubjectById(subjectId)
                        entity?.let {
                            subjectFromDbDirect = TestTakerResource(
                                ulid = it.ulid,
                                name = it.name,
                                genderType = it.gender,
                                birthDate = it.birthDate,
                                age = calculateAge(it.birthDate),
                                height = it.height,
                                weight = it.weight
                            )
                        }
                    }
                }
                
                // 優先使用 remember 的值，其次使用資料庫查詢結果
                val subject = rememberedSubject ?: subjectFromDbDirect
                
                // 關鍵日誌：確認進入了這個 composable
                android.util.Log.d("ExamExecution", "========================================")
                android.util.Log.d("ExamExecution", "進入 exam_execution composable")
                android.util.Log.d("ExamExecution", "subjectId: $subjectId")
                android.util.Log.d("ExamExecution", "subjectName: ${subject?.name}")
                android.util.Log.d("ExamExecution", "rememberedSubject: ${rememberedSubject?.name}")
                android.util.Log.d("ExamExecution", "subjectFromDbDirect: ${subjectFromDbDirect?.name}")
                android.util.Log.d("ExamExecution", "examItemId: $examItemId")
                android.util.Log.d("ExamExecution", "examItem: ${examItem.title} (${examItem.id})")
                android.util.Log.d("ExamExecution", "========================================")
                
                // 【v6 修正】使用全局 MQTT 客戶端，避免多個連線衝突
                val mqttClient = remember { EzcaringApp.getInstance().mqttClient }
                var isMqttConnected by remember(examItemId) { mutableStateOf(false) }
                
                // 測試類型對應
                val testType = when (examItem) {
                    ExamItem.CHAIR_STAND -> AWSConfig.TestType.SIT_STAND
                    ExamItem.WALKING_SPEED -> AWSConfig.TestType.WALK_SPEED
                    ExamItem.BALANCE -> AWSConfig.TestType.BALANCE_FOOT              // 雙腳並排
                    ExamItem.BALANCE_SEMI_TANDEM -> AWSConfig.TestType.BALANCE_HALF  // 半腳並排
                    ExamItem.BALANCE_FULL_TANDEM -> AWSConfig.TestType.BALANCE_HEEL  // 足跟對足尖
                    ExamItem.SINGLE_LEG_STAND -> AWSConfig.TestType.ONE_LEG_STAND
                    ExamItem.FUNCTIONAL_REACH -> AWSConfig.TestType.FUNCTIONAL_REACH
                    ExamItem.GAIT_ANALYSIS -> AWSConfig.TestType.GAIT
                }
                
                android.util.Log.d("ExamExecution", "testType: $testType")
                android.util.Log.d("ExamExecution", ">>> examItem.id=${examItem.id}, examItem.name=${examItem.name}")
                android.util.Log.d("ExamExecution", ">>> 是否為平衡測試: ${examItem == ExamItem.BALANCE}")
                
                val deviceId = AWSConfig.DEVICE_THING_NAME
                android.util.Log.d("ExamExecution", "deviceId: $deviceId")
                
                // 使用 examItemId 作為 key
                var state by remember(examItemId) {
                    mutableStateOf(ExamExecutionState(
                        examItem = examItem,
                        toolbarTitle = subject?.name?.let { "${it} - ${examItem.title}" }
                    ))
                }
                
                // 初始化 MQTT 並自動連線 - 【v6 修正】使用全局連線
                LaunchedEffect(examItemId) {
                    android.util.Log.d("ExamExecution", ">>> LaunchedEffect 開始執行 for: $examItemId")
                    android.util.Log.d("ExamExecution", ">>> 當前 testType=$testType, examItem=${examItem.name}")
                    try {
                        android.util.Log.d("ExamExecution", "【v6】使用全局 MQTT 客戶端...")
                        state = state.copy(isLoading = true)
                        
                        // 【v6 修正】檢查全局連線狀態，如果未連線則連線
                        val currentState = mqttClient.connectionState.value
                        android.util.Log.d("ExamExecution", "當前連線狀態: $currentState")
                        
                        val connectResult = if (currentState != com.ezcaring.px.aws.AWSIoTMqttClient.MqttConnectionState.CONNECTED) {
                            android.util.Log.d("ExamExecution", "開始 MQTT 連接...")
                            mqttClient.connect()
                        } else {
                            android.util.Log.d("ExamExecution", "MQTT 已連接，跳過連線")
                            Result.success(Unit)
                        }
                        android.util.Log.d("ExamExecution", "MQTT 連接結果: ${connectResult.isSuccess}, exception: ${connectResult.exceptionOrNull()?.message}")
                        
                        if (connectResult.isSuccess) {
                            isMqttConnected = true
                            android.util.Log.d("ExamExecution", ">>> MQTT 連接成功!")
                            
                            // 訂閱裝置訊息
                            val wildcardTopic = AWSConfig.getDeviceWildcardTopic(deviceId)
                            android.util.Log.d("ExamExecution", "訂閱 topic: $wildcardTopic")
                            mqttClient.subscribe(wildcardTopic)
                            
                            // 生成 HLS stream name
                            val streamName = "exam-${System.currentTimeMillis()}"
                            
                            // 發送 enter 命令啟動串流
                            android.util.Log.d("ExamExecution", ">>> 準備發送 enter 命令, testType=$testType")
                            val enterTopic = AWSConfig.getCommandTopic(
                                deviceId = deviceId,
                                testType = testType,
                                action = AWSConfig.Action.ENTER
                            )
                            val enterPayload = JSONObject().apply {
                                put("action", AWSConfig.Action.ENTER)
                                put("device_id", deviceId)
                                put("test_type", testType)
                                put("stream_name", streamName)
                                put("stream_mode", AWSConfig.StreamMode.DUAL)
                            }.toString()
                            
                            android.util.Log.d("ExamExecution", ">>> 發送 MQTT enter 命令")
                            android.util.Log.d("ExamExecution", "Topic: $enterTopic")
                            android.util.Log.d("ExamExecution", "Payload: $enterPayload")
                            android.util.Log.d("ExamExecution", ">>> HLS Stream Name: $streamName")
                            mqttClient.publish(enterTopic, enterPayload)
                            android.util.Log.d("ExamExecution", ">>> MQTT enter 命令已發送")
                            
                            // 設定 WebRTC 配置和 HLS stream name
                            state = state.copy(
                                isLoading = false,
                                hlsStreamName = streamName,
                                webRTCConfig = WebRTCViewerConfig(
                                    region = AWSConfig.KVS_REGION,
                                    channelArn = AWSConfig.KVS_CHANNEL_ARN,
                                    channelName = AWSConfig.KVS_CHANNEL_NAME,
                                    accessKeyId = AWSConfig.AWS_ACCESS_KEY_ID,
                                    secretAccessKey = AWSConfig.AWS_SECRET_ACCESS_KEY,
                                    sessionToken = AWSConfig.AWS_SESSION_TOKEN
                                )
                            )
                        } else {
                            val errorMsg = "MQTT 連接失敗: ${connectResult?.exceptionOrNull()?.message ?: "未知錯誤"}"
                            android.util.Log.e("ExamExecution", errorMsg)
                            state = state.copy(
                                isLoading = false,
                                errorMessage = errorMsg
                            )
                        }
                    } catch (e: Exception) {
                        val errorMsg = "連接錯誤: ${e.message}"
                        android.util.Log.e("ExamExecution", errorMsg, e)
                        state = state.copy(
                            isLoading = false,
                            errorMessage = errorMsg
                        )
                    }
                    android.util.Log.d("ExamExecution", ">>> LaunchedEffect 結束 for: $examItemId")
                }
                
                // 收集 MQTT 消息並處理結果
                val resultHandler = remember { MqttResultHandler.getInstance(context) }
                
                // 計算受測者年齡
                val subjectAge = subject?.birthDate?.let { birthDate ->
                    try {
                        val normalizedDate = birthDate.replace("/", "-")
                        val birth = java.time.LocalDate.parse(normalizedDate)
                        java.time.Period.between(birth, java.time.LocalDate.now()).years
                    } catch (e: Exception) { 0 }
                } ?: 0
                
                // ★ 使用 remember 保存受測者資訊，防止重組時丟失
                // 只有當 subject 不為 null 時才更新，這樣即使 subjects 列表暫時為空也能保留
                val subjectInfo = remember(subjectId) {
                    subject?.let {
                        SubjectInfo(
                            ulid = it.ulid,
                            name = it.name,
                            age = subjectAge,
                            gender = if (it.genderType == "male") Gender.MALE else Gender.FEMALE
                        )
                    }
                } ?: subject?.let {
                    // 如果 remember 返回 null（首次進入時 subject 就是 null），嘗試用當前 subject 建立
                    SubjectInfo(
                        ulid = it.ulid,
                        name = it.name,
                        age = subjectAge,
                        gender = if (it.genderType == "male") Gender.MALE else Gender.FEMALE
                    )
                }
                
                // 額外日誌：追蹤 subjectInfo 狀態
                android.util.Log.d("ExamExecution", ">>> subjectInfo: ${subjectInfo?.name ?: "NULL"}, ulid=${subjectInfo?.ulid ?: "NULL"}")
                
                LaunchedEffect(mqttClient, isMqttConnected) {
                    if (isMqttConnected && mqttClient != null) {
                        android.util.Log.d("ExamExecution", "開始收集 MQTT 消息...")
                        android.util.Log.d("ExamExecution", "受測者: ${subjectInfo?.name}, 年齡: ${subjectInfo?.age}")
                        
                        // ★ 在這裡再次捕獲 subjectInfo，確保在 coroutine 中使用的是穩定的值
                        val capturedSubjectInfo = subjectInfo
                        android.util.Log.d("ExamExecution", ">>> capturedSubjectInfo: ${capturedSubjectInfo?.name ?: "NULL"}")
                        
                        mqttClient.messages?.collect { message ->
                            android.util.Log.d("ExamExecution", "收到 MQTT 消息: ${message.topic}")
                            
                            // 【v11 新增】處理 stream/status 消息，更新正確的 HLS stream name
                            if (message.topic.endsWith("/stream/status")) {
                                try {
                                    val json = org.json.JSONObject(message.payload)
                                    val hlsInfo = json.optJSONObject("hls")
                                    val hlsStreamName = hlsInfo?.optString("stream_name", null)
                                    if (!hlsStreamName.isNullOrEmpty()) {
                                        android.util.Log.d("ExamExecution", ">>> 從 stream/status 更新 HLS Stream Name: $hlsStreamName")
                                        state = state.copy(hlsStreamName = hlsStreamName)
                                    }
                                } catch (e: Exception) {
                                    android.util.Log.e("ExamExecution", "解析 stream/status 失敗: ${e.message}")
                                }
                            }
                            
                            // 【v11 新增】處理 video_url 更新消息
                            if (message.topic.endsWith("/video_url")) {
                                android.util.Log.d("ExamExecution", ">>> 收到 video_url 更新")
                                resultHandler.handleVideoUrlUpdate(
                                    topic = message.topic,
                                    payload = message.payload
                                )
                            }
                            
                            // 處理 result 消息
                            if (message.topic.endsWith("/result")) {
                                android.util.Log.d("ExamExecution", ">>> 收到測試結果")
                                android.util.Log.d("ExamExecution", ">>> HLS Stream Name: ${state.hlsStreamName}")
                                
                                // 【v5 修正】恢復自動存入資料庫，使用捕獲的 subjectInfo
                                android.util.Log.d("ExamExecution", ">>> 自動存入資料庫 (v5)")
                                if (capturedSubjectInfo != null) {
                                    android.util.Log.d("ExamExecution", ">>> 呼叫 handleResult: ${capturedSubjectInfo.name}")
                                    resultHandler.handleResult(
                                        topic = message.topic,
                                        payload = message.payload,
                                        subjectInfo = capturedSubjectInfo
                                    )
                                } else {
                                    android.util.Log.w("ExamExecution", ">>> subjectInfo 為 null，無法存入資料庫")
                                }
                                
                                // 解析結果值並自動導航到結果頁面
                                try {
                                    val json = org.json.JSONObject(message.payload)
                                    // result 可能是物件或數字
                                    val resultValue = if (json.has("result")) {
                                        val resultElement = json.get("result")
                                        if (resultElement is org.json.JSONObject) {
                                            resultElement.optDouble("duration", 0.0)
                                        } else {
                                            json.optDouble("result", 0.0)
                                        }
                                    } else {
                                        0.0
                                    }
                                    
                                    // 【v11 新增】提取錄影資訊
                                    val recording = json.optJSONObject("recording")
                                    val recordingStartTime = recording?.optString("start_time", "") ?: ""
                                    val recordingEndTime = recording?.optString("end_time", "") ?: ""
                                    // 【v11 重要】從 recording 提取正確的 HLS stream name
                                    val hlsStreamFromRecording = recording?.optString("hls_stream_name", null)
                                    val hlsStream = hlsStreamFromRecording ?: state.hlsStreamName ?: "none"
                                    
                                    // 【v15 新增】提取 S3 Video URL
                                    val s3VideoUrl = recording?.optString("s3_video_url", null) 
                                        ?: json.optString("s3_video_url", null)
                                    val encodedS3Url = if (!s3VideoUrl.isNullOrEmpty()) {
                                        java.net.URLEncoder.encode(s3VideoUrl, "UTF-8")
                                    } else "none"
                                    
                                    android.util.Log.d("ExamExecution", ">>> 錄影時間: $recordingStartTime ~ $recordingEndTime")
                                    android.util.Log.d("ExamExecution", ">>> S3 Video URL: $s3VideoUrl")
                                    android.util.Log.d("ExamExecution", ">>> HLS Stream (from recording): $hlsStreamFromRecording")
                                    android.util.Log.d("ExamExecution", ">>> 最終 HLS Stream: $hlsStream")
                                    
                                    // URL 編碼時間（將 : 替換為 _，將 - 替換為 ~）
                                    val encodedStartTime = if (recordingStartTime.isNotEmpty()) 
                                        recordingStartTime.replace(":", "_").replace("-", "~") else "none"
                                    val encodedEndTime = if (recordingEndTime.isNotEmpty()) 
                                        recordingEndTime.replace(":", "_").replace("-", "~") else "none"
                                    
                                    android.util.Log.d("ExamExecution", ">>> 自動導航到結果頁面: result=$resultValue, s3=$encodedS3Url")
                                    
                                    // 自動導航到結果頁面（包含 S3 URL）
                                    navController.navigate("exam_result/$subjectId/${examItem.id}/true/$resultValue/$hlsStream/$encodedStartTime/$encodedEndTime/$encodedS3Url") {
                                        popUpTo("exam_execution/$subjectId/${examItem.id}") { inclusive = true }
                                    }
                                } catch (e: Exception) {
                                    android.util.Log.e("ExamExecution", "解析結果失敗: ${e.message}")
                                }
                            }
                        }
                    }
                }
                
                // 【v6 修正】離開時只發送 stream_off，不斷開全局連線
                DisposableEffect(examItemId) {
                    onDispose {
                        android.util.Log.d("ExamExecution", "清理 for: $examItemId (不斷開全局連線)")
                        scope.launch {
                            try {
                                if (isMqttConnected) {
                                    val streamOffTopic = AWSConfig.getCommandTopic(
                                        deviceId = deviceId,
                                        testType = testType,
                                        action = AWSConfig.Action.STREAM_OFF
                                    )
                                    val streamOffPayload = JSONObject().apply {
                                        put("action", AWSConfig.Action.STREAM_OFF)
                                        put("device_id", deviceId)
                                    }.toString()
                                    
                                    mqttClient.publish(streamOffTopic, streamOffPayload)
                                }
                                // 【v6 修正】不斷開全局連線
                                // mqttClient.disconnect() // 移除！
                            } catch (e: Exception) {
                                // 忽略錯誤
                            }
                        }
                    }
                }
                
                // 日誌：確認即將渲染 ExamExecutionScreen
                android.util.Log.d("ExamExecution", "準備渲染 ExamExecutionScreen")
                android.util.Log.d("ExamExecution", "state.examItem: ${state.examItem.id}")
                android.util.Log.d("ExamExecution", "state.isLoading: ${state.isLoading}")
                android.util.Log.d("ExamExecution", "state.errorMessage: ${state.errorMessage}")
                
                ExamExecutionScreen(
                    state = state,
                    onBackClick = { navController.popBackStack() },
                    onStartClick = { timeCorrection ->  // 【v7 修改】接收校正值
                        android.util.Log.d("ExamExecution", ">>> onStartClick 被觸發, timeCorrection=$timeCorrection")
                        // 發送 start 命令
                        scope.launch {
                            val startTopic = AWSConfig.getCommandTopic(
                                deviceId = deviceId,
                                testType = testType,
                                action = AWSConfig.Action.START
                            )
                            val startPayload = JSONObject().apply {
                                put("action", AWSConfig.Action.START)
                                put("device_id", deviceId)
                                put("test_ulid", "test-${System.currentTimeMillis()}")
                                put("time_correction", timeCorrection.toDouble())  // 【v7 新增】傳送校正值
                            }.toString()
                            
                            android.util.Log.d("ExamExecution", "發送 start 到: $startTopic")
                            android.util.Log.d("ExamExecution", "Payload: $startPayload")
                            mqttClient.publish(startTopic, startPayload)
                        }
                        state = state.copy(mode = ExamExecutionMode.RECORDING)
                    },
                    onNextStepClick = {
                        android.util.Log.d("ExamExecution", ">>> onNextStepClick 被觸發")
                        // 發送 stop 命令
                        scope.launch {
                            val stopTopic = AWSConfig.getCommandTopic(
                                deviceId = deviceId,
                                testType = testType,
                                action = AWSConfig.Action.STOP
                            )
                            val stopPayload = JSONObject().apply {
                                put("action", AWSConfig.Action.STOP)
                                put("device_id", deviceId)
                            }.toString()
                            
                            android.util.Log.d("ExamExecution", "發送 stop 到: $stopTopic")
                            mqttClient.publish(stopTopic, stopPayload)
                        }
                        // 導航到結果頁面（手動完成時沒有精確時間和 S3 URL）
                        val resultValue = state.recordingResult ?: 0.0
                        val hlsStream = state.hlsStreamName ?: "none"
                        android.util.Log.d("ExamExecution", "導航到結果頁面: isCompleted=true, result=$resultValue, hls=$hlsStream")
                        navController.navigate("exam_result/$subjectId/${examItem.id}/true/$resultValue/$hlsStream/none/none/none") {
                            popUpTo("exam_execution/$subjectId/${examItem.id}") { inclusive = true }
                        }
                    },
                    onUnableToCompleteClick = {
                        android.util.Log.d("ExamExecution", ">>> onUnableToCompleteClick 被觸發")
                        // 發送 stop 命令
                        scope.launch {
                            val stopTopic = AWSConfig.getCommandTopic(
                                deviceId = deviceId,
                                testType = testType,
                                action = AWSConfig.Action.STOP
                            )
                            val stopPayload = JSONObject().apply {
                                put("action", AWSConfig.Action.STOP)
                                put("device_id", deviceId)
                            }.toString()
                            mqttClient.publish(stopTopic, stopPayload)
                        }
                        // 導航到結果頁面 (無法完成)
                        val hlsStream = state.hlsStreamName ?: "none"
                        android.util.Log.d("ExamExecution", "導航到結果頁面: isCompleted=false, hls=$hlsStream")
                        navController.navigate("exam_result/$subjectId/${examItem.id}/false/0.0/$hlsStream/none/none/none") {
                            popUpTo("exam_execution/$subjectId/${examItem.id}") { inclusive = true }
                        }
                    }
                )
            }
            
            // 測試結果頁面 (v15: 添加 S3 URL 參數)
            composable("exam_result/{subjectId}/{examItem}/{isCompleted}/{resultValue}/{hlsStreamName}/{startTime}/{endTime}/{s3VideoUrl}") { backStackEntry ->
                val subjectId = backStackEntry.arguments?.getString("subjectId") ?: ""
                val examItemId = backStackEntry.arguments?.getString("examItem") ?: "chair_stand"
                val isCompleted = backStackEntry.arguments?.getString("isCompleted")?.toBoolean() ?: true
                val resultValue = backStackEntry.arguments?.getString("resultValue")?.toDoubleOrNull() ?: 0.0
                val hlsStreamName = backStackEntry.arguments?.getString("hlsStreamName")?.takeIf { it != "none" }
                
                // 【v11 新增】提取並解碼時間參數
                val encodedStartTime = backStackEntry.arguments?.getString("startTime") ?: "none"
                val encodedEndTime = backStackEntry.arguments?.getString("endTime") ?: "none"
                // URL 解碼：將 _ 替換回 :，將 ~ 替換回 -
                val recordingStartTime = encodedStartTime.takeIf { it != "none" }
                    ?.replace("_", ":")?.replace("~", "-")
                val recordingEndTime = encodedEndTime.takeIf { it != "none" }
                    ?.replace("_", ":")?.replace("~", "-")
                
                // 【v15 新增】提取 S3 Video URL
                val encodedS3Url = backStackEntry.arguments?.getString("s3VideoUrl") ?: "none"
                val s3VideoUrl = if (encodedS3Url != "none") {
                    try {
                        java.net.URLDecoder.decode(encodedS3Url, "UTF-8")
                    } catch (e: Exception) { null }
                } else null
                
                val examItem = ExamItem.entries.find { it.id == examItemId } ?: ExamItem.CHAIR_STAND
                val subject = subjects.find { it.ulid == subjectId }
                
                // 計算受測者年齡
                val subjectAge = subject?.birthDate?.let { birthDate ->
                    try {
                        val birth = java.time.LocalDate.parse(birthDate)
                        java.time.Period.between(birth, java.time.LocalDate.now()).years
                    } catch (e: Exception) { 0 }
                } ?: 0
                
                android.util.Log.d("ExamResult", "========================================")
                android.util.Log.d("ExamResult", "進入測試結果頁面")
                android.util.Log.d("ExamResult", "subjectId: $subjectId, examItem: ${examItem.title}")
                android.util.Log.d("ExamResult", "isCompleted: $isCompleted, resultValue: $resultValue")
                android.util.Log.d("ExamResult", "hlsStreamName: $hlsStreamName")
                android.util.Log.d("ExamResult", "s3VideoUrl: $s3VideoUrl")
                android.util.Log.d("ExamResult", "錄影時間: $recordingStartTime ~ $recordingEndTime")
                android.util.Log.d("ExamResult", "========================================")
                
                val repository = remember { TestResultRepository.getInstance(context) }
                
                var examResultState by remember {
                    mutableStateOf(ExamResultState(
                        examItem = examItem,
                        isCompleted = isCompleted,
                        // 【修正】0 分也是有效結果，只有負數才視為無效
                        resultValue = if (resultValue >= 0) resultValue else null,
                        s3VideoUrl = s3VideoUrl,              // 【v15 新增】S3 URL（優先）
                        hlsStreamName = hlsStreamName,
                        recordingStartTime = recordingStartTime,  // 【v11 新增】
                        recordingEndTime = recordingEndTime,      // 【v11 新增】
                        subjectName = subject?.name,
                        subjectAge = subjectAge
                    ))
                }
                
                // 【v5 修正】檢查是否已經自動儲存（有 resultValue 表示來自 MQTT result，已經在 ExamExecution 中存入 DB）
                val alreadySavedByMqtt = resultValue > 0
                
                // 如果是 MQTT result 自動導航來的，已經在 ExamExecution 中存入 DB 了
                LaunchedEffect(alreadySavedByMqtt) {
                    if (alreadySavedByMqtt && !examResultState.isSaved) {
                        android.util.Log.d("ExamResult", ">>> 由 MQTT result 自動導航，已自動存入 DB，標記為已儲存")
                        examResultState = examResultState.copy(isSaved = true)
                    }
                }
                
                ExamResultScreen(
                    state = examResultState,
                    onSaveClick = {
                        // 【v5 修正】MQTT result 已經在 ExamExecution 中自動存入 DB
                        // 這裡只處理「手動完成」的情況（沒有 resultValue）
                        
                        android.util.Log.d("ExamResult", ">>> onSaveClick 被觸發")
                        android.util.Log.d("ExamResult", ">>> alreadySavedByMqtt=$alreadySavedByMqtt")
                        
                        if (alreadySavedByMqtt) {
                            // 已經在 ExamExecution 中自動儲存，只需設置狀態
                            android.util.Log.d("ExamResult", ">>> 結果已自動儲存到 DB，只更新 UI 狀態")
                            examResultState = examResultState.copy(isSaved = true)
                        } else {
                            // 手動完成的情況，需要儲存到資料庫
                            android.util.Log.d("ExamResult", ">>> 手動完成，需要儲存到資料庫")
                            examResultState = examResultState.copy(isSaving = true)
                            
                            scope.launch {
                                try {
                                    val subjectInfo = subject?.let {
                                        SubjectInfo(
                                            ulid = it.ulid,
                                            name = it.name,
                                            age = subjectAge,
                                            gender = if (it.genderType == "male") Gender.MALE else Gender.FEMALE
                                        )
                                    }
                                    
                                    val testType = when (examItem) {
                                        ExamItem.CHAIR_STAND -> "sit_stand"
                                        ExamItem.WALKING_SPEED -> "walk_speed"
                                        ExamItem.BALANCE -> "balance_foot"
                                        ExamItem.BALANCE_SEMI_TANDEM -> "balance_half_foot"
                                        ExamItem.BALANCE_FULL_TANDEM -> "balance_heel_toe"
                                        ExamItem.SINGLE_LEG_STAND -> "one_leg_stand"
                                        ExamItem.FUNCTIONAL_REACH -> "functional_reach"
                                        ExamItem.GAIT_ANALYSIS -> "gait"
                                    }
                                    
                                    val unit = when (examItem) {
                                        ExamItem.CHAIR_STAND, ExamItem.WALKING_SPEED -> "秒"
                                        ExamItem.BALANCE, ExamItem.BALANCE_SEMI_TANDEM, ExamItem.BALANCE_FULL_TANDEM -> "秒"
                                        ExamItem.SINGLE_LEG_STAND -> "秒"
                                        ExamItem.FUNCTIONAL_REACH -> "公分"
                                        ExamItem.GAIT_ANALYSIS -> "度"
                                    }
                                    
                                    val syncRepository = SyncRepository()
                                    val resultUlid = syncRepository.generateUlid()
                                    
                                    // 只有手動完成時才需要儲存到資料庫
                                    repository.saveTestResult(
                                        subjectUlid = subjectInfo?.ulid ?: "unknown",
                                        subjectName = subjectInfo?.name ?: "未知受測者",
                                        subjectAge = subjectInfo?.age ?: 0,
                                        gender = subjectInfo?.gender ?: Gender.MALE,
                                        testType = testType,
                                        resultValue = examResultState.resultValue ?: 0.0,
                                        unit = unit,
                                        deviceId = AWSConfig.DEVICE_THING_NAME,
                                        testUlid = resultUlid,
                                        hlsStreamName = examResultState.hlsStreamName,
                                        recordingStartTime = recordingStartTime,
                                        recordingEndTime = recordingEndTime
                                    )
                                    
                                    android.util.Log.d("ExamResult", ">>> 手動結果儲存成功!")
                                    
                                    examResultState = examResultState.copy(
                                        isSaving = false,
                                        isSaved = true
                                    )
                                } catch (e: Exception) {
                                    android.util.Log.e("ExamResult", ">>> 儲存失敗: ${e.message}", e)
                                    examResultState = examResultState.copy(
                                        isSaving = false,
                                        errorMessage = "儲存失敗: ${e.message}"
                                    )
                                }
                            }
                        }
                    },
                    onRetestClick = {
                        android.util.Log.d("ExamResult", "重新測試")
                        // 導航回測試執行頁面
                        val encodedStart = (recordingStartTime ?: "none").replace(":", "_").replace("-", "~")
                        val encodedEnd = (recordingEndTime ?: "none").replace(":", "_").replace("-", "~")
                        val encodedS3 = if (!s3VideoUrl.isNullOrEmpty()) {
                            try { java.net.URLEncoder.encode(s3VideoUrl, "UTF-8") } catch (e: Exception) { "none" }
                        } else "none"
                        navController.navigate("exam_execution/$subjectId/${examItem.id}") {
                            popUpTo("exam_result/$subjectId/${examItem.id}/$isCompleted/$resultValue/${hlsStreamName ?: "none"}/$encodedStart/$encodedEnd/$encodedS3") { inclusive = true }
                        }
                    },
                    onBackClick = {
                        android.util.Log.d("ExamResult", "返回 (顯示確認對話框)")
                    },
                    onConfirmLeave = {
                        android.util.Log.d("ExamResult", "確認離開")
                        // 返回測試項目選單
                        navController.navigate("exam_item_menu/$subjectId") {
                            popUpTo("exam_item_menu/$subjectId") { inclusive = true }
                        }
                    }
                )
            }
            
            // 個人設定
            composable(Routes.SETTINGS) {
                // 【v2 新增】重置設備狀態
                var isResettingDevice by remember { mutableStateOf(false) }
                val coroutineScope = rememberCoroutineScope()
                val settingsMqttClient = remember { EzcaringApp.getInstance().mqttClient }
                
                val state = remember(isResettingDevice) {
                    PersonalSettingsState(
                        name = "測試使用者",
                        email = "test@example.com",
                        isResettingDevice = isResettingDevice
                    )
                }
                
                PersonalSettingsScreen(
                    state = state,
                    onEditProfileClick = { navController.navigate(Routes.EDIT_PROFILE) },
                    onChangePasswordClick = { navController.navigate(Routes.CHANGE_PASSWORD) },
                    onLanguageSwitchClick = { /* TODO */ },
                    onAppVersionClick = { /* TODO */ },
                    onQnaClick = { /* TODO */ },
                    onSupportClick = { /* TODO */ },
                    onTermsClick = { /* TODO */ },
                    onAboutUsClick = { navController.navigate(Routes.ABOUT_US) },
                    onLogoutClick = onLogout,
                    onDeleteAccountClick = { /* TODO */ },
                    // 【v2 新增】重置遠端機器環境
                    onResetDeviceClick = {
                        coroutineScope.launch {
                            isResettingDevice = true
                            android.util.Log.d("Settings", "發送重置 Jetson 指令...")
                            
                            try {
                                val result = settingsMqttClient.resetJetsonDevice()
                                if (result.isSuccess) {
                                    android.util.Log.d("Settings", "重置指令發送成功")
                                    // 等待 Jetson 重啟
                                    kotlinx.coroutines.delay(3000)
                                } else {
                                    android.util.Log.e("Settings", "重置指令發送失敗: ${result.exceptionOrNull()}")
                                }
                            } catch (e: Exception) {
                                android.util.Log.e("Settings", "重置指令異常: $e")
                            }
                            
                            isResettingDevice = false
                        }
                    }
                )
            }
            
            composable(Routes.EDIT_PROFILE) {
                var name by remember { mutableStateOf("測試使用者") }
                
                EditProfileScreen(
                    name = name,
                    onNameChange = { name = it },
                    onSaveClick = { navController.popBackStack() },
                    onBackClick = { navController.popBackStack() }
                )
            }
            
            composable(Routes.CHANGE_PASSWORD) {
                var currentPassword by remember { mutableStateOf("") }
                var newPassword by remember { mutableStateOf("") }
                var confirmPassword by remember { mutableStateOf("") }
                
                ChangePasswordScreen(
                    currentPassword = currentPassword,
                    newPassword = newPassword,
                    confirmPassword = confirmPassword,
                    onCurrentPasswordChange = { currentPassword = it },
                    onNewPasswordChange = { newPassword = it },
                    onConfirmPasswordChange = { confirmPassword = it },
                    onSaveClick = { navController.popBackStack() },
                    onBackClick = { navController.popBackStack() }
                )
            }
            
            composable(Routes.ABOUT_US) {
                AboutUsScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }
            
            // ============== 測試結果回放 ==============
            
            // 測試結果列表頁面
            composable(Routes.TEST_RESULT_LIST) {
                val repository = remember { TestResultRepository.getInstance(context) }
                val results by repository.getRecentResults(100).collectAsState(initial = emptyList())
                
                // 調試日誌
                android.util.Log.d("TestResultList", "========================================")
                android.util.Log.d("TestResultList", "從資料庫讀取結果數量: ${results.size}")
                results.forEach { result ->
                    android.util.Log.d("TestResultList", "  - ${result.subjectName}: ${result.testType} = ${result.resultValue} (${result.testDate})")
                }
                android.util.Log.d("TestResultList", "========================================")
                
                var searchQuery by remember { mutableStateOf("") }
                
                // 將 Entity 轉換為 UI 需要的格式 - 按受測者分組
                val testRecords = remember(results) {
                    results.groupBy { it.subjectUlid }.map { (subjectUlid, subjectResults) ->
                        val first = subjectResults.first()
                        val latestDate = subjectResults.maxByOrNull { it.createdAt }?.testDate ?: first.testDate
                        
                        // 按測試類型分組，每個類型保留所有測試記錄
                        val groupedByType = subjectResults.groupBy { entity ->
                            when (entity.testType) {
                                "sit_stand" -> ExamItem.CHAIR_STAND
                                "walk_speed" -> ExamItem.WALKING_SPEED
                                "balance_foot" -> ExamItem.BALANCE
                                "balance_half_foot" -> ExamItem.BALANCE_SEMI_TANDEM
                                "balance_heel_toe" -> ExamItem.BALANCE_FULL_TANDEM
                                "one_leg_stand" -> ExamItem.SINGLE_LEG_STAND
                                "functional_reach" -> ExamItem.FUNCTIONAL_REACH
                                "gait_standing", "gait" -> ExamItem.GAIT_ANALYSIS
                                else -> null
                            }
                        }.filterKeys { it != null }.mapKeys { it.key!! }
                        
                        TestResultRecord(
                            ulid = subjectUlid,
                            subjectName = first.subjectName,
                            subjectAge = first.subjectAge,
                            gender = if (first.gender == "female") Gender.FEMALE else Gender.MALE,
                            testDate = latestDate.replace("-", "/"),
                            sppbScore = subjectResults.mapNotNull { it.score }.sum().coerceAtMost(12),
                            riskLevel = when {
                                subjectResults.mapNotNull { it.score }.sum() >= 10 -> RiskLevel.LOW
                                subjectResults.mapNotNull { it.score }.sum() >= 7 -> RiskLevel.MEDIUM
                                else -> RiskLevel.HIGH
                            },
                            hasVideo = subjectResults.any { !it.s3VideoUrl.isNullOrEmpty() || it.hlsStreamName != null },
                            results = groupedByType.mapValues { (_, entities) ->
                                entities.sortedByDescending { it.createdAt }.map { entity ->
                                    ExamResultData(
                                        id = entity.id,
                                        value = entity.resultValue,
                                        score = entity.score,
                                        unit = entity.unit,
                                        s3VideoUrl = entity.s3VideoUrl,   // S3 URL（優先）
                                        hlsUrl = entity.hlsStreamName,     // HLS（向後兼容）
                                        thumbnailUrl = null,
                                        duration = null,
                                        testDate = entity.testDate.replace("-", "/"),
                                        testTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                                            .format(java.util.Date(entity.createdAt)),
                                        createdAt = entity.createdAt,
                                        recordingStartTime = entity.recordingStartTime,
                                        recordingEndTime = entity.recordingEndTime
                                    )
                                }
                            }
                        )
                    }
                }
                
                TestResultListScreen(
                    state = TestResultListState(
                        records = testRecords.filter { 
                            searchQuery.isEmpty() || it.subjectName.contains(searchQuery)
                        },
                        searchQuery = searchQuery
                    ),
                    onSearchChange = { searchQuery = it },
                    onSearchClick = { /* 觸發搜尋 */ },
                    onRecordClick = { record ->
                        // 進入測試總覽頁面
                        navController.navigate("test_summary/${record.ulid}")
                    },
                    onBackClick = { navController.popBackStack() }
                )
            }
            
            // ============== 測試總覽頁面 ==============
            composable("test_summary/{subjectUlid}") { backStackEntry ->
                val subjectUlid = backStackEntry.arguments?.getString("subjectUlid") ?: ""
                val repository = remember { TestResultRepository.getInstance(context) }
                
                // 從資料庫獲取該受測者的所有記錄
                val results by repository.getRecentResults(100).collectAsState(initial = emptyList())
                
                // 獲取受測者基本資料
                val subjectFromDb by subjectDao.getAllSubjects().collectAsState(initial = emptyList())
                val subject = subjectFromDb.find { it.ulid == subjectUlid }
                
                // 篩選該受測者的記錄
                val subjectResults = remember(results, subjectUlid) {
                    results.filter { it.subjectUlid == subjectUlid }
                }
                
                // 獲取受測者基本資訊（從測試結果）
                val subjectInfo = subjectResults.firstOrNull()
                val isMale = (subject?.gender ?: subjectInfo?.gender) != "female"
                
                // 按測試日期分組，計算每次測試的統計數據
                val summaryRecords = remember(subjectResults, subject, isMale) {
                    subjectResults
                        .groupBy { it.testDate }
                        .map { (testDate, dateResults) ->
                            // 按測試類型分組
                            val byType = dateResults.groupBy { it.testType }
                            
                            // 取每項測試的最佳成績（時間最短或距離最長）
                            val bestChairStand = byType["sit_stand"]?.minByOrNull { it.resultValue }
                            val bestWalking = byType["walk_speed"]?.minByOrNull { it.resultValue }
                            val bestBalanceParallel = byType["balance_foot"]?.maxByOrNull { it.resultValue }
                            val bestBalanceSemiTandem = byType["balance_half_foot"]?.maxByOrNull { it.resultValue }
                            val bestBalanceFullTandem = byType["balance_heel_toe"]?.maxByOrNull { it.resultValue }
                            
                            // 【v13 修正】直接使用 Jetson 回傳的 duration
                            val balanceParallelDuration = bestBalanceParallel?.resultValue
                            val balanceSemiTandemDuration = bestBalanceSemiTandem?.resultValue
                            val balanceFullTandemDuration = bestBalanceFullTandem?.resultValue
                            
                            android.util.Log.d("SPPB", "平衡測試時長 - 並排: $balanceParallelDuration, 半前後: $balanceSemiTandemDuration, 前後: $balanceFullTandemDuration")
                            
                            // 計算 SPPB 各項分數
                            val chairStandScore = SPPBCalculator.calculateChairStandScore(bestChairStand?.resultValue)
                            val walkingScore = SPPBCalculator.calculateWalkingSpeedScore(bestWalking?.resultValue)
                            // 使用 Jetson duration 計算平衡分數
                            val balanceScore = SPPBCalculator.calculateBalanceTotalScore(
                                balanceParallelDuration,
                                balanceSemiTandemDuration,
                                balanceFullTandemDuration
                            )
                            
                            // SPPB 總分
                            val hasChairStand = bestChairStand != null
                            val hasWalking = bestWalking != null
                            val hasAnyBalance = bestBalanceParallel != null || 
                                               bestBalanceSemiTandem != null || 
                                               bestBalanceFullTandem != null
                            val isSPPBComplete = hasChairStand && hasWalking && hasAnyBalance
                            
                            val sppbScore = if (isSPPBComplete) {
                                chairStandScore + walkingScore + balanceScore
                            } else {
                                null
                            }
                            
                            // 計算步行速度 m/s
                            val walkingSpeedMps = bestWalking?.resultValue?.let { 
                                SPPBCalculator.calculateWalkingSpeedMps(it) 
                            }
                            
                            // 獲取握力和小腿圍
                            val gripStrength = subject?.gripStrength
                            val calfCircumference = subject?.calfCircumference
                            
                            // 計算風險等級
                            val riskLevel = if (sppbScore != null && gripStrength != null && walkingSpeedMps != null) {
                                val gripNormal = SPPBCalculator.isGripStrengthNormal(gripStrength, isMale)
                                val walkingNormal = SPPBCalculator.isWalkingSpeedNormal(walkingSpeedMps)
                                val sppbNormal = SPPBCalculator.isSPPBNormal(sppbScore)
                                
                                when {
                                    gripNormal && walkingNormal && sppbNormal -> RiskLevel.LOW
                                    !gripNormal && !walkingNormal && !sppbNormal -> RiskLevel.HIGH
                                    gripNormal && (!walkingNormal || !sppbNormal) -> RiskLevel.MEDIUM // 非典型
                                    !gripNormal -> RiskLevel.MEDIUM
                                    else -> RiskLevel.MEDIUM
                                }
                            } else if (sppbScore != null && gripStrength != null) {
                                // 簡化版：沒有精確步行速度時
                                val gripNormal = SPPBCalculator.isGripStrengthNormal(gripStrength, isMale)
                                val sppbNormal = SPPBCalculator.isSPPBNormal(sppbScore)
                                when {
                                    gripNormal && sppbNormal -> RiskLevel.LOW
                                    !gripNormal && !sppbNormal -> RiskLevel.HIGH
                                    else -> RiskLevel.MEDIUM
                                }
                            } else {
                                // 資料不齊全，根據現有分數給予預設
                                when {
                                    sppbScore != null && sppbScore >= 10 -> RiskLevel.LOW
                                    sppbScore != null && sppbScore >= 7 -> RiskLevel.MEDIUM
                                    sppbScore != null -> RiskLevel.HIGH
                                    else -> RiskLevel.MEDIUM
                                }
                            }
                            
                            // 找出缺少的項目
                            val missingItems = buildList {
                                if (!hasChairStand) add("椅子站立")
                                if (!hasWalking) add("步行速度")
                                if (!hasAnyBalance) add("平衡測試")
                            }
                            
                            TestSummaryRecord(
                                id = dateResults.first().id,
                                testDate = testDate.replace("-", "/"),
                                riskLevel = riskLevel,
                                sppbScore = sppbScore,
                                gripStrength = gripStrength,
                                calfCircumference = calfCircumference,
                                walkingSpeedMps = walkingSpeedMps,
                                isSPPBComplete = isSPPBComplete,
                                missingItems = missingItems
                            )
                        }
                        .sortedByDescending { it.testDate }
                }
                
                TestSummaryScreen(
                    state = TestSummaryState(
                        subjectUlid = subjectUlid,
                        subjectName = subject?.name ?: subjectInfo?.subjectName ?: "",
                        subjectAge = subject?.age ?: subjectInfo?.subjectAge ?: 0,
                        gender = if (!isMale) Gender.FEMALE else Gender.MALE,
                        records = summaryRecords
                    ),
                    onBackClick = { navController.popBackStack() },
                    onViewSubjectDetail = {
                        // 查看受測者詳情
                        navController.navigate("subject_detail/$subjectUlid")
                    },
                    onRecordClick = { record ->
                        // 進入測試結果詳情
                        navController.navigate("test_result_detail/$subjectUlid")
                    },
                    onUpdateGripStrength = { id, value ->
                        // 更新握力
                        scope.launch {
                            subject?.let {
                                val updated = it.copy(
                                    gripStrength = value,
                                    updatedAt = System.currentTimeMillis()
                                )
                                subjectDao.update(updated)
                                android.util.Log.d("TestSummary", "已更新握力: $value kg")
                            }
                        }
                    },
                    onUpdateCalfCircumference = { id, value ->
                        // 更新小腿圍
                        scope.launch {
                            subject?.let {
                                val updated = it.copy(
                                    calfCircumference = value,
                                    updatedAt = System.currentTimeMillis()
                                )
                                subjectDao.update(updated)
                                android.util.Log.d("TestSummary", "已更新小腿圍: $value cm")
                            }
                        }
                    }
                )
            }
            
            // 測試結果詳情頁面 - recordId 現在是 subjectUlid
            composable("test_result_detail/{recordId}") { backStackEntry ->
                val subjectUlid = backStackEntry.arguments?.getString("recordId") ?: ""
                val repository = remember { TestResultRepository.getInstance(context) }
                
                // 從資料庫獲取該受測者的所有記錄
                val results by repository.getRecentResults(100).collectAsState(initial = emptyList())
                
                val record = remember(results, subjectUlid) {
                    results.filter { it.subjectUlid == subjectUlid }
                        .takeIf { it.isNotEmpty() }
                        ?.let { subjectResults ->
                            val first = subjectResults.first()
                            val latestDate = subjectResults.maxByOrNull { it.createdAt }?.testDate ?: first.testDate
                            
                            // 按測試類型分組，每個類型保留所有測試記錄
                            val groupedByType = subjectResults.groupBy { entity ->
                                when (entity.testType) {
                                    "sit_stand" -> ExamItem.CHAIR_STAND
                                    "walk_speed" -> ExamItem.WALKING_SPEED
                                    "balance_foot" -> ExamItem.BALANCE
                                    "balance_half_foot" -> ExamItem.BALANCE_SEMI_TANDEM
                                    "balance_heel_toe" -> ExamItem.BALANCE_FULL_TANDEM
                                    "one_leg_stand" -> ExamItem.SINGLE_LEG_STAND
                                    "functional_reach" -> ExamItem.FUNCTIONAL_REACH
                                    "gait_standing", "gait" -> ExamItem.GAIT_ANALYSIS
                                    else -> null
                                }
                            }.filterKeys { it != null }.mapKeys { it.key!! }
                            
                            TestResultRecord(
                                ulid = subjectUlid,
                                subjectName = first.subjectName,
                                subjectAge = first.subjectAge,
                                gender = if (first.gender == "female") Gender.FEMALE else Gender.MALE,
                                testDate = latestDate.replace("-", "/"),
                                sppbScore = subjectResults.mapNotNull { it.score }.sum().coerceAtMost(12),
                                riskLevel = when {
                                    subjectResults.mapNotNull { it.score }.sum() >= 10 -> RiskLevel.LOW
                                    subjectResults.mapNotNull { it.score }.sum() >= 7 -> RiskLevel.MEDIUM
                                    else -> RiskLevel.HIGH
                                },
                                hasVideo = subjectResults.any { !it.s3VideoUrl.isNullOrEmpty() || it.hlsStreamName != null },
                                results = groupedByType.mapValues { (_, entities) ->
                                    entities.sortedByDescending { it.createdAt }.map { entity ->
                                        ExamResultData(
                                            id = entity.id,
                                            value = entity.resultValue,
                                            score = entity.score,
                                            unit = entity.unit,
                                            s3VideoUrl = entity.s3VideoUrl,   // S3 URL（優先）
                                            hlsUrl = entity.hlsStreamName,     // HLS（向後兼容）
                                            thumbnailUrl = null,
                                            duration = null,
                                            testDate = entity.testDate.replace("-", "/"),
                                            testTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                                                .format(java.util.Date(entity.createdAt)),
                                            createdAt = entity.createdAt,
                                            recordingStartTime = entity.recordingStartTime,
                                            recordingEndTime = entity.recordingEndTime
                                        )
                                    }
                                }
                            )
                        }
                }
                
                val scope = rememberCoroutineScope()
                var selectedItem by remember { mutableStateOf<ExamItem?>(null) }
                var isPlayingVideo by remember { mutableStateOf(false) }
                var currentHlsUrl by remember { mutableStateOf<String?>(null) }
                // 【v16 新增】S3 Video URL 狀態
                var currentS3VideoUrl by remember { mutableStateOf<String?>(null) }
                var currentStartTime by remember { mutableStateOf<String?>(null) }
                var currentEndTime by remember { mutableStateOf<String?>(null) }
                
                TestResultDetailScreen(
                    state = TestResultDetailState(
                        record = record,
                        selectedExamItem = selectedItem,
                        isPlayingVideo = isPlayingVideo
                    ),
                    onBackClick = { navController.popBackStack() },
                    onExamItemClick = { item ->
                        selectedItem = item
                    },
                    onPlayVideo = { examItem ->
                        // 【v16 修正】從 record.results 中獲取 S3 URL 和 HLS URL
                        val examResults = record?.results?.get(examItem)
                        val firstResult = examResults?.firstOrNull()
                        
                        // 優先使用 S3 URL
                        currentS3VideoUrl = firstResult?.s3VideoUrl
                        currentHlsUrl = firstResult?.hlsUrl
                        currentStartTime = firstResult?.recordingStartTime
                        currentEndTime = firstResult?.recordingEndTime
                        
                        android.util.Log.d("TestResultDetail", ">>> 播放影片: examItem=${examItem.id}")
                        android.util.Log.d("TestResultDetail", ">>> S3 URL: $currentS3VideoUrl")
                        android.util.Log.d("TestResultDetail", ">>> HLS URL: $currentHlsUrl")
                        
                        selectedItem = examItem
                        isPlayingVideo = true
                    },
                    onDeleteResult = { id ->
                        scope.launch {
                            repository.deleteResult(id)
                            android.util.Log.d("TestResultDetail", "已刪除測試結果 id=$id")
                        }
                    }
                )
                
                // 【v16 修正】視頻播放 Dialog - 同時傳遞 S3 URL 和 HLS URL
                if (isPlayingVideo && (currentS3VideoUrl != null || currentHlsUrl != null) && record != null) {
                    VideoPlaybackDialog(
                        examItem = selectedItem ?: ExamItem.CHAIR_STAND,
                        s3VideoUrl = currentS3VideoUrl,          // 【v16 新增】優先使用 S3
                        hlsUrl = currentHlsUrl ?: "",
                        startTime = currentStartTime,
                        endTime = currentEndTime,
                        onDismiss = { 
                            isPlayingVideo = false 
                            currentHlsUrl = null
                            currentS3VideoUrl = null
                            currentStartTime = null
                            currentEndTime = null
                        }
                    )
                }
            }
        }
    }
}
