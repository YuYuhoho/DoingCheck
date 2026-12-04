# DoingCheck（T08 習慣打卡追蹤）系統設計文件

> 最後更新：2026-12-04  
> 題庫來源：`1150924_Android期末專題題庫(15題）.pdf` — **T08 習慣打卡追蹤**

---

## 1. 專案技術規格（DoingCheck）

| 項目 | 規格 |
| :--- | :--- |
| **Application ID / Namespace** | `com.example.doingcheck` |
| **開發語言** | Java 11（`sourceCompatibility` / `targetCompatibility` = `VERSION_11`） |
| **SDK 版本** | `minSdk = 24`（Android 7.0）、`compileSdk = 36`（minorApiLevel 1）、`targetSdk = 36` |
| **建置工具** | Gradle `9.3.1`、AGP `9.1.1`（Kotlin DSL + `libs.versions.toml`） |
| **主要依賴** | `androidx.appcompat:appcompat:1.8.0`、`com.google.android.material:material:1.14.0` |
| **測試依賴** | `junit:4.13.2`、`androidx.test.ext:junit:1.3.0`、`androidx.test.espresso:espresso-core:3.7.0` |
| **資料儲存** | 原生 `SQLiteOpenHelper`（`DB_VERSION = 2`，嚴格 **3NF** 6 張正規化資料表） |
| **畫面架構** | 混合架構：`MainActivity`（`BottomNavigationView` + 3 個 Fragment）＋ 3 個獨立 Activity（`HabitDetailActivity`、`HabitEditActivity`、`CategoryManageActivity`）+ Material 3 設計 |

---

## 2. 開發階段規劃

### Phase 1：本機完整版（核心 C1–C4 ＋ 加分項 B1–B3）
- **C1 多畫面流程**：`MainActivity`（習慣清單）、`HabitDetailActivity`（單一習慣詳情與月曆）、`HabitEditActivity`（新增／編輯習慣），三畫面完整往返與資料回寫。
- **C2 資料保存**：使用原生 `SQLiteOpenHelper` 永久保存習慣、排程規則、多時段提醒、類別、打卡／請假紀錄。
- **C3 主互動引擎**：
  - **多週期排程（預設每日）**：
    - `DAILY`（每日，預設）
    - `WEEKLY`（每週指定星期幾，如週一、三、五）
    - `MONTHLY`（每月指定日期：支援 `FIXED` 每月幾號 1–31［遇小月自動對齊月底］與 `NTH_WEEKDAY` 每月第 1–4 個或最後一個星期幾［如每月第 1 個週六］）
  - **時間模式（預設不定時）**：
    - 預設為「不定時」（`target_hour` / `target_minute` 為 `NULL`）：當天任何時間打卡皆標記為 `DONE`（準時完成，綠色）。
    - 可選「明確目標時間」（截止時間制＋**30 分鐘寬限緩衝**）：例如目標 `08:00`，當天 `08:30` 前打卡為 `DONE`（準時完成，綠色）；超過 `08:30` 才打卡為 `DONE_LATE`（不準時完成，琥珀橘色）。
  - 打卡狀態分為：**未完成（`UNCHECKED`）**、**準時完成（`DONE`）**、**不準時完成（`DONE_LATE`）**、**請假（`LEAVE`）**。
  - **連續天數（Streak）計算規則**：
    - 僅「應打卡日（排程日）」計入連續判定；非排程日不中斷也不重複累計。
    - `DONE`（準時）與 `DONE_LATE`（不準時）**皆計入**連續天數與月度完成率。
    - 排程日標記「請假（`LEAVE`）」或習慣處於「暫停中（`is_paused`）」時，**不中斷**連續天數（但不增加已完成天數）。
    - 跨月、跨年、閏年日期計算以 `DateUtils`（標準 `Calendar` + ISO `YYYY-MM-DD`）處理，確保不出錯。
    - **嚴守同一天不得重複打卡**（資料庫以 `UNIQUE (habit_id, record_date)` 約束保護）；取消打卡後連續天數同步重算；正式版僅限當日打卡（鎖定過去日期補登與未來日期提前打卡）。
- **C4 狀態與例外處理（兩者皆實作）**：
  - **(a) 空狀態引導**：尚未建立任何習慣時顯示引導畫面與快速新增按鈕，而非空白頁。
  - **(b) 轉向保留狀態**：畫面轉向後清單狀態與新增／編輯中尚未儲存的表單內容不遺失。
- **B1 提醒功能（支援單日多時段）**：
  - 每個習慣可於 `habit_reminders` 子表設定多個提醒時間點（開關 + 多時段 `Chip` 列表），使用 `AlarmManager` 以各提醒列的獨立 `id` 作為 `requestCode` 排程本地通知，彼此不覆蓋。
  - Android 13+（API 33+）主動引導請求 `POST_NOTIFICATIONS` 權限；點擊通知開啟 App。
  - 僅於排程日觸發；若習慣今日已打卡（`DONE` / `DONE_LATE`）、已請假（`LEAVE`）或處於「暫停中」，則自動略過當日剩餘提醒。
- **B2 完成率呈現**：
  - 單一習慣詳情頁以月曆熱區／方格呈現歷史紀錄（4 色清楚區分：準時完成［綠］、不準時完成［琥珀橘］、請假［藍］、未完成［灰］），並計算當月完成率（`DONE` + `DONE_LATE` 皆計入分子，`LEAVE` 排除於分母）。
- **B3 清單整理功能**：
  - 提供預設常用類別（健康、學習、運動、生活）＋ 允許使用者自訂新增類別，每個習慣可**複選多個類別**。
  - 習慣清單頁支援依類別篩選、排序（預設／連續天數／名稱），並可切換顯示或折疊「暫停中」習慣。

### Phase 2：雲端與擴充功能（預留設計）
- Google 帳號登入與雲端同步（`Google cloud`）
- 拍照或相簿選圖功能
- ※ Phase 1 資料表預留 `updated_at` 等時間戳欄位與 Repository 抽象層，降低日後接軌成本。

---

## 3. SQLite 資料庫 Schema（`DB_VERSION = 2`，嚴格 3NF 6 張表）

> 正規化說明：所有欄位皆為原子值（1NF）、無部分相依（2NF）且無遞移相依（3NF）。原 `period_days` 多值字串已拆出為 `habit_schedule_rules`（1:N）；原單一提醒時間已拆出為 `habit_reminders`（1:N）；不定時／明確目標時間以 `target_hour`/`target_minute` 允許 `NULL` 表示，不設冗餘旗標欄位。

### 1. `habits`（習慣主表）
| 欄位 | 型別與約束 | 說明 |
| :--- | :--- | :--- |
| `id` | `INTEGER PRIMARY KEY AUTOINCREMENT` | 習慣唯一識別碼 |
| `name` | `TEXT NOT NULL` | 習慣名稱 |
| `since_date` | `TEXT NOT NULL` | 開始日期（`YYYY-MM-DD`） |
| `period_type` | `TEXT NOT NULL DEFAULT 'DAILY' CHECK (...)` | `DAILY`（預設）、`WEEKLY` 或 `MONTHLY` |
| `schedule_mode` | `TEXT NOT NULL DEFAULT 'FIXED' CHECK (...)` | `FIXED`（預設）或 `NTH_WEEKDAY`（每月第 N 個星期幾） |
| `target_hour` | `INTEGER`（允許 `NULL`） | 目標小時（0–23）；`NULL` 代表不定時（預設） |
| `target_minute` | `INTEGER`（允許 `NULL`） | 目標分鐘（0–59）；與 `target_hour` 成對為 `NULL` 或非 `NULL` |
| `reason` | `TEXT NOT NULL DEFAULT ''` | 建立原因／動機 |
| `is_paused` | `INTEGER NOT NULL DEFAULT 0 CHECK (0, 1)` | 是否暫停中（`0` 否 / `1` 是） |
| `sort_order` | `INTEGER NOT NULL DEFAULT 0` | 自訂排序順序 |
| `reminder_enabled` | `INTEGER NOT NULL DEFAULT 0 CHECK (0, 1)` | 該習慣提醒總開關 |
| `created_at` | `INTEGER NOT NULL` | 建立時間戳（ms） |
| `updated_at` | `INTEGER NOT NULL` | 更新時間戳（ms） |

### 2. `habit_schedule_rules`（排程規則子表，1 對多，消除 1NF 多值欄位）
| 欄位 | 型別與約束 | 說明 |
| :--- | :--- | :--- |
| `id` | `INTEGER PRIMARY KEY AUTOINCREMENT` | 規則唯一識別碼 |
| `habit_id` | `INTEGER NOT NULL` | 參照 `habits(id)`（`ON DELETE CASCADE`） |
| `day_value` | `INTEGER NOT NULL CHECK (1..31)` | `WEEKLY` 存 1–7（週一–週日）；`MONTHLY FIXED` 存 1–31 號；`NTH_WEEKDAY` 存 1–7 |
| `week_ordinal` | `INTEGER NOT NULL DEFAULT 0 CHECK (-1..4)` | `NTH_WEEKDAY` 存第 1–4 個或 `-1`（最後一個）；其餘為 `0` |
| 唯一約束與索引 | `UNIQUE (habit_id, week_ordinal, day_value)`、`idx_schedule_rules_habit` | 避免重複規則並加速查詢 |

### 3. `habit_reminders`（單日多時段提醒表，1 對多）
| 欄位 | 型別與約束 | 說明 |
| :--- | :--- | :--- |
| `id` | `INTEGER PRIMARY KEY AUTOINCREMENT` | 提醒唯一識別碼（作為 `AlarmManager` 獨立 `requestCode`） |
| `habit_id` | `INTEGER NOT NULL` | 參照 `habits(id)`（`ON DELETE CASCADE`） |
| `hour` | `INTEGER NOT NULL CHECK (0..23)` | 提醒小時 |
| `minute` | `INTEGER NOT NULL CHECK (0..59)` | 提醒分鐘 |
| `is_enabled` | `INTEGER NOT NULL DEFAULT 1 CHECK (0, 1)` | 單一時段開關 |
| 唯一約束與索引 | `UNIQUE (habit_id, hour, minute)`、`idx_reminders_habit` | 避免同習慣重複時段並加速查詢 |

### 4. `categories`（類別表）
| 欄位 | 型別與約束 | 說明 |
| :--- | :--- | :--- |
| `id` | `INTEGER PRIMARY KEY AUTOINCREMENT` | 類別唯一識別碼 |
| `name` | `TEXT NOT NULL UNIQUE` | 類別名稱 |
| `is_default` | `INTEGER NOT NULL DEFAULT 0 CHECK (0, 1)` | 是否為系統預設類別 |

### 5. `habit_categories`（習慣與類別多對多關聯表）
| 欄位 | 型別與約束 | 說明 |
| :--- | :--- | :--- |
| `habit_id` | `INTEGER NOT NULL` | 參照 `habits(id)`（`ON DELETE CASCADE`） |
| `category_id` | `INTEGER NOT NULL` | 參照 `categories(id)`（`ON DELETE CASCADE`） |
| 主鍵 | `PRIMARY KEY (habit_id, category_id)` | 避免重複關聯 |

### 6. `checkin_records`（打卡／請假紀錄表）
| 欄位 | 型別與約束 | 說明 |
| :--- | :--- | :--- |
| `id` | `INTEGER PRIMARY KEY AUTOINCREMENT` | 紀錄唯一識別碼 |
| `habit_id` | `INTEGER NOT NULL` | 參照 `habits(id)`（`ON DELETE CASCADE`） |
| `record_date` | `TEXT NOT NULL` | 打卡日期（`YYYY-MM-DD`） |
| `status` | `TEXT NOT NULL CHECK ('DONE','DONE_LATE','LEAVE')` | `DONE`（準時完成）、`DONE_LATE`（不準時完成）或 `LEAVE`（請假） |
| `checked_at` | `INTEGER NOT NULL` | 實際操作時間戳（ms） |
| `updated_at` | `INTEGER NOT NULL` | 更新時間戳（ms） |
| 約束與索引 | `UNIQUE (habit_id, record_date)`、`idx_checkin_date_status` | **嚴格保證同一習慣同日不可重複打卡** |

---

## 4. 畫面流程規劃

1. **`MainActivity`（承載底部菜單 `BottomNavigationView` 三分頁）**
   - **`HomeFragment`（主頁）**：
     - 頂部列：帳號頭像 `ImageView` 與暱稱（點擊彈出個人資訊與暱稱／頭像設定對話窗，預留 Phase 2 Google 登入入口）；頁面導覽統一由底部 `BottomNavigationView` 三分頁負責。
     - 中間週曆簡易打卡表：7 天可切換週曆條（顯示每日完成圓點）＋ 下方當日習慣卡片（直接打卡並依目標時間自動判定準時／不準時、請假＋`Toast` 回饋、設定 icon 進入編輯頁、移除 icon 確認刪除＋`Snackbar`）。
     - 右下角 FAB 前往 `HabitEditActivity` 新增習慣；無習慣時顯示空狀態引導畫面（C4-a）。
   - **`HabitListFragment`（習慣清單）**：
     - 類別 `ChipGroup` 篩選、`Spinner` 排序、「顯示暫停中」開關。
     - `RecyclerView` 顯示所有習慣、週期／時間摘要與連續天數，點擊進入 `HabitDetailActivity`。
   - **`SettingsFragment`（設定頁）**：
     - 整體提醒總開關、全 App 字體大小調整（小／標準／大，透過 `BaseActivity.attachBaseContext` 即時生效）、系統通知設定捷徑（`Implicit Intent`）、「分類標籤管理」獨立頁面入口與「關於 DoingCheck」功能說明。
2. **`HabitDetailActivity`（單一習慣詳情與月曆）**
   - 顯示習慣基本資訊（`name`、`since`、`period` 與目標時間、`reason`、多重類別標籤、目前連續天數）。
   - 月曆熱區／方格檢視（B2）：可切換月份，以 4 色標示準時完成（綠）、不準時完成（琥珀橘）、請假（藍）、未完成（灰）與非排程日，支援點擊日期補登／請假／取消，並即時計算當月完成率。
   - 提供編輯（前往 `HabitEditActivity`）與刪除習慣功能。
3. **`HabitEditActivity`（單一習慣新增／編輯）**
   - 採用 `LinearLayout`（`fitsSystemWindows="true"`）搭配底部固定滿寬儲存按鈕列，並以 `WindowInsetsCompat` 動態套用底部安全距，確保在各式手機（含虛擬導覽列機型）上皆不被原生導覽列遮擋。
   - 欄位輸入：`name`、`since`（`DatePickerDialog`）、週期 `ChipGroup`（每日［預設］／每週指定星期幾［獨立淺靛藍圓角卡片＋`✓` 勾選符號］／每月幾號或每月第 N 個星期幾）、目標時間模式（不定時［預設］／明確時間＋30 分鐘寬限）、`reason`、多重類別複選（`✓` 勾選符號＋支援新增自訂類別）、提醒總開關＋多時段提醒 `ChipGroup`（`TimePickerDialog` 新增／點 × 移除）、暫停開關。
   - 全 App 採用高對比淺色主題（`Theme.Material3.Light.NoActionBar`），並支援轉向保留輸入狀態（C4-b）。
4. **`CategoryManageActivity`（獨立分類標籤管理頁）**
   - 與習慣新增／編輯頁完全解耦，由設定頁透過 `Intent` 啟動，統一透過 `HabitRepository` 操作 SQLite。
   - 頂部輸入列（`TextInputEditText` +「新增」按鈕，空白／重複即時提示）＋ 下方 `RecyclerView` 列出所有分類（名稱、`預設` 徽章、已套用習慣數與刪除按鈕）。
   - 系統預設分類受保護不可刪，點擊刪除時彈出 `AlertDialog` 提示；自訂分類刪除前以 `AlertDialog` 顯示套用習慣數二次確認，刪除後以 `Snackbar` 回饋（`ON DELETE CASCADE` 自動清除標籤關聯且不影響習慣本身）。

---

## 5. 技術對照文件
- 課內（8 組章節技術）與課外（6 項進階技術）詳細對照請見 [techlogy.md](./techlogy.md)。
