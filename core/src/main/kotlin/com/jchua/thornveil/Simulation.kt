package com.jchua.thornveil

import kotlin.math.*

/** Kotlin port of PocketArcade Thornveil logic.ts. Visuals never consume this PRNG. */
object Simulation {
    private data class Base(val hp: Double, val spd: Double, val dmg: Double, val r: Double, val xp: Int)
    private val bases = mapOf("bat" to Base(5.0,78.0,4.0,8.0,1), "ghoul" to Base(12.0,46.0,6.0,10.0,1),
        "brute" to Base(70.0,36.0,11.0,15.0,4), "wisp" to Base(22.0,42.0,9.0,10.0,3),
        "elite" to Base(900.0,44.0,22.0,22.0,40), "boss" to Base(9000.0,52.0,30.0,32.0,0))
    private val mapHp = doubleArrayOf(1.0,1.45,2.0)
    fun rand(r: Run): Double {
        r.seed += 0x6d2b79f5
        var t = r.seed
        t = (t xor (t ushr 15)) * (t or 1)
        t = t xor (t + (t xor (t ushr 7)) * (t or 61))
        return ((t xor (t ushr 14)).toLong() and 0xffffffffL) / 4294967296.0
    }
    private fun rounded(v: Double) = floor(v + 0.5).toInt()
    private fun pv(r: Run, id: String) = r.passives[id] ?: 0
    private fun up(r: Run, id: String) = r.metaUps[id] ?: 0
    private fun diff(r: Run) = when(r.diff) { "easy" -> doubleArrayOf(.65,.6,.8); "hard" -> doubleArrayOf(1.2,1.2,1.1); else -> doubleArrayOf(1.0,1.0,1.0) }
    fun xpNeed(lv: Int) = rounded(3 + lv * 3 + lv * lv * .35)
    fun might(r: Run) = (1 + pv(r,"might") * .12) * (1 + up(r,"power") * .06)
    fun haste(r: Run) = 1 - pv(r,"haste") * .08
    fun speed(r: Run) = 112 * (1 + pv(r,"swift") * .1) * (1 + up(r,"speed") * .04)
    fun maxHp(r: Run) = 120.0 + pv(r,"vigor") * 20 + up(r,"health") * 12
    fun reach(r: Run) = 60 * (1 + pv(r,"magnet") * .35) * (1 + up(r,"reach") * .12)
    fun metaMax(id: String) = if(id == "revive") 1 else 5
    fun metaCost(m: Meta, id: String) = if(id=="revive") 250 else intArrayOf(30,60,110,180,280)[min(4,m.ups[id] ?: 0)]
    fun buyMeta(m: Meta, id: String): Boolean {
        if(id !in METAS || (m.ups[id] ?: 0) >= metaMax(id) || m.coins < metaCost(m,id)) return false
        m.coins -= metaCost(m,id); m.ups[id] = (m.ups[id] ?: 0) + 1; return true
    }
    fun create(seed: Int, diff: String, map: Int, meta: Meta): Run = Run(diff=diff,map=map,seed=seed,
        revives=meta.ups["revive"] ?: 0,metaUps=meta.ups.toMutableMap()).also { it.hp=maxHp(it) }
    fun stats(w: String, lv: Int): Stats {
        val k=lv-1
        return when(w) {
            "bolt" -> Stats(.8-k*.07,14.0+k*5,1+k/2,if(k>=3) 1 else 0,5.0,360.0)
            "orbit" -> Stats(.5,9.0+k*3,2+(k+1)/2,0,52.0+k*4,3.2+k*.2)
            "nova" -> Stats(3-k*.3,16.0+k*6,1,0,72.0+k*10,0.0)
            "chain" -> Stats(2.1-k*.18,15.0+k*4,3+k,0,150.0,0.0)
            "thorns" -> Stats(.7-k*.05,14.0+k*4,1,0,24.0+k*3,2.6)
            else -> Stats(1.7-k*.12,24.0+k*6,1+k/2,99,10.0,300.0)
        }
    }
    fun spawn(r: Run, k: String, x: Double? = null, y: Double? = null): Foe {
        val a=rand(r)*PI*2; val d=400+rand(r)*60; val b=bases.getValue(k)
        val scale=if(k=="boss"||k=="elite") diff(r)[0]*mapHp[r.map]*(1+r.t/400) else
            (1+r.t/180+(r.t/360).pow(2))*diff(r)[0]*mapHp[r.map]
        val hp=rounded(b.hp*scale).toDouble()
        val f=Foe(r.nextId++,k,x ?: (r.x+cos(a)*d), y ?: (r.y+sin(a)*d),hp,hp,
            b.spd*(1+r.map*.06)*(if(k=="bat") .9+rand(r)*.25 else 1.0),
            b.dmg*diff(r)[1]*(1+r.t/500)*(1+r.map*.2),b.r,cd=1+rand(r)*2)
        r.foes.add(f); return f
    }
    private fun pickKind(r: Run): String {
        val roll=rand(r)
        return when { r.t>240 && roll<.12 -> "wisp"; r.t>110 && roll<.3 -> "brute";
            roll<(if(r.t<60) .6 else .4) -> "bat"; else -> "ghoul" }
    }
    private fun nearest(r: Run,x: Double,y: Double,max: Double=1e9,skip: Set<Int> = emptySet()): Foe? {
        var best: Foe?=null; var bd=max*max
        for(f in r.foes) { if(f.hp<=0||f.id in skip) continue; val d=(f.x-x).pow(2)+(f.y-y).pow(2)
            if(d<bd) { bd=d; best=f } }
        return best
    }
    private fun kill(r: Run,f: Foe,ev: MutableList<Ev>) {
        r.kills++; ev.add(Ev("kill",f.x,f.y,kind=f.k))
        if(f.k=="boss") { r.phase="won"; r.coins+=rounded(150*(1+up(r,"greed")*.1)); ev.add(Ev("won")); return }
        if(f.k=="elite") { r.drops.add(Drop(f.x,f.y,"chest",1)); r.drops.add(Drop(f.x+14,f.y,"coin",25)) }
        r.drops.add(Drop(f.x,f.y,"xp",bases.getValue(f.k).xp))
        if(rand(r)<.06) r.drops.add(Drop(f.x+6,f.y-4,"coin",1))
        else if(rand(r)<.004) r.drops.add(Drop(f.x-6,f.y,"heal",30))
    }
    private fun damage(r: Run,f: Foe,amount: Double,ev: MutableList<Ev>,kx: Double=0.0,ky: Double=0.0) {
        if(f.hp<=0) return
        val d=rounded(amount).toDouble(); f.hp-=d; r.dmgDealt+=d; f.flash=.12
        if(f.k!="boss"&&f.k!="elite") { f.kx+=kx; f.ky+=ky }
        ev.add(Ev("hit",f.x,f.y-f.r,d)); if(f.hp<=0) kill(r,f,ev)
    }
    private fun hurt(r: Run,amount: Double,ev: MutableList<Ev>) {
        val d=max(1,rounded(amount-pv(r,"armor")*1.2)).toDouble()
        r.hp-=d; r.ifr=.6; ev.add(Ev("hurt",value=d))
        if(r.hp>0) return
        if(r.revives>0) {
            r.revives--; r.hp=maxHp(r)*.5; r.ifr=2.0
            r.foes.forEach { if(it.k!="boss"&&it.k!="elite"&&hypot(it.x-r.x,it.y-r.y)<160) it.hp=0.0 }
            r.foes.removeAll { it.hp<=0 }
            ev.add(Ev("revive"))
        } else { r.hp=0.0; r.phase="dead"; ev.add(Ev("dead")) }
    }
    fun rollChoices(r: Run): MutableList<Choice> {
        val pool=mutableListOf<Choice>()
        for(w in WEAPONS) { val lv=r.weapons[w]; if(if(lv!=null) lv<5 else r.weapons.size<4) pool.add(Choice("weapon",w)) }
        for(p in PASSIVES) { val lv=r.passives[p]; if(if(lv!=null) lv<5 else r.passives.size<4) pool.add(Choice("passive",p)) }
        val out=mutableListOf<Choice>()
        while(out.size<3&&pool.isNotEmpty()) out.add(pool.removeAt(floor(rand(r)*pool.size).toInt()))
        if(out.size<3) out.add(Choice("heal")); if(out.size<3) out.add(Choice("coins")); return out
    }
    fun choose(r: Run,i: Int): Boolean {
        if(r.phase!="level"||i !in r.choices.indices) return false
        val c=r.choices[i]
        when(c.t) {
            "weapon" -> r.weapons[c.id]=(r.weapons[c.id] ?: 0)+1
            "passive" -> { val before=maxHp(r); r.passives[c.id]=(r.passives[c.id] ?: 0)+1; r.hp+=maxHp(r)-before }
            "heal" -> r.hp=maxHp(r)
            "coins" -> r.coins+=15
        }
        r.pending--
        if(r.pending>0) r.choices=rollChoices(r) else { r.phase="play"; r.choices.clear() }; return true
    }
    private fun levelUp(r: Run,ev: MutableList<Ev>) {
        r.pending++; if(r.phase=="play") { r.phase="level"; r.choices=rollChoices(r) }; ev.add(Ev("level"))
    }
    private fun fire(r: Run,dt: Double,ev: MutableList<Ev>) {
        val m=might(r)
        for(w in WEAPONS) {
            val lv=r.weapons[w] ?: continue; val st=stats(w,lv)
            if(w=="orbit") {
                r.orbitA+=st.spd*dt
                repeat(st.n) { i ->
                    val a=r.orbitA+i*PI*2/st.n; val x=r.x+cos(a)*st.r; val y=r.y+sin(a)*st.r
                    for(f in r.foes) {
                        if(f.hp<=0||(r.orbitHits[f.id] ?: 0.0)>r.t) continue
                        if((f.x-x).pow(2)+(f.y-y).pow(2)<(f.r+9).pow(2)) {
                            r.orbitHits[f.id]=r.t+st.cd; damage(r,f,st.dmg*m,ev,cos(a)*60,sin(a)*60)
                        }
                    }
                }; continue
            }
            r.cds[w]=(r.cds[w] ?: 0.0)-dt; if(r.cds.getValue(w)>0) continue
            val cd=st.cd*haste(r)
            when(w) {
                "bolt" -> {
                    val skip=mutableSetOf<Int>(); var fired=false
                    for(i in 0 until st.n) {
                        val f=nearest(r,r.x,r.y,330.0,skip) ?: break; skip.add(f.id)
                        val a=atan2(f.y-r.y,f.x-r.x)
                        r.shots.add(Shot(r.nextId++,w,r.x,r.y,cos(a)*st.spd,sin(a)*st.spd,st.dmg*m,st.r,1.2,st.pierce)); fired=true
                    }
                    if(fired) { ev.add(Ev("fire",r.x,r.y,kind=w)); r.cds[w]=cd }
                }
                "nova" -> {
                    var any=false
                    for(f in r.foes) { val d=hypot(f.x-r.x,f.y-r.y); if(d<st.r+f.r) {
                        any=true; damage(r,f,st.dmg*m,ev,(f.x-r.x)/(if(d==0.0) 1.0 else d)*260,(f.y-r.y)/(if(d==0.0) 1.0 else d)*260)
                    } }
                    if(any||r.cds.getValue(w)< -1) { ev.add(Ev("fire",r.x,r.y,st.r,w)); r.cds[w]=cd }
                }
                "chain" -> {
                    var cur=nearest(r,r.x,r.y,260.0) ?: continue
                    val pts=mutableListOf(r.x to r.y); val skip=mutableSetOf<Int>()
                    for(i in 0 until st.n) {
                        skip.add(cur.id); pts.add(cur.x to cur.y); damage(r,cur,st.dmg*m,ev)
                        cur=nearest(r,cur.x,cur.y,st.r,skip) ?: break
                    }
                    ev.add(Ev("fire",r.x,r.y,kind=w,points=pts)); r.cds[w]=cd
                }
                "thorns" -> { r.patches.add(Patch(r.x,r.y,st.r,st.dmg*m,st.spd)); r.cds[w]=cd }
                "axe" -> {
                    repeat(st.n) { i -> val side=(if(i%2==1) -1 else 1)*r.face
                        r.shots.add(Shot(r.nextId++,w,r.x,r.y,side*(60+i*30+rand(r)*30),-st.spd,st.dmg*m,st.r,2.2,st.pierce)) }
                    ev.add(Ev("fire",r.x,r.y,kind=w)); r.cds[w]=cd
                }
            }
        }
    }
    fun step(r: Run,dt: Double=TICK,ix: Double=0.0,iy: Double=0.0): List<Ev> {
        val ev=mutableListOf<Ev>(); if(r.phase!="play") return ev
        r.t+=dt; val m=hypot(ix,iy)
        if(m>.01) { val k=min(1.0,m); r.x+=ix/m*k*speed(r)*dt; r.y+=iy/m*k*speed(r)*dt; if(abs(ix)>.1) r.face=if(ix>0) 1 else -1 }
        r.ifr=max(0.0,r.ifr-dt); r.hp=min(maxHp(r),r.hp+pv(r,"vigor")*.25*dt)
        if(!r.boss) {
            r.spawnAcc+=min(12.0,.8+r.t/45+(r.t/240).pow(2))*diff(r)[2]*dt
            while(r.spawnAcc>=1&&r.foes.size<220) { r.spawnAcc--; spawn(r,pickKind(r)) }
            if(floor(r.t/75)>floor((r.t-dt)/75)) repeat(24) { i -> val a=i/24.0*PI*2; spawn(r,"bat",r.x+cos(a)*340,r.y+sin(a)*340) }
            val due=floor(r.t/180).toInt()
            if(due>r.elites&&r.elites<3) { r.elites++; spawn(r,"elite"); ev.add(Ev("elite")) }
            if(r.t>=RUN_TIME) { r.boss=true; spawn(r,"boss"); ev.add(Ev("boss")) }
        } else if(r.foes.size<60) {
            r.spawnAcc+=3*dt; while(r.spawnAcc>=1) { r.spawnAcc--; spawn(r,pickKind(r)) }
        }
        fire(r,dt,ev)
        fun key(x: Int,y: Int)=(x.toLong()+5000)*10007+y+5000
        val grid=HashMap<Long,MutableList<Foe>>()
        for(f in r.foes) grid.getOrPut(key(floor(f.x/28).toInt(),floor(f.y/28).toInt())) { mutableListOf() }.add(f)
        // hurt/revive can remove foes; iterate a snapshot as JS for-of does not restart its old array.
        for(f in r.foes.toList()) {
            if(f.hp<=0) continue; f.flash=max(0.0,f.flash-dt)
            val dx=r.x-f.x; val dy=r.y-f.y; val d=hypot(dx,dy).let { if(it==0.0) 1.0 else it }
            if(d>720&&f.k!="boss"&&f.k!="elite") { val a=rand(r)*PI*2; f.x=r.x+cos(a)*420; f.y=r.y+sin(a)*420; continue }
            var mx=dx/d*f.spd; var my=dy/d*f.spd
            if(f.k=="wisp"&&d<170) { mx= -dy/d*f.spd*.6; my=dx/d*f.spd*.6 }
            var sx=0.0; var sy=0.0; val cx=floor(f.x/28).toInt(); val cy=floor(f.y/28).toInt()
            for(gx in cx-1..cx+1) for(gy in cy-1..cy+1) {
                for(o in grid[key(gx,gy)] ?: emptyList()) {
                    if(o===f) continue; val ox=f.x-o.x; val oy=f.y-o.y; val od=ox*ox+oy*oy; val rr=f.r+o.r
                    if(od<rr*rr&&od>.01) { val q=sqrt(od); sx+=ox/q*(rr-q); sy+=oy/q*(rr-q) }
                }
            }
            f.x+=(mx+f.kx)*dt+sx*.25; f.y+=(my+f.ky)*dt+sy*.25; f.kx*=exp(-dt*8); f.ky*=exp(-dt*8)
            if(f.k=="wisp"||f.k=="boss") {
                f.cd-=dt
                if(f.cd<=0&&d<300) {
                    f.cd=if(f.k=="boss") 1.6 else 2.6; val n=if(f.k=="boss") 10 else 1
                    repeat(n) { i -> val a=atan2(dy,dx)+(if(n>1) i.toDouble()/n*PI*2 else 0.0)
                        r.shots.add(Shot(r.nextId++,"enemy",f.x,f.y,cos(a)*130,sin(a)*130,f.dmg*.7,5.0,4.0,0)) }
                }
            }
            if(d<f.r+11&&r.ifr<=0) hurt(r,f.dmg,ev)
        }
        for(s in r.shots) {
            s.life-=dt; if(s.w=="axe") s.vy+=520*dt; s.x+=s.vx*dt; s.y+=s.vy*dt
            if(s.w=="enemy") {
                if(r.ifr<=0&&(s.x-r.x).pow(2)+(s.y-r.y).pow(2)<(s.r+10).pow(2)) { hurt(r,s.dmg,ev); s.life=0.0 }; continue
            }
            for(f in r.foes) {
                if(f.hp<=0||f.id in s.hit) continue
                if((f.x-s.x).pow(2)+(f.y-s.y).pow(2)<(f.r+s.r).pow(2)) {
                    s.hit.add(f.id); val sp=hypot(s.vx,s.vy).let { if(it==0.0) 1.0 else it }
                    damage(r,f,s.dmg,ev,s.vx/sp*120,s.vy/sp*120)
                    if(s.pierce--<=0) { s.life=0.0; break }
                }
            }
        }
        r.shots.removeAll { it.life<=0 }
        for(p in r.patches) {
            p.life-=dt
            for(f in r.foes) if(f.hp>0&&(f.x-p.x).pow(2)+(f.y-p.y).pow(2)<(p.r+f.r).pow(2)) {
                val amount=p.dps*dt; f.hp-=amount; r.dmgDealt+=amount
                if(rand(r)<.05) ev.add(Ev("hit",f.x,f.y-f.r,rounded(amount*20).toDouble()))
                if(f.hp<=0) kill(r,f,ev)
            }
        }
        r.patches.removeAll { it.life<=0 }; r.foes.removeAll { it.hp<=0 }
        if(r.phase!="play") return ev
        val rc=reach(r)
        for(d in r.drops) {
            val dx=r.x-d.x; val dy=r.y-d.y; val dist=hypot(dx,dy)
            if(dist<rc||d.k=="chest") d.pull=d.pull||dist<rc
            if(!d.pull&&d.k=="xp"&&dist<340&&dist>0) { d.x+=dx/dist*60*dt; d.y+=dy/dist*60*dt }
            if(d.pull) { val sp=max(260.0,600-dist*2); val divisor=if(dist==0.0) 1.0 else dist
                d.x+=dx/divisor*min(dist,sp*dt); d.y+=dy/divisor*min(dist,sp*dt) }
            if(dist<14) {
                val v=d.v; d.v= -1; ev.add(Ev("pick",d.x,d.y,kind=d.k))
                when(d.k) { "xp" -> r.xp+=v; "coin" -> r.coins+=max(1,rounded(v*(1+up(r,"greed")*.1)))
                    "heal" -> r.hp=min(maxHp(r),r.hp+v); "chest" -> levelUp(r,ev) }
            }
        }
        r.drops.removeAll { it.v<0 }
        if(r.drops.size>400) {
            val xp=r.drops.filter { it.k=="xp" }
            // Preserve JavaScript slice(0, xp.length - 300), including its negative-end behavior.
            val end=xp.size-300
            val extra=xp.take(if(end<0) max(0,xp.size+end) else end)
            val sum=extra.sumOf { it.v }; val identity=java.util.IdentityHashMap<Drop,Boolean>()
            extra.forEach { identity[it]=true }; r.drops.removeAll { identity.containsKey(it) }
            if(extra.isNotEmpty()) r.drops.add(extra.first().copy(v=sum))
        }
        while(r.xp>=xpNeed(r.level)) { r.xp-=xpNeed(r.level); r.level++; levelUp(r,ev) }
        return ev
    }
    fun score(r: Run)=r.kills+r.level*40+floor(min(r.t,RUN_TIME)).toInt()*3+(if(r.phase=="won") 4000*(r.map+1) else 0)
    fun bonus(r: Run)=r.kills/25+floor(min(r.t,RUN_TIME)/30).toInt()
    fun settle(m: Meta,r: Run): Boolean {
        if(r.settled||r.phase !in listOf("won","dead")) return false
        m.coins+=r.coins+bonus(r); m.best[r.map]=max(m.best[r.map],score(r))
        if(r.phase=="won") { m.wins[r.map]++; m.unlocked=max(m.unlocked,min(3,r.map+2)) }
        r.settled=true; return true
    }
}
