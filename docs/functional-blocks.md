# 功能方塊美術與離線預覽

1.1.209 對應 52 款方塊物品，另有 9 種僅用於世界或多格設備的方塊。後者包含靈脈節點、兩種事件核心、三種聚靈池構件、傳送陣部件及戰艦的護盾與武器部件。武器占位格和傳送陣上層仍應不可見。作物、果樹和礦石不是這套設備。

## 編輯來源

下表列出產生器的分工。只重建有編輯的那一組，從專案根目錄執行。這些指令會覆寫對應的模型、像素來源和相關清單；請先保存手工變更。

| 範圍 | 編輯位置 | 重建指令 |
| --- | --- | --- |
| 六台工坊機器 | `scripts/functional-workshop.mjs`；動畫支點在產生器內 | `node scripts/build-spirit-machines.mjs --functional` |
| 戰艦設備、引擎、艦砲 | `scripts/functional-vessel.mjs` | `node scripts/build-warship-remake.mjs --functional` |
| 靈符烙印檯 | `scripts/talisman-designs.mjs` 的 `sealPress` | `node scripts/build-talisman-remake.mjs --functional` |
| 靈鍛砧、調律器、空島防衛、導引、祭壇、傳送陣物品 | `scripts/remaining-block-designs.mjs` | `node scripts/build-remaining-remake.mjs --functional` |
| 靈田、泵、導管、引靈台、丹爐、儲物箱、晶簇、事件核心、聚靈池、傳送陣地磚 | `scripts/functional-{infrastructure,alchemy,chests,landmarks,portals}.mjs` | `node scripts/build-functional-blocks.mjs` |

- 傳送陣縮圖和 3×3 地磚取樣同一張圖，改動 `functional-portals.mjs` 後要重建表格最後兩組。
- 共用的 `functional-art.mjs` 提供筆觸、材質、UV 和基本幾何；不同用途須另設主結構。同系列等階也要有可辨識的輪廓或標記。
- 方塊貼圖使用 `block/` 圖集。像素文字及同名 `.palette.json` 放在 `src/main/texture_sources`，建置時轉為 PNG。箱體例外：遊戲原生箱蓋骨架用 `entity/chest/`，破壞粒子用獨立的 `block/` 圖片。箱體結構在 `client/renderer/CondensedChestModels.java`，單箱、雙箱、手持物品共用定義。
- 六部機器的原生模型和 GeckoLib 骨架使用同一組幾何。艦砲的砲口骨骼必須對齊伺服器發射座標。別直接編輯 `build/` 內的產物。

## 驗證及預覽

以 JDK 25 和 Node.js 執行 `./gradlew check checkUpgradeGuardsStrict jar`（Windows 用 `.\gradlew.bat`）。僅重建預覽資料時，可執行：

```powershell
.\gradlew.bat checkFunctionalVisuals checkSpiritWorkshopVisuals checkWarshipVisuals
node scripts/preview-functional-blocks.mjs
```

預覽需要可解析的 `sharp` 套件，也可將 `SHARP_MODULE` 指向本機已安裝的套件目錄。預設輸出在 `build/reports/functional/`，用 `FACILITY_PREVIEWS` 可指定其他輸出目錄。圖檔是離線投影，並非實際遊戲截圖。

實機驗收時，特別看箱蓋與鎖扣在雙箱接縫的動作、靈液轉彎、丹爐損傷和火光、九格傳送陣的方向，以及支架和引擎旁的方塊表面。離線檢查無法代替遊戲光照、粒子、材質包相容性或多人驗收。
