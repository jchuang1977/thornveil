# 美術來源與交付紀錄

工具：內建 imagegen，未使用 CLI 或外部付費 API。所有圖片均保存於本專案，執行時不依賴生成服務。生成後以 libGDX TextureRegion 依網格讀取既有幀，不在程式內重畫角色。

| 檔案 | 用途 | 網格／狀態 |
|---|---|---|
| `assets/art/witch.png` | 主角原始生成檔，保留供追溯 | 1536×1024，6×4，原背景邊緣含半透明霧 |
| `assets/art/witch-clean.png` | 實際使用的主角圖集 | 6×4，前／後／右跑步與前向待機，左向鏡像；已以 imagegen 清理背景，角落與幀間 alpha=0 |
| `assets/art/enemies.png` | 六類敵人 | 1024×1536，4×6，每類四幀；蝙蝠、食屍鬼、重型怪、鬼火、精英、夜之領主 |
| `assets/art/portrait.png` | 主選單立繪與背景 | 直式銀髮提燈魔女，靛紫披風、月光草原與遺跡 |
| `assets/art/terrain.png` | 三圖地表 | 3×3，三列依序為月光草地、灰燼石地與冰雪 |
| `assets/art/actions.png` | 受傷與死亡動作 | 6×2，載入時降為1536×512，兩列各六幀，透明背景 |
| `assets/art/expressions.png` | 勝敗表情 | 兩欄半身像，左側微笑／右側疲憊，結算時依結果顯示 |

主角動畫為 6 幀跑步／6 幀待機，敵人每類 4 幀。主角受傷與死亡另有各六幀動作；受傷仍可移動，死亡演出不延後規則結算。敵人受擊使用閃白，死亡使用短消散特效，復活使用擴散環、提示與無敵閃爍。勝敗各有一張精緻表情立繪。

動作補充圖集原檔寬2172，載入時縮為1536，不上傳超過2048的貼圖。其他圖集最大邊1774。地表切片在模擬器可見接縫，屬目前美術限制；未宣稱為完全無縫的正式美術成品。

## 提示詞摘要

完整使用意圖：original Japanese anime dark fantasy, silver lavender bob-haired adult chibi lantern witch, indigo crescent hat, navy violet cloak, turquoise lantern, top-down 3/4 RPG view, consistent sprite alignment, transparent sprite background, clean ink and painted shading, no text or logos。

- 主角：6 columns × 4 rows，依序為面向前、面向後、面向右的六幀跑步，以及六幀前向待機。保持腳底定位、服裝與提燈一致。
- 背景清理：僅移除白霧背景為透明，保留 1536×1024、所有 24 幀的姿勢與位置。
- 敵人：4 columns × 6 rows，各列蝙蝠、綠色食屍鬼、紅甲重型怪、青色鬼火、角盔精英、銀髮夜之領主。
- 立繪：直式，角色靠右，左上保留深色空間，月光、荊棘與遠方哥德遺跡。
- 地圖：3×3 材質圖集，草原、灰燼、冰雪三列，俯視且無障礙物／文字。
- 補充動作：以主角圖集為參考，6×2，第一列受擊並恢復，第二列跪倒與倒地；再以 imagegen 清理透明背景。
- 表情：以主選單立繪為參考，兩欄同角度半身像，分別為生還微笑及失敗疲憊。

## 音效

Sound 產出的新命中音效因本機下載失敗未整合。APK 使用工作區既有 `PocketArcade/StarGuard/app/src/main/res/raw/` 中的 `shot.wav`、`hit.wav`、`pickup.wav` 原檔，沒有重新合成。原專案 README 記錄這些音效於本機製作；原 MIT 授權附於 `docs/licenses/StarGuard-MIT.txt`。未複製或加入 `music.wav`。
