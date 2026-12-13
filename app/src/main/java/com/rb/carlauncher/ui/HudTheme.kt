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

internal fun DrawScope.hudGauge(st: DashState, f: Fonts) {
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

internal const val Calendar_H = java.util.Calendar.HOUR_OF_DAY
internal const val Calendar_HH = java.util.Calendar.HOUR
internal const val Calendar_M = java.util.Calendar.MINUTE
internal const val Calendar_S = java.util.Calendar.SECOND
internal const val Calendar_D = java.util.Calendar.DAY_OF_MONTH
internal const val Calendar_MO = java.util.Calendar.MONTH
internal const val Calendar_DW = java.util.Calendar.DAY_OF_WEEK
internal const val Calendar_Y = java.util.Calendar.YEAR

