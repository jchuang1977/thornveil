package com.jchua.thornveil

import java.io.Serializable

val WEAPONS = listOf("bolt", "orbit", "nova", "chain", "thorns", "axe")
val PASSIVES = listOf("might", "haste", "swift", "vigor", "magnet", "armor")
val METAS = listOf("power", "health", "speed", "greed", "reach", "revive")
const val RUN_TIME = 600.0
const val TICK = 1.0 / 60.0

data class Meta(var coins: Int = 0, var ups: MutableMap<String, Int> = METAS.associateWith { 0 }.toMutableMap(),
    var unlocked: Int = 1, var best: IntArray = IntArray(3), var wins: IntArray = IntArray(3)) : Serializable { companion object { private const val serialVersionUID=1L } }
data class Foe(var id: Int, var k: String, var x: Double, var y: Double, var hp: Double, var max: Double,
    var spd: Double, var dmg: Double, var r: Double, var flash: Double = 0.0, var cd: Double = 0.0,
    var kx: Double = 0.0, var ky: Double = 0.0) : Serializable { companion object { private const val serialVersionUID=1L } }
data class Shot(var id: Int, var w: String, var x: Double, var y: Double, var vx: Double, var vy: Double,
    var dmg: Double, var r: Double, var life: Double, var pierce: Int, var hit: MutableList<Int> = mutableListOf()) : Serializable { companion object { private const val serialVersionUID=1L } }
data class Drop(var x: Double, var y: Double, var k: String, var v: Int, var pull: Boolean = false) : Serializable { companion object { private const val serialVersionUID=1L } }
data class Patch(var x: Double, var y: Double, var r: Double, var dps: Double, var life: Double) : Serializable { companion object { private const val serialVersionUID=1L } }
data class Choice(var t: String, var id: String = "") : Serializable { companion object { private const val serialVersionUID=1L } }
data class Run(
    var diff: String = "normal", var map: Int = 0, var seed: Int = 7, var t: Double = 0.0,
    var x: Double = 0.0, var y: Double = 0.0, var hp: Double = 120.0, var ifr: Double = 0.0,
    var face: Int = 1, var level: Int = 1, var xp: Int = 0,
    var weapons: MutableMap<String, Int> = linkedMapOf("bolt" to 1), var passives: MutableMap<String, Int> = linkedMapOf(),
    var cds: MutableMap<String, Double> = linkedMapOf(), var foes: MutableList<Foe> = mutableListOf(),
    var shots: MutableList<Shot> = mutableListOf(), var drops: MutableList<Drop> = mutableListOf(),
    var patches: MutableList<Patch> = mutableListOf(), var kills: Int = 0, var coins: Int = 0,
    var phase: String = "play", var choices: MutableList<Choice> = mutableListOf(), var pending: Int = 0,
    var spawnAcc: Double = 0.0, var nextId: Int = 1, var orbitA: Double = 0.0,
    var orbitHits: MutableMap<Int, Double> = mutableMapOf(), var elites: Int = 0, var boss: Boolean = false,
    var revives: Int = 0, var metaUps: MutableMap<String, Int> = METAS.associateWith { 0 }.toMutableMap(),
    var dmgDealt: Double = 0.0, var runId: String = java.util.UUID.randomUUID().toString(), var settled: Boolean = false
) : Serializable { companion object { private const val serialVersionUID=1L } }
data class Ev(val t: String, val x: Double = 0.0, val y: Double = 0.0, val value: Double = 0.0,
    val kind: String = "", val points: List<Pair<Double, Double>> = emptyList())
data class Stats(val cd: Double, val dmg: Double, val n: Int, val pierce: Int, val r: Double, val spd: Double)
data class Settings(var english: Boolean = false, var low: Boolean = true, var reduced: Boolean = false,
    var sound: Boolean = true, var haptic: Boolean = true) : Serializable { companion object { private const val serialVersionUID=1L } }
data class SaveData(var version: Int = 1, var meta: Meta = Meta(), var runs: MutableMap<String, Run> = linkedMapOf(),
    var settings: Settings = Settings(), var generation: Long = 0) : Serializable { companion object { private const val serialVersionUID=1L } }
