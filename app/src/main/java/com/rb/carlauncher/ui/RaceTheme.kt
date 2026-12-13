package com.rb.carlauncher.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import com.rb.carlauncher.R
import com.rb.carlauncher.Tab

private val Blue = Color(0xFF1E6BFF)
private val Green = Color(0xFF22DD44)
private val Red = Color(0xFFFF2222)

private fun DrawScope.carbon(x: Float, y: Float, w: Float, h: Float) {
    drawRect(Color(0xFF0B0B0B), Offset(x, y), Size(w, h))
    var i = 0f
    while (i < w + h) {
        drawLine(Color(0xFF1C1C1C), Offset(x + i, y), Offset(x + i - h, y + h), 1.2f)
        drawLine(Color(0xFF050505), Offset(x + i + 1.6f, y), Offset(x + i + 1.6f - h, y + h), 0.9f)
        i += 3.2f
    }
}

private fun DrawScope.raceDial(st: DashState, f: Fonts) {
    val c = Offset(147f, 133f)
    drawCircle(Color(0xFF05070A), 90f, c)
    drawCircle(Brush.sweepGradient(listOf(Color(0xFFE0E0E0), Color(0xFF3A3A3A), Color(0xFFE0E0E0)), c), 90f, c, style = Stroke(1.6f))
    // coloured arcs (0-100 over 180 deg, 135 -> 315)
    fun arc(a: Float, b: Float, col: Color) =
        drawArc(col, 135f + 1.8f * a, 1.8f * (b - a), false, Offset(c.x - 80f, c.y - 80f), Size(160f, 160f), style = Stroke(3.6f))
    arc(0f, 60f, Blue); arc(60f, 90f, Green); arc(90f, 100f, Red)
    drawArc(Blue.copy(alpha = 0.35f), 135f + 1.8f * 0f, 108f, false, Offset(c.x - 74f, c.y - 74f), Size(148f, 148f), style = Stroke(5f))
    for (v in 0..100 step 2) {
        val a = 135f + 1.8f * v
        val maj = v % 10 == 0
        drawLine(Color.White, polar(c.x, c.y, 77.5f, a), polar(c.x, c.y, if (maj) 70f else 73f, a), if (maj) 1.2f else 0.6f)
        if (v % 2 == 0) drawLine(Color(0xFF8AA4C8), polar(c.x, c.y, 66f, a), polar(c.x, c.y, if (maj) 62f else 64f, a), 0.4f)
    }
    for (v in 0..100 step 10) {
        val p = polar(c.x, c.y, 93.5f, 135f + 1.8f * v)
        txt(v.toString(), p.x, p.y, 7.5f, Color.White, f.sans, skew = -0.2f)
    }
    // sub dial
    val s = Offset(146f, 95f)
    drawCircle(Color(0xFF05070A), 27f, s); drawCircle(Color(0xFF6A7A90), 27f, s, style = Stroke(0.8f))
    for (i in 0..5) {
        val p = polar(s.x, s.y, 19f, 135f + 54f * i)
        txt(i.toString(), p.x, p.y, 5.5f, Color.White, f.sans, skew = -0.2f)
    }
    for (i in 0..50) drawLine(Color(0xFF8A9AB0), polar(s.x, s.y, 25f, 135f + 5.4f * i), polar(s.x, s.y, if (i % 10 == 0) 22f else 23.6f, 135f + 5.4f * i), 0.4f)
    txt("x100", s.x, s.y + 9f, 3.4f, Color(0xFFB0B0B0), f.sans); txt("M", s.x, s.y + 13.5f, 3.4f, Color(0xFFB0B0B0), f.sans)
    val sa = 135f + 270f * (st.speed / 100f * 5f / 5f).coerceIn(0f, 1f) / 1f * 1f
    drawLine(Color(0xFFFFD21F), polar(s.x, s.y, -3f, sa), polar(s.x, s.y, 24f, sa), 1.6f, StrokeCap.Round)
    drawCircle(Color(0xFF1A1A1A), 3.4f, s)
    txt("Km/H", 107f, 135f, 6.5f, Color.White, f.sans)
    // needle
    val a = 135f + 1.8f * st.speed.coerceIn(0f, 100f)
    val tail = polar(c.x, c.y, -14f, a); val tip = polar(c.x, c.y, 80f, a)
    drawLine(Color(0xFF700000), tail, tip, 4.6f, StrokeCap.Round)
    drawLine(Red, tail, tip, 3f, StrokeCap.Round)
    drawLine(Color(0xFFFF8A8A), polar(c.x, c.y, 8f, a), polar(c.x, c.y, 78f, a), 0.8f)
    drawCircle(Color(0xFF2A2A2A), 9f, c); drawCircle(Color(0xFF8A8A8A), 9f, c, style = Stroke(1f)); drawCircle(Color(0xFF0A0A0A), 4f, c)
    // odometer rollers
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF888888), Color(0xFFF4F4F4), Color(0xFF777777)), 146f, 178f), Offset(118f, 146f), Size(60f, 32f), CornerRadius(3f))
    val digits = "%03d".format(st.tripKm.toInt() % 1000)
    for (i in 0 until 3) {
        val x = 118f + 4f + i * 17.4f
        drawRoundRect(Color(0xFF050505), Offset(x, 148.5f), Size(15.5f, 27f), CornerRadius(1.5f))
        txt(digits[i].toString(), x + 7.75f, 162f, 17f, Color.White, f.mich)
    }
    // trip box
    drawRoundRect(Color(0xFF080808), Offset(102f, 184f), Size(91f, 38f), CornerRadius(3f))
    drawRoundRect(Color(0xFF666666), Offset(102f, 184f), Size(91f, 38f), CornerRadius(3f), style = Stroke(0.8f))
    val m = st.tripMs / 60000
    txt("%02d:%02d".format(m / 60, m % 60), 147.5f, 197f, 14f, Color.White, f.mich)
    txt("%.1f".format(st.tripKm), 147.5f, 211f, 7f, Color(0xFFAAAAAA), f.sans)
    txt("TRIP", 147.5f, 218f, 3.8f, Color(0xFF8A8A8A), f.sans)
}

private fun DrawScope.ribbon(left: Boolean, st: DashState, w: Float) {
    val n = 5
    for (k in 0 until n) {
        val col = lerpStops(RainbowStops, 1f - k / (n - 1f)).let { c -> if (k == 0) Color(0xFFFF3A12) else c }
        val bars = 18
        for (i in 0 until bars) {
            val t = i / (bars - 1f)
            val lvl = if (st.spectrum.isNotEmpty()) st.spectrum[(i * 2) % st.spectrum.size] else 0.4f
            val h = 4f + 12f * (0.4f + 0.6f * lvl) * (1f - t * 0.5f)
            val x = if (left) 10f + t * 118f else w - 10f - t * 118f
            val y = 284f - k * 4.2f - t * 6f * (k + 1) * 0.35f
            drawRect(col.copy(alpha = 0.95f - 0.4f * t), Offset(x, y - h), Size(5.2f, h))
        }
    }
}

@Composable
fun RaceScreen(st: DashState, act: DashActions, phase: MutableFloatState, map: @Composable (Modifier) -> Unit, modifier: Modifier = Modifier) {
    val f = rememberFonts()
    val ic = rememberIcons()
    val car = ImageBitmap.imageResource(R.drawable.car_dark)
    val d = LocalDensity.current
    Box(modifier) {
        // background
        DesignCanvas(296f, Modifier.fillMaxSize(), content = { _, _ -> }) { w ->
            val dx = (w - 505f) / 2f
            drawRect(Brush.verticalGradient(listOf(Color(0xFF05080F), Color(0xFF020306))), Offset.Zero, Size(w, 296f))
            // road wedge
            translate(dx, 0f) {
                val road = Path().apply { moveTo(153f, 256f); lineTo(233f, 175f); lineTo(285f, 173f); lineTo(352f, 258f); close() }
                drawPath(road, Brush.verticalGradient(listOf(Color(0xFF14181E), Color(0xFF3A404A)), 173f, 258f))
                drawLine(Color.White.copy(alpha = 0.45f), Offset(233f, 175f), Offset(153f, 256f), 0.8f)
                drawLine(Color.White.copy(alpha = 0.45f), Offset(285f, 173f), Offset(352f, 258f), 0.8f)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFBFE0FF).copy(alpha = 0.7f), Color.Transparent), Offset(259f, 178f), 26f), 26f, Offset(259f, 178f))
                for (i in 0 until 6) {
                    val u = (i + phase.floatValue) / 6f
                    val s = Math.pow(u.toDouble(), 1.9).toFloat()
                    val y = 176f + 78f * s
                    val wd = 0.8f + 3.2f * s; val len = 2.5f + 16f * s
                    drawRect(Color.White.copy(alpha = 0.3f + 0.7f * s), Offset(259f - wd / 2, y), Size(wd, len))
                }
                translate(255f - 33f, 192f) { scale(66f / car.width, 66f / car.width, Offset.Zero) { drawImage(car, filterQuality = FilterQuality.High) } }
            }
        }
        // map in the right half
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
            val s = with(d) { maxHeight.toPx() } / 296f
            val wD = with(d) { maxWidth.toPx() } / s
            val dx = (wD - 505f) / 2f
            val x0 = 272f + dx; val x1 = wD - 46f
            val shape = GenericShape { sz, _ ->
                val k = sz.width / (x1 - x0)
                moveTo(0f, sz.height * 0.55f); lineTo(sz.width * 0.12f, 0f); lineTo(sz.width, 0f); lineTo(sz.width, sz.height); lineTo(sz.width * 0.30f, sz.height); close()
            }
            map(
                Modifier.offset(with(d) { (x0 * s).toDp() }, with(d) { (32f * s).toDp() })
                    .size(with(d) { ((x1 - x0) * s).toDp() }, with(d) { (230f * s).toDp() })
                    .clip(shape)
            )
        }
        // overlay
        DesignCanvas(296f, Modifier.fillMaxSize(), hits = { w -> raceHits(w, act) }, content = { _, _ -> }) { w ->
            val dx = (w - 505f) / 2f
            // fade the map's left edge
            drawRect(Brush.horizontalGradient(listOf(Color(0xFF020306), Color.Transparent), 270f + dx, 340f + dx), Offset(270f + dx, 30f), Size(70f, 235f))
            // carbon corner panels
            val tl = Path().apply { moveTo(0f, 0f); lineTo(205f + dx, 0f); cubicTo(170f + dx, 8f, 150f + dx, 30f, 120f, 36f); lineTo(46f, 78f); lineTo(0f, 100f); close() }
            clipPathCarbon(tl) { carbon(0f, 0f, 260f + dx, 110f) }
            drawPath(tl, Brush.linearGradient(listOf(Color(0xFFEEEEEE), Color(0xFF555555))), style = Stroke(1.6f))
            val tr = Path().apply { moveTo(w, 0f); lineTo(w - 200f, 0f); cubicTo(w - 170f, 8f, w - 150f, 30f, w - 120f, 36f); lineTo(w - 46f, 78f); lineTo(w, 100f); close() }
            clipPathCarbon(tr) { carbon(w - 260f, 0f, 260f, 110f) }
            drawPath(tr, Brush.linearGradient(listOf(Color(0xFFEEEEEE), Color(0xFF555555))), style = Stroke(1.6f))
            // side sync panels
            for (left in listOf(true, false)) {
                val x = if (left) 4f else w - 45f
                drawRoundRect(Color(0xFF0D0F13), Offset(x, 100f), Size(41f, 85f), CornerRadius(4f))
                drawRoundRect(Color(0xFF3A3F48), Offset(x, 100f), Size(41f, 85f), CornerRadius(4f), style = Stroke(0.8f))
                icon(ic.sync, x + 20.5f, 143f, 18f, Color(0xFFB8C4D8))
            }
            // dial group (left anchored)
            raceDial(st, f)
            // top tab
            val k = cal(st.nowMs)
            val hh = if (k.get(Calendar_HH) == 0) 12 else k.get(Calendar_HH)
            val tab = Path().apply { moveTo(180f + dx, 0f); lineTo(190f + dx, 33f); lineTo(315f + dx, 33f); lineTo(325f + dx, 0f); close() }
            drawPath(tab, Color(0xFF07090D)); drawPath(tab, Color(0xFF8A8A8A), style = Stroke(1f))
            txt("%02d:%02d".format(hh, k.get(Calendar_M)), 252f + dx, 18f, 15f, Color.White, f.mich)
            val today = (k.get(Calendar_DW) + 5) % 7
            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEachIndexed { i, dn ->
                val x = 207f + dx + 7.6f * 0 + 15f * i
                if (i == today) drawRoundRect(Color(0xFF2E7BFF), Offset(x - 7f, 35.5f), Size(14f, 6f), CornerRadius(1f))
                txt(dn, x, 38.6f, 4.4f, if (i == today) Color.White else Color(0xFF8E8E8E), f.sans)
            }
            icon(ic.contrast, 344f + dx, 39f, 9f, Color(0xFFE0E0E0))
            icon(ic.mic, 15f, 16f, 11f, Color(0xFFD0D0D0)); icon(ic.gear, w - 16f, 15f, 11f, Color(0xFFD0D0D0))
            icon(ic.camera, 15f, 72f, 9f, Color(0xFFD0D0D0)); icon(ic.map, 38f, 80f, 9f, Color(0xFFD0D0D0))
            icon(ic.signal, w - 40f, 80f, 9f, Color(0xFFD0D0D0)); icon(ic.grid, w - 16f, 72f, 9f, Color(0xFFD0D0D0))
            // north marker on map
            val g = Path().apply { moveTo(w - 130f, 160f); lineTo(w - 123f, 178f); lineTo(w - 130f, 174f); lineTo(w - 137f, 178f); close() }
            drawPath(g, Green); drawPath(g, Color.White, style = Stroke(0.8f))
            ribbon(true, st, w); ribbon(false, st, w)
            // bottom controls
            val cy = 277f
            icon(ic.music, 167f + dx, cy, 13f, Color(0xFFCFCFCF)); icon(ic.prev, 205f + dx, cy, 14f, Color(0xFFCFCFCF))
            icon(if (st.playing) ic.pause else ic.play, 252f + dx, cy, 24f, Color.White)
            icon(ic.next, 299f + dx, cy, 14f, Color(0xFFCFCFCF)); icon(ic.repeat, 337f + dx, cy, 13f, Color(0xFFCFCFCF))
        }
    }
}


private fun DrawScope.clipPathCarbon(p: Path, block: DrawScope.() -> Unit) {
    clipPath(p) { block() }
}

fun raceHits(w: Float, a: DashActions): List<Pair<Rect, () -> Unit>> {
    val dx = (w - 505f) / 2f
    fun r(cx: Float, cy: Float, s: Float) = Rect(cx - s, cy - s, cx + s, cy + s)
    return listOf(
        r(15f, 16f, 14f) to { a.tab(Tab.Sound) }, r(w - 16f, 15f, 14f) to { a.tab(Tab.Settings) },
        r(15f, 72f, 12f) to { a.tab(Tab.Maps) }, r(38f, 80f, 12f) to { a.tab(Tab.Maps) },
        r(w - 16f, 72f, 12f) to { a.tab(Tab.Phone) },
        Rect(4f, 100f, 45f, 185f) to a.volDown, Rect(w - 45f, 100f, w - 4f, 185f) to a.volUp,
        r(167f + dx, 277f, 12f) to { a.tab(Tab.Music) }, r(205f + dx, 277f, 12f) to a.prev,
        r(252f + dx, 277f, 14f) to a.playPause, r(299f + dx, 277f, 12f) to a.next,
        r(337f + dx, 277f, 12f) to a.nextTheme, r(344f + dx, 39f, 12f) to { a.tab(Tab.Maps) }
    )
}
