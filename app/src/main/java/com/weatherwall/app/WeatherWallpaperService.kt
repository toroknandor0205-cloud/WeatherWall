package com.weatherwall.app

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder

class WeatherWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = SimpleEngine()

    inner class SimpleEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) handler.postDelayed(this, 1000)
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) handler.post(drawRunnable)
            else handler.removeCallbacks(drawRunnable)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            visible = false
            handler.removeCallbacks(drawRunnable)
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    // Simple placeholder that will be replaced with full scene
                    canvas.drawColor(Color.rgb(40, 30, 25))
                    paint.color = Color.rgb(220, 160, 60)
                    paint.textSize = 48f
                    canvas.drawText("WeatherWall", 80f, 200f, paint)
                    paint.textSize = 32f
                    paint.color = Color.WHITE
                    canvas.drawText("Cozy room + weather", 80f, 280f, paint)
                    canvas.drawText("(full scene coming)", 80f, 340f, paint)
                }
            } finally {
                if (canvas != null) {
                    try { holder.unlockCanvasAndPost(canvas) } catch (_: Exception) {}
                }
            }
        }
    }
}
