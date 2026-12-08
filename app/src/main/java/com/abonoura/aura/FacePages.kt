package com.abonoura.aura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player

/** The page header of every secondary page, in the chosen interface's language. */
@Composable
fun FacePageHeader(title: String, kicker: String, onBack: () -> Unit) {
    val c = LocalAura.current
    val face = Prefs.face
    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(48.dp).clip(if (face == AuraFace.Calm) RoundedCornerShape(2.dp) else CircleShape)
            .border(if (face == AuraFace.Wave) 2.dp else 1.dp, if (face == AuraFace.Calm) c.line else c.text.copy(alpha = .2f), if (face == AuraFace.Calm) RoundedCornerShape(2.dp) else CircleShape)
            .clickable(role = Role.Button, onClick = onBack).semantics { contentDescription = "رجوع" }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.ArrowForward, null, tint = c.text, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            when (face) {
                AuraFace.Cinema -> {
                    Text(kicker, color = c.accent, fontSize = 11.sp, fontFamily = FaceFonts.mono, letterSpacing = 3.sp)
                    Text(title, color = c.text, fontSize = 32.sp, fontFamily = FaceFonts.amiri, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                AuraFace.Wave -> Text(title, color = c.text, fontSize = 38.sp, fontFamily = FaceFonts.alexandria, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                else -> {
                    Text(kicker, color = c.subText, fontSize = 11.sp, fontFamily = FaceFonts.mono, letterSpacing = 4.sp)
                    Text(title, color = c.text, fontSize = 30.sp, fontFamily = FaceFonts.plex, fontWeight = FontWeight.ExtraLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    if (face == AuraFace.Cinema) Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(c.accent.copy(alpha = .45f), Color.Transparent))))
}

/** المشغّل الصوتي in the three interfaces: cinema frame, a big wave, or a quiet page. */
@Composable
fun FaceAudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val c = LocalAura.current
    val face = Prefs.face
    val player = AudioPlayback.controller
    var repeat by remember { mutableIntStateOf(player?.repeatMode ?: 0) }
    var shuffle by remember { mutableStateOf(player?.shuffleModeEnabled ?: false) }
    var speed by remember { mutableFloatStateOf(player?.playbackParameters?.speed ?: 1f) }
    var showEq by remember { mutableStateOf(false) }
    var seeking by remember { mutableStateOf<Float?>(null) }
    val duration = AudioPlayback.duration.coerceAtLeast(1)
    val fraction = ((seeking ?: AudioPlayback.position.toFloat()) / duration).coerceIn(0f, 1f)
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val wide = maxWidth >= 840.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = if (wide) (if (face == AuraFace.Calm) 120.dp else 56.dp) else 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            FacePageHeader("المشغّل الصوتي", "AURA · AUDIO", onBack)
            // The stage: what plays now.
            when (face) {
                AuraFace.Cinema -> Box(Modifier.fillMaxWidth().height(if (wide) 260.dp else 200.dp).clip(RoundedCornerShape(4.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF111522), Color(0xFF06080F)))).border(1.dp, c.line, RoundedCornerShape(4.dp))) {
                    // Sprocket holes along the top and bottom, like a strip of film.
                    Row(Modifier.fillMaxWidth().padding(8.dp).align(Alignment.TopCenter), horizontalArrangement = Arrangement.SpaceEvenly) { repeat(18) { Box(Modifier.size(10.dp, 6.dp).clip(RoundedCornerShape(1.dp)).background(c.text.copy(alpha = .12f))) } }
                    Row(Modifier.fillMaxWidth().padding(8.dp).align(Alignment.BottomCenter), horizontalArrangement = Arrangement.SpaceEvenly) { repeat(18) { Box(Modifier.size(10.dp, 6.dp).clip(RoundedCornerShape(1.dp)).background(c.text.copy(alpha = .12f))) } }
                    Column(Modifier.align(Alignment.Center).padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("يُعرض الآن", color = c.accent, fontSize = 12.sp, fontFamily = FaceFonts.mono, letterSpacing = 3.sp)
                        Text(AudioPlayback.title.ifBlank { "لا شيء قيد التشغيل" }, color = c.text, fontSize = if (wide) 40.sp else 28.sp, fontFamily = FaceFonts.amiri, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                AuraFace.Wave -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(AudioPlayback.title.ifBlank { "لا شيء قيد التشغيل" }, color = c.text, fontSize = if (wide) 56.sp else 36.sp, fontFamily = FaceFonts.alexandria, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = if (wide) 60.sp else 40.sp)
                    WaveBars(Modifier.fillMaxWidth().height(if (wide) 140.dp else 96.dp), count = if (wide) 64 else 36, played = fraction)
                }
                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(AudioPlayback.title.ifBlank { "لا شيء قيد التشغيل" }, color = c.text, fontSize = if (wide) 44.sp else 30.sp, fontFamily = FaceFonts.plex, fontWeight = FontWeight.ExtraLight, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.line)) { Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(c.accent)) }
                }
            }
            AudioPlayback.error?.let { Text("تعذّر التشغيل: $it", color = Color(0xFFFF8A80), fontSize = 13.sp) }
            Slider(value = seeking ?: AudioPlayback.position.toFloat().coerceAtMost(duration.toFloat()), onValueChange = { seeking = it }, valueRange = 0f..duration.toFloat(),
                onValueChangeFinished = { seeking?.let { player?.seekTo(it.toLong()) }; seeking = null },
                colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.line),
                modifier = Modifier.semantics { contentDescription = "موضع التشغيل" })
            Row(Modifier.fillMaxWidth()) {
                Text(formatDuration(AudioPlayback.position), color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono, modifier = Modifier.weight(1f))
                Text(formatDuration(AudioPlayback.duration), color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                AudioKey(Icons.Rounded.SkipNext, "التالي", false) { player?.seekToNextMediaItem() }
                AudioKey(if (AudioPlayback.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "تشغيل / إيقاف", true) { AudioPlayback.toggle() }
                AudioKey(Icons.Rounded.SkipPrevious, "السابق", false) { player?.seekToPreviousMediaItem() }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("عشوائي", shuffle) { shuffle = !shuffle; player?.shuffleModeEnabled = shuffle }
                Chip(when (repeat) { Player.REPEAT_MODE_ONE -> "تكرار واحد"; Player.REPEAT_MODE_ALL -> "تكرار الكل"; else -> "بلا تكرار" }, repeat != 0) { repeat = (repeat + 1) % 3; player?.repeatMode = repeat }
                Chip("${arabicDigits(speed.toString())}×", speed != 1f) { speed = when (speed) { 1f -> 1.25f; 1.25f -> 1.5f; 1.5f -> 2f; else -> 1f }; player?.setPlaybackSpeed(speed) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(if (AudioPlayback.sleepUntil > 0) "إلغاء مؤقت النوم" else "نوم بعد ٣٠ دقيقة", AudioPlayback.sleepUntil > 0) { AudioPlayback.setSleep(if (AudioPlayback.sleepUntil > 0) 0 else 30) }
                Chip("معادل الصوت", showEq) { showEq = !showEq }
            }
            if (showEq) {
                val eq = AudioPlayback.equalizer
                if (eq == null) Text("تظهر نطاقات المعادل بعد بدء تشغيل ملف صوتي.", color = c.subText, fontSize = 13.sp)
                else Column(Modifier.fillMaxWidth().auraCard().padding(16.dp)) {
                    val range = runCatching { eq.bandLevelRange }.getOrDefault(shortArrayOf(-1500, 1500))
                    val bands = runCatching { eq.numberOfBands.toInt() }.getOrDefault(0)
                    repeat(bands) { band ->
                        val b = band.toShort()
                        var level by remember(eq, b) { mutableFloatStateOf(runCatching { eq.getBandLevel(b).toFloat() }.getOrDefault(0f)) }
                        val frequency = runCatching { eq.getCenterFreq(b) / 1000 }.getOrDefault(0)
                        Text("$frequency Hz · ${(level / 100).toInt()} dB", color = c.text, fontSize = 12.sp, fontFamily = FaceFonts.mono)
                        Slider(level, { level = it; AudioPlayback.setEqualizer(context, b, it.toInt().toShort()) }, valueRange = range[0].toFloat()..range[1].toFloat(),
                            colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.line))
                    }
                }
            }
            Text("قائمة التشغيل · ${arabicDigits(AudioPlayback.queue.size.toString())}", color = if (face == AuraFace.Calm) c.subText else c.text,
                fontSize = if (face == AuraFace.Calm) 15.sp else 22.sp, fontFamily = when (face) { AuraFace.Cinema -> FaceFonts.amiri; AuraFace.Wave -> FaceFonts.alexandria; else -> FaceFonts.plex },
                fontWeight = if (face == AuraFace.Calm) FontWeight.Normal else FontWeight.Bold)
            Column(verticalArrangement = Arrangement.spacedBy(if (face == AuraFace.Calm) 0.dp else 8.dp)) {
                AudioPlayback.queue.forEachIndexed { index, item ->
                    val current = item.second == AudioPlayback.title
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .then(if (face == AuraFace.Calm) Modifier.drawBehind { drawLine(c.line, Offset(0f, 0f), Offset(size.width, 0f), 1f) } else Modifier.auraCard())
                        .clickable { player?.seekToDefaultPosition(index); player?.play() }.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(arabicDigits("%02d".format(index + 1)), color = if (current) c.accent else c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono)
                        Text(item.second, color = if (current) c.accent else c.text, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                            fontWeight = if (face == AuraFace.Wave) FontWeight.Bold else if (face == AuraFace.Calm) FontWeight.Light else FontWeight.Normal)
                        Box(Modifier.size(44.dp).clip(CircleShape).clickable { player?.removeMediaItem(index) }.semantics { contentDescription = "إزالة من القائمة" }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, null, tint = c.subText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AudioKey(icon: ImageVector, label: String, primary: Boolean, onClick: () -> Unit) {
    val c = LocalAura.current
    val face = Prefs.face
    val size = if (primary) (if (face == AuraFace.Wave) 84.dp else 72.dp) else 52.dp
    val shape = if (face == AuraFace.Calm) RoundedCornerShape(2.dp) else CircleShape
    Box(Modifier.size(size).clip(shape)
        .then(if (primary) Modifier.background(if (face == AuraFace.Wave) c.text else c.accent) else Modifier.border(if (face == AuraFace.Wave) 2.dp else 1.dp, c.text.copy(alpha = .2f), shape))
        .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = if (primary) (if (face == AuraFace.Wave) Color(0xFF0A0820) else c.onAccent) else c.text, modifier = Modifier.size(if (primary) 34.dp else 24.dp))
    }
}
