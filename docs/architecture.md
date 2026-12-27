# 單一 JAR 的內部模組

入口是 `src/main/java/com/yichede/yichederrpg/YiCheDeRPG.java`。以下路徑以此 Java 套件為根。
同一個 NeoForge mod ID `yichederrpg`、同一份世界資料與一個成品。模組指程式責任，
不是可以在存檔中任意移除的獨立模組檔。

## 生命週期

1. 建構時由 `core/ContentBootstrap` 掛上註冊表、能力和屬性。註冊時機不能移到 common setup，
   也不能以玩法開關移除既有 ID。用戶端專用登錄限實體用戶端執行。
2. `network/ModNetworking` 依原順序呼叫九組封包，協定 6。戰艦仍由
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
多格與拆除後的完整連通檢查透過 `compute/HullConnectivity`，現在唯一實作為
`JavaHullConnectivity`。輸入是唯讀 XYZ 三元組陣列與種子數，回傳是否可由六面相鄰到達。
此介面不收玩家、世界或方塊實體，不保留輸入，也不寫入世界。

若日後量測證實需要原生運算，才在此處加入替代實作，保留 Java 路徑並用相同測例比對。
目前沒有 Rust 工具鏈、JNI、FFM 或原生程式庫。伺服器仍負責權限、燃料及改裝交易。

診斷方法與本機結果見 [Java 基準與 Rust 評估](compute-assessment.md)。
`checkGameplayModules` 在獨立 JVM 以實際事件匯流排驗證兩輪載入、重複載入、卸載與最後階段失敗回滾。
其他針對性測試：`checkModuleLifecycle`、`checkHullConnectivity`、`checkWorldgenSchema`、
`checkMaintenanceRegression`、`checkWarshipLifecycle`。完整驗證命令見 README。
