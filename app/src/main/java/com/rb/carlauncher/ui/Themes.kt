package com.rb.carlauncher.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rb.carlauncher.CarViewModel
import com.rb.carlauncher.ThemeMode
import com.rb.carlauncher.arrowAngle
import com.rb.carlauncher.formatDist
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val Steel = Color(0xFFB8C4E0)
private val Amber = Color(0xFFFFC21A)
private val NeedleRed = Color(0xFFE5202E)

@Composable
fun ThemedHome(vm: CarViewModel) {
    when (vm.theme) {
        ThemeMode.Hud -> HudHome(vm)
        ThemeMode.Race -> RaceHome(vm)
        ThemeMode.Holo -> HoloHome(vm)
        else -> GalaxyHome(vm)
    }
}

// ---------------------------------------------------------------------------------------------
// shared widgets
// ---------------------------------------------------------------------------------------------
/** Segmented colour bars (green -> yellow -> red) driven by the sound spectrum. */
@Composable
fun EqBars(vm: CarViewModel, modifier: Modifier = Modifier, n: Int = 10, seg: Int = 14) {
    val bars = vm.spectrum
    Canvas(modifier) {
        val gap = size.width * 0.02f
        val bw = (size.width - gap * (n - 1)) / n
        val sh = size.height / seg
        for (i in 0 until n) {
            val v = if (bars.isEmpty()) 0f else bars[(i * (bars.size - 1) / maxOf(1, n - 1)).coerceIn(0, bars.size - 1)].coerceIn(0f, 1f)
            val lit = (v * seg).roundToInt()
            for (s in 0 until seg) {
                val f = s / (seg - 1f)
                val c = when {
                    f < 0.5f -> Color(0xFF29D940)
                    f < 0.8f -> Color(0xFFFFD21F)
                    else -> Color(0xFFFF3B2F)
                }
                drawRect(c.copy(alpha = if (s < lit) 1f else 0.16f), Offset(i * (bw + gap), size.height - (s + 1) * sh + sh * 0.12f), Size(bw, sh * 0.76f))
            }
        }
    }
}

@Composable
fun WeekdayStrip(modifier: Modifier = Modifier) {
    val idx = remember { (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7 } // Mon = 0
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(du(1.2f))) {
        listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEachIndexed { i, d ->
            Text(d, color = if (i == idx) Color.White else Color(0xFF7C869C), fontSize = su(2.1f), fontWeight = if (i == idx) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

/** Analog speed dial with ticks, numbers and a red needle. */
@Composable
fun SpeedDial(
    speed: Float, modifier: Modifier = Modifier, max: Int = 200, step: Int = 20,
    arcColor: Color? = null, bearing: Float? = null
) {
    val shown by animateFloatAsState(speed.coerceIn(0f, max.toFloat()), tween(160), label = "dial")
    Canvas(modifier) {
        val r = minOf(size.width, size.height) / 2f * 0.96f
        val c = Offset(size.width / 2f, size.height / 2f)
        val start = 135f
        val sweep = 270f
        drawCircle(Brush.radialGradient(listOf(Color(0xFF1B2030), Color(0xFF04060B)), c, r), r, c)
        drawCircle(
            Brush.sweepGradient(listOf(Color(0xFF8B93A6), Color(0xFF2A2F3C), Color(0xFFB9C2D6), Color(0xFF2A2F3C), Color(0xFF8B93A6)), c),
            r, c, style = Stroke(r * 0.05f)
        )
        if (arcColor != null) {
            drawArc(arcColor.copy(alpha = 0.18f), start, sweep, false, Offset(c.x - r * 0.9f, c.y - r * 0.9f), Size(r * 1.8f, r * 1.8f), style = Stroke(r * 0.05f))
            drawArc(arcColor, start, sweep * shown / max, false, Offset(c.x - r * 0.9f, c.y - r * 0.9f), Size(r * 1.8f, r * 1.8f), style = Stroke(r * 0.05f, cap = StrokeCap.Round))
        }
        val count = max / (step / 2)
        for (i in 0..count) {
            val a = Math.toRadians((start + sweep * i / count).toDouble())
            val major = i % 2 == 0
            val r1 = r * 0.84f
            val r2 = r1 - r * (if (major) 0.09f else 0.05f)
            drawLine(
                if (major) Color.White else Color(0xFF8A93A8),
                Offset(c.x + r1 * cos(a).toFloat(), c.y + r1 * sin(a).toFloat()),
                Offset(c.x + r2 * cos(a).toFloat(), c.y + r2 * sin(a).toFloat()),
                if (major) r * 0.018f else r * 0.01f
            )
        }
        val paint = Paint().apply {
            isAntiAlias = true; color = android.graphics.Color.WHITE; textAlign = Paint.Align.CENTER
            textSize = r * 0.095f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        drawIntoCanvas { cv ->
            for (v in 0..max step step) {
                val a = Math.toRadians((start + sweep * v / max).toDouble())
                cv.nativeCanvas.drawText(v.toString(), c.x + r * 0.64f * cos(a).toFloat(), c.y + r * 0.64f * sin(a).toFloat() + paint.textSize * 0.35f, paint)
            }
        }
        if (bearing != null) {
            val cc = Offset(c.x, c.y + r * 0.40f)
            val cr = r * 0.2f
            drawCircle(Color(0xFF0B0E16), cr, cc)
            drawCircle(Color(0xFF5A6480), cr, cc, style = Stroke(r * 0.012f))
            val ba = Math.toRadians((-bearing - 90.0))
            drawCircle(NeedleRed, r * 0.025f, Offset(cc.x + cr * 0.75f * cos(ba).toFloat(), cc.y + cr * 0.75f * sin(ba).toFloat()))
            drawLine(Color.White, cc, Offset(cc.x + cr * 0.6f * cos(ba).toFloat(), cc.y + cr * 0.6f * sin(ba).toFloat()), r * 0.012f)
        }
        // needle
        val na = Math.toRadians((start + sweep * shown / max).toDouble())
        val dx = cos(na).toFloat()
        val dy = sin(na).toFloat()
        drawLine(NeedleRed.copy(alpha = 0.35f), Offset(c.x - dx * r * 0.14f, c.y - dy * r * 0.14f), Offset(c.x + dx * r * 0.80f, c.y + dy * r * 0.80f), r * 0.07f, StrokeCap.Round)
        drawLine(NeedleRed, Offset(c.x - dx * r * 0.14f, c.y - dy * r * 0.14f), Offset(c.x + dx * r * 0.80f, c.y + dy * r * 0.80f), r * 0.032f, StrokeCap.Round)
        drawCircle(Color(0xFFDDE3F2), r * 0.07f, c)
        drawCircle(Color(0xFF111522), r * 0.04f, c)
    }
}

/** Real-time analog clock with date window (day, month, weekday, year). */
@Composable
fun ClockDial(modifier: Modifier = Modifier) {
    val now by produceState(Calendar.getInstance()) {
        while (true) {
            value = Calendar.getInstance()
            delay(1000)
        }
    }
    Canvas(modifier) {
        val r = minOf(size.width, size.height) / 2f * 0.96f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF16233F), Color(0xFF040812)), c, r), r, c)
        drawCircle(Brush.sweepGradient(listOf(Color(0xFF2F6BFF), Color(0xFF0B1B44), Color(0xFF8FB8FF), Color(0xFF0B1B44), Color(0xFF2F6BFF)), c), r, c, style = Stroke(r * 0.06f))
        for (i in 0 until 60) {
            val a = Math.toRadians(i * 6.0 - 90)
            val major = i % 5 == 0
            val r1 = r * 0.88f
            val r2 = r1 - r * (if (major) 0.09f else 0.04f)
            drawLine(
                if (major) Color.White else Color(0xFF7C869C),
                Offset(c.x + r1 * cos(a).toFloat(), c.y + r1 * sin(a).toFloat()),
                Offset(c.x + r2 * cos(a).toFloat(), c.y + r2 * sin(a).toFloat()),
                if (major) r * 0.02f else r * 0.008f
            )
        }
        val paint = Paint().apply {
            isAntiAlias = true; color = android.graphics.Color.WHITE; textAlign = Paint.Align.CENTER
            textSize = r * 0.12f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val h = now.get(Calendar.HOUR)
        val mi = now.get(Calendar.MINUTE)
        val se = now.get(Calendar.SECOND)
        val months = arrayOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
        val days = arrayOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
        drawIntoCanvas { cv ->
            for (n in 1..12) {
                val a = Math.toRadians(n * 30.0 - 90)
                cv.nativeCanvas.drawText(n.toString(), c.x + r * 0.68f * cos(a).toFloat(), c.y + r * 0.68f * sin(a).toFloat() + paint.textSize * 0.35f, paint)
            }
            paint.textSize = r * 0.14f
            cv.nativeCanvas.drawText(months[now.get(Calendar.MONTH)], c.x + r * 0.30f, c.y + r * 0.30f, paint)
            paint.color = android.graphics.Color.parseColor("#FFC21A")
            cv.nativeCanvas.drawText(days[now.get(Calendar.DAY_OF_WEEK) - 1], c.x + r * 0.30f, c.y + r * 0.46f, paint)
            paint.color = android.graphics.Color.WHITE
            cv.nativeCanvas.drawText(now.get(Calendar.DAY_OF_MONTH).toString(), c.x + r * 0.30f, c.y - r * 0.12f, paint)
            paint.textSize = r * 0.13f
            cv.nativeCanvas.drawText(now.get(Calendar.YEAR).toString(), c.x, c.y + r * 0.74f, paint)
        }
        fun hand(deg: Double, len: Float, w: Float, col: Color, tail: Float = 0.1f) {
            val a = Math.toRadians(deg - 90)
            val dx = cos(a).toFloat()
            val dy = sin(a).toFloat()
            drawLine(col, Offset(c.x - dx * r * tail, c.y - dy * r * tail), Offset(c.x + dx * r * len, c.y + dy * r * len), w, StrokeCap.Round)
        }
        hand((h + mi / 60.0) * 30, 0.50f, r * 0.045f, Color.White)
        hand((mi + se / 60.0) * 6, 0.76f, r * 0.03f, Color.White)
        hand(se * 6.0, 0.82f, r * 0.014f, Amber, 0.18f)
        drawCircle(Amber, r * 0.05f, c)
    }
}

@Composable
fun TripBox(vm: CarViewModel, modifier: Modifier = Modifier) {
    val mins = vm.tripMs / 60000
    val shape = RoundedCornerShape(du(1.5f))
    Column(
        modifier.clip(shape).background(Color(0xFF0B0D14)).border(1.dp, Color(0xFF3A4152), shape).padding(du(0.8f)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("TRIP TIME / DISTANCE", color = Color(0xFF8A93A8), fontSize = su(1.9f), maxLines = 1)
        Text("%02d:%02d".format(mins / 60, mins % 60), color = Color.White, fontSize = su(5.2f), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        Text("%.2f Km".format(vm.tripKm), color = Steel, fontSize = su(3.4f))
    }
}

// ---------------------------------------------------------------------------------------------
// Theme: Carbon HUD (analog dials, tunnel road, 3D car)
// ---------------------------------------------------------------------------------------------
private fun DrawScope.drawTunnel(phase: Float) {
    val w = size.width
    val h = size.height
    val vx = w / 2f
    val vy = h * 0.42f
    drawCircle(Brush.radialGradient(listOf(Color(0xFFBFE4FF).copy(alpha = 0.6f), Color.Transparent), Offset(vx, vy), w * 0.3f), w * 0.3f, Offset(vx, vy))
    drawLine(Color.White.copy(alpha = 0.18f), Offset(vx, vy), Offset(w * 0.02f, h), 2f)
    drawLine(Color.White.copy(alpha = 0.18f), Offset(vx, vy), Offset(w * 0.98f, h), 2f)
    val n = 8
    for (i in 0 until n) {
        val u = (i + phase) / n
        val s = u * u
        val hw = w * (0.05f + 0.46f * s)
        val hh = h * (0.04f + 0.36f * s)
        val a = (0.15f + 0.85f * s).coerceAtMost(1f)
        drawRoundRect(Color(0xFFD7ECFF).copy(alpha = a), Offset(vx - hw, vy - hh), Size(hw * 2, hh * 2), CornerRadius(hw * 0.2f), style = Stroke(1.5f + 4f * s))
        drawCircle(Color(0xFFFF9A1F).copy(alpha = a), 2f + 7f * s, Offset(vx - hw, vy + hh * 0.9f))
        drawCircle(Color(0xFFFF9A1F).copy(alpha = a), 2f + 7f * s, Offset(vx + hw, vy + hh * 0.9f))
    }
}

@Composable
fun HudHome(vm: CarViewModel) {
    val phase = rememberRoadPhase(vm.speedKmh)
    val nav = vm.nav
    val step = nav?.steps?.getOrNull(nav.stepIndex)
    val shape = RoundedCornerShape(du(3f))
    Box(Modifier.fillMaxSize().clip(shape).background(Brush.verticalGradient(listOf(Color(0xFF191C24), Color(0xFF050608))))) {
        Row(Modifier.fillMaxSize().padding(horizontal = du(4f), vertical = du(1f)), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(0.31f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                SpeedDial(vm.speedKmh, Modifier.weight(1f).fillMaxWidth(), bearing = vm.bearing)
                TripBox(vm, Modifier.fillMaxWidth(0.8f))
            }
            Box(Modifier.weight(0.38f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                Canvas(Modifier.fillMaxSize()) { drawTunnel(phase.floatValue) }
                Column(Modifier.align(Alignment.TopCenter), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(vm.speedKmh.roundToInt().toString(), color = Color.White, fontSize = su(13f), fontWeight = FontWeight.Bold)
                    Text("Km/H", color = Steel, fontSize = su(2.6f))
                    Text(vm.roadName, color = Color.White, fontSize = su(3.8f), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (nav != null && step != null) {
                        Text(formatDist(nav.distToNext), color = Steel, fontSize = su(2.6f))
                        Icon(Icons.Filled.ArrowUpward, null, tint = Color.White, modifier = Modifier.size(du(9f)).rotate(arrowAngle(step)))
                    }
                }
                Canvas(Modifier.padding(bottom = du(9f)).size(du(26f), du(19f))) { drawCar3D(size.width, size.height) }
            }
            Column(Modifier.weight(0.31f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                ClockDial(Modifier.weight(1f).fillMaxWidth())
            }
        }
        EqBars(vm, Modifier.align(Alignment.CenterStart).padding(start = du(0.8f)).width(du(2.6f)).fillMaxHeight(0.8f), n = 2, seg = 22)
        EqBars(vm, Modifier.align(Alignment.CenterEnd).padding(end = du(0.8f)).width(du(2.6f)).fillMaxHeight(0.8f), n = 2, seg = 22)
        MediaRow(vm, Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.28f).padding(bottom = du(0.5f)))
    }
}

// ---------------------------------------------------------------------------------------------
// Theme: Speedo Map (dial + 3D car on road + live night map)
// ---------------------------------------------------------------------------------------------
@Composable
fun RaceHome(vm: CarViewModel) {
    val phase = rememberRoadPhase(vm.speedKmh)
    val shape = RoundedCornerShape(du(3f))
    val digits = vm.speedKmh.roundToInt().coerceIn(0, 999).toString().padStart(3, '0')
    val mins = vm.tripMs / 60000
    Box(Modifier.fillMaxSize().clip(shape).background(Brush.verticalGradient(listOf(Color(0xFF14161C), Color(0xFF040507))))) {
        Row(Modifier.fillMaxSize().padding(horizontal = du(3f), vertical = du(1f)), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(0.38f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                SpeedDial(vm.speedKmh, Modifier.weight(1f).fillMaxWidth(), arcColor = Color(0xFF2F7BFF))
                Row(horizontalArrangement = Arrangement.spacedBy(du(0.5f))) {
                    for (d in digits) {
                        Box(Modifier.size(du(5f), du(7f)).clip(RoundedCornerShape(du(0.6f))).background(Color(0xFF0B0D14)).border(1.dp, Color(0xFF5A6480), RoundedCornerShape(du(0.6f))), contentAlignment = Alignment.Center) {
                            Text(d.toString(), color = Color.White, fontSize = su(5.5f), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                    Box(Modifier.padding(start = du(1.5f)).size(du(14f), du(7f)).clip(RoundedCornerShape(du(1f))).background(Color(0xFF0B0D14)).border(1.dp, Color(0xFF5A6480), RoundedCornerShape(du(1f))), contentAlignment = Alignment.Center) {
                        Text("%02d:%02d".format(mins / 60, mins % 60), color = Color.White, fontSize = su(4f), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }
            Box(Modifier.weight(0.24f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRoad(size.width / 2, size.height * 0.10f, size.height, size.width * 0.10f, size.width * 0.62f, phase.floatValue, Color(0xFFB8C4E0))
                }
                Canvas(Modifier.padding(bottom = du(10f)).size(du(22f), du(16f))) { drawCar3D(size.width, size.height) }
            }
            Box(Modifier.weight(0.38f).fillMaxHeight().padding(start = du(1f)).clip(RoundedCornerShape(du(2f))).border(1.dp, Color(0xFF2A4A70), RoundedCornerShape(du(2f)))) {
                NavMap(vm, Modifier.fillMaxSize(), follow = true, zoom = 17.0, night = true)
            }
        }
        WeekdayStrip(Modifier.align(Alignment.TopCenter).padding(top = du(0.8f)))
        EqBars(vm, Modifier.align(Alignment.BottomStart).padding(start = du(1f), bottom = du(1f)).size(du(26f), du(11f)), n = 10, seg = 8)
        EqBars(vm, Modifier.align(Alignment.BottomEnd).padding(end = du(1f), bottom = du(1f)).size(du(26f), du(11f)), n = 10, seg = 8)
        MediaRow(vm, Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.28f).padding(bottom = du(0.5f)))
    }
}

// ---------------------------------------------------------------------------------------------
// Theme: Holo Blue (wire-frame car, moving grid, radar, yellow brackets)
// ---------------------------------------------------------------------------------------------
private val Holo = Color(0xFF18C8FF)
private val Gold = Color(0xFFFFC21A)

private fun DrawScope.drawGrid(phase: Float) {
    val w = size.width
    val h = size.height
    val hz = h * 0.40f
    for (i in -10..10) {
        drawLine(Holo.copy(alpha = 0.30f), Offset(w / 2 + i * w * 0.012f, hz), Offset(w / 2 + i * w * 0.11f, h), 1.5f)
    }
    val n = 12
    for (j in 0 until n) {
        val t = ((j + phase) / n).let { it * it }
        val y = hz + (h - hz) * t
        val wid = w * (0.12f + 0.9f * t)
        drawLine(Holo.copy(alpha = 0.12f + 0.4f * t), Offset(w / 2 - wid, y), Offset(w / 2 + wid, y), 1.5f)
    }
}

@Composable
fun HoloHome(vm: CarViewModel) {
    val phase = rememberRoadPhase(vm.speedKmh)
    val inf = rememberInfiniteTransition(label = "holo")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "spin")
    val pulse by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart), label = "pulse")
    val shape = RoundedCornerShape(du(3f))
    Box(Modifier.fillMaxSize().clip(shape).background(Brush.verticalGradient(listOf(Color(0xFF01061B), Color(0xFF031447))))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawGrid(phase.floatValue)
            // yellow brackets around the car
            val cc = Offset(w / 2, h * 0.55f)
            val rr = h * 0.56f
            for (st in listOf(135f, -45f)) {
                drawArc(Gold.copy(alpha = 0.25f), st, 90f, false, Offset(cc.x - rr, cc.y - rr), Size(rr * 2, rr * 2), style = Stroke(h * 0.05f))
                drawArc(Gold, st + 8f, 74f, false, Offset(cc.x - rr, cc.y - rr), Size(rr * 2, rr * 2), style = Stroke(h * 0.028f))
                drawArc(Holo, st + 12f, 66f, false, Offset(cc.x - rr * 0.9f, cc.y - rr * 0.9f), Size(rr * 1.8f, rr * 1.8f), style = Stroke(2f))
            }
            // radar
            val rc = Offset(w / 2, h * 0.13f)
            val rd = h * 0.11f
            drawCircle(Color(0xFF031A52), rd, rc)
            for (k in 1..3) drawCircle(Holo.copy(alpha = 0.5f), rd * k / 3f, rc, style = Stroke(1.5f))
            drawLine(Holo.copy(alpha = 0.5f), Offset(rc.x - rd, rc.y), Offset(rc.x + rd, rc.y), 1.5f)
            drawLine(Holo.copy(alpha = 0.5f), Offset(rc.x, rc.y - rd), Offset(rc.x, rc.y + rd), 1.5f)
            drawArc(Holo.copy(alpha = 0.35f), spin - 50f, 50f, true, Offset(rc.x - rd, rc.y - rd), Size(rd * 2, rd * 2))
            drawCircle(Gold, rd, rc, style = Stroke(h * 0.012f))
            // side data lines
            for (y in listOf(0.27f, 0.74f)) {
                drawLine(Gold.copy(alpha = 0.8f), Offset(w * 0.02f, h * y), Offset(w * 0.20f, h * y), 2f)
                drawLine(Gold.copy(alpha = 0.8f), Offset(w * 0.80f, h * y), Offset(w * 0.98f, h * y), 2f)
            }
        }
        // wire-frame car
        Canvas(Modifier.align(Alignment.Center).padding(top = du(8f)).size(du(40f), du(30f))) { drawCarWire(size.width, size.height, Holo) }
        // speed gauge (top-left)
        Box(Modifier.align(Alignment.TopStart).padding(start = du(14f), top = du(4f)).size(du(15f)), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val s = Stroke(size.width * 0.07f, cap = StrokeCap.Round)
                drawArc(Holo.copy(alpha = 0.2f), 135f, 270f, false, Offset(size.width * 0.06f, size.height * 0.06f), Size(size.width * 0.88f, size.height * 0.88f), style = s)
                drawArc(Holo, 135f, 270f * (vm.speedKmh / 200f).coerceIn(0f, 1f), false, Offset(size.width * 0.06f, size.height * 0.06f), Size(size.width * 0.88f, size.height * 0.88f), style = s)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(vm.speedKmh.roundToInt().toString(), color = Color.White, fontSize = su(6.5f), fontWeight = FontWeight.Bold)
                Text("KM/H", color = Holo, fontSize = su(1.9f))
            }
        }
        // sound bars (top-right) + status rings
        EqBars(vm, Modifier.align(Alignment.TopEnd).padding(end = du(14f), top = du(6f)).size(du(18f), du(8f)), n = 8, seg = 6)
        // circular map (bottom-left)
        Box(Modifier.align(Alignment.BottomStart).padding(start = du(3f), bottom = du(1f)).size(du(24f)).clip(CircleShape).border(3.dp, Gold, CircleShape)) {
            NavMap(vm, Modifier.fillMaxSize(), follow = true, zoom = 17.0, night = true)
        }
        // top-view car with pulsing rings (bottom-right)
        Canvas(Modifier.align(Alignment.BottomEnd).padding(end = du(3f), bottom = du(1f)).size(du(24f))) {
            val c = Offset(size.width / 2, size.height / 2)
            for (k in 0..2) {
                val p = (pulse + k / 3f) % 1f
                drawCircle(Gold.copy(alpha = 0.8f * (1f - p)), size.width * (0.18f + 0.32f * p), c, style = Stroke(2.5f))
            }
            drawCircle(Gold, size.width * 0.5f, c, style = Stroke(3f))
            translate(size.width * 0.36f, size.height * 0.22f) { drawCar(size.width * 0.28f, size.height * 0.56f) }
        }
        MediaRow(vm, Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.26f).padding(bottom = du(0.5f)))
    }
}
