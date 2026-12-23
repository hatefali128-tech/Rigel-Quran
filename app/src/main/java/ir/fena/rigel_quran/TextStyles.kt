package ir.fena.rigel_quran

import android.app.AlertDialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter

/** ۱۱۰ حالتِ متن: ۱۱ افکت × ۱۰ رنگ. حالتِ ۰ همان ظاهرِ پیش‌فرض است. */
object TextStyles {
    private val effects = arrayOf("Classic", "Soft Glow", "Neon", "Bold Outline", "3D", "Long Shadow",
        "Color Shadow", "Gradient", "Rainbow Silk", "Bold", "Royal Edge")
    private val colorNames = arrayOf("Auto", "Gold", "Pearl", "Emerald", "Turquoise", "Sky",
        "Rose", "Lavender", "Amber", "Mint")
    // آیه، بسم‌الله، ترجمه
    private val colors = arrayOf("FFD76A FFB84D FFF0C2", "F8F6EE D9E4F5 E8E8E8", "7CF5B0 D6FF8F DDFBEA",
        "5EF0E6 9BE8FF E0FFFC", "9CCBFF C7B8FF E6F1FF", "FFB3C7 FFD59E FFE8EE",
        "D5BCFF FFB8EC F0E8FF", "FFC15E FF9A76 FFEBCB", "C2FFD9 FFF3A3 F0FFF5")

    val count = effects.size * colorNames.size

    fun name(style: Int) = "${effects[style % effects.size]} · ${colorNames[style / effects.size]}"

    /** رنگِ سه متن: آیه، بسم‌الله، ترجمه */
    fun palette(style: Int, s: SmartColors.Scheme): IntArray {
        val c = style / effects.size
        if (c == 0) return intArrayOf(s.text, s.info, s.translation)
        return colors[c - 1].split(' ').map { Color.parseColor("#$it") }.toIntArray()
    }

    private fun shade(c: Int, k: Float) =
        Color.rgb((Color.red(c) * k).toInt(), (Color.green(c) * k).toInt(), (Color.blue(c) * k).toInt())

    fun draw(canvas: Canvas, block: StaticLayout, style: Int) {
        val p = block.paint
        val color = p.color
        val size = p.textSize
        val dark = Color.argb(235, 0, 0, 0)

        fun shadow(r: Float, dx: Float, dy: Float, c: Int) = p.setShadowLayer(size * r, size * dx, size * dy, c)
        fun fill() { p.style = Paint.Style.FILL; block.draw(canvas) }
        fun stroke(width: Float, c: Int) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = size * width
            p.strokeJoin = Paint.Join.ROUND
            p.color = c
            block.draw(canvas)
            p.color = color
        }
        fun layers(n: Int, step: Float, c: Int) {
            p.clearShadowLayer()
            p.color = c
            for (i in n downTo 1) {
                canvas.save()
                canvas.translate(i * size * step, i * size * step)
                fill()
                canvas.restore()
            }
            p.color = color
        }
        fun gradient(list: IntArray, x: Float, y: Float) {
            p.shader = LinearGradient(0f, 0f, x, y, list, null, Shader.TileMode.MIRROR)
        }

        when (style % effects.size) {
            1 -> { shadow(0.3f, 0f, 0f, (color and 0x00FFFFFF) or 0x99000000.toInt()); fill()
                shadow(0.1f, 0f, 0.04f, dark); fill() }
            2 -> { shadow(0.35f, 0f, 0f, color); stroke(0.03f, color)
                p.color = Color.WHITE; shadow(0.14f, 0f, 0f, color); fill() }
            3 -> { shadow(0.12f, 0f, 0.06f, dark); stroke(0.11f, shade(color, 0.18f)); p.clearShadowLayer(); fill() }
            4 -> { layers(7, 0.009f, shade(color, 0.4f)); fill() }
            5 -> { layers(14, 0.01f, Color.argb(70, 0, 0, 0)); fill() }
            6 -> { shadow(0.04f, 0.06f, 0.06f, shade(color, 0.45f)); fill() }
            7 -> { shadow(0.12f, 0f, 0.05f, dark); gradient(intArrayOf(Color.WHITE, color), 0f, size * 0.8f); fill() }
            8 -> { shadow(0.12f, 0f, 0.05f, dark)
                gradient(intArrayOf(color, -0x2a5c, -0x5c2a01, -0x5c012b), block.width * 0.3f, size); fill() }
            9 -> { shadow(0.14f, 0f, 0.06f, dark); stroke(0.025f, color); p.clearShadowLayer(); fill() }
            10 -> { shadow(0.18f, 0f, 0.05f, dark); stroke(0.09f, -0x4a6fd0); p.clearShadowLayer()
                stroke(0.04f, Color.rgb(30, 16, 4)); fill() }
            else -> { shadow(0.16f, 0f, 0.06f, dark); stroke(0.045f, Color.argb(170, 0, 0, 0)); fill() }
        }
        p.shader = null
        p.color = color
        p.style = Paint.Style.FILL
    }
}

/** یک ردیفِ فهرست: نام و نمونهٔ متن با همان قلم و استایل */
private class SampleRow(context: Context) : View(context) {
    private val d = resources.displayMetrics.density
    private val sample = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { textSize = 32 * d }
    private val label = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { textSize = 13 * d; color = Color.LTGRAY }
    private var title = ""
    private var style = 0

    fun show(title: String, font: Typeface, style: Int, color: Int) {
        this.title = title
        this.style = style
        sample.typeface = font
        sample.color = color
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) =
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), (92 * d).toInt())

    @Suppress("DEPRECATION")
    override fun onDraw(canvas: Canvas) {
        canvas.drawText(title, 16 * d, 18 * d, label)
        val text = StaticLayout("بِسْمِ اللَّهِ الرَّحْمَٰنِ", sample, width.coerceAtLeast(1),
            Layout.Alignment.ALIGN_CENTER, 1f, 0f, true)
        canvas.save()
        canvas.translate(0f, 20 * d)
        TextStyles.draw(canvas, text, style)
        canvas.restore()
    }
}

/** فهرستِ مناسبِ کنترلِ تلویزیون */
fun showSamplePicker(
    context: Context, title: String, count: Int, selected: Int, background: Int,
    row: (Int) -> Triple<String, Typeface, Pair<Int, Int>>,   // نام، قلم، (استایل، رنگ)
    onPick: (Int) -> Unit
) {
    val adapter = object : BaseAdapter() {
        override fun getCount() = count
        override fun getItem(position: Int): Any = position
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val v = convertView as? SampleRow ?: SampleRow(context)
            val (name, font, look) = row(position)
            v.show(name, font, look.first, look.second)
            return v
        }
    }
    val dialog = AlertDialog.Builder(context, android.R.style.Theme_DeviceDefault_Dialog_Alert)
        .setTitle(title)
        .setAdapter(adapter) { _, i -> onPick(i) }
        .create()
    dialog.show()
    dialog.listView.apply {
        setBackgroundColor(background)
        selector = ColorDrawable(Color.argb(70, 255, 255, 255))
        setDrawSelectorOnTop(true)
        setSelection(selected)
    }
}
