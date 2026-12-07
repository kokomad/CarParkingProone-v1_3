package com.khader.parking

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.hypot
import kotlin.math.min

private fun c(hex: String) = Color.parseColor(hex)

/** ARGB colour from alpha (0..1) and rgb. */
private fun ac(a: Float, r: Int, g: Int, b: Int): Int = Color.argb((a * 255f).toInt().coerceIn(0, 255), r, g, b)

// head-light styles
private const val H_ROUND = 0
private const val H_SLANT = 1
private const val H_QUAD = 2
private const val H_QUADC = 3
private const val H_SQ = 4

// wings
private const val W_NONE = 0
private const val W_DUCK = 1
private const val W_LIP = 2
private const val W_WING = 3
private const val W_TALL = 4
private const val W_TAIL = 5

// hood details
private const val V_NONE = 0
private const val V_TWIN = 1
private const val V_BIG = 2
private const val V_HOOD2 = 3
private const val V_NOSE = 4
private const val V_SCOOP = 5

/**
 * One car "body shape". All numbers are fractions: x of the car length (nose = +0.5),
 * y of the car width. prof = top-edge half-width profile listed rear -> front as (x, halfWidth) pairs.
 */
class Spec(
    val id: Int,
    val ratio: Float,
    val prof: FloatArray,
    val fx: Float, val rx: Float, val wl: Float, val ww: Float,
    val head: Int, val tailBar: Boolean, val wing: Int, val exh: Int,
    val mirX: Float, val mirY: Float, val vent: Int,
    val hood: Float = 0.2f,
    val gh: FloatArray? = null, val roof: FloatArray? = null,
    val grille: FloatArray? = null, val rearGlass: FloatArray? = null, val rearVent: FloatArray? = null,
    val open: Boolean = false,
    val ws: FloatArray? = null, val tub: FloatArray? = null,
    val seatX: Float = 0f, val seatY: Float = 0f, val seatCol: Int = 0, val seatEdge: Int = 0,
    val engine: FloatArray? = null
)

object Specs {
    const val ID_911 = 1
    const val ID_COUPE = 2
    const val ID_GT500 = 3
    const val ID_F488 = 4
    const val ID_REGERA = 5
    const val ID_BOXY = 6
    const val ID_MUSCLE = 7
    const val ID_AVENT = 8
    const val ID_TARGA = 9
    const val ID_SPYDER = 10

    val M911 = Spec(ID_911, 0.435f,
        floatArrayOf(-.5f, .22f, -.475f, .36f, -.42f, .455f, -.30f, .5f, -.12f, .47f, .05f, .452f, .20f, .47f, .33f, .495f, .43f, .44f, .485f, .33f, .5f, .2f),
        .31f, -.285f, .19f, .15f, H_ROUND, true, W_DUCK, 2, .045f, .47f, V_NONE, hood = .165f,
        gh = floatArrayOf(-.40f, .25f, -.33f, .29f, -.06f, .305f, .10f, .30f, .165f, .27f),
        roof = floatArrayOf(-.275f, .20f, -.07f, .255f),
        grille = floatArrayOf(-.43f, -.375f))

    val COUPE = Spec(ID_COUPE, 0.42f,
        floatArrayOf(-.5f, .30f, -.47f, .40f, -.40f, .46f, -.28f, .485f, -.1f, .465f, .08f, .45f, .22f, .46f, .35f, .48f, .45f, .43f, .5f, .33f),
        .31f, -.28f, .19f, .145f, H_SLANT, false, W_LIP, 2, .13f, .40f, V_HOOD2, hood = .22f,
        gh = floatArrayOf(-.36f, .27f, -.28f, .31f, -.10f, .33f, .06f, .325f, .14f, .30f, .22f, .25f),
        roof = floatArrayOf(-.26f, .23f, -.02f, .285f))

    val GT500 = Spec(ID_GT500, 0.415f,
        floatArrayOf(-.5f, .34f, -.47f, .43f, -.40f, .475f, -.27f, .49f, -.1f, .465f, .05f, .45f, .2f, .46f, .34f, .485f, .44f, .45f, .5f, .37f),
        .31f, -.285f, .19f, .145f, H_QUAD, false, W_LIP, 2, .17f, .43f, V_BIG, hood = .27f,
        gh = floatArrayOf(-.39f, .28f, -.30f, .325f, -.15f, .34f, .04f, .335f, .14f, .315f, .27f, .26f),
        roof = floatArrayOf(-.14f, .25f, .10f, .285f))

    val F488 = Spec(ID_F488, 0.44f,
        floatArrayOf(-.5f, .30f, -.47f, .41f, -.40f, .47f, -.25f, .495f, -.05f, .45f, .12f, .43f, .30f, .43f, .43f, .38f, .5f, .26f),
        .30f, -.30f, .2f, .155f, H_SLANT, false, W_NONE, 2, .10f, .45f, V_TWIN, hood = .16f,
        gh = floatArrayOf(-.41f, .26f, -.23f, .30f, -.02f, .31f, .10f, .30f, .16f, .27f),
        roof = floatArrayOf(-.21f, .20f, -.015f, .25f),
        rearGlass = floatArrayOf(-.41f, -.225f))

    val REGERA = Spec(ID_REGERA, 0.435f,
        floatArrayOf(-.5f, .26f, -.47f, .38f, -.38f, .46f, -.26f, .5f, -.10f, .465f, .06f, .43f, .22f, .43f, .36f, .40f, .46f, .32f, .5f, .2f),
        .29f, -.29f, .2f, .155f, H_SLANT, false, W_TAIL, 2, .20f, .40f, V_NONE, hood = .32f,
        gh = floatArrayOf(-.18f, .22f, -.06f, .32f, .10f, .36f, .22f, .34f, .32f, .29f),
        roof = floatArrayOf(-.10f, .06f, .02f, .12f, .22f, .09f),
        rearVent = floatArrayOf(-.30f, -.24f))

    val BOXY = Spec(ID_BOXY, 0.405f,
        floatArrayOf(-.5f, .40f, -.485f, .46f, -.44f, .485f, -.2f, .49f, .1f, .49f, .38f, .49f, .47f, .47f, .5f, .40f),
        .31f, -.30f, .18f, .14f, H_SQ, false, W_TALL, 1, .17f, .47f, V_NONE, hood = .19f,
        gh = floatArrayOf(-.33f, .36f, -.28f, .40f, -.05f, .41f, .12f, .41f, .19f, .38f),
        roof = floatArrayOf(-.26f, .32f, -.04f, .35f, .08f, .35f, .13f, .32f))

    val MUSCLE = Spec(ID_MUSCLE, 0.405f,
        floatArrayOf(-.5f, .39f, -.485f, .45f, -.44f, .48f, -.2f, .49f, .1f, .485f, .35f, .49f, .47f, .47f, .5f, .40f),
        .31f, -.285f, .18f, .14f, H_QUADC, false, W_NONE, 2, .10f, .45f, V_SCOOP, hood = .15f,
        gh = floatArrayOf(-.36f, .30f, -.30f, .35f, -.14f, .375f, .02f, .37f, .09f, .35f, .14f, .31f),
        roof = floatArrayOf(-.27f, .25f, -.16f, .33f, -.02f, .325f, .05f, .27f))

    val AVENT = Spec(ID_AVENT, 0.43f,
        floatArrayOf(-.5f, .30f, -.47f, .42f, -.38f, .495f, -.22f, .49f, -.05f, .43f, .12f, .41f, .30f, .395f, .42f, .33f, .5f, .21f),
        .30f, -.30f, .2f, .15f, H_SLANT, false, W_WING, 2, .30f, .37f, V_NOSE,
        open = true,
        ws = floatArrayOf(.31f, .09f, .29f, .35f), tub = floatArrayOf(-.14f, .09f, .34f),
        seatX = -.02f, seatY = .16f, seatCol = c("#15171b"), seatEdge = c("#e32a2a"),
        engine = floatArrayOf(-.43f, -.14f))

    val TARGA = Spec(ID_TARGA, 0.45f,
        floatArrayOf(-.5f, .26f, -.47f, .38f, -.40f, .46f, -.28f, .5f, -.10f, .465f, .05f, .455f, .20f, .47f, .33f, .49f, .43f, .44f, .485f, .33f, .5f, .2f),
        .31f, -.285f, .19f, .15f, H_ROUND, true, W_DUCK, 2, -.06f, .34f, V_NONE,
        open = true,
        ws = floatArrayOf(.07f, -.12f, .30f, .325f), tub = floatArrayOf(-.40f, -.12f, .325f),
        seatX = -.29f, seatY = .145f, seatCol = c("#c3262f"), seatEdge = c("#8d141c"),
        engine = floatArrayOf(-.5f, -.40f))

    val SPYDER = Spec(ID_SPYDER, 0.43f,
        floatArrayOf(-.5f, .31f, -.47f, .42f, -.38f, .495f, -.2f, .495f, -.02f, .44f, .14f, .415f, .30f, .40f, .42f, .34f, .5f, .22f),
        .30f, -.30f, .2f, .15f, H_SLANT, false, W_NONE, 2, .20f, .37f, V_NOSE,
        open = true,
        ws = floatArrayOf(.20f, .01f, .29f, .35f), tub = floatArrayOf(-.14f, .02f, .34f),
        seatX = -.06f, seatY = .16f, seatCol = c("#1b1d21"), seatEdge = c("#444444"),
        engine = floatArrayOf(-.46f, -.14f))
}

/**
 * 12 cars drawn from the attached top-down photos (shape, colours and stripes).
 * stripeKind: 0 none, 1 twin stripes, 2 tricolour, 3 single. segs = (x0,x1) pairs where stripes run.
 */
enum class CarStyle(
    val title: String,
    val spec: Spec,
    val body: Int,
    val roofCol: Int,
    val stripeKind: Int,
    val stripeCol: Int,
    val gapCol: Int,
    val segs: FloatArray,
    val mirCol: Int,
    val blower: Boolean,
    val unlockLevel: Int
) {
    CRIMSON("Crimson GT", Specs.M911, c("#D3141B"), c("#101114"), 1, c("#101114"), c("#D3141B"),
        floatArrayOf(.165f, .5f, -.275f, -.07f, -.5f, -.42f), c("#D3141B"), false, 1),
    MUSCLE_BLACK("Midnight Muscle", Specs.MUSCLE, c("#0F1013"), c("#0F1013"), 0, 0, 0,
        floatArrayOf(), c("#0F1013"), false, 1),
    BLUE_GT("Blue Stripe", Specs.GT500, c("#1456B8"), c("#1456B8"), 1, c("#F1F4F8"), c("#1456B8"),
        floatArrayOf(.27f, .5f, -.14f, .10f, -.5f, -.40f), c("#1456B8"), false, 2),
    CLASSIC("Classic Sport", Specs.BOXY, c("#F3F3F1"), c("#F3F3F1"), 0, 0, 0,
        floatArrayOf(), c("#F3F3F1"), false, 3),
    ORANGE_HYPER("Orange Hyper", Specs.REGERA, c("#F57C00"), c("#F57C00"), 0, 0, 0,
        floatArrayOf(), c("#F57C00"), false, 4),
    TRICOLORE("Tricolore", Specs.F488, c("#F8C400"), c("#F8C400"), 2, 0, 0,
        floatArrayOf(.16f, .5f, -.21f, -.015f, -.5f, -.41f), c("#F8C400"), false, 5),
    RED_PHANTOM("Red Phantom", Specs.COUPE, c("#E1141B"), c("#0E0F12"), 1, c("#0E0F12"), c("#E1141B"),
        floatArrayOf(.22f, .5f, -.26f, -.02f, -.5f, -.36f), c("#E1141B"), false, 7),
    BLOWER("Blower Black", Specs.MUSCLE, c("#17181C"), c("#17181C"), 0, 0, 0,
        floatArrayOf(), c("#17181C"), true, 9),
    TARGA_ROSSO("Targa Rosso", Specs.TARGA, c("#F2F2F2"), c("#F2F2F2"), 1, c("#CF1F2A"), c("#F2F2F2"),
        floatArrayOf(.07f, .5f, -.5f, -.40f), c("#F2F2F2"), false, 11),
    BLACK_GOLD("Black Gold", Specs.M911, c("#101114"), c("#101114"), 1, c("#F4B400"), c("#101114"),
        floatArrayOf(.165f, .5f, -.275f, -.07f, -.5f, -.42f), c("#F4B400"), false, 13),
    ARCTIC("Arctic Roadster", Specs.AVENT, c("#EDEEF0"), c("#EDEEF0"), 0, 0, 0,
        floatArrayOf(), c("#EDEEF0"), false, 16),
    CANARY("Canary Spyder", Specs.SPYDER, c("#FFD000"), c("#FFD000"), 0, 0, 0,
        floatArrayOf(), c("#FFD000"), false, 19)
}

/**
 * Draws a car seen from above. angleDeg = 0 -> nose points to +X. (cx, cy) = car centre in pixels,
 * len = car length in pixels. Every coordinate below is a fraction of the length / width.
 */
object CarArt {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rf = RectF()
    private var L = 1f
    private var W = 1f

    private fun X(v: Float) = v * L
    private fun Y(v: Float) = v * W

    private fun shade(color: Int, f: Float): Int {
        var r = Color.red(color).toFloat(); var g = Color.green(color).toFloat(); var b = Color.blue(color).toFloat()
        if (f > 1f) { r += (255f - r) * (f - 1f); g += (255f - g) * (f - 1f); b += (255f - b) * (f - 1f) }
        else { r *= f; g *= f; b *= f }
        return Color.rgb(r.toInt().coerceIn(0, 255), g.toInt().coerceIn(0, 255), b.toInt().coerceIn(0, 255))
    }

    private fun lum(color: Int): Float = (0.3f * Color.red(color) + 0.59f * Color.green(color) + 0.11f * Color.blue(color)) / 255f

    // ---------- small drawing helpers ----------
    private fun lg(x0: Float, y0: Float, x1: Float, y1: Float, vararg st: Pair<Float, Int>): Shader {
        val pos = FloatArray(st.size) { st[it].first }
        val col = IntArray(st.size) { st[it].second }
        return LinearGradient(x0, y0, x1, y1, col, pos, Shader.TileMode.CLAMP)
    }

    private fun rg(x: Float, y: Float, r: Float, c0: Int, c1: Int): Shader =
        RadialGradient(x, y, r, c0, c1, Shader.TileMode.CLAMP)

    private fun rr(cv: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, color: Int) {
        p.reset(); p.isAntiAlias = true; p.color = color
        rf.set(min(l, r), min(t, b), maxOf(l, r), maxOf(t, b))
        cv.drawRoundRect(rf, rad, rad, p)
    }

    private fun rrSh(cv: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, sh: Shader) {
        p.reset(); p.isAntiAlias = true; p.shader = sh
        rf.set(min(l, r), min(t, b), maxOf(l, r), maxOf(t, b))
        cv.drawRoundRect(rf, rad, rad, p)
    }

    private fun disc(cv: Canvas, x: Float, y: Float, r: Float, color: Int) {
        p.reset(); p.isAntiAlias = true; p.color = color
        cv.drawCircle(x, y, r, p)
    }

    private fun discSh(cv: Canvas, x: Float, y: Float, r: Float, sh: Shader) {
        p.reset(); p.isAntiAlias = true; p.shader = sh
        cv.drawCircle(x, y, r, p)
    }

    private fun fillP(cv: Canvas, path: Path, color: Int) {
        p.reset(); p.isAntiAlias = true; p.color = color
        cv.drawPath(path, p)
    }

    private fun fillSh(cv: Canvas, path: Path, sh: Shader) {
        p.reset(); p.isAntiAlias = true; p.shader = sh
        cv.drawPath(path, p)
    }

    private fun strokeP(cv: Canvas, path: Path, color: Int, w: Float) {
        p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE
        p.strokeWidth = w; p.color = color; p.strokeJoin = Paint.Join.ROUND
        cv.drawPath(path, p)
    }

    private fun ln(cv: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, color: Int, w: Float) {
        p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE
        p.strokeWidth = w; p.color = color; p.strokeCap = Paint.Cap.ROUND
        cv.drawLine(x0, y0, x1, y1, p)
    }

    private fun strokeRR(cv: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, color: Int, w: Float) {
        p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = w; p.color = color
        rf.set(l, t, r, b)
        cv.drawRoundRect(rf, rad, rad, p)
    }

    // ---------- geometry ----------
    private fun hwAt(prof: FloatArray, x: Float): Float {
        if (x <= prof[0]) return prof[1]
        var i = 2
        while (i < prof.size) {
            if (x <= prof[i]) {
                val t = (x - prof[i - 2]) / (prof[i] - prof[i - 2])
                return prof[i - 1] + (prof[i + 1] - prof[i - 1]) * t
            }
            i += 2
        }
        return prof[prof.size - 1]
    }

    /** top-edge profile (x, halfWidth) pairs -> closed polygon points in pixels, mirrored. */
    private fun pts(arr: FloatArray): FloatArray {
        val n = arr.size / 2
        val o = FloatArray(n * 4)
        for (i in 0 until n) { o[i * 2] = arr[i * 2] * L; o[i * 2 + 1] = -arr[i * 2 + 1] * W }
        for (i in 0 until n) { val j = n - 1 - i; o[(n + i) * 2] = arr[j * 2] * L; o[(n + i) * 2 + 1] = arr[j * 2 + 1] * W }
        return o
    }

    /** closed smooth curve through the midpoints of the polygon (corners become gentle curves). */
    private fun smooth(q: FloatArray): Path {
        val n = q.size / 2
        val path = Path()
        path.moveTo((q[(n - 1) * 2] + q[0]) / 2f, (q[(n - 1) * 2 + 1] + q[1]) / 2f)
        for (i in 0 until n) {
            val j = (i + 1) % n
            path.quadTo(q[i * 2], q[i * 2 + 1], (q[i * 2] + q[j * 2]) / 2f, (q[i * 2 + 1] + q[j * 2 + 1]) / 2f)
        }
        path.close()
        return path
    }

    /** polygon with rounded corners of radius r. */
    private fun roundPoly(q: FloatArray, r: Float): Path {
        val n = q.size / 2
        val path = Path()
        for (i in 0 until n) {
            val a = (i + n - 1) % n; val nx = (i + 1) % n
            val ax = q[a * 2]; val ay = q[a * 2 + 1]
            val bx = q[i * 2]; val by = q[i * 2 + 1]
            val cx = q[nx * 2]; val cy = q[nx * 2 + 1]
            val d1 = hypot(bx - ax, by - ay); val d2 = hypot(cx - bx, cy - by)
            val r1 = min(r, d1 / 2f); val r2 = min(r, d2 / 2f)
            val p1x = bx + (ax - bx) * r1 / d1; val p1y = by + (ay - by) * r1 / d1
            val p2x = bx + (cx - bx) * r2 / d2; val p2y = by + (cy - by) * r2 / d2
            if (i == 0) path.moveTo(p1x, p1y) else path.lineTo(p1x, p1y)
            path.quadTo(bx, by, p2x, p2y)
        }
        path.close()
        return path
    }

    // ---------- main ----------
    /** front tyre geometry in world units for a car of length `len`: [x, y(+/-), tyreLength, tyreWidth]. */
    fun wheelGeom(s: CarStyle, len: Float): FloatArray {
        val m = s.spec
        val w = len * m.ratio
        val ww = m.ww * w
        return floatArrayOf(m.fx * len, hwAt(m.prof, m.fx) * w - ww * .22f, m.wl * len, ww)
    }

    fun draw(cv: Canvas, s: CarStyle, cx: Float, cy: Float, len: Float, angleDeg: Float = 0f, withFront: Boolean = true) {
        val m = s.spec
        L = len; W = len * m.ratio
        cv.save()
        cv.translate(cx, cy)
        cv.rotate(angleDeg)
        val body = s.body

        // wheels (tyres peek out of the arches)
        for (sx in floatArrayOf(m.fx, m.rx)) for (sy in floatArrayOf(-1f, 1f)) {
            if (!withFront && sx == m.fx) continue
            val hw = hwAt(m.prof, sx)
            val wl = m.wl * L; val ww = m.ww * W
            val yc = sy * (hw * W - ww * .22f)
            rr(cv, X(sx) - wl / 2f, yc - ww / 2f, X(sx) + wl / 2f, yc + ww / 2f, ww * .35f, c("#0b0b0d"))
            val t0 = if (sy > 0f) ww * .12f else -ww * .38f
            val t1 = if (sy > 0f) ww * .38f else -ww * .12f
            rr(cv, X(sx) - wl * .42f, yc + t0, X(sx) + wl * .42f, yc + t1, ww * .12f, c("#23262b"))
        }

        // body
        val bp = smooth(pts(m.prof))
        val hiF = if (lum(body) < .2f) 1.55f else 1.18f
        fillSh(cv, bp, lg(0f, -W / 2f, 0f, W / 2f,
            0f to shade(body, .62f), .18f to shade(body, .95f), .40f to shade(body, hiF),
            .58f to shade(body, 1f + (hiF - 1f) * .3f), .82f to shade(body, .84f), 1f to shade(body, .58f)))
        cv.save()
        cv.clipPath(bp)
        // light falls off from rear to front
        p.reset(); p.isAntiAlias = true
        p.shader = lg(-L / 2f, 0f, L / 2f, 0f,
            0f to ac(.28f, 0, 0, 0), .25f to ac(0f, 0, 0, 0), .8f to ac(.07f, 255, 255, 255), 1f to ac(.18f, 0, 0, 0))
        cv.drawRect(-L / 2f, -W / 2f, L / 2f, W / 2f, p)
        // darker rim = body curvature
        strokeP(cv, bp, ac(.20f, 0, 0, 0), W * .13f)
        strokeP(cv, bp, ac(.22f, 0, 0, 0), W * .045f)

        if (m.open) openCabin(cv, s, m) else closedCabin(cv, s, m)

        // specular highlights
        cv.save(); cv.scale(1f, .28f)
        discSh(cv, X(.36f), -W * .9f, L * .17f, rg(X(.36f), -W * .9f, L * .17f, ac(.34f, 255, 255, 255), ac(0f, 255, 255, 255)))
        discSh(cv, X(-.30f), -W * .95f, L * .14f, rg(X(-.30f), -W * .95f, L * .14f, ac(.26f, 255, 255, 255), ac(0f, 255, 255, 255)))
        cv.restore()
        cv.restore() // clip

        // outline
        strokeP(cv, bp, ac(.55f, 0, 0, 0), W * .014f)
        cv.save(); cv.translate(0f, -W * .006f)
        strokeP(cv, bp, ac(.14f, 255, 255, 255), W * .008f)
        cv.restore()

        details(cv, s, m)
        cv.restore()
    }

    private fun stripes(cv: Canvas, s: CarStyle, x0: Float, x1: Float) {
        when (s.stripeKind) {
            1 -> {
                val g = W * .012f; val sw = W * .145f
                rr(cv, X(x0), -sw - g, X(x1), -g, 0f, s.stripeCol)
                rr(cv, X(x0), g, X(x1), sw + g, 0f, s.stripeCol)
                rr(cv, X(x0), -g, X(x1), g, 0f, s.gapCol)
            }
            2 -> {
                val sw = W * .052f
                rr(cv, X(x0), -sw * 1.5f, X(x1), -sw * .5f, 0f, c("#d8232a"))
                rr(cv, X(x0), -sw * .5f, X(x1), sw * .5f, 0f, c("#f4f4f4"))
                rr(cv, X(x0), sw * .5f, X(x1), sw * 1.5f, 0f, c("#139a4b"))
            }
            3 -> rr(cv, X(x0), -W * .06f, X(x1), W * .06f, 0f, s.stripeCol)
        }
    }

    private fun panelLines(cv: Canvas, hx: Float, gh0: Float, ghLast: Float) {
        val w = W * .009f; val col = ac(.40f, 0, 0, 0)
        val a = Path(); a.moveTo(X(hx), -Y(.40f)); a.quadTo(X(hx + .02f), 0f, X(hx), Y(.40f)); strokeP(cv, a, col, w)
        ln(cv, X(hx), -Y(.37f), X(.40f), -Y(.33f), col, w)
        ln(cv, X(hx), Y(.37f), X(.40f), Y(.33f), col, w)
        ln(cv, X(gh0 + .04f), -Y(.44f), X(ghLast - .02f), -Y(.44f), col, w)
        ln(cv, X(gh0 + .04f), Y(.44f), X(ghLast - .02f), Y(.44f), col, w)
        val t = Path(); t.moveTo(X(gh0 - .02f), -Y(.3f)); t.quadTo(X(gh0 - .03f), 0f, X(gh0 - .02f), Y(.3f)); strokeP(cv, t, col, w)
    }

    private fun closedCabin(cv: Canvas, s: CarStyle, m: Spec) {
        val gh = m.gh!!; val roofA = m.roof!!
        val gh0 = gh[0]; val ghLast = gh[gh.size - 2]
        panelLines(cv, m.hood, gh0, ghLast)
        // hood + deck stripes (under the glass)
        var i = 0
        while (i + 1 < s.segs.size) {
            val a = s.segs[i]; val b = s.segs[i + 1]
            if (a >= m.hood - .001f || b <= gh0 + .001f) stripes(cv, s, a, b)
            i += 2
        }
        // greenhouse glass
        val gp = smooth(pts(gh))
        fillSh(cv, gp, lg(0f, -W * .35f, 0f, W * .35f, 0f to c("#0b121a"), .5f to c("#202f40"), 1f to c("#0a0f15")))
        cv.save(); cv.clipPath(gp)
        val refl = Path()
        refl.moveTo(X(ghLast), -W * .3f); refl.lineTo(X(ghLast) + L * .02f, -W * .3f)
        refl.lineTo(X(gh0 + .05f) + L * .02f, W * .3f); refl.lineTo(X(gh0 + .05f), W * .3f); refl.close()
        fillP(cv, refl, ac(.16f, 255, 255, 255))
        cv.restore()
        // rear engine glass (mid-engine coupe)
        val rgl = m.rearGlass
        if (rgl != null) {
            val a = rgl[0]; val b = rgl[1]
            val rp = smooth(pts(floatArrayOf(a, .2f, (a + b) / 2f, .24f, b, .2f)))
            fillSh(cv, rp, lg(X(a), 0f, X(b), 0f, 0f to c("#0a0d12"), 1f to c("#1b2430")))
            strokeP(cv, rp, c("#e9e9e9"), W * .02f)
        }
        // roof
        val rp = smooth(pts(roofA))
        val rc = s.roofCol
        fillSh(cv, rp, lg(0f, -W * .3f, 0f, W * .3f, 0f to shade(rc, .8f), .4f to shade(rc, 1.2f), 1f to shade(rc, .75f)))
        strokeP(cv, rp, ac(.45f, 0, 0, 0), W * .012f)
        strokeP(cv, gp, ac(.5f, 0, 0, 0), W * .012f)
        // roof stripes
        i = 0
        while (i + 1 < s.segs.size) {
            val a = s.segs[i]; val b = s.segs[i + 1]
            if (!(a >= m.hood - .001f || b <= gh0 + .001f)) {
                cv.save(); cv.clipPath(rp); stripes(cv, s, a, b); cv.restore()
            }
            i += 2
        }
        // rear vent (hyper car)
        val rv = m.rearVent
        if (rv != null) {
            rr(cv, X(rv[0]), -W * .2f, X(rv[1]), W * .2f, W * .05f, c("#101216"))
            for (k in 0 until 5) {
                val yy = -W * .18f + k * W * .075f
                rr(cv, X(rv[0]) + L * .004f, yy, X(rv[1]) - L * .004f, yy + W * .03f, 1f, c("#2b2f36"))
            }
        }
        // engine grille
        val gr = m.grille
        if (gr != null) {
            rr(cv, X(gr[0]), -W * .28f, X(gr[1]), W * .28f, W * .02f, c("#0d0e10"))
            for (k in 0 until 9) {
                val yy = -W * .26f + k * W * .06f
                rr(cv, X(gr[0]) + 1f, yy, X(gr[1]) - 1f, yy + W * .025f, 1f, c("#2b2e33"))
            }
        }
    }

    private fun openCabin(cv: Canvas, s: CarStyle, m: Spec) {
        val body = s.body
        val ws = m.ws!!; val tub = m.tub!!; val eng = m.engine!!
        val wf = ws[0]; val wb = ws[1]; val hf = ws[2]; val hb = ws[3]
        panelLines(cv, wf, tub[0], wf)
        var i = 0
        while (i + 1 < s.segs.size) {
            val a = s.segs[i]; val b = s.segs[i + 1]
            if (a >= wf - .001f) stripes(cv, s, a, b) else if (b <= tub[0] + .001f) stripes(cv, s, a, b)
            i += 2
        }
        val e0 = eng[0]; val e1 = eng[1]
        when (m.id) {
            Specs.ID_AVENT -> {
                rr(cv, X(e0), -W * .40f, X(e1), W * .40f, W * .03f, shade(body, .9f))
                for (sy in floatArrayOf(-1f, 1f)) {
                    val r = smooth(floatArrayOf(X(e0) + L * .02f, sy * W * .05f, X(e0) + L * .02f, sy * W * .36f,
                        X(e1) - L * .01f, sy * W * .33f, X(e1) - L * .01f, sy * W * .07f))
                    fillSh(cv, r, lg(X(e0), 0f, X(e1), 0f, 0f to c("#0a0b0d"), 1f to c("#272b31")))
                    for (k in 0 until 4) {
                        val xx = X(e0) + L * .035f + k * L * .05f
                        ln(cv, xx, sy * W * .10f, xx, sy * W * .30f, c("#4b5058"), W * .012f)
                    }
                }
            }
            Specs.ID_SPYDER -> {
                val bp2 = smooth(pts(floatArrayOf(e0, .30f, (e0 + e1) / 2f, .36f, e1, .34f)))
                fillSh(cv, bp2, lg(0f, -W * .35f, 0f, W * .35f, 0f to shade(body, .75f), .5f to shade(body, 1.1f), 1f to shade(body, .72f)))
                strokeP(cv, bp2, ac(.4f, 0, 0, 0), W * .01f)
                for (k in 0 until 6) {
                    val x0 = X(e0) + L * .03f + k * L * .045f
                    rr(cv, x0, -W * .17f, x0 + L * .02f, W * .17f, 2f, c("#14161a"))
                }
            }
            else -> rr(cv, X(e0) + L * .035f, -W * .30f, X(e1) - L * .01f, W * .30f, W * .03f, shade(body, .93f))
        }
        // cockpit tub
        val tp = smooth(pts(floatArrayOf(tub[0], tub[2] * .9f, (tub[0] + tub[1]) / 2f, tub[2], tub[1], tub[2] * .95f)))
        fillSh(cv, tp, lg(X(tub[0]), 0f, X(tub[1]), 0f, 0f to c("#0d0f12"), 1f to c("#1b1e23")))
        strokeP(cv, tp, ac(.5f, 0, 0, 0), W * .012f)
        // seats
        for (sy in floatArrayOf(-1f, 1f)) {
            val sx = m.seatX; val sl = L * .10f; val sw = W * .17f; val yc = sy * W * m.seatY
            rr(cv, X(sx) - sl, yc - sw / 2f, X(sx) - sl * .25f, yc + sw / 2f, sw * .35f, m.seatCol)
            rr(cv, X(sx) - sl * .95f, yc - sw * .42f, X(sx) - sl * .40f, yc + sw * .42f, sw * .3f, shade(m.seatCol, 1.25f))
            rr(cv, X(sx) - sl * .25f, yc - sw * .5f, X(sx) + sl * 1.1f, yc + sw * .5f, sw * .3f, m.seatCol)
            strokeRR(cv, X(sx) - sl, yc - sw / 2f, X(sx) + sl * 1.1f, yc + sw / 2f, sw * .35f, m.seatEdge, W * .014f)
        }
        rr(cv, X(tub[0]) + L * .01f, -W * .035f, X(tub[1]) - L * .01f, W * .035f, W * .02f, c("#2a2e35"))
        // dashboard + windshield
        rr(cv, X(wb) - L * .02f, -W * (hb - .04f), X(wb) + L * .02f, W * (hb - .04f), W * .03f, c("#16181c"))
        val wp = roundPoly(floatArrayOf(X(wf), -hf * W, X(wb), -hb * W, X(wb), hb * W, X(wf), hf * W), W * .07f)
        fillSh(cv, wp, lg(X(wb), 0f, X(wf), 0f, 0f to c("#0c141c"), 1f to c("#2f4a63")))
        cv.save(); cv.clipPath(wp)
        val refl = Path()
        refl.moveTo(X(wf), -W * .35f); refl.lineTo(X(wf) - L * .03f, -W * .35f)
        refl.lineTo(X(wb) + L * .02f, W * .2f); refl.lineTo(X(wb) + L * .05f, W * .2f); refl.close()
        fillP(cv, refl, ac(.18f, 255, 255, 255))
        cv.restore()
        strokeP(cv, wp, c("#050607"), W * .022f)
        // steering wheel
        p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = W * .022f; p.color = c("#07080a")
        cv.drawCircle(X(wb) - L * .04f, -W * m.seatY, W * .055f, p)
    }

    private fun details(cv: Canvas, s: CarStyle, m: Spec) {
        val body = s.body
        // hood details
        when (m.vent) {
            V_TWIN -> for (sy in floatArrayOf(-1f, 1f)) rr(cv, X(.37f), sy * W * .19f - W * .03f, X(.43f), sy * W * .19f + W * .03f, W * .015f, c("#0b0c0e"))
            V_BIG -> {
                rr(cv, X(.30f), -W * .15f, X(.42f), W * .15f, W * .03f, c("#0c0d0f"))
                for (k in 0 until 4) rr(cv, X(.31f) + k * L * .028f, -W * .13f, X(.31f) + k * L * .028f + L * .012f, W * .13f, 1f, c("#272a30"))
            }
            V_HOOD2 -> for (sy in floatArrayOf(-1f, 1f)) rr(cv, X(.30f), sy * W * .12f - W * .03f, X(.40f), sy * W * .12f + W * .03f, W * .02f, c("#0b0c0e"))
            V_NOSE -> {
                for (sy in floatArrayOf(-1f, 1f)) rr(cv, X(.40f), sy * W * .12f - W * .045f, X(.47f), sy * W * .12f + W * .045f, W * .02f, c("#0b0c0e"))
                rr(cv, X(.34f), -W * .05f, X(.41f), W * .05f, W * .02f, shade(body, .8f))
            }
            V_SCOOP -> {
                val bx = X(if (s.blower) .19f else .2f)
                val bw = W * (if (s.blower) .17f else .12f)
                rr(cv, bx - L * .07f, -bw, bx + L * .07f, bw, W * .04f, c("#1c1e22"))
                rrSh(cv, bx - L * .055f, -bw + W * .02f, bx + L * .055f, bw - W * .02f, W * .03f,
                    lg(0f, -bw, 0f, bw, 0f to c("#e9edf1"), .5f to c("#8f979f"), 1f to c("#e9edf1")))
                if (s.blower) {
                    for (k in 0 until 3) rr(cv, bx - L * .045f + k * L * .03f, -bw + W * .04f, bx - L * .02f + k * L * .03f, bw - W * .04f, W * .012f, c("#14161a"))
                    rr(cv, bx - L * .07f, -bw * .45f, bx - L * .03f, bw * .45f, W * .03f, c("#2b2e33"))
                } else rr(cv, bx - L * .04f, -bw * .5f, bx + L * .04f, bw * .5f, W * .03f, c("#0a0b0d"))
            }
        }
        // mirrors, attached to the body edge
        val mhw = hwAt(m.prof, m.mirX)
        for (sy in floatArrayOf(-1f, 1f)) {
            cv.save(); cv.translate(X(m.mirX), sy * mhw * W); cv.rotate(sy * 25.8f)
            val mp = Path()
            mp.moveTo(-L * .012f, 0f); mp.lineTo(-L * .034f, sy * W * .085f)
            mp.quadTo(-L * .01f, sy * W * .105f, L * .012f, sy * W * .075f); mp.lineTo(L * .014f, 0f); mp.close()
            fillP(cv, mp, s.mirCol)
            strokeP(cv, mp, ac(.55f, 0, 0, 0), W * .012f)
            val ty = if (sy > 0f) W * .01f else -W * .02f
            rr(cv, -L * .02f, ty, 0f, ty + W * .01f, 0f, ac(.22f, 255, 255, 255))
            cv.restore()
        }
        // head-lights
        for (sy in floatArrayOf(-1f, 1f)) {
            when (m.head) {
                H_ROUND -> {
                    val x = X(.425f); val y = sy * W * .355f
                    disc(cv, x, y, W * .075f, c("#0b0c0e"))
                    discSh(cv, x, y, W * .06f, rg(x - W * .015f, y - W * .015f, W * .07f, c("#ffffff"), c("#a9b3bf")))
                    disc(cv, x, y, W * .025f, c("#dfe6ee"))
                }
                H_SLANT -> {
                    val x = X(.46f)
                    val hp = Path()
                    hp.moveTo(x - L * .045f, sy * W * .30f); hp.lineTo(x + L * .015f, sy * W * .37f)
                    hp.lineTo(x, sy * W * .43f); hp.lineTo(x - L * .05f, sy * W * .37f); hp.close()
                    fillP(cv, hp, c("#0a0c10"))
                    ln(cv, x - L * .035f, sy * W * .325f, x - L * .002f, sy * W * .405f, c("#e8f1ff"), W * .014f)
                }
                H_SQ -> {
                    val x = X(.475f)
                    rr(cv, x - L * .02f, sy * W * .30f - W * .07f, x + L * .015f, sy * W * .30f + W * .07f, W * .02f, c("#0b0c0e"))
                    rr(cv, x - L * .012f, sy * W * .30f - W * .055f, x + L * .01f, sy * W * .30f + W * .055f, W * .015f, c("#f6f2d8"))
                }
                else -> {
                    val x = X(.475f)
                    for (k in 0 until 2) {
                        val y = sy * W * (.40f - k * .115f)
                        disc(cv, x, y, W * .05f, if (m.head == H_QUADC) c("#9aa0a6") else c("#0b0c0e"))
                        discSh(cv, x, y, W * .037f, rg(x - 1f, y - 1f, W * .05f, c("#ffffff"), c("#b9c2cc")))
                    }
                }
            }
        }
        if (m.head == H_QUAD || m.head == H_QUADC) {
            rr(cv, X(.485f), -W * .30f, X(.5f), W * .30f, W * .01f, if (m.head == H_QUADC) c("#aab0b6") else c("#101215"))
        }
        // tail-lights
        if (m.tailBar) {
            rr(cv, X(-.495f), -W * .40f, X(-.472f), W * .40f, 3f, c("#b3141c"))
            rr(cv, X(-.49f), -W * .09f, X(-.475f), W * .09f, 2f, c("#0b0c0e"))
        } else {
            for (sy in floatArrayOf(-1f, 1f)) rr(cv, X(-.50f), sy * W * .19f, X(-.468f), sy * W * .40f, 2f, c("#c0141c"))
        }
        // wings / spoilers
        when (m.wing) {
            W_WING, W_TALL -> {
                val wx = X(if (m.wing == W_TALL) -.485f else -.475f)
                rr(cv, wx - L * .03f, -W * .46f, wx + L * .025f, W * .46f, W * .025f, if (m.wing == W_WING) c("#0c0d10") else shade(body, .85f))
                rr(cv, wx - L * .03f, -W * .46f, wx - L * .012f, W * .46f, W * .02f, c("#0b0c0e"))
            }
            W_DUCK -> {
                val wx = X(-.47f)
                rr(cv, wx - L * .04f, -W * .46f, wx + L * .02f, W * .46f, W * .03f, body)
                rr(cv, wx - L * .04f, -W * .46f, wx - L * .02f, W * .46f, W * .02f, ac(.25f, 0, 0, 0))
                if (s.stripeKind == 1) {
                    val g = W * .012f; val sw = W * .145f
                    rr(cv, wx - L * .04f, -sw - g, wx + L * .02f, -g, 0f, s.stripeCol)
                    rr(cv, wx - L * .04f, g, wx + L * .02f, sw + g, 0f, s.stripeCol)
                    rr(cv, wx - L * .04f, -g, wx + L * .02f, g, 0f, s.gapCol)
                }
                strokeRR(cv, wx - L * .04f, -W * .46f, wx + L * .02f, W * .46f, W * .03f, ac(.5f, 0, 0, 0), W * .01f)
            }
            W_LIP -> rr(cv, X(-.50f), -W * .40f, X(-.47f), W * .40f, W * .015f, shade(body, .8f))
            W_TAIL -> rr(cv, X(-.50f), -W * .30f, X(-.46f), W * .30f, W * .02f, c("#0c0d10"))
        }
        // exhausts
        for (i in 0 until m.exh) {
            val y = if (m.exh == 1) W * .3f else (if (i > 0) 1f else -1f) * W * .15f
            val x = X(-.503f)
            disc(cv, x, y, W * .034f, c("#16181b"))
            disc(cv, x, y, W * .022f, c("#8c9199"))
            disc(cv, x, y, W * .012f, c("#050505"))
        }
    }
}
