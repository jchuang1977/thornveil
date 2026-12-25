package com.jchua.thornveil

object Words {
    val zh = mapOf(
        "title" to "荊棘夜幕", "subtitle" to "THORNVEIL", "language" to "語言：繁體中文", "start" to "開始夜巡", "continue" to "繼續旅程",
        "new" to "另開新局", "replace" to "取代此難度的存檔？", "cancel" to "取消", "confirm" to "確定開始",
        "shop" to "永久強化", "settings" to "設定", "back" to "返回", "pause" to "暫停", "resume" to "繼續戰鬥",
        "menu" to "儲存並回主選單", "level" to "選擇你的祝福", "won" to "黎明降臨", "dead" to "夜幕吞沒了你",
        "wonDesc" to "你擊敗了夜之領主", "deadDesc" to "帶著力量，再次出發", "coins" to "金幣", "kills" to "擊殺",
        "score" to "分數", "best" to "最佳", "locked" to "通過前一張地圖解鎖", "hint" to "任意位置拖曳移動 · 武器自動攻擊",
        "easy" to "輕鬆", "normal" to "標準", "hard" to "挑戰", "map0" to "月光草原", "map1" to "灰燼遺跡", "map2" to "冰封墓地",
        "bolt" to "魔女光矢", "orbit" to "荊棘之環", "nova" to "月光新星", "chain" to "風暴連鎖", "thorns" to "荊棘步道", "axe" to "迴旋飛斧",
        "boltDesc" to "自動射向最近的敵人", "orbitDesc" to "旋轉利刃環繞身旁", "novaDesc" to "月光震波擊退周圍敵人",
        "chainDesc" to "雷電在敵人之間跳躍", "thornsDesc" to "留下持續傷害的荊棘", "axeDesc" to "拋出可穿透敵人的飛斧",
        "might" to "魔力", "haste" to "疾速", "swift" to "輕盈之靴", "vigor" to "生命之息", "magnet" to "引力石", "armor" to "樹皮護甲",
        "mightDesc" to "每級傷害 +12%", "hasteDesc" to "每級冷卻縮短 8%", "swiftDesc" to "每級移動速度 +10%",
        "vigorDesc" to "每級生命 +20 並持續恢復", "magnetDesc" to "每級增加拾取範圍", "armorDesc" to "減少每次受到的傷害",
        "power" to "力量", "health" to "生命", "speed" to "速度", "greed" to "財運", "reach" to "拾取", "revive" to "再生之風",
        "powerDesc" to "每級傷害 +6%", "healthDesc" to "每級最大生命 +12", "speedDesc" to "每級移動速度 +4%",
        "greedDesc" to "每級金幣 +10%", "reachDesc" to "每級拾取範圍 +12%", "reviveDesc" to "每局可半血復活一次",
        "heal" to "治癒靈藥", "healDesc" to "恢復全部生命", "coinsDesc" to "獲得 15 金幣",
        "low" to "畫質：省電 30 FPS", "high" to "畫質：流暢 60 FPS", "motion" to "降低動態效果", "sound" to "音效", "haptic" to "震動",
        "on" to "開", "off" to "關", "max" to "已滿級", "boss" to "夜之領主降臨", "elite" to "精英敵人出現",
        "saved" to "旅程已儲存", "saveError" to "儲存失敗，點此重試", "recovered" to "已恢復上一份備份",
        "ready" to "準備好再繼續", "offline" to "離線冒險 · 進度保存在此手機", "time" to "存活時間", "newItem" to "新能力"
    )
    val en = mapOf(
        "title" to "Thornveil", "subtitle" to "THE LANTERN WITCH", "language" to "Language: English", "start" to "Begin the night", "continue" to "Continue journey",
        "new" to "New journey", "replace" to "Replace this difficulty's save?", "cancel" to "Cancel", "confirm" to "Begin new run",
        "shop" to "Lasting upgrades", "settings" to "Settings", "back" to "Back", "pause" to "Pause", "resume" to "Resume battle",
        "menu" to "Save & main menu", "level" to "Choose a blessing", "won" to "Dawn breaks", "dead" to "The night took you",
        "wonDesc" to "The Night Lord is defeated", "deadDesc" to "Return stronger next time", "coins" to "Coins", "kills" to "Kills",
        "score" to "Score", "best" to "Best", "locked" to "Win the previous map to unlock", "hint" to "Drag anywhere · Weapons fire on their own",
        "easy" to "Easy", "normal" to "Normal", "hard" to "Hard", "map0" to "Moonlit Meadow", "map1" to "Ashen Ruins", "map2" to "Frozen Barrow",
        "bolt" to "Witch Bolt", "orbit" to "Thorn Ring", "nova" to "Moon Nova", "chain" to "Storm Chain", "thorns" to "Bramble Trail", "axe" to "Hurl Axe",
        "boltDesc" to "Seeks the nearest foe", "orbitDesc" to "Blades circle around you", "novaDesc" to "A pulse that throws foes back",
        "chainDesc" to "Lightning leaps foe to foe", "thornsDesc" to "Leave thorns where you walk", "axeDesc" to "Arcing axes pierce through foes",
        "might" to "Might", "haste" to "Haste", "swift" to "Swift Boots", "vigor" to "Vigour", "magnet" to "Lodestone", "armor" to "Bark Skin",
        "mightDesc" to "+12% damage per rank", "hasteDesc" to "8% shorter cooldown per rank", "swiftDesc" to "+10% move speed per rank",
        "vigorDesc" to "+20 max HP and regeneration", "magnetDesc" to "Increase pickup range", "armorDesc" to "Reduce damage from each hit",
        "power" to "Power", "health" to "Health", "speed" to "Speed", "greed" to "Greed", "reach" to "Reach", "revive" to "Second Wind",
        "powerDesc" to "+6% damage per rank", "healthDesc" to "+12 max HP per rank", "speedDesc" to "+4% move speed per rank",
        "greedDesc" to "+10% coins per rank", "reachDesc" to "+12% pickup range per rank", "reviveDesc" to "Revive once per run at half HP",
        "heal" to "Healing Draught", "healDesc" to "Restore all HP", "coinsDesc" to "+15 coins",
        "low" to "Quality: battery / 30 FPS", "high" to "Quality: smooth / 60 FPS", "motion" to "Reduce motion", "sound" to "Sound", "haptic" to "Vibration",
        "on" to "On", "off" to "Off", "max" to "MAX", "boss" to "The Night Lord rises", "elite" to "An elite approaches",
        "saved" to "Journey saved", "saveError" to "Save failed. Tap to retry", "recovered" to "Previous backup restored",
        "ready" to "Continue when you are ready", "offline" to "Offline adventure · Saved on this phone", "time" to "Survived", "newItem" to "NEW"
    )
    fun allCharacters(): String = (zh.values.joinToString("")+en.values.joinToString("")+"0123456789 /:+%.-×◆●<>=LvFPS").toSet().joinToString("")
}
