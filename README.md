# YichedeRPG

**Minecraft Java 26.4.1 · NeoForge · Java 25 · 繁體中文**

探索秘境、選擇技能，或和隊友造一艘可以邊飛邊改裝的靈能戰艦。YichedeRPG
把生命位階、靈能工坊與科技武器放進同一個 Minecraft RPG 模組。

YichedeRPG is a single-JAR NeoForge RPG mod with skill progression, cooperative
dungeons, spirit-powered machinery, firearms and player-built flying warships.
The code is MIT-licensed. Original artwork and media are reserved separately.

## 遊玩與安裝

目前開發版 **1.1.209**，僅維護 Minecraft **26.4.1**。14 個內部模組共用一個 JAR，
尚待遊戲內及多人驗收。建議用新測試世界；舊世界先完整備份，勿直接覆蓋唯一存檔。

1. 安裝對應的 [NeoForge](https://neoforged.net/)（建置版本 `26.4.1.7-beta`）。
2. 在用戶端與伺服器的 `mods` 資料夾放入 [GeckoLib 5.6](https://modrinth.com/mod/geckolib/version/3V1iuSrS) 的 NeoForge 26.4.1 版與本專案建置出的 `yichederrpg-1.1.209.jar`。
3. [JEI](https://github.com/mezz/JustEnoughItems) 是選用的用戶端整合。加速版已內嵌 Windows x64 戰艦運算程式庫，玩家不需安裝 Rust。其他平台或無法載入時自動使用 Java；可用 JVM 參數 `-Dyichederrpg.hull.javaOnly=true` 強制使用 Java。

開服後在背景為九種副本各準備 3 場。有人在線時，各副本按最近 30 分鐘成功開場次數（0／1／至少 2）分別補到 3／4／5 場。客戶端與伺服器請一起更新。

1.1.209 重製工坊、六階丹爐、七款儲物箱、陣法、靈田與管線、空島設施和戰艦設備。靈田含水量、流體泵運轉、丹爐破損都可由外觀判斷，箱子沿用原生開蓋動作。既有設備不必重新放置。

1.1.208 重製 12 種藥草的 8 個生長階段。背包和手持物品沿用各自的成熟植株；田間可以從血芽草的紅色側芽、魔露花的露珠、靈髓根的紅果簇等特徵判斷成熟。已種下的藥草不用重種。

1.1.207 採收後的混沌道果沿用樹上熟果的模型與貼圖。背包、快捷欄及左右手都能看見紫金果皮、青萼、彎梗和金色果尖。已有的道果不必重新採收。

1.1.206 混沌果樹位於雲海天闕本島與倒影的 `33 65 -66`。從南側沿紫晶地紋接近，空手右鍵樹核或樹根。新長成的空島果樹採分層樹冠，青果為翡翠色，熟果為紫金色。見[樹庭導覽與舊存檔說明](docs/chaos-grove-1.1.206.md)。

1.1.205 新空島「雲海天闕」有四層公會主殿、環湖步道、藥圃市集與四座跨島橋。已生成和施工中的舊島保留原貌，建議另開新世界看新版。見[空島導覽、舊版選項與回退方式](docs/hub-1.1.205.md)。

1.1.204 倒影聚靈池只作陳設。空島靈能弩塔集火時每發獨立結算；目標已陣亡時改選，找不到新目標不扣能。主協定改為 8，兩端須同版。見[空島施工、突襲與離線實測](docs/hub-1.1.204.md)。

1.1.203 組隊副本全員同意後倒數 5 秒，同步準備場地，入場前可用 `/rpg dungeon cancel` 取消。修正空島無人時反覆載入服務區、重複生成 NPC 的問題。見[隊伍入場、空島維護與龍巢實測](docs/hub-dungeons-1.1.203.md)。

1.1.202 修正伺服器建立指令提示時的錯誤，整合 `/rpg` 指令並改善龍巢邊緣的追擊與區塊重載。升級前請查看[指令對照與龍巢調整](docs/commands-dragon-1.1.202.md)。

1.1.201 將靈草秘境與古修洞府的固定建築交給區塊生成器；進場、補場仍使用同一套排程。見[同條件等待、區塊與伺服器成本比較](docs/dungeon-arena-1.1.201.md)。
1.1.200 在低負載排隊時留少量額度給背景補場，優先補空庫；伺服器忙碌或載入變慢時讓入場隊伍先用。見[施工分配與兩版等待時間對照](docs/dungeon-scheduling-1.1.200.md)。

用 `/rpg dungeon status` 查看各副本的已備數與目標，`/rpg dungeon status end` 查看龍巢戰況。見[備場規則、設定與離線對照](docs/dungeon-pool-1.1.199.md)、[終界龍巢與副本容量](docs/dungeon-dragon-1.1.198.md)。
管理員可用 `/rpg perf start` 開始採樣、`/rpg perf` 查看、`/rpg perf stop` 停止。
副本外圈改為主題地形、短緩衝與輕量虛空，保留原版區塊依賴。見[有限地形、邊界規則與對照實測](docs/performance-1.1.197.md)、[九種副本預載比較](docs/performance-1.1.196.md)
及[負載控制、Rust 對照與實機驗收](docs/performance-1.1.195.md)。

## 從原始碼建置

使用 JDK 25，讓 `java` 可從 PATH 執行或設定 `JAVA_HOME`。完整檢查另需 Node.js（本機使用 24）與 PowerShell（非 Windows 請安裝 `pwsh`）。第一次執行需要網路下載工具與遊戲依賴。

```powershell
.\gradlew.bat check checkUpgradeGuardsStrict jar
```

macOS / Linux：

```sh
./gradlew check checkUpgradeGuardsStrict jar
```

僅建置成品可使用 `jar` 任務。產物位於 `build/libs/`。檢查使用獨立 JVM、
原版資料編解碼器與資源驗證，不會開啟 Minecraft 視窗。這些測試不能替代多人實測。

以上預設產生純 Java 版。若要建置與本次交付相同的加速版，在 Windows x64 使用支援
2024 edition 的 64 位元 Rust 編譯器執行下列命令；無外部 crate。若 `rustc` 不在 PATH，
可另加 `"-Prustc=完整路徑\rustc.exe"`。

```powershell
.\gradlew.bat check checkUpgradeGuardsStrict jar -PrustHull
```

## 參與維護

- [模組架構](docs/architecture.md) · [船體連通基準](docs/compute-assessment.md) · [碰撞、副本與彈道測試](docs/rust-trials.md)
- [功能方塊美術與離線預覽](docs/functional-blocks.md) · [變更紀錄](CHANGELOG.md) · [貢獻與回報](CONTRIBUTING.md)
- 程式碼採 [MIT](LICENSE)，模型、貼圖、音效等另見 [素材權利說明](ASSETS.md)。第三方依賴依各自授權。
- 本專案為非官方模組，與 Mojang 或 Microsoft 無隸屬關係。
