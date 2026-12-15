package com.example.typewriter

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/** Setup, theme gallery and purchase screen. */
class MainActivity : Activity() {

    private lateinit var prefs: SharedPreferences
    private var night = false

    private val bg get() = if (night) 0xFF121318.toInt() else 0xFFF2F1F4.toInt()
    private val card get() = if (night) 0xFF1C1E26.toInt() else 0xFFFFFFFF.toInt()
    private val line get() = if (night) 0xFF2B2E38.toInt() else 0xFFE3E1E8.toInt()
    private val ink get() = if (night) 0xFFECE9E1.toInt() else 0xFF1D1D22.toInt()
    private val sub get() = if (night) 0xFF9A9CA8.toInt() else 0xFF6B6A76.toInt()
    private val accent = 0xFFD8352F.toInt()
    private val ok = 0xFF2E9E5B.toInt()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("tw", MODE_PRIVATE)
        night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    override fun onResume() {
        super.onResume()
        build()
    }

    // ------------------------------------------------------------ small ui helpers

    private fun tv(text: String, size: Float, color: Int, bold: Boolean = false, mono: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (mono) typeface = Typeface.create("serif-monospace", if (bold) Typeface.BOLD else Typeface.NORMAL)
            else if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun box(fill: Int, radius: Int, strokeColor: Int? = null) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        if (strokeColor != null) setStroke(dp(1), strokeColor)
    }

    private fun cardLayout(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = box(card, 20, line)
        setPadding(dp(16), dp(16), dp(16), dp(16))
    }

    private fun button(text: String, filled: Boolean, enabled: Boolean = true, onClick: () -> Unit) =
        Button(this).apply {
            this.text = text
            isAllCaps = false
            textSize = 14f
            stateListAnimator = null
            isEnabled = enabled
            minHeight = 0
            minimumHeight = dp(40)
            setPadding(dp(14), 0, dp(14), 0)
            if (filled) {
                background = box(if (enabled) ink else line, 12)
                setTextColor(if (enabled) bg else sub)
            } else {
                background = box(0x00000000, 12, if (enabled) ink else line)
                setTextColor(if (enabled) ink else sub)
            }
            setOnClickListener { onClick() }
        }

    private fun lp(w: Int, h: Int, top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(w, h).apply { topMargin = dp(top); bottomMargin = dp(bottom) }

    // ------------------------------------------------------------ screen

    private fun build() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val enabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        val selected = (Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: "")
            .startsWith(packageName)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(36), dp(18), dp(28))
        }

        // header
        root.addView(tv("Typewriter", 30f, ink, bold = true, mono = true))
        root.addView(tv("Keyboard", 30f, accent, bold = true, mono = true))
        root.addView(tv("টাইপরাইটার স্টাইলের কিবোর্ড · বাংলা ফোনেটিক", 14f, sub), lp(-2, -2, 4, 18))

        // setup
        val setup = cardLayout()
        setup.addView(tv("Setup", 12f, sub, bold = true))
        setup.addView(stepRow("1", "Enable keyboard", enabled) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        setup.addView(stepRow("2", "Choose keyboard", selected) { imm.showInputMethodPicker() })
        val sound = Switch(this).apply {
            text = "Typewriter sound"
            setTextColor(ink)
            isChecked = prefs.getBoolean("sound", true)
            setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("sound", on).apply() }
        }
        setup.addView(sound, lp(-1, -2, 10))
        val tryField = EditText(this).apply {
            hint = "Try it here: ami tomake bhalobashi"
            setHintTextColor(sub)
            setTextColor(ink)
            minLines = 3
            gravity = Gravity.TOP
            background = box(if (night) 0xFF14161C.toInt() else 0xFFF7F6F3.toInt(), 12, line)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        setup.addView(tryField, lp(-1, -2, 12))
        root.addView(setup, lp(-1, -2, 0, 14))

        // languages
        val langCard = cardLayout()
        langCard.addView(tv("Languages", 12f, sub, bold = true))
        langCard.addView(tv("English  ·  always on", 15f, ink, bold = true), lp(-2, -2, 10, 0))
        for (l in Langs.all.filter { it.id != "en" }) {
            langCard.addView(Switch(this).apply {
                text = l.name
                setTextColor(ink)
                isChecked = Langs.enabled(prefs).any { it.id == l.id }
                setOnCheckedChangeListener { _, on ->
                    val set = HashSet(prefs.getStringSet("langs", setOf("en", "bn")) ?: setOf("en", "bn"))
                    if (on) set.add(l.id) else set.remove(l.id)
                    prefs.edit().putStringSet("langs", set).apply()
                }
            }, lp(-1, -2, 10))
        }
        langCard.addView(tv("বাংলা · প্রভাত (Probhat) · শীঘ্রই আসছে", 13f, sub), lp(-2, -2, 12))
        langCard.addView(tv("কিবোর্ডের ভাষার বাটনে চাপলে চালু ভাষাগুলো একে একে বদলাবে।", 12f, sub), lp(-2, -2, 6))
        root.addView(langCard, lp(-1, -2, 0, 14))

        // themes
        root.addView(tv("Keyboard themes", 18f, ink, bold = true), lp(-2, -2, 6, 2))
        root.addView(tv("৩টা ফ্রি · বাকিগুলো প্রিমিয়াম", 13f, sub), lp(-2, -2, 0, 10))

        val all = Themes.all
        val current = Themes.current(prefs)
        var i = 0
        while (i < all.size) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (j in 0..1) {
                val t = all.getOrNull(i + j)
                val cell = if (t != null) themeCard(t, current) else View(this)
                row.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(if (j == 0) 0 else dp(6), 0, if (j == 0) dp(6) else 0, dp(12))
                })
            }
            root.addView(row)
            i += 2
        }

        // bundle
        val allUnlocked = (prefs.getStringSet("unlocked", emptySet()) ?: emptySet()).contains(Themes.ALL_ID)
        val bundle = cardLayout()
        bundle.addView(tv("All premium themes", 16f, ink, bold = true))
        bundle.addView(tv("৭টা প্রিমিয়াম থিম একসাথে, আলোর ঝলকসহ", 13f, sub), lp(-2, -2, 2, 10))
        bundle.addView(
            if (allUnlocked) tv("Unlocked ✓", 14f, ok, bold = true)
            else button("Unlock all · ৳${Config.BUNDLE_PRICE}", true) {
                showBuy(Themes.ALL_ID, "All premium themes", Config.BUNDLE_PRICE)
            }
        )
        root.addView(bundle, lp(-1, -2, 0, 14))

        root.addView(
            tv("Bangla: ami → আমি · bangla → বাংলা · kOra → কোরা · T D N S R = ট ড ণ শ ড়", 12f, sub),
            lp(-2, -2, 4, 0)
        )

        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
            addView(root)
        }
        setContentView(scroll)
    }

    private fun stepRow(n: String, label: String, done: Boolean, onClick: () -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(tv(n, 18f, accent, bold = true, mono = true), LinearLayout.LayoutParams(dp(26), -2))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(tv(label, 15f, ink, bold = true))
        if (done) col.addView(tv("✓ Done", 12f, ok, bold = true))
        row.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(button(if (done) "Open" else "Go", !done) { onClick() })
        row.layoutParams = lp(-1, -2, 12)
        return row
    }

    private fun themeCard(t: KeyTheme, current: KeyTheme): View {
        val unlocked = Themes.isUnlocked(prefs, t)
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = box(card, 18, if (t.id == current.id) accent else line)
            setPadding(dp(8), dp(8), dp(8), dp(10))
        }
        val preview = TypewriterKeyboardView(this).apply {
            this.theme = t
            interactive = false
            bangla = false
            setPaper("Typewriter")
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, o: Outline) {
                    o.setRoundRect(0, 0, v.width, v.height, dp(12).toFloat())
                }
            }
            clipToOutline = true
        }
        c.addView(preview, LinearLayout.LayoutParams(-1, -2))

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(tv(t.name, 14f, ink, bold = true), LinearLayout.LayoutParams(0, -2, 1f))
        val badge = if (t.price == 0) tv("FREE", 11f, ok, bold = true) else tv("৳${t.price}", 12f, accent, bold = true)
        head.addView(badge)
        c.addView(head, lp(-1, -2, 8, 6))

        val label = when {
            t.id == current.id -> "Applied ✓"
            unlocked -> "Apply"
            else -> "Buy ৳${t.price}"
        }
        c.addView(button(label, !unlocked || t.id != current.id, t.id != current.id) {
            if (unlocked) {
                prefs.edit().putString("theme", t.id).apply()
                Toast.makeText(this, "${t.name} চালু হয়েছে", Toast.LENGTH_SHORT).show()
                build()
            } else showBuy(t.id, t.name, t.price)
        }, LinearLayout.LayoutParams(-1, -2))
        return c
    }

    // ------------------------------------------------------------ purchase

    private fun showBuy(itemId: String, name: String, price: Int) {
        val devId = License.pretty(License.deviceId(this))
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(6))
        }
        body.addView(tv("Unlock $name · ৳$price", 17f, ink, bold = true))
        body.addView(
            tv(
                "১. bKash বা Nagad থেকে Send Money করুন: ৳$price → ${Config.PAY_NUMBER}\n\n" +
                        "২. নিচের WhatsApp বাটনে চেপে Device ID আর Transaction ID পাঠান।\n\n" +
                        "৩. আনলক কোড পেলে \"Enter code\" চাপুন।",
                14f, sub
            ), lp(-1, -2, 10, 12)
        )
        body.addView(tv("Your Device ID", 12f, sub, bold = true))
        body.addView(tv(devId, 22f, ink, bold = true, mono = true).apply { setTextIsSelectable(true) }, lp(-2, -2, 2, 12))

        val d = AlertDialog.Builder(this).setView(body).create()
        val btns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btns.addView(button("Copy ID", false) {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Device ID", devId))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
        btns.addView(button("WhatsApp", false) {
            val msg = "Typewriter Keyboard: $name (৳$price)\nDevice ID: $devId\nTransaction ID: "
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/${Config.WHATSAPP}?text=" + Uri.encode(msg))))
            } catch (e: Exception) {
                Toast.makeText(this, "WhatsApp খোলা যায়নি", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) })
        btns.addView(button("Enter code", true) {
            d.dismiss()
            askCode()
        }, LinearLayout.LayoutParams(0, -2, 1f))
        body.addView(btns, lp(-1, -2, 4, 8))
        d.show()
    }

    private fun askCode() {
        val input = EditText(this).apply {
            hint = "XXXXX-XXXXX"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            typeface = Typeface.create("serif-monospace", Typeface.BOLD)
            textSize = 20f
        }
        val pad = LinearLayout(this).apply {
            setPadding(dp(20), dp(12), dp(20), 0)
            addView(input, LinearLayout.LayoutParams(-1, -2))
        }
        AlertDialog.Builder(this)
            .setTitle("Unlock code")
            .setView(pad)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Unlock") { _, _ ->
                val id = License.verify(this, input.text.toString())
                if (id == null) {
                    Toast.makeText(this, "কোড ঠিক নেই", Toast.LENGTH_LONG).show()
                } else {
                    Themes.unlock(prefs, id)
                    if (id != Themes.ALL_ID) prefs.edit().putString("theme", id).apply()
                    Toast.makeText(this, "আনলক হয়েছে ✓", Toast.LENGTH_LONG).show()
                    build()
                }
            }
            .show()
    }
}
