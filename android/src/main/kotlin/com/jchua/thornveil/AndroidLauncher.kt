package com.jchua.thornveil

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.AtomicFile
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.TextureRegion
import java.io.ByteArrayOutputStream
import java.io.File

class AndroidLauncher : AndroidApplication(), Platform {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val primary=AtomicFile(File(filesDir,"journey.bin"))
        val previous=AtomicFile(File(filesDir,"journey.previous"))
        fun read(file: AtomicFile): ByteArray? = if(file.baseFile.exists()||File(file.baseFile.path+".bak").exists()) file.readFully() else null
        fun write(file: AtomicFile,bytes: ByteArray) {
            val output=file.startWrite()
            try { output.write(bytes); file.finishWrite(output) }
            catch(e: Exception) { file.failWrite(output); throw e }
        }
        val storage=object : Storage {
            override fun read()=read(primary)
            override fun readBackup()=read(previous)
            override fun commit(bytes: ByteArray) {
                val old=read(primary)
                if(old!=null) {
                    // Never replace a healthy backup with a corrupt primary.
                    val valid=try { SaveStore.decode(old); true } catch(_: Exception) { false }
                    if(valid) write(previous,old)
                }
                write(primary,bytes)
            }
        }
        initialize(ThornveilGame(this,storage),AndroidApplicationConfiguration().apply {
            useGL30=false; useAccelerometer=false; useCompass=false; useGyroscope=false
            useImmersiveMode=false; numSamples=0
        })
    }
    override fun vibrate() {
        val vibrator=getSystemService(VIBRATOR_SERVICE) as Vibrator
        if(Build.VERSION.SDK_INT>=26) vibrator.vibrate(VibrationEffect.createOneShot(24,VibrationEffect.DEFAULT_AMPLITUDE))
        else @Suppress("DEPRECATION") vibrator.vibrate(24)
    }
    /** Rasterize Android's system font including CJK; no unlicensed font is bundled. */
    override fun font(): BitmapFont {
        val chars=Words.allCharacters(); val cell=48; val cols=21; val rows=(chars.length+cols-1)/cols
        val bitmap=Bitmap.createBitmap(cols*cell,rows*cell,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(bitmap)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=Color.WHITE; textSize=32f; typeface=Typeface.create("sans-serif",Typeface.NORMAL) }
        val data=BitmapFont.BitmapFontData().apply { lineHeight=40f; capHeight=32f; xHeight=24f; ascent=0f; descent= -8f; down= -40f; spaceXadvance=12f }
        chars.forEachIndexed { i,c ->
            val x=i%cols*cell; val y=i/cols*cell
            canvas.drawText(c.toString(),x+2f,y+35f,paint)
            val glyph=BitmapFont.Glyph().apply {
                id=c.code; srcX=x; srcY=y; width=cell; height=cell; xoffset= -2; yoffset= -39
                xadvance=paint.measureText(c.toString()).toInt().coerceAtLeast(8)
            }
            data.setGlyph(c.code,glyph)
        }
        val output=ByteArrayOutputStream(); bitmap.compress(Bitmap.CompressFormat.PNG,100,output); bitmap.recycle()
        val fontFile=File(cacheDir,"thornveil-system-font.png").apply { writeBytes(output.toByteArray()) }
        val texture=Texture(com.badlogic.gdx.files.FileHandle(fontFile))
        texture.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear)
        return BitmapFont(data,TextureRegion(texture),false).apply { setOwnsTexture(true) }
    }
}
