package com.rb.carlauncher.ui

import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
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

private val TOP = TSpec(47.6f, 842f, 67.5f, 0.84f, 0xFFF6F8F8, 1.3f)
private val SPEED = TSpec(80.6f, 837.5f, 231.5f, 0.885f, 0xFFF8F9F9, 1.6f)
private val ROAD = TSpec(32.6f, 838.5f, 304.5f, 1.053f, 0xFFF9FAFB)
private val NAV = TSpec(21.6f, 839.5f, 337.5f, 0.962f, 0xFFF5F9FB)
private val DAY = TSpec(18.6f, 0f, 101.5f, 0.877f, 0xFFE1E9EF)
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

private class TFonts(val mich: Typeface, val exoB: Typeface, val exo: Typeface, val robM: Typeface, val robB: Typeface)

@Composable
fun TunnelScreen(st: DashState, act: DashActions, phase: MutableFloatState, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val tf = remember {
        fun f(id: Int) = ResourcesCompat.getFont(ctx, id) ?: Typeface.DEFAULT
        TFonts(f(R.font.michroma), f(R.font.exo_bold_italic), f(R.font.exo_italic), f(R.font.roboto_medium), f(R.font.roboto_bold))
    }
    val bg = ImageBitmap.imageResource(R.drawable.tunnel_bg)
    val car = ImageBitmap.imageResource(R.drawable.car_tunnel)
    DesignCanvas(941f, modifier, hits = { w -> tunnelHits(w, act) }, content = { _, _ -> }) { w ->
        val dx = (w - 1672f) / 2f
        drawRect(Color.Black, Offset.Zero, Size(w, 941f))
        val k = cal(st.nowMs)
        translate(dx, 0f) {
            fun pic() = drawImage(bg, IntOffset.Zero, IntSize(bg.width, bg.height), IntOffset.Zero, IntSize(1672, 941), filterQuality = FilterQuality.High)
            pic()
            // driving: the tunnel flows toward the camera (seamless 2x zoom loop); at rest it is the picture itself
            if (st.speed > 1f) {
                val p = phase.floatValue
                val road = Path().apply { moveTo(560f, 420f); lineTo(1120f, 420f); lineTo(1265f, 815f); lineTo(430f, 815f); close() }
                val vp = Offset(838f, 548f)
                clipPath(road) {
                    scale(2f.pow(p), 2f.pow(p), vp) { pic() }
                    val z = 2f.pow(p - 1f)
                    scale(z, z, vp) { drawImage(bg, IntOffset.Zero, IntSize(bg.width, bg.height), IntOffset.Zero, IntSize(1672, 941), alpha = p, filterQuality = FilterQuality.High) }
                }
            }
            val bob = if (st.speed > 1f) sin(phase.floatValue * 40f) * 0.8f else 0f
            drawImage(car, IntOffset.Zero, IntSize(car.width, car.height), IntOffset(680, (535 + bob).toInt()), IntSize(315, 180), filterQuality = FilterQuality.High)

            // top clock + weekdays
            val h12 = if (k.get(Calendar_HH) == 0) 12 else k.get(Calendar_HH)
            t("%02d:%02d".format(h12, k.get(Calendar_M)), TOP, tf.mich)
            val xs = floatArrayOf(684f, 735f, 784.5f, 835f, 883f, 929.5f, 981.5f)
            val today = (k.get(Calendar_DW) + 5) % 7
            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEachIndexed { i, d ->
                if (i == today) drawRoundRect(Color(0xFFF0F5FC), Offset(xs[i] - 24.5f, 84f), Size(49f, 21f), CornerRadius(4f))
                t(d, DAY, tf.robM, xs[i], color = if (i == today) 0xFF0A1630 else DAY.color)
            }
            // centre readout
            t("${st.speed.toInt()}", SPEED, tf.mich)
            t(st.road.ifBlank { "Unknown road" }, ROAD, tf.robB)
            t(st.addr.ifBlank { "Navigation" }, NAV, tf.robM)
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
            // round gauges (phone values; the car's own sensors are not readable)
            t("${st.batteryPct}%", GVAL, tf.robM, 1300f)
            t(if (st.batteryTemp.isNaN()) "--°C" else "${Math.round(st.batteryTemp)}°C", GVAL, tf.robM, 1433f)
            t("${(st.storageFrac * 100).toInt()}%", GVAL, tf.robM, 1565f)
        }
    }
}

fun tunnelHits(w: Float, a: DashActions): List<Pair<Rect, () -> Unit>> {
    val dx = (w - 1672f) / 2f
    fun r(cx: Float, cy: Float, s: Float) = Rect(cx + dx - s, cy - s, cx + dx + s, cy + s)
    return listOf(
        r(115f, 60f, 45f) to a.volDown, r(195f, 60f, 35f) to a.volDown,
        r(1475f, 60f, 40f) to a.volUp, r(1555f, 60f, 40f) to a.volUp,
        r(671f, 52f, 38f) to { a.tab(Tab.Maps) }, r(1005f, 52f, 38f) to { a.tab(Tab.Sound) },
        r(593f, 858f, 40f) to { a.tab(Tab.Music) }, r(700f, 858f, 40f) to a.prev,
        r(836f, 858f, 50f) to a.playPause, r(972f, 858f, 40f) to a.next, r(1080f, 858f, 40f) to a.nextTheme,
        r(1302f, 858f, 40f) to { a.tab(Tab.Maps) }, r(1402f, 858f, 40f) to { a.tab(Tab.Sound) },
        r(1491f, 858f, 40f) to { a.tab(Tab.Settings) }, r(1581f, 858f, 40f) to { a.tab(Tab.Phone) }
    )
}
