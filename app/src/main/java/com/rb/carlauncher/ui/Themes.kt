package com.rb.carlauncher.ui

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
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
    val st = rememberDash(vm)
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val pick = remember { androidx.compose.runtime.mutableStateOf(false) }
    val act = remember(vm) { dashActions(vm, ctx) { pick.value = true } }
    val phase = rememberRoadPhase(vm.speedKmh)
    when (vm.theme) {
        ThemeMode.Hud -> TunnelScreen(st, act, phase, Modifier.fillMaxSize())
        else -> HoloScreen(st, act, phase, Modifier.fillMaxSize())
    }
    if (pick.value) AppPicker(vm.hiddenApps + vm.apps, vm.noteApp, onDismiss = { pick.value = false }) { vm.chooseNoteApp(it); pick.value = false }
}

/** Picks the app the music-note button opens (long-press the note to change it). */
@Composable
private fun AppPicker(apps: List<com.rb.carlauncher.AppEntry>, current: String?, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxWidth().androidx_bg().padding(16.dp)
        ) {
            androidx.compose.material3.Text("Music note button opens…", color = Color.White, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            androidx.compose.material3.Text("Long-press the note icon any time to change it.", color = Color(0xFF9AAAC8), fontSize = 12.sp)
            androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                androidx.compose.foundation.lazy.grid.GridCells.Adaptive(86.dp), Modifier.fillMaxWidth().height(320.dp)
            ) {
                items(apps.size) { i ->
                    val app = apps[i]
                    val spec = if (app.cls != null) app.pkg + "/" + app.cls else app.pkg
                    androidx.compose.foundation.layout.Column(
                        Modifier.padding(4.dp)
                            .background(if (spec == current) Color(0xFF1E4FD8) else Color.Transparent, androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                            .clickable { onPick(spec) }.padding(6.dp),
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                    ) {
                        androidx.compose.foundation.Image(app.icon, app.label, Modifier.size(48.dp))
                        androidx.compose.material3.Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

private fun Modifier.androidx_bg() = this.background(Color(0xF0081430), androidx.compose.foundation.shape.RoundedCornerShape(20.dp))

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
