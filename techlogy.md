# DoingCheck 使用技術與課程章節對應表

> 最後更新：2026-12-04  
> 對應教材：`章節重點學習技術整理.md`（TQC+ Android 各章節重點學習技術）  
> 達標條件：使用 **至少 5 項** 課內章節技術（本專案實際使用 **8 組**）＋ **至少 3 項** 課外技術（本專案實際使用 **6 項**）。

---

## 一、課內技術對應（出自 `章節重點學習技術整理.md`，共 8 組）

| 編號 | 對應章節 | 使用之核心技術 | 在 DoingCheck 中的實際應用位置 |
| :---: | :---: | :--- | :--- |
| **1** | **101** | `Button` (`OnClickListener`)、`AlertDialog` / `AlertDialog.Builder` (`Positive` / `Negative` / `Neutral`、`MultiChoiceItems`、`DialogInterface`)、`TextView`、`strings.xml` | 刪除習慣確認對話窗、主頁帳號頭像個人資訊與暱稱／頭像設定彈窗、編輯頁「新增自訂類別」輸入彈窗與「每月日期 1–31 號」多選對話窗、詳情頁日期打卡／請假操作選單、**分類管理頁「預設標籤不可刪除」警告與「刪除自訂標籤」確認對話窗** |
| **2** | **102 / 106** | `AndroidManifest.xml` 註冊 Activity、`Intent` + `Bundle` 畫面切換與傳值、`EditText`、`RadioGroup` / `RadioButton`、`Activity` 生命週期與回傳結果 (`setResult`、`finish()`) | `MainActivity`、`HabitDetailActivity`、`HabitEditActivity`、**`CategoryManageActivity`** 之間切換與傳值；編輯頁以 `RadioGroup` 切換每月模式（幾號／第 N 個星期幾）與時間模式（不定時／明確目標時間）並回傳更新結果 |
| **3** | **104** | `ImageView` (載入 `R.drawable.*` 與點擊事件)、`Toast` 短暫回饋、`Log` (`Log.d` / `Log.i`) | 主頁頂部帳號頭像、卡片編輯／刪除圖示、週曆與月曆切換箭頭；完成打卡（準時／不準時）／取消打卡／請假時顯示 `Toast` 即時回饋；資料庫與排程除錯紀錄 |
| **4** | **108** | `RecyclerView`、`RecyclerView.Adapter` & `ViewHolder` | 主頁 7 天週曆條 (`WeekCalendarAdapter`)、主頁當日簡易打卡清單 (`TodayHabitAdapter`)、習慣清單 (`HabitListAdapter`)、詳情頁 4 色月曆熱區 (`CalendarGridAdapter`)、**分類標籤管理清單 (`CategoryManageAdapter`)** |
| **5** | **109** | `Notification` & `NotificationChannel`、`NotificationHelper`、`PendingIntent`、`Implicit Intent` | `NotificationHelper` 建立習慣提醒通知通道並發送打卡通知，透過 `PendingIntent` 點擊直達 App；設定頁透過 `Implicit Intent` 開啟系統 App 通知設定頁 |
| **6** | **110** | `CoordinatorLayout`、`FloatingActionButton`、`Snackbar` | 主頁與習慣清單右下角新增習慣浮動按鈕 (`FAB`)；移除習慣與**分類管理頁新增／刪除標籤**時於畫面底部顯示 `Snackbar` 提示 |
| **7** | **201** | `LinearLayout`、`SharedPreferences` | `PrefsManager` 儲存設定頁的「整體提醒開關」、「字體大小倍率」、「本機個人暱稱／頭像編號」以及習慣清單的排序與顯示偏好 |
| **8** | **206** | `SQLiteDatabase` & SQL 指令 (CRUD)、`Cursor`、`Spinner`、`Resources` 讀取字串陣列 | `DoingCheckDbHelper` 與 `HabitRepository` 實作嚴格 3NF 的 6 張表（`habits`、`habit_schedule_rules`、`habit_reminders`、`categories`、`habit_categories`、`checkin_records`）交易式 CRUD 與 `Cursor` 查詢；習慣清單以 `Spinner` 切換排序、編輯頁以 `Spinner` 選擇「每月第 N 個星期幾」；透過 `Resources.getStringArray()` 讀取預設類別、排序與星期字串陣列 |

---

## 二、課外進階技術（不在 `章節重點學習技術整理.md` 中，共 6 項）

| 編號 | 技術名稱 | 技術說明 | 在 DoingCheck 中的實際應用位置 |
| :---: | :--- | :--- | :--- |
| **1** | **`BottomNavigationView` + `Fragment`** | Material Design 底部導覽列搭配 `FragmentManager` / `FragmentTransaction` 動態切換頁面 | `MainActivity` 底部唯一三頁菜單切換：**主頁 (`HomeFragment`)**、**習慣清單 (`HabitListFragment`)**、**設定 (`SettingsFragment`)** |
| **2** | **`AlarmManager` + `BroadcastReceiver`** | Android 系統級定時排程與背景廣播接收器（含 `RECEIVE_BOOT_COMPLETED` 重開機恢復排程） | `ReminderScheduler`、`ReminderReceiver` 與 `BootReceiver`，依 `habit_reminders` 子表各列獨立 `id` 排程單日多時段提醒，已打卡（準時／不準時）／請假／暫停時自動略過 |
| **3** | **Material 3 `ChipGroup` / `Chip`（Filter 樣式＋`✓` 勾選符號）** | Material 3 互動式標籤群組，搭配 `Widget.Material3.Chip.Filter` 顯示勾選符號與高對比底色 | 習慣清單頁依類別篩選習慣；編輯頁「打卡週期（每日／每週／每月）」、「每週指定星期幾（獨立淺靛藍圓角區塊）」與「多重類別」複選標籤，以及可點擊移除的多時段提醒 `Chip` |
| **4** | **`DatePickerDialog` / `TimePickerDialog`** | 原生日期與時間選擇器對話窗 | `HabitEditActivity` 讓使用者直覺選擇習慣開始日期 (`since`)、明確目標時間 (`HH:mm`，含 30 分鐘寬限) 與多個每日提醒時段 |
| **5** | **AndroidX `ActivityResultLauncher` & `WindowInsetsCompat`** | 現代化 Activity Result API 搭配系統列 Insets 監聽 | 接收編輯頁／詳情頁回傳狀態與 Android 13+ `POST_NOTIFICATIONS` 權限請求；`HabitEditActivity` 透過 `ViewCompat.setOnApplyWindowInsetsListener` 讓底部固定儲存列自動避開原生導覽列 |
| **6** | **`Configuration.fontScale` 動態字體縮放** | 覆寫 `BaseActivity.attachBaseContext()` 調整 `Configuration.fontScale` 並搭配 `Activity.recreate()` | `SettingsFragment` 調整字體大小（小／標準／大）後，全 App 所有畫面即時套用新的字體比例 |
