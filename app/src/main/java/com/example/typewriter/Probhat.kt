package com.example.typewriter

/**
 * Probhat fixed Bangla layout (Unicode). Each entry is (normal, shift) for the QWERTY key.
 * Vowel signs and marks are written as escapes so they are exact code points.
 */
object Probhat {
    val letters: Map<Char, Pair<String, String>> = mapOf(
        'q' to ("দ" to "ধ"),
        'w' to ("ূ" to "ঊ"),          // ূ  ঊ
        'e' to ("ী" to "ঈ"),          // ী  ঈ
        'r' to ("র" to "ড়"),               // র  ড়
        't' to ("ট" to "ঠ"),
        'y' to ("এ" to "ঐ"),
        'u' to ("ু" to "উ"),               // ু  উ
        'i' to ("ি" to "ই"),               // ি  ই
        'o' to ("ও" to "ঔ"),
        'p' to ("প" to "ফ"),
        'a' to ("া" to "অ"),               // া  অ
        's' to ("স" to "ষ"),
        'd' to ("ড" to "ঢ"),
        'f' to ("ত" to "থ"),
        'g' to ("গ" to "ঘ"),
        'h' to ("হ" to "ঃ"),               // হ  ঃ
        'j' to ("জ" to "ঝ"),
        'k' to ("ক" to "খ"),
        'l' to ("ল" to "ং"),               // ল  ং
        'z' to ("য়" to "য"),               // য়  য
        'x' to ("শ" to "ঢ়"),               // শ  ঢ়
        'c' to ("চ" to "ছ"),
        'v' to ("আ" to "ঋ"),
        'b' to ("ব" to "ভ"),
        'n' to ("ন" to "ণ"),
        'm' to ("ম" to "ঙ")
    )

    /** Extra row: the keys that sit on [ ] , . / ; ' on a PC keyboard (normal, shift). */
    val extra: List<Pair<String, String>> = listOf(
        "ে" to "ৈ",   // ে  ৈ   ([ and {)
        "ো" to "ৌ",   // ো  ৌ   (] and })
        "," to "ৃ",        // ,  ৃ
        "।" to "ঁ",        // ।  ঁ   (. key)
        "্" to "?",        // ্  ?   (/ key)
        ";" to ":",
        "'" to "\""
    )
}
