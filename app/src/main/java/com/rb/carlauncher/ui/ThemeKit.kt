package com.rb.carlauncher.ui

import android.app.ActivityManager
import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.core.content.res.ResourcesCompat
import com.rb.carlauncher.CarViewModel
import com.rb.carlauncher.R
import com.rb.carlauncher.Tab
import com.rb.carlauncher.arrowAngle
import com.rb.carlauncher.formatDist
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

/** Everything the skeuomorphic themes show, as plain values so they can be previewed without a ViewModel. */
class DashState(
    val speed: Float = 0f,
    val bearing: Float = 0f,
    val altitude: Float = 0f,
    val tripKm: Double = 0.0,
    val tripMs: Long = 0L,
    val road: String = "",
    val addr: String = "",
    val turnDeg: Float? = null,
    val playing: Boolean = false,
    val spectrum: FloatArray = FloatArray(0),
    val nowMs: Long = System.currentTimeMillis(),
    val ramFrac: Float = 0.5f,
    val storageFrac: Float = 0.5f,
    val sdk: Int = 34,
    val gps: Boolean = true,
    val batteryFrac: Float = 0.8f,
    val temp: Float = Float.NaN,
    val batteryPct: Int = 0,
    val batteryTemp: Float = Float.NaN,
    val city: String = "",
    val volFrac: Float = 0.5f,
    val btOn: Boolean = false,
    val btConn: Boolean = false,
    val wifiOn: Boolean = false,
    val wifiConn: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val songFrac: Float = 0f,
    val avgKmh: Float = 0f,
    val maxKmh: Float = 0f,
    val hist: FloatArray = FloatArray(0),
    val repeatOne: Boolean = false
)

class DashActions(
    val tab: (Tab) -> Unit = {},
    val prev: () -> Unit = {},
    val playPause: () -> Unit = {},
    val next: () -> Unit = {},
    val volUp: () -> Unit = {},
    val volDown: () -> Unit = {},
    val nextTheme: () -> Unit = {},
    val setVolume: (Float) -> Unit = {},
    val btSettings: () -> Unit = {},
    val wifiSettings: () -> Unit = {},
    val resetTrip: () -> Unit = {},
    val noteTap: () -> Unit = {},
    val noteLong: () -> Unit = {},
    val toggleRepeat: () -> Unit = {}
)

class Fonts(val mich: Typeface, val cond: Typeface, val sans: Typeface)

@Composable
fun rememberFonts(): Fonts {
    val ctx = LocalContext.current
    return remember {
        Fonts(
            ResourcesCompat.getFont(ctx, R.font.michroma) ?: Typeface.DEFAULT_BOLD,
            Typeface.create("sans-serif-condensed", Typeface.BOLD),
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        )
    }
}

class IconSet(
    val music: Painter, val prev: Painter, val next: Painter, val pause: Painter, val play: Painter, val repeat: Painter,
    val camera: Painter, val mic: Painter, val gear: Painter, val grid: Painter, val map: Painter, val signal: Painter,
    val sync: Painter, val sun: Painter, val pin: Painter, val vol: Painter, val car: Painter, val contrast: Painter, val chip: Painter, val disk: Painter, val android: Painter
)

@Composable
fun rememberIcons() = IconSet(
    rememberVectorPainter(Icons.Outlined.MusicNote), rememberVectorPainter(Icons.Outlined.SkipPrevious),
    rememberVectorPainter(Icons.Outlined.SkipNext), rememberVectorPainter(Icons.Outlined.PauseCircleOutline),
    rememberVectorPainter(Icons.Outlined.PlayCircleOutline), rememberVectorPainter(Icons.Outlined.Repeat),
    rememberVectorPainter(Icons.Outlined.CameraAlt), rememberVectorPainter(Icons.Outlined.Mic),
    rememberVectorPainter(Icons.Outlined.Settings), rememberVectorPainter(Icons.Outlined.Apps),
    rememberVectorPainter(Icons.Outlined.Map), rememberVectorPainter(Icons.Outlined.SignalCellularAlt),
    rememberVectorPainter(Icons.Outlined.Sync), rememberVectorPainter(Icons.Outlined.WbSunny),
    rememberVectorPainter(Icons.Outlined.LocationOn), rememberVectorPainter(Icons.Outlined.VolumeUp),
    rememberVectorPainter(Icons.Outlined.DirectionsCar), rememberVectorPainter(Icons.Outlined.Contrast),
    rememberVectorPainter(Icons.Outlined.Memory), rememberVectorPainter(Icons.Outlined.Storage),
    rememberVectorPainter(Icons.Outlined.Android)
)

// ---------------------------------------------------------------------------------------------
// drawing helpers (all in "design units": the theme is drawn at reference-image size and scaled)
// ---------------------------------------------------------------------------------------------
private val tp = Paint(Paint.ANTI_ALIAS_FLAG)

/** Text centred on (x, y). rot in degrees, skew < 0 leans right (italic). */
fun DrawScope.txt(
    s: String, x: Float, y: Float, size: Float, color: Color, tf: Typeface,
    align: Paint.Align = Paint.Align.CENTER, skew: Float = 0f, rot: Float = 0f
) {
    drawIntoCanvas { c ->
        tp.typeface = tf; tp.textSize = size; tp.color = color.toArgb(); tp.textAlign = align; tp.textSkewX = skew
        val n = c.nativeCanvas
        val by = y + size * 0.35f
        if (rot != 0f) {
            n.save(); n.rotate(rot, x, y); n.drawText(s, x, by, tp); n.restore()
        } else n.drawText(s, x, by, tp)
    }
}

/** Set by DesignCanvas: lets icons rasterise at real pixel size instead of being upscaled (blurry). */
var drawScaleK = 1f

fun DrawScope.icon(p: Painter, cx: Float, cy: Float, sz0: Float, tint: Color) {
    val k = drawScaleK
    val sz = sz0 * 1.25f * k
    scale(1f / k, 1f / k, Offset(cx, cy)) {
        translate(cx - sz / 2, cy - sz / 2) {
            with(p) { draw(Size(sz, sz), 1f, ColorFilter.tint(tint)) }
        }
    }
}

fun polar(cx: Float, cy: Float, r: Float, deg: Float): Offset {
    val a = Math.toRadians(deg.toDouble())
    return Offset(cx + r * kotlin.math.cos(a).toFloat(), cy + r * kotlin.math.sin(a).toFloat())
}

/**
 * Hosts a theme: draws at the reference size (refW x refH) scaled to the screen height; extra width is given to the
 * layout through [layout]. Taps are mapped back to design units and matched against [hits].
 */
@Composable
fun DesignCanvas(
    refH: Float,
    modifier: Modifier = Modifier,
    hits: (w: Float) -> List<Pair<Rect, () -> Unit>> = { emptyList() },
    onPoint: ((Offset, Float) -> Boolean)? = null,
    onLong: ((Offset, Float) -> Unit)? = null,
    content: @Composable (s: Float, w: Float) -> Unit,
    draw: DrawScope.(w: Float) -> Unit
) {
    BoxWithConstraints(modifier) {
        val d = LocalDensity.current
        val hPx = with(d) { maxHeight.toPx() }
        val wPx = with(d) { maxWidth.toPx() }
        val s = hPx / refH
        val w = wPx / s
        val hitList = remember(w) { hits(w) }
        val cur = rememberUpdatedState(hitList)
        Canvas(
            Modifier.fillMaxSize().pointerInput(s, w) {
                if (onPoint != null) detectDragGestures { ch, _ ->
                    onPoint(Offset(ch.position.x / s, ch.position.y / s), w)
                }
            }.pointerInput(s) {
                detectTapGestures(onLongPress = { o -> onLong?.invoke(Offset(o.x / s, o.y / s), w) }) { o ->
                    val p = Offset(o.x / s, o.y / s)
                    if (onPoint?.invoke(p, w) == true) return@detectTapGestures
                    cur.value.firstOrNull { it.first.contains(p) }?.second?.invoke()
                }
            }
        ) {
            drawScaleK = s
            scale(s, s, Offset.Zero) { draw(w) }
        }
        content(s, w)
    }
}

// ---------------------------------------------------------------------------------------------
// state from the view model
// ---------------------------------------------------------------------------------------------
@Composable
fun rememberDash(vm: CarViewModel): DashState {
    val ctx = LocalContext.current
    val now by produceState(System.currentTimeMillis()) {
        while (true) { value = System.currentTimeMillis(); delay(1000) }
    }
    val sys by produceState(Pair(0.5f, 0.5f)) {
        while (true) {
            value = try {
                val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
                val st = StatFs(Environment.getDataDirectory().path)
                Pair(mi.availMem.toFloat() / mi.totalMem.coerceAtLeast(1), st.availableBytes.toFloat() / st.totalBytes.coerceAtLeast(1))
            } catch (_: Throwable) { Pair(0.5f, 0.5f) }
            delay(5000)
        }
    }
    // outdoor temperature (Open-Meteo, no key) and town name, refreshed every 15 min
    val lat = vm.location?.latitude; val lon = vm.location?.longitude
    val wx by produceState(Pair(Float.NaN, ""), lat?.let { Math.round(it * 20) }, lon?.let { Math.round(it * 20) }) {
        while (lat != null && lon != null) {
            value = withContext(Dispatchers.IO) {
                val t = try {
                    val c = java.net.URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m")
                        .openConnection() as java.net.HttpURLConnection
                    c.connectTimeout = 8000; c.readTimeout = 8000
                    val body = c.inputStream.bufferedReader().use { it.readText() }
                    org.json.JSONObject(body).getJSONObject("current").getDouble("temperature_2m").toFloat()
                } catch (_: Throwable) { value.first }
                val town = try {
                    @Suppress("DEPRECATION")
                    android.location.Geocoder(ctx).getFromLocation(lat, lon, 1)?.firstOrNull()?.locality ?: value.second
                } catch (_: Throwable) { value.second }
                Pair(t, town)
            }
            delay(15 * 60_000L)
        }
    }
    val radios by produceState(Pair(false, false)) {
        while (true) {
            value = Pair(
                try { @Suppress("DEPRECATION") android.bluetooth.BluetoothAdapter.getDefaultAdapter()?.isEnabled == true } catch (_: Throwable) { false },
                try { (ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager).isWifiEnabled } catch (_: Throwable) { false }
            )
            delay(2000)
        }
    }
    val nav = vm.nav
    val step = nav?.steps?.getOrNull(nav.stepIndex)
    return DashState(
        speed = vm.speedKmh, bearing = vm.bearing, altitude = (vm.location?.altitude ?: 0.0).toFloat(),
        tripKm = vm.tripKm, tripMs = vm.tripMs, road = vm.roadName,
        addr = if (nav != null && step != null) formatDist(nav.distToNext) else "",
        turnDeg = step?.let { arrowAngle(it) }, playing = vm.media.playing, spectrum = vm.spectrum,
        temp = if (wx.first.isNaN()) vm.ambientTemp else wx.first, city = wx.second, batteryPct = vm.batteryPct, batteryTemp = vm.batteryTemp,
        nowMs = now, ramFrac = sys.first, storageFrac = sys.second, sdk = android.os.Build.VERSION.SDK_INT,
        gps = vm.location != null, batteryFrac = 0.8f,
        volFrac = vm.volume.toFloat() / vm.volumeMax, btOn = radios.first || vm.btName != null, btConn = vm.btName != null,
        wifiOn = radios.second || vm.wifiConnected, wifiConn = vm.wifiConnected,
        title = vm.media.title, artist = vm.media.artist,
        repeatOne = vm.repeatOne, avgKmh = vm.avgKmh, maxKmh = vm.maxKmh, hist = vm.speedHist,
        songFrac = vm.media.let { m -> if (m.durationMs > 0) m.livePosition(android.os.SystemClock.elapsedRealtime()).toFloat() / m.durationMs else 0f }
    )
}

fun dashActions(vm: CarViewModel, ctx: Context, pickApp: () -> Unit = {}) = DashActions(
    tab = { vm.tab = it }, prev = { vm.previous() }, playPause = { vm.playPause() }, next = { vm.next() },
    volUp = { vm.changeVolume(vm.volume + 1) }, volDown = { vm.changeVolume(vm.volume - 1) },
    nextTheme = { vm.toggleTheme() },
    setVolume = { f -> vm.changeVolume(Math.round(f.coerceIn(0f, 1f) * vm.volumeMax)) },
    btSettings = { openSettings(ctx, android.provider.Settings.ACTION_BLUETOOTH_SETTINGS) },
    wifiSettings = { openSettings(ctx, android.provider.Settings.ACTION_WIFI_SETTINGS) },
    noteTap = {
        val p = vm.noteApp
        if (p == null || !vm.launchSpec(p)) pickApp()
    },
    toggleRepeat = { vm.toggleRepeat() },
    noteLong = pickApp,
    resetTrip = { vm.resetTrip(); android.widget.Toast.makeText(ctx, "Trip reset", android.widget.Toast.LENGTH_SHORT).show() }
)

private fun openSettings(ctx: Context, action: String) {
    try { ctx.startActivity(android.content.Intent(action).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) { }
}

fun cal(ms: Long): Calendar = Calendar.getInstance().apply { timeInMillis = ms }
