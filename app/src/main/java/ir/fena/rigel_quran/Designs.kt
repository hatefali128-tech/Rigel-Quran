package ir.fena.rigel_quran

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View
import java.util.Random

private fun Random.range(a: Float, b: Float) = a + nextFloat() * (b - a)
private fun alphaOf(c: Int, a: Int) = (c and 0x00FFFFFF) or (a shl 24)
private fun seeded(id: Int, salt: Int) = Random(id * 2654435761L + salt * 1000003L).apply { nextLong() }

private fun hsl(h: Float, s: Float, l: Float): Int {
    val a = s * minOf(l, 1f - l)
    fun f(n: Int): Int {
        val k = (n + ((h % 360f) + 360f) % 360f / 30f) % 12f
        return ((l - a * maxOf(-1f, minOf(k - 3f, 9f - k, 1f))) * 255f + 0.5f).toInt()
    }
    return Color.rgb(f(0), f(8), f(4))
}

/** رنگ‌ها از روی شمارهٔ طرح: زمینه همیشه تیره، متن روشن و مکملِ زمینه */
object SmartColors {
    class Scheme(val background: Int, val text: Int, val translation: Int, val accent: Int,
                 val info: Int, val background2: Int, val glow: Int)

    fun at(id: Int): Scheme {
        val r = seeded(id, 1)
        val h = r.range(0f, 360f)
        val comp = h + 180f + r.range(-35f, 35f)
        return Scheme(
            background = hsl(h, r.range(0.45f, 0.85f), r.range(0.035f, 0.08f)),
            text = hsl(comp, r.range(0.45f, 0.95f), r.range(0.86f, 0.92f)),
            translation = hsl(comp + r.range(35f, 70f), r.range(0.25f, 0.6f), 0.88f),
            accent = hsl(h + r.range(40f, 150f), r.range(0.65f, 0.95f), 0.62f),
            info = hsl(comp - 30f, 0.8f, 0.72f),
            background2 = hsl(h + r.range(-50f, 50f), r.range(0.5f, 0.85f), r.range(0.08f, 0.14f)),
            glow = hsl(h + r.range(-110f, 110f), 0.85f, 0.5f)
        )
    }
}

/** ۱۱۰ طرح اسلیمیِ متفاوت؛ هر طرح یک کاشیِ شفاف و بی‌درز است که تکرار می‌شود */
object Arabesque {
    const val COUNT = 110

    fun tile(design: Int, size: Int, color: Int): Bitmap {
        // ۴ تقارن × ۴ شمسه × ۴ ترنج × ۲ ساقه = ۱۲۸ ترکیب؛ ۱۱۰ تای آن بدون تکرار
        val id = Math.floorMod(design, COUNT) * 37 % 128
        val folds = intArrayOf(6, 8, 10, 12)[id and 3]
        val center = (id shr 2) and 3
        val corner = (id shr 4) and 3
        val stem = (id shr 6) and 1

        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = size.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = s * 0.014f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        stems(c, p, s, stem)

        c.save()
        c.translate(s / 2, s / 2)
        medallion(c, p, s * 0.31f, folds, center)
        c.restore()

        // ترنج در چهار گوشه؛ چهار ربع در تکرار کاشی کامل می‌شوند
        for (x in 0..1) for (y in 0..1) {
            c.save()
            c.translate(x * s, y * s)
            cornerMotif(c, p, s * 0.2f, corner)
            c.restore()
        }
        return bmp
    }

    /** شمسهٔ میانی */
    private fun medallion(c: Canvas, p: Paint, r: Float, n: Int, type: Int) {
        val step = 360f / n
        val w = r * 3.2f / n
        val path = Path()
        when (type) {
            0 -> { // گل‌برگ‌ها
                path.moveTo(0f, -r * 0.22f)
                path.cubicTo(w, -r * 0.45f, w * 0.7f, -r * 0.85f, 0f, -r)
                path.cubicTo(-w * 0.7f, -r * 0.85f, -w, -r * 0.45f, 0f, -r * 0.22f)
                repeat(n) { c.drawPath(path, p); c.rotate(step) }
                c.drawCircle(0f, 0f, r * 0.14f, p)
            }
            1 -> { // ستاره
                path.moveTo(0f, -r)
                path.quadTo(w * 0.15f, -r * 0.72f, w * 0.55f, -r * 0.6f)
                path.moveTo(0f, -r)
                path.quadTo(-w * 0.15f, -r * 0.72f, -w * 0.55f, -r * 0.6f)
                path.moveTo(-w * 0.55f, -r * 0.6f)
                path.lineTo(0f, -r * 0.3f)
                path.lineTo(w * 0.55f, -r * 0.6f)
                repeat(n) { c.drawPath(path, p); c.rotate(step) }
                c.drawCircle(0f, 0f, r * 0.18f, p)
            }
            2 -> { // کنگره
                path.moveTo(-w * 0.62f, -r * 0.72f)
                path.cubicTo(-w * 0.6f, -r * 1.08f, w * 0.6f, -r * 1.08f, w * 0.62f, -r * 0.72f)
                repeat(n) {
                    c.drawPath(path, p)
                    c.drawCircle(0f, -r * 0.62f, r * 0.055f, p)
                    c.rotate(step)
                }
                c.drawCircle(0f, 0f, r * 0.46f, p)
                c.drawCircle(0f, 0f, r * 0.2f, p)
            }
            else -> { // پیچک
                path.moveTo(0f, -r * 0.16f)
                path.cubicTo(-w * 0.2f, -r * 0.6f, w * 0.2f, -r, w * 0.75f, -r * 0.88f)
                path.cubicTo(w * 1.15f, -r * 0.74f, w * 0.8f, -r * 0.5f, w * 0.48f, -r * 0.66f)
                repeat(n) { c.drawPath(path, p); c.rotate(step) }
                c.drawCircle(0f, 0f, r * 0.16f, p)
            }
        }
    }

    /** ترنج گوشه */
    private fun cornerMotif(c: Canvas, p: Paint, r: Float, type: Int) {
        val path = Path()
        when (type) {
            0 -> { // گل هشت‌پر
                path.moveTo(0f, -r * 0.3f)
                path.quadTo(r * 0.38f, -r * 0.7f, 0f, -r)
                path.quadTo(-r * 0.38f, -r * 0.7f, 0f, -r * 0.3f)
                repeat(8) { c.drawPath(path, p); c.rotate(45f) }
            }
            1 -> { // شمسهٔ هشت‌گوش
                val a = r * 0.62f
                path.moveTo(-a, -a); path.lineTo(a, -a); path.lineTo(a, a); path.lineTo(-a, a); path.close()
                c.drawPath(path, p)
                c.rotate(45f); c.drawPath(path, p); c.rotate(-45f)
                c.drawCircle(0f, 0f, r * 0.28f, p)
            }
            2 -> { // دایره و قطره
                c.drawCircle(0f, 0f, r * 0.34f, p)
                path.moveTo(0f, -r)
                path.cubicTo(r * 0.3f, -r * 0.7f, r * 0.22f, -r * 0.46f, 0f, -r * 0.46f)
                path.cubicTo(-r * 0.22f, -r * 0.46f, -r * 0.3f, -r * 0.7f, 0f, -r)
                repeat(4) { c.drawPath(path, p); c.rotate(90f) }
            }
            else -> { // چهار اسلیمی
                path.moveTo(0f, 0f)
                path.cubicTo(r * 0.1f, -r * 0.55f, r * 0.45f, -r * 0.95f, r * 0.75f, -r * 0.72f)
                path.cubicTo(r * 0.95f, -r * 0.5f, r * 0.62f, -r * 0.34f, r * 0.5f, -r * 0.52f)
                repeat(4) { c.drawPath(path, p); c.rotate(90f) }
            }
        }
    }

    /** ساقه‌ها و برگ‌هایی که شمسه و ترنج‌ها را به هم وصل می‌کنند */
    private fun stems(c: Canvas, p: Paint, s: Float, type: Int) {
        val path = Path()
        if (type == 0) {
            path.moveTo(s * 0.18f, -s * 0.2f)
            path.cubicTo(s * 0.3f, -s * 0.28f, s * 0.22f, -s * 0.42f, s * 0.36f, -s * 0.36f)
            path.moveTo(s * 0.2f, -s * 0.18f)
            path.cubicTo(s * 0.28f, -s * 0.3f, s * 0.42f, -s * 0.22f, s * 0.36f, -s * 0.36f)
        } else {
            // تا لبهٔ کاشی؛ در کاشیِ کناری ادامه پیدا می‌کند
            path.moveTo(0f, -s * 0.31f)
            path.cubicTo(s * 0.1f, -s * 0.38f, -s * 0.1f, -s * 0.43f, 0f, -s * 0.5f)
            path.moveTo(0f, -s * 0.39f)
            path.quadTo(s * 0.13f, -s * 0.36f, s * 0.14f, -s * 0.46f)
            path.moveTo(0f, -s * 0.39f)
            path.quadTo(-s * 0.13f, -s * 0.36f, -s * 0.14f, -s * 0.46f)
        }
        c.save()
        c.translate(s / 2, s / 2)
        repeat(4) { c.drawPath(path, p); c.rotate(90f) }
        c.restore()
    }
}

/** کاشی‌های بی‌درز؛ نوع ۰ همان اسلیمی‌های قبلی است */
object Patterns {
    const val COUNT = 12

    fun tile(type: Int, design: Int, s: Int, color: Int): Bitmap {
        if (type == 0) return Arabesque.tile(design, s, color)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val f = s.toFloat()
        val h = f / 2
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; style = Paint.Style.STROKE; strokeWidth = f * 0.016f
        }
        val path = Path()
        fun line(vararg v: Float) {
            path.reset(); path.moveTo(v[0], v[1])
            for (i in 2 until v.size step 2) path.lineTo(v[i], v[i + 1])
            c.drawPath(path, p)
        }
        fun lattice(draw: (Float, Float) -> Unit) {
            for (x in 0..1) for (y in 0..1) draw(x * f, y * f)
            draw(h, h)
        }
        when (type) {
            1 -> lattice { x, y -> // خاتم: ستارهٔ هشت‌پر
                val a = f * 0.2f
                repeat(2) {
                    c.save(); c.rotate(it * 45f, x, y); c.drawRect(x - a, y - a, x + a, y + a, p); c.restore()
                }
                c.drawCircle(x, y, a * 0.4f, p)
            }
            2 -> { // موج ژاپنی
                val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
                for (row in -2..7) for (col in -1..2) {
                    val x = col * f + if (row % 2 != 0) h else 0f
                    val y = row * f / 4
                    c.drawCircle(x, y, h, clear)
                    for (k in 1..4) c.drawCircle(x, y, h * k / 4f - p.strokeWidth, p)
                }
            }
            3 -> lattice { x, y -> c.drawCircle(x, y, h, p) }   // گل زندگی
            4 -> { // مراکشی
                for (k in floatArrayOf(0.12f, 0.24f)) {
                    path.reset(); path.moveTo(h, 0f)
                    path.quadTo(h + f * k, h - f * k, f, h); path.quadTo(h + f * k, h + f * k, h, f)
                    path.quadTo(h - f * k, h + f * k, 0f, h); path.quadTo(h - f * k, h - f * k, h, 0f)
                    c.drawPath(path, p)
                }
                lattice { x, y -> c.drawCircle(x, y, f * 0.06f, p) }
            }
            5 -> { // لوزی تو در تو
                for (k in 1..3) { val a = h * k / 3f; line(h, h - a, h + a, h, h, h + a, h - a, h, h, h - a) }
                line(0f, 0f, f, f); line(f, 0f, 0f, f)
            }
            6 -> for (row in -1..4) { // زیگزاگ
                val y = row * f / 4
                line(0f, y, f / 4, y + f / 8, h, y, f * 0.75f, y + f / 8, f, y)
            }
            7 -> { // هشت‌ضلعی و مربع
                val a = f * 0.29f
                line(a, 0f, f - a, 0f, f, a, f, f - a, f - a, f, a, f, 0f, f - a, 0f, a, a, 0f)
                lattice { x, y -> c.drawCircle(x, y, f * 0.08f, p) }
            }
            8 -> for (x in 0..1) for (y in 0..1) for (k in 1..3) { // حصیری
                val o = h * k / 4f
                if ((x + y) % 2 == 0) line(x * h + f * 0.04f, y * h + o, x * h + h - f * 0.04f, y * h + o)
                else line(x * h + o, y * h + f * 0.04f, x * h + o, y * h + h - f * 0.04f)
            }
            9 -> { // خال‌های نرم
                p.style = Paint.Style.FILL
                lattice { x, y -> c.drawCircle(x, y, f * 0.07f, p) }
            }
            10 -> { // مسیرهای پیچان
                val r = seeded(design, 5)
                val q = f / 4
                for (i in 0..3) for (j in 0..3) {
                    c.save(); c.translate(i * q, j * q)
                    c.rotate(if (r.nextBoolean()) 90f else 0f, q / 2, q / 2)
                    c.drawArc(-q / 2, -q / 2, q / 2, q / 2, 0f, 90f, false, p)
                    c.drawArc(q / 2, q / 2, q * 1.5f, q * 1.5f, 180f, 90f, false, p)
                    c.restore()
                }
            }
            else -> for (k in floatArrayOf(0.1f, 0.16f, 0.5f, 0.78f)) { // چهارخانه
                p.strokeWidth = f * if (k == 0.5f) 0.07f else 0.012f
                line(k * f, 0f, k * f, f); line(0f, k * f, f, k * f)
            }
        }
        return bmp
    }
}

/**
 * پس‌زمینه: تصویرِ ثابت (گرادیان، هاله، پترن) یک بار کشیده و نگه داشته می‌شود؛
 * در هر فریم فقط همان تصویر و چند ذرهٔ کم‌رنگ رسم می‌شود (۳۰ فریم).
 */
class PatternView(context: Context) : View(context) {
    private class Dot(var x: Float, var y: Float, val z: Float, val phase: Float)

    private var design = 0
    private var scheme: SmartColors.Scheme? = null
    private var back: Bitmap? = null
    private var sprite: Bitmap? = null
    private var effect = 0
    private var dots = listOf<Dot>()
    private var last = 0L
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val box = RectF()
    private val d = resources.displayMetrics.density

    fun show(design: Int, scheme: SmartColors.Scheme) {
        this.design = design
        this.scheme = scheme
        rebuild()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = rebuild()

    private fun rebuild() {
        val c = scheme ?: return
        if (width == 0 || height == 0) return
        val r = seeded(design, 2)
        val w = minOf(width, 1280)
        val h = height * w / width
        val bmp = back?.takeIf { it.width == w && it.height == h }
            ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)

        fun fill(shader: Shader) { p.shader = shader; cv.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p) }
        val flip = if (r.nextBoolean()) w.toFloat() else 0f
        fill(LinearGradient(flip, 0f, w - flip, h.toFloat(),
            intArrayOf(c.background2, c.background, c.background2), null, Shader.TileMode.CLAMP))
        // هاله‌های شفافِ شبیه سحابی
        repeat(3) { i ->
            val color = if (i == 1) c.accent else c.glow
            fill(RadialGradient(r.range(0f, 1f) * w, if (i == 2) h.toFloat() else r.range(0f, 0.6f) * h,
                r.range(0.3f, 0.6f) * w, alphaOf(color, 55), alphaOf(color, 0), Shader.TileMode.CLAMP))
        }

        val type = r.nextInt(Patterns.COUNT)
        val size = (r.range(48f, 120f) * d * w / width).toInt().coerceAtLeast(48)
        p.shader = BitmapShader(Patterns.tile(type, design, size, c.accent),
            Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        p.alpha = 22 + r.nextInt(30)
        cv.save()
        if (r.nextInt(3) == 0) cv.rotate(45f, w / 2f, h / 2f)
        cv.drawRect(-w.toFloat(), -h.toFloat(), 2f * w, 2f * h, p)
        cv.restore()
        p.alpha = 255

        // تیرگیِ شفافِ بیضی پشتِ متن برای خوانایی
        cv.save()
        cv.scale(1f, h.toFloat() / w, w / 2f, h / 2f)
        p.shader = RadialGradient(w / 2f, h / 2f, w * 0.62f,
            intArrayOf(alphaOf(c.background, 185), alphaOf(c.background, 140), alphaOf(c.background, 0)),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        cv.drawCircle(w / 2f, h / 2f, w * 0.62f, p)
        cv.restore()
        back = bmp

        effect = r.nextInt(8)
        val emoji = when (effect) { 0 -> "❄"; 3 -> "✨"; 5 -> "🌸"; 6 -> "🍃"; else -> null }
        sprite = emoji?.let { e ->
            Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).also {
                val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 48f; textAlign = Paint.Align.CENTER; color = Color.WHITE
                }
                Canvas(it).drawText(e, 32f, 49f, t)
            }
        }
        val count = when (effect) { 1 -> 90; 2 -> 100; 7 -> 5; else -> 36 }
        dots = List(count) { Dot(r.nextFloat(), r.nextFloat(), r.range(0.2f, 1f), r.range(0f, 6.28f)) }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val bmp = back ?: return
        val c = scheme ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        box.set(0f, 0f, w, h)
        paint.alpha = 255
        canvas.drawBitmap(bmp, null, box, paint)

        val now = SystemClock.uptimeMillis()
        val dt = ((now - last) / 1000f).coerceIn(0f, 0.1f)
        last = now
        val t = (now % 1_000_000L) / 1000f
        for (o in dots) {
            val sway = Math.sin((t * o.z + o.phase).toDouble()).toFloat()
            when (effect) {
                0, 5, 6 -> { // برف، گلبرگ، برگ
                    o.y += dt * 0.07f * o.z; o.x += dt * 0.015f * sway
                    stamp(canvas, o.x * w, o.y * h, (8 + 20 * o.z) * d, (30 + 55 * o.z).toInt(), sway * 40f)
                }
                1 -> { // باران
                    o.y += dt * 0.9f * o.z; o.x -= dt * 0.08f * o.z
                    paint.color = alphaOf(c.translation, (25 + 45 * o.z).toInt()); paint.strokeWidth = d * o.z
                    val x = o.x * w; val y = o.y * h
                    canvas.drawLine(x, y, x - 3 * d * o.z, y + 22 * d * o.z, paint)
                }
                2 -> { // سفر در فضا
                    val dx = o.x - 0.5f; val dy = o.y - 0.5f
                    val k = 1f + dt * 0.35f * o.z
                    o.x = 0.5f + dx * k; o.y = 0.5f + dy * k
                    val far = minOf(1f, (Math.abs(dx) + Math.abs(dy)) * 1.6f)
                    paint.color = alphaOf(c.translation, (130 * far).toInt()); paint.strokeWidth = d * (0.5f + 1.5f * far)
                    canvas.drawLine(o.x * w, o.y * h, (o.x + dx * 0.05f * far) * w, (o.y + dy * 0.05f * far) * h, paint)
                }
                3 -> stamp(canvas, o.x * w, o.y * h, (6 + 16 * o.z) * d,
                    (12 + 60 * Math.abs(Math.sin((t * 0.8f + o.phase * 2).toDouble()))).toInt(), 0f)
                4 -> { // کرم شب‌تاب
                    o.x += dt * 0.025f * sway; o.y -= dt * 0.02f * o.z
                    for (k in 3 downTo 1) {
                        paint.color = alphaOf(c.accent, 54 / k)
                        canvas.drawCircle(o.x * w, o.y * h, 2.5f * d * k * o.z, paint)
                    }
                }
                else -> if (effect == 7) { // شهاب
                    o.x -= dt * 0.25f * o.z; o.y += dt * 0.14f * o.z
                    for (k in 0..7) {
                        paint.color = alphaOf(c.translation, 90 - k * 11); paint.strokeWidth = d * (2.5f - k * 0.25f)
                        val x = o.x * w + k * 9 * d; val y = o.y * h - k * 5 * d
                        canvas.drawLine(x, y, x + 9 * d, y - 5 * d, paint)
                    }
                }
            }
            if (effect != 2 && (o.y > 1.1f || o.y < -0.1f || o.x < -0.1f || o.x > 1.1f)) {
                if (effect == 4) { o.y = 1.05f; o.x = Math.random().toFloat() }
                else { o.y = -0.08f; o.x = (Math.random() * 1.1).toFloat() }
            } else if (effect == 2 && (o.x < 0f || o.x > 1f || o.y < 0f || o.y > 1f)) {
                o.x = 0.3f + 0.4f * Math.random().toFloat(); o.y = 0.3f + 0.4f * Math.random().toFloat()
            }
        }
        postInvalidateDelayed(33)
    }

    private fun stamp(canvas: Canvas, x: Float, y: Float, size: Float, alpha: Int, angle: Float) {
        val s = sprite ?: return
        paint.color = Color.WHITE; paint.alpha = alpha
        canvas.save()
        canvas.rotate(angle, x, y)
        box.set(x - size / 2, y - size / 2, x + size / 2, y + size / 2)
        canvas.drawBitmap(s, null, box, paint)
        canvas.restore()
    }
}
