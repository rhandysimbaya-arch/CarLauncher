package com.rb.carlauncher.ui

import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.imageResource
import com.rb.carlauncher.R
import com.rb.carlauncher.Tab
import kotlin.math.sin

private val NeonB = Color(0xFF2E7BFF)
private val NeonC = Color(0xFF35C8FF)
private val Ice = Color(0xFFBFE4FF)

/** Layered strokes = cheap neon glow. */
private fun DrawScope.glow(p: Path, col: Color, w: Float, core: Color = Ice) {
    drawPath(p, col.copy(alpha = 0.07f), style = Stroke(w * 6f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    drawPath(p, col.copy(alpha = 0.16f), style = Stroke(w * 3.4f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    drawPath(p, col.copy(alpha = 0.55f), style = Stroke(w * 1.8f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    drawPath(p, core, style = Stroke(w * 0.8f, join = StrokeJoin.Round, cap = StrokeCap.Round))
}

private fun DrawScope.glowLine(a: Offset, b: Offset, col: Color, w: Float) = glow(Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y) }, col, w)

private val measure = Paint(Paint.ANTI_ALIAS_FLAG)
private fun width(s: String, size: Float, tf: android.graphics.Typeface): Float {
    measure.typeface = tf; measure.textSize = size; return measure.measureText(s)
}

private val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG)
private fun DrawScope.arcText(s: String, cx: Float, cy: Float, r: Float, size: Float, f: Fonts) {
    val p = Path().apply { addArc(Rect(cx - r, cy - r, cx + r, cy + r), 200f, 140f) }
    drawIntoCanvas { c ->
        lblPaint.typeface = f.sans; lblPaint.textSize = size; lblPaint.color = 0xFFEAF2FF.toInt(); lblPaint.textAlign = Paint.Align.CENTER
        c.nativeCanvas.drawTextOnPath(s, p.asAndroidPath(), 0f, 0f, lblPaint)
    }
}

private fun DrawScope.frame() {
    val p = Path().apply {
        moveTo(30f, 100f); quadraticBezierTo(30f, 30f, 100f, 30f); lineTo(205f, 30f); quadraticBezierTo(235f, 30f, 250f, 58f)
        lineTo(262f, 80f); quadraticBezierTo(270f, 92f, 290f, 92f); lineTo(520f, 92f); quadraticBezierTo(548f, 92f, 570f, 108f)
        lineTo(612f, 122f); quadraticBezierTo(628f, 126f, 650f, 126f); lineTo(1030f, 126f); quadraticBezierTo(1052f, 126f, 1068f, 122f)
        lineTo(1110f, 108f); quadraticBezierTo(1132f, 92f, 1160f, 92f); lineTo(1380f, 92f); quadraticBezierTo(1402f, 92f, 1410f, 80f)
        lineTo(1422f, 58f); quadraticBezierTo(1437f, 30f, 1467f, 30f); lineTo(1572f, 30f); quadraticBezierTo(1642f, 30f, 1642f, 100f)
        lineTo(1642f, 820f); quadraticBezierTo(1642f, 890f, 1572f, 890f); lineTo(1215f, 890f); quadraticBezierTo(1195f, 890f, 1180f, 872f)
        lineTo(1160f, 845f); quadraticBezierTo(1148f, 815f, 1115f, 815f); lineTo(560f, 815f); quadraticBezierTo(525f, 815f, 512f, 845f)
        lineTo(492f, 872f); quadraticBezierTo(477f, 890f, 457f, 890f); lineTo(100f, 890f); quadraticBezierTo(30f, 890f, 30f, 820f); close()
    }
    drawPath(p, NeonB.copy(alpha = 0.10f), style = Stroke(26f, join = StrokeJoin.Round))
    drawPath(p, NeonB.copy(alpha = 0.22f), style = Stroke(14f, join = StrokeJoin.Round))
    drawPath(p, Color(0xFF0A1A3A), style = Stroke(9f, join = StrokeJoin.Round))
    drawPath(p, Brush.verticalGradient(listOf(Color(0xFFF2F8FF), Color(0xFF8FB8E8), Color(0xFFEAF4FF), Color(0xFF6C9AD6)), 0f, 941f), style = Stroke(5.5f, join = StrokeJoin.Round))
}

private fun DrawScope.sideBar(x: Float, lvl: Float) {
    for (i in 0 until 12) drawRect(if (i % 2 == 0) Color(0xFF3A4252) else Color(0xFF1A202C), Offset(x, 190f + i * 9.5f), Size(23f, 5f))
    val n = 38; val h = (728f - 302f) / n
    for (i in 0 until n) {
        val f = i / (n - 1f)
        val lit = (n - 1 - i) / n.toFloat() < lvl
        drawRect(lerpStops(RainbowStops, f).copy(alpha = if (lit) 1f else 0.2f), Offset(x, 302f + i * h), Size(23f, h - 2f))
    }
}

private fun DrawScope.topBar(x0: Float, leftToRight: Boolean, lvl: Float) {
    for (i in 0 until 16) {
        val t = i / 15f
        val x = if (leftToRight) x0 + i * 17f else x0 - 17f - i * 17f
        val lit = t < lvl
        drawRect(Color(0xFF1E7BFF).copy(alpha = if (lit) 1f - 0.65f * t else 0.12f), Offset(x, 52f), Size(14f, 14f))
    }
}

private fun DrawScope.tunnel(phase: Float, moving: Boolean) {
    val cx = 840f; val vy = 548f
    clipRect(330f, 385f, 1350f, 832f) {
        // road
        val road = Path().apply { moveTo(cx - 6f, vy); lineTo(cx + 6f, vy); lineTo(1360f, 832f); lineTo(320f, 832f); close() }
        drawPath(road, Brush.verticalGradient(listOf(Color(0xFF050A1A), Color(0xFF0B1A3A), Color(0xFF07101F)), vy, 832f))
        drawCircle(Brush.radialGradient(listOf(NeonB.copy(alpha = 0.55f), Color.Transparent), Offset(cx, vy + 10f), 120f), 120f, Offset(cx, vy + 10f))
        // arches
        val n = 14
        for (i in 0 until n) {
            val u = (i + phase) / n
            val s = Math.pow(u.toDouble(), 2.2).toFloat()
            val hw = 8f + 300f * s
            val top = vy - (5f + 150f * s)
            val bot = vy + 2f + 34f * s
            val r = hw * 0.55f
            val a = (0.25f + 0.75f * s) * (1f - s * s * s * s)
            if (a <= 0.02f) continue
            val p = Path().apply {
                moveTo(cx - hw, bot); lineTo(cx - hw, top + r)
                quadraticBezierTo(cx - hw, top, cx - hw + r, top); lineTo(cx + hw - r, top)
                quadraticBezierTo(cx + hw, top, cx + hw, top + r); lineTo(cx + hw, bot)
            }
            drawPath(p, NeonB.copy(alpha = 0.22f * a), style = Stroke(2f + 20f * s))
            drawPath(p, NeonC.copy(alpha = 0.75f * a), style = Stroke(1f + 4.5f * s))
            drawPath(p, Color.White.copy(alpha = 0.9f * a), style = Stroke(0.5f + 1.5f * s))
        }
        // wall-base light strips and road edge lines
        for (side in listOf(-1f, 1f)) {
            glowLine(Offset(cx + side * 8f, vy + 6f), Offset(cx + side * 450f, 592f), NeonC, 2.6f)
            glowLine(Offset(cx + side * 8f, vy + 8f), Offset(cx + side * 580f, 832f), NeonB, 3.2f)
            glowLine(Offset(cx + side * 4f, vy + 8f), Offset(cx + side * 250f, 832f), NeonB.copy(alpha = 0.7f), 1.6f)
            for (i in 0 until 7) {
                val u = (i + phase) / 7f
                val s = Math.pow(u.toDouble(), 2.0).toFloat()
                val x = cx + side * (30f + 420f * s); val y = vy + 8f + 44f * s
                val rr = 3f + 11f * s
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC060), Color(0xFFFF8A00).copy(alpha = 0.5f), Color.Transparent), Offset(x, y), rr * 2.2f), rr * 2.2f, Offset(x, y))
                drawCircle(Color(0xFFFFE9B0), rr * 0.5f, Offset(x, y))
            }
        }
        // bright entrance lights
        for (side in listOf(-1f, 1f)) rotate(side * -18f, Offset(cx + side * 138f, 403f)) {
            drawRoundRect(Color(0xFFCFEFFF), Offset(cx + side * 138f - 14f, 399f), Size(28f, 8f), CornerRadius(3f))
            drawRoundRect(NeonC.copy(alpha = 0.3f), Offset(cx + side * 138f - 24f, 394f), Size(48f, 18f), CornerRadius(8f))
        }
        // red reflections of the tail lights
        for (x in listOf(725f, 882f)) drawRect(Brush.verticalGradient(listOf(Color(0xFFFF1010).copy(alpha = 0.9f), Color.Transparent), 690f, 815f), Offset(x, 690f), Size(75f, 125f))
        // glossy streaks
        for (side in listOf(-1f, 1f)) for (k in 0 until 3) drawRect(Color(0xFFFFC060).copy(alpha = 0.10f), Offset(cx + side * (260f + k * 110f) - 3f, 640f), Size(6f, 170f))
    }
}

@Composable
fun TunnelScreen(st: DashState, act: DashActions, phase: MutableFloatState, modifier: Modifier = Modifier) {
    val f = rememberFonts()
    val ic = rememberIcons()
    val car = ImageBitmap.imageResource(R.drawable.car_tunnel)
    val italic = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD_ITALIC)
    DesignCanvas(941f, modifier, hits = { w -> tunnelHits(w, act) }, content = { _, _ -> }) { w ->
        val dx = (w - 1672f) / 2f
        drawRect(Color.Black, Offset.Zero, Size(w, 941f))
        val lvl = if (st.playing && st.spectrum.isNotEmpty()) (0.3f + 1.1f * st.spectrum.take(10).average().toFloat()).coerceIn(0f, 1f) else 0.8f
        translate(dx, 0f) { frame() }
        // frame side edges for wide screens
        val ink = Color(0xFFDDEBFF)
        sideBar(17f + 0f, lvl); translate(2 * dx, 0f) { sideBar(1633f, lvl) }
        // ---------------- left: gauge
        translate(0f, 0f) {
            translate(-0.6f, -8f) { scale(3.07f, 3.07f, Offset.Zero) { hudGauge(st, f) } }
            txt("x1000 r/min", 300f, 470f, 20f, Color(0xFFDDE6F5), f.sans)
        }
        // top-left controls
        icon(ic.vol, 115f, 60f, 30f, ink); drawLine(ink, Offset(180f, 60f), Offset(210f, 60f), 5f)
        topBar(262f, true, lvl)
        translate(2 * dx, 0f) {
            topBar(1410f, false, lvl)
            drawLine(ink, Offset(1460f, 60f), Offset(1490f, 60f), 5f); drawLine(ink, Offset(1475f, 45f), Offset(1475f, 75f), 5f)
            icon(ic.vol, 1555f, 60f, 30f, ink)
        }
        // ---------------- centre
        translate(dx, 0f) {
            val k = cal(st.nowMs)
            val hh = if (k.get(Calendar_HH) == 0) 12 else k.get(Calendar_HH)
            icon(ic.map, 671f, 52f, 30f, ink); icon(ic.signal, 1005f, 52f, 30f, ink)
            txt("%02d:%02d".format(hh, k.get(Calendar_M)), 842f, 50f, 60f, Color.White, f.mich)
            val today = (k.get(Calendar_DW) + 5) % 7
            val xs = floatArrayOf(684f, 735f, 785f, 836f, 883f, 930f, 982f)
            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEachIndexed { i, d ->
                if (i == today) drawRoundRect(Color(0xFFF4F8FF), Offset(xs[i] - 25f, 84f), Size(50f, 22f), CornerRadius(4f))
                txt(d, xs[i], 96f, 19f, if (i == today) Color(0xFF0A1A3A) else Color(0xFFDDE6F5), f.sans)
            }
            txt("${st.speed.toInt()}", 840f, 202f, 80f, Color.White, f.mich)
            txt("Km/H", 840f, 257f, 22f, Color(0xFFD5D5D5), f.sans)
            txt(st.road.ifBlank { "Unknown road" }, 840f, 293f, 36f, Color.White, f.cond)
            txt(if (st.addr.isBlank()) "Navigation" else st.addr, 840f, 330f, 22f, Color(0xFFE6E6E6), f.cond)
            rotate(st.turnDeg ?: 0f, Offset(840f, 392f)) {
                drawPath(Path().apply { moveTo(840f, 358f); lineTo(865f, 388f); lineTo(849f, 388f); lineTo(849f, 416f); lineTo(831f, 416f); lineTo(831f, 388f); lineTo(815f, 388f); close() }, Color.White)
            }
            tunnel(phase.floatValue, st.speed > 1f)
            val bob = if (st.speed > 1f) sin(phase.floatValue * 25f) * 1.2f else 0f
            translate(680f, 535f + bob) { scale(315f / car.width, 315f / car.width, Offset.Zero) { drawImage(car, filterQuality = FilterQuality.High) } }
            // bottom controls
            val cy = 858f
            icon(ic.music, 593f, cy, 36f, Color.White); icon(ic.prev, 700f, cy, 36f, Color.White)
            drawCircle(Color.White, 38f, Offset(836f, cy), style = Stroke(5f))
            icon(if (st.playing) ic.pause else ic.play, 836f, cy, 52f, Color.White)
            icon(ic.next, 972f, cy, 36f, Color.White); icon(ic.repeat, 1080f, cy, 36f, Color.White)
        }
        // ---------------- right
        translate(2 * dx, 0f) {
            val k = cal(st.nowMs)
            val months = arrayOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
            val days = arrayOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
            val hex = Path().apply {
                moveTo(1138f, 265f); lineTo(1232f, 182f); lineTo(1578f, 182f); lineTo(1640f, 262f); lineTo(1640f, 438f)
                lineTo(1582f, 512f); lineTo(1218f, 512f); lineTo(1140f, 440f); close()
            }
            drawPath(hex, Brush.verticalGradient(listOf(Color(0xFF0A1C44).copy(alpha = 0.85f), Color(0xFF040B1E).copy(alpha = 0.9f)), 182f, 512f))
            glow(hex, NeonC, 2.4f)
            glowLine(Offset(1160f, 392f), Offset(1620f, 392f), NeonC, 2f)
            glowLine(Offset(1225f, 178f), Offset(1580f, 178f), NeonC, 3f)
            glowLine(Offset(1215f, 514f), Offset(1585f, 514f), NeonC, 3f)
            val d1 = days[k.get(Calendar_DW) - 1] + ","
            val dayW = width(d1, 40f, italic)
            val d2 = " ${months[k.get(Calendar_MO)]} ${k.get(Calendar_D)}"
            val full = dayW + width(d2, 40f, italic)
            val x0 = 1388f - full / 2
            txt(d1, x0, 238f, 40f, Color(0xFF1FA2FF), italic, Paint.Align.LEFT)
            txt(d2, x0 + dayW, 238f, 40f, Color.White, italic, Paint.Align.LEFT)
            val h12 = if (k.get(Calendar_HH) == 0) 12 else k.get(Calendar_HH)
            val ap = if (k.get(java.util.Calendar.AM_PM) == 0) "AM" else "PM"
            txt("%d:%02d".format(h12, k.get(Calendar_M)), 1196f, 322f, 128f, Color.White, italic, Paint.Align.LEFT, skew = -0.1f)
            txt(ap, 1540f, 348f, 46f, Color(0xFF1FA2FF), italic, Paint.Align.LEFT)
            // sun
            val sun = Offset(1241f, 443f)
            drawCircle(Color(0xFFFFB000), 19f, sun)
            for (i in 0 until 8) drawLine(Color(0xFFFFB000), polar(sun.x, sun.y, 27f, i * 45f), polar(sun.x, sun.y, 36f, i * 45f), 3.4f, StrokeCap.Round)
            txt(if (st.temp.isNaN()) "--°C" else "${st.temp.toInt()}°C", 1293f, 445f, 32f, Color.White, f.sans, Paint.Align.LEFT)
            drawLine(Color(0xFF8AA4C8), Offset(1387f, 418f), Offset(1387f, 472f), 1.6f)
            icon(ic.pin, 1433f, 443f, 38f, Color.White)
            txt("Koronadal", 1468f, 445f, 28f, Color.White, f.sans, Paint.Align.LEFT)
            // gauges
            fun gauge(cx: Float, label: String, value: String, frac: Float, icn: androidx.compose.ui.graphics.painter.Painter) {
                val c = Offset(cx, 673f)
                drawCircle(NeonB.copy(alpha = 0.25f), 72f, c, style = Stroke(8f))
                drawCircle(Color(0xFF05070C), 66f, c)
                drawCircle(Brush.sweepGradient(listOf(Color(0xFFF4F4F4), Color(0xFF6A6A6A), Color(0xFFF4F4F4)), c), 66f, c, style = Stroke(3.6f))
                drawArc(Color(0xFFE02020), 120f, 62f, false, Offset(cx - 56f, 617f), Size(112f, 112f), style = Stroke(8f))
                for (i in 0..16) {
                    val a = -35f + 70f * i / 16f
                    drawLine(Color(0xFFDDDDDD), polar(cx, 673f, 61f, a), polar(cx, 673f, if (i % 4 == 0) 52f else 56f, a), 1.4f)
                    drawLine(Color(0xFFDDDDDD), polar(cx, 673f, 61f, 180f - a), polar(cx, 673f, if (i % 4 == 0) 52f else 56f, 180f - a), 1.4f)
                }
                arcText(label, cx, 673f, 52f, 15f, f)
                icon(icn, cx, 668f, 28f, Color.White)
                txt(value, cx, 713f, 22f, Color.White, f.sans)
            }
            gauge(1297f, "BATTERY", "${st.batteryPct}%", st.batteryPct / 100f, ic.chip)
            gauge(1432f, "BATT TEMP", if (st.batteryTemp.isNaN()) "--°C" else "${st.batteryTemp.toInt()}°C", 0.5f, ic.sun)
            gauge(1563f, "MEMORY", "${(st.ramFrac * 100).toInt()}%", st.ramFrac, ic.disk)
            // bottom-right icons
            val cy = 858f
            icon(ic.pin, 1302f, cy, 40f, Color(0xFF1E9BFF)); icon(ic.mic, 1402f, cy, 36f, Color.White)
            icon(ic.gear, 1491f, cy, 36f, Color.White); icon(ic.grid, 1581f, cy, 36f, Color.White)
        }
    }
}

fun tunnelHits(w: Float, a: DashActions): List<Pair<Rect, () -> Unit>> {
    val dx = (w - 1672f) / 2f
    fun r(cx: Float, cy: Float, s: Float) = Rect(cx - s, cy - s, cx + s, cy + s)
    return listOf(
        r(115f, 60f, 45f) to a.volDown, r(195f, 60f, 35f) to a.volDown,
        r(1475f + 2 * dx, 60f, 40f) to a.volUp, r(1555f + 2 * dx, 60f, 40f) to a.volUp,
        r(671f + dx, 52f, 38f) to { a.tab(Tab.Maps) }, r(1005f + dx, 52f, 38f) to { a.tab(Tab.Sound) },
        r(593f + dx, 858f, 40f) to { a.tab(Tab.Music) }, r(700f + dx, 858f, 40f) to a.prev,
        r(836f + dx, 858f, 50f) to a.playPause, r(972f + dx, 858f, 40f) to a.next, r(1080f + dx, 858f, 40f) to a.nextTheme,
        r(1302f + 2 * dx, 858f, 40f) to { a.tab(Tab.Maps) }, r(1402f + 2 * dx, 858f, 40f) to { a.tab(Tab.Sound) },
        r(1491f + 2 * dx, 858f, 40f) to { a.tab(Tab.Settings) }, r(1581f + 2 * dx, 858f, 40f) to { a.tab(Tab.Phone) }
    )
}
