package com.jchua.thornveil

import com.badlogic.gdx.*
import com.badlogic.gdx.graphics.*
import com.badlogic.gdx.graphics.g2d.*
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.viewport.FitViewport
import kotlin.math.*

class ThornveilGame(private val platform: Platform,storage: Storage) : ApplicationAdapter() {
    private val saves=SaveStore(storage)
    private lateinit var data: SaveData
    private lateinit var batch: SpriteBatch
    private lateinit var font: BitmapFont
    private lateinit var white: Texture
    private lateinit var disc: Texture
    private lateinit var witch: Texture
    private lateinit var enemies: Texture
    private lateinit var portrait: Texture
    private lateinit var terrain: Texture
    private lateinit var actions: Texture
    private lateinit var expressions: Texture
    private val managedPixmaps=mutableListOf<Pixmap>()
    private val sounds=mutableMapOf<String,com.badlogic.gdx.audio.Sound>()
    private var lastSound=0f
    private val camera=OrthographicCamera()
    private val viewport=FitViewport(360f,640f,camera)
    private val buttons=mutableListOf<Button>()
    private val effects=mutableListOf<Effect>()
    private var screen="menu"
    private var run: Run?=null
    private var difficulty="normal"
    private var map=0
    private var paused=false
    private var confirmNew=false
    private var acc=0.0
    private var clock=0f
    private var saveTimer=0.0
    private var finger= -1
    private var ax=0f; private var ay=0f; private var tx=0f; private var ty=0f
    private var ix=0.0; private var iy=0.0
    private var facing=0
    private var message=""
    private var messageTime=0f
    private var frameTimer=0f
    private var frames=0
    private var frameStartNanos=0L
    private var measuredFps=0
    private var hurtTime= -10f
    private var deadTime= -10f
    private val ink=Color.valueOf("101321")
    private val gold=Color.valueOf("DCCB9E")
    private val teal=Color.valueOf("9DE1D0")
    private val muted=Color.valueOf("A5ABC4")
    private val weaponColors=mapOf("bolt" to "82E3E5","orbit" to "9FE4AF","nova" to "D4B0F5","chain" to "F5DA8C","thorns" to "71BF90","axe" to "F0ACAC","enemy" to "F77391")
    private data class Button(val x: Float,val y: Float,val w: Float,val h: Float,val action: () -> Unit)
    private data class Effect(val kind: String,val x: Double,val y: Double,val amount: Double,val color: String,
        var life: Float,val maxLife: Float,val points: List<Pair<Double,Double>> = emptyList())
    private fun s(key: String)= (if(data.settings.english) Words.en else Words.zh)[key] ?: key
    private fun save() {
        saves.save(data); saveTimer=0.0
        if(screen=="battle") run?.let { Gdx.app.log("Thornveil","snapshot phase=${it.phase} t=${it.t} foes=${it.foes.size} boss=${it.boss} pending=${it.pending} settled=${it.settled}") }
    }
    override fun create() {
        data=saves.load(); difficulty=data.runs.keys.firstOrNull() ?: "normal"
        batch=SpriteBatch(); font=platform.font()
        val pixel=Pixmap(1,1,Pixmap.Format.RGBA8888); pixel.setColor(Color.WHITE); pixel.fill(); white=managedTexture(pixel)
        val p=Pixmap(64,64,Pixmap.Format.RGBA8888); p.setColor(Color.WHITE); p.fillCircle(32,32,30); disc=managedTexture(p)
        witch=texture("art/witch-clean.png"); enemies=texture("art/enemies.png"); portrait=texture("art/portrait.png"); terrain=texture("art/terrain.png")
        val actionSource=Pixmap(Gdx.files.internal("art/actions.png"))
        val actionPixels=Pixmap(1536,512,Pixmap.Format.RGBA8888)
        actionPixels.drawPixmap(actionSource,0,0,actionSource.width,actionSource.height,0,0,1536,512)
        actionSource.dispose(); actions=managedTexture(actionPixels)
        actions.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear)
        expressions=texture("art/expressions.png")
        listOf("shot","hit","pickup").forEach { sounds[it]=Gdx.audio.newSound(Gdx.files.internal("audio/$it.wav")) }
        camera.position.set(180f,320f,0f); camera.update()
        Gdx.input.setCatchKey(Input.Keys.BACK,true)
        Gdx.input.inputProcessor=object : InputAdapter() {
            override fun touchDown(screenX: Int,screenY: Int,pointer: Int,button: Int): Boolean {
                val point=point(screenX,screenY) ?: return false
                val x=point.first; val y=point.second
                buttons.lastOrNull { x>=it.x&&x<=it.x+it.w&&y>=it.y&&y<=it.y+it.h }?.let { it.action(); return true }
                if(screen=="battle"&&!paused&&run?.phase=="play"&&finger<0) { finger=pointer; ax=x; ay=y; tx=x; ty=y; return true }
                return false
            }
            override fun touchDragged(screenX: Int,screenY: Int,pointer: Int): Boolean {
                if(pointer!=finger) return false
                val point=point(screenX,screenY)
                if(point==null) { release(); return true }
                tx=point.first; ty=point.second
                val dx=(tx-ax).toDouble(); val dy=(ty-ay).toDouble(); val d=hypot(dx,dy)
                ix=if(d>0) dx/max(36.0,d) else 0.0; iy=if(d>0) dy/max(36.0,d) else 0.0
                if(d>4) facing=if(abs(dx)>abs(dy)) 2 else if(dy<0) 1 else 0
                return true
            }
            override fun touchUp(screenX: Int,screenY: Int,pointer: Int,button: Int): Boolean { if(pointer==finger) release(); return true }
            override fun touchCancelled(screenX: Int,screenY: Int,pointer: Int,button: Int): Boolean { if(pointer==finger) release(); return true }
            override fun keyDown(keycode: Int): Boolean {
                if(keycode==Input.Keys.BACK||keycode==Input.Keys.ESCAPE) {
                    release(); when(screen) {
                        "battle" -> { paused=true; save() }
                        "settings" -> screen=if(run!=null) "battle" else "menu"
                        else -> { screen="menu"; run=null; confirmNew=false }
                    }; return true
                }; return false
            }
        }
        if(saves.recovered) toast("recovered")
        Gdx.app.log("Thornveil","ready API23 GLES2; save version 1 recovered=${saves.recovered} loadIssue=${saves.loadIssue}")
    }
    private fun texture(path: String)=Texture(Gdx.files.internal(path)).apply { setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear) }
    private fun managedTexture(pixmap: Pixmap): Texture {
        managedPixmaps.add(pixmap)
        return Texture(com.badlogic.gdx.graphics.glutils.PixmapTextureData(pixmap,Pixmap.Format.RGBA8888,false,false,true))
    }
    private fun point(x: Int,y: Int): Pair<Float,Float>? {
        val v=viewport.unproject(Vector3(x.toFloat(),y.toFloat(),0f)); val top=640-v.y
        return if(v.x in 0f..360f&&top in 0f..640f) v.x to top else null
    }
    private fun release() { finger= -1; ix=0.0; iy=0.0 }
    override fun resize(width: Int,height: Int) { viewport.update(width,height,true) }
    override fun pause() { release(); paused=true; acc=0.0; frameStartNanos=0; sounds.values.forEach { it.stop() }; if(::data.isInitialized) save() }
    override fun resume() { release(); paused=true; acc=0.0; frameStartNanos=0 }
    override fun render() {
        if(!::data.isInitialized) return
        // Pace complete frame intervals, including EGL swap time; only the GL thread sleeps.
        val remaining=1_000_000_000L/(if(data.settings.low) 30 else 60)-(System.nanoTime()-frameStartNanos)
        if(frameStartNanos!=0L&&remaining>0) {
            try { Thread.sleep(remaining/1_000_000L,(remaining%1_000_000L).toInt()) }
            catch(_: InterruptedException) { Thread.currentThread().interrupt() }
        }
        val now=System.nanoTime()
        val delta=if(frameStartNanos==0L) 0f else ((now-frameStartNanos)/1_000_000_000f).coerceIn(0f,.25f)
        frameStartNanos=now
        clock+=delta; frameTimer+=delta; frames++
        if(frameTimer>=1) { measuredFps=frames; frames=0; frameTimer=0f }
        if(screen=="battle"&&!paused) {
            val r=run
            if(r!=null&&r.phase=="play") {
                acc+=delta
                while(acc>=TICK&&r.phase=="play") {
                    handle(Simulation.step(r,TICK,ix,iy)); acc-=TICK; saveTimer+=TICK
                }
                if(r.phase!="play") { acc=0.0; release(); save() }
                if(saveTimer>=5) save()
            }
        } else acc=0.0
        if(screen=="battle") run?.let { if(it.phase in listOf("won","dead")&&!it.settled) { Simulation.settle(data.meta,it); save() } }
        effects.forEach { it.life-=delta }; effects.removeAll { it.life<=0 }
        messageTime=max(0f,messageTime-delta)
        Gdx.gl.glClearColor(.035f,.045f,.075f,1f); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        viewport.apply(); batch.projectionMatrix=camera.combined; batch.begin(); buttons.clear()
        when(screen) { "battle" -> battle(); "shop" -> shop(); "settings" -> settings(); else -> menu() }
        if(messageTime>0) { panel(22f,100f,316f,48f); text(s(message),28f,116f,304f,14f,teal,true) }
        if(saves.error) button(s("saveError"),12f,582f,336f,48f) { save() }
        batch.end()
    }
    private fun handle(events: List<Ev>) {
        if(data.settings.sound&&clock-lastSound>.09f) {
            val sound=when { events.any { it.t=="hurt" } -> "hit"; events.any { it.t=="pick" } -> "pickup"; events.any { it.t=="fire" } -> "shot"; else -> null }
            if(sound!=null) { sounds[sound]?.play(.22f); lastSound=clock }
        }
        for(e in events) when(e.t) {
            "fire" -> if(e.kind=="nova"||e.kind=="chain") effects.add(Effect(e.kind,e.x,e.y,e.value,weaponColors[e.kind] ?: "FFFFFF",.32f,.32f,e.points))
            "hit" -> if(!data.settings.low&&effects.size<100) effects.add(Effect("number",e.x,e.y,e.value,"F5E5C7",.5f,.5f))
            "kill" -> if(effects.size<(if(data.settings.low) 25 else 100)) effects.add(Effect("death",e.x,e.y,10.0,"B4ACD4",.3f,.3f))
            "hurt" -> { hurtTime=clock; if(data.settings.haptic) platform.vibrate(); effects.add(Effect("hurt",0.0,0.0,0.0,"F77391",.16f,.16f)) }
            "dead" -> deadTime=clock
            "revive" -> { run?.let { effects.add(Effect("revive",it.x,it.y,100.0,"9DE1D0",1f,1f)) }; toast(e.t); save() }
            "boss","elite" -> { toast(e.t); save() }
            "level" -> release()
        }
    }
    private fun toast(key: String) { message=key; messageTime=2.5f }
    private fun rect(x: Float,y: Float,w: Float,h: Float,color: Color) { batch.color=color; batch.draw(white,x,640-y-h,w,h); batch.color=Color.WHITE }
    private fun panel(x: Float,y: Float,w: Float,h: Float) {
        rect(x,y,w,h,Color(.055f,.065f,.11f,.96f)); rect(x,y,w,1f,Color(.5f,.48f,.62f,.6f))
        rect(x,y+h-1,w,1f,Color(.5f,.48f,.62f,.4f))
    }
    private fun circle(x: Float,y: Float,r: Float,color: Color) { batch.color=color; batch.draw(disc,x-r,640-y-r,r*2,r*2); batch.color=Color.WHITE }
    private fun line(x1: Float,y1: Float,x2: Float,y2: Float,color: Color,width: Float=1.5f) {
        val dx=x2-x1; val dy= -(y2-y1); batch.color=color
        batch.draw(white,x1,640-y1,0f,width/2,hypot(dx,dy),width,1f,1f,atan2(dy,dx)*180f/PI.toFloat(),0,0,1,1,false,false); batch.color=Color.WHITE
    }
    private fun text(value: String,x: Float,y: Float,width: Float=320f,size: Float=16f,color: Color=Color.WHITE,center: Boolean=false) {
        font.data.setScale(size/32); font.color=color
        font.draw(batch,value,x,640-y,width,if(center) Align.center else Align.left,true)
    }
    private fun button(label: String,x: Float,y: Float,w: Float=312f,h: Float=48f,primary: Boolean=false,enabled: Boolean=true,action: () -> Unit) {
        rect(x,y,w,h,if(primary) Color(.65f,.78f,.73f,1f) else Color(.10f,.12f,.19f,.96f))
        rect(x,y,w,1f,if(primary) teal else Color(.4f,.4f,.53f,.6f))
        text(label,x+6,y+(h-17)/2,w-12,17f,if(!enabled) Color(.35f,.38f,.47f,1f) else if(primary) ink else gold,true)
        if(enabled) buttons.add(Button(x,y,w,h,action))
    }
    private fun icon(id: String,x: Float,y: Float,r: Float=12f) {
        val c=Color.valueOf(weaponColors[id] ?: "DCCB9E")
        circle(x,y,r,Color(c.r,c.g,c.b,.15f))
        when(id) {
            "bolt","chain","power","might","haste","speed","swift" -> { line(x+4,y-r*.65f,x-4,y,c); line(x-4,y,x+4,y,c); line(x+4,y,x-4,y+r*.65f,c) }
            "axe" -> { line(x-5,y+7,x+5,y-7,c,3f); line(x-3,y-5,x+7,y-2,c,5f) }
            "thorns","armor","vigor","health","revive" -> { line(x-6,y,x+6,y,c,3f); line(x,y-6,x,y+6,c,3f) }
            else -> { circle(x,y,r*.55f,c); circle(x,y,r*.3f,ink) }
        }
    }
    private fun backdrop() {
        batch.color=Color.WHITE; batch.draw(portrait,0f,100f,360f,540f)
        rect(0f,0f,360f,640f,Color(.035f,.045f,.08f,.25f)); rect(0f,400f,360f,240f,Color(.035f,.045f,.08f,.85f))
    }
    private fun menu() {
        backdrop()
        text("THORNVEIL",24f,48f,320f,28f,gold)
        text(s("title"),25f,91f,310f,22f,Color.WHITE)
        text(s("subtitle"),26f,125f,300f,10f,muted)
        text("${s("coins")}  ${data.meta.coins}",24f,159f,280f,14f,teal)
        val diffs=listOf("easy","normal","hard")
        diffs.forEachIndexed { i,d -> button(s(d),24f+i*106,306f,100f,48f,d==difficulty) { difficulty=d; confirmNew=false } }
        button("<",24f,365f,48f,48f) { map=(map+2)%3; confirmNew=false }
        text(s("map$map"),78f,367f,204f,19f,gold,true)
        text(if(map<data.meta.unlocked) "${s("best")} ${data.meta.best[map]}" else s("locked"),76f,393f,208f,11f,muted,true)
        button(">",288f,365f,48f,48f) { map=(map+1)%3; confirmNew=false }
        val current=data.runs[difficulty]
        val active=current!=null&&current.phase in listOf("play","level")
        if(confirmNew) {
            text(s("replace"),24f,430f,312f,15f,gold,true)
            button(s("cancel"),24f,462f,150f,48f) { confirmNew=false }
            button(s("confirm"),186f,462f,150f,48f,true) { begin() }
        } else {
            button(if(active) s("continue") else s("start"),24f,428f,312f,52f,true,active||map<data.meta.unlocked) {
                if(active) { run=current; screen="battle"; paused=true; acc=0.0; release(); Gdx.app.log("Thornveil","restored phase=${current!!.phase} t=${current.t} foes=${current.foes.size} boss=${current.boss}") } else begin()
            }
            if(active) button(s("new"),24f,488f,312f,44f,enabled=map<data.meta.unlocked) { confirmNew=true }
        }
        val y=if(active||confirmNew) 544f else 496f
        button(s("shop"),24f,y,150f,48f) { screen="shop" }
        button(s("settings"),186f,y,150f,48f) { screen="settings"; run=null }
        text(s("offline"),16f,614f,328f,11f,muted,true)
    }
    private fun begin() {
        if(map>=data.meta.unlocked) return
        val r=Simulation.create(System.nanoTime().toInt(),difficulty,map,data.meta)
        data.runs[difficulty]=r; run=r; paused=false; screen="battle"; confirmNew=false; effects.clear(); release(); acc=0.0; save()
        Gdx.app.log("Thornveil","begin $difficulty map=$map run=${r.runId}")
    }
    private fun shop() {
        rect(0f,0f,360f,640f,ink); text(s("shop"),24f,28f,312f,26f,gold)
        text("${s("coins")}  ${data.meta.coins}",24f,66f,312f,16f,teal)
        METAS.forEachIndexed { i,id ->
            val y=105f+i*73; panel(18f,y,324f,65f); icon(id,43f,y+30,16f)
            val rank=data.meta.ups[id] ?: 0; text("${s(id)}  $rank/${Simulation.metaMax(id)}",68f,y+10,170f,17f,gold)
            text(s(id+"Desc"),68f,y+35,178f,11f,muted)
            val maxed=rank>=Simulation.metaMax(id); val cost=Simulation.metaCost(data.meta,id)
            button(if(maxed) s("max") else "$cost",250f,y+9,82f,48f,enabled=!maxed&&data.meta.coins>=cost) {
                if(Simulation.buyMeta(data.meta,id)) save()
            }
        }
        button(s("back"),24f,566f) { screen="menu" }
    }
    private fun settings() {
        rect(0f,0f,360f,640f,ink); text(s("settings"),24f,35f,312f,28f,gold)
        button(s("language"),24f,108f) { data.settings.english=!data.settings.english; save() }
        button(s(if(data.settings.low) "low" else "high"),24f,171f) { data.settings.low=!data.settings.low; save() }
        button("${s("motion")}  ${s(if(data.settings.reduced) "on" else "off")}",24f,234f) { data.settings.reduced=!data.settings.reduced; save() }
        button("${s("haptic")}  ${s(if(data.settings.haptic) "on" else "off")}",24f,297f) { data.settings.haptic=!data.settings.haptic; save() }
        button("${s("sound")}  ${s(if(data.settings.sound) "on" else "off")}",24f,360f) { data.settings.sound=!data.settings.sound; if(!data.settings.sound) sounds.values.forEach { it.stop() }; save() }
        text(s("offline"),24f,445f,312f,13f,muted,true)
        text("v0.1.0 · GLES 2.0",24f,480f,312f,12f,muted,true)
        button(s("back"),24f,555f) { screen=if(run!=null) "battle" else "menu" }
    }
    private fun battle() {
        val r=run ?: return
        drawWorld(r)
        rect(0f,0f,360f,76f,Color(.03f,.04f,.07f,.92f))
        rect(0f,0f,360f,5f,Color(.19f,.20f,.28f,1f)); rect(0f,0f,(360.0*r.xp/Simulation.xpNeed(r.level)).toFloat(),5f,teal)
        text("Lv ${r.level}",14f,20f,70f,14f,gold); text(time(r.t),128f,17f,100f,23f,Color.WHITE,true)
        button("II",298f,14f,48f,48f) { paused=true; release(); save() }
        rect(14f,48f,103f,9f,Color(.22f,.13f,.2f,1f)); rect(14f,48f,(103*r.hp/Simulation.maxHp(r)).toFloat().coerceAtLeast(0f),9f,Color.valueOf("BDA2CD"))
        text("${r.hp.toInt()}/${Simulation.maxHp(r).toInt()}",14f,61f,105f,10f,muted)
        text("${s("kills")} ${r.kills}  ·  ${s("coins")} ${r.coins}",132f,49f,160f,11f,muted)
        rect(0f,594f,360f,46f,Color(.035f,.045f,.075f,.9f))
        r.weapons.entries.forEachIndexed { i,e -> icon(e.key,23f+i*40,610f,12f); text("${e.value}",33f+i*40,621f,20f,10f,teal) }
        text("$measuredFps FPS",270f,612f,76f,10f,muted)
        if(r.t<6&&r.phase=="play"&&!paused) text(s("hint"),18f,550f,324f,12f,teal,true)
        if(r.phase=="won"||(r.phase=="dead"&&clock-deadTime>=.8f)) result(r)
        else if(paused) {
            rect(0f,76f,360f,518f,Color(.02f,.025f,.05f,.78f)); text(s("pause"),24f,202f,312f,28f,gold,true)
            text(s("ready"),24f,249f,312f,14f,muted,true)
            button(s("resume"),24f,303f,312f,52f,true) { paused=false; release(); acc=0.0 }
            button(s("settings"),24f,368f) { screen="settings" }
            button(s("menu"),24f,430f) { save(); run=null; screen="menu"; release() }
        } else if(r.phase=="level") choices(r)
    }
    private fun choices(r: Run) {
        rect(0f,76f,360f,518f,Color(.025f,.03f,.06f,.88f)); text(s("level"),20f,151f,320f,25f,gold,true)
        text("Lv ${r.level}",20f,191f,320f,14f,teal,true)
        val top=if(r.choices.size==2) 270f else 230f
        r.choices.forEachIndexed { i,c ->
            val y=top+i*105; panel(20f,y,320f,90f); val id=if(c.t=="coins") "coins" else if(c.t=="heal") "heal" else c.id
            icon(id,47f,y+36,18f); text(s(id),77f,y+14,246f,19f,gold)
            text(s(id+"Desc"),77f,y+44,244f,12f,muted)
            val lv=(if(c.t=="weapon") r.weapons[c.id] else r.passives[c.id]) ?: 0
            if(c.id.isNotEmpty()) text(if(lv==0) s("newItem") else "Lv $lv > ${lv+1}",77f,y+68,244f,10f,teal)
            buttons.add(Button(20f,y,320f,90f) { release(); if(Simulation.choose(r,i)) { acc=0.0; save() } })
        }
    }
    private fun result(r: Run) {
        rect(0f,76f,360f,518f,Color(.025f,.03f,.06f,.91f)); val won=r.phase=="won"
        batch.draw(region(expressions,if(won) 0 else 1,0,2,1),132f,452f,96f,96f)
        text(s(if(won) "won" else "dead"),20f,204f,320f,29f,gold,true)
        text(s(if(won) "wonDesc" else "deadDesc"),20f,250f,320f,15f,muted,true)
        val rows=listOf(s("time") to time(r.t),s("kills") to "${r.kills}",s("score") to "${Simulation.score(r)}",s("coins") to "+${r.coins+Simulation.bonus(r)}")
        rows.forEachIndexed { i,p -> text(p.first,57f,300f+i*40,170f,16f,muted); text(p.second,220f,300f+i*40,85f,18f,teal) }
        button(s("back"),24f,490f,312f,52f,true) { run=null; screen="menu"; save() }
    }
    private fun time(t: Double)="${t.toInt()/60}:${(t.toInt()%60).toString().padStart(2,'0')}"
    private fun worldX(x: Double,r: Run)=180f+(x-r.x).toFloat()
    private fun worldY(y: Double,r: Run)=330f+(y-r.y).toFloat()
    private fun region(texture: Texture,col: Int,row: Int,cols: Int,rows: Int)=TextureRegion(texture,col*texture.width/cols,row*texture.height/rows,texture.width/cols,texture.height/rows)
    private fun sprite(texture: Texture,col: Int,row: Int,cols: Int,rows: Int,x: Float,y: Float,w: Float,h: Float,flip: Boolean=false,alpha: Float=1f) {
        val reg=region(texture,col,row,cols,rows); if(flip) reg.flip(true,false)
        batch.color=Color(1f,1f,1f,alpha); batch.draw(reg,x-w/2,640-y-h*.12f,w,h); batch.color=Color.WHITE
    }
    private fun drawWorld(r: Run) {
        val tile=128; val cx=floor(r.x/tile).toInt(); val cy=floor(r.y/tile).toInt()
        batch.color=if(r.map==2) Color(.68f,.76f,.86f,1f) else Color(.57f,.62f,.72f,1f)
        for(gx in cx-2..cx+2) for(gy in cy-3..cy+3) {
            val choice=((gx*73856093) xor (gy*19349663)).let { (it and Int.MAX_VALUE)%3 }
            val reg=region(terrain,choice,r.map,3,3)
            batch.draw(reg,worldX(gx*tile.toDouble(),r),640-worldY(gy*tile.toDouble(),r)-tile,tile.toFloat(),tile.toFloat())
        }; batch.color=Color.WHITE
        for(p in r.patches) { val x=worldX(p.x,r); val y=worldY(p.y,r); if(x !in -100f..460f||y !in -100f..740f) continue
            circle(x,y,p.r.toFloat(),Color(.2f,.5f,.35f,.25f))
            repeat(5) { i -> val a=i*PI*2/5; line(x,y,x+cos(a).toFloat()*p.r.toFloat(),y+sin(a).toFloat()*p.r.toFloat(),Color(.4f,.68f,.49f,.7f),2f) }
        }
        for(d in r.drops) {
            val x=worldX(d.x,r); val y=worldY(d.y,r); if(x !in -20f..380f||y !in -20f..660f) continue
            when(d.k) {
                "xp" -> { val c=Color.valueOf("81CEE8"); line(x,y-4,x+3,y,c,3f); line(x,y+4,x-3,y,c,3f) }
                "coin" -> circle(x,y,3.5f,gold)
                "heal" -> { rect(x-4,y-4,8f,8f,Color.valueOf("ECA6B5")); line(x-2,y,x+2,y,Color.WHITE); line(x,y-2,x,y+2,Color.WHITE) }
                "chest" -> { rect(x-7,y-5,14f,11f,gold); rect(x-7,y,14f,2f,ink) }
            }
        }
        val order=r.foes.filter { abs(it.x-r.x)<250&&abs(it.y-r.y)<400 }.sortedBy { it.y }
        // Group shadows, atlas sprites, flashes and bars to avoid a texture flush per enemy.
        for(f in order) circle(worldX(f.x,r),worldY(f.y,r)+4,f.r.toFloat()*.8f,Color(0f,0f,0f,.25f))
        circle(180f,335f,11f,Color(0f,0f,0f,.3f))
        var heroDrawn=false
        for(f in order) { if(!heroDrawn&&f.y>r.y) { hero(r); heroDrawn=true }; foe(r,f) }
        if(!heroDrawn) hero(r)
        for(f in order) if(f.flash>0) circle(worldX(f.x,r),worldY(f.y,r)-10,f.r.toFloat()*.7f,Color(1f,1f,1f,.35f))
        for(f in order) if(f.k=="elite"||f.k=="boss"||f.hp<f.max) {
            val x=worldX(f.x,r); val y=worldY(f.y,r); val size=foeSize(f)
            rect(x-f.r.toFloat(),y-size*.83f,f.r.toFloat()*2,3f,Color(.15f,.1f,.2f,1f))
            rect(x-f.r.toFloat(),y-size*.83f,(f.r*2*f.hp/f.max).toFloat().coerceAtLeast(0f),3f,Color.valueOf("DF9AAB"))
        }
        r.weapons["orbit"]?.let { lv -> val st=Simulation.stats("orbit",lv)
            repeat(st.n) { i -> val a=r.orbitA+i*PI*2/st.n; val x=180+cos(a).toFloat()*st.r.toFloat(); val y=330+sin(a).toFloat()*st.r.toFloat()
                line(x-5,y+7,x+5,y-7,Color.valueOf("A7F1C0"),3f) }
        }
        for(s in r.shots) {
            val x=worldX(s.x,r); val y=worldY(s.y,r); if(x !in -30f..390f||y !in -30f..670f) continue
            val c=Color.valueOf(weaponColors[s.w] ?: "FFFFFF")
            if(s.w=="axe") {
                val a=(r.t*12).toFloat(); line(x-cos(a)*9,y-sin(a)*9,x+cos(a)*9,y+sin(a)*9,c,4f)
                line(x+cos(a)*6-sin(a)*6,y+sin(a)*6+cos(a)*6,x+cos(a)*6+sin(a)*6,y+sin(a)*6-cos(a)*6,c,5f)
            } else { if(!data.settings.low) circle(x,y,s.r.toFloat()*2.4f,Color(c.r,c.g,c.b,.18f)); circle(x,y,s.r.toFloat(),c) }
        }
        for(e in effects) {
            val alpha=(e.life/e.maxLife).coerceIn(0f,1f); val c=Color.valueOf(e.color).also { it.a=alpha }
            val x=worldX(e.x,r); val y=worldY(e.y,r)
            when(e.kind) {
                "nova","revive" -> { val radius=(e.amount*(1-alpha)).toFloat(); if(data.settings.reduced) continue
                    repeat(32) { i -> val a=i*PI*2/32; val b=(i+1)*PI*2/32
                        line(x+cos(a).toFloat()*radius,y+sin(a).toFloat()*radius,x+cos(b).toFloat()*radius,y+sin(b).toFloat()*radius,c,3f) } }
                "chain" -> e.points.zipWithNext().forEach { (a,b) -> line(worldX(a.first,r),worldY(a.second,r),worldX(b.first,r),worldY(b.second,r),c,3f) }
                "number" -> text(e.amount.toInt().toString(),x-12,y-20-(1-alpha)*15,40f,12f,c,true)
                "death" -> if(!data.settings.reduced) { line(x-8*(1-alpha),y-8,x+8*(1-alpha),y+8,c); line(x-8,y+8,x+8,y-8,c) }
                "hurt" -> if(!data.settings.reduced) rect(0f,76f,360f,518f,Color(.8f,.15f,.25f,alpha*.12f))
            }
        }
        if(finger>=0) { circle(ax,ay,36f,Color(.7f,.8f,.9f,.12f)); circle(ax+ix.toFloat()*28,ay+iy.toFloat()*28,12f,Color(.8f,.9f,.95f,.3f)) }
        r.foes.firstOrNull { it.k=="boss" }?.let { boss ->
            panel(35f,91f,290f,32f); rect(43f,111f,274f,5f,Color(.25f,.12f,.2f,1f)); rect(43f,111f,(274*boss.hp/boss.max).toFloat(),5f,Color.valueOf("DC829E"))
            text(s("boss"),43f,95f,274f,11f,gold,true)
        }
    }
    private fun hero(r: Run) {
        val moving=abs(ix)+abs(iy)>.01&&!paused&&r.phase=="play"
        val row=if(moving) facing else 3
        val frame=if(r.phase=="dead") 0 else ((if(moving) r.t*10 else r.t*6).toInt()%6)
        val alpha=if(r.ifr>0&&(clock*14).toInt()%2==0) .45f else 1f
        when {
            r.phase=="dead" -> sprite(actions,((clock-deadTime)*8).toInt().coerceIn(0,5),1,6,2,180f,334f,42f,42f)
            clock-hurtTime<.45f -> sprite(actions,((clock-hurtTime)*13).toInt().coerceIn(0,5),0,6,2,180f,334f,42f,42f,alpha=alpha)
            else -> sprite(witch,frame,row,6,4,180f,334f,42f,42f,facing==2&&ix<0,alpha)
        }
    }
    private fun foe(r: Run,f: Foe) {
        val x=worldX(f.x,r); val y=worldY(f.y,r); val row=listOf("bat","ghoul","brute","wisp","elite","boss").indexOf(f.k)
        val size=foeSize(f)
        sprite(enemies,((r.t*8+f.id).toInt()%4),row,4,6,x,y+4,size,size,f.x>r.x)
    }
    private fun foeSize(f: Foe)=when(f.k) { "boss" -> 92f; "elite" -> 64f; "brute" -> 48f; "bat" -> 34f; else -> 38f }
    override fun dispose() {
        if(::data.isInitialized) save()
        saves.close()
        listOf(white,disc,witch,enemies,portrait,terrain,actions,expressions).forEach { it.dispose() }; font.dispose(); batch.dispose()
        sounds.values.forEach { it.dispose() }
        managedPixmaps.forEach { it.dispose() }
    }
}
