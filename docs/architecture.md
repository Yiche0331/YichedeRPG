# 單一 JAR 的內部模組

入口是 `src/main/java/com/yichede/yichederrpg/YiCheDeRPG.java`。以下路徑以此 Java 套件為根。
同一個 NeoForge mod ID `yichederrpg`、同一份世界資料與一個成品。模組指程式責任，
不是可以在存檔中任意移除的獨立模組檔。

## 生命週期

1. 建構時由 `core/ContentBootstrap` 掛上註冊表、能力和屬性。註冊時機不能移到 common setup，
   也不能以玩法開關移除既有 ID。用戶端專用登錄限實體用戶端執行。
2. `network/ModNetworking` 依原順序呼叫九組封包，協定 8（新增空島傳送門狀態）。戰艦仍由
   `warship/network/WarshipNetworking` 負責，協定 2。變更編解碼、方向或版本時，同步檢查兩端與
   `NetworkRegistrationTest`。請勿把用戶端類別提早載入專用伺服器。
3. Common setup 的排程工作呼叫 `core/ModuleManager`。先檢查重複、缺少與循環相依，
   再依相依順序載入、公開 API、記錄每個模組耗時。失敗會反向卸載已管理的監聽器與 API，
   不會回滾世界或 NeoForge 登錄表，也不是即時熱插拔。

目前有 14 個生命週期模組：`attributes`、`resources`、`skills`、`equipment`、`firearms`、
`refine`、`life_skills`、`monsters`、`parties`、`quests`、`dimensions`、`dungeons`、
`workshop`、`warships`。

### 第二階段的服務邊界

| 模組 | 直接依賴 | 呼叫入口與責任 |
| --- | --- | --- |
| `dungeons` | dimensions、parties、monsters、quests | `DungeonAPI` 處理邀請、入場、取消、唯讀實例快照、戰利品與古洞窟；副本資料留在伺服器端。 |
| `workshop` | equipment、quests、dimensions | `WorkshopEnergy` 分開燃料工作刻與原始靈液 mB；`PipeNetworkAPI` 負責導管更新。工坊管理靈池保護、靈脈掃描及箱子升級事件。 |
| `warships` | parties、dimensions、workshop | `RemoteMenuAccess` 讓選單驗證船上設備與切頁，不直接存取戰艦工作階段。核心、改裝與區塊票券仍由戰艦系統管理。 |

副本設定與戰艦封包須在建構階段分別透過 `DungeonModule.registerConfig`、
`WarshipModule.registerNetworking` 註冊。中樞預載由 `DimensionEventHandler` 負責。
副本互動及傷害資格在 HIGHEST 檢查；箱子升級在 HIGH，副本難度倍率在 LOW，
世界首領裝備的最終處理在 LOWEST。新增會扣道具或觸發冷卻的監聽器時，不要忽略已取消事件的限制。

離開世界不會卸載整個模組。伺服器停止事件負責釋放票券及清除該伺服器的暫存；
模組啟動失敗時只撤回服務、監聽器及記憶體狀態，不能藉此操作世界目錄。
不要在靜態欄位保存上一次載入的服務實例。

## 修改入口

| 要改什麼 | 入口與規則 |
| --- | --- |
| 新增玩法模組 | 實作 `IRPGModule`，在 `ModuleManager` 的清單中加入一次。手動監聽用 `EventModule`，不要再登錄自動訂閱器。 |
| 隊伍、戰艦操作權、副本名單 | 透過 `party/PartyAPI` 取得同隊判定、唯讀名單或分配距離。副本開始前再核對一次名單。 |
| 世界、存檔與網路整合 | 從 `platform/` 的橋接類別進入。戰艦船體使用 `WarshipStateStorage`，未知方塊保留原始資料供復原。 |
| 世界生成 | `registry/ModFeatures` 註冊類型，資料位於 `data/yichederrpg/worldgen/feature`、`placed_feature` 與 `neoforge/biome_modifier`。 |
| 模型和貼圖 | 修改資源或對應生成腳本，保留骨架名稱、動畫事件和槍口座標。不要編輯 `build/` 的產物。 |

## 運算邊界

`warship/WarshipRefitRules` 從世界物件擷取整數座標。單格加裝仍只查鄰格；
多格與拆除後的完整連通檢查透過 `compute/HullConnectivity`。
輸入是唯讀 XYZ 三元組陣列與種子數，回傳是否可由六面相鄰到達。
此介面不收玩家、世界或方塊實體，不保留輸入，也不寫入世界。

`AdaptiveHullConnectivity` 使用 JAR 內的 Windows x64 函式庫，經 Java 25 FFM 傳送整批座標。
8,192～32,768 格才使用 Rust；其餘走 `GridHullConnectivity`。超大跨度回到
`JavaHullConnectivity` 稀疏索引。伺服器仍負責權限、燃料及改裝交易。
修改 `native/hull.rs` 的簽章時，須同步修改帶版本的符號名稱與 Java 呼叫描述。
`checkHullJar` 與 `checkHullJarJava` 分別驗證建置選擇與強制 Java 路徑。

工坊 `PipeReachability` 只記住同一拓撲的單向可達性，不快取設備或交易結果。
副本 `DungeonTemplate` 保存不可變相對座標與方塊狀態；逐場選擇的隨機內容留在工作佇列。
固定模板直接把座標、狀態、旗標傳給寫入端。組合清單依序切片，空氣略寫仍占用當刻預算。
`TerrainChunkBridge` 和遭遇工作使用只載入、不模擬的短期票。26.4.1 的 `getChunkFuture`
在主執行緒會進入 `managedBlock`，這些路徑改為 `addTicketAndLoadWithRadius`（半徑 0）。
同刻共用 `TerrainTickBudget`；沒有取得區塊就不能推進施工游標。見[負載控制](performance-1.1.195.md)。
`DungeonFootprints` 快取相對區塊範圍與最後使用步數；`TerrainWindow` 只在工作輪到時為仍需使用且已就緒的區塊續期。
前景和背景共用施工流程，僅前景處理隊伍、生成首領、登錄及傳送。遭遇用 `TerrainLeases` 共用同一世界同一區塊的請求。
見[副本回放與量測](performance-1.1.196.md)。
戰艦 `WarshipCollisionCursor` 的區段資料只活在一次掃描內，區段判定仍由 Java 世界提供。
實驗用的原生函式庫只由 `benchmarkRpg` 系列使用，與正式版分開編譯。

診斷方法與本機結果見 [船體連通基準](compute-assessment.md)、[戰艦碰撞、副本與槍械](rust-trials.md)。
`checkGameplayModules` 在獨立 JVM 以實際事件匯流排驗證兩輪載入、重複載入、卸載與最後階段失敗回滾。
其他針對性測試：`checkModuleLifecycle`、`checkHullConnectivity`、`checkWorldgenSchema`、
`checkMaintenanceRegression`、`checkWarshipLifecycle`。完整驗證命令見 README。
