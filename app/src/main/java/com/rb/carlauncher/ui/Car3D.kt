package com.rb.carlauncher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** 0..1 loop that advances only while the car moves; drives road lines, tunnel and grid. */
@Composable
fun rememberRoadPhase(speed: Float): MutableFloatState {
    val sp = rememberUpdatedState(speed)
    val ph = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1e9f
            last = now
            ph.floatValue = (ph.floatValue + dt * (if (sp.value > 0.5f) 0.06f + sp.value * 0.02f else 0f)) % 1f
        }
    }
    return ph
}

private val BODY = listOf(0.10f to 0.44f, 0.90f to 0.44f, 0.97f to 0.60f, 0.96f to 0.86f, 0.80f to 0.93f, 0.20f to 0.93f, 0.04f to 0.86f, 0.03f to 0.60f)
private val CABIN = listOf(0.20f to 0.44f, 0.30f to 0.14f, 0.70f to 0.14f, 0.80f to 0.44f)
private val GLASS = listOf(0.25f to 0.42f, 0.33f to 0.19f, 0.67f to 0.19f, 0.75f to 0.42f)

private fun poly(pts: List<Pair<Float, Float>>, w: Float, h: Float) = Path().apply {
    moveTo(pts[0].first * w, pts[0].second * h)
    for (i in 1 until pts.size) lineTo(pts[i].first * w, pts[i].second * h)
    close()
}

/** Dark sports car seen from behind, with glass, shoulder highlights, red tail-light bar and glow. */
fun DrawScope.drawCar3D(w: Float, h: Float) {
    drawOval(Color.Black.copy(alpha = 0.55f), Offset(0f, h * 0.86f), Size(w, h * 0.14f))
    val wheel = Color(0xFF05060A)
    drawRoundRect(wheel, Offset(w * 0.01f, h * 0.62f), Size(w * 0.16f, h * 0.32f), CornerRadius(w * 0.03f))
    drawRoundRect(wheel, Offset(w * 0.83f, h * 0.62f), Size(w * 0.16f, h * 0.32f), CornerRadius(w * 0.03f))
    // cabin + rear glass
    drawPath(poly(CABIN, w, h), Brush.verticalGradient(listOf(Color(0xFF2A3350), Color(0xFF0B0F1E)), h * 0.14f, h * 0.44f))
    drawPath(
        poly(GLASS, w, h),
        Brush.linearGradient(listOf(Color(0xFF263A6A), Color(0xFF070B18)), Offset(w * 0.3f, h * 0.2f), Offset(w * 0.7f, h * 0.42f))
    )
    drawPath(poly(listOf(0.30f to 0.40f, 0.38f to 0.20f, 0.47f to 0.20f, 0.39f to 0.40f), w, h), Color.White.copy(alpha = 0.09f))
    drawLine(Color.White.copy(alpha = 0.45f), Offset(w * 0.30f, h * 0.14f), Offset(w * 0.70f, h * 0.14f), w * 0.006f)
    // body
    drawPath(poly(BODY, w, h), Brush.verticalGradient(listOf(Color(0xFF3C4359), Color(0xFF141826), Color(0xFF05060B)), h * 0.44f, h * 0.93f))
    drawPath(poly(BODY, w, h), Color.White.copy(alpha = 0.22f), style = Stroke(w * 0.006f))
    drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.11f, h * 0.445f), Offset(w * 0.89f, h * 0.445f), w * 0.007f)
    drawRoundRect(Color(0xFF0A0C14), Offset(w * 0.17f, h * 0.41f), Size(w * 0.66f, h * 0.045f), CornerRadius(w * 0.01f))
    // tail-light bar + glow
    drawRoundRect(Color(0xFFFF2D4D).copy(alpha = 0.28f), Offset(w * 0.04f, h * 0.47f), Size(w * 0.92f, h * 0.14f), CornerRadius(w * 0.05f))
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFFFF5A5A), Color(0xFFB0001E), Color(0xFFFF5A5A))),
        Offset(w * 0.07f, h * 0.52f), Size(w * 0.86f, h * 0.045f), CornerRadius(w * 0.02f)
    )
    drawRoundRect(Color(0xFFCCD3E6).copy(alpha = 0.85f), Offset(w * 0.40f, h * 0.66f), Size(w * 0.20f, h * 0.08f), CornerRadius(w * 0.01f))
    // diffuser + exhausts
    drawPath(poly(listOf(0.22f to 0.80f, 0.78f to 0.80f, 0.74f to 0.93f, 0.26f to 0.93f), w, h), Color(0xFF020308))
    for (i in 0..5) drawLine(Color(0xFF2A3042), Offset(w * (0.30f + 0.08f * i), h * 0.81f), Offset(w * (0.31f + 0.075f * i), h * 0.92f), w * 0.004f)
    for (x in listOf(0.27f, 0.73f)) {
        drawCircle(Color(0xFF9AA3B8), w * 0.035f, Offset(w * x, h * 0.85f), style = Stroke(w * 0.008f))
        drawCircle(Color.Black, w * 0.028f, Offset(w * x, h * 0.85f))
    }
}

/** Same car as a glowing blue wire-frame (holographic theme). */
fun DrawScope.drawCarWire(w: Float, h: Float, color: Color) {
    for ((sw, a) in listOf(w * 0.018f to 0.18f, w * 0.006f to 1f)) {
        val st = Stroke(sw)
        val c = color.copy(alpha = a)
        drawPath(poly(BODY, w, h), c, style = st)
        drawPath(poly(CABIN, w, h), c, style = st)
        drawPath(poly(GLASS, w, h), c, style = st)
        drawRoundRect(c, Offset(w * 0.40f, h * 0.66f), Size(w * 0.20f, h * 0.08f), CornerRadius(w * 0.01f), style = st)
        drawRoundRect(c, Offset(w * 0.01f, h * 0.62f), Size(w * 0.16f, h * 0.32f), CornerRadius(w * 0.03f), style = st)
        drawRoundRect(c, Offset(w * 0.83f, h * 0.62f), Size(w * 0.16f, h * 0.32f), CornerRadius(w * 0.03f), style = st)
        for (x in listOf(0.17f, 0.83f)) drawCircle(c, w * 0.06f, Offset(w * x, h * 0.55f), style = st)
        drawLine(c, Offset(w * 0.22f, h * 0.80f), Offset(w * 0.78f, h * 0.80f), sw)
    }
}

/** Perspective road with lane dashes that scroll with [phase]. */
fun DrawScope.drawRoad(cx: Float, yTop: Float, yBot: Float, halfTop: Float, halfBot: Float, phase: Float, edge: Color) {
    val road = Path().apply {
        moveTo(cx - halfTop, yTop); lineTo(cx + halfTop, yTop); lineTo(cx + halfBot, yBot); lineTo(cx - halfBot, yBot); close()
    }
    drawPath(road, Brush.verticalGradient(listOf(Color(0xFF060A1E), Color(0xFF111A44)), yTop, yBot))
    drawLine(edge.copy(alpha = 0.85f), Offset(cx - halfTop, yTop), Offset(cx - halfBot, yBot), 3f)
    drawLine(edge.copy(alpha = 0.85f), Offset(cx + halfTop, yTop), Offset(cx + halfBot, yBot), 3f)
    val n = 9
    for (i in 0 until n) {
        val t0 = ((i + phase) / n).let { it * it }
        val t1 = (((i + phase + 0.5f) / n).let { it * it }).coerceAtMost(1f)
        if (t0 >= 1f) continue
        val y0 = yTop + (yBot - yTop) * t0
        val y1 = yTop + (yBot - yTop) * t1
        val w0 = (halfTop + (halfBot - halfTop) * t0) * 0.05f
        val w1 = (halfTop + (halfBot - halfTop) * t1) * 0.05f
        drawPath(
            Path().apply { moveTo(cx - w0, y0); lineTo(cx + w0, y0); lineTo(cx + w1, y1); lineTo(cx - w1, y1); close() },
            Color.White.copy(alpha = 0.9f)
        )
    }
}
