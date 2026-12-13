package com.brayan.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * El diseño está hecho sobre un escenario de 1920x1080. LocalK convierte esas
 * unidades al tamaño real de la pantalla (en dp), así se ve igual en 720p y 1080p.
 */
val LocalK = compositionLocalOf { 0.5f }

@Composable
fun Int.d(): Dp = (this * LocalK.current).dp

@Composable
fun Int.t(): TextUnit = (this * LocalK.current).sp

val Ink = Color(0xFFF4F6FB)
val InkDim = Color(0xFFB4BACB)
val FocusBg = Color(0xFFF6F8FC)
val FocusInk = Color(0xFF0D1220)

/** Vidrio líquido: translúcido, con brillo arriba y borde luminoso. Enfocado = blanco sólido. */
fun Modifier.glass(shape: Shape, focused: Boolean = false): Modifier =
    if (focused) {
        this.clip(shape).background(FocusBg, shape)
    } else {
        this.clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = .17f),
                        Color.White.copy(alpha = .04f),
                        Color.White.copy(alpha = .09f)
                    )
                ),
                shape
            )
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = .30f), Color.Transparent),
                        center = Offset(size.width * .22f, -size.height * .1f),
                        radius = size.width * .75f
                    )
                )
            }
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = .55f),
                        Color.White.copy(alpha = .10f),
                        Color.White.copy(alpha = .30f)
                    )
                ),
                shape
            )
    }
