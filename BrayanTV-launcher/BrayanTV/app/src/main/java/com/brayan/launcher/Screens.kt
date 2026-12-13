package com.brayan.launcher

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.material3.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class Overlay { None, Panel, Now, Saver, AddWall }

object Signals {
    val home = MutableStateFlow(0)
}

// ---------------------------------------------------------------- piezas base

@Composable
fun T(
    text: String,
    size: Int,
    modifier: Modifier = Modifier,
    color: Color = Ink,
    weight: FontWeight = FontWeight.Medium,
    maxLines: Int = Int.MAX_VALUE,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    family: FontFamily? = null,
    align: TextAlign? = null
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size.t(),
        fontWeight = weight,
        fontFamily = family,
        letterSpacing = letterSpacing,
        lineHeight = lineHeight,
        textAlign = align,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun GlassBox(
    onClick: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    requester: FocusRequester? = null,
    focusScale: Float = 1.06f,
    content: @Composable BoxScope.(Boolean) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (focused) focusScale else 1f, tween(180), label = "focusScale")
    val src = remember { MutableInteractionSource() }
    var m = modifier.graphicsLayer { scaleX = sc; scaleY = sc }
    if (requester != null) m = m.focusRequester(requester)
    Box(
        m.glass(shape, focused)
            .onFocusChanged { focused = it.isFocused }
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content(focused) }
}

private fun fmt(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

private fun homeTime(): String {
    val c = Calendar.getInstance()
    val h = c.get(Calendar.HOUR).let { if (it == 0) 12 else it }
    return "$h:${c.get(Calendar.MINUTE).toString().padStart(2, '0')}"
}

private fun homeDate(): String =
    SimpleDateFormat("EEEE, d 'de' MMMM", Locale("es")).format(Date()).replaceFirstChar { it.uppercase() }

private fun storageText(ctx: Context): String {
    val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mi)
    val ram = mi.availMem / 1073741824.0
    val sf = StatFs(Environment.getDataDirectory().path)
    val free = sf.availableBytes / 1073741824.0
    return String.format(Locale("es"), "%.1f GB de RAM libre · %.1f GB libres", ram, free)
}

private fun wifiText(ctx: Context): String {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    @Suppress("DEPRECATION")
    val ok = cm.activeNetworkInfo?.isConnected == true
    return if (ok) "Conectado" else "Sin conexión"
}

// ---------------------------------------------------------------- raíz

@Composable
fun AppRoot() {
    val ctx = LocalContext.current
    var overlay by remember { mutableStateOf(Overlay.None) }
    var wallIndex by remember { mutableIntStateOf(Wallpapers.selected(ctx)) }
    var wallVersion by remember { mutableIntStateOf(0) }
    var toastMsg by remember { mutableStateOf<String?>(null) }
    val homeTick by Signals.home.collectAsState()

    LaunchedEffect(homeTick) { overlay = Overlay.None }
    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            delay(2300)
            toastMsg = null
        }
    }
    BackHandler(enabled = true) { if (overlay != Overlay.None) overlay = Overlay.None }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF04060B))) {
        val k = maxWidth.value / 1920f
        CompositionLocalProvider(LocalK provides k) {
            WallpaperLayer(wallIndex, wallVersion)
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color(0x59030610), .3f to Color.Transparent, .55f to Color.Transparent, 1f to Color(0x8C030610)
                    )
                )
            )
            val dim by animateFloatAsState(if (overlay == Overlay.Panel) .42f else 0f, tween(350), label = "dim")
            Box(Modifier.fillMaxSize().background(Color(0xFF040812).copy(alpha = dim)))

            HomeScreen(
                overlay = overlay,
                onOverlay = { overlay = it },
                onToast = { toastMsg = it }
            )

            AnimatedVisibility(
                visible = overlay == Overlay.Panel,
                enter = fadeIn(tween(250)) + scaleIn(tween(250), initialScale = .96f, transformOrigin = TransformOrigin(1f, 0f)),
                exit = fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                ControlPanel(
                    wallName = Wallpapers.names(ctx).getOrElse(wallIndex) { "" },
                    onCycleWall = {
                        val n = Wallpapers.names(ctx).size
                        wallIndex = (wallIndex + 1) % n
                        Wallpapers.select(ctx, wallIndex)
                        toastMsg = "Fondo: " + Wallpapers.names(ctx)[wallIndex]
                    },
                    onClock = { overlay = Overlay.Saver },
                    onAddWall = { overlay = Overlay.AddWall },
                    onToast = { toastMsg = it }
                )
            }

            AnimatedVisibility(visible = overlay == Overlay.Now, enter = fadeIn(tween(350)), exit = fadeOut(tween(250))) {
                NowPlaying(onToast = { toastMsg = it })
            }
            AnimatedVisibility(visible = overlay == Overlay.AddWall, enter = fadeIn(tween(300)), exit = fadeOut(tween(200))) {
                AddWallScreen(
                    onClose = { overlay = Overlay.None },
                    onUploaded = {
                        wallVersion++
                        val n = Wallpapers.names(ctx).size
                        wallIndex = n - 1
                        Wallpapers.select(ctx, wallIndex)
                        toastMsg = "Fondo añadido"
                    }
                )
            }
            AnimatedVisibility(visible = overlay == Overlay.Saver, enter = fadeIn(tween(700)), exit = fadeOut(tween(400))) {
                ClockSaver(onClose = { overlay = Overlay.None })
            }

            val shown by produceState("", toastMsg) { if (toastMsg != null) value = toastMsg ?: "" }
            AnimatedVisibility(
                visible = toastMsg != null,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(300)),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 36.d())
            ) {
                Box(Modifier.glass(RoundedCornerShape(40.d())).background(Color(0x66000000)).padding(horizontal = 36.d(), vertical = 18.d())) {
                    T(shown, 26)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- inicio

@Composable
fun HomeScreen(overlay: Overlay, onOverlay: (Overlay) -> Unit, onToast: (String) -> Unit) {
    val ctx = LocalContext.current
    val track by Media.track.collectAsState()
    val playing by Media.playing.collectAsState()
    val pos by produceState(0L) { while (true) { value = Media.positionMs(); delay(500) } }
    val hm by produceState("") { while (true) { value = homeTime(); delay(5000) } }
    val date by produceState("") { while (true) { value = homeDate(); delay(30000) } }

    val playReq = remember { FocusRequester() }
    val toggleReq = remember { FocusRequester() }
    val listenReq = remember { FocusRequester() }
    var prevOverlay by remember { mutableStateOf(Overlay.None) }
    LaunchedEffect(overlay) {
        if (overlay == Overlay.None) {
            delay(90)
            try {
                when (prevOverlay) {
                    Overlay.Panel, Overlay.AddWall -> toggleReq.requestFocus()
                    Overlay.Now -> listenReq.requestFocus()
                    else -> playReq.requestFocus()
                }
            } catch (e: Exception) {
                // el destino aún no está listo
            }
        }
        prevOverlay = overlay
    }

    val blocked = overlay != Overlay.None
    val mediaAlpha by animateFloatAsState(if (overlay == Overlay.Panel) .16f else 1f, tween(350), label = "mediaAlpha")
    val homeAlpha by animateFloatAsState(if (overlay == Overlay.Saver) 0f else 1f, tween(500), label = "homeAlpha")
    val hasAccess = remember(overlay) { Media.hasAccess(ctx) }

    Box(Modifier.fillMaxSize().focusProperties { canFocus = !blocked }.graphicsLayer { alpha = homeAlpha }) {
        // reloj y fecha
        Row(Modifier.offset(96.d(), 84.d()), verticalAlignment = Alignment.CenterVertically) {
            T(hm, 40)
            Spacer(Modifier.width(22.d()))
            Box(Modifier.width(2.d()).height(34.d()).background(Color.White.copy(alpha = .4f)))
            Spacer(Modifier.width(22.d()))
            T(date, 40)
        }

        // botones de arriba
        Row(
            Modifier.align(Alignment.TopEnd).padding(top = 66.d(), end = 96.d()),
            horizontalArrangement = Arrangement.spacedBy(18.d()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassBox({ if (!launchApp(ctx, listOf("com.android.vending"))) onToast("No hay tienda de apps") }, RoundedCornerShape(34.d()), Modifier.height(68.d())) { f ->
                Row(Modifier.padding(horizontal = 30.d()), verticalAlignment = Alignment.CenterVertically) {
                    GIcon(Ic.Lock, if (f) FocusInk else Ink, 28.d())
                    Spacer(Modifier.width(14.d()))
                    T("Tienda", 26, color = if (f) FocusInk else Ink)
                }
            }
            GlassBox({ if (!openSettings(ctx, Settings.ACTION_WIFI_SETTINGS)) onToast("No disponible en este TV") }, RoundedCornerShape(34.d()), Modifier.height(68.d())) { f ->
                Row(Modifier.padding(horizontal = 30.d()), verticalAlignment = Alignment.CenterVertically) {
                    GIcon(Ic.Wifi, if (f) FocusInk else Ink, 28.d())
                    Spacer(Modifier.width(14.d()))
                    T(wifiText(ctx), 26, color = if (f) FocusInk else Ink)
                }
            }
            GlassBox({ onOverlay(Overlay.Panel) }, CircleShape, Modifier.size(68.d()), toggleReq) { f ->
                GIcon(Ic.Toggles, if (f) FocusInk else Ink, 32.d())
            }
            GlassBox({ if (!openSettings(ctx, Settings.ACTION_SETTINGS)) onToast("No disponible en este TV") }, CircleShape, Modifier.size(68.d())) { f ->
                GIcon(Ic.Gear, if (f) FocusInk else Ink, 32.d())
            }
        }

        // reproductor
        Column(Modifier.offset(96.d(), 418.d()).width(1728.d()).graphicsLayer { alpha = mediaAlpha }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val art = track?.art
                val artImg = remember(art) { art?.asImageBitmap() }
                Box(
                    Modifier.size(224.d()).clip(RoundedCornerShape(22.d()))
                        .background(Brush.linearGradient(listOf(Color(0xFF1B2A4A), Color(0xFF0A1226)))),
                    contentAlignment = Alignment.Center
                ) {
                    if (artImg != null) Image(artImg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else T("♪", 90, color = InkDim)
                }
                Spacer(Modifier.width(44.d()))
                Column {
                    T(track?.title?.ifBlank { "Sin título" } ?: "Nada reproduciéndose", 56, weight = FontWeight.Bold, maxLines = 1, modifier = Modifier.width(1300.d()))
                    Spacer(Modifier.height(8.d()))
                    T(
                        track?.artist?.uppercase()
                            ?: if (hasAccess) "ABRE SPOTIFY O SOUNDCLOUD" else "ACTIVA EL ACCESO A NOTIFICACIONES PARA VER LO QUE SUENA",
                        24, color = InkDim, maxLines = 1, modifier = Modifier.width(1300.d())
                    )
                    Spacer(Modifier.height(26.d()))
                    Row(horizontalArrangement = Arrangement.spacedBy(18.d()), verticalAlignment = Alignment.CenterVertically) {
                        GlassBox({ Media.prev() }, CircleShape, Modifier.size(84.d())) { f -> GIcon(Ic.Prev, if (f) FocusInk else Ink, 38.d()) }
                        GlassBox({ Media.togglePlay() }, CircleShape, Modifier.size(84.d()), playReq) { f ->
                            GIcon(if (playing) Ic.Pause else Ic.Play, if (f) FocusInk else Ink, 38.d())
                        }
                        GlassBox({ Media.next() }, CircleShape, Modifier.size(84.d())) { f -> GIcon(Ic.Next, if (f) FocusInk else Ink, 38.d()) }
                        GlassBox(
                            {
                                when {
                                    track != null -> onOverlay(Overlay.Now)
                                    !hasAccess -> { if (!openSettings(ctx, "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) onToast("Activa el acceso a notificaciones en Ajustes") }
                                    else -> onToast("Pon música en Spotify o SoundCloud")
                                }
                            },
                            RoundedCornerShape(42.d()), Modifier.height(84.d()), listenReq
                        ) { f ->
                            Row(Modifier.padding(horizontal = 40.d()), verticalAlignment = Alignment.CenterVertically) {
                                GIcon(Ic.Headphones, if (f) FocusInk else Ink, 34.d())
                                Spacer(Modifier.width(14.d()))
                                T("Escuchar", 30, color = if (f) FocusInk else Ink)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.d()))
            val dur = track?.durationMs ?: 0L
            val frac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth().height(50.d())) {
                T(fmt(pos), 20, Modifier.align(Alignment.TopStart), InkDim)
                T(if (dur > 0) "-" + fmt(dur - pos) else "", 20, Modifier.align(Alignment.TopEnd), InkDim)
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(4.d()).background(Color.White.copy(alpha = .28f)))
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(frac).height(4.d()).background(Color.White))
            }
        }

        // fila de apps
        Row(
            Modifier.offset(96.d(), 784.d()).width(1728.d()).height(212.d())
                .glass(RoundedCornerShape(40.d())).padding(horizontal = 44.d()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(26.d())
        ) {
            for (app in APPS) {
                AppTile(app) {
                    if (!launchApp(ctx, app.pkgs)) onToast("${app.label} no está instalada")
                }
            }
        }
    }
}

@Composable
fun AppTile(app: AppDef, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val sc by animateFloatAsState(if (focused) 1.12f else 1f, tween(200), label = "appScale")
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(24.d())
    val bg: Brush = when (app.id) {
        "spotify" -> SolidColor(Color(0xFF121317))
        "soundcloud" -> Brush.linearGradient(listOf(Color(0xFFFF7A1A), Color(0xFFFF4D00)))
        "youtube", "netflix" -> SolidColor(Color(0xFFF7F7F9))
        "prime" -> SolidColor(Color(0xFF0F171E))
        else -> Brush.linearGradient(listOf(Color(0xFF17082F), Color(0xFF5A2BD0)))
    }
    Box(
        Modifier.size(236.d(), 132.d()).zIndex(if (focused) 1f else 0f)
            .graphicsLayer { scaleX = sc; scaleY = sc }
            .clip(shape).background(bg)
            .then(if (focused) Modifier.border(5.d(), Color.White, shape) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when (app.id) {
            "spotify" -> Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.d()).clip(CircleShape).background(Color(0xFF1ED760)))
                Spacer(Modifier.width(12.d()))
                T("Spotify", 38, color = Color.White, weight = FontWeight.Bold)
            }
            "soundcloud" -> T("SoundCloud", 33, color = Color.White, weight = FontWeight.ExtraBold)
            "youtube" -> T("YouTube", 38, color = Color(0xFF1B1B1F), weight = FontWeight.ExtraBold)
            "netflix" -> T("NETFLIX", 40, color = Color(0xFFD1141F), weight = FontWeight.ExtraBold)
            "prime" -> T("prime video", 34, color = Color(0xFF19A7FF), weight = FontWeight.Bold)
            else -> T("HBO max", 38, color = Color.White, weight = FontWeight.ExtraBold)
        }
    }
}

// ---------------------------------------------------------------- panel de control

@Composable
fun InfoTile(
    icon: Ic, title: String, sub: String, modifier: Modifier = Modifier,
    blue: Boolean = false, requester: FocusRequester? = null, onClick: () -> Unit
) {
    GlassBox(onClick, RoundedCornerShape(52.d()), modifier.height(102.d()), requester, 1.04f) { f ->
        val fg = if (f) FocusInk else Ink
        Row(Modifier.fillMaxSize().padding(horizontal = 28.d()), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(62.d()).clip(CircleShape).background(
                    if (blue) Color(0xFF1F8BFF) else if (f) FocusInk.copy(alpha = .1f) else Color.White.copy(alpha = .18f)
                ),
                contentAlignment = Alignment.Center
            ) { GIcon(icon, if (blue) Color.White else fg, 32.d()) }
            Spacer(Modifier.width(22.d()))
            Column {
                T(title, 28, color = fg, weight = FontWeight.Bold, maxLines = 1)
                T(sub, 22, color = if (f) FocusInk.copy(alpha = .6f) else InkDim, maxLines = 1)
            }
        }
    }
}

@Composable
fun ControlPanel(
    wallName: String,
    onCycleWall: () -> Unit,
    onClock: () -> Unit,
    onAddWall: () -> Unit,
    onToast: (String) -> Unit
) {
    val ctx = LocalContext.current
    val track by Media.track.collectAsState()
    val playing by Media.playing.collectAsState()
    val pos by produceState(0L) { while (true) { value = Media.positionMs(); delay(1000) } }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80)
        try { first.requestFocus() } catch (e: Exception) { }
    }
    val sys = remember { storageText(ctx) }
    fun go(action: String) { if (!openSettings(ctx, action)) onToast("No disponible en este TV") }

    Column(Modifier.padding(top = 168.d(), end = 96.d()).width(760.d()), verticalArrangement = Arrangement.spacedBy(18.d())) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.d())) {
            GlassBox({ Media.togglePlay() }, RoundedCornerShape(44.d()), Modifier.weight(4f).height(222.d()), null, 1.04f) { f ->
                val fg = if (f) FocusInk else Ink
                Column(Modifier.fillMaxSize().padding(24.d()), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        val img = remember(track?.art) { track?.art?.asImageBitmap() }
                        Box(Modifier.size(88.d()).clip(RoundedCornerShape(16.d())).background(Color.White.copy(alpha = .12f))) {
                            if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                        GIcon(if (playing) Ic.Pause else Ic.Play, fg, 30.d())
                    }
                    Column {
                        T(track?.title ?: "Sin música", 30, color = fg, weight = FontWeight.Bold, maxLines = 1)
                        T(track?.artist ?: "", 22, color = if (f) FocusInk.copy(alpha = .6f) else InkDim, maxLines = 1)
                        Spacer(Modifier.height(12.d()))
                        val dur = track?.durationMs ?: 0L
                        val frac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
                        Box(Modifier.fillMaxWidth().height(5.d()).background(fg.copy(alpha = .25f))) {
                            Box(Modifier.fillMaxWidth(frac).height(5.d()).background(fg))
                        }
                    }
                }
            }
            Column(Modifier.weight(6f), verticalArrangement = Arrangement.spacedBy(18.d())) {
                InfoTile(Ic.Wifi, "Wi-Fi", wifiText(ctx), Modifier.fillMaxWidth(), blue = true, requester = first) { go(Settings.ACTION_WIFI_SETTINGS) }
                InfoTile(Ic.Volume, "Audio", "Altavoces del TV", Modifier.fillMaxWidth()) { go(Settings.ACTION_BLUETOOTH_SETTINGS) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.d())) {
            InfoTile(Ic.Moon, "Reloj", "Iniciar ahora", Modifier.weight(4f)) { onClock() }
            InfoTile(Ic.Image, "Fondo de pantalla", wallName, Modifier.weight(6f)) { onCycleWall() }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.d()), horizontalArrangement = Arrangement.SpaceBetween) {
            RoundIcon(Ic.Search) { if (!openSettings(ctx, "android.intent.action.VOICE_COMMAND")) onToast("Búsqueda no disponible") }
            RoundIcon(Ic.Access) { go(Settings.ACTION_ACCESSIBILITY_SETTINGS) }
            RoundIcon(Ic.Display) { go(Settings.ACTION_DISPLAY_SETTINGS) }
            RoundIcon(Ic.ImgPlus) { onAddWall() }
            RoundIcon(Ic.Gear) { go(Settings.ACTION_SETTINGS) }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.glass(RoundedCornerShape(29.d())).padding(horizontal = 34.d(), vertical = 14.d())) {
                T(sys, 23, color = InkDim)
            }
        }
    }
}

@Composable
fun RoundIcon(icon: Ic, onClick: () -> Unit) {
    GlassBox(onClick, CircleShape, Modifier.size(96.d()), null, 1.1f) { f ->
        GIcon(icon, if (f) FocusInk else Ink, 40.d())
    }
}

// ---------------------------------------------------------------- Escuchar (letra grande)

@Composable
fun ArtBackdrop(art: Bitmap?) {
    Crossfade(targetState = art, animationSpec = tween(1200), label = "backdrop") { b ->
        val img = remember(b) {
            if (b == null) null
            else try { Bitmap.createScaledBitmap(b, 32, 32, true).asImageBitmap() } catch (e: Exception) { null }
        }
        val inf = rememberInfiniteTransition(label = "drift")
        val rot by inf.animateFloat(-6f, 6f, infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Reverse), label = "rot")
        if (img != null) {
            Image(
                img, null,
                Modifier.fillMaxSize().graphicsLayer { scaleX = 1.7f; scaleY = 1.7f; rotationZ = rot; alpha = .92f },
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Medium
            )
        } else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF14203A), Color(0xFF05070C)))))
        }
    }
}

@Composable
fun NowPlaying(onToast: (String) -> Unit) {
    val ctx = LocalContext.current
    val track by Media.track.collectAsState()
    val playing by Media.playing.collectAsState()
    val posState = produceState(0L) { while (true) { value = Media.positionMs(); delay(70) } }
    val tr = track
    val lyrics by produceState<List<LyricLine>?>(null, tr?.title, tr?.artist) {
        value = null
        if (tr != null) value = Lyrics.fetch(tr.title, tr.artist, tr.durationMs) ?: emptyList()
    }
    val playReq = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(120)
        try { playReq.requestFocus() } catch (e: Exception) { }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF05070C))) {
        ArtBackdrop(tr?.art)
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(listOf(Color.Transparent, Color(0x61000000)), radius = 1600f)
            )
        )

        // izquierda: portada, título, progreso y controles
        Column(Modifier.offset(110.d(), 84.d()).width(540.d())) {
            val img = remember(tr?.art) { tr?.art?.asImageBitmap() }
            Box(
                Modifier.size(540.d()).clip(RoundedCornerShape(38.d()))
                    .background(Color.White.copy(alpha = .08f)),
                contentAlignment = Alignment.Center
            ) {
                if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else T("♪", 160, color = InkDim)
            }
            Spacer(Modifier.height(30.d()))
            T(tr?.title ?: "", 48, weight = FontWeight.ExtraBold, maxLines = 1)
            Spacer(Modifier.height(4.d()))
            T((tr?.artist ?: "").uppercase(), 26, color = InkDim, weight = FontWeight.SemiBold, maxLines = 1)
            Spacer(Modifier.height(26.d()))
            val dur = tr?.durationMs ?: 0L
            val pos = posState.value
            val frac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth().height(60.d())) {
                T(fmt(pos), 21, Modifier.align(Alignment.TopStart), InkDim)
                T(if (dur > 0) "-" + fmt(dur - pos) else "", 21, Modifier.align(Alignment.TopEnd), InkDim)
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(6.d()).clip(CircleShape).background(Color.White.copy(alpha = .28f)))
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(frac).height(6.d()).clip(CircleShape).background(Color.White))
            }
            Spacer(Modifier.height(24.d()))
            Row(horizontalArrangement = Arrangement.spacedBy(16.d()), verticalAlignment = Alignment.CenterVertically) {
                GlassBox({ Media.prev() }, CircleShape, Modifier.size(84.d())) { f -> GIcon(Ic.Prev, if (f) FocusInk else Ink, 38.d()) }
                GlassBox({ Media.togglePlay() }, CircleShape, Modifier.size(84.d()), playReq) { f ->
                    GIcon(if (playing) Ic.Pause else Ic.Play, if (f) FocusInk else Ink, 38.d())
                }
                GlassBox({ Media.next() }, CircleShape, Modifier.size(84.d())) { f -> GIcon(Ic.Next, if (f) FocusInk else Ink, 38.d()) }
                val appName = when {
                    tr?.pkg?.contains("spotify") == true -> "Spotify"
                    tr?.pkg?.contains("soundcloud") == true -> "SoundCloud"
                    else -> "Abrir app"
                }
                GlassBox(
                    { if (tr == null || !launchApp(ctx, listOf(tr.pkg))) onToast("No se pudo abrir la app") },
                    RoundedCornerShape(42.d()), Modifier.height(84.d())
                ) { f ->
                    Box(Modifier.padding(horizontal = 36.d())) { T(appName, 28, color = if (f) FocusInk else Ink) }
                }
            }
        }

        // derecha: letra grande
        BoxWithConstraints(
            Modifier.offset(820.d(), 0.d()).width(1010.d()).fillMaxHeight()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(0f to Color.Transparent, .16f to Color.Black, .8f to Color.Black, 1f to Color.Transparent),
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            val ls = lyrics
            if (ls == null) {
                T("Buscando letra…", 36, Modifier.align(Alignment.CenterStart), InkDim)
            } else if (ls.isEmpty()) {
                T("No hay letra sincronizada para esta canción", 36, Modifier.align(Alignment.CenterStart), InkDim)
            } else {
                val listState = rememberLazyListState()
                val topPad = with(LocalDensity.current) { (constraints.maxHeight * 0.34f).toDp() }
                val activeIdx by remember(ls) {
                    derivedStateOf {
                        val p = posState.value
                        var idx = -1
                        for (i in ls.indices) { if (ls[i].timeMs <= p) idx = i else break }
                        idx
                    }
                }
                LaunchedEffect(activeIdx, ls) { listState.animateScrollToItem(activeIdx.coerceAtLeast(0), 0) }
                LazyColumn(
                    state = listState,
                    userScrollEnabled = false,
                    contentPadding = PaddingValues(top = topPad, bottom = 700.d()),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(ls) { i, line -> LyricItem(line, i - activeIdx, posState) }
                }
            }
        }
    }
}

@Composable
fun LyricItem(line: LyricLine, dist: Int, posState: State<Long>) {
    val active = dist == 0
    val sc by animateFloatAsState(if (active) 1f else .84f, spring(dampingRatio = .55f, stiffness = 120f), label = "lineScale")
    val target = when {
        active -> 1f
        dist == 1 -> .8f
        dist == 2 -> .55f
        dist < 0 -> .3f
        else -> .38f
    }
    val al by animateFloatAsState(target, tween(500), label = "lineAlpha")
    Box(
        Modifier.fillMaxWidth().padding(bottom = 46.d())
            .graphicsLayer { scaleX = sc; scaleY = sc; alpha = al; transformOrigin = TransformOrigin(0f, .5f) }
    ) {
        if (active) ActiveLine(line, posState)
        else T(line.text, 68, color = Color.White.copy(alpha = .46f), weight = FontWeight.ExtraBold, lineHeight = 78.t(), letterSpacing = (-1).t())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActiveLine(line: LyricLine, posState: State<Long>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(18.d())) {
        for (w in line.words) {
            val sung by remember(w) { derivedStateOf { posState.value >= w.startMs } }
            LyricWordView(w.text, sung)
        }
    }
}

@Composable
fun LyricWordView(text: String, sung: Boolean) {
    val col by animateColorAsState(if (sung) Color.White else Color.White.copy(alpha = .46f), tween(220), label = "wordColor")
    val s by animateFloatAsState(if (sung) 1f else .96f, spring(dampingRatio = .35f, stiffness = 500f), label = "wordPop")
    T(
        text, 68, Modifier.graphicsLayer { scaleX = s; scaleY = s }, col,
        FontWeight.ExtraBold, lineHeight = 78.t(), letterSpacing = (-1).t()
    )
}

// ---------------------------------------------------------------- reloj grande

@Composable
fun ClockSaver(onClose: () -> Unit) {
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80)
        try { fr.requestFocus() } catch (e: Exception) { }
    }
    val now by produceState(Date()) { while (true) { value = Date(); delay(5000) } }
    val time = remember(now) { SimpleDateFormat("HH:mm", Locale.US).format(now) }
    val date = remember(now) {
        SimpleDateFormat("EEE d MMM", Locale("es")).format(now).replace(".", "").replaceFirstChar { it.uppercase() }
    }
    val cond = remember { FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL)) }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.radialGradient(listOf(Color.Transparent, Color(0x4D000000)), radius = 1500f))
            .focusRequester(fr).focusable()
            .onKeyEvent { if (it.type == KeyEventType.KeyUp) onClose(); true }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() }
    ) {
        T(date, 48, Modifier.align(Alignment.TopCenter).padding(top = 44.d()), Color.White, FontWeight.SemiBold)
        Box(
            Modifier.align(Alignment.TopCenter).padding(top = 122.d()).size(1010.d(), 900.d())
                .clip(RoundedCornerShape(88.d()))
                .background(Color.White.copy(alpha = .05f))
                .border(4.d(), Color.White.copy(alpha = .62f), RoundedCornerShape(88.d())),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.graphicsLayer { scaleY = 2f }) {
                Text(
                    time, color = Color.White.copy(alpha = .30f), fontSize = 440.t(), fontFamily = cond,
                    fontWeight = FontWeight.Light, letterSpacing = (-4).t(), maxLines = 1
                )
                Text(
                    time, color = Color.White.copy(alpha = .60f), fontSize = 440.t(), fontFamily = cond,
                    fontWeight = FontWeight.Light, letterSpacing = (-4).t(), maxLines = 1,
                    style = TextStyle(drawStyle = Stroke(width = 3f))
                )
            }
        }
    }
}

// ---------------------------------------------------------------- añadir fondo desde el celular

@Composable
fun AddWallScreen(onClose: () -> Unit, onUploaded: () -> Unit) {
    val ctx = LocalContext.current
    val ip = remember { localIp() }
    val url = if (ip != null) "http://$ip:8080" else null
    val qr = remember(url) { url?.let { try { qrBitmap(it).asImageBitmap() } catch (e: Exception) { null } } }
    var count by remember { mutableIntStateOf(0) }
    val main = remember { Handler(Looper.getMainLooper()) }
    val closeReq = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(120)
        try { closeReq.requestFocus() } catch (e: Exception) { }
    }
    DisposableEffect(Unit) {
        val srv = UploadServer(Wallpapers.dir(ctx)) { main.post { count++; onUploaded() } }
        try { srv.start(5000, false) } catch (e: Exception) { }
        onDispose { try { srv.stop() } catch (e: Exception) { } }
    }

    Box(
        Modifier.fillMaxSize().background(Color(0x99030610))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.width(1380.d()).glass(RoundedCornerShape(60.d())).padding(horizontal = 84.d(), vertical = 72.d()),
            horizontalArrangement = Arrangement.spacedBy(84.d()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(380.d()).clip(RoundedCornerShape(30.d())).background(Color.White), contentAlignment = Alignment.Center) {
                    if (qr != null) Image(qr, null, Modifier.size(330.d()), filterQuality = FilterQuality.None)
                    else T("Sin Wi-Fi", 30, color = Color(0xFF6B7385))
                }
                Spacer(Modifier.height(22.d()))
                T(url?.removePrefix("http://") ?: "Conecta el TV al Wi-Fi", 28, weight = FontWeight.SemiBold)
            }
            Column {
                T("Añadir fondo desde el celular", 56, weight = FontWeight.ExtraBold, lineHeight = 62.t())
                Spacer(Modifier.height(22.d()))
                T("1. Conecta el celular al mismo Wi-Fi del TV.", 32, color = InkDim)
                T("2. Escanea el código o escribe la dirección.", 32, color = InkDim)
                T("3. Elige tus fotos y envíalas. Aparecen aquí como fondos.", 32, color = InkDim)
                Spacer(Modifier.height(30.d()))
                if (count > 0) {
                    T("Fotos recibidas: $count", 28, weight = FontWeight.SemiBold)
                    Spacer(Modifier.height(20.d()))
                }
                GlassBox({ onClose() }, RoundedCornerShape(42.d()), Modifier.height(84.d()), closeReq) { f ->
                    Box(Modifier.padding(horizontal = 44.d())) { T("Listo", 30, color = if (f) FocusInk else Ink) }
                }
            }
        }
    }
}
