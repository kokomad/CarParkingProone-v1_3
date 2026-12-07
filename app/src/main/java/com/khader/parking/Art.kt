package com.khader.parking

import android.graphics.*
import kotlin.random.Random

object Art {
    /** car bitmap geometry: 100 pixels per world unit, car length 4.4 units = 440 px */
    const val BW = 480
    const val BH = 264
    const val BLEN = 440f
    const val PPU = 100f

    private fun mix(a: Int, b: Int, t: Float): Int {
        val r = (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt()
        val g = (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt()
        val bl = (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt()
        return Color.rgb(r, g, bl)
    }

    /** realistic asphalt: grain, worn patches, oil stains, cracks and patched seams. */
    fun asphalt(): Bitmap {
        val n = 256
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val r = Random(7)
        val px = IntArray(n * n)
        for (i in px.indices) {
            val g = 48 + r.nextInt(-9, 10)
            // a few bright aggregate stones
            val stone = if (r.nextInt(70) == 0) 22 else 0
            px[i] = Color.rgb(g + stone, g + stone + 2, g + stone + 7)
        }
        bmp.setPixels(px, 0, n, 0, 0, n, n)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // worn / darker patches
        for (i in 0 until 7) {
            val x = 50f + r.nextFloat() * 156f; val y = 50f + r.nextFloat() * 156f; val rad = 18f + r.nextFloat() * 26f
            p.shader = RadialGradient(x, y, rad, col(0x30000000), col(0x00000000), Shader.TileMode.CLAMP)
            c.drawCircle(x, y, rad, p)
        }
        // oil stains (dark with a faint rainbow rim)
        for (i in 0 until 3) {
            val x = 40f + r.nextFloat() * 176f; val y = 40f + r.nextFloat() * 176f; val rad = 9f + r.nextFloat() * 9f
            p.shader = RadialGradient(x, y, rad, intArrayOf(col(0x66050608), col(0x40080A0E), col(0x00000000)),
                floatArrayOf(0f, 0.7f, 1f), Shader.TileMode.CLAMP)
            c.drawCircle(x, y, rad, p)
        }
        // lighter sun-bleached patches
        for (i in 0 until 4) {
            val x = 30f + r.nextFloat() * 196f; val y = 30f + r.nextFloat() * 196f; val rad = 22f + r.nextFloat() * 20f
            p.shader = RadialGradient(x, y, rad, col(0x12FFFFFF), col(0x00FFFFFF), Shader.TileMode.CLAMP)
            c.drawCircle(x, y, rad, p)
        }
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = 1.2f; p.color = col(0x55101418)
        for (i in 0 until 5) {
            val path = Path()
            var x = 30f + r.nextFloat() * 190f; var y = 30f + r.nextFloat() * 190f
            path.moveTo(x, y)
            for (k in 0 until 5) { x += r.nextFloat() * 22f - 8f; y += r.nextFloat() * 22f - 8f; path.lineTo(x.coerceIn(10f, 246f), y.coerceIn(10f, 246f)) }
            c.drawPath(path, p)
        }
        // tar-filled seam
        p.strokeWidth = 2.2f; p.color = col(0x66050607)
        val seam = Path(); seam.moveTo(0f, 120f)
        var sx = 0f
        while (sx < n) { sx += 16f; seam.lineTo(sx, 120f + (r.nextFloat() - 0.5f) * 5f) }
        c.drawPath(seam, p)
        return bmp
    }

    fun stripes(): Bitmap {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(col(0xFFF2C200))
        val p = Paint(Paint.ANTI_ALIAS_FLAG); p.color = col(0xFF15181D); p.strokeWidth = 14f
        var k = -64
        while (k <= 64) { c.drawLine(k.toFloat(), 0f, (k + 64).toFloat(), 64f, p); k += 32 }
        return bmp
    }

    /** dark carbon-fibre weave used behind the menu (like the attached wallpapers). */
    fun carbon(): Bitmap {
        val n = 32
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val px = IntArray(n * n)
        for (y in 0 until n) for (x in 0 until n) {
            val cell = 8
            val even = ((x / cell) + (y / cell)) % 2 == 0
            val t = ((x % cell) + (y % cell)) / (2f * (cell - 1))
            val k = if (even) t else 1f - t
            val v = (16 + k * 24).toInt()
            px[y * n + x] = Color.rgb(v, v + 1, v + 3)
        }
        bmp.setPixels(px, 0, n, 0, 0, n, n)
        return bmp
    }

    /** Car bitmap (BW x BH, nose to the right). withFront=false leaves out the front tyres so they can steer. */
    fun skin(style: CarStyle, withFront: Boolean = true): Bitmap {
        val bmp = Bitmap.createBitmap(BW, BH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        CarArt.draw(c, style, BW / 2f, BH / 2f, BLEN, 0f, withFront)
        try { bmp.setHasMipMap(true) } catch (e: Throwable) { }
        return bmp
    }

    /** soft blurred ground shadow, same size as a car bitmap. */
    fun shadow(): Bitmap {
        val bmp = Bitmap.createBitmap(BW, BH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = col(0xB0000000)
        p.maskFilter = BlurMaskFilter(13f, BlurMaskFilter.Blur.NORMAL)
        c.drawRoundRect(RectF(BW / 2f - 220f, BH / 2f - 94f, BW / 2f + 220f, BH / 2f + 94f), 76f, 76f, p)
        return bmp
    }
}
