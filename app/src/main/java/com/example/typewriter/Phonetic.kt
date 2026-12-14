package com.example.typewriter

/**
 * Avro-style phonetic Bangla converter (simplified).
 * Feed it the whole Latin buffer; it returns the Bangla string.
 * Case matters: T/D/N/S/R/O/I/U/Z are separate sounds, as in Avro.
 */
object Phonetic {

    private const val HASANTA = "্"

    // Consonants. Consecutive consonants are joined with a hasanta (conjunct).
    private val consonants = mapOf(
        "kkh" to "ক্ষ", "gg" to "জ্ঞ", "Ng" to "ঙ",
        "chh" to "ছ", "ch" to "চ", "c" to "চ",
        "kh" to "খ", "k" to "ক", "q" to "ক",
        "gh" to "ঘ", "g" to "গ",
        "jh" to "ঝ", "j" to "জ",
        "Th" to "ঠ", "T" to "ট", "Dh" to "ঢ", "D" to "ড", "N" to "ণ",
        "th" to "থ", "t" to "ত", "dh" to "ধ", "d" to "দ", "n" to "ন",
        "ph" to "ফ", "f" to "ফ", "p" to "প",
        "bh" to "ভ", "v" to "ভ", "b" to "ব",
        "m" to "ম", "z" to "য", "r" to "র", "l" to "ল",
        "Sh" to "ষ", "sh" to "শ", "S" to "শ", "s" to "স", "h" to "হ",
        "Rh" to "ঢ়", "R" to "ড়", "y" to "য়", "Y" to "য়",
        "x" to "ক্স"
    )

    // Signs that never join with a following consonant.
    private val marks = mapOf("ng" to "ং")

    // key -> (independent form, vowel sign after a consonant)
    private val vowels = mapOf(
        "rri" to Pair("ঋ", "ৃ"),
        "oi" to Pair("ঐ", "ৈ"),
        "ou" to Pair("ঔ", "ৌ"),
        "a" to Pair("আ", "া"),
        "i" to Pair("ই", "ি"),
        "I" to Pair("ঈ", "ী"),
        "u" to Pair("উ", "ু"),
        "U" to Pair("ঊ", "ূ"),
        "e" to Pair("এ", "ে"),
        "O" to Pair("ও", "ো"),
        "o" to Pair("অ", "")   // inherent vowel: no sign, but blocks the next conjunct
    )

    fun convert(src: String): String {
        val out = StringBuilder()
        var i = 0
        var joinable = false // previous token was a consonant that can take a vowel sign or a conjunct
        while (i < src.length) {
            var done = false
            for (len in minOf(4, src.length - i) downTo 1) {
                val k = src.substring(i, i + len)

                val c = consonants[k]
                if (c != null) {
                    if (joinable) out.append(HASANTA)
                    out.append(c)
                    joinable = true
                    i += len; done = true; break
                }
                val m = marks[k]
                if (m != null) {
                    out.append(m)
                    joinable = false
                    i += len; done = true; break
                }
                val v = vowels[k]
                if (v != null) {
                    out.append(if (joinable) v.second else v.first)
                    joinable = false
                    i += len; done = true; break
                }
                if (len == 1 && k == "w") {
                    // after a consonant: ba-phala, otherwise the vowel "o"
                    if (joinable) { out.append(HASANTA).append("ব"); joinable = true }
                    else { out.append("ও"); joinable = false }
                    i += 1; done = true; break
                }
                if (len == 1 && k == "Z") {
                    // ya-phala
                    out.append(HASANTA).append("য")
                    joinable = true
                    i += 1; done = true; break
                }
            }
            if (!done) {
                out.append(src[i])
                joinable = false
                i++
            }
        }
        return out.toString()
    }
}
