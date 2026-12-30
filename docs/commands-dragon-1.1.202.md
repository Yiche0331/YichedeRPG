# 1.1.202：伺服器指令與終界龍巢

## 升級前先檢查指令方塊與腳本

所有指令都以 `/rpg` 開頭。舊別名不再註冊，既有指令方塊、函式、伺服器選單和巨集請依下表更新。表中的 `<…>` 為必填，`[…]` 為選填；符號本身不用輸入。主控台執行時省略開頭的斜線。

| 1.1.201 | 1.1.202 |
| --- | --- |
| `/stats` | `/rpg stats` |
| `/rpg spiritvein nearest` | `/rpg spiritvein` |
| `/rpg heal`、`/rpg refresh` | `/rpg player heal [玩家]`、`/rpg player refresh [玩家]`，限管理員 |
| `/rpg class growth <玩家>` | `/rpg player growth <玩家>`，查生命位階、等級與突破狀態 |
| `/rpg class grantstarter`、`/rpg class starterequipment` | `/rpg player grantstarter <玩家> [流派]` |
| `/rpg class resetskilltree`、`/rpg class checkskills` | `/rpg player resetskilltree <玩家>`、`/rpg player checkskills <玩家>` |
| `/rpg class set`、`/rpg class setstage` | 移除。原本已不能設定職業或轉職階段。 |
| `/rpg debug`、`/rpg effecttest <特效>` | `/rpg gmtest debug`、`/rpg gmtest effect <特效>`，限管理員 |
| `/rpg alchemy tribulation [success 或 fail]` | `/rpg gmtest tribulation success` 或 `/rpg gmtest tribulation fail`，必須明選結果 |
| `/rpg ancientcave [summon]`、`/rpg worldboss [summon]` | `/rpg worldevent ancientcave`、`/rpg worldevent worldboss` |
| `/rpg nest summon [玩家]` | `/rpg worldevent nest [玩家]` |

## 保留的功能與權限

- 一般玩家：`/rpg stats`、`/rpg syncpoints`、`/rpg quest`、`/rpg spiritvein`。同步屬性點依成長規則核算，不是自由加點。
- 邀請：`/rpg party accept <隊伍 UUID>`、`/rpg dungeon accept <副本 UUID>`。拒絕時把 `accept` 改為 `decline`。建議直接點選邀請訊息。
- 副本：`/rpg dungeon loot`、`/rpg dungeon cancel`、`/rpg dungeon leave`。後兩者共用處理，保留取消準備與撤離的原用語。
- 管理員：伺服器使用原版遊戲管理權限（`LEVEL_GAMEMASTERS`）。除上表的管理功能外，保留下列指令。表內的 `|` 表示擇一，不是要輸入的字元。

| 用途 | 指令（前面加 `/rpg `） |
| --- | --- |
| 伺服器採樣 | `perf`、`perf start\|stop\|reset` |
| 副本 | `dungeon status`、`dungeon status end [頁碼，從 1 開始]`、`dungeon boundarydebug on\|off` |
| 符文 | `skillrune list\|audit`、`skillrune unlock <玩家> <符文 ID> [等級 1–10]` |
| 測試模式 | `gmtest enable\|disable\|status\|unlockall [玩家]` |
| 空島 | `hub refreshnpcs\|refreshherbs`、`hubraid start\|cancelpending\|skipwarning\|spawnboss\|success\|fail\|status\|clearpenalty\|clearcooldown` |
| 靈池、靈脈 | `spiritpool status\|upgrade`、`spiritpool setlevel <1–5>`、`spiritvein scan\|list` |

可指定玩家的管理指令，省略玩家時以執行者本人為目標；主控台請填線上玩家。需要現場位置或畫面的操作（如邊界偵錯、播放特效）由遊戲中的管理員執行。符文請直接用完整 ID，例如 `/rpg skillrune unlock Alex yichederrpg:fireball_split_flame 3`，不加引號。回報值依該符文實際解鎖等級。

## 終界龍巢

- 每場仍以所在祭壇為原點。水平半徑 124 格內不減速；往外超過 124 格才逐步限制向外的速度，不改變上升、橫移、回程或死亡動畫。136 格仍是返航判定，不是傳送牆。
- 戰鬥中的龍跨到未追蹤區塊時，先記下目的區塊，再由原戰鬥排程短暫載入。追蹤須匹配該場副本標籤與龍 UUID，不憑座標認領其他生物、不補生一條新龍。沒人在場時仍釋放飛行區塊票。保留失聯超時的原有保護。
- 不移除飛行中的龍火球、不清除地上的龍息雲，也不縮短持續傷害。擊敗終界龍後仍要避開有效範圍；能否用玻璃瓶採集依原版判定。

## 1.1.202 離線驗證

- `checkRpgCommands` 使用遊戲的完整指令樹檢查 11 種一般用法、51 種受限用法和 23 種無效輸入。可執行 `./gradlew checkRpgCommands checkDragonHooks checkDungeonWorld`；完整 `check` 也包含這三項。
- 以下為另行執行的隔離 NeoForge GameTest，**不是**上述任務自動進行的實體戰鬥。先以含測試探針的環境記錄行為，正式類別逐一比對 JAR。另用原樣 JAR 開服重建一般玩家與管理員各自的指令封包，驗證公開入口 6 個、管理員可見共 14 個，以及副本與靈脈子指令的權限。
- 五種地形共 16 場，每 10% 生命進度記錄一次；含保留水晶、移動目標及坐地致命傷。沒有發現指向世界原點，163 顆火球的初始方向均對準測試玩家，16 場皆有實際扣血。方向正確不代表每顆都命中。
- 入口追擊 9 場：龍身中心最遠 134.67 格，未超過水平 136 格。另將半血龍移至離祭壇 150 格、會卸載的區塊，4 次皆於卸載後 6–13 刻找回同一隻龍，從移位起 53–65 刻回到 136 格內。兩場半血離線 600 刻再回場均保留血量。
- 6 場在戰鬥中與通關後仍有有效龍息雲時各採一次，共 12 次取得龍息。測試沒有讓已失效的雲變得可採。未啟動客戶端，尚待真人連線驗收。以上為樣本觀察，並非每場必定相同。
