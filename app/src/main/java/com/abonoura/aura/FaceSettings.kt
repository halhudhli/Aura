package com.abonoura.aura

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One group of settings, drawn by whichever interface is chosen. */
class SettingsPart(val title: String, val content: @Composable () -> Unit)

/** «واجهة التطبيق»: the three interfaces and the classic one, each a small live card. */
@Composable
fun FacePicker() {
    val c = LocalAura.current
    val shine by faceLoop(3500)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("واجهة التطبيق", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Text("تتبدل الرئيسية وصفحة المجلد والمشغّل والإعدادات فوراً.", color = c.subText, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AuraFace.entries.forEach { face ->
                val on = Prefs.face == face
                val fc = face.colors()
                Column(
                    Modifier.width(176.dp).height(132.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (face == AuraFace.Classic) Brush.linearGradient(listOf(Color(0xFF080B15), Color(0xFF24205A))) else fc.background)
                        .border(if (on) 2.dp else 1.dp, if (on) c.accent else c.line, RoundedCornerShape(10.dp))
                        .drawBehind {
                            if (on) drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = .10f), Color.Transparent),
                                start = Offset(size.width * (shine * 2.4f - .7f), 0f), end = Offset(size.width * (shine * 2.4f - .3f), size.height)))
                        }
                        .clickable(role = Role.RadioButton) { Prefs.putFace(face) }.semantics { contentDescription = face.label; selected = on }.padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(if (on) "مُفعّلة" else " ", color = fc.accent, fontSize = 10.sp, fontFamily = FaceFonts.mono, letterSpacing = 2.sp)
                    Text(face.label, color = fc.text, fontSize = 22.sp, fontWeight = if (face == AuraFace.Wave) FontWeight.Black else FontWeight.Bold,
                        fontFamily = when (face) { AuraFace.Cinema -> FaceFonts.amiri; AuraFace.Wave -> FaceFonts.alexandria; AuraFace.Calm -> FaceFonts.plex; AuraFace.Classic -> null })
                    Text(face.blurb, color = fc.subText, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun FaceSettingsFrame(face: AuraFace, parts: List<SettingsPart>, onBack: () -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val part = parts[selected.coerceIn(0, parts.lastIndex)]
    when (face) {
        AuraFace.Cinema -> CinemaSettings(parts, selected, { selected = it }, part, onBack)
        AuraFace.Wave -> WaveSettings(parts, selected, { selected = it }, part, onBack)
        else -> CalmSettings(parts, selected, { selected = it }, part, onBack)
    }
}

@Composable
private fun PartBody(parts: List<SettingsPart>, selected: Int, modifier: Modifier) {
    AnimatedContent(selected, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "part", modifier = modifier) { i ->
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) { parts[i.coerceIn(0, parts.lastIndex)].content() }
    }
}

private val roman = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII")

// ───────────── ١ · قاعة العرض ─────────────

@Composable
private fun CinemaSettings(parts: List<SettingsPart>, selected: Int, select: (Int) -> Unit, part: SettingsPart, onBack: () -> Unit) {
    val c = LocalAura.current
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val wide = maxWidth >= 840.dp
        if (wide) Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(320.dp).fillMaxHeight().drawBehind { drawLine(c.line, Offset(0f, 0f), Offset(0f, size.height), 1f) }.padding(horizontal = 32.dp, vertical = 30.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TopIcon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", onBack)
                Text("AURA · البرنامج", color = c.accent, fontSize = 11.sp, fontFamily = FaceFonts.mono, letterSpacing = 3.sp)
                Text("الإعدادات", color = c.text, fontSize = 40.sp, fontFamily = FaceFonts.amiri, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 18.dp))
                parts.forEachIndexed { i, p ->
                    val on = i == selected
                    Row(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(6.dp)).background(if (on) c.accent.copy(alpha = .08f) else Color.Transparent)
                        .clickable(role = Role.Tab) { select(i) }.semantics { this.selected = on }.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(roman[i], color = if (on) c.accent else Color(0xFF5D6876), fontSize = 12.sp, fontFamily = FaceFonts.mono, modifier = Modifier.width(30.dp))
                        Text(p.title, color = if (on) c.text else Color(0xFFC9D2DC), fontSize = 16.sp)
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 48.dp, vertical = 40.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Text(part.title, color = c.text, fontSize = 30.sp, fontFamily = FaceFonts.amiri)
                PartBody(parts, selected, Modifier.weight(1f))
            }
        } else Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TopIcon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", onBack)
                Text("الإعدادات", color = c.text, fontSize = 32.sp, fontFamily = FaceFonts.amiri, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                parts.forEachIndexed { i, p -> Chip("${roman[i]} · ${p.title}", i == selected) { select(i) } }
            }
            PartBody(parts, selected, Modifier.weight(1f))
        }
    }
}

// ───────────── ٢ · الموجة ─────────────

@Composable
private fun WaveSettings(parts: List<SettingsPart>, selected: Int, select: (Int) -> Unit, part: SettingsPart, onBack: () -> Unit) {
    val c = LocalAura.current
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val wide = maxWidth >= 840.dp
        val nav: @Composable () -> Unit = {
            parts.forEachIndexed { i, p ->
                val on = i == selected
                Text(p.title + if (on) "." else "", color = if (on) c.text else Color(0xFF5D5490), fontSize = if (wide) 40.sp else 26.sp, lineHeight = if (wide) 48.sp else 32.sp,
                    fontWeight = if (on) FontWeight.Black else FontWeight.Light,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Tab) { select(i) }.semantics { this.selected = on }.padding(vertical = 4.dp, horizontal = 4.dp))
            }
        }
        if (wide) Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(400.dp).fillMaxHeight().padding(horizontal = 48.dp, vertical = 32.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 18.dp)) {
                    WaveCircle(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", onBack)
                    Text("AURA", color = c.accent, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                }
                nav()
            }
            PartBody(parts, selected, Modifier.weight(1f).fillMaxHeight().padding(top = 48.dp, bottom = 40.dp, end = 48.dp)
                .clip(RoundedCornerShape(28.dp)).background(c.card).padding(28.dp))
        } else Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WaveCircle(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", onBack)
                Text("الإعدادات", color = c.text, fontSize = 30.sp, fontWeight = FontWeight.Black)
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) { nav() }
            PartBody(parts, selected, Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(c.card).padding(20.dp))
        }
    }
}

// ───────────── ٣ · سكون ─────────────

@Composable
private fun CalmSettings(parts: List<SettingsPart>, selected: Int, select: (Int) -> Unit, part: SettingsPart, onBack: () -> Unit) {
    val c = LocalAura.current
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val wide = maxWidth >= 840.dp
        val side = if (wide) 96.dp else 24.dp
        Column(Modifier.fillMaxSize().padding(horizontal = side, vertical = if (wide) 40.dp else 20.dp), verticalArrangement = Arrangement.spacedBy(if (wide) 40.dp else 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (wide) 36.dp else 16.dp)) {
                CalmLink("→") { onBack() }
                Text("الإعدادات", color = c.text, fontSize = 34.sp, fontWeight = FontWeight.ExtraLight)
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    parts.forEachIndexed { i, p ->
                        val on = i == selected
                        Text(p.title, color = if (on) c.text else c.subText, fontSize = 15.sp, fontWeight = if (on) FontWeight.Normal else FontWeight.Light,
                            modifier = Modifier.clickable(role = Role.Tab) { select(i) }.semantics { this.selected = on }
                                .drawBehind { if (on) drawLine(c.accent, Offset(0f, size.height), Offset(size.width, size.height), 2f) }.padding(vertical = 10.dp))
                    }
                }
            }
            PartBody(parts, selected, Modifier.weight(1f).widthIn(max = 760.dp))
        }
        if (wide) Canvas(Modifier.align(Alignment.BottomStart).padding(48.dp).size(8.dp)) { drawCircle(c.accent) }
    }
}
