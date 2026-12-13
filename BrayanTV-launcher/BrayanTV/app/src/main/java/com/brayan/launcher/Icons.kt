package com.brayan.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import kotlin.math.cos
import kotlin.math.sin

enum class Ic { Lock, Wifi, Toggles, Gear, Prev, Next, Play, Pause, Headphones, Search, Access, Display, Moon, Image, ImgPlus, Volume, Check }

@Composable
fun GIcon(kind: Ic, color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { paintIcon(kind, color) }
}

private fun DrawScope.paintIcon(kind: Ic, c: Color) {
    val u = size.width / 24f
    val st = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun o(x: Float, y: Float) = Offset(x * u, y * u)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(c, o(x1, y1), o(x2, y2), strokeWidth = 2f * u, cap = StrokeCap.Round)
    fun poly(pts: List<Pair<Float, Float>>, fill: Boolean) {
        val path = Path()
        path.moveTo(pts[0].first * u, pts[0].second * u)
        for (i in 1 until pts.size) path.lineTo(pts[i].first * u, pts[i].second * u)
        if (fill) path.close()
        drawPath(path, c, style = if (fill) Fill else st)
    }
    fun rr(x: Float, y: Float, w: Float, h: Float, r: Float, fill: Boolean) =
        drawRoundRect(c, o(x, y), Size(w * u, h * u), CornerRadius(r * u, r * u), style = if (fill) Fill else st)
    fun circ(x: Float, y: Float, r: Float, fill: Boolean) =
        drawCircle(c, r * u, o(x, y), style = if (fill) Fill else st)
    fun arc(cx: Float, cy: Float, r: Float, start: Float, sweep: Float) =
        drawArc(c, start, sweep, false, o(cx - r, cy - r), Size(2 * r * u, 2 * r * u), style = st)

    when (kind) {
        Ic.Play -> poly(listOf(8f to 5.5f, 8f to 18.5f, 19f to 12f), true)
        Ic.Pause -> {
            rr(6.5f, 5f, 4f, 14f, 1.2f, true)
            rr(13.5f, 5f, 4f, 14f, 1.2f, true)
        }
        Ic.Prev -> {
            line(6.5f, 5.5f, 6.5f, 18.5f)
            poly(listOf(19f to 5.8f, 19f to 18.2f, 9.5f to 12f), true)
        }
        Ic.Next -> {
            line(17.5f, 5.5f, 17.5f, 18.5f)
            poly(listOf(5f to 5.8f, 5f to 18.2f, 14.5f to 12f), true)
        }
        Ic.Search -> {
            circ(10.5f, 10.5f, 6.5f, false)
            line(15.5f, 15.5f, 21f, 21f)
        }
        Ic.Gear -> {
            circ(12f, 12f, 3.2f, false)
            circ(12f, 12f, 6.8f, false)
            for (i in 0 until 8) {
                val a = (i * 45f) * (Math.PI.toFloat() / 180f)
                line(12f + cos(a) * 8.8f, 12f + sin(a) * 8.8f, 12f + cos(a) * 11f, 12f + sin(a) * 11f)
            }
        }
        Ic.Wifi -> {
            arc(12f, 19.5f, 12f, 225f, 90f)
            arc(12f, 19.5f, 8f, 225f, 90f)
            arc(12f, 19.5f, 4f, 225f, 90f)
            circ(12f, 19.5f, 1.3f, true)
        }
        Ic.Toggles -> {
            rr(3f, 3.5f, 18f, 7.5f, 3.75f, false)
            circ(16.5f, 7.25f, 2f, true)
            rr(3f, 13f, 18f, 7.5f, 3.75f, true)
        }
        Ic.Lock -> {
            rr(5f, 11f, 14f, 10f, 2.5f, true)
            arc(12f, 8f, 4f, 180f, 180f)
            line(8f, 8f, 8f, 11f)
            line(16f, 8f, 16f, 11f)
        }
        Ic.Headphones -> {
            arc(12f, 12f, 8f, 180f, 180f)
            line(4f, 12f, 4f, 15f)
            line(20f, 12f, 20f, 15f)
            rr(3f, 13.5f, 4.5f, 7f, 1.8f, true)
            rr(16.5f, 13.5f, 4.5f, 7f, 1.8f, true)
        }
        Ic.Access -> {
            circ(12f, 12f, 9.5f, false)
            circ(12f, 7.4f, 1.3f, true)
            poly(listOf(7f to 10.2f, 12f to 11.2f, 17f to 10.2f), false)
            line(12f, 11.2f, 12f, 14.5f)
            poly(listOf(9.4f to 18f, 12f to 14.5f, 14.6f to 18f), false)
        }
        Ic.Display -> {
            rr(3f, 4.5f, 18f, 12f, 2.2f, false)
            line(9f, 20f, 15f, 20f)
            line(12f, 16.5f, 12f, 20f)
        }
        Ic.Moon -> {
            val a = Path().apply { addOval(Rect(o(11f, 12f), 8f * u)) }
            val b = Path().apply { addOval(Rect(o(15.5f, 9f), 7f * u)) }
            drawPath(Path.combine(PathOperation.Difference, a, b), c)
        }
        Ic.Image -> {
            rr(3.5f, 4.5f, 17f, 15f, 2.5f, false)
            circ(9f, 10f, 1.6f, false)
            poly(listOf(4f to 17f, 9f to 12.5f, 13f to 16f, 16f to 13.5f, 20.5f to 17.5f), false)
        }
        Ic.ImgPlus -> {
            rr(3.5f, 5.5f, 14f, 14f, 2.5f, false)
            poly(listOf(4f to 17f, 8f to 13f, 11f to 16f, 13f to 14f, 17f to 18f), false)
            line(19f, 3f, 19f, 9f)
            line(16f, 6f, 22f, 6f)
        }
        Ic.Volume -> {
            poly(listOf(4f to 9.5f, 7.5f to 9.5f, 12f to 5.5f, 12f to 18.5f, 7.5f to 14.5f, 4f to 14.5f), true)
            arc(12f, 12f, 4.2f, -45f, 90f)
            arc(12f, 12f, 8f, -45f, 90f)
        }
        Ic.Check -> poly(listOf(4.5f to 12.5f, 9.5f to 17.5f, 19.5f to 6.5f), false)
    }
}
