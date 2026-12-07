package com.abonoura.aura

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One folder seen as a series: its files in order, what was watched, and where to continue. */
class FolderModel(val name: String, val items: List<LibraryItem>) {
    private val history = Prefs.history().associateBy { it.source }
    fun entry(item: LibraryItem): HistoryEntry? = history[item.source]
    fun watched(item: LibraryItem): Boolean = entry(item)?.let { it.durationMs > 0 && it.positionMs >= it.durationMs - 3000 } ?: false
    fun fraction(item: LibraryItem): Float = entry(item)?.let { (it.positionMs.toFloat() / it.durationMs.coerceAtLeast(1)).coerceIn(0f, 1f) } ?: 0f
    val next: LibraryItem? = items.firstOrNull { entry(it) != null && !watched(it) } ?: items.firstOrNull { !watched(it) } ?: items.firstOrNull()
    val watchedCount = items.count { watched(it) }
    fun duration(item: LibraryItem) = item.durationMs.takeIf { it > 0 } ?: entry(item)?.durationMs ?: 0L
    fun request(item: LibraryItem) = PlayRequest(item.source, item.title, startMs = entry(item)?.takeIf { !watched(item) }?.positionMs ?: 0L,
        queue = items.map { QueueItem(it.source, it.title) })
}

@Composable
fun FaceFolderPage(face: AuraFace, model: FolderModel, onBack: () -> Unit, onPlay: (PlayRequest) -> Unit) {
    when (face) {
        AuraFace.Cinema -> CinemaFolder(model, onBack, onPlay)
        AuraFace.Wave -> WaveFolder(model, onBack, onPlay)
        else -> CalmFolder(model, onBack, onPlay)
    }
}

private fun minutes(ms: Long) = if (ms > 0) "${arabicDigits((ms / 60000).coerceAtLeast(1).toString())} د" else ""
private fun number(i: Int) = arabicDigits("%02d".format(i + 1))
private fun quality(item: LibraryItem) = when {
    item.height >= 2000 || item.width >= 3800 -> "4K"
    item.height >= 1000 || item.width >= 1900 -> "1080p"
    item.height >= 700 || item.width >= 1260 -> "720p"
    item.height > 0 -> "${item.height}p"
    else -> ""
}
private fun sizeLabel(bytes: Long) = when {
    bytes >= 1L shl 30 -> String.format(java.util.Locale.US, "%.1f GB", bytes / 1073741824.0)
    bytes > 0 -> "${bytes / 1048576} MB"
    else -> ""
}

@Composable
private fun BackCircle(onBack: () -> Unit, border: Color, tint: Color) {
    Box(Modifier.size(46.dp).clip(CircleShape).border(1.dp, border, CircleShape).background(Color(0x8006080F)).clickable(onClick = onBack).semantics { contentDescription = "رجوع" },
        contentAlignment = Alignment.Center) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = tint, modifier = Modifier.size(20.dp)) }
}

// ───────────── ١ · قاعة العرض ─────────────

@Composable
private fun CinemaFolder(m: FolderModel, onBack: () -> Unit, onPlay: (PlayRequest) -> Unit) {
    val c = LocalAura.current; val gold = AuraFace.Cinema.tone().gold
    val pan by faceLoop(30000, reverse = true)
    val next = m.next
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        Box(Modifier.fillMaxWidth().height(380.dp).graphicsLayer { scaleX = 1.12f; scaleY = 1.12f; translationX = (pan - .5f) * 60f }) {
            if (next != null) LibraryArtwork(next, Modifier.fillMaxSize())
        }
        Box(Modifier.fillMaxWidth().height(381.dp).background(Brush.verticalGradient(listOf(Color(0x3306080F), Color(0xBF06080F), Color(0xFF06080F)))))
        Box(Modifier.fillMaxWidth().height(30.dp).background(Color.Black))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = if (wide) 40.dp else 18.dp)) {
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BackCircle(onBack, c.text.copy(alpha = .2f), c.text)
                Text(m.name, color = c.subText, fontSize = 11.sp, fontFamily = FaceFonts.mono, letterSpacing = 2.sp, maxLines = 1)
            }
            Row(Modifier.fillMaxSize().padding(top = if (wide) 70.dp else 40.dp, bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                            Text("مجلد · ${arabicDigits(m.items.size.toString())} ملفات · مُشاهد ${arabicDigits(m.watchedCount.toString())}", color = gold, fontSize = 12.sp, fontFamily = FaceFonts.mono, letterSpacing = 1.sp)
                            Text(m.name, color = c.text, fontSize = 56.sp, lineHeight = 60.sp, fontFamily = FaceFonts.amiri, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (next != null) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                val e = m.entry(next)
                                CinemaButton(if (e != null && !m.watched(next)) "متابعة ${number(m.items.indexOf(next))} · ${remainingLabel(e)}" else "تشغيل ${number(m.items.indexOf(next))}", Icons.Rounded.PlayArrow, true) { onPlay(m.request(next)) }
                                CinemaButton("من الأول", null, false) { onPlay(m.request(m.items.first()).copy(startMs = 1L)) }
                            }
                        }
                    }
                    itemsIndexed(m.items, key = { _, it -> it.source }) { i, item ->
                        val current = item == next; val done = m.watched(item)
                        Row(
                            Modifier.fillMaxWidth().riseIn(40 * i.coerceAtMost(10)).clip(RoundedCornerShape(6.dp))
                                .then(if (current) Modifier.background(c.accent.copy(alpha = .07f)).border(1.dp, c.accent.copy(alpha = .25f), RoundedCornerShape(6.dp)) else Modifier)
                                .clickable { onPlay(m.request(item)) }.padding(horizontal = 8.dp, vertical = 6.dp).graphicsLayer { alpha = if (done && !current) .6f else 1f },
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(Modifier.width(100.dp).height(56.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF151A26))) {
                                LibraryArtwork(item, Modifier.fillMaxSize())
                                if (m.fraction(item) > 0f && !done) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = .2f))) {
                                    Box(Modifier.fillMaxHeight().fillMaxWidth(m.fraction(item)).background(c.accent))
                                }
                            }
                            Text(number(i), color = c.accent, fontSize = 12.sp, fontFamily = FaceFonts.mono, modifier = Modifier.width(30.dp))
                            Text(item.title, color = c.text, fontSize = 15.sp, fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(if (current && m.entry(item) != null) "يُستكمل" else minutes(m.duration(item)), color = if (current) gold else c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono)
                            if (done) Icon(Icons.Rounded.Check, "مُشاهدة", tint = c.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (wide && next != null) Column(
                    Modifier.width(340.dp).align(Alignment.Bottom).clip(RoundedCornerShape(8.dp)).border(1.dp, c.line, RoundedCornerShape(8.dp)).background(Color(0xD10A0D16)).padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("بطاقة الملف", color = c.text, fontSize = 22.sp, fontFamily = FaceFonts.amiri)
                    Text(next.title, color = c.subText, fontSize = 11.sp, fontFamily = FaceFonts.mono, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    listOf("الجودة" to quality(next), "المدة" to minutes(m.duration(next)), "الحجم" to sizeLabel(next.sizeBytes), "المصدر" to next.folder)
                        .filter { it.second.isNotBlank() }.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                pair.forEach { (k, v) -> Column(Modifier.weight(1f)) {
                                    Text(k, color = c.subText, fontSize = 11.sp); Text(v, color = c.text, fontSize = 13.sp, fontFamily = FaceFonts.mono, maxLines = 1)
                                } }
                            }
                        }
                }
            }
        }
    }
}

// ───────────── ٢ · الموجة ─────────────

@Composable
private fun WaveFolder(m: FolderModel, onBack: () -> Unit, onPlay: (PlayRequest) -> Unit) {
    val c = LocalAura.current; val violet = AuraFace.Wave.tone().violet
    val float by faceLoop(3000, rest = .5f, reverse = true)
    val next = m.next
    val longest = m.items.maxOfOrNull { m.duration(it) }?.coerceAtLeast(1L) ?: 1L
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val wide = maxWidth >= 840.dp
        Canvas(Modifier.align(Alignment.TopStart).padding(start = 0.dp).size(620.dp).graphicsLayer { translationX = -160f; translationY = -120f }) {
            drawCircle(violet.copy(alpha = .12f), size.minDimension / 2 - 30f, style = androidx.compose.ui.graphics.drawscope.Stroke(60f))
            drawCircle(c.accent.copy(alpha = .10f), size.minDimension / 2 - 140f, style = androidx.compose.ui.graphics.drawscope.Stroke(30f))
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = if (wide) 48.dp else 20.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                WaveCircle(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", onBack)
                Text("المكتبة ← المجلدات", color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono, letterSpacing = 1.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(40.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(m.name, color = c.text, fontSize = if (wide) 110.sp else 64.sp, lineHeight = if (wide) 104.sp else 64.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        next?.let { quality(it) }?.takeIf { it.isNotBlank() }?.let { q -> WavePill(q, true) }
                        WavePill("${arabicDigits(m.items.size.toString())} ملفات", false)
                        WavePill("مُشاهد ${arabicDigits(m.watchedCount.toString())}", false)
                    }
                }
                if (wide && next != null) Column(Modifier.width(380.dp).clip(RoundedCornerShape(28.dp)).background(c.card).padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    val e = m.entry(next)
                    Text(if (e != null) "● توقف عند ${formatDuration(e.positionMs)}" else "● التالي", color = c.accent, fontSize = 12.sp, fontFamily = FaceFonts.mono, letterSpacing = 2.sp)
                    Text("الملف ${number(m.items.indexOf(next))}", color = c.text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    Text(next.title, color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Light, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.line)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(m.fraction(next)).background(Brush.horizontalGradient(listOf(violet, c.accent))))
                    }
                    Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(50)).background(c.accent).clickable { onPlay(m.request(next)) }, contentAlignment = Alignment.Center) {
                        Text(if (e != null) "متابعة" else "تشغيل", color = c.onAccent, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            if (!wide && next != null) Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(50)).background(c.accent).clickable { onPlay(m.request(next)) }, contentAlignment = Alignment.Center) {
                Text("متابعة الملف ${number(m.items.indexOf(next))}", color = c.onAccent, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("الملفات", color = c.text, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("ارتفاع كل عمود = المدة · المضيء = لم يُشاهد", color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono, modifier = Modifier.padding(bottom = 6.dp))
            }
            Row(Modifier.fillMaxWidth().height(250.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Bottom) {
                m.items.forEachIndexed { i, item ->
                    val grow = remember { Animatable(if (Prefs.reduceMotion) 1f else 0f) }
                    LaunchedEffect(Unit) { kotlinx.coroutines.delay(40L * i.coerceAtMost(20)); grow.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
                    val done = m.watched(item); val current = item == next
                    val h = (90 + 110 * (m.duration(item).toFloat() / longest)).dp
                    Column(
                        Modifier.width(64.dp).clickable { onPlay(m.request(item)) }.graphicsLayer { if (current) translationY = -6f * float }.semantics { contentDescription = "الملف ${i + 1}: ${item.title}" },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(Modifier.fillMaxWidth().height(h).graphicsLayer { scaleY = grow.value; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f) }
                            .clip(RoundedCornerShape(14.dp, 14.dp, 4.dp, 4.dp))
                            .background(when { current -> Brush.verticalGradient(listOf(c.accent, c.accent, violet)); done -> Brush.verticalGradient(listOf(c.line, c.line)); else -> Brush.verticalGradient(listOf(c.accent, c.accent)) })
                            .then(if (current) Modifier.border(3.dp, c.text, RoundedCornerShape(14.dp, 14.dp, 4.dp, 4.dp)) else Modifier))
                        Text("${number(i)} · ${if (current) "الآن" else minutes(m.duration(item))}", color = if (current) c.text else c.subText, fontSize = 11.sp, fontFamily = FaceFonts.mono, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun WavePill(text: String, strong: Boolean) {
    val c = LocalAura.current
    Text(text, color = if (strong) c.onAccent else c.text, fontSize = 13.sp, fontWeight = if (strong) FontWeight.ExtraBold else FontWeight.Normal,
        modifier = Modifier.height(34.dp).clip(RoundedCornerShape(50)).then(if (strong) Modifier.background(c.accent) else Modifier.border(2.dp, c.line, RoundedCornerShape(50)))
            .padding(horizontal = 14.dp, vertical = 7.dp))
}

// ───────────── ٣ · سكون ─────────────

@Composable
private fun CalmFolder(m: FolderModel, onBack: () -> Unit, onPlay: (PlayRequest) -> Unit) {
    val c = LocalAura.current
    val next = m.next
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val wide = maxWidth >= 840.dp
        val info: @Composable (Modifier) -> Unit = { mod ->
            Column(mod, verticalArrangement = Arrangement.spacedBy(22.dp)) {
                Text("→  المكتبة · المجلدات", color = c.subText, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onBack).padding(vertical = 12.dp))
                Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF2A2D33))) { next?.let { LibraryArtwork(it, Modifier.fillMaxSize()) } }
                Text(m.name, color = c.text, fontSize = 52.sp, lineHeight = 58.sp, fontWeight = FontWeight.ExtraLight, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(Modifier.weight(1f)) { Text("الملفات", color = c.subText, fontSize = 13.sp, fontWeight = FontWeight.Light); Text("${arabicDigits(m.items.size.toString())} · مُشاهد ${arabicDigits(m.watchedCount.toString())}", color = c.text, fontSize = 13.sp) }
                    Column(Modifier.weight(1f)) { Text("الجودة", color = c.subText, fontSize = 13.sp, fontWeight = FontWeight.Light); Text(next?.let { quality(it) }?.ifBlank { "—" } ?: "—", color = c.text, fontSize = 13.sp, fontFamily = FaceFonts.mono) }
                }
                if (next != null) Row(
                    Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(50)).border(1.dp, c.accent, RoundedCornerShape(50)).clickable { onPlay(m.request(next)) },
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = c.accent, modifier = Modifier.size(16.dp))
                    Text(if (m.entry(next) != null) "متابعة الملف ${number(m.items.indexOf(next))}" else "تشغيل الملف ${number(m.items.indexOf(next))}", color = c.accent, fontSize = 15.sp)
                }
            }
        }
        val list: @Composable (Modifier) -> Unit = { mod ->
            LazyColumn(mod) {
                item {
                    Row(Modifier.fillMaxWidth().height(44.dp).padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("الملفات", color = c.subText, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text("${arabicDigits(m.watchedCount.toString())} / ${arabicDigits(m.items.size.toString())}", color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono, fontWeight = FontWeight.Light)
                    }
                }
                itemsIndexed(m.items, key = { _, it -> it.source }) { i, item ->
                    val done = m.watched(item); val current = item == next
                    Column(
                        Modifier.fillMaxWidth().riseIn(50 * i.coerceAtMost(10)).drawBehind { drawLine(c.line, Offset(0f, 0f), Offset(size.width, 0f), 1f) }
                            .clickable { onPlay(m.request(item)) }.padding(vertical = if (current) 16.dp else 0.dp).heightIn(min = 58.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    ) {
                        Row(Modifier.heightIn(min = if (current) 0.dp else 58.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            Text(number(i), color = if (current) c.accent else if (done) Color(0xFF5F6268) else c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono, modifier = Modifier.width(28.dp))
                            Text(item.title, color = if (done && !current) Color(0xFF5F6268) else c.text, fontSize = if (current) 19.sp else 17.sp, fontWeight = if (current) FontWeight.Normal else FontWeight.Light,
                                textDecoration = if (done && !current) TextDecoration.LineThrough else null, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(if (current) m.entry(item)?.let { formatDuration(it.positionMs) } ?: "التالي" else minutes(m.duration(item)),
                                color = if (current) c.accent else c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono)
                        }
                        if (current && m.fraction(item) > 0f) Box(Modifier.padding(start = 52.dp).fillMaxWidth().height(1.dp).background(Color(0xFF2A2C30))) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth(m.fraction(item)).background(c.accent))
                        }
                    }
                }
            }
        }
        if (wide) Row(Modifier.fillMaxSize().padding(vertical = 44.dp)) {
            info(Modifier.width(520.dp).padding(start = 96.dp, end = 40.dp).verticalScroll(rememberScrollState()))
            list(Modifier.weight(1f).padding(start = 56.dp, end = 96.dp))
        } else Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp)) {
            info(Modifier.fillMaxWidth())
            Spacer(Modifier.height(24.dp))
            list(Modifier.weight(1f))
        }
    }
}
