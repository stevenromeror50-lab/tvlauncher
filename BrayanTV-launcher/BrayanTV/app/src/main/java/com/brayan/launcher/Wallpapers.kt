package com.brayan.launcher

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.random.Random

object Wallpapers {
    val builtIn = listOf("Cielo nocturno", "Manejo nocturno", "Ciudad neón")

    fun dir(ctx: Context): File = File(ctx.filesDir, "wallpapers").apply { mkdirs() }

    fun userFiles(ctx: Context): List<File> =
        dir(ctx).listFiles()?.filter { it.isFile }?.sortedBy { it.name } ?: emptyList()

    fun names(ctx: Context): List<String> =
        builtIn + userFiles(ctx).mapIndexed { i, _ -> "Mi fondo ${i + 1}" }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("brayantv", Context.MODE_PRIVATE)

    fun selected(ctx: Context): Int =
        prefs(ctx).getInt("wall", 0).coerceIn(0, (names(ctx).size - 1).coerceAtLeast(0))

    fun select(ctx: Context, i: Int) {
        prefs(ctx).edit().putInt("wall", i).apply()
    }

    fun load(ctx: Context, index: Int): ImageBitmap? {
        val f = userFiles(ctx).getOrNull(index - builtIn.size) ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, bounds)
        var s = 1
        while (bounds.outWidth / (s * 2) >= 1920 && bounds.outHeight / (s * 2) >= 1080) s *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = s }
        return BitmapFactory.decodeFile(f.path, opts)?.asImageBitmap()
    }
}

@Composable
fun WallpaperLayer(index: Int, version: Int) {
    val ctx = LocalContext.current
    Crossfade(targetState = index to version, animationSpec = tween(700), label = "wall") { state ->
        val i = state.first
        val v = state.second
        if (i < Wallpapers.builtIn.size) {
            when (i) {
                0 -> NightSky()
                1 -> NightDrive()
                else -> NeonCity()
            }
        } else {
            val bmp by produceState<ImageBitmap?>(null, i, v) {
                value = withContext(Dispatchers.IO) { Wallpapers.load(ctx, i) }
            }
            val b = bmp
            if (b != null) {
                Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Box(Modifier.fillMaxSize().background(Color.Black))
            }
        }
    }
}

private data class Star(val x: Float, val y: Float, val r: Float, val a: Float)

@Composable
private fun NightSky() {
    val stars = remember {
        val r = Random(7)
        val band = List(2600) {
            val t = r.nextFloat()
            val n = (r.nextFloat() + r.nextFloat() + r.nextFloat() + r.nextFloat() - 2f) / 2f
            Star(
                -.1f + t * 1.25f + n * .12f,
                1.05f - t * .95f + n * .22f,
                if (r.nextFloat() < .06f) 2.2f else 1.1f,
                .12f + r.nextFloat() * .6f
            )
        }
        val bright = List(220) { Star(r.nextFloat(), r.nextFloat(), .6f + r.nextFloat() * 1.5f, .35f + r.nextFloat() * .6f) }
        band + bright
    }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF02040A), Color(0xFF08101F), Color(0xFF0D1A31))))
        val k = size.width / 1920f
        for (s in stars) {
            drawCircle(Color(0xFFDCE4FF).copy(alpha = s.a), s.r * k, Offset(s.x * size.width, s.y * size.height))
        }
        val p = Path().apply {
            moveTo(0f, 0f)
            lineTo(620f * k, 0f)
            lineTo(560f * k, 70f * k)
            lineTo(470f * k, 90f * k)
            lineTo(430f * k, 180f * k)
            lineTo(350f * k, 205f * k)
            lineTo(250f * k, 160f * k)
            lineTo(120f * k, 230f * k)
            lineTo(0f, 190f * k)
            close()
        }
        drawPath(p, Color(0xFF010206))
    }
}

@Composable
private fun NightDrive() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(
            Brush.verticalGradient(
                0f to Color(0xFF080520),
                .5f to Color(0xFF2A1050),
                .62f to Color(0xFFD8487A),
                .63f to Color(0xFF1A0B30),
                1f to Color(0xFF05030E)
            )
        )
        val road = Path().apply {
            moveTo(w * .45f, h * .63f)
            lineTo(w * .55f, h * .63f)
            lineTo(w * .88f, h)
            lineTo(w * .12f, h)
            close()
        }
        drawPath(road, Color(0xFF0A0618))
        for (m in 0 until 12) {
            val dx = (70f + m * 8f) * (w / 1920f) * (1f + m * .12f)
            val y = h * (.61f + m * .006f)
            drawCircle(Color(0xFFFF5A8C), (3f + m * .5f) * (w / 1920f), Offset(w * .45f - dx, y))
            drawCircle(Color(0xFF5ADCFF), (3f + m * .5f) * (w / 1920f), Offset(w * .55f + dx, y))
        }
    }
}

@Composable
private fun NeonCity() {
    val blds = remember {
        val r = Random(11)
        List(22) { Triple(it * 90f, 220f + r.nextFloat() * 520f, if (r.nextBoolean()) 0 else 1) }
    }
    Canvas(Modifier.fillMaxSize()) {
        val k = size.width / 1920f
        drawRect(Brush.verticalGradient(listOf(Color(0xFF05030C), Color(0xFF16082E), Color(0xFF0A0418))))
        drawCircle(
            Brush.radialGradient(listOf(Color(0x59FF28AA), Color.Transparent), Offset(480f * k, 760f * k), 700f * k),
            700f * k, Offset(480f * k, 760f * k)
        )
        drawCircle(
            Brush.radialGradient(listOf(Color(0x4D28DCFF), Color.Transparent), Offset(1440f * k, 760f * k), 700f * k),
            700f * k, Offset(1440f * k, 760f * k)
        )
        for ((x, hh, c) in blds) {
            val top = size.height - hh * k
            drawRect(Color(0xF20C081C), Offset(x * k, top), Size(84f * k, hh * k))
            drawRect(
                if (c == 0) Color(0xCCFF3CB4) else Color(0xCC3CE6FF),
                Offset(x * k, top), Size(84f * k, 3f * k)
            )
        }
    }
}
