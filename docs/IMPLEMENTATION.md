# 實作決策

核准規劃：[詳細製作與驗收規格](PLAN.md)。此文件記錄實際交付與尚待完成的差異。

- 獨立專案 `thornveil`，未修改 PocketArcade 原始碼。模組 `core` 與 `android`，無額外 DI 或物理引擎。
- libGDX 1.14.2、Kotlin 2.1.20、AGP 8.10.1、Gradle 8.11.1、compileSdk36、targetSdk35、minSdk23。libGDX 的 AndroidX Core 1.17.0 需要新版編譯 SDK 與 AGP，因此沒有沿用工作區 AGP8.7.3。不因此提高最低安裝版本。
- 模擬固定 60 Hz，顯示 30／60 FPS，最多累積 0.25 秒；超長卡頓丟棄多餘牆鐘時間，前後台恢復重設 accumulator，不補算背景時間。
- 360×640 固定視野、等比例 FitViewport；長螢幕留邊，邊界不接受移動輸入。左右動畫鏡像不限制自由斜向移動。
- 繁中／英文由 Android 系統字型在本機產生 glyph atlas，沒有隨包分發 Windows 字型。一般觸控仍由 GL 畫面處理，未建立 TalkBack 的逐控制項語義樹。
- 程式規則使用 Double；原作 PRNG 的 32-bit 溢位與 unsigned shift 明確移植。跨 JS/JVM 長局的三角函數與碰撞邊界可能累積分歧，對照測試區分短局精確值與長局容差，同版本快照恢復則要求後續每個事件一致。

## 存檔

`SaveData` 同時包含 Meta、依難度保留的 Run、設定與遞增 generation。Run 包含完整戰場資料及 settled 標記。所有模擬變更在遊戲執行緒，先同步編碼 immutable bytes 再交給單一 writer；不將 GPU、音效或觸控物件存入檔案。

資料有 magic、版本、長度與 CRC32 完整性檢查。Android AtomicFile 提交主檔與上一份有效備份。獎勵與 settled 在同一份 SaveData，一起入帳；寫入依序，避免較舊快照蓋掉結算。每五秒、選擇／購買、暫停及終局等時點存檔。突然終止恢復最後成功快照，不承諾最後一幀。

初版持久化為 app 私有 Java Serializable payload，無外部匯入入口。後續修改模型必須提供存檔版本遷移；目前僅版本 1，不能將未來格式相容當作已保證。

## 還需實機確認

API23／2GB／GLES2／低畫質30FPS 是設計目標。模擬器不能證明舊機 GPU 相容、發熱或長局效能。實際舊機未連線，必須選定型號後跑 release APK 的完整十分鐘以上戰鬥及壓力場景。
