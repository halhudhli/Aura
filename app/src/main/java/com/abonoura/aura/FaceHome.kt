package com.abonoura.aura

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

/** The home of the chosen face. */
@Composable
fun FaceHome(face: AuraFace, data: HomeData, actions: HomeActions) {
    when (face) {
        AuraFace.Cinema -> CinemaHome(data, actions)
        AuraFace.Wave -> WaveHome(data, actions)
        AuraFace.Calm -> CalmHome(data, actions)
        AuraFace.Classic -> Unit
    }
}

/** Content rises softly into place the first time it shows. */
@Composable
fun Modifier.riseIn(delayMs: Int = 0): Modifier {
    if (Prefs.reduceMotion) return this
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(delayMs.toLong()); a.animateTo(1f, tween(650)) }
    return graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 28f }
}

private val navItems: List<Triple<String, ImageVector, Int>> = listOf(
    Triple("الرئيسية", Icons.Rounded.Home, 0),
    Triple("الملفات", Icons.Rounded.Folder, 1),
    Triple("الصوت", Icons.Rounded.Headphones, 2),
    Triple("البث", Icons.Rounded.LiveTv, 3),
)

@Composable
private fun NavIcon(icon: ImageVector, label: String, selected: Boolean, accent: Color, muted: Color, size: Dp = 56.dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(16.dp)).background(if (selected) accent.copy(alpha = .14f) else Color.Transparent)
            .clickable(onClickLabel = label, role = Role.Tab, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = if (selected) accent else muted, modifier = Modifier.size(24.dp)) }
}

/** A thumbnail with a progress line and an optional label in the corner. */
@Composable
private fun Still(item: LibraryItem?, modifier: Modifier, progress: Float? = null, corner: String? = null, shape: RoundedCornerShape = RoundedCornerShape(4.dp), accent: Color) {
    Box(modifier.clip(shape).background(Color(0xFF151A26))) {
        if (item != null) LibraryArtwork(item, Modifier.fillMaxSize())
        if (progress != null) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = .2f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(accent))
        }
        if (corner != null) Text(corner, color = Color.White, fontSize = 10.sp, fontFamily = FaceFonts.mono,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).clip(RoundedCornerShape(3.dp)).background(Color.Black.copy(alpha = .6f)).padding(horizontal = 6.dp, vertical = 2.dp))
    }
}

private fun HistoryEntry.fraction() = (positionMs.toFloat() / durationMs.coerceAtLeast(1)).coerceIn(0f, 1f)

// ───────────────────────────── ١ · قاعة العرض ─────────────────────────────

@Composable
private fun CinemaHome(d: HomeData, a: HomeActions) {
    val c = LocalAura.current
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val wide = maxWidth >= 840.dp
        Row(Modifier.fillMaxSize()) {
            if (wide) Column(
                Modifier.width(88.dp).fillMaxHeight().background(Color(0xE606080F)).padding(vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AuraMark(40.dp)
                Spacer(Modifier.height(14.dp))
                navItems.forEach { (label, icon, tab) -> NavIcon(icon, label, tab == 0, c.accent, c.subText) { a.openTab(tab) } }
                NavIcon(Icons.Rounded.Dns, "الشبكة", false, c.accent, c.subText) { a.openNetwork() }
                Spacer(Modifier.weight(1f))
                NavIcon(Icons.Rounded.Settings, "الإعدادات", false, c.accent, c.subText) { a.openSettings() }
            }
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(horizontal = if (wide) 40.dp else 18.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("AURA · قاعة العرض", color = c.accent, fontSize = 11.sp, fontFamily = FaceFonts.mono, letterSpacing = 3.sp)
                        Text("مساء العرض", color = c.text, fontSize = 34.sp, fontFamily = FaceFonts.amiri, fontWeight = FontWeight.Bold)
                    }
                    if (wide) SearchPill(Modifier.width(320.dp), "بحث في الملفات والقنوات", a.search)
                    else NavIcon(Icons.Rounded.Settings, "الإعدادات", false, c.accent, c.subText, 48.dp) { a.openSettings() }
                }
                if (!wide) SearchPill(Modifier.fillMaxWidth(), "بحث في الملفات والقنوات", a.search)
                CinemaMarquee(d, a, if (wide) 330.dp else 300.dp, wide)
                if (d.history.size > 1 || d.folders.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CinemaHeading(if (d.history.size > 1) "تُستكمل من حيث توقفت" else "المجلدات والمسلسلات") { a.openTab(1) }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        d.history.drop(1).forEachIndexed { i, (entry, item) ->
                            Column(Modifier.width(252.dp).riseIn(60 * i).clickable { a.play(PlayRequest(entry.source, entry.title, startMs = entry.positionMs)) }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Still(item, Modifier.fillMaxWidth().height(142.dp), entry.fraction(), remainingLabel(entry), accent = c.accent)
                                Text(entry.title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.folder, color = c.subText, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                        d.folders.forEachIndexed { i, f ->
                            Column(Modifier.width(252.dp).riseIn(60 * (i + d.history.size)).clickable { a.openFolder(f.name) }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Still(f.cover, Modifier.fillMaxWidth().height(142.dp), f.watched.toFloat() / f.count, "${arabicDigits(f.count.toString())} ملفات", accent = c.accent)
                                Text(f.name, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("مُشاهد ${arabicDigits(f.watched.toString())} من ${arabicDigits(f.count.toString())}", color = c.subText, fontSize = 12.sp)
                            }
                        }
                        CinemaLiveCard(d, a)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CinemaCount("فيديو", d.videos, Modifier.weight(1f)) { a.openTab(1) }
                    CinemaCount("مقطع صوت", d.audio, Modifier.weight(1f)) { a.openTab(2) }
                    CinemaCount("قناة", d.channels, Modifier.weight(1f)) { a.openTab(3) }
                }
                if (!wide) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    navItems.forEach { (label, icon, tab) -> NavIcon(icon, label, tab == 0, c.accent, c.subText, 52.dp) { a.openTab(tab) } }
                }
            }
        }
    }
}

@Composable
fun AuraMark(size: Dp) {
    val c = LocalAura.current
    Canvas(Modifier.size(size).semantics { contentDescription = "أورا" }) {
        val w = this.size.width; val h = this.size.height
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * .5f, h * .15f); lineTo(w * .82f, h * .85f); lineTo(w * .67f, h * .85f); lineTo(w * .5f, h * .45f)
            lineTo(w * .33f, h * .85f); lineTo(w * .18f, h * .85f); close()
        }
        drawPath(p, c.accent)
        drawLine(Color(0xFF8B5CF6), Offset(w * .05f, h * .5f), Offset(w * .15f, h * .5f), strokeWidth = w * .05f)
        drawLine(Color(0xFF8B5CF6), Offset(w * .85f, h * .5f), Offset(w * .95f, h * .5f), strokeWidth = w * .05f)
    }
}

@Composable
private fun SearchPill(modifier: Modifier, hint: String, onSearch: (String) -> Unit) {
    val c = LocalAura.current
    var q by remember { mutableStateOf("") }
    Row(
        modifier.height(46.dp).clip(RoundedCornerShape(50)).border(1.dp, c.text.copy(alpha = .12f), RoundedCornerShape(50)).background(Color.White.copy(alpha = .03f)).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Rounded.Search, null, tint = c.subText, modifier = Modifier.size(18.dp))
        Box(Modifier.weight(1f)) {
            if (q.isEmpty()) Text(hint, color = c.subText, fontSize = 14.sp)
            BasicTextField(q, { q = it }, singleLine = true, textStyle = TextStyle(color = c.text, fontSize = 14.sp, fontFamily = FaceFonts.body(Prefs.face)),
                cursorBrush = SolidColor(c.accent), modifier = Modifier.fillMaxWidth().semantics { contentDescription = "بحث" },
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onSearch(q) }),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search))
        }
    }
}

@Composable
private fun CinemaMarquee(d: HomeData, a: HomeActions, height: Dp, wide: Boolean) {
    val c = LocalAura.current; val tone = AuraFace.Cinema.tone()
    val beam by faceLoop(9000, reverse = true)
    val grain by faceLoop(1200)
    val entry = d.resume
    val item = d.resumeItem ?: d.recent.firstOrNull { it.type == MediaType.Video }
    Box(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(6.dp)).background(Color(0xFF0B0E18))) {
        if (item != null) LibraryArtwork(item, Modifier.fillMaxSize())
        // The projector beam and the dust in it.
        Canvas(Modifier.fillMaxSize()) {
            val apex = Offset(size.width * .5f, -40f)
            val angle = (-7f + 12f * beam) * (PI.toFloat() / 180f)
            val spread = 0.21f
            val len = size.height * 1.4f
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(apex.x, apex.y)
                lineTo(apex.x + len * sin(angle - spread), apex.y + len * kotlin.math.cos(angle - spread))
                lineTo(apex.x + len * sin(angle + spread), apex.y + len * kotlin.math.cos(angle + spread))
                close()
            }
            drawPath(p, Brush.verticalGradient(listOf(c.accent.copy(alpha = .20f), Color.Transparent), startY = 0f, endY = size.height))
            for (i in 0 until 14) {
                val f = ((i * 0.137f + grain * (0.4f + i % 3 * 0.2f)) % 1f)
                val x = size.width * (.44f + (i * 37 % 13) / 100f)
                val y = size.height * (1f - f)
                drawCircle(Color(0xFFBFF8F0).copy(alpha = (sin(f * PI).toFloat() * .7f)), 1.6f, Offset(x, y))
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x8C06080F), Color(0xEB06080F)))))
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(30.dp).background(Color.Black))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(30.dp).background(Color.Black))
        Column(
            Modifier.align(Alignment.CenterStart).padding(horizontal = if (wide) 40.dp else 20.dp).fillMaxWidth(if (wide) .55f else 1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (item == null) {
                Text("الصالة جاهزة", color = c.text, fontSize = 44.sp, fontFamily = FaceFonts.amiri, fontWeight = FontWeight.Bold)
                Text("تُضاف الأفلام والمسلسلات من الملفات أو المجلدات أو الخوادم.", color = c.subText, fontSize = 14.sp)
                CinemaButton("إضافة ملفات", Icons.Rounded.Add, true) { a.addFiles() }
            } else {
                Text(if (entry != null) "يُستكمل العرض · ${remainingLabel(entry)}" else "أُضيف حديثاً", color = tone.gold, fontSize = 12.sp, fontFamily = FaceFonts.mono, letterSpacing = 1.sp)
                Text(entry?.title ?: item.title, color = c.text, fontSize = if (wide) 50.sp else 38.sp, lineHeight = if (wide) 54.sp else 42.sp,
                    fontFamily = FaceFonts.amiri, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(item.folder, color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono, maxLines = 1)
                if (entry != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.width(240.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = .15f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(entry.fraction()).background(c.accent))
                    }
                    Text("${formatDuration(entry.positionMs)} / ${formatDuration(entry.durationMs)}", color = Color(0xFFC9D2DC), fontSize = 12.sp, fontFamily = FaceFonts.mono)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CinemaButton(if (entry != null) "متابعة العرض" else "تشغيل", Icons.Rounded.PlayArrow, true) {
                        a.play(PlayRequest(entry?.source ?: item.source, entry?.title ?: item.title, startMs = entry?.positionMs ?: 0L))
                    }
                    if (entry != null) CinemaButton("من البداية", null, false) { a.play(PlayRequest(entry.source, entry.title, startMs = 1L)) }
                }
            }
        }
    }
}

@Composable
fun CinemaButton(label: String, icon: ImageVector?, primary: Boolean, onClick: () -> Unit) {
    val c = LocalAura.current
    Row(
        Modifier.height(48.dp).clip(RoundedCornerShape(50)).then(if (primary) Modifier.background(c.accent) else Modifier.border(1.dp, c.text.copy(alpha = .25f), RoundedCornerShape(50)))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = if (primary) c.onAccent else c.text, modifier = Modifier.size(18.dp))
        Text(label, color = if (primary) c.onAccent else c.text, fontSize = 15.sp, fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun CinemaHeading(title: String, onAll: () -> Unit) {
    val c = LocalAura.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, color = c.text, fontSize = 24.sp, fontFamily = FaceFonts.amiri)
        Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(c.accent.copy(alpha = .4f), Color.Transparent))))
        Text("عرض الكل", color = c.accent, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAll).padding(10.dp))
    }
}

@Composable
private fun CinemaLiveCard(d: HomeData, a: HomeActions) {
    val c = LocalAura.current
    val t by faceLoop(1000)
    Column(
        Modifier.width(260.dp).height(196.dp).clip(RoundedCornerShape(4.dp)).border(1.dp, c.accent.copy(alpha = .15f), RoundedCornerShape(4.dp))
            .background(c.accent.copy(alpha = .04f)).clickable { a.openTab(3) }.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text(if (d.channels > 0) "القنوات المباشرة" else "البث والقوائم", color = c.accent, fontSize = 11.sp, fontFamily = FaceFonts.mono, letterSpacing = 2.sp)
        Text(if (d.channels > 0) "${arabicDigits(d.channels.toString())} قناة" else "قوائم M3U وXtream", color = c.text, fontSize = 22.sp, fontFamily = FaceFonts.amiri)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.height(18.dp)) {
            repeat(4) { i -> Box(Modifier.width(3.dp).fillMaxHeight(.3f + .7f * kotlin.math.abs(sin((t + i * .27f) * PI.toFloat()))).clip(RoundedCornerShape(2.dp)).background(c.accent)) }
        }
    }
}

@Composable
private fun CinemaCount(label: String, n: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAura.current
    Row(modifier.clip(RoundedCornerShape(4.dp)).border(1.dp, c.line, RoundedCornerShape(4.dp)).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(arabicDigits(n.toString()), color = c.accent, fontSize = 26.sp, fontFamily = FaceFonts.amiri, fontWeight = FontWeight.Bold)
        Text(label, color = c.subText, fontSize = 13.sp, modifier = Modifier.padding(bottom = 5.dp))
    }
}

// ───────────────────────────── ٢ · الموجة ─────────────────────────────

@Composable
fun WaveBars(modifier: Modifier, count: Int = 40, played: Float? = null, alpha: Float = 1f) {
    val c = LocalAura.current; val violet = AuraFace.Wave.tone().violet
    val t by faceLoop(1600)
    Canvas(modifier) {
        val gap = 5f
        val w = (size.width - gap * (count - 1)) / count
        for (i in 0 until count) {
            val base = if (played != null) (0.3f + 0.7f * kotlin.math.abs(sin(i * 1.7f + i * i * .13f))) else
                (0.25f + 0.75f * kotlin.math.abs(sin((t + i * 0.137f) * PI.toFloat())))
            val h = size.height * base
            val x = i * (w + gap)
            val brush = if (played == null) Brush.verticalGradient(listOf(c.accent, violet)) else
                SolidColor(if (i.toFloat() / count <= played) c.accent else c.text.copy(alpha = .25f))
            drawRoundRect(brush, Offset(x, (size.height - h) / 2), Size(w, h), androidx.compose.ui.geometry.CornerRadius(w / 2), alpha = alpha)
        }
    }
}

@Composable
private fun WaveHome(d: HomeData, a: HomeActions) {
    val c = LocalAura.current; val violet = AuraFace.Wave.tone().violet
    val ring by faceLoop(2400)
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val wide = maxWidth >= 840.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = if (wide) 48.dp else 20.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (wide) 26.dp else 14.dp)) {
                Text("AURA", color = c.accent, fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(if (wide) 26.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("الآن" to 0, "ملفات" to 1, "صوت" to 2, "قنوات" to 3).forEach { (label, tab) ->
                        Text(label, color = if (tab == 0) c.text else c.subText, fontSize = 22.sp, fontWeight = if (tab == 0) FontWeight.ExtraBold else FontWeight.Light,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Tab) { a.openTab(tab) }.padding(6.dp)
                                .then(if (tab == 0) Modifier.drawBehind { drawRect(c.accent, Offset(0f, size.height - 6f), Size(size.width, 6f)) } else Modifier))
                    }
                    Text("شبكة", color = c.subText, fontSize = 22.sp, fontWeight = FontWeight.Light, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { a.openNetwork() }.padding(6.dp))
                }
                WaveCircle(Icons.Rounded.Search, "بحث") { a.openTab(1) }
                WaveCircle(Icons.Rounded.Tune, "الإعدادات") { a.openSettings() }
            }
            val entry = d.resume
            val item = d.resumeItem ?: d.recent.firstOrNull { it.type == MediaType.Video }
            Box(Modifier.fillMaxWidth().height(if (wide) 330.dp else 300.dp)) {
                WaveBars(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(220.dp).padding(bottom = 30.dp), alpha = .55f)
                Column(Modifier.fillMaxWidth(if (wide) .75f else 1f)) {
                    Text(if (entry != null) "يُستكمل · ${arabicDigits((entry.fraction() * 100).toInt().toString())}٪ · ${remainingLabel(entry)}" else if (item != null) "أُضيف حديثاً" else "المكتبة فارغة",
                        color = c.accent, fontSize = 13.sp, fontFamily = FaceFonts.mono, letterSpacing = 2.sp)
                    val title = entry?.title ?: item?.title ?: "أورا"
                    Text(title, color = c.text, fontSize = if (wide) 96.sp else 58.sp, lineHeight = if (wide) 96.sp else 60.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(item?.folder ?: "تُضاف الملفات والمجلدات والقوائم من «إضافة».", color = c.subText, fontSize = if (wide) 30.sp else 20.sp, fontWeight = FontWeight.Light, maxLines = 1)
                }
                Box(Modifier.align(Alignment.BottomStart).padding(start = if (wide) 40.dp else 8.dp, bottom = 70.dp).size(132.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        for (k in 0..1) {
                            val f = (ring + k * .5f) % 1f
                            drawCircle(c.accent.copy(alpha = (1f - f) * .8f), size.minDimension / 2 * (.6f + f), style = androidx.compose.ui.graphics.drawscope.Stroke(4f))
                        }
                    }
                    Box(Modifier.size(100.dp).clip(CircleShape).background(c.accent).clickable(onClickLabel = "متابعة التشغيل") {
                        if (item != null) a.play(PlayRequest(entry?.source ?: item.source, entry?.title ?: item.title, startMs = entry?.positionMs ?: 0L)) else a.addFiles()
                    }.semantics { contentDescription = if (item != null) "متابعة التشغيل" else "إضافة ملفات" }, contentAlignment = Alignment.Center) {
                        Icon(if (item != null) Icons.Rounded.PlayArrow else Icons.Rounded.Add, null, tint = c.onAccent, modifier = Modifier.size(44.dp))
                    }
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("المزيد من المكتبة", color = c.text, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("${arabicDigits(d.videos.toString())} فيديو · ${arabicDigits(d.audio.toString())} مقطع صوت · ${arabicDigits(d.channels.toString())} قناة",
                    color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono, modifier = Modifier.padding(bottom = 6.dp))
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.Bottom) {
                val tile = RoundedCornerShape(22.dp, 22.dp, 4.dp, 22.dp)
                d.folders.forEachIndexed { i, f ->
                    Column(Modifier.width(if (i == 0) 300.dp else 220.dp).riseIn(70 * i).clickable { a.openFolder(f.name) }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.fillMaxWidth().height(if (i == 0) 150.dp else 120.dp).clip(tile).background(Brush.verticalGradient(listOf(c.accent, violet)))) {
                            LibraryArtwork(f.cover, Modifier.fillMaxSize().graphicsLayer { alpha = .55f })
                            Text(arabicDigits(f.count.toString()), color = Color(0xFF0A0820), fontSize = 44.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(12.dp))
                        }
                        Text(f.name, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("مُشاهد ${arabicDigits(f.watched.toString())} من ${arabicDigits(f.count.toString())}", color = c.subText, fontSize = 11.sp, fontFamily = FaceFonts.mono)
                    }
                }
                d.history.drop(1).forEachIndexed { i, (entry, item) ->
                    Column(Modifier.width(220.dp).riseIn(70 * (i + d.folders.size)).clickable { a.play(PlayRequest(entry.source, entry.title, startMs = entry.positionMs)) }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Still(item, Modifier.fillMaxWidth().height(120.dp), entry.fraction(), shape = tile, accent = c.accent)
                        Text(entry.title, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(remainingLabel(entry), color = c.subText, fontSize = 11.sp, fontFamily = FaceFonts.mono)
                    }
                }
                Column(
                    Modifier.width(240.dp).height(174.dp).clip(RoundedCornerShape(22.dp)).drawBehind {
                        drawRoundRect(c.line, style = androidx.compose.ui.graphics.drawscope.Stroke(4f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(22.dp.toPx()))
                    }.clickable(role = Role.Button) { a.addFiles() },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                ) {
                    Icon(Icons.Rounded.Add, null, tint = violet, modifier = Modifier.size(34.dp))
                    Text("إضافة ملفات", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun WaveCircle(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = LocalAura.current
    Box(Modifier.size(52.dp).clip(CircleShape).border(2.dp, c.line, CircleShape).clickable(onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = c.text, modifier = Modifier.size(22.dp))
    }
}

// ───────────────────────────── ٣ · سكون ─────────────────────────────

@Composable
private fun CalmHome(d: HomeData, a: HomeActions) {
    val c = LocalAura.current
    val breathe by faceLoop(6000, rest = .5f, reverse = true)
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val wide = maxWidth >= 840.dp
        val side = if (wide) 96.dp else 24.dp
        if (wide) Canvas(Modifier.align(Alignment.TopStart).padding(start = 150.dp, top = 150.dp).size(260.dp)) {
            drawCircle(Brush.radialGradient(listOf(c.accent.copy(alpha = .12f + .1f * breathe), Color.Transparent)), size.minDimension / 2 * (1f + .08f * breathe))
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = side, vertical = 40.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Text("AURA", color = c.subText, fontSize = 13.sp, fontFamily = FaceFonts.mono, fontWeight = FontWeight.Light, letterSpacing = 5.sp, modifier = Modifier.weight(1f))
                CalmLink("بحث") { a.openTab(1) }
                CalmLink("الإعدادات") { a.openSettings() }
            }
            Spacer(Modifier.height(if (wide) 56.dp else 36.dp))
            val entry = d.resume
            val item = d.resumeItem ?: d.recent.firstOrNull { it.type == MediaType.Video }
            Column(Modifier.fillMaxWidth(if (wide) .55f else 1f), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Text(java.text.SimpleDateFormat("EEEE · h:mm a", java.util.Locale("ar")).format(java.util.Date()), color = c.subText, fontSize = 15.sp, fontWeight = FontWeight.Light)
                if (item != null) {
                    Text(
                        androidx.compose.ui.text.buildAnnotatedString {
                            append(if (entry != null) "يُستكمل " else "أُضيف حديثاً ")
                            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Medium)); append(entry?.title ?: item.title); pop()
                            if (entry != null) append("\nمن الدقيقة ${arabicDigits((entry.positionMs / 60000).toString())}.")
                        },
                        color = c.text, fontSize = if (wide) 44.sp else 32.sp, lineHeight = if (wide) 58.sp else 44.sp, fontWeight = FontWeight.ExtraLight, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        Box(Modifier.size(64.dp).clip(CircleShape).border(1.dp, c.accent, CircleShape).clickable(onClickLabel = "متابعة التشغيل") {
                            a.play(PlayRequest(entry?.source ?: item.source, entry?.title ?: item.title, startMs = entry?.positionMs ?: 0L))
                        }.semantics { contentDescription = "متابعة التشغيل" }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = c.accent, modifier = Modifier.size(24.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF2A2C30))) {
                                Box(Modifier.fillMaxHeight().fillMaxWidth(entry?.fraction() ?: 0f).background(c.accent))
                            }
                            Text(if (entry != null) "${remainingLabel(entry)} · ${item.folder}" else item.folder, color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono, fontWeight = FontWeight.Light)
                        }
                    }
                } else {
                    Text("المكتبة هادئة الآن.", color = c.text, fontSize = 44.sp, fontWeight = FontWeight.ExtraLight)
                    CalmLink("إضافة ملفات ←") { a.addFiles() }
                }
            }
            Spacer(Modifier.height(if (wide) 72.dp else 40.dp))
            val rows = listOf(
                Triple("الفيديوهات", d.videos) { a.openTab(1) },
                Triple("الصوتيات", d.audio) { a.openTab(2) },
                Triple("القنوات المباشرة", d.channels) { a.openTab(3) },
                Triple("الخوادم والشبكة", -1) { a.openNetwork() },
            ) + d.folders.take(3).map { f -> Triple(f.name, f.count) { a.openFolder(f.name) } }
            rows.forEachIndexed { i, (label, n, go) ->
                Row(
                    Modifier.fillMaxWidth().height(64.dp).riseIn(100 * i).drawBehind { drawLine(c.line, Offset(0f, 0f), Offset(size.width, 0f), 1f) }.clickable(onClick = go),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Text(arabicDigits("%02d".format(i + 1)), color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono, fontWeight = FontWeight.Light, modifier = Modifier.width(40.dp))
                    Text(label, color = c.text, fontSize = 24.sp, fontWeight = FontWeight.Light, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (n >= 0) Text(arabicDigits(n.toString()), color = c.subText, fontSize = 13.sp, fontFamily = FaceFonts.mono)
                    Text("←", color = c.accent, fontSize = 18.sp)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
        }
    }
}

@Composable
fun CalmLink(label: String, onClick: () -> Unit) {
    val c = LocalAura.current
    Text(label, color = c.subText, fontSize = 14.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 6.dp, vertical = 12.dp))
}
