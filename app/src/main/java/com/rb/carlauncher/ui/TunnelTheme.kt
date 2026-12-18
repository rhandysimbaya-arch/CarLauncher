package com.rb.carlauncher.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.content.res.ResourcesCompat
import com.rb.carlauncher.R
import com.rb.carlauncher.Tab
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

// The screen is the reference picture (live parts erased offline); these redraw the live parts on top.
// Sizes / baselines / widths were fitted against the picture, design space 1672 x 941.
private class TSpec(val size: Float, val x: Float, val base: Float, val sx: Float, val color: Long, val stroke: Float = 0f)

private val SPEED = TSpec(80.6f, 837.5f, 231.5f, 0.885f, 0xFFF8F9F9, 1.6f)
private val DATEB = TSpec(40f, 1273f, 248.5f, 1.124f, 0xFF01AEF5)
private val DATEW = TSpec(38.8f, 1392f, 250.5f, 1.075f, 0xFFF9FAFB)
private val BIG = TSpec(116.2f, 1204f, 360.5f, 1.136f, 0xFFF6F9FD)
private val AMPM = TSpec(45.8f, 1539f, 359.5f, 0.893f, 0xFF01B0F5)
private val TEMP = TSpec(31.6f, 1294f, 455.5f, 0.885f, 0xFFFAFCFC)
private val CITY = TSpec(24.6f, 1470f, 453.5f, 0.917f, 0xFFF5F9FB)
private val TRIP1 = TSpec(32.6f, 303f, 525.5f, 0.893f, 0xFFF8FAFB, 0.9f)
private val TRIP2 = TSpec(23.6f, 300f, 560.5f, 1.031f, 0xFFFDFEFF, 0.6f)
private val GVAL = TSpec(24.6f, 0f, 723.5f, 0.806f, 0xFFEFF4F5)

private val tPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
private fun prep(sp: TSpec, tf: Typeface): Paint = tPaint.apply {
    typeface = tf; textSize = sp.size; textScaleX = sp.sx; textSkewX = 0f; textAlign = Paint.Align.LEFT
    style = if (sp.stroke > 0f) Paint.Style.FILL_AND_STROKE else Paint.Style.FILL; strokeWidth = sp.stroke
}
private fun adv(s: String, sp: TSpec, tf: Typeface) = prep(sp, tf).measureText(s)

/** center = true: x is the centre, else the left edge. Returns the advance. */
private fun DrawScope.t(s: String, sp: TSpec, tf: Typeface, x: Float = sp.x, center: Boolean = true, color: Long = sp.color): Float {
    val p = prep(sp, tf); p.color = Color(color).toArgb()
    val w = p.measureText(s)
    drawIntoCanvas { it.nativeCanvas.drawText(s, if (center) x - w / 2 else x, sp.base, p) }
    return w
}

private val rPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
/** Text centred on (x, y), rotated rot degrees, skew < 0 leans right. */
private fun DrawScope.rt(s: String, x: Float, y: Float, size: Float, rot: Float, tf: Typeface, color: Long, skew: Float = 0f) {
    rPaint.typeface = tf; rPaint.textSize = size; rPaint.textSkewX = skew; rPaint.textAlign = Paint.Align.CENTER
    rPaint.color = Color(color).toArgb()
    val fm = rPaint.fontMetrics
    drawIntoCanvas { c ->
        val n = c.nativeCanvas; n.save(); n.rotate(rot, x, y); n.drawText(s, x, y - (fm.ascent + fm.descent) / 2, rPaint); n.restore()
    }
}

/** plain left/centre text with optional letter spacing (em) */
private fun DrawScope.pt(s: String, x: Float, base: Float, size: Float, tf: Typeface, color: Long, spacing: Float = 0f) {
    rPaint.typeface = tf; rPaint.textSize = size; rPaint.textSkewX = 0f; rPaint.textAlign = Paint.Align.CENTER
    rPaint.letterSpacing = spacing; rPaint.color = Color(color).toArgb()
    drawIntoCanvas { it.nativeCanvas.drawText(s, x, base, rPaint) }
    rPaint.letterSpacing = 0f
}

// speed needle hub and the (off-centre) ring the dial numbers sit on in the picture
private val HUB = Offset(302f, 360f)
private const val RC_X = 291.25f; private const val RC_Y = 356.1f; private const val RC_R = 212.5f
private const val VOL_L0 = 261f; private const val VOL_R1 = 1411f; private const val VOL_PITCH = 22.4f

private class TFonts(val mich: Typeface, val exoB: Typeface, val exo: Typeface, val robM: Typeface, val robB: Typeface)

@Composable
fun TunnelScreen(st: DashState, act: DashActions, phase: MutableFloatState, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val tf = remember {
        fun f(id: Int) = ResourcesCompat.getFont(ctx, id) ?: Typeface.DEFAULT
        TFonts(f(R.font.michroma), f(R.font.exo_bold_italic), f(R.font.exo_italic), f(R.font.roboto_medium), f(R.font.roboto_bold))
    }
    val btP = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.Bluetooth)
    val btCP = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.BluetoothConnected)
    val btOffP = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.BluetoothDisabled)
    val wifiP = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.Wifi)
    val wifiOffP = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.WifiOff)
    // long titles scroll; the frame clock only runs while they do
    val titleW = remember(st.title, tf) { rPaint.typeface = tf.robB; rPaint.textSize = 28f; rPaint.letterSpacing = 0f; rPaint.measureText(st.title.ifBlank { "No music playing" }) }
    val scroll = androidx.compose.runtime.remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    if (titleW > 266f) androidx.compose.runtime.LaunchedEffect(st.title) {
        val t0 = androidx.compose.runtime.withFrameMillis { it }
        while (true) androidx.compose.runtime.withFrameMillis { scroll.longValue = it - t0 }
    }
    val repP = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.Repeat)
    val rep1P = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.RepeatOne)
    val mask = ImageBitmap.imageResource(R.drawable.neon_mask)
    // neon frame lines: a light pulse sweeps across them and they breathe
    val shimmer = androidx.compose.animation.core.rememberInfiniteTransition(label = "neon").animateFloat(
        0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(3600, easing = androidx.compose.animation.core.LinearEasing)), label = "sweep"
    )
    val tuneP = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.Tune)
    val speedP = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.Speed)
    val topP = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.Bolt)
    val timeP = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.Timer)
    val agc = remember { floatArrayOf(0.02f, 0.02f) }
    val bg = ImageBitmap.imageResource(R.drawable.tunnel_bg)
    val car = ImageBitmap.imageResource(R.drawable.car_tunnel)
    val onPoint: (Offset, Float) -> Boolean = { p, w ->
        val x = p.x - (w - 1672f) / 2f
        when {
            p.y !in 42f..78f -> false
            x in 250f..540f -> { act.setVolume((x - VOL_L0) / (VOL_PITCH * 12)); true }
            x in 1132f..1422f -> { act.setVolume((VOL_R1 - x) / (VOL_PITCH * 12)); true }
            else -> false
        }
    }
    DesignCanvas(941f, modifier, hits = { w -> tunnelHits(w, act) }, onPoint = onPoint, onLong = { p, w ->
        // long-press the trip box to reset the trip (time, distance, average and top speed)
        val x = p.x - (w - 1672f) / 2f
        if (x in 195f..407f && p.y in 483f..574f) act.resetTrip()
        if (x in 553f..633f && p.y in 818f..898f) act.noteLong()
    }, content = { _, _ -> }) { w ->
        val dx = (w - 1672f) / 2f
        drawRect(Color.Black, Offset.Zero, Size(w, 941f))
        val k = cal(st.nowMs)
        translate(dx, 0f) {
            fun pic() = drawImage(bg, IntOffset.Zero, IntSize(bg.width, bg.height), IntOffset.Zero, IntSize(1672, 941), filterQuality = FilterQuality.High)
            pic()
            // driving: the tunnel flows toward the camera (seamless 2x zoom loop); at rest it is the picture itself
            if (st.speed > 0.5f) {
                val p = phase.floatValue
                // whole tunnel incl. both side walls, kept clear of the dials, clock panel, gauges, graph and bottom bar
                val road = Path().apply {
                    moveTo(560f, 382f); lineTo(1085f, 382f); lineTo(1140f, 526f); lineTo(1218f, 598f); lineTo(1218f, 790f)
                    lineTo(492f, 790f); lineTo(492f, 612f); lineTo(445f, 572f); lineTo(520f, 470f); close()
                }
                val vp = Offset(838f, 548f)
                clipPath(road) {
                    scale(2f.pow(p), 2f.pow(p), vp) { clipPath(road) { pic() } }
                    val z = 2f.pow(p - 1f)
                    scale(z, z, vp) { clipPath(road) { drawImage(bg, IntOffset.Zero, IntSize(bg.width, bg.height), IntOffset.Zero, IntSize(1672, 941), alpha = p, filterQuality = FilterQuality.High) } }
                }
            }
            run {
                val t = shimmer.value
                val dst = IntSize(1672, 941); val src = IntSize(mask.width, mask.height)
                val breathe = 0.16f + 0.14f * sin(t * 2f * Math.PI.toFloat())
                drawImage(mask, IntOffset.Zero, src, IntOffset.Zero, dst, alpha = breathe,
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF3FB8FF)), blendMode = androidx.compose.ui.graphics.BlendMode.Plus)
                val bx = -400f + t * (1672f + 800f)
                drawIntoCanvas { c -> c.saveLayer(Rect(0f, 0f, 1672f, 941f), androidx.compose.ui.graphics.Paint().apply { blendMode = androidx.compose.ui.graphics.BlendMode.Plus }) }
                drawImage(mask, IntOffset.Zero, src, IntOffset.Zero, dst)
                // two pulses crossing from both sides, as one gradient masked to the lines (SrcIn)
                val x0g = -600f; val span = 1672f + 1200f
                val stops: Array<Pair<Float, Color>> = listOf(bx, 1672f - bx).flatMap { cx: Float ->
                    listOf((cx - 190f - x0g) / span to Color.Transparent, (cx - x0g) / span to Color(0xFFCFF6FF), (cx + 190f - x0g) / span to Color.Transparent)
                }.sortedBy { it.first }.toTypedArray()
                drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(*stops, startX = x0g, endX = x0g + span),
                    Offset.Zero, Size(1672f, 941f), blendMode = androidx.compose.ui.graphics.BlendMode.SrcIn)
                drawIntoCanvas { it.restore() }
            }
            val bob = if (st.speed > 0.5f) sin(phase.floatValue * 40f) * 0.8f else 0f
            drawImage(car, IntOffset.Zero, IntSize(car.width, car.height), IntOffset(680, (535 + bob).toInt()), IntSize(315, 180), filterQuality = FilterQuality.High)

            val h12 = if (k.get(Calendar_HH) == 0) 12 else k.get(Calendar_HH)
            // side bars: music level (left = bass, right = mids); as in the picture when idle
            if (st.playing && st.spectrum.isNotEmpty()) {
                fun band(from: Int, to: Int): Float {
                    var m = 0f; for (i in from until minOf(to, st.spectrum.size)) m += st.spectrum[i]
                    return m / (to - from)
                }
                // auto-gain: compare against a slowly decaying recent peak so loud bass doesn't pin the bar at full
                val e = floatArrayOf(band(0, 10), band(10, 22))
                for ((j, x0) in listOf(14f, 1631f).withIndex()) {
                    agc[j] = maxOf(e[j], agc[j] * 0.985f, 0.02f)
                    val lv = (e[j] / agc[j]).pow(3f).coerceIn(0.05f, 1f)
                    val dark = 22 - Math.round(lv * 22)
                    if (dark > 0) drawRect(Color.Black.copy(alpha = 0.84f), Offset(x0, 301f), Size(28f, dark * 19.45f))
                }
            }
            // volume bars (left fills from the left, right from the right)
            val lit = Math.round(st.volFrac * 12)
            for (i in 0 until 12) {
                val f = i / 11f
                val c = if (i < lit) androidx.compose.ui.graphics.lerp(Color(0xFF00C0FF), Color(0xFF0080F0), f) else Color(0xFF002A58)
                val xl = VOL_L0 + VOL_PITCH * i
                drawPath(Path().apply { moveTo(xl - 3f, 52f); lineTo(xl + 17f, 52f); lineTo(xl + 20f, 66f); lineTo(xl, 66f); close() }, c)
                val xr = VOL_R1 - VOL_PITCH * (i + 1) + 2.4f
                drawPath(Path().apply { moveTo(xr + 3f, 52f); lineTo(xr + 23f, 52f); lineTo(xr + 20f, 66f); lineTo(xr, 66f); close() }, c)
            }
            // Bluetooth / Wi-Fi state
            val on = Color(0xFF35C8FF); val idle = Color(0xFFC8D0DC); val off = Color(0xFF5F6673)
            icon(if (st.btConn) btCP else if (st.btOn) btP else btOffP, 671f, 57f, 32f, if (st.btConn) on else if (st.btOn) idle else off)
            icon(if (st.wifiOn) wifiP else wifiOffP, 1005f, 57f, 32f, if (st.wifiConn) on else if (st.wifiOn) idle else off)
            // now playing
            pt("NOW PLAYING", 838f, 45f, 14f, tf.robB, 0xFF01AEF5, 0.16f)
            val title = st.title.ifBlank { "No music playing" }
            clipRect(705f, 50f, 971f, 110f) {
                if (titleW > 266f) {
                    val off = (scroll.longValue * 0.04f) % (titleW + 60f)
                    val x0 = 705f - off + titleW / 2
                    pt(title, x0, 78f, 28f, tf.robB, 0xFFF9FAFB); pt(title, x0 + titleW + 60f, 78f, 28f, tf.robB, 0xFFF9FAFB)
                } else pt(title, 838f, 78f, 28f, tf.robB, 0xFFF9FAFB)
                if (st.artist.isNotBlank()) pt(st.artist, 838f, 102f, 17f, tf.robM, 0xFFA5B6CD)
            }
            // dial numbers 0..180 placed where the needle points on the picture's number ring
            for (v in 0..180 step 10) {
                val a = Math.toRadians(138.5 + 1.5 * v); val ux = cos(a).toFloat(); val uy = sin(a).toFloat()
                val dx0 = HUB.x - RC_X; val dy0 = HUB.y - RC_Y
                val b = dx0 * ux + dy0 * uy; val cc = dx0 * dx0 + dy0 * dy0 - RC_R * RC_R
                val tt = -b + kotlin.math.sqrt(b * b - cc)
                val px = HUB.x + tt * ux; val py = HUB.y + tt * uy
                val th = Math.toDegrees(kotlin.math.atan2((py - RC_Y).toDouble(), (px - RC_X).toDouble())).toFloat()
                rt(v.toString(), px, py, 17.5f, if (th > 0f && th < 180f) th - 90f else th + 90f, tf.robM, 0xFFECF0F5, -0.2f)
            }
            // compass card (turns so N points north)
            val cc0 = Offset(175f, 365f)
            rotate(-st.bearing, cc0) {
                drawCircle(Color(0xFF78808C), 79f, cc0, style = androidx.compose.ui.graphics.drawscope.Stroke(1f))
                for (i in 0 until 120) {
                    val maj = i % 15 == 0
                    drawLine(Color(0xFFE6E8EC), polar(cc0.x, cc0.y, 77f, i * 3f), polar(cc0.x, cc0.y, if (maj) 70f else 73.5f, i * 3f), if (maj) 1.5f else 0.75f)
                }
                listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW").forEachIndexed { i, nm ->
                    val a = -90f + 45f * i; val p = polar(cc0.x, cc0.y, 60f, a)
                    rt(nm, p.x, p.y, 14f, a + 90f, tf.robB, if (i == 0) 0xFFEB2828 else 0xFFECF0F5)
                }
                drawCircle(Color(0xFFC8CDD4), 44f, cc0, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
                drawPath(Path().apply { moveTo(cc0.x, cc0.y - 40f); lineTo(cc0.x + 7f, cc0.y); lineTo(cc0.x - 7f, cc0.y); close() }, Color(0xFF286EFF))
                drawPath(Path().apply { moveTo(cc0.x, cc0.y + 40f); lineTo(cc0.x + 7f, cc0.y); lineTo(cc0.x - 7f, cc0.y); close() }, Color(0xFFEB1E1E))
                drawCircle(Color(0xFF14181E), 5f, cc0); drawCircle(Color(0xFFDCE1E6), 5f, cc0, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
            }
            // ALT needle: one turn per 1000 m, 0 m points right like the picture
            val ah = Offset(420.5f, 360.5f)
            rotate(st.altitude / 1000f * 360f, ah) {
                val gold = Color(0xFFF4AA16)
                drawPath(Path().apply {
                    moveTo(ah.x + 10f, ah.y - 4.5f); lineTo(ah.x + 40f, ah.y - 4.5f); lineTo(ah.x + 66f, ah.y - 1.2f)
                    lineTo(ah.x + 66f, ah.y + 1.2f); lineTo(ah.x + 40f, ah.y + 4.5f); lineTo(ah.x + 10f, ah.y + 4.5f); close()
                }, gold)
                drawCircle(gold, 10f, ah, style = androidx.compose.ui.graphics.drawscope.Stroke(4f))
                drawCircle(Color(0xFF080A0E), 8f, ah)
            }
            // centre readout
            t("${st.speed.toInt()}", SPEED, tf.mich)
            // under the speed: next turn while a route is active, otherwise compass heading + altitude
            if (st.turnDeg != null && st.addr.isNotBlank()) {
                rotate(st.turnDeg, Offset(785f, 300f)) {
                    drawPath(Path().apply { moveTo(785f, 284f); lineTo(799f, 300f); lineTo(790f, 300f); lineTo(790f, 316f); lineTo(780f, 316f); lineTo(780f, 300f); lineTo(771f, 300f); close() }, Color(0xFF35C8FF))
                }
                pt(st.addr, 852f, 313f, 32f, tf.robB, 0xFFF9FAFB)
                pt("NEXT TURN", 840f, 343f, 17f, tf.robM, 0xFF8AA4C8, 0.12f)
            } else {
                val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
                val b = ((st.bearing % 360f) + 360f) % 360f
                pt("${dirs[((b + 22.5f) / 45f).toInt() % 8]}  ·  ${b.toInt()}°", 840f, 313f, 32f, tf.robB, 0xFFF9FAFB)
                pt("HEADING   ·   ALT ${st.altitude.toInt()} m", 840f, 343f, 17f, tf.robM, 0xFF8AA4C8, 0.08f)
            }
            // repeat current song (off: white, on: neon repeat-one)
            if (st.repeatOne) {
                drawCircle(Color(0xFF1E7BFF).copy(alpha = 0.25f), 30f, Offset(1080f, 858f))
                icon(rep1P, 1080f, 858f, 34f, Color(0xFF35C8FF))
            } else icon(repP, 1080f, 858f, 34f, Color.White)
            // music player settings (EQ / sound) where the mic icon was
            icon(tuneP, 1402f, 858f, 34f, Color.White)
            // song progress: neon ring over the play button's white circle, full at the end of the track
            if (st.songFrac > 0f) {
                val rr = 38f; val tl = Offset(836f - rr, 858f - rr); val sz = Size(2 * rr, 2 * rr); val sw = 360f * st.songFrac.coerceIn(0f, 1f)
                fun arc(c: Color, w: Float) = drawArc(c, -90f, sw, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                arc(Color(0xFF1E7BFF).copy(alpha = 0.12f), 22f); arc(Color(0xFF1E7BFF).copy(alpha = 0.3f), 12f)
                arc(Color(0xFF2EA8FF), 6.5f); arc(Color(0xFFCFEFFF), 2.2f)
            }
            // play / pause
            if (st.playing) {
                drawCircle(Color(0xFF00091A), 31f, Offset(836f, 858f))
                drawRoundRect(Color.White, Offset(822f, 843f), Size(9f, 30f), CornerRadius(2f))
                drawRoundRect(Color.White, Offset(841f, 843f), Size(9f, 30f), CornerRadius(2f))
            }
            // speed needle (0..180 km/h over 270 deg) and hub
            val a = Math.toRadians(138.5 + 270.0 * st.speed.coerceIn(0f, 180f) / 180f)
            val u = Offset(cos(a).toFloat(), sin(a).toFloat()); val n = Offset(-u.y, u.x)
            val hub = Offset(302f, 360f)
            fun quad(r0: Float, r1: Float, hw: Float) = Path().apply {
                val p0 = hub + u * r0; val p1 = hub + u * r1
                moveTo((p0 + n * hw).x, (p0 + n * hw).y); lineTo((p1 + n * hw).x, (p1 + n * hw).y)
                lineTo((p1 - n * hw).x, (p1 - n * hw).y); lineTo((p0 - n * hw).x, (p0 - n * hw).y); close()
            }
            drawPath(quad(22f, 212f, 9f), Color(0xFFE61414))
            drawPath(quad(25f, 209f, 6.5f), Color(0xFF060608))
            drawPath(quad(118f, 209f, 6.5f), Color(0xFFFAFAFA))
            drawCircle(Color(0xFF1A222E), 17f, hub)
            drawCircle(Color(0xFFCDD2D8), 16f, hub, style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f))
            // trip
            val mins = st.tripMs / 60000
            t("%02d:%02d".format(mins / 60, mins % 60), TRIP1, tf.mich)
            t("%.2f Km".format(st.tripKm), TRIP2, tf.mich)
            // right panel: date, big time, weather, place (groups centred like the picture)
            val days = arrayOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
            val months = arrayOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
            val d1 = days[k.get(Calendar_DW) - 1] + ","; val d2 = "${months[k.get(Calendar_MO)]} ${k.get(Calendar_D)}"
            val gap = 1392f - 1273f - adv("SUN,", DATEB, tf.exoB)
            var x = 1395f - (adv(d1, DATEB, tf.exoB) + gap + adv(d2, DATEW, tf.exo)) / 2
            x += t(d1, DATEB, tf.exoB, x, false) + gap
            t(d2, DATEW, tf.exo, x, false)
            val tm = "%d:%02d".format(h12, k.get(Calendar_M))
            val ap = if (k.get(java.util.Calendar.AM_PM) == 0) "AM" else "PM"
            val gap2 = 1539f - 1204f - adv("10:22", BIG, tf.exoB)
            x = 1403.5f - (adv(tm, BIG, tf.exoB) + gap2 + adv(ap, AMPM, tf.exoB)) / 2
            x += t(tm, BIG, tf.exoB, x, false) + gap2
            t(ap, AMPM, tf.exoB, x, false)
            t(if (st.temp.isNaN()) "--°C" else "${Math.round(st.temp)}°C", TEMP, tf.robM, center = false)
            t(st.city.ifBlank { "Koronadal" }, CITY, tf.robM, center = false)
            // trip computer in the round gauges
            fun gauge(cx: Float, label: String, value: String, ic: androidx.compose.ui.graphics.painter.Painter) {
                val arc = Path().apply { addArc(Rect(cx - 47f, 672.5f - 47f, cx + 47f, 672.5f + 47f), 205f, 130f) }
                drawIntoCanvas { c ->
                    rPaint.typeface = tf.robB; rPaint.textSize = 15f; rPaint.textSkewX = 0f; rPaint.letterSpacing = 0.06f
                    rPaint.textAlign = Paint.Align.CENTER; rPaint.color = 0xFFF2F6FA.toInt()
                    c.nativeCanvas.drawTextOnPath(label, arc.asAndroidPath(), 0f, 0f, rPaint)
                    rPaint.letterSpacing = 0f
                }
                icon(ic, cx, 666f, 26f, Color(0xFFF2F6FA))
                t(value, GVAL, tf.robM, cx)
            }
            val dm = st.tripMs / 60000
            gauge(1298.5f, "AVG SPEED", "${st.avgKmh.toInt()} km/h", speedP)
            gauge(1433.5f, "TOP SPEED", "${st.maxKmh.toInt()} km/h", topP)
            gauge(1565f, "DRIVE TIME", "%d:%02d".format(dm / 60, dm % 60), timeP)
            // speed graph, last 10 min, on the picture's 110 / 90 / 50 lines
            drawLine(Color(0xFF17A6DA), Offset(92f, 694f), Offset(475f, 694f), 2f)
            if (st.hist.size > 1) {
                fun gy(v: Float) = when {
                    v <= 50f -> 735f - v / 50f * 41f
                    v <= 90f -> 694f - (v - 50f) / 40f * 26f
                    else -> (668f - (v - 90f) / 20f * 25f).coerceAtLeast(628f)
                }
                val n = st.hist.size; val step = (475f - 92f) / 299f; val x0 = 475f - step * (n - 1)
                val line = Path(); val fill = Path()
                st.hist.forEachIndexed { i, v ->
                    val x = x0 + i * step; val y = gy(v)
                    if (i == 0) { line.moveTo(x, y); fill.moveTo(x, 736f); fill.lineTo(x, y) } else { line.lineTo(x, y); fill.lineTo(x, y) }
                }
                fill.lineTo(475f, 736f); fill.close()
                val g = Color(0xFF22E25A)
                drawPath(fill, androidx.compose.ui.graphics.Brush.verticalGradient(listOf(g.copy(alpha = 0.35f), Color.Transparent), 628f, 736f))
                drawPath(line, g.copy(alpha = 0.18f), style = androidx.compose.ui.graphics.drawscope.Stroke(9f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                drawPath(line, g.copy(alpha = 0.45f), style = androidx.compose.ui.graphics.drawscope.Stroke(4.5f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                drawPath(line, Color(0xFFB8FFC8), style = androidx.compose.ui.graphics.drawscope.Stroke(1.6f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                drawCircle(g.copy(alpha = 0.35f), 9f, Offset(475f, gy(st.hist.last())))
                drawCircle(Color(0xFFE6FFEC), 4f, Offset(475f, gy(st.hist.last())))
            }
            pt("SPEED  ·  LAST 10 MIN", 283f, 760f, 13f, tf.robM, 0xFF8AA4C8, 0.1f)
        }
    }
}

fun tunnelHits(w: Float, a: DashActions): List<Pair<Rect, () -> Unit>> {
    val dx = (w - 1672f) / 2f
    fun r(cx: Float, cy: Float, s: Float) = Rect(cx + dx - s, cy - s, cx + dx + s, cy + s)
    return listOf(
        r(115f, 60f, 45f) to a.volDown, r(195f, 60f, 35f) to a.volDown,
        r(1475f, 60f, 40f) to a.volUp, r(1555f, 60f, 40f) to a.volUp,
        r(671f, 57f, 38f) to a.btSettings, r(1005f, 57f, 38f) to a.wifiSettings,
        Rect(705f + dx, 25f, 971f + dx, 110f) to { a.tab(Tab.Music) },
        r(593f, 858f, 40f) to a.noteTap, r(700f, 858f, 40f) to a.prev,
        r(836f, 858f, 50f) to a.playPause, r(972f, 858f, 40f) to a.next, r(1080f, 858f, 40f) to a.toggleRepeat,
        r(1302f, 858f, 40f) to { a.tab(Tab.Maps) }, r(1402f, 858f, 40f) to { a.tab(Tab.Sound) },
        r(1491f, 858f, 40f) to { a.tab(Tab.Settings) }, r(1581f, 858f, 40f) to { a.tab(Tab.Apps) }
    )
}
