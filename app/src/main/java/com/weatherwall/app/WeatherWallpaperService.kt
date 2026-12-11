package com.weatherwall.app

import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import kotlinx.coroutines.*
import kotlin.math.*
import kotlin.random.Random

class WeatherWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = WeatherEngine()

    inner class WeatherEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var width = 0
        private var height = 0

        private var weather = WeatherData()
        private var lastFetch = 0L
        private val fetchInterval = 15 * 60 * 1000L // 15 min

        private val particles = mutableListOf<Particle>()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible) {
                    handler.postDelayed(this, 33) // ~30 fps
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(false)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                fetchWeatherIfNeeded()
                handler.post(drawRunnable)
            } else {
                handler.removeCallbacks(drawRunnable)
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            this.width = width
            this.height = height
            initParticles()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            visible = false
            handler.removeCallbacks(drawRunnable)
            scope.cancel()
        }

        private fun fetchWeatherIfNeeded() {
            val now = System.currentTimeMillis()
            if (now - lastFetch < fetchInterval) return
            lastFetch = now

            scope.launch {
                try {
                    val prefs = getSharedPreferences("weatherwall", Context.MODE_PRIVATE)
                    val city = prefs.getString("city", "") ?: ""
                    val (lat, lon) = if (city.isNotBlank()) {
                        WeatherFetcher.cityToCoords(city)
                    } else {
                        // Default to a reasonable location if no GPS for simplicity
                        40.71 to -74.01
                    }
                    weather = WeatherFetcher.fetch(lat, lon)
                    initParticles()
                } catch (_: Exception) {
                    // keep previous weather
                }
            }
        }

        private fun initParticles() {
            particles.clear()
            val count = when (weather.condition) {
                WeatherData.Condition.RAIN -> 80
                WeatherData.Condition.SNOW -> 60
                else -> 0
            }
            repeat(count) {
                particles.add(Particle(
                    x = Random.nextFloat() * width,
                    y = Random.nextFloat() * height,
                    speed = when (weather.condition) {
                        WeatherData.Condition.RAIN -> 12f + Random.nextFloat() * 18f
                        WeatherData.Condition.SNOW -> 2f + Random.nextFloat() * 4f
                        else -> 0f
                    },
                    size = when (weather.condition) {
                        WeatherData.Condition.RAIN -> 2f + Random.nextFloat() * 3f
                        WeatherData.Condition.SNOW -> 3f + Random.nextFloat() * 5f
                        else -> 0f
                    },
                    drift = Random.nextFloat() * 2f - 1f
                ))
            }
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null && width > 0 && height > 0) {
                    drawScene(canvas)
                }
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: Exception) {}
                }
            }
        }

        private fun drawScene(canvas: Canvas) {
            // Time of day lighting
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val isNight = !weather.isDay || hour < 6 || hour > 20
            val isEvening = !isNight && (hour in 17..19 || hour in 5..7)

            // Background room colors
            val roomColor = when {
                isNight -> Color.rgb(40, 30, 25)
                isEvening -> Color.rgb(80, 50, 35)
                else -> Color.rgb(210, 180, 140)
            }
            canvas.drawColor(roomColor)

            // Floor
            paint.color = if (isNight) Color.rgb(60, 40, 30) else Color.rgb(160, 120, 80)
            canvas.drawRect(0f, height * 0.72f, width.toFloat(), height.toFloat(), paint)

            // Rug
            paint.color = if (isNight) Color.rgb(90, 50, 40) else Color.rgb(140, 80, 60)
            val rugL = width * 0.15f
            val rugT = height * 0.78f
            val rugR = width * 0.85f
            val rugB = height * 0.95f
            canvas.drawRoundRect(rugL, rugT, rugR, rugB, 20f, 20f, paint)

            // Window frame
            val winL = width * 0.35f
            val winT = height * 0.08f
            val winR = width * 0.95f
            val winB = height * 0.62f
            paint.color = Color.rgb(90, 60, 40)
            canvas.drawRect(winL - 12, winT - 12, winR + 12, winB + 12, paint)

            // Window glass / outdoor view
            drawOutdoor(canvas, winL, winT, winR, winB, isNight, isEvening)

            // Wall left of window (bookshelf area)
            paint.color = if (isNight) Color.rgb(55, 40, 30) else Color.rgb(180, 140, 100)
            canvas.drawRect(0f, 0f, winL - 12, height * 0.72f, paint)

            // Simple bookshelf
            drawBookshelf(canvas, isNight)

            // Armchair
            drawChair(canvas, isNight)

            // Cat on chair (simple silhouette)
            drawCat(canvas, isNight)

            // Side table + lamp
            drawLamp(canvas, isNight, isEvening)

            // Particles (rain / snow) in front of everything but clipped to window-ish
            if (weather.condition == WeatherData.Condition.RAIN || weather.condition == WeatherData.Condition.SNOW) {
                drawParticles(canvas)
            }

            // Soft vignette / night overlay
            if (isNight) {
                paint.color = Color.argb(80, 0, 0, 20)
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            }
        }

        private fun drawOutdoor(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, isNight: Boolean, isEvening: Boolean) {
            // Sky
            val skyColor = when {
                isNight -> Color.rgb(15, 20, 40)
                weather.condition == WeatherData.Condition.RAIN || weather.condition == WeatherData.Condition.CLOUDY ->
                    if (isEvening) Color.rgb(70, 70, 90) else Color.rgb(140, 150, 170)
                weather.condition == WeatherData.Condition.SNOW -> Color.rgb(180, 190, 210)
                isEvening -> Color.rgb(255, 140, 80)
                else -> Color.rgb(100, 180, 255)
            }
            paint.color = skyColor
            canvas.drawRect(l, t, r, b, paint)

            // Simple mountains / hills
            paint.color = when {
                isNight -> Color.rgb(30, 40, 50)
                weather.condition == WeatherData.Condition.SNOW -> Color.rgb(220, 230, 240)
                else -> Color.rgb(40, 100, 50)
            }
            val path = Path()
            path.moveTo(l, b)
            path.lineTo(l, b - (b - t) * 0.35f)
            path.lineTo(l + (r - l) * 0.25f, b - (b - t) * 0.55f)
            path.lineTo(l + (r - l) * 0.45f, b - (b - t) * 0.4f)
            path.lineTo(l + (r - l) * 0.7f, b - (b - t) * 0.65f)
            path.lineTo(r, b - (b - t) * 0.45f)
            path.lineTo(r, b)
            path.close()
            canvas.drawPath(path, paint)

            // River / water
            paint.color = if (isNight) Color.rgb(20, 40, 70) else Color.rgb(60, 140, 180)
            canvas.drawRect(l + (r - l) * 0.3f, b - (b - t) * 0.18f, r - 10, b - 5, paint)

            // Sun or moon
            if (weather.condition == WeatherData.Condition.CLEAR) {
                paint.color = if (isNight) Color.rgb(240, 240, 220) else Color.rgb(255, 220, 80)
                val cx = l + (r - l) * 0.75f
                val cy = t + (b - t) * 0.22f
                canvas.drawCircle(cx, cy, (r - l) * 0.07f, paint)
            }

            // Simple tree silhouette in window
            paint.color = if (isNight) Color.rgb(20, 30, 25) else Color.rgb(30, 70, 35)
            val treeX = l + (r - l) * 0.2f
            canvas.drawRect(treeX - 8, b - (b - t) * 0.5f, treeX + 8, b - 5, paint)
            canvas.drawCircle(treeX, b - (b - t) * 0.55f, 45f, paint)
            canvas.drawCircle(treeX - 30, b - (b - t) * 0.48f, 30f, paint)
            canvas.drawCircle(treeX + 30, b - (b - t) * 0.48f, 30f, paint)
        }

        private fun drawBookshelf(canvas: Canvas, isNight: Boolean) {
            val left = 20f
            val top = height * 0.12f
            val shelfW = width * 0.28f
            paint.color = if (isNight) Color.rgb(50, 35, 25) else Color.rgb(120, 80, 50)
            canvas.drawRect(left, top, left + shelfW, height * 0.65f, paint)

            // Books
            val colors = intArrayOf(
                Color.rgb(180, 60, 50), Color.rgb(50, 90, 140), Color.rgb(200, 160, 60),
                Color.rgb(70, 120, 70), Color.rgb(140, 70, 120)
            )
            var y = top + 20
            var i = 0
            while (y < height * 0.6f) {
                paint.color = colors[i % colors.size]
                val h = 18f + (i % 5) * 4f
                canvas.drawRect(left + 10, y, left + shelfW - 10, y + h, paint)
                y += h + 6
                i++
            }
        }

        private fun drawChair(canvas: Canvas, isNight: Boolean) {
            val cx = width * 0.22f
            val cy = height * 0.68f
            paint.color = if (isNight) Color.rgb(140, 90, 40) else Color.rgb(220, 160, 60)
            // Seat
            canvas.drawRoundRect(cx - 70, cy - 30, cx + 90, cy + 50, 25f, 25f, paint)
            // Back
            canvas.drawRoundRect(cx - 70, cy - 110, cx + 20, cy - 20, 20f, 20f, paint)
        }

        private fun drawCat(canvas: Canvas, isNight: Boolean) {
            val cx = width * 0.25f
            val cy = height * 0.66f
            paint.color = if (isNight) Color.rgb(60, 60, 65) else Color.rgb(80, 80, 85)
            // Body curled
            canvas.drawOval(cx - 35, cy - 15, cx + 45, cy + 25, paint)
            // Head
            canvas.drawCircle(cx + 40, cy - 5, 22f, paint)
            // Ears
            val path = Path()
            path.moveTo(cx + 28, cy - 20)
            path.lineTo(cx + 22, cy - 38)
            path.lineTo(cx + 40, cy - 22)
            path.close()
            canvas.drawPath(path, paint)
            path.reset()
            path.moveTo(cx + 48, cy - 18)
            path.lineTo(cx + 55, cy - 36)
            path.lineTo(cx + 58, cy - 15)
            path.close()
            canvas.drawPath(path, paint)
            // Closed eyes (sleeping)
            paint.color = Color.rgb(30, 30, 35)
            paint.strokeWidth = 2.5f
            paint.style = Paint.Style.STROKE
            canvas.drawLine(cx + 32, cy - 8, cx + 42, cy - 6, paint)
            canvas.drawLine(cx + 48, cy - 6, cx + 56, cy - 8, paint)
            paint.style = Paint.Style.FILL
        }

        private fun drawLamp(canvas: Canvas, isNight: Boolean, isEvening: Boolean) {
            val lx = width * 0.55f
            val ly = height * 0.58f
            // Table
            paint.color = if (isNight) Color.rgb(70, 50, 35) else Color.rgb(140, 100, 60)
            canvas.drawRect(lx - 40, ly + 40, lx + 50, ly + 55, paint)
            // Lamp base
            canvas.drawRect(lx - 8, ly - 10, lx + 8, ly + 42, paint)
            // Shade
            paint.color = if (isNight || isEvening) Color.rgb(255, 200, 120) else Color.rgb(240, 220, 180)
            val path = Path()
            path.moveTo(lx - 35, ly - 10)
            path.lineTo(lx - 25, ly - 55)
            path.lineTo(lx + 25, ly - 55)
            path.lineTo(lx + 35, ly - 10)
            path.close()
            canvas.drawPath(path, paint)
            // Glow when dark
            if (isNight || isEvening) {
                paint.color = Color.argb(60, 255, 200, 100)
                canvas.drawCircle(lx, ly - 30, 80f, paint)
            }
        }

        private fun drawParticles(canvas: Canvas) {
            val isSnow = weather.condition == WeatherData.Condition.SNOW
            paint.color = if (isSnow) Color.WHITE else Color.argb(180, 180, 200, 255)
            for (p in particles) {
                p.y += p.speed
                p.x += p.drift
                if (p.y > height) {
                    p.y = -10f
                    p.x = Random.nextFloat() * width
                }
                if (p.x < 0) p.x = width.toFloat()
                if (p.x > width) p.x = 0f

                if (isSnow) {
                    canvas.drawCircle(p.x, p.y, p.size, paint)
                } else {
                    // rain streak
                    canvas.drawLine(p.x, p.y, p.x + p.drift * 2, p.y + p.size * 3, paint)
                }
            }
        }
    }

    private data class Particle(
        var x: Float,
        var y: Float,
        val speed: Float,
        val size: Float,
        val drift: Float
    )
}
