package com.jchua.thornveil

import com.badlogic.gdx.graphics.g2d.BitmapFont

interface Platform {
    fun font(): BitmapFont
    fun vibrate()
}
