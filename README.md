# YichedeRPG

**Minecraft Java 26.4.1 · NeoForge · Java 25 · 繁體中文**

探索秘境、選擇技能，或和隊友造一艘可以邊飛邊改裝的靈能戰艦。YichedeRPG
把生命位階、靈能工坊與科技武器放進同一個 Minecraft RPG 模組。

YichedeRPG is a single-JAR NeoForge RPG mod with skill progression, cooperative
dungeons, spirit-powered machinery, firearms and player-built flying warships.
The code is MIT-licensed. Original artwork and media are reserved separately.

## 遊玩與安裝

目前開發版 **1.1.198**，僅維護 Minecraft **26.4.1**。14 個內部模組共用一個 JAR，
尚待遊戲內及多人驗收。建議用新測試世界；舊世界先完整備份，勿直接覆蓋唯一存檔。

1. 安裝對應的 [NeoForge](https://neoforged.net/)（建置版本 `26.4.1.7-beta`）。
2. 在用戶端與伺服器的 `mods` 資料夾放入 [GeckoLib 5.6](https://modrinth.com/mod/geckolib/version/3V1iuSrS) 的 NeoForge 26.4.1 版與本專案建置出的 `yichederrpg-1.1.198.jar`。
3. [JEI](https://github.com/mezz/JustEnoughItems) 是選用的用戶端整合。加速版已內嵌 Windows x64 戰艦運算程式庫，玩家不需安裝 Rust。其他平台或無法載入時自動使用 Java；可用 JVM 參數 `-Dyichederrpg.hull.javaOnly=true` 強制使用 Java。

1.1.198 將終界龍巢改為每場獨立戰鬥與局部導航，客戶端與伺服器請一起更新。
用 `/rpg dungeon status` 查看容量，`/rpg dungeon status end` 查看龍巢戰況。見[終界龍巢與副本容量](docs/dungeon-dragon-1.1.198.md)。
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
- [變更紀錄](CHANGELOG.md) · [貢獻與回報](CONTRIBUTING.md)
- 程式碼採 [MIT](LICENSE)，模型、貼圖、音效等另見 [素材權利說明](ASSETS.md)。第三方依賴依各自授權。
- 本專案為非官方模組，與 Mojang 或 Microsoft 無隸屬關係。
