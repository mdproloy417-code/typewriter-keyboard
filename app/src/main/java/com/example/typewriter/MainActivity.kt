package com.example.typewriter

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView

/** Setup screen: enable the keyboard, pick it, try it, toggle sound. */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("tw", MODE_PRIVATE)
        val pad = (20 * resources.displayMetrics.density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
            setBackgroundColor(Color.parseColor("#F7F6F3"))
        }

        fun label(s: String, size: Float, color: String = "#26262B") = TextView(this).apply {
            text = s
            textSize = size
            setTextColor(Color.parseColor(color))
            setPadding(0, 0, 0, pad / 2)
        }

        root.addView(label("Typewriter Keyboard", 26f))
        root.addView(label("১) কিবোর্ড চালু করুন  ·  ২) এটা বেছে নিন  ·  ৩) নিচের ঘরে লিখে দেখুন", 14f, "#6A6975"))

        root.addView(Button(this).apply {
            text = "1. Enable keyboard"
            setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        })
        root.addView(Button(this).apply {
            text = "2. Choose keyboard"
            setOnClickListener {
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
            }
        })

        root.addView(Switch(this).apply {
            text = "Typewriter sound"
            isChecked = prefs.getBoolean("sound", true)
            setPadding(0, pad / 2, 0, pad / 2)
            setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("sound", on).apply() }
        })

        root.addView(EditText(this).apply {
            hint = "3. Try it here: ami tomake bhalobashi"
            minLines = 4
            gravity = Gravity.TOP
        })

        root.addView(label(
            "Bangla phonetic (Avro style): ami → আমি · bangla → বাংলা · kOra → কোরা · " +
                    "T D N S R = ট ড ণ শ ড়  (Shift চেপে ধরে)  ·  o = অ, O = ও-কার",
            13f, "#6A6975"
        ).apply { setPadding(0, pad, 0, 0) })

        setContentView(root)
    }
}
