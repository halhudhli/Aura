package com.abonoura.aura

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Everything the player's controls can do; the player's own logic stays in Player.kt. */
class ChromeActions(
    val close: () -> Unit,
    val lock: () -> Unit,
    val pip: () -> Unit,
    val seekBy: (Int) -> Unit,
    val togglePause: () -> Unit,
    val scrub: (Float) -> Unit,
    val scrubEnd: () -> Unit,
    val tools: () -> Unit,
    val subtitles: () -> Unit,
    val audio: () -> Unit,
    val speed: () -> Unit,
    val effects: () -> Unit,
    val aspect: () -> Unit,
    val rotate: () -> Unit,
    val next: (() -> Unit)?,
)

/** The controls over the video in the chosen interface. */
@Composable
fun FaceChrome(face: AuraFace, title: String, state: PlaybackState, scrubbing: Boolean, scrubValue: Float, a: ChromeActions) {
    val position = if (scrubbing) scrubValue.toLong() else state.positionMs
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        when (face) {
            AuraFace.Cinema -> CinemaChrome(title, state, position, a)
            AuraFace.Wave -> WaveChrome(title, state, position, a)
            else -> CalmChrome(title, state, position, a)
        }
    }
}

private fun timeText(position: Long, duration: Long) = "${formatDuration(position)} / ${formatDuration(duration)}"
private fun subLabel(s: PlaybackState) = s.subtitleTracks.firstOrNull { it.selected }?.label ?: "بدون"
private fun audioLabel(s: PlaybackState) = s.audioTracks.firstOrNull { it.selected }?.label ?: "—"
private fun techLine(s: PlaybackState) = listOfNotNull(
    s.videoCodec.uppercase().takeIf { it.isNotBlank() },
    when { s.videoHeight >= 2000 -> "4K"; s.videoHeight >= 1000 -> "1080p"; s.videoHeight >= 700 -> "720p"; s.videoHeight > 0 -> "${s.videoHeight}p"; else -> null },
    s.audioCodec.uppercase().takeIf { it.isNotBlank() },
).joinToString(" · ")

/** Tap or drag anywhere on the bar to seek (the bar itself is laid out left to right). */
private fun Modifier.scrubbable(duration: Long, a: ChromeActions) = this
    .pointerInput(duration) {
        detectTapGestures { o -> a.scrub((o.x / size.width).coerceIn(0f, 1f) * duration); a.scrubEnd() }
    }
    .pointerInput(duration) {
        detectHorizontalDragGestures(onDragEnd = { a.scrubEnd() }, onDragCancel = { a.scrubEnd() }) { change, _ ->
            a.scrub((change.position.x / size.width).coerceIn(0f, 1f) * duration)
        }
    }

@Composable
private fun Ltr(content: @Composable () -> Unit) = CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)

@Composable
private fun RoundGlyph(icon: ImageVector, label: String, size: Dp, border: Color, fill: Color, tint: Color, iconSize: Dp = 20.dp, onClick: () -> Unit) {
    Box(Modifier.size(size).clip(CircleShape).background(fill).border(1.dp, border, CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center) { Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize)) }
}

@Composable
private fun Pill(text: String, filled: Boolean, fill: Color, ink: Color, border: Color, height: Dp = 42.dp, bold: Boolean = false, onClick: () -> Unit) {
    Text(text, color = ink, fontSize = 13.sp, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Normal, maxLines = 1,
        modifier = Modifier.height(height).clip(RoundedCornerShape(50)).then(if (filled) Modifier.background(fill) else Modifier.background(Color(0x59000000)).border(1.5.dp, border, RoundedCornerShape(50)))
            .clickable(role = Role.Button, onClick = onClick).wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 16.dp))
}

// ───────────── ١ · قاعة العرض ─────────────

@Composable
private fun CinemaChrome(title: String, s: PlaybackState, position: Long, a: ChromeActions) {
    val c = LocalAura.current; val gold = AuraFace.Cinema.tone().gold
    val pulse by faceLoop(2800)
    val blink by faceLoop(1400, rest = 1f, reverse = true)
    val chapter = s.chapters.lastOrNull { it.positionMs <= position }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xD9000000), Color.Transparent, Color.Transparent, Color(0xEB000000))))) {
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(horizontal = 28.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            RoundGlyph(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", 48.dp, Color(0x40F3F1EA), Color(0x66000000), c.text, onClick = a.close)
            Column(Modifier.weight(1f)) {
                Text(title, color = c.text, fontSize = 24.sp, fontFamily = FaceFonts.amiri, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                techLine(s).takeIf { it.isNotBlank() }?.let { Text(it, color = c.subText, fontSize = 11.sp, fontFamily = FaceFonts.mono, letterSpacing = 1.sp) }
            }
            RoundGlyph(Icons.Rounded.PictureInPictureAlt, "صورة داخل صورة", 48.dp, Color(0x40F3F1EA), Color(0x66000000), c.text, onClick = a.pip)
            RoundGlyph(Icons.Rounded.LockOpen, "قفل الشاشة", 48.dp, Color(0x40F3F1EA), Color(0x66000000), c.text, onClick = a.lock)
        }
        Box(Modifier.align(Alignment.Center).offset(y = (-30).dp)) { Ltr {
            Row(horizontalArrangement = Arrangement.spacedBy(56.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundGlyph(Icons.Rounded.Replay10, "رجوع ${Prefs.seekSeconds} ثوان", 64.dp, Color.Transparent, Color.Transparent, c.text, 32.dp) { a.seekBy(-Prefs.seekSeconds) }
                Box(contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(120.dp)) { drawCircle(c.accent.copy(alpha = .35f * (1f - pulse)), size.minDimension / 2 * (.77f + .23f * pulse), style = Stroke(3f)) }
                    RoundGlyph(if (s.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, if (s.paused) "تشغيل" else "إيقاف مؤقت", 92.dp, c.accent.copy(alpha = .6f), Color(0x8C06080F), c.accent, 36.dp, a.togglePause)
                }
                RoundGlyph(Icons.Rounded.Forward10, "تقديم ${Prefs.seekSeconds} ثوان", 64.dp, Color.Transparent, Color.Transparent, c.text, 32.dp) { a.seekBy(Prefs.seekSeconds) }
            }
        } }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(chapter?.let { "الفصل ${arabicDigits((s.chapters.indexOf(it) + 1).toString())} · ${it.title}" } ?: "", color = gold, fontSize = 11.sp, fontFamily = FaceFonts.mono, maxLines = 1, modifier = Modifier.weight(1f))
                if (s.chapters.isNotEmpty()) Text("الفصول", color = c.subText, fontSize = 11.sp, fontFamily = FaceFonts.mono, modifier = Modifier.clickable(onClick = a.tools).padding(6.dp))
            }
            // The timeline as a strip of film: frames between sprocket holes, the played part lit.
            Ltr {
                val duration = s.durationMs.coerceAtLeast(1L)
                val frac = (position.toFloat() / duration).coerceIn(0f, 1f)
                val cells = if (s.chapters.size in 2..12) s.chapters.size else 8
                Box(Modifier.fillMaxWidth().height(86.dp).scrubbable(duration, a).semantics { contentDescription = "موضع التشغيل" }) {
                    Canvas(Modifier.fillMaxSize()) {
                        val dot = PathEffect.dashPathEffect(floatArrayOf(6f, 10f))
                        drawLine(Color(0x2EF3F1EA), Offset(0f, 6f), Offset(size.width, 6f), 10f, pathEffect = dot)
                        drawLine(Color(0x2EF3F1EA), Offset(0f, size.height - 6f), Offset(size.width, size.height - 6f), 10f, pathEffect = dot)
                        val gap = 6f; val top = 18f; val h = size.height - 36f
                        val w = (size.width - gap * (cells - 1)) / cells
                        for (i in 0 until cells) {
                            val x = i * (w + gap)
                            val cellEnd = (i + 1f) / cells
                            val lit = cellEnd <= frac
                            drawRoundRect(if (lit) Color(0xFF1C3A44) else Color(0xFF151A26), Offset(x, top), Size(w, h), CornerRadius(3f))
                            if (!lit && i.toFloat() / cells < frac) drawRoundRect(Color(0xFF1C3A44), Offset(x, top), Size(w * ((frac - i.toFloat() / cells) * cells), h), CornerRadius(3f))
                        }
                        val px = size.width * frac
                        drawLine(c.accent.copy(alpha = .3f + .7f * blink), Offset(px, 0f), Offset(px, size.height), 4f)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(timeText(position, s.durationMs), color = c.text, fontSize = 13.sp, fontFamily = FaceFonts.mono)
                Spacer(Modifier.width(16.dp))
                val b = Color(0x33F3F1EA)
                Pill("الترجمة · ${subLabel(s)}", false, c.accent, c.text, b, onClick = a.subtitles)
                Pill("الصوت · ${audioLabel(s)}", false, c.accent, c.text, b, onClick = a.audio)
                Pill("الصورة", false, c.accent, c.text, b, onClick = a.effects)
                Pill("×${s.speed}", false, c.accent, c.text, b, onClick = a.speed)
                Pill("الأبعاد", false, c.accent, c.text, b, onClick = a.aspect)
                Pill("أدوات", false, c.accent, c.text, b, onClick = a.tools)
                a.next?.let { Pill("التالي ←", true, c.text, Color(0xFF06080F), b, bold = true, onClick = it) }
            }
        }
    }
}

// ───────────── ٢ · الموجة ─────────────

@Composable
private fun WaveChrome(title: String, s: PlaybackState, position: Long, a: ChromeActions) {
    val c = LocalAura.current; val violet = AuraFace.Wave.tone().violet
    val spin by faceLoop(24000)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xB305040F), Color.Transparent, Color.Transparent, Color(0xF205040F))))) {
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(horizontal = 28.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            RoundGlyph(Icons.Rounded.Close, "إغلاق المشغّل", 52.dp, Color.Transparent, c.text, Color(0xFF0A0820), 22.dp, a.close)
            Text(title, color = c.text, fontSize = 30.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            techLine(s).takeIf { it.isNotBlank() }?.let { Text(it, color = c.accent, fontSize = 12.sp, fontFamily = FaceFonts.mono, modifier = Modifier.clip(RoundedCornerShape(50)).background(c.accent.copy(alpha = .16f)).padding(horizontal = 12.dp, vertical = 8.dp)) }
            Pill("صورة داخل صورة", false, c.accent, c.text, Color(0x40F4F1FF), 52.dp, onClick = a.pip)
            RoundGlyph(Icons.Rounded.LockOpen, "قفل الشاشة", 52.dp, c.line, Color(0x6605040F), c.text, onClick = a.lock)
        }
        // The dial: the play button inside a slowly turning ring (rewind and forward on its sides).
        Box(Modifier.align(Alignment.CenterStart).padding(start = 56.dp).offset(y = (-30).dp)) { Ltr {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RoundGlyph(Icons.Rounded.Replay10, "رجوع ${Prefs.seekSeconds} ثوان", 56.dp, c.line, Color(0x6605040F), c.text) { a.seekBy(-Prefs.seekSeconds) }
                Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = spin * 360f }) {
                        drawCircle(Color(0x1FF4F1FF), size.minDimension / 2 - 4f, style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 12f))))
                        drawArc(violet, 0f, 110f, false, Offset(22f, 22f), Size(size.width - 44f, size.height - 44f), style = Stroke(16f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    }
                    Box(Modifier.size(150.dp).clip(CircleShape).background(Color(0xBF0A0820)), contentAlignment = Alignment.Center) {
                        RoundGlyph(if (s.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, if (s.paused) "تشغيل" else "إيقاف مؤقت", 96.dp, Color.Transparent, c.accent, Color(0xFF0A0820), 40.dp, a.togglePause)
                    }
                }
                RoundGlyph(Icons.Rounded.Forward10, "تقديم ${Prefs.seekSeconds} ثوان", 56.dp, c.line, Color(0x6605040F), c.text) { a.seekBy(Prefs.seekSeconds) }
            }
        } }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Ltr {
                val duration = s.durationMs.coerceAtLeast(1L)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(formatDuration(position), color = c.text, fontSize = 34.sp, fontWeight = FontWeight.Black, fontFamily = FaceFonts.mono)
                    WaveBars(Modifier.weight(1f).height(64.dp).scrubbable(duration, a).semantics { contentDescription = "موضع التشغيل" }, 48, (position.toFloat() / duration).coerceIn(0f, 1f))
                    Text(formatDuration(s.durationMs), color = c.subText, fontSize = 16.sp, fontFamily = FaceFonts.mono)
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill("ترجمة: ${subLabel(s)}", true, c.text, Color(0xFF0A0820), c.line, 50.dp, true, a.subtitles)
                Pill("صوت: ${audioLabel(s)}", false, c.accent, c.text, c.line, 50.dp, onClick = a.audio)
                Pill("الصورة والصوت", false, c.accent, c.text, c.line, 50.dp, onClick = a.effects)
                Pill("×${s.speed}", false, c.accent, c.text, c.line, 50.dp, onClick = a.speed)
                Pill("أدوات · A–B", false, c.accent, c.text, c.line, 50.dp, onClick = a.tools)
                Text(timeText(position, s.durationMs), color = c.subText, fontSize = 11.sp, fontFamily = FaceFonts.mono, modifier = Modifier.padding(horizontal = 8.dp))
                a.next?.let { Pill("التالي", true, violet, Color.White, c.line, 50.dp, true, it) }
            }
        }
    }
}

// ───────────── ٣ · سكون ─────────────

@Composable
private fun CalmChrome(title: String, s: PlaybackState, position: Long, a: ChromeActions) {
    val c = LocalAura.current
    val ripple by faceLoop(1800)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x73000000), Color.Transparent, Color.Transparent, Color(0x99000000))))) {
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(horizontal = 44.dp, vertical = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = a.close).semantics { contentDescription = "إغلاق المشغّل" }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, null, tint = c.text, modifier = Modifier.size(22.dp))
            }
            Text(title, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Light, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("صورة داخل صورة", color = c.subText, fontSize = 13.sp, fontWeight = FontWeight.Light, modifier = Modifier.clickable(onClick = a.pip).padding(10.dp))
            Text("قفل", color = c.subText, fontSize = 13.sp, fontWeight = FontWeight.Light, modifier = Modifier.clickable(onClick = a.lock).padding(10.dp))
        }
        Column(Modifier.align(Alignment.CenterStart).padding(start = 44.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf("الترجمة" to a.subtitles, "الصوت" to a.audio, "الصورة" to a.effects, "السرعة" to a.speed, "الأبعاد" to a.aspect, "المزيد" to a.tools).forEachIndexed { i, (label, go) ->
                Row(Modifier.height(44.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = go).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(if (i == 0 && s.subtitleTracks.any { it.selected }) c.accent else Color.Transparent))
                    Text(label, color = if (i == 0) c.text else Color(0xFFA9ACB1), fontSize = 14.sp, fontWeight = FontWeight.Light)
                }
            }
            a.next?.let { go ->
                Text("التالي", color = c.accent, fontSize = 14.sp, modifier = Modifier.height(44.dp).clickable(onClick = go).padding(start = 22.dp, top = 12.dp))
            }
        }
        Ltr { Box(Modifier.fillMaxSize()) {
            Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(64.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(CircleShape).clickable { a.seekBy(-Prefs.seekSeconds) }.semantics { contentDescription = "رجوع ${Prefs.seekSeconds} ثوان" }, contentAlignment = Alignment.Center) {
                    Text("−${Prefs.seekSeconds}", color = Color(0xB3ECEAE4), fontSize = 14.sp, fontWeight = FontWeight.Light, fontFamily = FaceFonts.mono)
                }
                Box(contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(130.dp)) { drawCircle(Color(0xFFECEAE4).copy(alpha = .5f * (1f - ripple)), size.minDimension / 2 * (.4f + .6f * ripple), style = Stroke(2f)) }
                    Box(Modifier.size(84.dp).clip(CircleShape).background(Color(0x59101113)).border(1.dp, Color(0x66ECEAE4), CircleShape).clickable(onClick = a.togglePause)
                        .semantics { contentDescription = if (s.paused) "تشغيل" else "إيقاف مؤقت" }, contentAlignment = Alignment.Center) {
                        Icon(if (s.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null, tint = c.text, modifier = Modifier.size(26.dp))
                    }
                }
                Box(Modifier.size(56.dp).clip(CircleShape).clickable { a.seekBy(Prefs.seekSeconds) }.semantics { contentDescription = "تقديم ${Prefs.seekSeconds} ثوان" }, contentAlignment = Alignment.Center) {
                    Text("+${Prefs.seekSeconds}", color = Color(0xB3ECEAE4), fontSize = 14.sp, fontWeight = FontWeight.Light, fontFamily = FaceFonts.mono)
                }
            }
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 56.dp, vertical = 36.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                val duration = s.durationMs.coerceAtLeast(1L)
                val frac = (position.toFloat() / duration).coerceIn(0f, 1f)
                Text(timeText(position, s.durationMs), color = c.text, fontSize = 13.sp, fontWeight = FontWeight.Light, fontFamily = FaceFonts.mono)
                Box(Modifier.weight(1f).height(28.dp).scrubbable(duration, a).semantics { contentDescription = "موضع التشغيل" }.drawBehind {
                    val y = size.height / 2
                    drawLine(Color(0x40ECEAE4), Offset(0f, y), Offset(size.width, y), 2f)
                    drawLine(Color(0xFFECEAE4), Offset(0f, y), Offset(size.width * frac, y), 2f)
                    drawCircle(Color(0xFFECEAE4), 9f, Offset(size.width * frac, y))
                })
                Text("-${formatDuration((s.durationMs - position).coerceAtLeast(0))}", color = Color(0xFFA9ACB1), fontSize = 13.sp, fontWeight = FontWeight.Light, fontFamily = FaceFonts.mono)
            }
        } }
    }
}
