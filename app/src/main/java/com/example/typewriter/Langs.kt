package com.example.typewriter

import android.content.SharedPreferences

/** Typing languages. English is always on; the others can be switched on in the app. */
object Langs {
    class L(val id: String, val label: String, val name: String, val bangla: Boolean, val layout: String = "latin")

    val all = listOf(
        L("en", "EN", "English", false),
        L("bn", "বাং", "বাংলা · ফোনেটিক (Avro)", true),
        L("bnp", "প্র", "বাংলা · প্রভাত (Probhat)", true, "probhat")
    )

    fun byId(id: String?): L = all.firstOrNull { it.id == id } ?: all[0]

    fun enabled(prefs: SharedPreferences): List<L> {
        val set = prefs.getStringSet("langs", setOf("en", "bn")) ?: setOf("en", "bn")
        return all.filter { it.id == "en" || set.contains(it.id) }
    }
}
