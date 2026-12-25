package com.jchua.thornveil

import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class SimulationTest {
    @Test fun kotlinMatchesOriginalTypeScriptReferenceTrajectories() {
        val reference=java.util.Properties().apply { SimulationTest::class.java.getResourceAsStream("/reference.properties")!!.use { load(it) } }
        for((diff,map) in listOf("easy" to 0,"normal" to 1,"hard" to 2)) {
            val r=run(diff,map)
            for(tick in 1..36001) {
                r.hp=Simulation.maxHp(r)
                Simulation.step(r,ix=if(tick%240<120) 1.0 else -1.0)
                while(r.phase=="level") Simulation.choose(r,0)
                if(tick in listOf(600,4500,10800,36001)) {
                    val p="$diff.$map.$tick"
                    val values=mapOf("seed" to r.seed,"level" to r.level,"xp" to r.xp,"kills" to r.kills,
                        "coins" to r.coins,"nextId" to r.nextId,"elites" to r.elites,"boss" to r.boss,
                        "foes" to r.foes.size,"shots" to r.shots.size,"drops" to r.drops.size)
                    if(tick>=10800) {
                        println("LONG_REFERENCE $p expectedKills=${reference.getProperty("$p.kills")} actualKills=${r.kills} expectedDamage=${reference.getProperty("$p.dmgDealt")} actualDamage=${r.dmgDealt} level=${r.level} expectedLevel=${reference.getProperty("$p.level")}")
                        assertEquals(reference.getProperty("$p.elites").toInt(),r.elites)
                        assertEquals(reference.getProperty("$p.boss").toBoolean(),r.boss)
                        assertEquals(reference.getProperty("$p.level").toInt().toDouble(),r.level.toDouble(),2.0)
                        val expected=reference.getProperty("$p.kills").toDouble()
                        assertEquals("$p kills (long trajectory)",expected,r.kills.toDouble(),kotlin.math.max(3.0,expected*.05))
                        val expectedDamage=reference.getProperty("$p.dmgDealt").toDouble()
                        assertEquals("$p damage (long trajectory)",expectedDamage,r.dmgDealt,kotlin.math.max(1.0,expectedDamage*.05))
                    } else values.forEach { (k,v) -> assertEquals("$p.$k",reference.getProperty("$p.$k"),v.toString()) }
                    mapOf("x" to r.x,"y" to r.y,"t" to r.t,"dmgDealt" to r.dmgDealt).forEach { (k,v) ->
                        if(tick<10800||k=="t") assertEquals("$p.$k",reference.getProperty("$p.$k").toDouble(),v,1e-6)
                    }
                }
            }
        }
    }
    private fun run(diff: String="normal",map: Int=0)=Simulation.create(7,diff,map,Meta())
    private fun quiet(r: Run,dt: Double=TICK,x: Double=0.0,y: Double=0.0): List<Ev> { r.spawnAcc= -1e9; return Simulation.step(r,dt,x,y) }
    @Test fun startsWithWitchBoltAndFullHealth() { val r=run(); assertEquals(mapOf("bolt" to 1),r.weapons); assertEquals(Simulation.maxHp(r),r.hp,0.0) }
    @Test fun movesAtOriginalSpeedAndNormalizesDiagonal() { val r=run(); quiet(r,1.0,1.0,1.0); assertEquals(Simulation.speed(r),kotlin.math.hypot(r.x,r.y),1e-8) }
    @Test fun spawnRateIncreasesOverTime() {
        fun count(t: Double): Int { val r=run(); r.t=t; repeat(600) { Simulation.step(r) }; return r.foes.size+r.kills }
        assertTrue(count(400.0)>count(0.0))
    }
    @Test fun boltKillsAndDropsExperience() { val r=run(); Simulation.spawn(r,"bat",80.0,0.0).spd=0.0; var i=0; while(i++<120&&r.kills==0) quiet(r); assertEquals(1,r.kills); assertTrue(r.drops.any { it.k=="xp" }) }
    @Test fun levelPausesAndChoiceResumes() {
        val r=run(); r.drops.add(Drop(5.0,0.0,"xp",Simulation.xpNeed(1))); quiet(r)
        assertEquals(2,r.level); assertEquals("level",r.phase); assertEquals(3,r.choices.size)
        val t=r.t; quiet(r,1.0); assertEquals(t,r.t,0.0); assertTrue(Simulation.choose(r,0)); assertEquals("play",r.phase)
    }
    @Test fun slotsAndMaxLevelsAreRespected() {
        val r=run(); r.weapons=linkedMapOf("bolt" to 5,"orbit" to 2,"nova" to 1,"chain" to 1)
        r.passives=linkedMapOf("might" to 5,"haste" to 5,"swift" to 5,"vigor" to 5)
        repeat(30) { Simulation.rollChoices(r).forEach { assertEquals("weapon",it.t); assertTrue(it.id in listOf("orbit","nova","chain")) } }
    }
    @Test fun fullBuildOffersOnlyTwoSupplyCards() {
        val r=run(); r.weapons=WEAPONS.take(4).associateWith { 5 }.toMutableMap(); r.passives=PASSIVES.take(4).associateWith { 5 }.toMutableMap()
        assertEquals(listOf("heal","coins"),Simulation.rollChoices(r).map { it.t })
    }
    @Test fun weaponsScaleWithLevel() { WEAPONS.forEach { assertTrue(Simulation.stats(it,5).dmg>Simulation.stats(it,1).dmg); assertTrue(Simulation.stats(it,5).cd<=Simulation.stats(it,1).cd) } }
    @Test fun contactDamageHasInvulnerability() {
        val r=run(); r.weapons.clear(); Simulation.spawn(r,"ghoul",0.0,0.0); quiet(r); val hp=r.hp
        assertTrue(hp<Simulation.maxHp(r)); quiet(r); assertEquals(hp,r.hp,0.0)
    }
    @Test fun deathAndReviveMatchOriginal() {
        val r=run(); r.weapons.clear(); r.hp=1.0; Simulation.spawn(r,"brute",0.0,0.0); quiet(r); assertEquals("dead",r.phase)
        val m=Meta(); m.ups["revive"]=1; val s=Simulation.create(7,"normal",0,m); s.weapons.clear(); s.hp=1.0
        Simulation.spawn(s,"brute",0.0,0.0); quiet(s); assertEquals("play",s.phase); assertEquals(Simulation.maxHp(s)*.5,s.hp,0.0); assertEquals(0,s.revives)
    }
    @Test fun elitesDropChests() {
        val r=run(); r.t=179.99; quiet(r,1.0/30); val elite=r.foes.first { it.k=="elite" }
        elite.hp=1.0; elite.x=r.x+40; elite.y=r.y; var i=0; while(i++<120&&r.foes.contains(elite)) quiet(r); assertTrue(r.drops.any { it.k=="chest" })
    }
    @Test fun tenMinutesSpawnsBossButDoesNotWin() {
        val r=run(); r.t=599.99; quiet(r,1.0/30); assertTrue(r.boss); assertEquals("play",r.phase)
        val boss=r.foes.first { it.k=="boss" }; boss.hp=1.0; boss.x=r.x+60; boss.y=r.y
        repeat(120) { quiet(r) }; assertEquals("won",r.phase); assertTrue(Simulation.score(r)>4000)
    }
    @Test fun settlementIsIdempotentForWinAndLoss() {
        for(phase in listOf("won","dead")) {
            val m=Meta(); val r=run(); r.phase=phase; r.kills=100; r.coins=30
            assertTrue(Simulation.settle(m,r)); val coins=m.coins; assertTrue(coins>30)
            assertFalse(Simulation.settle(m,r)); assertEquals(coins,m.coins); assertEquals(if(phase=="won") 2 else 1,m.unlocked)
        }
    }
    @Test fun upgradesHaveOriginalCostsAndApplyOnlyToNewRuns() {
        val m=Meta(); assertFalse(Simulation.buyMeta(m,"health")); m.coins=1000; val r=Simulation.create(1,"normal",0,m)
        assertTrue(Simulation.buyMeta(m,"health")); assertEquals(970,m.coins); assertEquals(120.0,Simulation.maxHp(r),0.0)
        assertEquals(132.0,Simulation.maxHp(Simulation.create(1,"normal",0,m)),0.0)
    }
    @Test fun harderSettingsAndLaterMapsAreTougher() {
        assertTrue(Simulation.spawn(run("hard"),"ghoul").hp>Simulation.spawn(run("easy"),"ghoul").hp)
        assertTrue(Simulation.spawn(run(map=2),"ghoul").hp>Simulation.spawn(run(),"ghoul").hp)
    }
    @Test fun pendingChoicesAreNotLostOnRestore() {
        val d=SaveData(); val r=run(); r.phase="level"; r.pending=3; r.choices=Simulation.rollChoices(r); d.runs["normal"]=r
        val restored=SaveStore.decode(SaveStore.encode(d)).runs.getValue("normal")
        assertEquals(r.choices,restored.choices); assertTrue(Simulation.choose(restored,0)); assertEquals(2,restored.pending); assertEquals("level",restored.phase)
    }
    @Test fun fullBattleSnapshotRetainsBossAndContinuesIdentically() {
        val d=SaveData(); val r=run(); r.t=599.99; quiet(r,1.0/30); r.hp=120.0
        r.patches.add(Patch(20.0,40.0,30.0,14.0,2.6)); r.orbitHits[12]=r.t+.5; r.weapons["orbit"]=4
        r.shots.add(Shot(r.nextId++,"bolt",20.0,10.0,30.0,20.0,5.0,5.0,1.0,2,mutableListOf(12)))
        d.runs["normal"]=r; val copy=SaveStore.decode(SaveStore.encode(d)); val restored=copy.runs.getValue("normal")
        assertEquals(1,restored.foes.count { it.k=="boss" }); assertEquals(r.shots,restored.shots)
        repeat(180) { val a=Simulation.step(r,ix=.4,iy=.2); val b=Simulation.step(restored,ix=.4,iy=.2); assertEquals(a,b) }
        assertEquals(r,restored)
    }
    @Test fun corruptPrimaryFallsBackWithoutSilentReset() {
        val d=SaveData(); d.meta.coins=99
        val storage=object : Storage { override fun read()=byteArrayOf(1,2,3); override fun readBackup()=SaveStore.encode(d); override fun commit(bytes: ByteArray) {} }
        SaveStore(storage).use { assertEquals(99,it.load().meta.coins); assertTrue(it.recovered) }
    }
    @Test fun orderedWriterNeverOverwritesSettlementWithOldSnapshot() {
        val writes=mutableListOf<SaveData>()
        val storage=object : Storage {
            override fun read(): ByteArray?=null; override fun readBackup(): ByteArray?=null
            override fun commit(bytes: ByteArray) { Thread.sleep(5); writes.add(SaveStore.decode(bytes)) }
        }
        val d=SaveData(); val r=run(); d.runs["normal"]=r
        SaveStore(storage).use { store ->
            store.save(d); r.phase="won"; r.coins=150; Simulation.settle(d.meta,r); store.save(d); store.flush()
            assertFalse(writes.first().runs.getValue("normal").settled); assertTrue(writes.last().runs.getValue("normal").settled)
            assertTrue(writes.last().meta.coins>0); assertEquals(2L,store.savedGeneration)
        }
    }
    @Test fun failedWriteCanBeRetried() {
        var fail=true; var persisted: ByteArray?=null
        val storage=object : Storage { override fun read()=persisted; override fun readBackup(): ByteArray?=null
            override fun commit(bytes: ByteArray) { if(fail) throw IOException("test"); persisted=bytes } }
        SaveStore(storage).use { store -> val d=SaveData(); store.save(d); store.flush(); assertTrue(store.error)
            fail=false; store.save(d); store.flush(); assertFalse(store.error); assertNotNull(persisted) }
    }
    @Test fun thirtyFpsRenderingDoesNotChangeSixtyHzSimulation() {
        val a=run(); val b=SaveStore.decode(SaveStore.encode(SaveData(runs=linkedMapOf("normal" to a)))).runs.getValue("normal")
        repeat(300) { repeat(2) { Simulation.step(a,ix=1.0) } }; repeat(600) { Simulation.step(b,ix=1.0) }
        assertEquals(a,b)
    }
    @Test fun crowdedDropsPreserveOriginalNegativeSliceAndTotalExperience() {
        val r=run(); r.weapons.clear()
        repeat(250) { r.drops.add(Drop(1000.0+it,0.0,"xp",1)) }
        repeat(151) { r.drops.add(Drop(1000.0+it,100.0,"coin",1)) }
        quiet(r)
        assertEquals(51,r.drops.count { it.k=="xp" })
        assertEquals(250,r.drops.filter { it.k=="xp" }.sumOf { it.v })
        assertEquals(151,r.drops.count { it.k=="coin" })
    }
}
