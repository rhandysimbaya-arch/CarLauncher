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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.imageResource
import com.rb.carlauncher.R
import com.rb.carlauncher.Tab
import kotlin.math.cos
import kotlin.math.sin

internal val Gold = Color(0xFFE8A317)
internal val Silver = Brush.verticalGradient(
    listOf(Color(0xFFF4F4F4), Color(0xFFA6A6A6), Color(0xFF3C3C3C), Color(0xFFC4C4C4)), 0f, 296f
)

fun lerpStops(stops: List<Pair<Float, Color>>, f: Float): Color {
    if (f <= stops.first().first) return stops.first().second
    for (i in 1 until stops.size) {
        if (f <= stops[i].first) {
            val (a, ca) = stops[i - 1]; val (b, cb) = stops[i]
            return androidx.compose.ui.graphics.lerp(ca, cb, (f - a) / (b - a))
        }
    }
    return stops.last().second
}

internal val RainbowStops = listOf(
    0f to Color(0xFFFF2A00), 0.2f to Color(0xFFFF8A00), 0.4f to Color(0xFFFFE100),
    0.62f to Color(0xFF2EE02E), 0.8f to Color(0xFF00D4C8), 1f to Color(0xFF1A5CFF)
)

private fun DrawScope.metalPath(p: Path, w: Float = 3.2f) {
    drawPath(p, Color(0xFF151515), style = Stroke(w + 2f, join = StrokeJoin.Round))
    drawPath(p, Silver, style = Stroke(w, join = StrokeJoin.Round))
    drawPath(p, Color.White.copy(alpha = 0.45f), style = Stroke(0.7f, join = StrokeJoin.Round))
}

/** side strip: arrow tab, dark cells and the colour bar. */
private fun DrawScope.hudStrip(x0: Float, w: Float, left: Boolean, lvl: Float) {
    drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF8A8A8A), Color(0xFF3C3C3C))), Offset(x0, 53f), Size(w, 23f), CornerRadius(1.5f))
    val tri = Path().apply {
        val cx = x0 + w / 2
        if (left) { moveTo(cx + 2f, 58f); lineTo(cx + 2f, 71f); lineTo(cx - 3f, 64.5f) }
        else { moveTo(cx - 2f, 58f); lineTo(cx - 2f, 71f); lineTo(cx + 3f, 64.5f) }
        close()
    }
    drawPath(tri, Color.White)
    for (i in 0 until 5) drawRect(Color(0xFF2B2B2B), Offset(x0, 78f + i * 6.2f), Size(w, 5.2f))
    val n = 22
    val ch = (250f - 107f) / n
    for (i in 0 until n) {
        val f = i / (n - 1f)
        val fromBottom = (n - 1 - i) / n.toFloat()
        val lit = fromBottom < lvl
        drawRect(lerpStops(RainbowStops, f).copy(alpha = if (lit) 1f else 0.18f), Offset(x0, 107f + i * ch), Size(w, ch - 0.7f))
    }
}

private fun DrawScope.hudGauge(st: DashState, f: Fonts) {
    val c = Offset(95f, 118f)
    drawCircle(Color(0xFF050505), 79f, c)
    val rim = Brush.sweepGradient(listOf(Color(0xFFD8D8D8), Color(0xFF3A3A3A), Color(0xFFEAEAEA), Color(0xFF3A3A3A), Color(0xFFD8D8D8)), c)
    drawArc(rim, 135f, 270f, false, Offset(c.x - 78.5f, c.y - 78.5f), Size(157f, 157f), style = Stroke(1.7f))
    drawArc(Color(0xFF666666), 135f, 270f, false, Offset(c.x - 75.5f, c.y - 75.5f), Size(151f, 151f), style = Stroke(0.5f))
    drawArc(Color(0xFF808080), 135f, 270f, false, Offset(c.x - 65f, c.y - 65f), Size(130f, 130f), style = Stroke(0.5f))
    for (v in 0..180 step 2) {
        val a = 135f + 270f * v / 180f
        val major = v % 10 == 0
        val mid = v % 5 == 0
        val len = if (major) 5f else if (mid) 3.2f else 2f
        drawLine(
            if (major) Color.White else Color(0xFF9A9A9A), polar(c.x, c.y, 65f, a), polar(c.x, c.y, 65f - len, a),
            if (major) 0.9f else 0.45f
        )
    }
    for (v in 0..180 step 10) {
        val a = 135f + 270f * v / 180f
        val p = polar(c.x, c.y, 71.5f, a)
        txt(v.toString(), p.x, p.y, 5.3f, Color(0xFFEDEDED), f.sans, skew = -0.2f, rot = a + 90f)
    }

    // --- top sub dial (x100 /min)
    val t = Offset(95f, 77f)
    drawCircle(Color(0xFF080808), 29f, t)
    drawCircle(Color(0xFF8A8A8A), 29f, t, style = Stroke(0.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 1.6f))))
    for (i in 0 until 50) {
        val a = 270f + i * 7.2f
        drawLine(Color(0xFF8A8A8A), polar(t.x, t.y, 27.5f, a), polar(t.x, t.y, if (i % 5 == 0) 24.5f else 26f, a), 0.4f)
    }
    for (i in 0..9) {
        val p = polar(t.x, t.y, 20.5f, 270f + 36f * i)
        txt(i.toString(), p.x, p.y, 5f, Color(0xFFEDEDED), f.sans, skew = -0.2f)
    }
    txt("x100", t.x, t.y + 11f, 3.4f, Color(0xFFB0B0B0), f.sans)
    val tv = (st.speed / 20f).coerceIn(0f, 9.6f)
    drawLine(Gold, polar(t.x, t.y, -3f, 270f + 36f * tv), polar(t.x, t.y, 22f, 270f + 36f * tv), 1.7f, StrokeCap.Round)
    drawCircle(Color.Black, 4.2f, t); drawCircle(Gold, 4.2f, t, style = Stroke(1.4f))

    // --- right sub dial (ALT)
    val r2 = Offset(137f, 122f)
    drawCircle(Color(0xFF080808), 27f, r2)
    drawCircle(Color(0xFF8A8A8A), 27f, r2, style = Stroke(0.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 1.6f))))
    for (v in -1..3) {
        val p = polar(r2.x, r2.y, 20f, -45f * v)
        txt(v.toString(), p.x, p.y, 5f, Color(0xFFEDEDED), f.sans, skew = -0.2f)
    }
    val av = (st.altitude / 1000f).coerceIn(-1f, 3f)
    val tip = polar(r2.x, r2.y, 25f, -45f * av)
    val b1 = polar(r2.x, r2.y, 3.4f, -45f * av + 90f)
    val b2 = polar(r2.x, r2.y, 3.4f, -45f * av - 90f)
    drawPath(Path().apply { moveTo(b1.x, b1.y); lineTo(tip.x, tip.y); lineTo(b2.x, b2.y); close() }, Gold)
    drawCircle(Color.Black, 4.6f, r2); drawCircle(Gold, 4.6f, r2, style = Stroke(1.4f))
    // ALT mountains
    val mp = Path().apply { moveTo(113f, 133f); lineTo(118f, 125f); lineTo(121f, 129f); lineTo(123.5f, 126f); lineTo(129f, 133f); close() }
    drawPath(mp, Color.White)
    txt("ALT", 125f, 139.5f, 5.8f, Color.White, f.sans)

    // --- compass
    val cc = Offset(53.5f, 123f)
    drawCircle(Color(0xFF080808), 28f, cc)
    drawCircle(Color(0xFF6A6A6A), 28f, cc, style = Stroke(0.6f))
    rotate(-st.bearing, cc) {
        val names = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        for (i in names.indices) {
            val a = -90f + 45f * i
            val p = polar(cc.x, cc.y, 22.5f, a)
            txt(names[i], p.x, p.y, 4.6f, if (i == 0) Color(0xFFFF5A5A) else Color(0xFFEDEDED), f.sans, rot = a + 90f)
        }
        for (i in 0 until 72) {
            val a = i * 5f
            drawLine(Color(0xFF8A8A8A), polar(cc.x, cc.y, 28f, a), polar(cc.x, cc.y, if (i % 9 == 0) 25.5f else 26.8f, a), 0.4f)
        }
    }
    drawCircle(Color(0xFF111111), 15.5f, cc); drawCircle(Color(0xFF4A4A4A), 15.5f, cc, style = Stroke(0.7f))
    val nTop = Path().apply { moveTo(cc.x, cc.y - 14f); lineTo(cc.x + 2.6f, cc.y); lineTo(cc.x - 2.6f, cc.y); close() }
    val nBot = Path().apply { moveTo(cc.x, cc.y + 14f); lineTo(cc.x + 2.6f, cc.y); lineTo(cc.x - 2.6f, cc.y); close() }
    drawPath(nTop, Color(0xFF2F6BFF)); drawPath(nBot, Color(0xFFFF2A2A))
    drawCircle(Color(0xFF222222), 1.8f, cc)

    // --- main needle (hollow red box, white tip block)
    val hub = Offset(96f, 121f)
    val a = 135f + 270f * (st.speed.coerceIn(0f, 180f) / 180f)
    rotate(a, hub) {
        drawRect(Color(0xFF120000), Offset(hub.x + 8f, hub.y - 2.8f), Size(34f, 5.6f))
        drawRect(Color(0xFFFF1E1E), Offset(hub.x + 8f, hub.y - 2.8f), Size(34f, 5.6f), style = Stroke(1.2f))
        drawRect(Color.White, Offset(hub.x + 40f, hub.y - 2.8f), Size(29f, 5.6f))
        drawRect(Color(0xFFFF1E1E), Offset(hub.x + 40f, hub.y - 2.8f), Size(29f, 5.6f), style = Stroke(1.2f))
    }
    drawCircle(Color(0xFF2B2B2B), 5.6f, hub); drawCircle(Color(0xFF666666), 5.6f, hub, style = Stroke(0.9f))

    // --- trip box
    txt("TRIP TIME/DISTANCE", 96f, 158f, 4.2f, Color(0xFF9A9A9A), f.sans)
    drawRoundRect(Color(0xFF090909), Offset(62f, 163f), Size(68f, 29f), CornerRadius(3f))
    drawRoundRect(Color(0xFF5A5A5A), Offset(62f, 163f), Size(68f, 29f), CornerRadius(3f), style = Stroke(0.8f))
    val mins = st.tripMs / 60000
    txt("%02d:%02d".format(mins / 60, mins % 60), 96f, 173.5f, 11f, Color.White, f.mich)
    txt("%.2f Km".format(st.tripKm), 96f, 185.5f, 8f, Color.White, f.mich)

    // --- little graph under it
    val green = Color(0xFF18E018)
    drawRect(green, Offset(73f, 208f), Size(35f, 2.6f))
    drawLine(Color(0xFF3A0A0A), Offset(22f, 222f), Offset(171f, 222f), 0.5f)
    drawLine(Color(0xFF0A3A0A), Offset(22f, 229f), Offset(171f, 229f), 0.5f)
    txt("110", 24f, 222f, 3.2f, Color(0xFF8A8A8A), f.sans); txt("90", 24f, 229f, 3.2f, Color(0xFF8A8A8A), f.sans); txt("60", 24f, 236f, 3.2f, Color(0xFF8A8A8A), f.sans)
    drawRect(green, Offset(23f, 236f), Size(50f, 2.4f)); drawRect(Color(0xFF0A4A55), Offset(73f, 236f), Size(37f, 2.4f))
    drawRect(green, Offset(110f, 236f), Size(37f, 2.4f)); drawRect(green, Offset(148f, 236f), Size(23f, 2.4f))
    for ((x, y) in listOf(109f to 245f, 148f to 245f, 108f to 254f, 147f to 254f)) drawCircle(green, 1.6f, Offset(x, y))
}

private fun DrawScope.hudCenter(st: DashState, phase: Float, f: Fonts, car: ImageBitmap) {
    txt("${st.speed.toInt()}", 253f, 72f, 27f, Color.White, f.mich)
    txt("Km/H", 253f, 92.5f, 6f, Color(0xFFD5D5D5), f.sans)
    txt(st.road.ifBlank { "Unknown road" }, 253f, 106f, 11f, Color.White, f.cond)
    txt(if (st.addr.isBlank()) "No route set" else st.addr, 253f, 118f, 6.2f, Color(0xFFE6E6E6), f.cond)
    // turn arrow (bent) like the reference
    val turn = st.turnDeg ?: 0f
    val arrow = Path().apply {
        moveTo(255f, 149f); lineTo(255f, 135f)
    }
    drawPath(arrow, Color.White, style = Stroke(5.2f, cap = StrokeCap.Butt))
    translate(255f, 135f) {
        rotate(turn, Offset.Zero) {
            val head = Path().apply { moveTo(0f, -9.5f); lineTo(-9f, 0f); lineTo(0f, 0f); lineTo(9f, 0f); close() }
            drawPath(Path().apply { moveTo(0f, -10f); lineTo(-8.5f, -1f); lineTo(8.5f, -1f); close() }, Color.White)
            drawLine(Color.White, Offset(0f, -1f), Offset(0f, 1f), 5.2f)
        }
    }

    // floor + tunnel
    val floor = Path().apply { moveTo(222f, 193f); lineTo(282f, 193f); lineTo(358f, 262f); lineTo(148f, 262f); close() }
    drawPath(floor, Brush.verticalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF0C0C0C)), 193f, 262f))
    drawLine(Color.White.copy(alpha = 0.35f), Offset(222f, 193f), Offset(150f, 258f), 0.7f)
    drawLine(Color.White.copy(alpha = 0.35f), Offset(282f, 193f), Offset(356f, 258f), 0.7f)
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), Color.Transparent), Offset(252f, 177f), 16f), 16f, Offset(252f, 177f))
    val n = 8
    for (i in 0 until n) {
        val u = (i + phase) / 6f
        val s = Math.pow(u.toDouble(), 1.7).toFloat()
        val hw = 4f + 26f * s
        val hh = 2.6f + 15f * s
        val alpha = (0.3f + 0.7f * s).coerceAtMost(1f) * (1f - ((s - 1f) / 0.6f).coerceIn(0f, 1f))
        if (alpha <= 0.01f) continue
        drawRoundRect(Color(0xFFF2F6FF).copy(alpha = alpha), Offset(252f - hw, 177f - hh), Size(hw * 2, hh * 2), CornerRadius(hw * 0.12f), style = Stroke(0.6f + 1.8f * s))
    }
    for (side in listOf(-1f, 1f)) for (i in 0 until 6) {
        val u = (i + phase) / 6f
        val s = Math.pow(u.toDouble(), 1.7).toFloat().coerceAtMost(1f)
        val x = 252f + side * (30f + 90f * s)
        val y = 193f + 62f * s
        drawCircle(Color(0xFFFF9A1F).copy(alpha = 0.3f + 0.7f * s), 0.8f + 2.2f * s, Offset(x, y))
    }
    // the car (copied from the reference)
    translate(253f - 31f, 196f) { scale(62f / car.width, 62f / car.width, Offset.Zero) { drawImage(car, filterQuality = FilterQuality.High) } }
}

private fun DrawScope.hudClock(st: DashState, f: Fonts) {
    val c = Offset(409f, 120f)
    val k = cal(st.nowMs)
    drawCircle(Color(0xFF040404), 80f, c)
    drawCircle(Color(0xFF9A9A9A), 80f, c, style = Stroke(1.2f))
    drawCircle(Color(0xFF3A3A3A), 77f, c, style = Stroke(0.5f))
    for (i in 0 until 60) {
        val a = i * 6f - 90f
        val major = i % 5 == 0
        drawLine(if (major) Color.White else Color(0xFF8A8A8A), polar(c.x, c.y, 73f, a), polar(c.x, c.y, if (major) 68f else 70.5f, a), if (major) 1f else 0.4f)
    }
    for (i in 1..12) {
        val a = i * 30f - 90f
        val p = polar(c.x, c.y, 77f, a)
        txt("%02d".format(i * 5), p.x, p.y, 3.4f, Color(0xFFBBBBBB), f.sans, rot = a + 90f)
        if (i != 12) {
            val q = polar(c.x, c.y, 59f, a)
            txt(i.toString(), q.x, q.y, 11f, Color.White, f.sans, skew = -0.2f)
        }
    }
    // day / night sub dial
    val d1 = Offset(409f, 83f)
    drawCircle(Color(0xFF8A8A8A), 29f, d1, style = Stroke(0.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 1.6f))))
    drawCircle(Color(0xFFFFD21F), 2.4f, Offset(431f, 84f))
    for (i in 0 until 8) drawLine(Color(0xFFFFD21F), polar(431f, 84f, 3.6f, i * 45f), polar(431f, 84f, 5.2f, i * 45f), 0.6f)
    drawArc(Color(0xFFFFD21F), 60f, 240f, false, Offset(384f, 82f), Size(6f, 7f), style = Stroke(1.2f))
    val hf = k.get(Calendar_H) + k.get(Calendar_M) / 60f
    val da = 180f + hf / 24f * 360f
    drawLine(Gold, polar(d1.x, d1.y, -3f, da), polar(d1.x, d1.y, 25f, da), 2f, StrokeCap.Round)
    drawCircle(Color.Black, 4.4f, d1); drawCircle(Gold, 4.4f, d1, style = Stroke(1.4f))
    // cyan sub dial
    val d2 = Offset(371f, 119f)
    drawCircle(Color(0xFF031014), 31f, d2)
    drawCircle(Color(0xFF3AD8E8), 31f, d2, style = Stroke(0.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.8f, 1.2f))))
    for (i in 0 until 12) {
        val p = polar(d2.x, d2.y, 24f, i * 30f - 90f)
        txt("%d".format(i * 5), p.x, p.y, 3.8f, Color(0xFF3AD8E8), f.sans, rot = i * 30f)
    }
    drawRect(Color(0xFF3AD8E8), Offset(367f, 105f), Size(8f, 7f), style = Stroke(0.8f))
    val sa = k.get(Calendar_S) * 6f - 90f
    drawLine(Gold, polar(d2.x, d2.y, -3f, sa), polar(d2.x, d2.y, 24f, sa), 2f, StrokeCap.Round)
    drawCircle(Color.Black, 4.2f, d2); drawCircle(Gold, 4.2f, d2, style = Stroke(1.4f))
    txt("00", 371f, 135f, 6.5f, Color.White, f.mich)
    // date window
    val dw = Offset(445f, 122f)
    drawCircle(Color(0xFF0C0C0C), 31f, dw); drawCircle(Color(0xFF2E2E2E), 31f, dw, style = Stroke(0.6f))
    val months = arrayOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
    val days = arrayOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
    txt("${k.get(Calendar_D)}", 445f, 104f, 8f, Color.White, f.mich)
    txt(months[k.get(Calendar_MO)], 445f, 121.5f, 12f, Color.White, f.mich)
    txt(days[k.get(Calendar_DW) - 1], 445f, 138f, 8f, Color.White, f.mich)
    // year
    drawRoundRect(Color(0xFF0C0C0C), Offset(381f, 158f), Size(54f, 19f), CornerRadius(2f))
    drawRoundRect(Color(0xFF666666), Offset(381f, 158f), Size(54f, 19f), CornerRadius(2f), style = Stroke(0.8f))
    txt("${k.get(Calendar_Y)}", 408f, 167.5f, 11f, Color.White, f.mich)
    // hands
    fun hand(deg: Float, len: Float, block: Float, tail: Float) {
        val tipP = polar(c.x, c.y, len, deg - 90f)
        val tailP = polar(c.x, c.y, -tail, deg - 90f)
        drawLine(Color(0xFF8E8E8E), tailP, tipP, 1.6f)
        val b0 = polar(c.x, c.y, len - block, deg - 90f)
        val na = Math.toRadians((deg).toDouble())
        val ox = (cos(na) * 4f).toFloat(); val oy = (sin(na) * 4f).toFloat()
        drawPath(Path().apply { moveTo(b0.x - ox, b0.y - oy); lineTo(tipP.x - ox, tipP.y - oy); lineTo(tipP.x + ox, tipP.y + oy); lineTo(b0.x + ox, b0.y + oy); close() }, Color.White)
        val t2 = polar(c.x, c.y, -tail, deg - 90f)
        val t3 = polar(c.x, c.y, -tail + 14f, deg - 90f)
        drawPath(Path().apply { moveTo(t2.x - ox, t2.y - oy); lineTo(t3.x - ox, t3.y - oy); lineTo(t3.x + ox, t3.y + oy); lineTo(t2.x + ox, t2.y + oy); close() }, Color.White)
    }
    val h = k.get(Calendar_HH) + k.get(Calendar_M) / 60f
    hand(h * 30f, 52f, 15f, 30f)
    hand((k.get(Calendar_M) + k.get(Calendar_S) / 60f) * 6f, 80f, 26f, 30f)
    val sd = k.get(Calendar_S) * 6f - 90f
    drawLine(Gold, polar(c.x, c.y, -12f, sd), polar(c.x, c.y, 80f, sd), 2.2f, StrokeCap.Round)
    drawCircle(Color.Black, 5f, c); drawCircle(Gold, 5f, c, style = Stroke(1.6f))
}

private fun DrawScope.miniGauge(cx: Float, cy: Float, label: String, frac: Float, f: Fonts, painter: androidx.compose.ui.graphics.painter.Painter, lowRed: Boolean = true) {
    val c = Offset(cx, cy)
    drawCircle(Color(0xFF060606), 24f, c)
    drawCircle(Brush.sweepGradient(listOf(Color(0xFFD0D0D0), Color(0xFF3A3A3A), Color(0xFFD0D0D0)), c), 24f, c, style = Stroke(1.4f))
    if (lowRed) drawArc(Color(0xFFE02020), 135f, 48f, false, Offset(cx - 19f, cy - 19f), Size(38f, 38f), style = Stroke(3.2f))
    for (i in 0..18) {
        val a = 135f + 270f * i / 18f
        drawLine(Color(0xFFBBBBBB), polar(cx, cy, 20f, a), polar(cx, cy, if (i % 3 == 0) 16.5f else 18f, a), 0.5f)
    }
    val p = Path().apply { addArc(androidx.compose.ui.geometry.Rect(cx - 17f, cy - 17f, cx + 17f, cy + 17f), 200f, 140f) }
    drawIntoCanvasText(label, p, f)
    val na = 135f + 270f * frac.coerceIn(0f, 1f)
    drawLine(Color.White, polar(cx, cy, -3f, na), polar(cx, cy, 17f, na), 1.6f, StrokeCap.Round)
    drawCircle(Color(0xFF111111), 4f, c); drawCircle(Color.White, 4f, c, style = Stroke(1f))
    icon(painter, cx, cy + 21f, 10f, Color(0xFF9A9A9A))
}

private val pathPaint = Paint(Paint.ANTI_ALIAS_FLAG)
private fun DrawScope.drawIntoCanvasText(s: String, path: Path, f: Fonts) {
    drawIntoCanvas { c ->
        pathPaint.typeface = f.sans; pathPaint.textSize = 3.1f; pathPaint.color = 0xFFA0A0A0.toInt(); pathPaint.textAlign = Paint.Align.CENTER
        c.nativeCanvas.drawTextOnPath(s, path.asAndroidPath(), 0f, 0f, pathPaint)
    }
}

internal const val Calendar_H = java.util.Calendar.HOUR_OF_DAY
internal const val Calendar_HH = java.util.Calendar.HOUR
internal const val Calendar_M = java.util.Calendar.MINUTE
internal const val Calendar_S = java.util.Calendar.SECOND
internal const val Calendar_D = java.util.Calendar.DAY_OF_MONTH
internal const val Calendar_MO = java.util.Calendar.MONTH
internal const val Calendar_DW = java.util.Calendar.DAY_OF_WEEK
internal const val Calendar_Y = java.util.Calendar.YEAR

fun hudHits(w: Float, a: DashActions): List<Pair<Rect, () -> Unit>> {
    val dx = (w - 505f) / 2f
    fun r(cx: Float, cy: Float, s: Float) = Rect(cx - s, cy - s, cx + s, cy + s)
    return listOf(
        r(4f + 4.5f, 64f, 14f).let { Rect(0f, 50f, 16f, 80f) } to a.volDown,
        Rect(w - 16f, 50f, w, 80f) to a.volUp,
        r(182f + dx, 275f, 11f) to { a.tab(Tab.Music) },
        r(211f + dx, 275f, 11f) to a.prev,
        r(253f + dx, 275f, 13f) to a.playPause,
        r(294f + dx, 275f, 11f) to a.next,
        r(325f + dx, 275f, 11f) to a.nextTheme,
        r(372f + 2 * dx, 275f, 12f) to { a.tab(Tab.Maps) },
        r(405f + 2 * dx, 275f, 12f) to { a.tab(Tab.Sound) },
        r(437f + 2 * dx, 275f, 12f) to { a.tab(Tab.Settings) },
        r(470f + 2 * dx, 275f, 12f) to { a.tab(Tab.Phone) },
        r(194f + dx, 23f, 12f) to { a.tab(Tab.Maps) },
        r(311f + dx, 23f, 12f) to { a.tab(Tab.Sound) }
    )
}

@Composable
fun HudScreen(st: DashState, act: DashActions, phase: MutableFloatState, modifier: Modifier = Modifier) {
    val f = rememberFonts()
    val ic = rememberIcons()
    val car = ImageBitmap.imageResource(R.drawable.car_dark)
    DesignCanvas(296f, modifier, hits = { w -> hudHits(w, act) }, content = { _, _ -> }) { w ->
        val dx = (w - 505f) / 2f
        drawRect(Color.Black, Offset.Zero, Size(w, 296f))
        val lvl = if (st.playing && st.spectrum.isNotEmpty()) (0.25f + 1.1f * st.spectrum.take(10).average().toFloat()).coerceIn(0f, 1f) else 1f
        // frame
        val p = Path().apply {
            moveTo(8f, 36f); quadraticBezierTo(8f, 17f, 24f, 17f)
            lineTo(150f, 17f); lineTo(150f + dx, 17f)
            cubicTo(168f + dx, 17f, 174f + dx, 44f, 192f + dx, 44f)
            lineTo(312f + dx, 44f)
            cubicTo(330f + dx, 44f, 336f + dx, 17f, 354f + dx, 17f)
            lineTo(354f + 2 * dx, 17f); lineTo(478f + 2 * dx, 17f)
            quadraticBezierTo(493f + 2 * dx, 17f, 493f + 2 * dx, 32f)
            lineTo(493f + 2 * dx, 270f)
            quadraticBezierTo(493f + 2 * dx, 287f, 478f + 2 * dx, 287f)
            lineTo(345f + 2 * dx, 287f); lineTo(345f + dx, 287f)
            cubicTo(337f + dx, 287f, 336f + dx, 263f, 322f + dx, 263f)
            lineTo(175f + dx, 263f)
            cubicTo(165f + dx, 263f, 160f + dx, 284f, 140f + dx, 284f)
            lineTo(140f, 284f); lineTo(22f, 284f)
            quadraticBezierTo(8f, 284f, 8f, 270f)
            close()
        }
        // RAM / GPS bars
        txt("RAM", 40f, 20f, 4.2f, Color(0xFFAAAAAA), f.sans)
        for (i in 0 until 12) {
            val on = i < ((1f - st.ramFrac) * 12).toInt().coerceAtLeast(1)
            drawRect(if (on) Color(0xFFFF9500) else Color(0xFF383838), Offset(49f + i * 8.25f, 16.5f), Size(7.2f, 5f))
        }
        translate(2 * dx, 0f) {
            for (i in 0 until 12) drawRect(if (i == 11) Color(0xFFFF2020) else Color(0xFF383838), Offset(355f + i * 8.3f, 16.5f), Size(7.2f, 5f))
            txt("GPS", 468f, 20f, 4.2f, Color(0xFFAAAAAA), f.sans)
        }
        metalPath(p)
        hudStrip(4f, 9f, true, lvl)
        translate(2 * dx, 0f) { hudStrip(491f, 9f, false, lvl) }
        hudGauge(st, f)
        translate(dx, 0f) {
            hudCenter(st, phase.floatValue, f, car)
            val k = cal(st.nowMs)
            val hh = if (k.get(Calendar_HH) == 0) 12 else k.get(Calendar_HH)
            txt("%02d:%02d".format(hh, k.get(Calendar_M)), 254f, 23f, 16f, Color.White, f.mich)
            val today = (k.get(Calendar_DW) + 5) % 7
            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEachIndexed { i, d ->
                val x = 210.2f + 14.4f * i
                if (i == today) drawRoundRect(Color(0xFFE8E8E8), Offset(x - 7.6f, 37.5f), Size(15.2f, 7f), CornerRadius(1f))
                txt(d, x, 41f, 5.2f, if (i == today) Color(0xFF1A1A1A) else Color(0xFF8E8E8E), f.sans)
            }
            icon(ic.map, 194f, 23f, 11f, Color(0xFFD0D0D0))
            icon(ic.signal, 311f, 23f, 10f, Color(0xFFD0D0D0))
            // bottom controls
            icon(ic.music, 182f, 275f, 13f, Color(0xFFCFCFCF))
            icon(ic.prev, 211f, 275f, 14f, Color(0xFFCFCFCF))
            icon(if (st.playing) ic.pause else ic.play, 253f, 275f, 23f, Color(0xFFE0E0E0))
            icon(ic.next, 294f, 275f, 14f, Color(0xFFCFCFCF))
            icon(ic.repeat, 325f, 275f, 13f, Color(0xFFCFCFCF))
        }
        translate(2 * dx, 0f) {
            hudClock(st, f)
            miniGauge(358f, 229f, "MEMORY - FREE", st.ramFrac, f, ic.chip)
            miniGauge(409f, 229f, "INTERNAL STORAGE", st.storageFrac, f, ic.disk)
            miniGauge(459f, 229f, "ANDROID VERSION", st.sdk / 36f, f, ic.android)
            icon(ic.camera, 372f, 275f, 16f, Color(0xFFD8D8D8))
            icon(ic.mic, 405f, 275f, 16f, Color(0xFFD8D8D8))
            icon(ic.gear, 437f, 275f, 16f, Color(0xFFD8D8D8))
            icon(ic.grid, 470f, 275f, 16f, Color(0xFFD8D8D8))
        }
    }
}
