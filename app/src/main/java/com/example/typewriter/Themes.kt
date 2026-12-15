package com.example.typewriter

import android.content.SharedPreferences

/** price == 0 means free. */
class KeyTheme(
    val id: String, val name: String, val price: Int,
    val bg: Int, val paper: Int, val ink: Int, val muted: Int, val face: Int, val hi: Int,
    val rim: Int, val edge: Int, val drop: Int, val accent: Int, val carriage: Int,
    val rail: Int, val ledOff: Int, val keyInk: Int
) {
    /** Light colour for the carriage beam and key glow. 0 = none, 1 = rainbow (hue cycles). */
    val glow: Int get() = Themes.glowOf[id] ?: 0
}

object Themes {
    private fun c(v: Long) = v.toInt()

    val IVORY = KeyTheme("ivory", "Ivory Paper", 0,
        c(0xFFE6E5E9), c(0xFFF7F6F3), c(0xFF26262B), c(0xFF8C8B95), c(0xFFFBFAFC), c(0xFFFFFFFF),
        c(0xFFC4C1D1), c(0xFFA6A2B8), c(0x40282346), c(0xFFD8352F), c(0xFFF4F3F6),
        c(0xFF2C3140), c(0xFFB9B6C4), c(0xFF2B2A33))

    val MIDNIGHT = KeyTheme("midnight", "Midnight Chrome", 0,
        c(0xFF0F1117), c(0xFF1A1D25), c(0xFFECE7DA), c(0xFF787B88), c(0xFF1A1C23), c(0xFF2C2F3A),
        c(0xFF4B4F5E), c(0xFF70758A), c(0xA6000000), c(0xFFD8352F), c(0xFFE9E8EC),
        c(0xFF3D4355), c(0xFF4C5060), c(0xFFE9E6DD))

    val GRAPHITE = KeyTheme("graphite", "Graphite", 0,
        c(0xFF25272B), c(0xFF34373D), c(0xFFE8E8EA), c(0xFF8F939C), c(0xFF454951), c(0xFF5A5F69),
        c(0xFF6A707C), c(0xFF8C93A1), c(0x99000000), c(0xFFE5484D), c(0xFFD9DBE0),
        c(0xFF1B1D20), c(0xFF5A5F69), c(0xFFF2F2F4))

    val PHOSPHOR = KeyTheme("phosphor", "Retro Terminal", 49,
        c(0xFF050B07), c(0xFF0A140E), c(0xFF4DFF88), c(0xFF2E7A4A), c(0xFF0C1A12), c(0xFF143324),
        c(0xFF1F5C3A), c(0xFF2F9158), c(0xA6000000), c(0xFFC7402D), c(0xFF14281D),
        c(0xFF2F9158), c(0xFF1B3A2A), c(0xFF6BFFA0))

    val ROYAL = KeyTheme("royal", "Royal Blue", 49,
        c(0xFF0B1A33), c(0xFF12254A), c(0xFFF2F6FF), c(0xFF8AA3D6), c(0xFF1B3B78), c(0xFF2A56A8),
        c(0xFF3C6BC7), c(0xFF8FB0FF), c(0xA6000000), c(0xFFE94F64), c(0xFFDCE8FF),
        c(0xFF3C6BC7), c(0xFF2A3F6B), c(0xFFFFFFFF))

    val ROSE = KeyTheme("rose", "Rose Gold", 59,
        c(0xFFF3E3DE), c(0xFFFFF4F0), c(0xFF4A2C2C), c(0xFFA88078), c(0xFFF9DDD4), c(0xFFFFEDE8),
        c(0xFFD9A596), c(0xFFB9806F), c(0x40502828), c(0xFFB5485D), c(0xFFFFEFE9),
        c(0xFF8A5A52), c(0xFFD6B7AE), c(0xFF5A3030))

    val SUNSET = KeyTheme("sunset", "Sunset", 59,
        c(0xFF2A1220), c(0xFF3A1A2E), c(0xFFFFE3C8), c(0xFFB88A8A), c(0xFF5A2540), c(0xFF8A3A4F),
        c(0xFFFF8A4C), c(0xFFFFB36B), c(0xA6000000), c(0xFFFF5A5F), c(0xFFFFD9B0),
        c(0xFFFF8A4C), c(0xFF6A3345), c(0xFFFFE9D6))

    val NEON = KeyTheme("neon", "Neon Violet", 69,
        c(0xFF100A1F), c(0xFF1A1033), c(0xFFE9DDFF), c(0xFF8E7BC0), c(0xFF24154A), c(0xFF3A2278),
        c(0xFF8A5CFF), c(0xFFC3A6FF), c(0xA6000000), c(0xFFFF3EA5), c(0xFFD8C6FF),
        c(0xFF8A5CFF), c(0xFF3A2A66), c(0xFFF1E8FF))

    val GOLD = KeyTheme("gold", "Gold Noir", 79,
        c(0xFF0B0B0C), c(0xFF151517), c(0xFFF1E3B5), c(0xFF8A7B4A), c(0xFF1A1A1D), c(0xFF2B2B30),
        c(0xFFC9A24B), c(0xFFF0D27A), c(0xA6000000), c(0xFF9E2B2B), c(0xFFE6C772),
        c(0xFFC9A24B), c(0xFF3A3322), c(0xFFE9CF86))

    val RGB = KeyTheme("rgb", "RGB Pulse", 79,
        c(0xFF0A0A10), c(0xFF12121C), c(0xFFF4F4FF), c(0xFF7C7C99), c(0xFF14141E), c(0xFF242436),
        c(0xFF3A3A55), c(0xFF6A6A90), c(0xA6000000), c(0xFFE5484D), c(0xFFE9E8EF),
        c(0xFF3A3A55), c(0xFF33334A), c(0xFFF4F4FF))

    val all = listOf(IVORY, MIDNIGHT, GRAPHITE, PHOSPHOR, ROYAL, ROSE, SUNSET, NEON, GOLD, RGB)

    val glowOf: Map<String, Int> = mapOf(
        "phosphor" to c(0xFF4DFF88), "royal" to c(0xFF6AA8FF), "rose" to c(0xFFFFB3A7),
        "sunset" to c(0xFFFFB36B), "neon" to c(0xFFB48CFF), "gold" to c(0xFFFFDD88), "rgb" to 1
    )

    const val ALL_ID = "ALL"

    fun byId(id: String?): KeyTheme = all.firstOrNull { it.id == id } ?: IVORY

    fun isUnlocked(prefs: SharedPreferences, t: KeyTheme): Boolean {
        if (t.price == 0) return true
        val set = prefs.getStringSet("unlocked", emptySet()) ?: emptySet()
        return set.contains(t.id) || set.contains(ALL_ID)
    }

    fun unlock(prefs: SharedPreferences, itemId: String) {
        val set = HashSet(prefs.getStringSet("unlocked", emptySet()) ?: emptySet())
        set.add(itemId)
        prefs.edit().putStringSet("unlocked", set).apply()
    }

    /** The selected theme, or Ivory if the saved one is premium and not unlocked. */
    fun current(prefs: SharedPreferences): KeyTheme {
        val t = byId(prefs.getString("theme", IVORY.id))
        return if (isUnlocked(prefs, t)) t else IVORY
    }
}
