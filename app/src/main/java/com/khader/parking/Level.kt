package com.khader.parking

import kotlin.math.*

fun col(v: Long): Int = v.toInt()
fun withA(c: Int, a: Int): Int = (c and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

enum class Kind { WALL, CAR, CONE, BARREL, TREE }

class Obs(
    val kind: Kind, val x: Float, val y: Float, val w: Float, val h: Float, val a: Float = 0f,
    val color: Int = 0, val ax: Float = 0f, val ay: Float = 0f, val spd: Float = 0f, val ph: Float = 0f
) {
    var cx = x
    var cy = y
    val moving: Boolean get() = spd != 0f
    fun update(t: Float) {
        if (spd != 0f) {
            val s = sin(t * spd + ph)
            cx = x + ax * s; cy = y + ay * s
        } else { cx = x; cy = y }
    }
}

class Slot(val x: Float, val y: Float, val w: Float, val h: Float, val a: Float)

class Level(
    val name: String, val hint: String, val w: Float, val h: Float,
    val sx: Float, val sy: Float, val sa: Float, val slot: Slot, val par: Int, val obs: List<Obs>, val theme: Int = 0
) {
    /** arena floor id (see Floors.kt); 0 = classic asphalt. */
    var floor: Int = 0
}

object Levels {
    private val P = Math.PI.toFloat()
    private val Q = P / 2f

    private class B(val w: Float, val h: Float) {
        val o = ArrayList<Obs>()
        init {
            o.add(Obs(Kind.WALL, w / 2, -0.5f, w + 2f, 1f, 0f, 1))
            o.add(Obs(Kind.WALL, w / 2, h + 0.5f, w + 2f, 1f, 0f, 1))
            o.add(Obs(Kind.WALL, -0.5f, h / 2, 1f, h + 2f, 0f, 1))
            o.add(Obs(Kind.WALL, w + 0.5f, h / 2, 1f, h + 2f, 0f, 1))
        }
        fun wall(x1: Float, y1: Float, x2: Float, y2: Float, t: Float = 0.7f) {
            o.add(Obs(Kind.WALL, (x1 + x2) / 2, (y1 + y2) / 2, hypot(x2 - x1, y2 - y1), t, atan2(y2 - y1, x2 - x1), 0))
        }
        fun car(x: Float, y: Float, a: Float, c: Int) { o.add(Obs(Kind.CAR, x, y, 4.4f, 1.8f, a, c)) }
        fun cone(x: Float, y: Float) { o.add(Obs(Kind.CONE, x, y, 0.55f, 0.55f)) }
        fun barrel(x: Float, y: Float, c: Int = 0) { o.add(Obs(Kind.BARREL, x, y, 0.9f, 0.9f, 0f, c)) }
        fun tree(x: Float, y: Float) { o.add(Obs(Kind.TREE, x, y, 1.6f, 1.6f)) }
        fun mover(x: Float, y: Float, a: Float, c: Int, ax: Float, ay: Float, spd: Float, ph: Float) {
            o.add(Obs(Kind.CAR, x, y, 4.4f, 1.8f, a, c, ax, ay, spd, ph))
        }
        fun bays(y: Float, a: Float, x0: Float, x1: Float, pitch: Float, skip: Float) {
            val n = floor((x1 - x0) / pitch + 0.001f).toInt()
            for (i in 0..n) { val x = x0 + i * pitch; if (abs(x - skip) > 0.05f) car(x, y, a, i * 3 + 1) }
        }
        fun baysV(x: Float, a: Float, y0: Float, y1: Float, pitch: Float, skip: Float) {
            val n = floor((y1 - y0) / pitch + 0.001f).toInt()
            for (i in 0..n) { val y = y0 + i * pitch; if (abs(y - skip) > 0.05f) car(x, y, a, i * 3 + 2) }
        }
    }

    private fun make(
        name: String, hint: String, w: Float, h: Float, sx: Float, sy: Float, sa: Float,
        slot: Slot, par: Int, theme: Int = 0, f: B.() -> Unit
    ): Level {
        val b = B(w, h); b.f()
        return Level(name, hint, w, h, sx, sy, sa, slot, par, b.o, theme)
    }

    private val classic: List<Level> = listOf(
        make("البداية", "اضغط البنزين وانعطف بالأسهم ثم اركن داخل المستطيل الأخضر", 44f, 26f, 5f, 13f, 0f,
            Slot(35f, 13f, 5.8f, 3.2f, 0f), 30) {
            cone(18f, 9f); cone(18f, 17f); cone(24f, 13f); tree(30f, 4.5f); tree(30f, 21.5f)
        },
        make("الركن العمودي", "ادخل بالسيارة إلى الفراغ بين السيارتين", 46f, 28f, 8f, 19f, 0f,
            Slot(23f, 7f, 5.6f, 2.8f, Q), 40) {
            wall(0f, 3f, 46f, 3f, 0.8f)
            bays(7f, Q, 23f - 12.75f, 23f + 12.75f, 2.55f, 23f)
            bays(25f, -Q, 14f, 44f, 2.55f, -99f)
            cone(15f, 13f); cone(33f, 14f); tree(40f, 17f)
        },
        make("الركن الموازي", "تقدّم قليلًا ثم ارجع للخلف إلى الفراغ بجانب الرصيف", 50f, 24f, 8f, 12f, 0f,
            Slot(25f, 4.4f, 6.2f, 2.7f, 0f), 45) {
            wall(0f, 1.5f, 50f, 1.5f, 1f)
            listOf(9.95f, 14.75f, 19.55f, 30.45f, 35.25f, 40.05f, 44.85f).forEachIndexed { i, x -> car(x, 4.4f, 0f, i * 3 + 1) }
            listOf(12f, 20f, 34f, 42f).forEachIndexed { i, x -> car(x, 19.6f, P, i * 3 + 2) }
        },
        make("سلالم المخاريط", "تعرّج بين المخاريط ثم اركن بين السيارتين", 52f, 30f, 5f, 15f, 0f,
            Slot(44.5f, 15f, 5.6f, 2.8f, 0f), 55) {
            wall(49.2f, 0f, 49.2f, 30f, 0.8f)
            baysV(44.5f, 0f, 15f - 12.75f, 15f + 12.75f, 2.55f, 15f)
            wall(10f, 9.5f, 38f, 9.5f, 0.7f); wall(10f, 20.5f, 38f, 20.5f, 0.7f)
            cone(13f, 15f); cone(19f, 15f); cone(25f, 15f); cone(31f, 15f); cone(37f, 15f)
        },
        make("الكراج", "ادخل الكراج واركن عند الجدار الخلفي", 50f, 30f, 8f, 24f, 0f,
            Slot(44f, 15.5f, 5.6f, 3.0f, 0f), 50) {
            wall(33f, 10.8f, 49.6f, 10.8f, 0.8f); wall(33f, 20.2f, 49.6f, 20.2f, 0.8f)
            wall(49.4f, 10f, 49.4f, 21f, 1f)
            barrel(35.5f, 12.3f, 0); barrel(35.5f, 18.7f, 1); barrel(47.8f, 12f, 1); barrel(47.8f, 19f, 0)
            listOf(8f, 14f, 20f).forEachIndexed { i, x -> car(x, 5f, Q, i * 3 + 1) }
            tree(26f, 14f); cone(20f, 24f)
        },
        make("الركن المائل", "اركن بزاوية داخل الفراغ المائل", 52f, 30f, 6f, 22f, 0f,
            Slot(26f, 9f, 5.6f, 2.8f, 1.0f), 50) {
            wall(0f, 3.3f, 52f, 3.3f, 1f)
            bays(9f, 1.0f, 26f - 6 * 3.03f, 26f + 6 * 3.03f, 3.03f, 26f)
            bays(27.5f, -Q, 10f, 46f, 2.55f, -99f)
            tree(42f, 17f); cone(18f, 18f)
        },
        make("الفراغ الضيق", "فراغ أصغر وعقبات أكثر... تمهّل", 50f, 24f, 7f, 12f, 0f,
            Slot(25f, 4.4f, 5.5f, 2.5f, 0f), 50) {
            wall(0f, 1.5f, 50f, 1.5f, 1f)
            listOf(10.3f, 15.1f, 19.9f, 30.1f, 34.9f, 39.7f, 44.5f).forEachIndexed { i, x -> car(x, 4.4f, 0f, i * 3 + 1) }
            listOf(10f, 18f, 26f, 36f, 44f).forEachIndexed { i, x -> car(x, 19.6f, P, i * 3 + 2) }
            tree(14f, 11f); barrel(28f, 9f, 1); barrel(40f, 12f, 0); tree(20f, 15f)
        },
        make("حركة المرور", "انتبه للسيارات المتحركة واعبر في الوقت المناسب", 56f, 30f, 5f, 24f, 0f,
            Slot(46f, 7f, 5.6f, 2.8f, Q), 60) {
            wall(30f, 3f, 56f, 3f, 0.8f)
            bays(7f, Q, 46f - 10.2f, 46f + 7.65f, 2.55f, 46f)
            mover(20f, 17f, Q, 0, 0f, 7f, 0.9f, 0f)
            mover(31f, 17f, -Q, 4, 0f, 7f, 0.8f, P)
            cone(12f, 20f); cone(12f, 28f); tree(42f, 20f); tree(50f, 22f)
        },
        make("الزقاق الضيق", "اعبر الممر الضيق بحذر دون لمس الجدران", 58f, 30f, 4f, 15.6f, 0f,
            Slot(46f, 21f, 5.6f, 2.8f, Q), 60) {
            wall(10f, 13f, 34f, 13f, 0.8f); wall(10f, 18.2f, 34f, 18.2f, 0.8f)
            barrel(18f, 14.2f, 0); barrel(26f, 17f, 1); barrel(31f, 14.3f, 0)
            wall(34f, 25.4f, 58f, 25.4f, 0.8f)
            bays(21f, Q, 46f - 10.2f, 46f + 10.2f, 2.55f, 46f)
            tree(40f, 8f); tree(52f, 10f)
        },
        make("الموقف المزدحم", "ابحث عن المكان الفارغ بين السيارات المصطفة", 60f, 34f, 4f, 17f, 0f,
            Slot(30f, 7f, 5.6f, 2.8f, Q), 65) {
            wall(0f, 3f, 60f, 3f, 0.8f)
            bays(7f, Q, 30f - 11f * 2.55f, 30f + 11f * 2.55f, 2.55f, 30f)
            bays(27f, -Q, 2.55f, 57f, 2.55f, -99f)
            tree(20f, 12f); tree(42f, 22f); barrel(12f, 21f, 1); barrel(50f, 12f, 0)
            car(36f, 17f, 0f, 5); car(14f, 15f, P, 2)
        },
        make("تحدي المناورة", "مخاريط وسيارات متحركة وفراغ ضيق", 60f, 34f, 4f, 19f, 0f,
            Slot(50f, 7f, 5.6f, 2.55f, Q), 75) {
            wall(30f, 3f, 60f, 3f, 0.8f)
            bays(7f, Q, 50f - 9.6f, 50f + 7.2f, 2.4f, 50f)
            cone(10f, 17f); cone(14f, 22f); cone(18f, 17f); cone(22f, 22f)
            mover(30f, 19f, Q, 2, 0f, 8f, 0.9f, 0f)
            mover(41f, 17f, 0f, 6, 5f, 0f, 0.8f, 1.5f)
            barrel(36f, 28f, 1); barrel(46f, 26f, 0); tree(54f, 20f)
        },
        make("المحترف", "فراغ ضيق وحركة مرور... أثبت مهارتك", 64f, 34f, 4f, 24f, 0f,
            Slot(46f, 4.4f, 5.4f, 2.4f, 0f), 80) {
            wall(0f, 1.4f, 64f, 1.4f, 1f)
            listOf(31.35f, 36.15f, 40.95f, 51.05f, 55.85f, 60.65f).forEachIndexed { i, x -> car(x, 4.4f, 0f, i * 3 + 1) }
            listOf(26f, 31f, 36f, 41f, 46f, 51f, 56f, 61f).forEachIndexed { i, x -> car(x, 14.2f, P, i * 3 + 2) }
            mover(20f, 9.5f, 0f, 3, 10f, 0f, 0.7f, 0f)
            barrel(40f, 9f, 1); barrel(52f, 10f, 0)
            tree(10f, 20f); cone(14f, 28f); cone(30f, 24f); tree(44f, 26f)
        },
        make("الحي القديم", "اركن بين السيارتين وتجنّب المخاريط", 54f, 30f, 5f, 22f, 0f,
            Slot(30f, 7f, 5.6f, 2.8f, Q), 45, 1) {
            wall(0f, 3f, 54f, 3f, 0.8f)
            bays(7f, Q, 19.8f, 40.2f, 2.55f, 30f)
            bays(27.5f, -Q, 6f, 50f, 2.55f, -99f)
            tree(14f, 14f)
            tree(44f, 16f)
            cone(22f, 17f)
            cone(38f, 13f)
        },
        make("الأعمدة", "تعرّج بين الأعمدة ثم اركن في الفراغ", 56f, 30f, 5f, 24f, 0f,
            Slot(48f, 7f, 5.6f, 2.8f, Q), 55) {
            wall(30f, 3f, 56f, 3f, 0.8f)
            bays(7f, Q, 37.8f, 55.65f, 2.55f, 48f)
            wall(14f, 11.3f, 14f, 12.7f, 1.4f)
            wall(14f, 19.3f, 14f, 20.7f, 1.4f)
            wall(24f, 11.3f, 24f, 12.7f, 1.4f)
            wall(24f, 19.3f, 24f, 20.7f, 1.4f)
            wall(34f, 11.3f, 34f, 12.7f, 1.4f)
            wall(34f, 19.3f, 34f, 20.7f, 1.4f)
            barrel(42f, 15f, 1)
            barrel(52f, 18f, 0)
            cone(28f, 26f)
            tree(8f, 10f)
        },
        make("ركن الليل", "الرؤية ضعيفة... شغّل الأضواء واركن بهدوء", 50f, 24f, 6f, 12f, 0f,
            Slot(25f, 4.4f, 5.7f, 2.6f, 0f), 50, 2) {
            wall(0f, 1.5f, 50f, 1.5f, 1f)
            car(10.05f, 4.4f, 0f, 1)
            car(14.85f, 4.4f, 0f, 4)
            car(19.65f, 4.4f, 0f, 7)
            car(30.35f, 4.4f, 0f, 10)
            car(35.15f, 4.4f, 0f, 13)
            car(39.95f, 4.4f, 0f, 16)
            car(44.75f, 4.4f, 0f, 19)
            car(12f, 19.6f, P, 2)
            car(20f, 19.6f, P, 5)
            car(34f, 19.6f, P, 8)
            car(42f, 19.6f, P, 11)
            barrel(28f, 10f, 1)
            barrel(40f, 12f, 0)
            cone(16f, 12f)
            tree(46f, 12f)
        },
        make("الزاوية المائلة", "الرصيف مبلّل... اركن بزاوية بحذر", 54f, 30f, 48f, 20f, P,
            Slot(28f, 9f, 5.6f, 2.8f, 2.14f), 50, 3) {
            wall(0f, 3.3f, 54f, 3.3f, 1f)
            bays(9f, 2.14f, 9.82f, 46.18f, 3.03f, 28f)
            bays(27.5f, -Q, 6f, 50f, 2.55f, -99f)
            tree(10f, 17f)
            cone(36f, 18f)
        },
        make("شارع مزدوج", "اعبر بين السيارات المتحركة", 60f, 34f, 5f, 26f, 0f,
            Slot(50f, 7f, 5.6f, 2.6f, Q), 65) {
            wall(30f, 3f, 60f, 3f, 0.8f)
            bays(7f, Q, 40.4f, 57.2f, 2.4f, 50f)
            mover(20f, 17f, Q, 0, 0f, 7f, 0.9f, 0f)
            mover(31f, 17f, -Q, 4, 0f, 7f, 0.8f, P)
            mover(44f, 14f, 0f, 6, 6f, 0f, 0.7f, 1.5f)
            tree(10f, 12f)
            barrel(24f, 29f, 1)
            cone(10f, 30f)
        },
        make("الدوّار", "دُر حول الجزيرة ثم اركن عند الجدار", 60f, 34f, 5f, 17f, 0f,
            Slot(55f, 17f, 5.6f, 2.8f, 0f), 60, 1) {
            wall(22f, 17f, 38f, 17f, 14f)
            wall(59.2f, 0f, 59.2f, 34f, 0.8f)
            baysV(55f, 0f, 4.25f, 29.75f, 2.55f, 17f)
            mover(46f, 17f, Q, 3, 0f, 12f, 0.6f, 0f)
            cone(46f, 6f)
            cone(46f, 28f)
            tree(10f, 6f)
            tree(10f, 28f)
        },
        make("ممر البراميل", "تعرّج بين البراميل ثم اركن بالأعلى", 58f, 30f, 4f, 15.6f, 0f,
            Slot(46f, 7f, 5.6f, 2.6f, Q), 65, 2) {
            wall(10f, 13f, 34f, 13f, 0.8f)
            wall(10f, 18.2f, 34f, 18.2f, 0.8f)
            barrel(16f, 14.3f, 0)
            barrel(21f, 17f, 1)
            barrel(26f, 14.3f, 0)
            barrel(31f, 17f, 1)
            wall(34f, 3f, 58f, 3f, 0.8f)
            bays(7f, Q, 35.8f, 56.2f, 2.55f, 46f)
            tree(40f, 26f)
            tree(52f, 24f)
            cone(44f, 14f)
            cone(50f, 17f)
            mover(46f, 22f, 0f, 5, 6f, 0f, 0.7f, 0f)
        },
        make("الازدحام الكبير", "موقف مليء بالسيارات... ابحث عن الفراغ", 64f, 34f, 4f, 17f, 0f,
            Slot(40f, 7f, 5.6f, 2.6f, Q), 70, 1) {
            wall(0f, 3f, 64f, 3f, 0.8f)
            bays(7f, Q, 2.5f, 61.5f, 2.5f, 40f)
            bays(27f, -Q, 2.5f, 61.5f, 2.5f, -99f)
            mover(24f, 17f, Q, 3, 0f, 5f, 0.9f, 0f)
            mover(48f, 17f, -Q, 6, 0f, 5f, 0.8f, P)
            barrel(14f, 14f, 1)
            barrel(34f, 20f, 0)
            tree(58f, 17f)
        },
        make("التوازي القاسي", "فراغ ضيق جدًا وسيارة تعبر في الممر", 60f, 24f, 6f, 12f, 0f,
            Slot(30f, 4.4f, 5.4f, 2.5f, 0f), 70, 2) {
            wall(0f, 1.5f, 60f, 1.5f, 1f)
            car(10.55f, 4.4f, 0f, 1)
            car(15.35f, 4.4f, 0f, 4)
            car(20.15f, 4.4f, 0f, 7)
            car(24.95f, 4.4f, 0f, 10)
            car(35.05f, 4.4f, 0f, 13)
            car(39.85f, 4.4f, 0f, 16)
            car(44.65f, 4.4f, 0f, 19)
            car(49.45f, 4.4f, 0f, 22)
            car(54.25f, 4.4f, 0f, 25)
            car(10f, 19.6f, P, 2)
            car(18f, 19.6f, P, 5)
            car(26f, 19.6f, P, 8)
            car(36f, 19.6f, P, 11)
            car(44f, 19.6f, P, 14)
            car(52f, 19.6f, P, 17)
            mover(32f, 12f, 0f, 2, 9f, 0f, 0.7f, 0f)
            barrel(46f, 12f, 1)
            tree(14f, 13f)
        },
        make("المتاهة", "اتبع الممرات المتعرجة حتى تصل إلى الفراغ", 60f, 34f, 4f, 28f, 0f,
            Slot(56.8f, 24f, 5.6f, 2.8f, 0f), 80, 3) {
            wall(10f, 0f, 10f, 22f, 0.8f)
            wall(21f, 12f, 21f, 34f, 0.8f)
            wall(32f, 0f, 32f, 22f, 0.8f)
            wall(43f, 12f, 43f, 34f, 0.8f)
            baysV(56.8f, 0f, 13.8f, 31.65f, 2.55f, 24f)
            cone(15f, 18f)
            cone(26f, 28f)
            cone(37f, 18f)
            barrel(5f, 12f, 1)
            tree(50f, 8f)
        },
        make("سباق الوقت", "مخاريط وسيارات متحركة وفراغ ضيق في الليل", 64f, 34f, 4f, 26f, 0f,
            Slot(52f, 7f, 5.5f, 2.4f, Q), 70, 2) {
            wall(36f, 3f, 64f, 3f, 0.8f)
            bays(7f, Q, 42.4f, 59.2f, 2.4f, 52f)
            cone(12f, 22f)
            cone(18f, 28f)
            cone(24f, 22f)
            cone(30f, 28f)
            mover(36f, 20f, Q, 2, 0f, 8f, 0.9f, 0f)
            mover(44f, 17f, 0f, 6, 6f, 0f, 0.8f, 1.5f)
            barrel(38f, 30f, 1)
            barrel(48f, 28f, 0)
            tree(58f, 24f)
        },
        make("الأسطورة", "أصعب تحدٍّ: بوابة ضيقة وسيارات متحركة وفراغ صغير", 64f, 34f, 4f, 26f, 0f,
            Slot(50f, 7f, 5.4f, 2.35f, Q), 90, 2) {
            wall(26f, 0f, 26f, 14f, 0.8f)
            wall(26f, 19f, 26f, 34f, 0.8f)
            wall(36f, 3f, 64f, 3f, 0.8f)
            bays(7f, Q, 40.4f, 57.2f, 2.4f, 50f)
            cone(10f, 25f)
            cone(15f, 19f)
            cone(20f, 25f)
            mover(34f, 24f, Q, 3, 0f, 8f, 0.9f, 0f)
            mover(44f, 17f, 0f, 6, 6f, 0f, 0.8f, 1.5f)
            barrel(36f, 12f, 1)
            barrel(36f, 30f, 0)
            tree(58f, 22f)
            tree(58f, 28f)
        }
    )

    // ---------- المراحل 25 - 52 (جديدة) ----------
    private val extra: List<Level> = listOf(
        make("الممر الثلجي", "اعبر الممر الطويل بين البراميل ثم اركن في نهايته", 68f, 28f, 5f, 14f, 0f,
            Slot(60f, 14f, 5.8f, 3.2f, 0f), 55) {
            wall(16f, 10.2f, 50f, 10.2f, 0.8f)
            wall(16f, 17.8f, 50f, 17.8f, 0.8f)
            barrel(24f, 12.2f, 0)
            barrel(32f, 15.8f, 1)
            barrel(40f, 12.2f, 0)
            car(60f, 9.4f, 0f, 1)
            car(60f, 18.6f, 0f, 4)
            wall(64.6f, 8f, 64.6f, 20f, 1f)
            tree(56f, 4f)
            tree(56f, 24f)
            cone(8f, 6f)
            cone(8f, 22f)
        },
        make("حرف U", "دُر حول الجدار الأوسط ثم اركن بجانب الرصيف", 58f, 30f, 5f, 6f, 0f,
            Slot(24f, 25.6f, 6.2f, 2.8f, 0f), 60) {
            wall(0f, 28.6f, 58f, 28.6f, 1f)
            wall(8f, 14.8f, 44f, 14.8f, 0.9f)
            car(9f, 25.6f, 0f, 1)
            car(13.8f, 25.6f, 0f, 4)
            car(18.6f, 25.6f, 0f, 7)
            car(29.4f, 25.6f, 0f, 10)
            car(34.2f, 25.6f, 0f, 13)
            car(39f, 25.6f, 0f, 16)
            tree(30f, 7f)
            cone(50f, 20f)
            cone(50f, 9f)
            barrel(14f, 8f, 1)
        },
        make("الزقزاق", "اعبر الجدران المتعاقبة يمينًا ويسارًا حتى الموقف", 62f, 30f, 5f, 15f, 0f,
            Slot(55f, 15f, 5.8f, 3f, 0f), 60) {
            wall(14f, 0f, 14f, 16.5f, 0.8f)
            wall(24f, 13.5f, 24f, 30f, 0.8f)
            wall(34f, 0f, 34f, 16.5f, 0.8f)
            wall(44f, 13.5f, 44f, 30f, 0.8f)
            wall(59.4f, 9f, 59.4f, 21f, 1f)
            car(55f, 10.2f, 0f, 2)
            car(55f, 19.8f, 0f, 5)
            cone(19f, 9f)
            cone(39f, 21f)
            barrel(29f, 6f, 1)
        },
        make("الجزيرتان", "اسلك الطريق بين الجزيرتين ثم ادخل بين السيارتين", 64f, 34f, 5f, 17f, 0f,
            Slot(57f, 17f, 5.6f, 2.8f, 0f), 65) {
            wall(18f, 9f, 30f, 9f, 7f)
            wall(36f, 25f, 48f, 25f, 7f)
            wall(61.4f, 0f, 61.4f, 34f, 0.8f)
            car(57f, 6.8f, 0f, 2)
            car(57f, 9.35f, 0f, 5)
            car(57f, 11.9f, 0f, 8)
            car(57f, 14.45f, 0f, 11)
            car(57f, 19.55f, 0f, 17)
            car(57f, 22.1f, 0f, 20)
            car(57f, 24.65f, 0f, 23)
            car(57f, 27.2f, 0f, 26)
            cone(10f, 12f)
            cone(10f, 22f)
            tree(34f, 10f)
            tree(30f, 25f)
            barrel(50f, 12f, 1)
        },
        make("الكراج المزدوج", "ادخل الكراج الصحيح فقط — الأول ممتلئ", 58f, 34f, 6f, 17f, 0f,
            Slot(46f, 25f, 5.6f, 3.2f, 0f), 65) {
            wall(34f, 19.4f, 52f, 19.4f, 0.8f)
            wall(34f, 30.6f, 52f, 30.6f, 0.8f)
            wall(52.4f, 19f, 52.4f, 31f, 1f)
            wall(34f, 3.4f, 52f, 3.4f, 0.8f)
            wall(34f, 14.6f, 52f, 14.6f, 0.8f)
            wall(52.4f, 3f, 52.4f, 15f, 1f)
            car(46f, 9f, 0f, 4)
            barrel(36f, 7f, 0)
            barrel(36f, 11f, 1)
            barrel(36f, 22.5f, 1)
            barrel(36f, 27.5f, 0)
            tree(20f, 6f)
            tree(20f, 28f)
            cone(26f, 17f)
            cone(26f, 10f)
        },
        make("الحلزون", "اتبع الحلقات إلى المركز واركن في الداخل", 58f, 40f, 3f, 31f, 0f,
            Slot(24f, 20f, 5.8f, 3.2f, 0f), 80) {
            wall(6f, 5f, 52f, 5f, 0.8f)
            wall(52f, 5f, 52f, 35f, 0.8f)
            wall(6f, 35f, 52f, 35f, 0.8f)
            wall(6f, 5f, 6f, 22f, 0.8f)
            wall(14f, 12f, 44f, 12f, 0.8f)
            wall(14f, 12f, 14f, 28f, 0.8f)
            wall(14f, 28f, 44f, 28f, 0.8f)
            wall(44f, 12f, 44f, 20f, 0.8f)
            barrel(48f, 24f, 1)
            cone(28f, 32f)
            cone(10f, 10f)
        },
        make("ركن الزاوية", "الموقف في الزاوية البعيدة بين السيارات والجدار", 52f, 30f, 5f, 22f, 0f,
            Slot(46.5f, 7f, 5.6f, 2.8f, Q), 60) {
            wall(30f, 3f, 52f, 3f, 0.8f)
            wall(49.4f, 3f, 49.4f, 12f, 1f)
            car(36.3f, 7f, Q, 1)
            car(38.85f, 7f, Q, 4)
            car(41.4f, 7f, Q, 7)
            car(43.95f, 7f, Q, 10)
            wall(24f, 14f, 44f, 14f, 0.8f)
            barrel(32f, 19f, 0)
            barrel(40f, 23f, 1)
            tree(16f, 10f)
            cone(26f, 24f)
        },
        make("الجسر الضيق", "اعبر الجسر بين الجدارين ثم ادخل الموقف المائل للأعلى", 62f, 30f, 4f, 15f, 0f,
            Slot(52f, 7f, 5.6f, 2.8f, Q), 65) {
            wall(14f, 11.2f, 46f, 11.2f, 0.8f)
            wall(14f, 18.8f, 46f, 18.8f, 0.8f)
            cone(24f, 13.5f)
            cone(32f, 16.5f)
            cone(40f, 13.5f)
            wall(30f, 3f, 62f, 3f, 0.8f)
            car(41.8f, 7f, Q, 1)
            car(44.35f, 7f, Q, 4)
            car(46.9f, 7f, Q, 7)
            car(49.45f, 7f, Q, 10)
            car(54.55f, 7f, Q, 16)
            car(57.1f, 7f, Q, 19)
            tree(52f, 22f)
            barrel(56f, 16f, 1)
        },
        make("حقل الأشجار", "تعرّج بين الأشجار ثم اركن في الفراغ النهائي", 66f, 32f, 4f, 16f, 0f,
            Slot(58f, 16f, 5.8f, 3f, 0f), 60) {
            tree(14f, 9f)
            tree(14f, 23f)
            tree(21f, 16f)
            tree(28f, 8f)
            tree(28f, 24f)
            tree(35f, 16f)
            tree(42f, 9f)
            tree(42f, 23f)
            tree(49f, 16f)
            car(58f, 11.2f, 0f, 2)
            car(58f, 20.8f, 0f, 5)
            wall(62.8f, 9f, 62.8f, 23f, 1f)
            cone(18f, 4f)
            cone(18f, 28f)
            barrel(38f, 3f, 1)
        },
        make("حول المبنى", "دُر حول المبنى الكبير واركن على جانب الشارع", 66f, 42f, 5f, 6f, 0f,
            Slot(61f, 22f, 6.2f, 2.8f, Q), 75) {
            wall(18f, 21f, 46f, 21f, 13f)
            car(61f, 9.6f, Q, 1)
            car(61f, 14.4f, Q, 4)
            car(61f, 29.6f, Q, 7)
            car(61f, 34.4f, Q, 10)
            tree(8f, 30f)
            tree(10f, 12f)
            cone(52f, 36f)
            barrel(52f, 6f, 1)
        },
        make("المحطة", "مرّ بين المضخات واركن في المرآب الجانبي", 62f, 34f, 4f, 17f, 0f,
            Slot(49f, 17f, 5.6f, 3f, 0f), 70) {
            wall(40f, 13.6f, 56f, 13.6f, 0.6f)
            wall(40f, 20.4f, 56f, 20.4f, 0.6f)
            wall(56.4f, 13f, 56.4f, 21f, 1f)
            barrel(14f, 9f, 0)
            barrel(14f, 11f, 0)
            barrel(14f, 23f, 1)
            barrel(14f, 25f, 1)
            barrel(26f, 12f, 0)
            barrel(26f, 14f, 0)
            barrel(26f, 20f, 1)
            barrel(26f, 22f, 1)
            cone(34f, 17f)
            tree(8f, 6f)
            tree(48f, 6f)
            tree(48f, 29f)
            mover(20f, 17f, Q, 3, 0f, 5f, 0.8f, 0f)
        },
        make("بين الأشجار", "موقف ضيّق تحيط به الأشجار — الدقة مطلوبة", 54f, 30f, 5f, 20f, 0f,
            Slot(27f, 7f, 5.6f, 2.9f, Q), 60) {
            wall(0f, 3f, 54f, 3f, 0.8f)
            tree(8.4f, 7f)
            tree(13.6f, 7f)
            tree(18.8f, 7f)
            tree(24f, 7f)
            tree(30.2f, 7f)
            tree(35.4f, 7f)
            tree(40.6f, 7f)
            tree(45.8f, 7f)
            cone(14f, 16f)
            cone(24f, 22f)
            barrel(36f, 16f, 1)
            barrel(44f, 22f, 0)
            tree(20f, 26f)
        },
        make("الزاوية ٤٥", "اركن بزاوية ٤٥ درجة في الفراغ بين السيارات", 58f, 30f, 6f, 22f, 0f,
            Slot(29f, 9f, 5.6f, 2.8f, 0.785f), 55) {
            wall(0f, 3.3f, 58f, 3.3f, 1f)
            car(8.6f, 9f, 0.785f, 1)
            car(12f, 9f, 0.785f, 4)
            car(15.4f, 9f, 0.785f, 7)
            car(18.8f, 9f, 0.785f, 10)
            car(22.2f, 9f, 0.785f, 13)
            car(25.6f, 9f, 0.785f, 16)
            car(32.4f, 9f, 0.785f, 22)
            car(35.8f, 9f, 0.785f, 25)
            car(39.2f, 9f, 0.785f, 28)
            car(42.6f, 9f, 0.785f, 31)
            car(46f, 9f, 0.785f, 34)
            car(49.4f, 9f, 0.785f, 37)
            car(8f, 26f, -Q, 1)
            car(10.55f, 26f, -Q, 4)
            car(13.1f, 26f, -Q, 7)
            car(15.65f, 26f, -Q, 10)
            car(18.2f, 26f, -Q, 13)
            car(20.75f, 26f, -Q, 16)
            car(23.3f, 26f, -Q, 19)
            car(25.85f, 26f, -Q, 22)
            car(28.4f, 26f, -Q, 25)
            car(30.95f, 26f, -Q, 28)
            car(33.5f, 26f, -Q, 31)
            car(36.05f, 26f, -Q, 34)
            car(38.6f, 26f, -Q, 37)
            car(41.15f, 26f, -Q, 40)
            car(43.7f, 26f, -Q, 43)
            car(46.25f, 26f, -Q, 46)
            car(48.8f, 26f, -Q, 49)
            tree(46f, 17f)
            cone(20f, 18f)
            cone(38f, 15f)
        },
        make("الميناء", "اعبر بين الحاويات الضخمة واركن عند الرصيف", 66f, 38f, 4f, 19f, 0f,
            Slot(59f, 19f, 5.8f, 3f, 0f), 75) {
            wall(12f, 8f, 22f, 8f, 3.2f)
            wall(12f, 30f, 22f, 30f, 3.2f)
            wall(27f, 19f, 37f, 19f, 3.2f)
            wall(42f, 8f, 52f, 8f, 3.2f)
            wall(42f, 30f, 52f, 30f, 3.2f)
            car(59f, 13.4f, 0f, 3)
            car(59f, 24.6f, 0f, 6)
            wall(63.6f, 11f, 63.6f, 27f, 1f)
            barrel(18f, 19f, 1)
            barrel(32f, 10f, 0)
            barrel(32f, 28f, 1)
            cone(46f, 19f)
        },
        make("التقاطع", "اعبر التقاطع بين السيارات المتحركة بتوقيت دقيق", 62f, 36f, 4f, 18f, 0f,
            Slot(55f, 18f, 5.8f, 3f, 0f), 75) {
            wall(40f, 0f, 40f, 10.5f, 0.8f)
            wall(40f, 25.5f, 40f, 36f, 0.8f)
            car(55f, 12.2f, 0f, 2)
            car(55f, 23.8f, 0f, 7)
            wall(59.6f, 10f, 59.6f, 26f, 1f)
            mover(22f, 18f, Q, 0, 0f, 10f, 0.8f, 0f)
            mover(31f, 18f, -Q, 4, 0f, 10f, 0.7f, P)
            cone(12f, 8f)
            cone(12f, 28f)
            tree(46f, 5f)
            tree(46f, 31f)
        },
        make("الشارع الجانبي", "ادخل الشارع الجانبي الضيق واركن في نهايته", 58f, 34f, 5f, 28f, 0f,
            Slot(34f, 7f, 6f, 3.2f, Q), 70) {
            wall(0f, 22f, 31f, 22f, 0.8f)
            wall(37f, 22f, 58f, 22f, 0.8f)
            wall(31f, 2f, 31f, 22f, 0.8f)
            wall(37f, 2f, 37f, 22f, 0.8f)
            wall(31f, 2f, 37f, 2f, 0.8f)
            barrel(48f, 28f, 1)
            barrel(20f, 29f, 0)
            cone(14f, 26f)
            tree(50f, 30f)
        },
        make("القناة المائلة", "اسلك الممر المائل بين الجدارين نحو الموقف", 62f, 36f, 5f, 31f, -0.785f,
            Slot(54f, 9f, 5.8f, 3f, 0f), 70) {
            wall(12f, 23f, 30f, 5f, 0.8f)
            wall(16f, 34f, 40f, 10f, 0.8f)
            car(54f, 4.8f, 0f, 3)
            car(54f, 13.2f, 0f, 6)
            wall(59.6f, 3f, 59.6f, 15f, 1f)
            cone(8f, 20f)
            barrel(40f, 24f, 1)
            tree(50f, 28f)
        },
        make("زحام الليل", "الليل وازدحام السيارات... تحرّك بحذر", 62f, 34f, 4f, 17f, 0f,
            Slot(42.5f, 7f, 5.6f, 2.6f, Q), 75, 2) {
            wall(0f, 3f, 62f, 3f, 0.8f)
            car(2.5f, 7f, Q, 1)
            car(5f, 7f, Q, 4)
            car(7.5f, 7f, Q, 7)
            car(10f, 7f, Q, 10)
            car(12.5f, 7f, Q, 13)
            car(15f, 7f, Q, 16)
            car(17.5f, 7f, Q, 19)
            car(20f, 7f, Q, 22)
            car(22.5f, 7f, Q, 25)
            car(25f, 7f, Q, 28)
            car(27.5f, 7f, Q, 31)
            car(30f, 7f, Q, 34)
            car(32.5f, 7f, Q, 37)
            car(35f, 7f, Q, 40)
            car(37.5f, 7f, Q, 43)
            car(40f, 7f, Q, 46)
            car(45f, 7f, Q, 52)
            car(47.5f, 7f, Q, 55)
            car(50f, 7f, Q, 58)
            car(52.5f, 7f, Q, 61)
            car(55f, 7f, Q, 64)
            car(57.5f, 7f, Q, 67)
            car(2.5f, 27f, -Q, 1)
            car(5f, 27f, -Q, 4)
            car(7.5f, 27f, -Q, 7)
            car(10f, 27f, -Q, 10)
            car(12.5f, 27f, -Q, 13)
            car(15f, 27f, -Q, 16)
            car(17.5f, 27f, -Q, 19)
            car(20f, 27f, -Q, 22)
            car(22.5f, 27f, -Q, 25)
            car(25f, 27f, -Q, 28)
            car(27.5f, 27f, -Q, 31)
            car(30f, 27f, -Q, 34)
            car(32.5f, 27f, -Q, 37)
            car(35f, 27f, -Q, 40)
            car(37.5f, 27f, -Q, 43)
            car(40f, 27f, -Q, 46)
            car(42.5f, 27f, -Q, 49)
            car(45f, 27f, -Q, 52)
            car(47.5f, 27f, -Q, 55)
            car(50f, 27f, -Q, 58)
            car(52.5f, 27f, -Q, 61)
            car(55f, 27f, -Q, 64)
            car(57.5f, 27f, -Q, 67)
            mover(26f, 17f, Q, 3, 0f, 5f, 0.9f, 0f)
            mover(50f, 17f, -Q, 6, 0f, 5f, 0.8f, P)
            barrel(14f, 14f, 1)
            barrel(36f, 21f, 0)
            tree(58f, 17f)
        },
        make("المطر الغزير", "المطر والطريق زلق... اركن بين السيارتين", 58f, 30f, 4f, 18f, 0f,
            Slot(44.3f, 7f, 5.4f, 2.4f, Q), 75, 3) {
            wall(24f, 3f, 58f, 3f, 0.8f)
            car(29.9f, 7f, Q, 1)
            car(32.3f, 7f, Q, 4)
            car(34.7f, 7f, Q, 7)
            car(37.1f, 7f, Q, 10)
            car(39.5f, 7f, Q, 13)
            car(41.9f, 7f, Q, 16)
            car(46.7f, 7f, Q, 22)
            car(49.1f, 7f, Q, 25)
            car(51.5f, 7f, Q, 28)
            car(53.9f, 7f, Q, 31)
            mover(18f, 16f, Q, 2, 0f, 6f, 0.9f, 0f)
            mover(32f, 16f, 0f, 5, 5f, 0f, 0.8f, 1.5f)
            barrel(26f, 24f, 1)
            barrel(40f, 22f, 0)
            cone(10f, 10f)
            cone(10f, 26f)
            tree(52f, 20f)
        },
        make("مثلث الركن", "زاوية ٦٠ درجة بين صفين من السيارات", 60f, 30f, 6f, 23f, 0f,
            Slot(30f, 9f, 5.6f, 2.8f, 1.05f), 60) {
            wall(0f, 3.3f, 60f, 3.3f, 1f)
            car(12f, 9f, 1.05f, 1)
            car(15f, 9f, 1.05f, 4)
            car(18f, 9f, 1.05f, 7)
            car(21f, 9f, 1.05f, 10)
            car(24f, 9f, 1.05f, 13)
            car(27f, 9f, 1.05f, 16)
            car(33f, 9f, 1.05f, 22)
            car(36f, 9f, 1.05f, 25)
            car(39f, 9f, 1.05f, 28)
            car(42f, 9f, 1.05f, 31)
            car(45f, 9f, 1.05f, 34)
            car(48f, 9f, 1.05f, 37)
            car(6f, 27f, -Q, 1)
            car(8.55f, 27f, -Q, 4)
            car(11.1f, 27f, -Q, 7)
            car(13.65f, 27f, -Q, 10)
            car(16.2f, 27f, -Q, 13)
            car(18.75f, 27f, -Q, 16)
            car(21.3f, 27f, -Q, 19)
            car(23.85f, 27f, -Q, 22)
            car(26.4f, 27f, -Q, 25)
            car(28.95f, 27f, -Q, 28)
            car(31.5f, 27f, -Q, 31)
            car(34.05f, 27f, -Q, 34)
            car(36.6f, 27f, -Q, 37)
            car(39.15f, 27f, -Q, 40)
            car(41.7f, 27f, -Q, 43)
            car(44.25f, 27f, -Q, 46)
            car(46.8f, 27f, -Q, 49)
            car(49.35f, 27f, -Q, 52)
            car(51.9f, 27f, -Q, 55)
            tree(46f, 18f)
            tree(12f, 17f)
            cone(34f, 20f)
        },
        make("الشبكة", "تنقّل بين شبكة الأعمدة حتى تصل إلى الفراغ", 64f, 34f, 4f, 17f, 0f,
            Slot(57f, 17f, 5.6f, 2.8f, 0f), 65) {
            wall(14f, 8.3f, 14f, 9.7f, 1.4f)
            wall(14f, 16.3f, 14f, 17.7f, 1.4f)
            wall(14f, 24.3f, 14f, 25.7f, 1.4f)
            wall(22f, 8.3f, 22f, 9.7f, 1.4f)
            wall(22f, 16.3f, 22f, 17.7f, 1.4f)
            wall(22f, 24.3f, 22f, 25.7f, 1.4f)
            wall(30f, 8.3f, 30f, 9.7f, 1.4f)
            wall(30f, 16.3f, 30f, 17.7f, 1.4f)
            wall(30f, 24.3f, 30f, 25.7f, 1.4f)
            wall(38f, 8.3f, 38f, 9.7f, 1.4f)
            wall(38f, 16.3f, 38f, 17.7f, 1.4f)
            wall(38f, 24.3f, 38f, 25.7f, 1.4f)
            wall(46f, 8.3f, 46f, 9.7f, 1.4f)
            wall(46f, 16.3f, 46f, 17.7f, 1.4f)
            wall(46f, 24.3f, 46f, 25.7f, 1.4f)
            car(57f, 6.8f, 0f, 2)
            car(57f, 9.35f, 0f, 5)
            car(57f, 11.9f, 0f, 8)
            car(57f, 14.45f, 0f, 11)
            car(57f, 19.55f, 0f, 17)
            car(57f, 22.1f, 0f, 20)
            car(57f, 24.65f, 0f, 23)
            car(57f, 27.2f, 0f, 26)
            wall(61.4f, 0f, 61.4f, 34f, 0.8f)
            cone(8f, 9f)
            cone(8f, 25f)
        },
        make("البوابة المتحركة", "اعبر البوابة حين تنفتح بين السيارات العابرة", 64f, 34f, 4f, 17f, 0f,
            Slot(52f, 7f, 5.6f, 2.6f, Q), 75) {
            wall(28f, 0f, 28f, 12f, 0.8f)
            wall(28f, 22f, 28f, 34f, 0.8f)
            wall(34f, 3f, 64f, 3f, 0.8f)
            car(42.4f, 7f, Q, 1)
            car(44.8f, 7f, Q, 4)
            car(47.2f, 7f, Q, 7)
            car(49.6f, 7f, Q, 10)
            car(54.4f, 7f, Q, 16)
            car(56.8f, 7f, Q, 19)
            car(59.2f, 7f, Q, 22)
            mover(32f, 17f, Q, 3, 0f, 9f, 0.9f, 0f)
            mover(42f, 19f, 0f, 6, 6f, 0f, 0.7f, 1.5f)
            cone(10f, 10f)
            cone(10f, 24f)
            barrel(36f, 29f, 1)
            tree(58f, 24f)
        },
        make("الأفعى", "اتبع الطريق المتعرّج ثم اركن في آخره", 60f, 39f, 4f, 4.7f, 0f,
            Slot(11f, 34f, 5.8f, 3f, P), 85) {
            wall(0f, 9.6f, 44f, 9.6f, 0.8f)
            wall(16f, 19.4f, 60f, 19.4f, 0.8f)
            wall(0f, 29.2f, 44f, 29.2f, 0.8f)
            cone(26f, 6f)
            cone(34f, 14.5f)
            cone(18f, 24f)
            barrel(40f, 24f, 1)
            barrel(30f, 34f, 0)
            car(3.6f, 34f, 0f, 5)
        },
        make("الفخ", "اخرج من الصندوق أولًا ثم اتجه إلى الموقف", 58f, 30f, 9f, 15f, P,
            Slot(48f, 24f, 5.8f, 3f, 0f), 80) {
            wall(3f, 7f, 21f, 7f, 0.8f)
            wall(3f, 23f, 21f, 23f, 0.8f)
            wall(3f, 7f, 3f, 23f, 0.8f)
            wall(21f, 7f, 21f, 12f, 0.8f)
            wall(21f, 18f, 21f, 23f, 0.8f)
            car(48f, 17.6f, 0f, 3)
            wall(52.5f, 19f, 52.5f, 29f, 1f)
            barrel(32f, 10f, 1)
            barrel(34f, 22f, 0)
            cone(40f, 15f)
            tree(30f, 16f)
        },
        make("الركن الخلفي", "الموقف خلفك... استدر ثم ارجع إليه", 54f, 28f, 36f, 14f, 0f,
            Slot(14f, 4.6f, 6f, 2.7f, 0f), 65) {
            wall(0f, 1.5f, 54f, 1.5f, 1f)
            car(3.9f, 4.6f, 0f, 1)
            car(8.7f, 4.6f, 0f, 4)
            car(19.3f, 4.6f, 0f, 7)
            car(24.1f, 4.6f, 0f, 10)
            car(28.9f, 4.6f, 0f, 13)
            car(33.7f, 4.6f, 0f, 16)
            car(38.5f, 4.6f, 0f, 19)
            car(43.3f, 4.6f, 0f, 22)
            car(10f, 23.6f, P, 2)
            car(18f, 23.6f, P, 5)
            car(26f, 23.6f, P, 8)
            car(44f, 23.6f, P, 11)
            tree(47f, 13f)
            cone(30f, 12f)
            barrel(22f, 14f, 1)
        },
        make("الطريق الجبلي", "اتبع المنعطفات الثلجية حتى نهاية الطريق", 72f, 36f, 4f, 18f, 0f,
            Slot(66f, 20.6f, 5.8f, 3.2f, 0f), 80) {
            wall(8f, 14f, 11f, 16.93f, 0.8f)
            wall(8f, 22f, 11f, 24.93f, 0.8f)
            wall(11f, 16.93f, 14f, 19.453f, 0.8f)
            wall(11f, 24.93f, 14f, 27.453f, 0.8f)
            wall(14f, 19.453f, 17f, 21.218f, 0.8f)
            wall(14f, 27.453f, 17f, 29.218f, 0.8f)
            wall(17f, 21.218f, 20f, 21.98f, 0.8f)
            wall(17f, 29.218f, 20f, 29.98f, 0.8f)
            wall(20f, 21.98f, 23f, 21.633f, 0.8f)
            wall(20f, 29.98f, 23f, 29.633f, 0.8f)
            wall(23f, 21.633f, 26f, 20.225f, 0.8f)
            wall(23f, 29.633f, 26f, 28.225f, 0.8f)
            wall(26f, 20.225f, 29f, 17.951f, 0.8f)
            wall(26f, 28.225f, 29f, 25.951f, 0.8f)
            wall(29f, 17.951f, 32f, 15.129f, 0.8f)
            wall(29f, 25.951f, 32f, 23.129f, 0.8f)
            wall(32f, 15.129f, 35f, 12.15f, 0.8f)
            wall(32f, 23.129f, 35f, 20.15f, 0.8f)
            wall(35f, 12.15f, 38f, 9.428f, 0.8f)
            wall(35f, 20.15f, 38f, 17.428f, 0.8f)
            wall(38f, 9.428f, 41f, 7.341f, 0.8f)
            wall(38f, 17.428f, 41f, 15.341f, 0.8f)
            wall(41f, 7.341f, 44f, 6.18f, 0.8f)
            wall(41f, 15.341f, 44f, 14.18f, 0.8f)
            wall(44f, 6.18f, 47f, 6.106f, 0.8f)
            wall(44f, 14.18f, 47f, 14.106f, 0.8f)
            wall(47f, 6.106f, 50f, 7.129f, 0.8f)
            wall(47f, 14.106f, 50f, 15.129f, 0.8f)
            wall(50f, 7.129f, 53f, 9.107f, 0.8f)
            wall(50f, 15.129f, 53f, 17.107f, 0.8f)
            wall(53f, 9.107f, 56f, 11.765f, 0.8f)
            wall(53f, 17.107f, 56f, 19.765f, 0.8f)
            car(66f, 15.4f, 0f, 4)
            car(66f, 25.8f, 0f, 7)
            wall(70.6f, 13f, 70.6f, 28f, 1f)
            tree(40f, 4f)
            tree(24f, 32f)
            barrel(10f, 28f, 1)
        },
        make("العاصفة", "ليل ومطر وسيارات تعبر... أصعب مناورة", 64f, 34f, 4f, 26f, 0f,
            Slot(52f, 7f, 5.4f, 2.4f, Q), 80, 2) {
            wall(36f, 3f, 64f, 3f, 0.8f)
            car(42.4f, 7f, Q, 1)
            car(44.8f, 7f, Q, 4)
            car(47.2f, 7f, Q, 7)
            car(49.6f, 7f, Q, 10)
            car(54.4f, 7f, Q, 16)
            car(56.8f, 7f, Q, 19)
            car(59.2f, 7f, Q, 22)
            cone(10f, 22f)
            cone(15f, 28f)
            cone(20f, 22f)
            cone(25f, 28f)
            mover(32f, 19f, Q, 2, 0f, 8f, 0.9f, 0f)
            mover(44f, 17f, 0f, 6, 6f, 0f, 0.8f, 1.5f)
            barrel(36f, 30f, 1)
            barrel(48f, 27f, 0)
            tree(58f, 22f)
        },
        make("التحدي الأخير", "بوابة ضيقة ومخاريط وسيارات متحركة وموقف صغير", 72f, 38f, 4f, 30f, 0f,
            Slot(58f, 7f, 5.3f, 2.35f, Q), 95, 2) {
            wall(20f, 0f, 20f, 15f, 0.8f)
            wall(20f, 23f, 20f, 38f, 0.8f)
            wall(40f, 3f, 72f, 3f, 0.8f)
            car(48.6f, 7f, Q, 1)
            car(50.95f, 7f, Q, 4)
            car(53.3f, 7f, Q, 7)
            car(55.65f, 7f, Q, 10)
            car(60.35f, 7f, Q, 16)
            car(62.7f, 7f, Q, 19)
            car(65.05f, 7f, Q, 22)
            cone(8f, 24f)
            cone(13f, 30f)
            cone(8f, 35f)
            cone(28f, 25f)
            cone(33f, 31f)
            cone(38f, 25f)
            mover(30f, 18f, Q, 3, 0f, 8f, 0.9f, 0f)
            mover(46f, 20f, 0f, 6, 7f, 0f, 0.8f, 1.5f)
            barrel(44f, 31f, 1)
            barrel(54f, 28f, 0)
            tree(66f, 22f)
            tree(66f, 30f)
        }

    )

    /** floor id for each of the 52 levels (0 = asphalt). */
    private val floorMap = intArrayOf(
        0, 9, 11, 8, 7, 14, 2, 10, 1, 3, 5, 4, 16, 12, 13, 7, 19, 18, 2, 17, 6, 15, 4, 1,
        15, 16, 12, 18, 8, 13, 9, 14, 19, 17, 10, 1, 11, 6, 5, 2, 15, 4, 7, 14, 16, 5, 13, 18, 12, 15, 3, 6
    )

    val all: List<Level> = (classic + extra).also { l -> for (i in l.indices) l[i].floor = floorMap[i] }
}
