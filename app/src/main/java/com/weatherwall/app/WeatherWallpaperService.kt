package com.weatherwall.app

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder

class WeatherWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = EngineImpl()

    inner class EngineImpl : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 64f
        }

        private val drawer = object : Runnable {
            override fun run() {
                draw()
                if (visible) handler.postDelayed(this, 2000)
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) handler.post(drawer) else handler.removeCallbacks(drawer)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            visible = false
            handler.removeCallbacks(drawer)
        }

        private fun draw() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    canvas.drawColor(Color.rgb(30, 25, 20))
                    canvas.drawText("WeatherWall", 100f, 300f, paint)
                    paint.textSize = 40f
                    canvas.drawText("Live wallpaper ready", 100f, 380f, paint)
                }
            } finally {
                if (canvas != null) {
                    try { holder.unlockCanvasAndPost(canvas) } catch (_: Exception) {}
                }
            }
        }
    }
}
