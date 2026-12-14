package com.example.typewriter

import android.content.SharedPreferences
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection

class TypewriterIME : InputMethodService() {

    private lateinit var kv: TypewriterKeyboardView
    private lateinit var prefs: SharedPreferences
    private lateinit var sounder: Sounder

    /** Latin letters typed so far for the Bangla word being composed. */
    private val buffer = StringBuilder()

    /** Field types where phonetic conversion would be wrong (passwords, email, urls, numbers). */
    private var plainField = false

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences("tw", MODE_PRIVATE)
        sounder = Sounder()
    }

    override fun onDestroy() {
        sounder.release()
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        kv = TypewriterKeyboardView(this)
        kv.bangla = prefs.getString("lang", "bn") == "bn"
        kv.theme = Themes.current(prefs)
        kv.onAction = { kind, value -> handle(kind, value) }
        return kv
    }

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
        kv.bangla = prefs.getString("lang", "bn") == "bn"
        kv.theme = Themes.current(prefs)
        refreshPaper()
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

    private fun phonetic() = kv.bangla && !plainField && !kv.symbols

    private fun handle(kind: TypewriterKeyboardView.Kind, value: String) {
        val ic = currentInputConnection ?: return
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
                prefs.edit().putString("lang", if (kv.bangla) "bn" else "en").apply()
                sounder.soft()
            }
            TypewriterKeyboardView.Kind.SHIFT, TypewriterKeyboardView.Kind.SYMBOLS -> {
                flush(ic)
                sounder.soft()
            }
        }
        refreshPaper()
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

    private fun refreshPaper() {
        if (!::kv.isInitialized) return
        val before = currentInputConnection?.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        kv.setPaper(before)
    }
}
