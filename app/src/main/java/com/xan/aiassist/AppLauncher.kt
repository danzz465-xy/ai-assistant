package com.xan.aiassist

import android.content.Context
import android.content.Intent
import android.net.Uri

object AppLauncher {

    private val map = mapOf(
        "wa" to "com.whatsapp",
        "whatsapp" to "com.whatsapp",
        "wa business" to "com.whatsapp.w4b",
        "ig" to "com.instagram.android",
        "instagram" to "com.instagram.android",
        "tiktok" to "com.zhiliaoapp.musically",
        "pubg" to "com.tencent.ig",
        "ml" to "com.mobile.legends",
        "mobile legends" to "com.mobile.legends",
        "youtube" to "com.google.android.youtube",
        "yt" to "com.google.android.youtube",
        "chrome" to "com.android.chrome",
        "browser" to "com.android.chrome",
        "spotify" to "com.spotify.music"
    )

    fun resolve(name: String): String? {
        val k = name.trim().lowercase()
        if (map.containsKey(k)) return map[k]
        for ((alias, pkg) in map) {
            if (k.contains(alias) || alias.contains(k)) return pkg
        }
        return null
    }

    fun launch(ctx: Context, pkg: String): Boolean {
        return try {
            val intent = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
            true
        } catch (_: Exception) { false }
    }

    fun openUrl(ctx: Context, url: String) {
        try {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(i)
        } catch (_: Exception) {}
    }
}
