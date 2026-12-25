package com.jchua.thornveil

import java.io.File
import kotlin.math.*

/** Test-only snapshots. No fixture/debug entry point is packaged in the APK. */
object QaSnapshots {
    @JvmStatic fun main(args: Array<String>) {
        val out=File(args.single()).apply { mkdirs() }
        for(scenario in listOf("pressure","boss-win","death")) {
            val data=SaveData(); data.meta.unlocked=3; data.meta.coins=100
            val map=if(scenario=="pressure") 2 else 0
            val r=Simulation.create(7,"normal",map,data.meta)
            r.t=600.1; r.boss=true; r.elites=3
            if(scenario=="death") {
                r.hp=1.0; r.weapons.clear(); Simulation.spawn(r,"brute",0.0,0.0)
            } else {
                r.weapons=linkedMapOf("bolt" to 5,"orbit" to 5,"nova" to 5,"chain" to 5)
                r.passives=linkedMapOf("might" to 5,"haste" to 5,"vigor" to 5,"armor" to 5)
                r.hp=Simulation.maxHp(r)
                val boss=Simulation.spawn(r,"boss",100.0,0.0)
                if(scenario=="boss-win") boss.hp=1.0
                else {
                    r.level=50
                    r.ifr=60.0 // Benchmark-only immunity keeps the render load alive; not a balance test.
                    repeat(244) { i -> val a=i*2.39996323; val d=160+i%180
                        Simulation.spawn(r,if(i%8==0) "wisp" else if(i%5==0) "brute" else "ghoul",cos(a)*d,sin(a)*d) }
                    Simulation.spawn(r,"elite", -130.0,30.0)
                    repeat(200) { i -> val a=i*2.39996323; r.drops.add(Drop(cos(a)*500,sin(a)*500,"xp",1)) }
                    repeat(30) { i -> val a=i*PI*2/30; r.shots.add(Shot(r.nextId++,"enemy",cos(a)*100,sin(a)*100,-cos(a)*130,-sin(a)*130,10.0,5.0,4.0,0)) }
                }
            }
            data.runs["normal"]=r
            File(out,"$scenario.bin").writeBytes(SaveStore.encode(data))
        }
        println("Wrote 3 test-only snapshots to ${out.absolutePath}")
    }
}
