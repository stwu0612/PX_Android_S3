# Android App 修正說明 (v7)

## 版本歷史

### v7 - 時間校正功能

**新功能 1：測試執行頁面 - 時間校正滑桿**
- 範圍: 0.1 ~ 2.0，預設 1.0
- 每個測試獨立設定
- 按「開始」時傳送 `time_correction` 給 Jetson

**新功能 2：測試結果回放頁面 - 即時校正預覽**
- 滑桿調整校正比例
- 即時顯示校正後的 SPPB 分數
- 各項分數明細（原始值 → 校正後值）

**計算方式**：
```
校正後時間 = 原始時間 × time_correction
```

### v6 - 修正 MQTT 連線衝突

使用全局 mqttClient，避免多實例衝突。

### v5 - 修正測試結果不存入資料庫

恢復 handleResult() 呼叫。

### v4 - MQTT Client ID 唯一性

使用時間戳生成 client ID。

## 安裝

1. 解壓縮 `android_app_s3_v7.zip`
2. 複製 `android_app_fixed` 到 Android Studio 專案
3. Sync Gradle
4. Build APK
5. 安裝到手機

## Jetson 端需要配合修改

Jetson v19 包含：
- 讀取 `time_correction` 參數
- 錄影 FPS 修正（15→8）
- 額外錄影 3 秒確保影片完整

## 使用方式

### 測試執行時
1. 進入測試頁面
2. 調整「時間校正比例」滑桿（可選）
3. 點「開始測試」
4. Jetson 會套用校正值到結果

### 測試結果回放時
1. 進入「測試結果回放」頁面
2. 選擇受測者
3. 調整「時間校正預覽」滑桿
4. 即時查看校正後的 SPPB 分數變化
5. 找出最適合的校正值
