package com.example.typewriter

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Typewriter keyboard drawn on a Canvas: a paper strip with a sliding carriage on top,
 * round keys below. Everything is sized from the view width (u = width / 10).
 */
class TypewriterKeyboardView(context: Context) : View(context) {

    enum class Kind { CHAR, SHIFT, DEL, SPACE, ENTER, SYMBOLS, LANG, EMOJI }

    class Key(val kind: Kind, val label: String, val value: String, val row: Int, val x: Float, val w: Float)

    private val ledColors = intArrayOf(0xFF34C765.toInt(), 0xFFF5A524.toInt(), 0xFFE5484D.toInt())

    /** kind, value of the pressed key */
    var onAction: ((Kind, String) -> Unit)? = null

    var bangla = true
        set(v) { field = v; rebuild() }
    var symbols = false
        set(v) { field = v; rebuild() }
    var shift = false
        set(v) { field = v; rebuild() }
    /** Label on the language key, set by the keyboard service. */
    var langLabel = "EN"
        set(v) { field = v; rebuild() }
    /** "latin" (QWERTY letters, used for English and phonetic) or "probhat". */
    var layoutId = "latin"
        set(v) { field = v; rebuild() }
    /** Hide typed text (password fields). */
    var masked = false

    var theme: KeyTheme = Themes.IVORY
        set(v) { field = v; invalidate() }
    /** false for theme previews: draws only, ignores touch. */
    var interactive = true

    private var keys: List<Key> = emptyList()
    private var rowCount = 4
    private val pressed = HashMap<Int, Key>()
    private var paperText = ""

    private var u = 0f
    private val stripUnits = 1.9f
    private val topPadUnits = 0.3f
    private val pitchUnits = 0.98f

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("serif-monospace", Typeface.NORMAL)
    }
    private val rect = RectF()

    // carriage + hammer animation state
    private var carX = 0f
    private var carAnim: ValueAnimator? = null
    private var strikeT = 0f
    private var strikeAnim: ValueAnimator? = null
    private var ledIndex = -1
    private val glowTimes = HashMap<String, Long>()
    private fun keyId(k: Key) = "${k.row}:${k.x}"

    private val handler = Handler(Looper.getMainLooper())
    private var repeatKey: Key? = null
    private val repeater = object : Runnable {
        override fun run() {
            val k = repeatKey ?: return
            onAction?.invoke(k.kind, k.value)
            strike()
            handler.postDelayed(this, 55)
        }
    }

    init {
        rebuild()
    }

    // ---------------------------------------------------------------- layout

    private fun rebuild() {
        val k = ArrayList<Key>()
        val extra = layoutId == "probhat" && !symbols
        val br = if (extra) 4 else 3
        rowCount = br + 1
        fun ch(row: Int, x: Float, s: String) = k.add(Key(Kind.CHAR, s, s, row, x, 1f))
        fun letter(row: Int, x: Float, c: Char) {
            if (layoutId == "probhat") {
                val pr = Probhat.letters[c]
                if (pr != null) {
                    val v = if (shift) pr.second else pr.first
                    k.add(Key(Kind.CHAR, display(v), v, row, x, 1f))
                    return
                }
            }
            ch(row, x, if (shift) c.uppercase() else c.toString())
        }

        if (!symbols) {
            "qwertyuiop".forEachIndexed { i, c -> letter(0, i.toFloat(), c) }
            "asdfghjkl".forEachIndexed { i, c -> letter(1, 0.5f + i, c) }
            k.add(Key(Kind.SHIFT, "⇧", "", 2, 0.5f, 1f))
            "zxcvbnm".forEachIndexed { i, c -> letter(2, 1.5f + i, c) }
            k.add(Key(Kind.DEL, "⌫", "", 2, 8.5f, 1f))
            if (extra) Probhat.extra.forEachIndexed { i, pr ->
                val v = if (shift) pr.second else pr.first
                k.add(Key(Kind.CHAR, display(v), v, 3, 1.5f + i, 1f))
            }
        } else {
            val digits = if (bangla) "০১২৩৪৫৬৭৮৯" else "0123456789"
            val order = "1234567890"
            order.forEachIndexed { i, c -> ch(0, i.toFloat(), digits[c - '0'].toString()) }
            listOf("-", "/", ":", ";", "(", ")", if (bangla) "৳" else "$", "&", "@")
                .forEachIndexed { i, s -> ch(1, 0.5f + i, s) }
            ch(2, 0.5f, "\"")
            val r3 = if (bangla) listOf(".", ",", "?", "!", "।", "ঁ", "ঃ") else listOf(".", ",", "?", "!", "'", "%", "=")
            r3.forEachIndexed { i, s -> ch(2, 1.5f + i, s) }
            k.add(Key(Kind.DEL, "⌫", "", 2, 8.5f, 1f))
        }
        k.add(Key(Kind.SYMBOLS, if (symbols) (if (bangla) "কখ" else "ABC") else "123", "", br, 0.3f, 1f))
        k.add(Key(Kind.LANG, langLabel, "", br, 1.45f, 1f))
        k.add(Key(Kind.EMOJI, "☺", "", br, 2.5f, 1f))
        k.add(Key(Kind.SPACE, "", " ", br, 3.6f, 3.8f))
        k.add(Key(Kind.ENTER, "↵", "", br, 7.6f, 2.2f))
        keys = k
        requestLayout()
        invalidate()
    }

    /** Vowel signs and marks are shown on a dotted circle, like on a printed layout. */
    private fun display(s: String): String {
        if (s.isEmpty()) return s
        val t = Character.getType(s[0])
        return if (t == Character.NON_SPACING_MARK.toInt() || t == Character.COMBINING_SPACING_MARK.toInt()) "\u25CC$s" else s
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val uu = w / 10f
        val h = (uu * (stripUnits + topPadUnits + rowCount * pitchUnits + 0.25f)).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        u = w / 10f
        paperPaint.textSize = u * 0.46f
        carX = targetCarX()
    }

    private fun keysTop() = (stripUnits + topPadUnits) * u

    // ---------------------------------------------------------------- paper

    fun setPaper(s: String) {
        paperText = if (masked) "•".repeat(s.length) else s
        val target = targetCarX()
        carAnim?.cancel()
        if (abs(target - carX) < 0.5f) {
            carX = target
        } else {
            carAnim = ValueAnimator.ofFloat(carX, target).apply {
                duration = 70
                addUpdateListener { carX = it.animatedValue as Float; invalidate() }
                start()
            }
        }
        invalidate()
    }

    private fun regionLeft() = 0.65f * u
    private fun regionWidth() = width - 1.3f * u

    private fun visibleText(): String {
        var s = paperText.substringAfterLast('\n')
        val maxW = regionWidth() - 0.5f * u
        while (s.isNotEmpty() && paperPaint.measureText(s) > maxW) s = s.substring(1)
        return s
    }

    private fun targetCarX(): Float = regionLeft() + paperPaint.measureText(visibleText())

    private fun strike() {
        ledIndex = (ledIndex + 1) % 3
        strikeAnim?.cancel()
        strikeAnim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 100
            addUpdateListener { strikeT = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    // ---------------------------------------------------------------- drawing

    override fun onDraw(c: Canvas) {
        val p = theme
        c.drawColor(p.bg)
        drawPaper(c, p)
        drawKeys(c, p)
        if (p.glow != 0) {
            val now = SystemClock.uptimeMillis()
            glowTimes.values.removeAll { now - it > 450 }
            if (p.glow == 1 || glowTimes.isNotEmpty()) postInvalidateOnAnimation()
        }
    }

    private fun drawPaper(c: Canvas, p: KeyTheme) {
        val stripH = stripUnits * u
        // sheet
        fill.style = Paint.Style.FILL
        fill.color = p.paper
        rect.set(0.3f * u, 0.2f * u, width - 0.3f * u, stripH - 0.1f * u)
        c.drawRoundRect(rect, 0.35f * u, 0.35f * u, fill)
        fill.style = Paint.Style.STROKE
        fill.strokeWidth = u * 0.025f
        fill.color = p.rim
        c.drawRoundRect(rect, 0.35f * u, 0.35f * u, fill)
        fill.style = Paint.Style.FILL

        if (p.glow != 0) drawBeam(c, stripH)

        // text
        val baseline = 0.2f * u + 0.68f * u
        paperPaint.textAlign = Paint.Align.LEFT
        val vis = visibleText()
        if (vis.isEmpty()) {
            paperPaint.color = p.muted
            paperPaint.alpha = 140
            c.drawText("Begin here", regionLeft(), baseline, paperPaint)
            paperPaint.alpha = 255
        } else {
            paperPaint.color = p.ink
            c.drawText(vis, regionLeft(), baseline, paperPaint)
        }

        // rail
        val railY = stripH - 0.5f * u
        fill.color = p.rail
        rect.set(regionLeft() - 0.1f * u, railY - 0.04f * u, width - regionLeft() + 0.1f * u, railY + 0.04f * u)
        c.drawRoundRect(rect, u * 0.04f, u * 0.04f, fill)

        // carriage pill
        val pillW = 1.0f * u
        val pillH = 0.42f * u
        val pillLeft = carX - 0.25f * u
        fill.color = p.drop
        rect.set(pillLeft, railY - pillH / 2 + 0.05f * u, pillLeft + pillW, railY + pillH / 2 + 0.05f * u)
        c.drawRoundRect(rect, pillH / 2, pillH / 2, fill)
        fill.color = p.carriage
        rect.set(pillLeft, railY - pillH / 2, pillLeft + pillW, railY + pillH / 2)
        c.drawRoundRect(rect, pillH / 2, pillH / 2, fill)

        // leds
        for (i in 0..2) {
            fill.color = if (i == ledIndex) ledColors[i] else p.ledOff
            c.drawCircle(pillLeft + pillW - 0.62f * u + i * 0.17f * u, railY, 0.05f * u, fill)
        }

        // hammer (T), strikes up toward the line
        val lift = sin(strikeT * PI).toFloat() * 0.16f * u
        val hx = carX
        val hBottom = railY - pillH / 2 - lift
        fill.color = p.ink
        rect.set(hx - 0.012f * u, hBottom - 0.22f * u, hx + 0.012f * u, hBottom)
        c.drawRect(rect, fill)
        rect.set(hx - 0.07f * u, hBottom - 0.26f * u, hx + 0.07f * u, hBottom - 0.21f * u)
        c.drawRect(rect, fill)
        if (p.glow != 0) {
            val g = glowColor()
            val lvl = 0.5f + 0.5f * sin(strikeT * PI).toFloat()
            fill.shader = RadialGradient(hx, hBottom - 0.24f * u, 0.4f * u, withAlpha(g, (210 * lvl).toInt()), withAlpha(g, 0), Shader.TileMode.CLAMP)
            c.drawCircle(hx, hBottom - 0.24f * u, 0.4f * u, fill)
            fill.shader = null
        }
    }

    // ---- light ----

    private fun withAlpha(color: Int, a: Int): Int = (color and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    private fun glowColor(): Int =
        if (theme.glow == 1) Color.HSVToColor(floatArrayOf(((SystemClock.uptimeMillis() / 12) % 360).toFloat(), 0.65f, 1f))
        else theme.glow

    /** Cone of light from the carriage up onto the paper, like a small spotlight. */
    private fun drawBeam(c: Canvas, stripH: Float) {
        val g = glowColor()
        val level = 0.5f + 0.5f * sin(strikeT * PI).toFloat()
        val railY = stripH - 0.5f * u
        val x0 = carX
        val y0 = railY - 0.21f * u
        val top = 0.2f * u
        val spread = 1.7f * u
        val clip = Path().apply {
            addRoundRect(RectF(0.3f * u, 0.2f * u, width - 0.3f * u, stripH - 0.1f * u), 0.35f * u, 0.35f * u, Path.Direction.CW)
        }
        val cone = Path().apply {
            moveTo(x0 - 0.1f * u, y0); lineTo(x0 + 0.1f * u, y0)
            lineTo(x0 + spread, top); lineTo(x0 - spread, top); close()
        }
        c.save()
        c.clipPath(clip)
        fill.style = Paint.Style.FILL
        fill.shader = LinearGradient(0f, y0, 0f, top, withAlpha(g, (150 * level + 40).toInt()), withAlpha(g, (18 * level + 6).toInt()), Shader.TileMode.CLAMP)
        c.drawPath(cone, fill)
        fill.shader = RadialGradient(x0, y0, 0.9f * u, withAlpha(g, (120 * level).toInt()), withAlpha(g, 0), Shader.TileMode.CLAMP)
        c.drawCircle(x0, y0, 0.9f * u, fill)
        fill.shader = null
        c.restore()
    }

    private fun cellRect(k: Key, out: RectF) {
        val pitch = pitchUnits * u
        val top = keysTop() + k.row * pitch
        out.set(k.x * u, top, (k.x + k.w) * u, top + pitch)
    }

    private fun drawKeys(c: Canvas, p: KeyTheme) {
        val pressedKeys = pressed.values
        val r = u * 0.43f
        val m = u * 0.07f
        // typebar rods behind the keys
        fill.style = Paint.Style.STROKE
        fill.strokeWidth = u * 0.022f
        fill.color = p.rim
        fill.alpha = 90
        var rx = 0.45f * u
        while (rx < width - 0.3f * u) {
            c.drawLine(rx, keysTop() - 0.35f * u, rx, keysTop() + 1.7f * u, fill)
            rx += 0.55f * u
        }
        fill.alpha = 255
        fill.style = Paint.Style.FILL
        val cell = RectF()
        val nowMs = SystemClock.uptimeMillis()
        for (k in keys) {
            cellRect(k, cell)
            val down = pressedKeys.contains(k)
            val dy = if (down) u * 0.03f else 0f
            val cy = cell.centerY() + dy
            val left = cell.left + m
            val right = cell.right - m
            val rr = r

            // glow halo after a press
            if (p.glow != 0) {
                val t0 = glowTimes[keyId(k)]
                if (t0 != null && nowMs - t0 < 450) {
                    val f = 1f - (nowMs - t0) / 450f
                    val g = glowColor()
                    val hr = rr * (1.5f + 0.4f * (1f - f))
                    fill.shader = RadialGradient(cell.centerX(), cy, hr, withAlpha(g, (200 * f).toInt()), withAlpha(g, 0), Shader.TileMode.CLAMP)
                    c.drawCircle(cell.centerX(), cy, hr, fill)
                    fill.shader = null
                }
            }

            // drop shadow
            fill.style = Paint.Style.FILL
            fill.color = p.drop
            rect.set(left, cy - rr + (if (down) 0.02f else 0.06f) * u, right, cy + rr + (if (down) 0.02f else 0.06f) * u)
            c.drawRoundRect(rect, rr, rr, fill)

            // edge, rim, face
            fill.color = if (p.glow != 0) withAlpha(glowColor(), 170) else p.edge
            rect.set(left - 0.05f * u, cy - rr - 0.05f * u, right + 0.05f * u, cy + rr + 0.05f * u)
            c.drawRoundRect(rect, rr + 0.05f * u, rr + 0.05f * u, fill)
            fill.color = p.rim
            rect.set(left - 0.03f * u, cy - rr - 0.03f * u, right + 0.03f * u, cy + rr + 0.03f * u)
            c.drawRoundRect(rect, rr + 0.03f * u, rr + 0.03f * u, fill)

            val isOn = k.kind == Kind.SHIFT && shift
            fill.color = when {
                k.kind == Kind.DEL -> p.accent
                isOn -> p.keyInk
                else -> p.face
            }
            rect.set(left, cy - rr, right, cy + rr)
            c.drawRoundRect(rect, rr, rr, fill)

            // soft highlight on the top half
            if (k.kind != Kind.DEL && !isOn) {
                fill.color = p.hi
                fill.alpha = 150
                rect.set(left + 0.06f * u, cy - rr + 0.04f * u, right - 0.06f * u, cy + rr * 0.15f)
                c.drawRoundRect(rect, rr * 0.8f, rr * 0.8f, fill)
                fill.alpha = 255
            }

            // label
            if (k.label.isNotEmpty()) {
                val small = k.kind == Kind.SYMBOLS || k.kind == Kind.LANG
                text.typeface = if (small) Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                else if (k.kind == Kind.CHAR) Typeface.create("serif-monospace", Typeface.BOLD)
                else Typeface.SANS_SERIF
                text.textSize = u * (if (small) 0.3f else if (k.kind == Kind.CHAR) 0.5f else 0.46f)
                text.color = when {
                    k.kind == Kind.DEL -> Color.WHITE
                    isOn -> p.face
                    else -> p.keyInk
                }
                val fm = text.fontMetrics
                c.drawText(k.label, (left + right) / 2, cy - (fm.ascent + fm.descent) / 2, text)
            }
        }
    }

    // ---------------------------------------------------------------- touch

    private fun keyAt(x: Float, y: Float): Key? {
        val pitch = pitchUnits * u
        val rowTop = keysTop()
        if (y < rowTop - 0.2f * u) return null
        val row = ((y - rowTop) / pitch).toInt().coerceIn(0, rowCount - 1)
        var best: Key? = null
        var bestDist = Float.MAX_VALUE
        val cell = RectF()
        for (k in keys) {
            if (k.row != row) continue
            cellRect(k, cell)
            val d = when {
                x < cell.left -> cell.left - x
                x > cell.right -> x - cell.right
                else -> 0f
            }
            if (d < bestDist) { bestDist = d; best = k }
        }
        return best
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (!interactive) return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = e.actionIndex
                keyAt(e.getX(i), e.getY(i))?.let { press(e.getPointerId(i), it) }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> release(e.getPointerId(e.actionIndex))
            MotionEvent.ACTION_CANCEL -> {
                pressed.clear()
                stopRepeat()
                invalidate()
            }
        }
        return true
    }

    private fun press(id: Int, k: Key) {
        pressed[id] = k
        if (theme.glow != 0) glowTimes[keyId(k)] = SystemClock.uptimeMillis()
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        when (k.kind) {
            Kind.SHIFT -> shift = !shift
            Kind.SYMBOLS -> { symbols = !symbols; shift = false }
            Kind.LANG -> { symbols = false; shift = false }
            else -> {}
        }
        // key objects are rebuilt after a toggle, so keep the pressed one only for plain keys
        if (k.kind == Kind.SHIFT || k.kind == Kind.SYMBOLS || k.kind == Kind.LANG) pressed.remove(id)

        onAction?.invoke(k.kind, k.value)

        if (k.kind == Kind.CHAR && shift && !symbols) shift = false
        if (k.kind == Kind.CHAR || k.kind == Kind.SPACE || k.kind == Kind.ENTER || k.kind == Kind.DEL) strike()
        if (k.kind == Kind.DEL) {
            repeatKey = k
            handler.postDelayed(repeater, 420)
        }
        invalidate()
    }

    private fun release(id: Int) {
        val k = pressed.remove(id)
        if (k != null && k.kind == Kind.DEL) stopRepeat()
        invalidate()
    }

    private fun stopRepeat() {
        repeatKey = null
        handler.removeCallbacks(repeater)
    }

    override fun onDetachedFromWindow() {
        stopRepeat()
        carAnim?.cancel()
        strikeAnim?.cancel()
        super.onDetachedFromWindow()
    }
}
