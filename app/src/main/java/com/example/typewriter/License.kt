package com.example.typewriter

import android.content.Context
import android.provider.Settings
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Offline unlock codes. After a customer pays by bKash/Nagad and sends their Device ID,
 * the owner generates a code for that device (see tools/code-generator) and sends it back.
 * This is a soft lock: fine for a small start, not strong protection.
 */
object License {

    /** 8 hex characters, stable per device and app install. */
    fun deviceId(ctx: Context): String {
        val raw = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown"
        val d = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return d.take(4).joinToString("") { "%02X".format(it) }
    }

    fun pretty(id: String) = id.substring(0, 4) + "-" + id.substring(4)

    fun codeFor(deviceId: String, itemId: String): String? {
        val secret = BuildConfig.LICENSE_SECRET
        if (secret.isEmpty()) return null
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(), "HmacSHA256"))
        val hex = mac.doFinal("$deviceId:$itemId".toByteArray())
            .joinToString("") { "%02X".format(it) }.substring(0, 10)
        return hex.substring(0, 5) + "-" + hex.substring(5)
    }

    /** Returns the unlocked item id (a theme id or ALL), or null if the code is wrong. */
    fun verify(ctx: Context, input: String): String? {
        val clean = input.trim().uppercase().replace(" ", "")
        val id = deviceId(ctx)
        val items = Themes.all.filter { it.price > 0 }.map { it.id } + Themes.ALL_ID
        return items.firstOrNull { codeFor(id, it) == clean }
    }
}
