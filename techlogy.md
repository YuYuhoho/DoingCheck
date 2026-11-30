# DoingCheck 使用技術與課程章節對應表

> 最後更新：2026-11-30  
> 對應教材：`章節重點學習技術整理.md`（TQC+ Android 各章節重點學習技術）  
> 達標條件：使用 **至少 5 項** 課內章節技術（本專案實際使用 **8 組**）＋ **至少 3 項** 課外技術（本專案實際使用 **6 項**）。

---

## 一、課內技術對應（出自 `章節重點學習技術整理.md`，共 8 組）

| 編號 | 對應章節 | 使用之核心技術 | 在 DoingCheck 中的實際應用位置 |
| :---: | :---: | :--- | :--- |
| **1** | **101** | `Button` (`OnClickListener`)、`AlertDialog` / `AlertDialog.Builder` (`Positive` / `Negative` / `Neutral`、`DialogInterface`)、`TextView`、`strings.xml` | 刪除習慣確認對話窗、主頁帳號頭像個人資訊與暱稱/頭像設定彈窗、編輯頁「新增自訂類別」輸入彈窗、詳情頁日期打卡／請假操作選單 |
| **2** | **102 / 106** | `AndroidManifest.xml` 註冊 Activity、`Intent` + `Bundle` 畫面切換與傳值、`EditText`、`RadioGroup` / `RadioButton`、`Activity` 生命週期與回傳結果 (`setResult`、`finish()`) | `MainActivity`、`HabitDetailActivity`、`HabitEditActivity` 之間切換並傳遞 `habit_id`；編輯頁選擇「每日／每週」週期與回傳更新結果 |
| **3** | **104** | `ImageView` (載入 `R.drawable.*` 與點擊事件)、`Toast` 短暫回饋、`Log` (`Log.d` / `Log.i`) | 主頁頂部帳號頭像與其他頁面連結捷徑 icon；完成打卡／取消打卡／請假時顯示 `Toast` 即時回饋；資料庫與排程除錯紀錄 |
| **4** | **108** | `RecyclerView`、`RecyclerView.Adapter` & `ViewHolder` | 主頁 7 天週曆條 (`WeekCalendarAdapter`)、主頁當日簡易打卡清單 (`TodayHabitAdapter`)、習慣清單 (`HabitListAdapter`)、詳情頁月曆熱區 (`CalendarGridAdapter`) |
| **5** | **109** | `Notification` & `NotificationChannel`、`NotificationHelper`、`PendingIntent`、`Implicit Intent` | `NotificationHelper` 建立習慣提醒通知通道並發送打卡通知，透過 `PendingIntent` 點擊直達 App；設定頁透過 `Implicit Intent` 開啟系統 App 通知設定頁 |
| **6** | **110** | `FloatingActionButton`、`Snackbar` | 主頁與習慣清單右下角新增習慣浮動按鈕 (`FAB`)；移除習慣或儲存變更時於畫面底部顯示 `Snackbar` 提示 |
| **7** | **201** | `LinearLayout`、`SharedPreferences` | `PrefsManager` 儲存設定頁的「整體提醒開關」、「字體大小倍率」、「本機個人暱稱／頭像編號」以及習慣清單的排序與顯示偏好 |
| **8** | **206** | `SQLiteDatabase` & SQL 指令 (CRUD)、`Cursor`、`Spinner`、`Resources` 讀取字串陣列 | `DoingCheckDbHelper` 與 `HabitRepository` 實作 `habits`、`categories`、`habit_categories`、`checkin_records` 四表 CRUD 與 `Cursor` 查詢；習慣清單以 `Spinner` 切換排序；透過 `Resources.getStringArray()` 讀取預設類別與排序字串陣列 |

---

## 二、課外進階技術（不在 `章節重點學習技術整理.md` 中，共 6 項）

| 編號 | 技術名稱 | 技術說明 | 在 DoingCheck 中的實際應用位置 |
| :---: | :--- | :--- | :--- |
| **1** | **`BottomNavigationView` + `Fragment`** | Material Design 底部導覽列搭配 `FragmentManager` / `FragmentTransaction` 動態切換頁面 | `MainActivity` 底部三頁菜單切換：**主頁 (`HomeFragment`)**、**習慣清單 (`HabitListFragment`)**、**設定 (`SettingsFragment`)** |
| **2** | **`AlarmManager` + `BroadcastReceiver`** | Android 系統級定時排程與背景廣播接收器（含 `RECEIVE_BOOT_COMPLETED` 重開機恢復排程） | `ReminderScheduler`、`ReminderReceiver` 與 `BootReceiver`，於指定時間自動檢查是否需發送習慣提醒，已打卡／請假／暫停時不打擾 |
| **3** | **Material 3 `ChipGroup` / `Chip`** | Material 3 互動式標籤群組，支援單選篩選與多選標籤 | 習慣清單頁依類別篩選習慣；編輯頁「每週指定星期幾」與「多重類別」複選標籤；詳情頁顯示該習慣的多重類別 |
| **4** | **`DatePickerDialog` / `TimePickerDialog`** | 原生日期與時間選擇器對話窗 | `HabitEditActivity` 讓使用者直覺選擇習慣開始日期 (`since`) 與每日提醒時間 (`HH:mm`) |
| **5** | **AndroidX `ActivityResultLauncher`** | 現代化 Activity Result API，取代舊版 `startActivityForResult` 與 `requestPermissions` | 接收編輯頁／詳情頁回傳狀態以即時刷新畫面，以及在 Android 13+ (API 33+) 動態請求 `POST_NOTIFICATIONS` 通知權限 |
| **6** | **`Configuration.fontScale` 動態字體縮放** | 覆寫 `BaseActivity.attachBaseContext()` 調整 `Configuration.fontScale` 並搭配 `Activity.recreate()` | `SettingsFragment` 調整字體大小（小／標準／大）後，全 App 所有畫面即時套用新的字體比例 |
