package com.rb.carlauncher.ui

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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.imageResource
import com.rb.carlauncher.R
import com.rb.carlauncher.Tab
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val Cy = Color(0xFF22D3FF)
private val Bl = Color(0xFF1B6BFF)
private val Ye = Color(0xFFFFC21A)

private fun DrawScope.hexa(cx: Float, cy: Float, r: Float, col: Color, fill: Boolean = false) {
    val p = Path()
    for (i in 0 until 6) {
        val q = polar(cx, cy, r, 60f * i)
        if (i == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y)
    }
    p.close()
    if (fill) drawPath(p, col.copy(alpha = 0.35f))
    drawPath(p, col, style = Stroke(0.8f))
}

private fun DrawScope.cluster(st: DashState, f: Fonts, phase: Float, left: Boolean, car: ImageBitmap) {
    // drawn for the left cluster; right cluster mirrors via scale(-1)
    // small widgets
    drawRect(Cy.copy(alpha = 0.7f), Offset(22f, 76f), Size(20f, 5f), style = Stroke(0.7f))
    drawRect(Cy, Offset(23f, 77f), Size(9f, 3f))
    drawRect(Cy.copy(alpha = 0.7f), Offset(46f, 76f), Size(20f, 5f), style = Stroke(0.7f))
    drawRect(Cy, Offset(47f, 77f), Size(15f, 3f))
    for ((i, fr) in listOf(0.9f, 0.6f, 0.75f, 0.4f).withIndex()) {
        val c = Offset(80f + i * 15f, 90f)
        drawCircle(Cy.copy(alpha = 0.25f), 5.5f, c, style = Stroke(1.4f))
        drawArc(if (i == 3) Ye else Cy, -90f, 360f * fr, false, Offset(c.x - 5.5f, c.y - 5.5f), Size(11f, 11f), style = Stroke(1.4f))
    }
    // bar chart
    val bars = floatArrayOf(0.5f, 0.8f, 0.35f, 1f, 0.6f, 0.75f, 0.45f)
    for (i in bars.indices) {
        val lv = if (st.spectrum.isNotEmpty()) 0.4f + 0.6f * st.spectrum[(i * 3) % st.spectrum.size] else bars[i]
        val h = 17f * lv
        drawRect(Cy, Offset(27f + i * 4.8f, 117f - h), Size(3.2f, h))
    }
    drawLine(Cy.copy(alpha = 0.6f), Offset(25f, 118f), Offset(62f, 118f), 0.6f)
    // sine wave
    val sw = Path()
    for (i in 0..60) {
        val x = 70f + i * 0.9f
        val y = 108f + 8f * sin(i * 0.28f + phase * 6.28f)
        if (i == 0) sw.moveTo(x, y) else sw.lineTo(x, y)
    }
    drawPath(sw, Ye, style = Stroke(1.2f))
    // yellow guide lines
    drawLine(Ye, Offset(22f, 129f), Offset(150f, 129f), 1f); drawCircle(Ye, 2f, Offset(22f, 129f)); drawCircle(Ye, 2f, Offset(150f, 129f))
    drawLine(Ye, Offset(30f, 184f), Offset(150f, 184f), 1f); drawCircle(Ye, 2f, Offset(30f, 184f))
    // hexagons
    hexa(35f, 142f, 6f, Cy, true); hexa(30f, 153f, 6f, Cy); hexa(35f, 163f, 6f, Cy, true)
    // partial rings + dot matrix
    drawArc(Cy, 200f, 240f, false, Offset(62f, 135f), Size(28f, 28f), style = Stroke(1.2f))
    drawArc(Bl, 20f, 200f, false, Offset(66f, 139f), Size(20f, 20f), style = Stroke(1.2f))
    for (r in 0 until 4) for (c in 0 until 6) drawCircle(Cy.copy(alpha = if ((r + c) % 3 == 0) 0.9f else 0.35f), 0.9f, Offset(100f + c * 4.5f, 140f + r * 4.5f))
    drawRect(Cy, Offset(100f, 160f), Size(26f, 4f), style = Stroke(0.7f)); drawRect(Cy, Offset(101f, 161f), Size(14f, 2f))
    drawRect(Cy, Offset(100f, 168f), Size(26f, 4f), style = Stroke(0.7f)); drawRect(Cy, Offset(101f, 169f), Size(20f, 2f))
    val tri = Path().apply { moveTo(135f, 170f); lineTo(143f, 170f); lineTo(139f, 163f); close() }
    drawPath(tri, Ye, style = Stroke(0.9f))
    // circular street map
    val m = Offset(73f, 237f)
    drawCircle(Color(0xFF031428), 42f, m)
    clipPath(Path().apply { addOval(androidx.compose.ui.geometry.Rect(m.x - 41f, m.y - 41f, m.x + 41f, m.y + 41f)) }) {
        for (i in -5..5) {
            drawLine(Bl.copy(alpha = 0.55f), Offset(m.x - 45f, m.y + i * 9f), Offset(m.x + 45f, m.y + i * 9f + 7f), 0.8f)
            drawLine(Bl.copy(alpha = 0.55f), Offset(m.x + i * 9f, m.y - 45f), Offset(m.x + i * 9f - 6f, m.y + 45f), 0.8f)
        }
        drawLine(Cy, Offset(m.x - 40f, m.y + 14f), Offset(m.x + 40f, m.y - 16f), 2f)
        drawLine(Cy.copy(alpha = 0.7f), Offset(m.x - 8f, m.y - 40f), Offset(m.x + 12f, m.y + 40f), 1.4f)
    }
    drawCircle(Ye, 42f, m, style = Stroke(1.8f))
    drawCircle(Ye.copy(alpha = 0.35f), 46f, m, style = Stroke(0.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 3f))))
    drawCircle(Cy, 3.2f, Offset(m.x, m.y - 6f)); drawLine(Cy, Offset(m.x, m.y - 6f), Offset(m.x, m.y + 4f), 1.4f)
    drawCircle(Cy, 1.6f, Offset(m.x, m.y + 6f))
    drawLine(Cy.copy(alpha = 0.7f), Offset(m.x + 42f, m.y), Offset(120f, 237f), 0.7f); drawCircle(Cy, 1.6f, Offset(120f, 237f))
}

private fun DrawScope.holoRight(st: DashState, f: Fonts, phase: Float, w: Float) {
    // horizon grid icon
    drawArc(Cy, 180f, 180f, false, Offset(508f, 62f), Size(47f, 47f), style = Stroke(1f))
    for (i in 0..5) drawLine(Cy.copy(alpha = 0.7f), Offset(531.5f, 85f), polar(531.5f, 85f, 23f, 180f + 36f * i), 0.5f)
    drawLine(Cy, Offset(508f, 85f), Offset(555f, 85f), 0.8f)
    // bars + rings
    for (i in 0 until 4) drawRect(Cy.copy(alpha = 0.5f + 0.1f * i), Offset(450f + i * 7f, 108f - 4f * i), Size(4.5f, 4f * i + 6f))
    drawCircle(Cy, 5.5f, Offset(485f, 98f), style = Stroke(1.4f)); drawCircle(Bl, 3f, Offset(485f, 98f))
    drawArc(Ye, 200f, 220f, false, Offset(496f, 90f), Size(28f, 28f), style = Stroke(1.2f))
    // d-pad ring
    val d = Offset(513f, 150f)
    drawCircle(Cy, 14f, d, style = Stroke(1.2f)); drawCircle(Cy.copy(alpha = 0.5f), 9f, d, style = Stroke(0.8f))
    for (a in listOf(0f, 90f, 180f, 270f)) {
        val t = polar(d.x, d.y, 11.5f, a)
        drawCircle(Cy, 1.6f, t)
    }
    drawCircle(Cy, 2.4f, d)
    hexa(545f, 145f, 6f, Cy, true); hexa(552f, 155f, 6f, Cy); hexa(547f, 165f, 6f, Cy, true)
    for (i in 0 until 5) drawRect(Cy.copy(alpha = 0.4f + 0.12f * i), Offset(458f + i * 7f, 160f), Size(5f, 9f - i))
    drawLine(Ye, Offset(440f, 129f), Offset(568f, 129f), 1f); drawCircle(Ye, 2f, Offset(568f, 129f)); drawCircle(Ye, 2f, Offset(440f, 129f))
    drawLine(Ye, Offset(440f, 184f), Offset(560f, 184f), 1f); drawCircle(Ye, 2f, Offset(560f, 184f))
    // top-view car with concentric rings
    val c = Offset(513f, 238f)
    for ((i, r) in listOf(20f, 29f, 42f).withIndex()) {
        drawArc(Ye.copy(alpha = 1f - 0.2f * i), 140f + i * 25f, 250f - i * 30f, false, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r), style = Stroke(1.4f - 0.2f * i))
    }
    val body = Path().apply {
        moveTo(c.x, c.y - 17f); cubicTo(c.x + 8f, c.y - 16f, c.x + 9f, c.y - 8f, c.x + 9f, c.y); cubicTo(c.x + 9.5f, c.y + 10f, c.x + 8f, c.y + 16f, c.x, c.y + 17f)
        cubicTo(c.x - 8f, c.y + 16f, c.x - 9.5f, c.y + 10f, c.x - 9f, c.y); cubicTo(c.x - 9f, c.y - 8f, c.x - 8f, c.y - 16f, c.x, c.y - 17f); close()
    }
    drawPath(body, Cy.copy(alpha = 0.18f)); drawPath(body, Cy, style = Stroke(1f))
    drawRect(Cy, Offset(c.x - 5f, c.y - 8f), Size(10f, 8f), style = Stroke(0.8f))
    drawLine(Cy, Offset(c.x - 5f, c.y + 5f), Offset(c.x + 5f, c.y + 5f), 0.8f)
    for ((x, y) in listOf(-9.5f to -10f, 9.5f to -10f, -9.5f to 10f, 9.5f to 10f)) drawRect(Cy, Offset(c.x + x - 1.5f, c.y + y - 3f), Size(3f, 6f))
    drawLine(Cy.copy(alpha = 0.7f), Offset(c.x - 42f, c.y), Offset(440f, 237f), 0.7f)
}

private fun DrawScope.holoCenter(st: DashState, f: Fonts, phase: Float, car: ImageBitmap) {
    val cx = 294.5f
    // perspective floor grid clipped to the arc window
    val win = Path().apply {
        moveTo(203f, 70f); cubicTo(150f, 100f, 122f, 135f, 128f, 173f); cubicTo(132f, 215f, 160f, 245f, 203f, 268f)
        lineTo(386f, 268f); cubicTo(430f, 245f, 458f, 215f, 462f, 173f); cubicTo(468f, 135f, 440f, 100f, 386f, 70f); close()
    }
    clipPath(win) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF05163A), Color(0xFF0A2F7A), Color(0xFF0A44B8)), 70f, 268f), Offset(100f, 70f), Size(400f, 200f))
        val hy = 112f
        for (i in -14..14) drawLine(Cy.copy(alpha = 0.55f), Offset(cx + i * 4f, hy), Offset(cx + i * 40f, 268f), 0.7f)
        for (i in 0 until 9) {
            val u = (i + phase) / 9f
            val y = hy + (268f - hy) * Math.pow(u.toDouble(), 2.0).toFloat()
            drawLine(Cy.copy(alpha = 0.2f + 0.6f * u), Offset(100f, y), Offset(500f, y), 0.5f + 1.1f * u)
        }
        drawRect(Brush.verticalGradient(listOf(Color(0xFF05163A), Color.Transparent), 70f, 125f), Offset(100f, 70f), Size(400f, 55f))
    }
    // bracket arcs
    fun arc(l: Float, t: Float, r: Float, b: Float, col: Color, sw: Float, a: Float, sweep: Float) =
        drawArc(col, a, sweep, false, Offset(l, t), Size(r - l, b - t), style = Stroke(sw, cap = StrokeCap.Butt))
    arc(60f, 60f, 190f, 285f, Cy, 2f, 120f, 120f)
    arc(70f, 62f, 205f, 283f, Bl.copy(alpha = 0.8f), 1f, 120f, 120f)
    val mp = Path().apply { moveTo(203f, 70f); cubicTo(150f, 100f, 122f, 135f, 128f, 173f); cubicTo(132f, 215f, 160f, 245f, 203f, 268f) }
    drawPath(mp, Cy, style = Stroke(2f))
    val mp2 = Path().apply { moveTo(198f, 78f); cubicTo(158f, 104f, 136f, 138f, 140f, 173f); cubicTo(144f, 210f, 166f, 238f, 198f, 258f) }
    drawPath(mp2, Bl, style = Stroke(1f))
    // mirror for the right side
    scale(-1f, 1f, Offset(cx, 0f)) { drawPath(mp, Cy, style = Stroke(2f)); drawPath(mp2, Bl, style = Stroke(1f)) }
    for (side in listOf(1f, -1f)) scale(side, 1f, Offset(cx, 0f)) {
        // yellow thick bracket arcs
        val y1 = Path().apply { moveTo(148f, 95f); cubicTo(158f, 78f, 178f, 70f, 196f, 66f) }
        val y2 = Path().apply { moveTo(112f, 150f); cubicTo(109f, 165f, 109f, 178f, 112f, 193f) }
        val y3 = Path().apply { moveTo(149f, 248f); cubicTo(160f, 262f, 178f, 270f, 196f, 275f) }
        drawPath(y1, Ye, style = Stroke(3.4f)); drawPath(y2, Ye, style = Stroke(3.4f)); drawPath(y3, Ye, style = Stroke(3.4f))
        drawLine(Cy, Offset(203f, 62f), Offset(214f, 62f), 1.4f); drawLine(Cy, Offset(203f, 276f), Offset(214f, 276f), 1.4f)
    }
    // mini gauges (compass, half gauge, circle)
    val k = Offset(195f, 96f)
    drawCircle(Cy, 8f, k, style = Stroke(1f))
    rotate(-st.bearing, k) { drawLine(Ye, k, Offset(k.x, k.y - 7f), 1.2f); drawLine(Cy, k, Offset(k.x, k.y + 7f), 1.2f) }
    drawArc(Cy, 180f, 180f, false, Offset(164f, 105f), Size(16f, 16f), style = Stroke(1.2f))
    drawCircle(Cy, 4f, Offset(155f, 135f), style = Stroke(1f))
    // radar
    val r = Offset(cx, 57f)
    drawCircle(Color(0xFF031A3A), 31.5f, r)
    drawCircle(Cy, 31.5f, r, style = Stroke(1.4f)); drawCircle(Cy.copy(alpha = 0.6f), 20f, r, style = Stroke(0.7f)); drawCircle(Cy.copy(alpha = 0.6f), 9f, r, style = Stroke(0.7f))
    for (a in listOf(45f, 135f)) { drawLine(Cy.copy(alpha = 0.7f), polar(r.x, r.y, 31f, a), polar(r.x, r.y, 31f, a + 180f), 0.7f) }
    drawLine(Cy.copy(alpha = 0.5f), Offset(r.x - 31f, r.y), Offset(r.x + 31f, r.y), 0.5f); drawLine(Cy.copy(alpha = 0.5f), Offset(r.x, r.y - 31f), Offset(r.x, r.y + 31f), 0.5f)
    val sweep = phase * 360f
    drawArc(Brush.sweepGradient(listOf(Color.Transparent, Cy.copy(alpha = 0.55f)), r), sweep - 50f, 50f, true, Offset(r.x - 31f, r.y - 31f), Size(62f, 62f))
    drawCircle(Color.White, 2f, polar(r.x, r.y, 15f, 300f + sweep * 0.2f)); drawCircle(Color.White, 1.4f, r)
    drawArc(Ye, 200f, 140f, false, Offset(r.x - 36f, r.y - 36f), Size(72f, 72f), style = Stroke(1.2f))
    drawCircle(Ye, 1.8f, polar(r.x, r.y, 36f, 200f)); drawCircle(Ye, 1.8f, polar(r.x, r.y, 36f, 340f))
    // speed readout under radar
    txt("${st.speed.toInt()}", cx, 105f, 14f, Color.White, f.mich)
    txt("KM/H", cx, 116f, 4.6f, Cy, f.sans)
    // warning triangle + car sprite
    val wt = Path().apply { moveTo(cx, 118f); lineTo(cx + 7f, 131f); lineTo(cx - 7f, 131f); close() }
    drawPath(wt, Ye.copy(alpha = 0.25f)); drawPath(wt, Ye, style = Stroke(1.4f))
    drawLine(Ye, Offset(cx, 122f), Offset(cx, 127f), 1.2f); drawCircle(Ye, 0.8f, Offset(cx, 129.2f))
    val bob = if (st.speed > 1f) sin(phase * 12.56f) * 0.5f else 0f
    translate(240f, 143f + bob) { scale(108f / car.width, 108f / car.width, Offset.Zero) { drawImage(car, filterQuality = FilterQuality.High) } }
    drawOval(Brush.radialGradient(listOf(Cy.copy(alpha = 0.5f), Color.Transparent), Offset(cx, 240f), 60f), Offset(cx - 60f, 232f), Size(120f, 16f))
}

fun holoHits(w: Float, a: DashActions): List<Pair<Rect, () -> Unit>> {
    fun r(cx: Float, cy: Float, s: Float) = Rect(cx - s, cy - s, cx + s, cy + s)
    val dx = (w - 590f) / 2f
    return listOf(
        r(73f, 237f, 42f) to { a.tab(Tab.Maps) }, r(513f + 2 * dx, 238f, 42f) to { a.tab(Tab.Settings) },
        r(294.5f + dx, 57f, 34f) to a.nextTheme, r(513f + 2 * dx, 150f, 16f) to { a.tab(Tab.Phone) },
        r(30f, 100f, 40f) to { a.tab(Tab.Music) }, r(560f + 2 * dx, 100f, 40f) to { a.tab(Tab.Sound) },
        r(294.5f + dx - 60f, 300f, 14f) to a.prev, r(294.5f + dx, 300f, 16f) to a.playPause, r(294.5f + dx + 60f, 300f, 14f) to a.next,
        Rect(0f, 190f, 20f, 210f) to a.volDown, Rect(w - 20f, 190f, w, 210f) to a.volUp
    )
}

@Composable
fun HoloScreen(st: DashState, act: DashActions, phase: MutableFloatState, modifier: Modifier = Modifier) {
    val f = rememberFonts()
    val ic = rememberIcons()
    val car = ImageBitmap.imageResource(R.drawable.car_holo)
    DesignCanvas(323f, modifier, hits = { w -> holoHits(w, act) }, content = { _, _ -> }) { w ->
        val dx = (w - 590f) / 2f
        drawRect(Brush.verticalGradient(listOf(Color(0xFF020B22), Color(0xFF031638), Color(0xFF020B22))), Offset.Zero, Size(w, 323f))
        drawRect(Brush.radialGradient(listOf(Color(0xFF0A3C9A).copy(alpha = 0.5f), Color.Transparent), Offset(w / 2, 170f), 260f), Offset.Zero, Size(w, 323f))
        translate(dx, 0f) { holoCenter(st, f, phase.floatValue, car) }
        cluster(st, f, phase.floatValue, true, car)
        translate(2 * dx, 0f) { holoRight(st, f, phase.floatValue, w) }
        // transport row under the car
        val cx = 294.5f + dx
        icon(ic.prev, cx - 60f, 300f, 14f, Cy.copy(alpha = 0.8f))
        icon(if (st.playing) ic.pause else ic.play, cx, 300f, 20f, Cy)
        icon(ic.next, cx + 60f, 300f, 14f, Cy.copy(alpha = 0.8f))
        val k = cal(st.nowMs)
        val hh = if (k.get(Calendar_HH) == 0) 12 else k.get(Calendar_HH)
        txt("%02d:%02d".format(hh, k.get(Calendar_M)), cx, 24f, 12f, Cy, f.mich)
    }
}
