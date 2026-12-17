package com.example.combatroad.gl

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import com.example.combatroad.game.CombatRoadEngine

class CombatRoadSurfaceView(
    context: Context,
    private val engine: CombatRoadEngine
) : GLSurfaceView(context) {

    val renderer: CombatRoadRenderer

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isDraggingShowcase = false

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 24, 0)
        preserveEGLContextOnPause = true
        renderer = CombatRoadRenderer(engine)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (engine.showcaseMode) {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastTouchX = event.x
                    lastTouchY = event.y
                    isDraggingShowcase = true
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (isDraggingShowcase) {
                        val dx = event.x - lastTouchX
                        val dy = event.y - lastTouchY
                        lastTouchX = event.x
                        lastTouchY = event.y
                        engine.rotateShowcase(-dx * 0.008f, dy * 0.005f)
                        return true
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isDraggingShowcase = false
                }
            }
        } else {
            if (event.actionMasked == MotionEvent.ACTION_DOWN && width > 0 && height > 0) {
                val nx = event.x / width.toFloat()
                val ny = event.y / height.toFloat()
                engine.handleMirrorOrBagTap(nx, ny, 0)
            }
        }
        return super.onTouchEvent(event)
    }

    fun releaseGl() {
        queueEvent {
            renderer.dispose()
        }
    }
}
