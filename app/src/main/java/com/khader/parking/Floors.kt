package com.khader.parking

import android.graphics.*
import kotlin.math.*
import kotlin.random.Random

/**
 * Arena floors drawn procedurally, inspired by the attached wallpapers.
 * id 0 is the classic asphalt (drawn by GameView itself); 1..19 are built here as one bitmap per level.
 */
object Floors {
    const val COUNT = 20
    private const val PPU = 12f
    private const val MAXPX = 900f

    // light floors need dark paint-lines instead of white ones
    private val light = booleanArrayOf(
        false, false, false, false, false, false, false, false, false, false,
        true, true, true, false, false, false, true, true, true, true
    )

    private val accents = intArrayOf(
        col(0xFF9AA0A6), col(0xFFFF1744), col(0xFF2962FF), col(0xFF00E676), col(0xFFD500F9),
        col(0xFFFF1744), col(0xFFFF9100), col(0xFF29B6F6), col(0xFFFFC107), col(0xFF76FF03),
        col(0xFF448AFF), col(0xFF4FC3F7), col(0xFFEF5350), col(0xFFAB47BC), col(0xFFFF6B8A),
        col(0xFFB3E5FC), col(0xFFCE93D8), col(0xFFF48FB1), col(0xFF5C6BC0), col(0xFF81C784)
    )

    fun line(kind: Int): Int = if (light[kind.coerceIn(0, COUNT - 1)]) col(0xCC20262E) else col(0x99FFFFFF)
    fun edge(kind: Int): Int = if (light[kind.coerceIn(0, COUNT - 1)]) col(0xCCB07A00) else col(0xB0D9A21B)
    fun accent(kind: Int): Int = accents[kind.coerceIn(0, COUNT - 1)]

    private fun clamp8(v: Int): Int = if (v < 0) 0 else if (v > 255) 255 else v
    private fun rgb(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or (clamp8(r) shl 16) or (clamp8(g) shl 8) or clamp8(b)

    fun build(kind: Int, w: Float, h: Float): Bitmap {
        var k = PPU
        val big = max(w, h) * k
        if (big > MAXPX) k *= MAXPX / big
        val bw = max(16, (w * k).toInt()); val bh = max(16, (h * k).toInt())
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val r = Random(kind * 977 + (w * 13f).toInt() * 31 + (h * 7f).toInt())
        val W = bw.toFloat(); val H = bh.toFloat()
        when (kind) {
            1 -> redRain(c, W, H, r)
            2 -> neon(c, W, H, col(0xFF05003C), col(0xFF000008), col(0xFF1A1AFF))
            3 -> neon(c, W, H, col(0xFF00E817), col(0xFF000000), col(0xFF00FF1A))
            4 -> neon(c, W, H, col(0xFF2A003F), col(0xFF050006), col(0xFFB400FF))
            5 -> neon(c, W, H, col(0xFFE8001E), col(0xFF000000), col(0xFFFF0A28))
            6 -> lava(c, W, H, r)
            7 -> plaster(bmp, bw, bh, r)
            8 -> gold(bmp, bw, bh, r)
            9 -> greenBar(c, W, H, r)
            10 -> paper(c, W, H, r)
            11 -> blueTexture(bmp, bw, bh, r)
            12 -> birch(c, W, H, r)
            13 -> crystal(bmp, c, W, H, r)
            14 -> waves(c, W, H, r)
            15 -> snowRoad(bmp, c, W, H, r)
            16 -> lavender(c, W, H, r)
            17 -> pinkTree(c, W, H, r)
            18 -> inkBlue(c, W, H, r)
            19 -> snowMeadow(c, W, H, r)
            else -> c.drawColor(col(0xFF303338))
        }
        return bmp
    }

    // ------------------------------------------------------------------ helpers
    private fun vgrad(c: Canvas, W: Float, H: Float, colors: IntArray, pos: FloatArray?) {
        val p = Paint()
        p.shader = LinearGradient(0f, 0f, 0f, H, colors, pos, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W, H, p)
    }

    private fun grain(bmp: Bitmap, r: Random, amp: Int) {
        val w = bmp.width; val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val n = r.nextInt(-amp, amp + 1)
            val v = px[i]
            px[i] = rgb(((v shr 16) and 255) + n, ((v shr 8) and 255) + n, (v and 255) + n)
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h)
    }

    private fun wiggle(r: Random, x0: Float, y0: Float, x1: Float, y1: Float, steps: Int, amp: Float): Path {
        val path = Path()
        path.moveTo(x0, y0)
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            path.lineTo(x0 + (x1 - x0) * t + (r.nextFloat() - 0.5f) * amp, y0 + (y1 - y0) * t + (r.nextFloat() - 0.5f) * amp)
        }
        return path
    }

    // ------------------------------------------------------------------ 1 : red streaks falling on black
    private fun redRain(c: Canvas, W: Float, H: Float, r: Random) {
        c.drawColor(col(0xFF040405))
        val p = Paint()
        val n = (W / 3.0f).toInt()
        for (i in 0 until n) {
            val x = r.nextFloat() * W
            val wd = 1.2f + r.nextFloat() * 3.4f
            val len = H * (0.25f + r.nextFloat() * 0.6f)
            val a = if (r.nextInt(3) == 0) col(0xFFFF2A2A) else col(0xFFD60000)
            p.shader = LinearGradient(0f, 0f, 0f, len, a, withA(a, 0), Shader.TileMode.CLAMP)
            c.drawRect(x, 0f, x + wd, len, p)
        }
    }

    // ------------------------------------------------------------------ 2..5 : triple neon stripes
    private fun neon(c: Canvas, W: Float, H: Float, edge: Int, mid: Int, glow: Int) {
        vgrad(c, W, H, intArrayOf(edge, mid, edge), floatArrayOf(0f, 0.5f, 1f))
        val bw = (W * 0.04f).coerceIn(14f, 26f)
        val x0 = W / 2f - 3.5f * bw
        val p = Paint()
        p.color = col(0xFF000000)
        var i = 0
        while (i < 7) { c.drawRect(x0 + i * bw, 0f, x0 + (i + 1) * bw, H, p); i += 2 }
        p.shader = LinearGradient(0f, 0f, 0f, H, intArrayOf(withA(glow, 0), glow, withA(glow, 0)),
            floatArrayOf(0.12f, 0.5f, 0.88f), Shader.TileMode.CLAMP)
        i = 1
        while (i < 7) { c.drawRect(x0 + i * bw, 0f, x0 + (i + 1) * bw, H, p); i += 2 }
    }

    // ------------------------------------------------------------------ 6 : molten lava band on black
    private fun lava(c: Canvas, W: Float, H: Float, r: Random) {
        c.drawColor(col(0xFF0A0A0B))
        val bx0 = W * 0.09f; val bx1 = W * 0.41f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = col(0xFFE85D00)
        c.drawRect(bx0, 0f, bx1, H, p)
        val pal = intArrayOf(col(0xFFFFD23F), col(0xFFFF9A00), col(0xFFFF6A00), col(0xFFC93A00), col(0xFF8A2200))
        val cnt = (W * H / 80f).toInt()
        for (i in 0 until cnt) {
            val x = bx0 + r.nextFloat() * (bx1 - bx0); val y = r.nextFloat() * H
            p.color = withA(pal[r.nextInt(pal.size)], 120 + r.nextInt(100))
            c.drawCircle(x, y, 3f + r.nextFloat() * 9f, p)
        }
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 46) {
            val sx = bx0 + r.nextFloat() * (bx1 - bx0); val sy = r.nextFloat() * H
            p.strokeWidth = 2f + r.nextFloat() * 3f
            p.color = withA(col(0xFF5A1700), 110 + r.nextInt(80))
            c.drawPath(wiggle(r, sx, sy, sx + (r.nextFloat() - 0.5f) * 60f, sy + 20f + r.nextFloat() * 60f, 5, 18f), p)
        }
        p.style = Paint.Style.FILL
        for (i in 0 until 170) {
            val right = r.nextBoolean()
            val x = if (right) bx1 + r.nextFloat() * r.nextFloat() * W * 0.14f else bx0 - r.nextFloat() * r.nextFloat() * W * 0.06f
            val y = r.nextFloat() * H
            p.color = withA(pal[r.nextInt(3)], 160 + r.nextInt(90))
            c.drawCircle(x, y, 1.2f + r.nextFloat() * 3.6f, p)
        }
        // dark crust on the left edge of the band
        p.shader = LinearGradient(bx0, 0f, bx0 + 14f, 0f, col(0xAA0A0A0B), col(0x000A0A0B), Shader.TileMode.CLAMP)
        c.drawRect(bx0, 0f, bx0 + 14f, H, p)
    }

    // ------------------------------------------------------------------ 7 : lit blue plaster, black shadow side
    private fun plaster(bmp: Bitmap, W: Int, H: Int, r: Random) {
        val px = IntArray(W * H)
        val edge = FloatArray(H)
        var j = 0f
        val ph = r.nextFloat() * 6f
        for (y in 0 until H) {
            j += (r.nextFloat() - 0.5f) * 3.2f
            j = j.coerceIn(-W * 0.035f, W * 0.035f)
            edge[y] = W * 0.42f + W * 0.05f * sin(y * 0.021f + ph) + W * 0.02f * sin(y * 0.07f) + j
        }
        for (y in 0 until H) {
            for (x in 0 until W) {
                val n = r.nextInt(-14, 15)
                val lump = 0.5f + 0.5f * sin(x * 0.11f + y * 0.05f) * sin(y * 0.13f - x * 0.04f)
                val d = x - edge[y]
                if (d > 0f) {
                    val e = (d / (W * 0.09f)).coerceIn(0f, 1f)
                    val sh = (0.55f + 0.45f * e) * (0.78f + 0.22f * lump)
                    px[y * W + x] = rgb((22 * sh).toInt() + n / 2, (150 * sh).toInt() + n, (205 * sh).toInt() + n)
                } else {
                    val dk = 9 + (6 * lump).toInt()
                    px[y * W + x] = rgb(dk + n / 3, dk + 1 + n / 3, dk + 3 + n / 3)
                }
            }
        }
        bmp.setPixels(px, 0, W, 0, 0, W, H)
    }

    // ------------------------------------------------------------------ 8 : gold foil strip on dark leather
    private fun gold(bmp: Bitmap, W: Int, H: Int, r: Random) {
        val px = IntArray(W * H)
        val x0 = (W * 0.29f).toInt(); val x1 = (W * 0.48f).toInt()
        for (y in 0 until H) {
            val vy = y / H.toFloat()
            val lt = 1f - 0.72f * vy * vy
            for (x in 0 until W) {
                val n = r.nextInt(-12, 13)
                if (x in x0 until x1) {
                    val edgeD = min(x - x0, x1 - 1 - x)
                    val ef = if (edgeD < 3) 0.55f else 1f
                    val g = (0.80f + 0.20f * r.nextFloat()) * lt * ef
                    px[y * W + x] = rgb((226 * g).toInt(), (182 * g).toInt(), (92 * g).toInt())
                } else {
                    val glow = (10f * (1f - abs(x - W * 0.75f) / (W * 0.6f)).coerceAtLeast(0f) * (1f - vy)).toInt()
                    px[y * W + x] = rgb(24 + n / 2 + glow, 26 + n / 2 + glow, 30 + n / 2 + glow)
                }
            }
        }
        bmp.setPixels(px, 0, W, 0, 0, W, H)
    }

    // ------------------------------------------------------------------ 9 : charcoal floor, green gradient bar
    private fun greenBar(c: Canvas, W: Float, H: Float, r: Random) {
        c.drawColor(col(0xFF181818))
        val p = Paint()
        p.shader = LinearGradient(0f, H * 0.1f, 0f, H, col(0x00181818), col(0xFF76D14A), Shader.TileMode.CLAMP)
        c.drawRect(W * 0.415f, H * 0.1f, W * 0.585f, H, p)
    }

    // ------------------------------------------------------------------ 10 : torn white paper over blue
    private fun paper(c: Canvas, W: Float, H: Float, r: Random) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, W, 0f, col(0xFF1E88E5), col(0xFF1262D6), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W, H, p)
        val steps = 48
        val ys = FloatArray(steps + 1); val xs = FloatArray(steps + 1)
        var j = 0f
        for (i in 0..steps) {
            ys[i] = H * i / steps
            j += (r.nextFloat() - 0.5f) * W * 0.03f
            j = j.coerceIn(-W * 0.05f, W * 0.05f)
            xs[i] = W * 0.32f + W * 0.07f * sin(i * 0.33f + 1f) + j
        }
        val path = Path()
        path.moveTo(0f, 0f)
        for (i in 0..steps) path.lineTo(xs[i], ys[i])
        path.lineTo(0f, H); path.close()
        // soft shadow cast on the blue sheet
        p.shader = null; p.color = col(0x55002A80)
        c.save(); c.translate(7f, 3f); c.drawPath(path, p); c.restore()
        p.shader = LinearGradient(0f, 0f, W * 0.4f, 0f, col(0xFFD9DFF5), col(0xFFFFFFFF), Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeJoin = Paint.Join.ROUND
        p.strokeWidth = 5f; p.color = col(0xFFFFFFFF)
        val edgeP = Path()
        edgeP.moveTo(xs[0], ys[0])
        for (i in 1..steps) edgeP.lineTo(xs[i], ys[i])
        c.drawPath(edgeP, p)
        // crumples along the tear
        p.strokeWidth = 1.5f
        for (i in 0 until 40) {
            val k = r.nextInt(steps)
            val x = xs[k] - r.nextFloat() * W * 0.05f; val y = ys[k]
            p.color = if (r.nextBoolean()) col(0x66FFFFFF) else col(0x44A9B6E6)
            c.drawLine(x, y, x - 4f - r.nextFloat() * 12f, y + (r.nextFloat() - 0.3f) * 14f, p)
        }
    }

    // ------------------------------------------------------------------ 11 : embossed blue gradient
    private fun blueTexture(bmp: Bitmap, W: Int, H: Int, r: Random) {
        val rn = IntArray(W * H) { r.nextInt(256) }
        val px = IntArray(W * H)
        for (y in 0 until H) {
            val t = y / H.toFloat()
            val br: Int; val bg: Int; val bb: Int
            if (t < 0.5f) {
                val k = t / 0.5f
                br = (6 + 52 * k).toInt(); bg = (52 + 88 * k).toInt(); bb = (110 + 80 * k).toInt()
            } else {
                val k = (t - 0.5f) / 0.5f
                br = (58 + 132 * k).toInt(); bg = (140 + 65 * k).toInt(); bb = (190 + 30 * k).toInt()
            }
            for (x in 0 until W) {
                val i = y * W + x
                val nb = if (x + 1 < W && y + 1 < H) rn[i + W + 1] else rn[i]
                val e = ((rn[i] - nb) * 0.16f).toInt()
                px[i] = rgb(br + e, bg + e, bb + e)
            }
        }
        bmp.setPixels(px, 0, W, 0, 0, W, H)
    }

    // ------------------------------------------------------------------ 12 : white birches and red leaves under a cloudy sky
    private fun birch(c: Canvas, W: Float, H: Float, r: Random) {
        vgrad(c, W, H, intArrayOf(col(0xFFE9ECF0), col(0xFFC9CED6)), null)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 46) {
            p.color = withA(col(0xFFFFFFFF), 70 + r.nextInt(80))
            c.drawCircle(r.nextFloat() * W, r.nextFloat() * H, 30f + r.nextFloat() * 60f, p)
        }
        val reds = intArrayOf(col(0xFFD8101C), col(0xFFFF2F26), col(0xFFB80C18), col(0xFFFF5A3C))
        val cx = W / 2f; val cy = H / 2f
        for (t in 0 until 11) {
            val ang = t * 6.2832f / 11f + r.nextFloat() * 0.3f
            val ex = cx + cos(ang) * max(W, H) * 0.75f; val ey = cy + sin(ang) * max(W, H) * 0.75f
            val sx = cx + cos(ang) * min(W, H) * 0.18f; val sy = cy + sin(ang) * min(W, H) * 0.18f
            // leaves first, trunks over them
            for (k in 0 until 170) {
                val f = 0.35f + r.nextFloat() * 0.65f
                val x = sx + (ex - sx) * f + (r.nextFloat() - 0.5f) * 70f
                val y = sy + (ey - sy) * f + (r.nextFloat() - 0.5f) * 70f
                p.color = withA(reds[r.nextInt(reds.size)], 200 + r.nextInt(55))
                c.drawCircle(x, y, 2f + r.nextFloat() * 4.5f, p)
            }
            p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.BUTT
            val tw = 16f + r.nextFloat() * 18f
            p.strokeWidth = tw; p.color = col(0xFFF4F4F1)
            c.drawLine(sx, sy, ex, ey, p)
            p.strokeWidth = 3f; p.color = withA(col(0xFFB8BCC4), 200)
            c.drawLine(sx + sin(ang) * tw * 0.35f, sy - cos(ang) * tw * 0.35f, ex + sin(ang) * tw * 0.35f, ey - cos(ang) * tw * 0.35f, p)
            p.color = col(0xFF2A2A2E)
            for (k in 0 until 9) {
                val f = r.nextFloat()
                val mx = sx + (ex - sx) * f; val my = sy + (ey - sy) * f
                p.strokeWidth = 2f + r.nextFloat() * 3f
                val a2 = ang + 1.5708f
                val hl = tw * (0.2f + r.nextFloat() * 0.4f)
                c.drawLine(mx - cos(a2) * hl, my - sin(a2) * hl, mx + cos(a2) * hl, my + sin(a2) * hl, p)
            }
            p.style = Paint.Style.FILL
        }
    }

    // ------------------------------------------------------------------ 13 : black rock with glowing purple veins
    private fun crystal(bmp: Bitmap, c: Canvas, W: Float, H: Float, r: Random) {
        c.drawColor(col(0xFF0D0D10))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 26) {
            p.color = withA(if (r.nextBoolean()) col(0xFF1B1B20) else col(0xFF070709), 190)
            c.drawCircle(r.nextFloat() * W, r.nextFloat() * H, 22f + r.nextFloat() * 52f, p)
        }
        grain(bmp, r, 7)
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        val veins = ArrayList<Path>()
        for (i in 0 until 4) {
            val x0 = W * (0.1f + 0.8f * r.nextFloat())
            veins.add(wiggle(r, x0, -10f, x0 + (r.nextFloat() - 0.5f) * W * 0.5f, H + 10f, 14, 70f))
        }
        p.maskFilter = BlurMaskFilter(14f, BlurMaskFilter.Blur.NORMAL)
        p.strokeWidth = 16f; p.color = withA(col(0xFF7A1FD6), 150)
        for (v in veins) c.drawPath(v, p)
        p.maskFilter = null
        p.strokeWidth = 7f; p.color = col(0xFFB04CFF)
        for (v in veins) c.drawPath(v, p)
        p.strokeWidth = 2.5f; p.color = col(0xFFEBB8FF)
        for (v in veins) c.drawPath(v, p)
        p.style = Paint.Style.FILL
        for (i in 0 until 420) {
            val v = veins[r.nextInt(veins.size)]
            val pm = PathMeasure(v, false)
            val pos = FloatArray(2)
            pm.getPosTan(pm.length * r.nextFloat(), pos, null)
            p.color = if (r.nextInt(3) == 0) col(0xFFFFFFFF) else col(0xFFE066FF)
            c.drawCircle(pos[0] + (r.nextFloat() - 0.5f) * 26f, pos[1] + (r.nextFloat() - 0.5f) * 26f, 0.8f + r.nextFloat() * 1.8f, p)
        }
        for (i in 0 until 60) {
            val x = r.nextFloat() * W; val y = r.nextFloat() * H; val rr = 3f + r.nextFloat() * 7f
            p.color = col(0xFF08060C); c.drawCircle(x, y, rr, p)
            p.color = col(0xCCD9B3FF); c.drawCircle(x + rr * 0.35f, y - rr * 0.35f, rr * 0.28f, p)
        }
    }

    // ------------------------------------------------------------------ 14 : undulating dark / pink lines
    private fun waves(c: Canvas, W: Float, H: Float, r: Random) {
        c.drawColor(col(0xFF121A22))
        val n = 64
        val step = W / n
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE; p.strokeJoin = Paint.Join.ROUND
        val a1 = W * 0.05f
        for (i in 0 until n) {
            val x0 = (i + 0.5f) * step
            val path = Path()
            var y = -10f
            var first = true
            while (y <= H + 10f) {
                val x = x0 + a1 * sin(y * 0.012f + i * 0.05f + 1.3f * sin(x0 * 0.01f)) + a1 * 0.6f * sin(y * 0.031f - i * 0.09f)
                if (first) { path.moveTo(x, y); first = false } else path.lineTo(x, y)
                y += 8f
            }
            p.strokeWidth = step * 0.92f; p.color = col(0xFF1F3445)
            c.drawPath(path, p)
            val t = x0 / W
            p.strokeWidth = step * (0.12f + 0.5f * t * t); p.color = col(0xFFFF5F80)
            c.drawPath(path, p)
        }
    }

    // ------------------------------------------------------------------ 15 : plowed road with snow banks
    private fun snowRoad(bmp: Bitmap, c: Canvas, W: Float, H: Float, r: Random) {
        vgrad(c, W, H, intArrayOf(col(0xFF3C4149), col(0xFF4A4F57), col(0xFF3C4149)), null)
        grain(bmp, r, 9)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // tyre tracks
        p.style = Paint.Style.STROKE; p.color = col(0x22000000)
        for (k in 0 until 3) {
            p.strokeWidth = 9f
            val yy = H * (0.3f + 0.2f * k)
            c.drawPath(wiggle(r, 0f, yy, W, yy + (r.nextFloat() - 0.5f) * 40f, 18, 10f), p)
        }
        p.style = Paint.Style.FILL
        // snow drifts piled along the borders
        for (i in 0 until (W + H).toInt() / 2) {
            val side = r.nextInt(4)
            val depth = r.nextFloat() * r.nextFloat() * H * 0.2f
            val x: Float; val y: Float
            when (side) {
                0 -> { x = r.nextFloat() * W; y = depth }
                1 -> { x = r.nextFloat() * W; y = H - depth }
                2 -> { x = depth; y = r.nextFloat() * H }
                else -> { x = W - depth; y = r.nextFloat() * H }
            }
            p.color = withA(col(0xFFF4F8FC), 150 + r.nextInt(100))
            c.drawCircle(x, y, 5f + r.nextFloat() * 18f, p)
        }
        for (i in 0 until 140) {
            p.color = withA(col(0xFFFFFFFF), 60 + r.nextInt(80))
            c.drawCircle(r.nextFloat() * W, r.nextFloat() * H, 1f + r.nextFloat() * 2f, p)
        }
    }

    // ------------------------------------------------------------------ 16 : pastel impasto landscape
    private fun lavender(c: Canvas, W: Float, H: Float, r: Random) {
        vgrad(c, W, H, intArrayOf(col(0xFFF6D6EA), col(0xFFD7B0E6), col(0xFFA373D2)), floatArrayOf(0f, 0.5f, 1f))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // pale winding river
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
        val river = Path()
        river.moveTo(W * 0.55f, -10f)
        river.cubicTo(W * 0.1f, H * 0.3f, W * 0.9f, H * 0.6f, W * 0.4f, H + 10f)
        p.strokeWidth = W * 0.12f; p.color = withA(col(0xFFFFFFFF), 215)
        c.drawPath(river, p)
        p.strokeWidth = 2.5f; p.color = withA(col(0xFFE9DDF5), 200)
        for (i in 0 until 9) {
            c.save(); c.translate((i - 4) * W * 0.012f, 0f); c.drawPath(river, p); c.restore()
        }
        // thick brush strokes
        val pal = intArrayOf(col(0xFFF4C6E0), col(0xFFC79BE0), col(0xFF8E5CC4), col(0xFFE8D4F4), col(0xFFB48AD9))
        for (i in 0 until (W * H / 380f).toInt()) {
            val x = r.nextFloat() * W; val y = r.nextFloat() * H
            val a = -1.4f + (r.nextFloat() - 0.5f) * 1.2f
            val l = 10f + r.nextFloat() * 24f
            p.strokeWidth = 3f + r.nextFloat() * 5f
            p.color = withA(pal[r.nextInt(pal.size)], 55 + r.nextInt(75))
            c.drawLine(x, y, x + cos(a) * l, y + sin(a) * l, p)
        }
        p.style = Paint.Style.FILL
        for (i in 0 until 70) {
            val x = r.nextFloat() * W; val y = H * (0.45f + 0.55f * r.nextFloat())
            p.color = withA(col(0xFFF2B5D2), 210)
            for (k in 0 until 4) c.drawCircle(x + (r.nextFloat() - 0.5f) * 9f, y + (r.nextFloat() - 0.5f) * 9f, 3f + r.nextFloat() * 3f, p)
            p.color = col(0xFFFFE9A8); c.drawCircle(x, y, 1.6f, p)
        }
    }

    // ------------------------------------------------------------------ 17 : soft pink paper-cut garden
    private fun pinkTree(c: Canvas, W: Float, H: Float, r: Random) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(W * 0.25f, H * 0.2f, max(W, H) * 0.95f,
            intArrayOf(col(0xFFFAD0D4), col(0xFFE4C4CE), col(0xFFB5C0D0)), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W, H, p)
        p.shader = null
        // misty clouds at the bottom
        for (i in 0 until 18) {
            p.color = withA(col(0xFF9FB0C4), 55)
            c.drawCircle(r.nextFloat() * W, H * (0.65f + 0.4f * r.nextFloat()), 40f + r.nextFloat() * 70f, p)
        }
        // winding pale branch
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
        val br = Path(); br.moveTo(-10f, H * 0.82f); br.cubicTo(W * 0.3f, H * 0.6f, W * 0.6f, H * 1.05f, W + 10f, H * 0.72f)
        p.strokeWidth = 16f; p.color = withA(col(0xFFEFEAEA), 210); c.drawPath(br, p)
        p.strokeWidth = 3f; p.color = withA(col(0xFFBFB6BE), 160); c.drawPath(br, p)
        p.style = Paint.Style.FILL
        val shades = intArrayOf(col(0xFFF8A7C0), col(0xFFFBC9D9), col(0xFFE9779F), col(0xFFFFDDE7))
        val lp = Path()
        for (i in 0 until (W * H / 520f).toInt()) {
            val x = r.nextFloat() * W; val y = r.nextFloat() * H
            val s = 7f + r.nextFloat() * 10f
            lp.reset()
            lp.moveTo(0f, -s); lp.quadTo(s * 0.7f, -s * 0.2f, 0f, s); lp.quadTo(-s * 0.7f, -s * 0.2f, 0f, -s)
            c.save(); c.translate(x, y); c.rotate(r.nextFloat() * 360f)
            p.color = withA(shades[r.nextInt(shades.size)], 215)
            c.drawPath(lp, p)
            c.restore()
        }
    }

    // ------------------------------------------------------------------ 18 : misty ink-blue landscape with plum blossoms
    private fun inkBlue(c: Canvas, W: Float, H: Float, r: Random) {
        vgrad(c, W, H, intArrayOf(col(0xFFF7F9FE), col(0xFFDCE4F2)), null)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // far misty cliffs
        for (i in 0 until 4) {
            p.color = withA(col(0xFF7F95C2), 55)
            val cxp = W * (0.45f + 0.15f * r.nextFloat()); val cyp = H * (0.25f + 0.55f * r.nextFloat())
            c.drawOval(cxp - W * 0.12f, cyp - H * 0.12f, cxp + W * 0.12f, cyp + H * 0.12f, p)
        }
        // deep ink water on the right
        val path = Path()
        path.moveTo(W, 0f)
        var j = 0f
        val steps = 40
        for (i in 0..steps) {
            j += (r.nextFloat() - 0.5f) * W * 0.02f
            j = j.coerceIn(-W * 0.05f, W * 0.05f)
            path.lineTo(W * 0.66f + W * 0.05f * sin(i * 0.4f) + j, H * i / steps)
        }
        path.lineTo(W, H); path.close()
        p.color = col(0xFF2B467F); c.drawPath(path, p)
        p.style = Paint.Style.STROKE
        for (i in 0 until 26) {
            val x = W * (0.7f + 0.3f * r.nextFloat()); val y = H * r.nextFloat(); val rr = 20f + r.nextFloat() * 50f
            p.strokeWidth = 2f + r.nextFloat() * 3f
            p.color = if (r.nextBoolean()) col(0x663F63AF) else col(0x66101F4A)
            c.drawArc(x - rr, y - rr, x + rr, y + rr, r.nextFloat() * 360f, 120f + r.nextFloat() * 160f, false, p)
        }
        // dark branches
        p.strokeCap = Paint.Cap.ROUND; p.color = col(0xFF1C1C2A)
        for (i in 0 until 7) {
            val y0 = H * r.nextFloat()
            p.strokeWidth = 2f + r.nextFloat() * 3f
            c.drawPath(wiggle(r, W * 0.95f, y0, W * (0.3f + 0.3f * r.nextFloat()), y0 - H * 0.2f * r.nextFloat(), 8, 26f), p)
        }
        p.style = Paint.Style.FILL
        for (i in 0 until 230) {
            val x = W * (0.45f + 0.55f * r.nextFloat() * r.nextFloat().coerceAtLeast(0.2f)); val y = r.nextFloat() * H
            val rr = 2.5f + r.nextFloat() * 3.5f
            p.color = col(0xFFF6F3F1)
            for (k in 0 until 5) {
                val a = k * 1.2566f
                c.drawCircle(x + cos(a) * rr, y + sin(a) * rr, rr * 0.8f, p)
            }
            p.color = col(0xFFE8603C); c.drawCircle(x, y, rr * 0.55f, p)
        }
    }

    // ------------------------------------------------------------------ 19 : snowy meadow with green mounds
    private fun snowMeadow(c: Canvas, W: Float, H: Float, r: Random) {
        vgrad(c, W, H, intArrayOf(col(0xFFE8F1FA), col(0xFFF8FBFF), col(0xFFDCE8F4)), floatArrayOf(0f, 0.5f, 1f))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val n = (W * H / 5200f).toInt().coerceAtLeast(30)
        for (i in 0 until n) {
            val x = r.nextFloat() * W; val y = r.nextFloat() * H
            val rx = 16f + r.nextFloat() * 30f; val ry = rx * 0.6f
            p.shader = RadialGradient(x, y - ry * 0.3f, rx, col(0xFF72C84F), col(0xFF2E7D32), Shader.TileMode.CLAMP)
            c.drawOval(x - rx, y - ry, x + rx, y + ry, p)
            p.shader = null
            p.color = withA(col(0xFFFFFFFF), 215)
            c.drawOval(x - rx * 0.7f, y - ry * 1.0f, x + rx * 0.45f, y - ry * 0.15f, p)
            p.color = withA(col(0xFFBFD0E4), 90)
            c.drawOval(x - rx * 0.9f, y + ry * 0.5f, x + rx * 1.1f, y + ry * 1.1f, p)
        }
        p.color = withA(col(0xFFA7B8CE), 110)
        for (i in 0 until 60) {
            val t = i / 60f
            c.drawOval(W * (0.2f + 0.6f * t) + 10f * sin(t * 9f) - 3f, H * t - 2f, W * (0.2f + 0.6f * t) + 10f * sin(t * 9f) + 3f, H * t + 2f, p)
        }
        for (i in 0 until 120) {
            p.color = withA(col(0xFFFFFFFF), 130)
            c.drawCircle(r.nextFloat() * W, r.nextFloat() * H, 1f + r.nextFloat() * 1.8f, p)
        }
    }
}
