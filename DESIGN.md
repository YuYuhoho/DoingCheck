# DoingCheck（T08 習慣打卡追蹤）系統設計文件

> 最後更新：2026-11-30  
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
| **資料儲存** | 原生 `SQLiteOpenHelper`（手寫建表與 `SQLiteDatabase` 查詢） |
| **畫面架構** | 混合架構：`MainActivity`（`BottomNavigationView` + 3 個 Fragment）＋ 2 個獨立 Activity（`HabitDetailActivity`、`HabitEditActivity`）+ Material 3 設計 |

---

## 2. 開發階段規劃

### Phase 1：本機完整版（核心 C1–C4 ＋ 加分項 B1–B3）
- **C1 多畫面流程**：`MainActivity`（習慣清單）、`HabitDetailActivity`（單一習慣詳情與月曆）、`HabitEditActivity`（新增／編輯習慣），三畫面完整往返與資料回寫。
- **C2 資料保存**：使用原生 `SQLiteOpenHelper` 永久保存習慣、類別、打卡／請假紀錄。
- **C3 主互動引擎**：
  - 支援「每日」與「每週指定星期幾（如週一、三、五）」週期（`period`）。
  - 打卡狀態分為：**未完成**、**已完成（`DONE`）**、**請假（`LEAVE`）**。
  - **連續天數（Streak）計算規則**：
    - 僅「應打卡日（排程日）」計入連續判定；非排程日不中斷也不重複累計。
    - 排程日標記「請假（`LEAVE`）」或習慣處於「暫停中（`is_paused`）」時，**不中斷**連續天數（但不增加已完成天數）。
    - 跨月、跨年日期計算以 `java.time.LocalDate`（API 24 搭配 coreLibraryDesugaring 或標準 Calendar/YYYY-MM-DD 工具）處理，確保不出錯。
    - 同一天不得重複打卡（資料庫以 `(habit_id, record_date)` UNIQUE 約束保護）；取消打卡後連續天數同步重算。
- **C4 狀態與例外處理（兩者皆實作）**：
  - **(a) 空狀態引導**：尚未建立任何習慣時顯示引導畫面與快速新增按鈕，而非空白頁。
  - **(b) 轉向保留狀態**：畫面轉向後清單狀態與新增／編輯中尚未儲存的表單內容不遺失。
- **B1 提醒功能**：
  - 每個習慣可設定獨立提醒時間（開關 + 時間選擇），使用 `AlarmManager` 排程本地通知。
  - Android 13+（API 33+）主動引導請求 `POST_NOTIFICATIONS` 權限；點擊通知開啟 App。
  - 若習慣今日已打卡、已請假或處於「暫停中」，則不發送重複打擾通知。
- **B2 完成率呈現**：
  - 單一習慣詳情頁以月曆熱區／方格呈現歷史紀錄（區分已完成、請假、未完成／缺席），並計算指定期間內的完成率。
- **B3 清單整理功能**：
  - 提供預設常用類別（健康、學習、運動、生活等）＋ 允許使用者自訂新增類別，每個習慣可**複選多個類別**。
  - 首頁支援依類別篩選、排序（自訂／依狀態），並可切換顯示或折疊「暫停中」習慣。

### Phase 2：雲端與擴充功能（預留設計）
- Google 帳號登入與雲端同步（`Google cloud`）
- 拍照或相簿選圖功能
- ※ Phase 1 資料表預留 `updated_at` 等時間戳欄位與 Repository 抽象層，降低日後接軌成本。

---

## 3. SQLite 資料庫 Schema 草案

### `habits`（習慣主表）
| 欄位 | 型別 | 說明 |
| :--- | :--- | :--- |
| `id` | `INTEGER PRIMARY KEY AUTOINCREMENT` | 習慣唯一識別碼 |
| `name` | `TEXT NOT NULL` | 習慣名稱 |
| `since_date` | `TEXT NOT NULL` | 開始日期（`YYYY-MM-DD`） |
| `period_type` | `TEXT NOT NULL` | `DAILY` 或 `WEEKLY` |
| `period_days` | `TEXT` | 若為 `WEEKLY`，存星期幾（如 `"1,3,5"` 代表週一三五） |
| `reason` | `TEXT` | 建立原因／動機 |
| `is_paused` | `INTEGER NOT NULL DEFAULT 0` | 是否暫停中（`0` 否 / `1` 是） |
| `sort_order` | `INTEGER NOT NULL DEFAULT 0` | 自訂排序順序 |
| `reminder_enabled` | `INTEGER NOT NULL DEFAULT 0` | 是否啟用提醒 |
| `reminder_hour` | `INTEGER DEFAULT 9` | 提醒小時（0–23） |
| `reminder_minute` | `INTEGER DEFAULT 0` | 提醒分鐘（0–59） |
| `created_at` | `INTEGER NOT NULL` | 建立時間戳（ms） |
| `updated_at` | `INTEGER NOT NULL` | 更新時間戳（ms） |

### `categories`（類別表）
| 欄位 | 型別 | 說明 |
| :--- | :--- | :--- |
| `id` | `INTEGER PRIMARY KEY AUTOINCREMENT` | 類別唯一識別碼 |
| `name` | `TEXT NOT NULL UNIQUE` | 類別名稱 |
| `is_default` | `INTEGER NOT NULL DEFAULT 0` | 是否為系統預設類別 |

### `habit_categories`（習慣與類別多對多關聯表）
| 欄位 | 型別 | 說明 |
| :--- | :--- | :--- |
| `habit_id` | `INTEGER NOT NULL` | 參照 `habits(id)`（`ON DELETE CASCADE`） |
| `category_id` | `INTEGER NOT NULL` | 參照 `categories(id)`（`ON DELETE CASCADE`） |
| 主鍵 | `PRIMARY KEY (habit_id, category_id)` | 避免重複關聯 |

### `checkin_records`（打卡／請假紀錄表）
| 欄位 | 型別 | 說明 |
| :--- | :--- | :--- |
| `id` | `INTEGER PRIMARY KEY AUTOINCREMENT` | 紀錄唯一識別碼 |
| `habit_id` | `INTEGER NOT NULL` | 參照 `habits(id)`（`ON DELETE CASCADE`） |
| `record_date` | `TEXT NOT NULL` | 打卡日期（`YYYY-MM-DD`） |
| `status` | `TEXT NOT NULL` | `DONE`（已完成）或 `LEAVE`（請假） |
| `updated_at` | `INTEGER NOT NULL` | 更新時間戳（ms） |
| 約束 | `UNIQUE (habit_id, record_date)` | 同一習慣同日不可重複打卡 |

---

## 4. 畫面流程規劃

1. **`MainActivity`（承載底部菜單 `BottomNavigationView` 三分頁）**
   - **`HomeFragment`（主頁）**：
     - 頂部列：帳號頭像 `ImageView`（點擊彈出個人資訊與暱稱／頭像設定對話窗，預留 Phase 2 Google 登入入口）＋ 其他頁面連結 icon（習慣清單、新增習慣、設定）。
     - 中間週曆簡易打卡表：7 天可切換週曆條（顯示每日完成圓點）＋ 下方當日習慣卡片（直接打卡／請假＋`Toast` 回饋、設定 icon 進入編輯頁、移除 icon 確認刪除＋`Snackbar`）。
     - 右下角 FAB 前往 `HabitEditActivity` 新增習慣；無習慣時顯示空狀態引導畫面（C4-a）。
   - **`HabitListFragment`（習慣清單）**：
     - 類別 `ChipGroup` 篩選、`Spinner` 排序、「顯示暫停中」開關。
     - `RecyclerView` 顯示所有習慣與連續天數，點擊進入 `HabitDetailActivity`。
   - **`SettingsFragment`（設定頁）**：
     - 整體提醒總開關、全 App 字體大小調整（小／標準／大，透過 `BaseActivity.attachBaseContext` 即時生效）、系統通知設定捷徑（`Implicit Intent`）。
2. **`HabitDetailActivity`（單一習慣詳情與月曆）**
   - 顯示習慣基本資訊（`name`、`since`、`period`、`reason`、多重類別標籤、目前連續天數）。
   - 月曆熱區／方格檢視（B2）：可切換月份，清楚標示已完成、請假、未完成與非排程日，支援點擊日期補登／請假／取消，並即時計算當月完成率。
   - 提供編輯（前往 `HabitEditActivity`）與刪除習慣功能。
3. **`HabitEditActivity`（單一習慣新增／編輯）**
   - 欄位輸入：`name`、`since`（`DatePickerDialog`）、`period`（每日／每週指定星期幾 `ChipGroup`）、`reason`、多重類別複選（支援新增自訂類別）、提醒開關＋時間（`TimePickerDialog`）、暫停開關。
   - 支援轉向保留輸入狀態（C4-b）。

---

## 5. 技術對照文件
- 課內（8 組章節技術）與課外（6 項進階技術）詳細對照請見 [techlogy.md](./techlogy.md)。
