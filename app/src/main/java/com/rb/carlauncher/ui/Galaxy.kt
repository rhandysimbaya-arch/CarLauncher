package com.rb.carlauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rb.carlauncher.CarViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

/** Starry night, mountains, city skyline; the road underneath moves with the car's speed. */
@Composable
fun GalaxyBackground(modifier: Modifier = Modifier, dim: Boolean = false, speed: Float = 0f) {
    val stars = remember {
        val r = Random(7)
        List(170) { Triple(r.nextFloat(), r.nextFloat() * 0.40f, r.nextFloat()) }
    }
    val ridge = remember { val r = Random(3); List(24) { 0.02f + r.nextFloat() * 0.05f } }
    val towers = remember { val r = Random(11); List(14) { 0.03f + r.nextFloat() * 0.11f } }
    val phase = rememberRoadPhase(speed)
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val hz = h * 0.40f
            drawRect(Brush.verticalGradient(listOf(Color(0xFF040824), Color(0xFF14246E), Color(0xFF3A4FC0)), 0f, hz))
            for (i in 0..14) {
                val t = i / 14f
                drawCircle(Color(0xFFBFD0FF).copy(alpha = 0.045f), h * (0.16f + 0.05f * (i % 3)), Offset(w * (0.1f + 0.8f * t), hz * (0.75f - 0.55f * t)))
            }
            for ((x, y, a) in stars) drawCircle(Color.White.copy(alpha = 0.25f + 0.7f * a), 0.7f + 1.3f * a, Offset(x * w, y * h))
            drawRect(Brush.verticalGradient(listOf(Color(0xFF2A3FB0), Color(0xFF0B1457)), hz, h), Offset(0f, hz), Size(w, h - hz))
            drawCircle(Brush.radialGradient(listOf(Color(0xCC6C8CFF), Color.Transparent), Offset(w / 2, hz), w * 0.22f), w * 0.22f, Offset(w / 2, hz))
            val m = Path().apply {
                moveTo(0f, hz)
                ridge.forEachIndexed { i, v -> lineTo(w * i / (ridge.size - 1f), hz - h * v) }
                lineTo(w, hz); close()
            }
            drawPath(m, Color(0xFF070C33))
            val tw = w * 0.012f
            towers.forEachIndexed { i, v ->
                val x = w * 0.5f + (i - towers.size / 2f) * tw * 1.15f
                val th = h * v * (1f - kotlin.math.abs(i - towers.size / 2f) / towers.size * 0.9f)
                drawRect(Color(0xFF050A2A), Offset(x, hz - th), Size(tw, th))
                if (i % 2 == 0) drawRect(Color(0xFF9FB4FF).copy(alpha = 0.7f), Offset(x + tw * 0.4f, hz - th * 0.8f), Size(tw * 0.2f, th * 0.5f))
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            drawRoad(size.width / 2, size.height * 0.40f, size.height, size.width * 0.03f, size.width * 0.20f, phase.floatValue, Color(0xFF7FA0FF))
        }
        if (dim) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
    }
}

@Composable
fun GalaxyHome(vm: CarViewModel) {
    val m = vm.media
    val art = remember(m.art) { m.art?.asImageBitmap() }
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd  EEEE", Locale.US) }
    val t = if (!vm.ambientTemp.isNaN()) vm.ambientTemp else vm.batteryTemp
    val glow = TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color(0xFF6C8CFF), blurRadius = 24f))

    Row(Modifier.fillMaxSize().padding(horizontal = du(2f)), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(0.3f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            SpinningDisc(vm, art, m.playing, Modifier.size(du(28f)))
            Text(
                if (m.available) m.title.ifBlank { "Unknown" } else "No music playing",
                color = Color.White, fontSize = su(3.4f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
            SeekBar(
                fraction = if (m.durationMs > 0) m.positionMs.toFloat() / m.durationMs else 0f,
                onSeek = { vm.seekFraction(it) }, bars = vm.spectrum, playing = m.playing,
                modifier = Modifier.fillMaxWidth().height(du(5.5f))
            )
            MediaRow(vm, Modifier.fillMaxWidth())
        }
        Box(Modifier.weight(0.4f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.align(Alignment.TopCenter).padding(top = du(4f)), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    vm.speedKmh.roundToInt().toString(), color = Color.White, fontSize = su(17f),
                    fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic, style = glow
                )
                Text("KM/H", color = C.Cyan, fontSize = su(3.6f), letterSpacing = androidx.compose.ui.unit.TextUnit(3f, androidx.compose.ui.unit.TextUnitType.Sp))
            }
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.rb.carlauncher.R.drawable.car_gal), null, Modifier.size(du(34f), du(24f)), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
        }
        Column(Modifier.weight(0.3f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Filled.Cloud, null, tint = Color(0xFFBFD0FF), modifier = Modifier.size(du(20f)))
            Text(if (t.isNaN()) "--°" else "${t.roundToInt()}°C", color = Color.White, fontSize = su(8f), fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(du(1f)))
            Text(dateFmt.format(Date()), color = Color.White, fontSize = su(3.4f), maxLines = 1)
        }
    }
}

@Composable
fun MediaRow(vm: CarViewModel, modifier: Modifier = Modifier) {
    val m = vm.media
    Row(modifier, horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.SkipPrevious, null, tint = Color.White,
            modifier = Modifier.size(du(9f)).clip(CircleShape).clickable { vm.previous() }.padding(du(1f)))
        Box(
            Modifier.size(du(12f)).background(Color(0x33FFFFFF), CircleShape).border(2.dp, Color.White, CircleShape)
                .clip(CircleShape).clickable { vm.playPause() },
            contentAlignment = Alignment.Center
        ) {
            Icon(if (m.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(du(8f)))
        }
        Icon(Icons.Filled.SkipNext, null, tint = Color.White,
            modifier = Modifier.size(du(9f)).clip(CircleShape).clickable { vm.next() }.padding(du(1f)))
    }
}
