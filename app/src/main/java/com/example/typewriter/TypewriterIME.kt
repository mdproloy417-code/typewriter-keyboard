package com.example.typewriter

import android.content.ClipboardManager
import android.content.SharedPreferences
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class TypewriterIME : InputMethodService() {

    private lateinit var kv: TypewriterKeyboardView
    private lateinit var prefs: SharedPreferences
    private lateinit var sounder: Sounder
    private lateinit var root: LinearLayout
    private lateinit var toolbar: LinearLayout
    private lateinit var host: FrameLayout
    private lateinit var panel: LinearLayout
    private val chips = ArrayList<TextView>()

    /** Latin letters typed so far for the Bangla word being composed. */
    private val buffer = StringBuilder()

    /** Field types where phonetic conversion would be wrong (passwords, email, urls, numbers). */
    private var plainField = false
    private var langId = "en"

    /** Clipboard history, newest first. Kept in memory only. */
    private val clips = ArrayList<String>()
    private var cm: ClipboardManager? = null
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { captureClip() }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences("tw", MODE_PRIVATE)
        sounder = Sounder()
        cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        try { cm?.addPrimaryClipChangedListener(clipListener) } catch (_: Exception) {}
    }

    override fun onDestroy() {
        try { cm?.removePrimaryClipChangedListener(clipListener) } catch (_: Exception) {}
        sounder.release()
        super.onDestroy()
    }

    private fun captureClip() {
        try {
            val clip = cm?.primaryClip ?: return
            if (clip.itemCount == 0) return
            val t = clip.getItemAt(0).coerceToText(this)?.toString()?.trim().orEmpty()
            if (t.isEmpty()) return
            clips.remove(t)
            clips.add(0, t)
            while (clips.size > 20) clips.removeAt(clips.size - 1)
        } catch (_: Exception) {
        }
    }

    // ------------------------------------------------------------------ views

    override fun onCreateInputView(): View {
        kv = TypewriterKeyboardView(this)
        kv.onAction = { kind, value -> handle(kind, value) }

        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(6), dp(5), dp(6), dp(3))
        }
        chip("📋") { showPanel(true) }
        chip("All") { act(android.R.id.selectAll) }
        chip("Copy") { act(android.R.id.copy) }
        chip("Cut") { act(android.R.id.cut) }
        chip("Paste") { currentInputConnection?.let { flush(it) }; act(android.R.id.paste) }
        chip("😀") { showPanel(false) }

        host = FrameLayout(this)
        host.addView(kv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            isClickable = true
        }
        host.addView(panel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        root.addView(toolbar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)))
        root.addView(host, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        applyTheme()
        applyLang()
        return root
    }

    private fun chip(label: String, onClick: () -> Unit) {
        val t = TextView(this).apply {
            text = label
            textSize = 14f
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener {
                sounder.soft()
                onClick()
            }
        }
        chips.add(t)
        toolbar.addView(t, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
            setMargins(dp(3), 0, dp(3), 0)
        })
    }

    private fun box(fill: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun applyTheme() {
        if (!::kv.isInitialized) return
        val t = Themes.current(prefs)
        if (kv.theme !== t) kv.theme = t
        root.setBackgroundColor(t.bg)
        val line = if (t.glow > 1) t.glow else t.rim
        chips.forEach {
            it.background = box(t.paper, line, 12)
            it.setTextColor(t.keyInk)
        }
    }

    private fun applyLang() {
        if (!::kv.isInitialized) return
        val l = Langs.byId(langId)
        kv.bangla = l.bangla
        kv.layoutId = l.layout
        kv.langLabel = l.label
    }

    // ------------------------------------------------------------------ panels (clipboard, emoji)

    private fun showPanel(clipboard: Boolean) {
        currentInputConnection?.let { flush(it) }
        if (clipboard) captureClip()
        val t = kv.theme
        panel.removeAllViews()
        panel.setBackgroundColor(t.bg)
        if (clipboard) buildClipPanel(t) else buildEmojiPanel(t)
        panel.addView(bottomBar(t, !clipboard), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)))
        kv.visibility = View.INVISIBLE
        panel.visibility = View.VISIBLE
    }

    private fun hidePanel() {
        if (!::panel.isInitialized) return
        panel.visibility = View.GONE
        kv.visibility = View.VISIBLE
    }

    private fun smallButton(t: KeyTheme, text: String, onClick: () -> Unit) = TextView(this).apply {
        this.text = text
        textSize = 15f
        gravity = Gravity.CENTER
        setTextColor(t.keyInk)
        background = box(t.paper, t.rim, 12)
        isClickable = true
        setOnClickListener { sounder.soft(); onClick() }
    }

    private fun bottomBar(t: KeyTheme, withDelete: Boolean): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), dp(4), dp(8), dp(6))
        }
        bar.addView(smallButton(t, "ABC") { hidePanel() }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        if (withDelete) {
            bar.addView(smallButton(t, "⌫") {
                currentInputConnection?.let { flush(it) }
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                refreshPaper()
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { leftMargin = dp(8) })
        }
        return bar
    }

    private fun buildClipPanel(t: KeyTheme) {
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(6), dp(8), dp(2))
        }
        head.addView(TextView(this).apply {
            text = "Clipboard"
            textSize = 14f
            setTextColor(t.muted)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(smallButton(t, "Clear all") { clips.clear(); showPanel(true) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)))
        panel.addView(head)

        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        if (clips.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "কপি করা কিছু নেই। কোনো লেখা কপি করলে এখানে দেখা যাবে।"
                textSize = 13f
                setTextColor(t.muted)
                setPadding(dp(8), dp(16), dp(8), dp(16))
            })
        }
        for (item in clips) {
            list.addView(TextView(this).apply {
                text = item
                textSize = 14f
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                setTextColor(t.keyInk)
                background = box(t.paper, t.rim, 12)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                isClickable = true
                setOnClickListener {
                    sounder.click()
                    currentInputConnection?.commitText(item, 1)
                    hidePanel()
                    refreshPaper()
                }
                setOnLongClickListener {
                    clips.remove(item)
                    showPanel(true)
                    true
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            })
        }
        val sv = ScrollView(this).apply { addView(list) }
        panel.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
    }

    private fun buildEmojiPanel(t: KeyTheme) {
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), dp(2), dp(6), dp(2))
        }
        val scroll = ScrollView(this).apply { addView(grid) }

        fun fill(list: List<String>) {
            grid.removeAllViews()
            var i = 0
            while (i < list.size) {
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (j in 0 until 8) {
                    val e = list.getOrNull(i + j)
                    val cell = TextView(this).apply {
                        text = e ?: ""
                        textSize = 24f
                        gravity = Gravity.CENTER
                        setPadding(0, dp(8), 0, dp(8))
                        if (e != null) {
                            isClickable = true
                            setOnClickListener {
                                sounder.click()
                                currentInputConnection?.commitText(e, 1)
                                refreshPaper()
                            }
                        }
                    }
                    row.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                }
                grid.addView(row)
                i += 8
            }
            scroll.scrollTo(0, 0)
        }

        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(6), dp(4), dp(6), dp(2))
        }
        for ((icon, list) in Emojis.cats) {
            tabs.addView(TextView(this).apply {
                text = icon
                textSize = 20f
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(6), dp(14), dp(6))
                isClickable = true
                setOnClickListener { fill(list) }
            })
        }
        panel.addView(HorizontalScrollView(this).apply { addView(tabs); isHorizontalScrollBarEnabled = false })
        panel.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        fill(Emojis.cats[0].second)
    }

    private fun act(id: Int) {
        currentInputConnection?.performContextMenuAction(id)
        refreshPaper()
    }

    // ------------------------------------------------------------------ input lifecycle

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        buffer.clear()
        sounder.enabled = prefs.getBoolean("sound", true)

        val cls = (info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS
        val variation = (info?.inputType ?: 0) and InputType.TYPE_MASK_VARIATION
        val password = (cls == InputType.TYPE_CLASS_TEXT && (
                variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                        variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                        variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) ||
                (cls == InputType.TYPE_CLASS_NUMBER && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD)
        val emailOrUrl = cls == InputType.TYPE_CLASS_TEXT && (
                variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                        variation == InputType.TYPE_TEXT_VARIATION_URI)
        val numeric = cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE ||
                cls == InputType.TYPE_CLASS_DATETIME

        plainField = password || emailOrUrl || numeric
        kv.masked = password
        kv.symbols = numeric
        kv.shift = false

        val saved = prefs.getString("lang", "bn")
        langId = if (Langs.enabled(prefs).any { it.id == saved }) saved ?: "en" else "en"
        applyLang()
        applyTheme()
        hidePanel()
        refreshPaper(auto = true)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        currentInputConnection?.finishComposingText()
        buffer.clear()
        super.onFinishInputView(finishingInput)
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        // The user moved the cursor away from the word being composed.
        if (buffer.isNotEmpty() && (newSelStart != candidatesEnd || newSelEnd != candidatesEnd)) {
            buffer.clear()
            currentInputConnection?.finishComposingText()
        }
        refreshPaper()
    }

    // ------------------------------------------------------------------ typing

    private fun phonetic() = langId == "bn" && !plainField && !kv.symbols

    private fun handle(kind: TypewriterKeyboardView.Kind, value: String) {
        val ic = currentInputConnection ?: return
        var auto = true
        when (kind) {
            TypewriterKeyboardView.Kind.CHAR -> {
                sounder.click()
                val ch = value.firstOrNull()
                if (phonetic() && ch != null && ch.code < 128 && ch.isLetter()) {
                    buffer.append(ch)
                    ic.setComposingText(Phonetic.convert(buffer.toString()), 1)
                } else {
                    flush(ic)
                    ic.commitText(value, 1)
                }
            }
            TypewriterKeyboardView.Kind.SPACE -> {
                sounder.space()
                flush(ic)
                ic.commitText(" ", 1)
            }
            TypewriterKeyboardView.Kind.DEL -> {
                sounder.soft()
                if (buffer.isNotEmpty()) {
                    buffer.setLength(buffer.length - 1)
                    if (buffer.isEmpty()) ic.commitText("", 1)
                    else ic.setComposingText(Phonetic.convert(buffer.toString()), 1)
                } else {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                }
            }
            TypewriterKeyboardView.Kind.ENTER -> {
                sounder.enter()
                flush(ic)
                sendEnter()
            }
            TypewriterKeyboardView.Kind.LANG -> {
                flush(ic)
                val list = Langs.enabled(prefs)
                val idx = list.indexOfFirst { it.id == langId }
                langId = list[(idx + 1) % list.size].id
                prefs.edit().putString("lang", langId).apply()
                applyLang()
                sounder.soft()
                auto = false
            }
            TypewriterKeyboardView.Kind.EMOJI -> {
                flush(ic)
                sounder.soft()
                showPanel(false)
                auto = false
            }
            TypewriterKeyboardView.Kind.SHIFT, TypewriterKeyboardView.Kind.SYMBOLS -> {
                flush(ic)
                sounder.soft()
                auto = false
            }
        }
        refreshPaper(auto)
    }

    private fun flush(ic: InputConnection) {
        if (buffer.isNotEmpty()) {
            ic.finishComposingText()
            buffer.clear()
        }
    }

    private fun sendEnter() {
        val ei = currentInputEditorInfo
        val action = (ei?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val noEnterAction = ((ei?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        if (ei != null && !noEnterAction &&
            action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            currentInputConnection?.performEditorAction(action)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }

    private fun refreshPaper(auto: Boolean = false) {
        if (!::kv.isInitialized) return
        val ic = currentInputConnection
        val before = ic?.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        kv.setPaper(before)
        // Capital letter at the start of a sentence (English only).
        if (auto && ic != null && !kv.bangla && !kv.symbols && !plainField && !kv.shift) {
            val type = currentInputEditorInfo?.inputType ?: 0
            if (type != 0 && ic.getCursorCapsMode(type) != 0) kv.shift = true
        }
    }
}
