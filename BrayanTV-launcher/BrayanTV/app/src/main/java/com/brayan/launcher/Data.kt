package com.brayan.launcher

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent

data class AppDef(val id: String, val label: String, val pkgs: List<String>)

/** Las seis apps del inicio. Se prueba cada paquete en orden (versión de TV primero). */
val APPS = listOf(
    AppDef("spotify", "Spotify", listOf("com.spotify.tv.android", "com.spotify.music")),
    AppDef("soundcloud", "SoundCloud", listOf("com.soundcloud.android")),
    AppDef("youtube", "YouTube", listOf("com.google.android.youtube.tv", "com.google.android.youtube")),
    AppDef("netflix", "Netflix", listOf("com.netflix.ninja", "com.netflix.mediaclient")),
    AppDef("prime", "Prime Video", listOf("com.amazon.amazonvideo.livingroom", "com.amazon.avod.thirdpartyclient")),
    AppDef("hbo", "HBO Max", listOf("com.wbd.stream", "com.hbo.hbonow", "com.hbo.hbomax"))
)

fun launchApp(ctx: Context, pkgs: List<String>): Boolean {
    val pm = ctx.packageManager
    for (p in pkgs) {
        val i = pm.getLeanbackLaunchIntentForPackage(p) ?: pm.getLaunchIntentForPackage(p)
        if (i != null) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return try {
                ctx.startActivity(i)
                true
            } catch (e: Exception) {
                false
            }
        }
    }
    return false
}

fun openSettings(ctx: Context, action: String): Boolean {
    return try {
        ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: Exception) {
        false
    }
}
