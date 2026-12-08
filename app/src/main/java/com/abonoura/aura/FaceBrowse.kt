package com.abonoura.aura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Everything the browsing pages (الملفات · الصوت · البث) can do. */
class BrowseActions(
    val openTab: (Int) -> Unit,
    val openSettings: () -> Unit,
    val openNetwork: () -> Unit,
    val openFolder: (String) -> Unit,
    val play: (PlayRequest) -> Unit,
    val playAll: (List<PlayRequest>) -> Unit,
    val addFiles: () -> Unit,
    val addFolder: () -> Unit,
    val openLink: () -> Unit,
    val addPlaylist: () -> Unit,
    val xtream: () -> Unit,
    val epg: () -> Unit,
    val refresh: () -> Unit,
    val updatePlaylist: (SavedPlaylist) -> Unit,
    val deletePlaylist: (SavedPlaylist) -> Unit,
    val requestAccess: (() -> Unit)?,
    val openAudio: () -> Unit,
    val selectPlaylist: (String?) -> Unit,
)

/** The look of one interface, so the browsing pages speak each face's language. */
private class FaceStyle(val face: AuraFace) {
    val title: FontFamily = when (face) { AuraFace.Cinema -> FaceFonts.amiri; AuraFace.Wave -> FaceFonts.alexandria; else -> FaceFonts.plex }
    val titleWeight = when (face) { AuraFace.Cinema -> FontWeight.Bold; AuraFace.Wave -> FontWeight.Black; else -> FontWeight.ExtraLight }
    val titleSize: TextUnit = when (face) { AuraFace.Cinema -> 36.sp; AuraFace.Wave -> 52.sp; else -> 40.sp }
    val sectionSize: TextUnit = when (face) { AuraFace.Cinema -> 24.sp; AuraFace.Wave -> 26.sp; else -> 15.sp }
    val sectionWeight = when (face) { AuraFace.Wave -> FontWeight.ExtraBold; AuraFace.Calm -> FontWeight.Normal; else -> FontWeight.Bold }
    val card: Shape = when (face) { AuraFace.Cinema -> RoundedCornerShape(4.dp); AuraFace.Wave -> RoundedCornerShape(22.dp, 22.dp, 4.dp, 22.dp); else -> RoundedCornerShape(2.dp) }
    val side: Dp = when (face) { AuraFace.Calm -> 96.dp; AuraFace.Wave -> 48.dp; else -> 40.dp }
}

@Composable
fun FaceBrowse(
    face: AuraFace, tab: Int, media: List<LibraryItem>, playlists: List<SavedPlaylist>, openPlaylist: String?, initialSearch: String,
    epgNow: (String) -> String?, loading: Boolean, message: String?, onDismissMessage: () -> Unit, a: BrowseActions,
) {
    val c = LocalAura.current
    val st = remember(face) { FaceStyle(face) }
    var search by rememberSaveable(tab) { mutableStateOf(initialSearch) }
    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        val wide = maxWidth >= 840.dp
        Row(Modifier.fillMaxSize()) {
            if (wide && face == AuraFace.Cinema) CinemaRail(tab, a)
            Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = if (wide) st.side else 18.dp)) {
                FaceTopNav(face, tab, wide, a)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 14.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        if (face == AuraFace.Cinema) Text(listOf("", "AURA · الملفات", "AURA · الصوت", "AURA · البث")[tab], color = c.accent, fontSize = 11.sp, fontFamily = FaceFonts.mono, letterSpacing = 3.sp)
                        Text(listOf("", "الملفات", "الصوت", "البث والقوائم")[tab], color = c.text, fontSize = if (wide) st.titleSize else 30.sp, fontFamily = st.title, fontWeight = st.titleWeight)
                    }
                    if (wide) FaceSearch(st, search, Modifier.width(320.dp)) { search = it }
                }
                if (!wide) FaceSearch(st, search, Modifier.fillMaxWidth().padding(bottom = 10.dp)) { search = it }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FaceChip(st, "فتح ملفات", Icons.Rounded.Add) { a.addFiles() }
                    FaceChip(st, "إضافة مجلد", Icons.Rounded.CreateNewFolder) { a.addFolder() }
                    FaceChip(st, "رابط", Icons.Rounded.Link) { a.openLink() }
                    FaceChip(st, "قائمة M3U / PLS", Icons.Rounded.PlaylistAdd) { a.addPlaylist() }
                    FaceChip(st, "Xtream", Icons.Rounded.LiveTv) { a.xtream() }
                    FaceChip(st, "الشبكة وNAS", Icons.Rounded.Dns) { a.openNetwork() }
                    FaceChip(st, "تحديث", Icons.Rounded.Refresh) { a.refresh() }
                }
                a.requestAccess?.let { req -> FaceChip(st, "السماح بعرض ملفات الجهاز تلقائيًا", Icons.Rounded.Lock, strong = true, onClick = req) ; Spacer(Modifier.height(10.dp)) }
                message?.let { m ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(st.card).background(c.card).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(m, color = c.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Text("إغلاق", color = c.accent, fontSize = 13.sp, modifier = Modifier.clickable(onClick = onDismissMessage).padding(8.dp))
                    }
                }
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom = 8.dp), color = c.accent, trackColor = c.line)
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        1 -> VideosPage(st, media, search, a)
                        2 -> AudioPage(st, media, search, a)
                        else -> StreamsPage(st, playlists, openPlaylist, search, epgNow, a)
                    }
                }
                if (AudioPlayback.title.isNotBlank()) AudioMiniPlayer { a.openAudio() }
            }
        }
    }
}

// ───────────── navigation in each face ─────────────

@Composable
private fun CinemaRail(tab: Int, a: BrowseActions) {
    Column(Modifier.width(88.dp).fillMaxHeight().background(Color(0xE606080F)).padding(vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AuraMark(40.dp)
        Spacer(Modifier.height(14.dp))
        listOf(Triple("الرئيسية", Icons.Rounded.Home, 0), Triple("الملفات", Icons.Rounded.Folder, 1), Triple("الصوت", Icons.Rounded.Headphones, 2), Triple("البث", Icons.Rounded.LiveTv, 3))
            .forEach { (label, icon, t) -> RailIcon(icon, label, t == tab) { a.openTab(t) } }
        RailIcon(Icons.Rounded.Dns, "الشبكة", false) { a.openNetwork() }
        Spacer(Modifier.weight(1f))
        RailIcon(Icons.Rounded.Settings, "الإعدادات", false) { a.openSettings() }
    }
}

@Composable
private fun RailIcon(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val c = LocalAura.current
    Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(if (selected) c.accent.copy(alpha = .14f) else Color.Transparent)
        .clickable(role = Role.Tab, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = if (selected) c.accent else c.subText, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun FaceTopNav(face: AuraFace, tab: Int, wide: Boolean, a: BrowseActions) {
    val c = LocalAura.current
    val items = listOf("الرئيسية" to 0, "الملفات" to 1, "الصوت" to 2, "البث" to 3)
    when {
        face == AuraFace.Cinema && wide -> Spacer(Modifier.height(18.dp))
        face == AuraFace.Wave -> Row(Modifier.fillMaxWidth().padding(top = 22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (wide) 26.dp else 14.dp)) {
            Text("AURA", color = c.accent, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(if (wide) 24.dp else 14.dp)) {
                items.forEach { (label, t) ->
                    Text(label, color = if (t == tab) c.text else c.subText, fontSize = 22.sp, fontWeight = if (t == tab) FontWeight.ExtraBold else FontWeight.Light,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Tab) { a.openTab(t) }.padding(6.dp)
                            .drawBehind { if (t == tab) drawRect(c.accent, Offset(0f, size.height - 6f), androidx.compose.ui.geometry.Size(size.width, 6f)) })
                }
            }
            WaveCircle(Icons.Rounded.Tune, "الإعدادات") { a.openSettings() }
        }
        face == AuraFace.Calm -> Row(Modifier.fillMaxWidth().padding(top = 36.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            Text("AURA", color = c.subText, fontSize = 13.sp, fontFamily = FaceFonts.mono, fontWeight = FontWeight.Light, letterSpacing = 5.sp)
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                items.forEach { (label, t) ->
                    Text(label, color = if (t == tab) c.text else c.subText, fontSize = 15.sp, fontWeight = if (t == tab) FontWeight.Normal else FontWeight.Light,
                        modifier = Modifier.clickable(role = Role.Tab) { a.openTab(t) }.drawBehind { if (t == tab) drawLine(c.accent, Offset(0f, size.height), Offset(size.width, size.height), 2f) }.padding(vertical = 10.dp))
                }
            }
            CalmLink("الإعدادات") { a.openSettings() }
        }
        else -> Row(Modifier.fillMaxWidth().padding(top = 14.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            items.forEach { (label, t) -> FaceChip(FaceStyle(face), label, null, strong = t == tab) { a.openTab(t) } }
            FaceChip(FaceStyle(face), "الإعدادات", Icons.Rounded.Settings) { a.openSettings() }
        }
    }
}

// ───────────── small parts ─────────────

@Composable
private fun FaceChip(st: FaceStyle, label: String, icon: ImageVector?, strong: Boolean = false, onClick: () -> Unit) {
    val c = LocalAura.current
    val shape = if (st.face == AuraFace.Calm) RoundedCornerShape(2.dp) else RoundedCornerShape(50)
    Row(
        Modifier.height(if (st.face == AuraFace.Wave) 46.dp else 40.dp).clip(shape)
            .then(if (strong) Modifier.background(if (st.face == AuraFace.Wave) c.text else c.accent) else Modifier.border(if (st.face == AuraFace.Wave) 2.dp else 1.dp, if (st.face == AuraFace.Calm) c.line else c.text.copy(alpha = .16f), shape))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val ink = if (strong) (if (st.face == AuraFace.Wave) Color(0xFF0A0820) else c.onAccent) else c.text
        if (icon != null) Icon(icon, null, tint = if (strong) ink else c.accent, modifier = Modifier.size(16.dp))
        Text(label, color = ink, fontSize = 13.sp, fontWeight = if (strong || st.face == AuraFace.Wave) FontWeight.Bold else if (st.face == AuraFace.Calm) FontWeight.Light else FontWeight.Normal, maxLines = 1)
    }
}

@Composable
private fun FaceSearch(st: FaceStyle, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    val c = LocalAura.current
    val shape = if (st.face == AuraFace.Calm) RoundedCornerShape(2.dp) else RoundedCornerShape(50)
    Row(modifier.height(46.dp).clip(shape).border(if (st.face == AuraFace.Wave) 2.dp else 1.dp, if (st.face == AuraFace.Calm) c.line else c.text.copy(alpha = .14f), shape).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Rounded.Search, null, tint = c.subText, modifier = Modifier.size(18.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("بحث", color = c.subText, fontSize = 14.sp)
            BasicTextField(value, onChange, singleLine = true, textStyle = TextStyle(color = c.text, fontSize = 14.sp, fontFamily = FaceFonts.body(st.face)),
                cursorBrush = SolidColor(c.accent), modifier = Modifier.fillMaxWidth().semantics { contentDescription = "بحث" })
        }
        if (value.isNotEmpty()) Icon(Icons.Rounded.Close, "مسح", tint = c.subText, modifier = Modifier.size(18.dp).clickable { onChange("") })
    }
}

@Composable
private fun FaceSection(st: FaceStyle, title: String, trailing: String? = null) {
    val c = LocalAura.current
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, color = if (st.face == AuraFace.Calm) c.subText else c.text, fontSize = st.sectionSize, fontFamily = st.title, fontWeight = st.sectionWeight)
        if (st.face == AuraFace.Cinema) Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(c.accent.copy(alpha = .4f), Color.Transparent))))
        else Spacer(Modifier.weight(1f))
        trailing?.let { Text(it, color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono) }
    }
}

/** A folder (or artist, album, playlist) as a card with its cover and a progress line. */
@Composable
private fun GroupCard(st: FaceStyle, name: String, detail: String, cover: LibraryItem?, progress: Float?, icon: ImageVector, onClick: () -> Unit) {
    val c = LocalAura.current
    if (st.face == AuraFace.Calm) {
        Row(Modifier.fillMaxWidth().height(64.dp).drawBehind { drawLine(c.line, Offset(0f, 0f), Offset(size.width, 0f), 1f) }.clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Icon(icon, null, tint = c.accent, modifier = Modifier.size(18.dp))
            Text(name, color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Light, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(detail, color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono)
            Text("←", color = c.accent, fontSize = 18.sp)
        }
        return
    }
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(st.card).background(if (st.face == AuraFace.Wave) Brush.verticalGradient(listOf(c.accent, AuraFace.Wave.tone().violet)) else SolidColor(Color(0xFF151A26)))) {
            if (cover != null) LibraryArtwork(cover, Modifier.fillMaxSize())
            else Icon(icon, null, tint = c.text.copy(alpha = .6f), modifier = Modifier.align(Alignment.Center).size(40.dp))
            if (progress != null && progress > 0f) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = .2f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(c.accent))
            }
            if (st.face == AuraFace.Wave) Text(detail.takeWhile { !it.isWhitespace() }, color = Color(0xFF0A0820), fontSize = 34.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.padding(10.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = .75f)).padding(horizontal = 8.dp))
        }
        Text(name, color = c.text, fontSize = if (st.face == AuraFace.Wave) 17.sp else 15.sp, fontWeight = if (st.face == AuraFace.Wave) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(detail, color = c.subText, fontSize = 12.sp, fontFamily = if (st.face == AuraFace.Cinema) FaceFonts.mono else null, maxLines = 1)
    }
}

/** One file in a list. */
@Composable
private fun FileRow(st: FaceStyle, item: LibraryItem, index: Int, onPlay: () -> Unit, logo: String = "", live: String? = null) {
    val c = LocalAura.current
    val fav = Prefs.favoritesVersion.let { Prefs.isFavorite(item.source) }
    val meta = listOf(item.folder, item.artist, item.album, if (item.durationMs > 0) formatDuration(item.durationMs) else "").filter { it.isNotBlank() }.joinToString(" · ")
    if (st.face == AuraFace.Calm) {
        Row(Modifier.fillMaxWidth().heightIn(min = 58.dp).drawBehind { drawLine(c.line, Offset(0f, 0f), Offset(size.width, 0f), 1f) }.clickable(onClick = onPlay),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Text(arabicDigits("%02d".format(index + 1)), color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono, modifier = Modifier.width(32.dp))
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(item.title, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Light, maxLines = 1, overflow = TextOverflow.Ellipsis)
                live?.let { Text("الآن: $it", color = c.accent, fontSize = 12.sp, maxLines = 1) }
            }
            Text(if (item.durationMs > 0) formatDuration(item.durationMs) else "", color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono)
            Icon(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "المفضلة", tint = c.accent, modifier = Modifier.size(18.dp).clickable { Prefs.toggleFavorite(item.source) })
        }
        return
    }
    Row(Modifier.fillMaxWidth().clip(st.card).background(if (st.face == AuraFace.Wave) c.card else Color.Transparent).clickable(onClick = onPlay).padding(if (st.face == AuraFace.Wave) 10.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.width(if (st.face == AuraFace.Wave) 110.dp else 100.dp).aspectRatio(16f / 9f).clip(st.card).background(Color(0xFF151A26))) { LibraryArtwork(item, Modifier.fillMaxSize(), logo) }
        Column(Modifier.weight(1f)) {
            Text(item.title, color = c.text, fontSize = 15.sp, fontWeight = if (st.face == AuraFace.Wave) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (meta.isNotBlank()) Text(meta, color = c.subText, fontSize = 11.sp, fontFamily = if (st.face == AuraFace.Cinema) FaceFonts.mono else null, maxLines = 1)
            live?.let { Text("الآن: $it", color = c.accent, fontSize = 12.sp, maxLines = 1) }
        }
        Box(Modifier.size(44.dp).clip(CircleShape).clickable { Prefs.toggleFavorite(item.source) }.semantics { contentDescription = "المفضلة" }, contentAlignment = Alignment.Center) {
            Icon(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = c.accent, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun EmptyNote(st: FaceStyle, title: String, detail: String) {
    val c = LocalAura.current
    Column(Modifier.fillMaxWidth().padding(36.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, color = c.text, fontSize = if (st.face == AuraFace.Wave) 26.sp else 22.sp, fontFamily = st.title, fontWeight = st.sectionWeight)
        Text(detail, color = c.subText, fontSize = 13.sp)
    }
}

// ───────────── الملفات: folders first, then every video ─────────────

@Composable
private fun VideosPage(st: FaceStyle, media: List<LibraryItem>, search: String, a: BrowseActions) {
    var sort by rememberSaveable { mutableIntStateOf(0) }
    var favoriteOnly by rememberSaveable { mutableStateOf(false) }
    val history = remember(Prefs.historyVersion) { Prefs.history().associateBy { it.source } }
    val videos = media.filter { it.type == MediaType.Video }
    val folders = videos.groupBy { it.folder }.filter { it.key.isNotBlank() }
        .map { (name, items) ->
            val done = items.count { i -> history[i.source]?.let { it.durationMs > 0 && it.positionMs >= it.durationMs - 3000 } ?: false }
            Triple(name, items, done)
        }
        .filter { search.isBlank() || it.first.contains(search, true) || it.second.any { i -> i.title.contains(search, true) } }
        .sortedWith(compareByDescending<Triple<String, List<LibraryItem>, Int>> { it.second.size > 1 }.thenBy { it.first.lowercase() })
    val files = videos.filter { (search.isBlank() || it.title.contains(search, true)) && (!favoriteOnly || Prefs.isFavorite(it.source)) }
        .let { l -> when (sort) { 1 -> l.sortedBy { it.title.lowercase() }; 2 -> l.sortedByDescending { it.durationMs }; else -> l.sortedByDescending { it.dateAdded } } }
    val calm = st.face == AuraFace.Calm
    LazyVerticalGrid(GridCells.Adaptive(if (calm) 600.dp else 230.dp), Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(if (calm) 0.dp else 16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)) {
        if (videos.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { EmptyNote(st, "لا توجد فيديوهات", "تُضاف من «فتح ملفات» أو «إضافة مجلد» أو الشبكة.") }
        if (folders.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { FaceSection(st, "المجلدات", "${arabicDigits(folders.size.toString())} مجلد") }
            items(folders, key = { "f:" + it.first }) { (name, items, done) ->
                GroupCard(st, name, "${arabicDigits(items.size.toString())} ملفات · مُشاهد ${arabicDigits(done.toString())}",
                    items.minByOrNull { it.title.lowercase() }, done.toFloat() / items.size, Icons.Rounded.Folder) { a.openFolder(name) }
            }
        }
        if (files.isNotEmpty() || favoriteOnly) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    FaceSection(st, "كل الفيديوهات", "${arabicDigits(files.size.toString())} ملف")
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FaceChip(st, listOf("الأحدث", "الاسم", "المدة")[sort], Icons.Rounded.Sort) { sort = (sort + 1) % 3 }
                        FaceChip(st, "المفضلة", Icons.Rounded.Favorite, strong = favoriteOnly) { favoriteOnly = !favoriteOnly }
                    }
                }
            }
            itemsIndexed(files, span = { _, _ -> GridItemSpan(maxLineSpan) }) { i, item -> FileRow(st, item, i, { a.play(item.playRequest()) }) }
        }
    }
}

// ───────────── الصوت: folders, artists or albums, then their tracks ─────────────

@Composable
private fun AudioPage(st: FaceStyle, media: List<LibraryItem>, search: String, a: BrowseActions) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val audio = media.filter { it.type == MediaType.Audio }
    fun groupOf(i: LibraryItem) = when (mode) { 1 -> i.artist.ifBlank { "فنان غير معروف" }; 2 -> i.album.ifBlank { "ألبوم غير معروف" }; else -> i.folder.ifBlank { "بدون مجلد" } }
    val groups = audio.groupBy(::groupOf).toSortedMap()
    val c = LocalAura.current
    val current = open
    androidx.activity.compose.BackHandler(current != null) { open = null }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("المجلدات", "الفنانون", "الألبومات").forEachIndexed { i, label -> FaceChip(st, label, null, strong = mode == i && current == null) { mode = i; open = null } }
            val all = audio.filter { search.isBlank() || it.title.contains(search, true) }.sortedBy { it.title.lowercase() }
            if (all.isNotEmpty()) FaceChip(st, "تشغيل الكل", Icons.Rounded.PlayArrow) { a.playAll(all.map { it.playRequest() }) }
        }
        if (audio.isEmpty()) { EmptyNote(st, "لا توجد ملفات صوت", "تُضاف من «فتح ملفات» أو «إضافة مجلد»."); return@Column }
        if (current == null) {
            val shown = groups.filter { (name, items) -> search.isBlank() || name.contains(search, true) || items.any { it.title.contains(search, true) } }
            LazyVerticalGrid(GridCells.Adaptive(if (st.face == AuraFace.Calm) 600.dp else 200.dp), Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(if (st.face == AuraFace.Calm) 0.dp else 16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)) {
                items(shown.entries.toList(), key = { it.key }) { (name, items) ->
                    GroupCard(st, name, "${arabicDigits(items.size.toString())} مقطع", items.first(), null,
                        when (mode) { 1 -> Icons.Rounded.Person; 2 -> Icons.Rounded.Album; else -> Icons.Rounded.Folder }) { open = name }
                }
            }
        } else {
            val tracks = (groups[current] ?: emptyList()).filter { search.isBlank() || it.title.contains(search, true) }.sortedBy { it.title.lowercase() }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FaceChip(st, "رجوع", Icons.Rounded.ArrowForward) { open = null }
                Text(current, color = c.text, fontSize = st.sectionSize, fontFamily = st.title, fontWeight = st.sectionWeight, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                FaceChip(st, "تشغيل الكل", Icons.Rounded.PlayArrow, strong = true) { a.playAll(tracks.map { it.playRequest() }) }
            }
            Spacer(Modifier.height(12.dp))
            androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(if (st.face == AuraFace.Calm) 0.dp else 8.dp)) {
                androidx.compose.foundation.lazy.itemsIndexed(tracks, key = { _, it -> it.source }) { i, t -> FileRow(st, t, i, { a.playAll(tracks.drop(i).map { it.playRequest() }) }) }
            }
        }
    }
}

// ───────────── البث: playlists, then their groups and channels ─────────────

@Composable
private fun StreamsPage(st: FaceStyle, playlists: List<SavedPlaylist>, open: String?, search: String, epgNow: (String) -> String?, a: BrowseActions) {
    var group by rememberSaveable { mutableStateOf<String?>(null) }
    var favoriteOnly by rememberSaveable { mutableStateOf(false) }
    val c = LocalAura.current
    val list = playlists.firstOrNull { it.id == open }
    androidx.activity.compose.BackHandler(list != null) { a.selectPlaylist(null); group = null }
    if (list == null) {
        LazyVerticalGrid(GridCells.Adaptive(if (st.face == AuraFace.Calm) 600.dp else 260.dp), Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(span = { GridItemSpan(maxLineSpan) }) { Text("تُستورد القوائم من ملف أو من رابط الاشتراك، والقنوات تأتي من المصدر المختار.", color = c.subText, fontSize = 13.sp) }
            if (playlists.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { EmptyNote(st, "البث وقوائم التشغيل", "يدعم ملفات M3U وPLS وروابط HLS وXtream.") }
            items(playlists, key = { it.id }) { p ->
                Column(Modifier.fillMaxWidth().clip(st.card).background(c.card).clickable { a.selectPlaylist(p.id); group = null }.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(p.name, color = c.text, fontSize = 20.sp, fontFamily = st.title, fontWeight = st.sectionWeight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${arabicDigits(p.entries.size.toString())} عنصر · ${arabicDigits(p.entries.map { it.group }.distinct().size.toString())} مجموعة", color = c.subText, fontSize = 12.sp, fontFamily = FaceFonts.mono)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        FaceChip(st, "تحديث", Icons.Rounded.Refresh) { a.updatePlaylist(p) }
                        FaceChip(st, "حذف", Icons.Rounded.Delete) { a.deletePlaylist(p) }
                    }
                }
            }
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
            FaceChip(st, "القوائم", Icons.Rounded.ArrowForward) { a.selectPlaylist(null); group = null }
            Text(list.name, color = c.text, fontSize = st.sectionSize, fontFamily = st.title, fontWeight = st.sectionWeight, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            FaceChip(st, "دليل البرامج", Icons.Rounded.CalendarMonth) { a.epg() }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FaceChip(st, "الكل", null, strong = group == null) { group = null }
            FaceChip(st, "المفضلة", Icons.Rounded.Favorite, strong = favoriteOnly) { favoriteOnly = !favoriteOnly }
            list.entries.map { it.group }.filter { it.isNotBlank() }.distinct().forEach { g -> FaceChip(st, g, null, strong = group == g) { group = g } }
        }
        val entries = list.entries.filter { it.title.contains(search, true) && (group == null || it.group == group) && (!favoriteOnly || Prefs.isFavorite(it.source)) }
        androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(if (st.face == AuraFace.Calm) 0.dp else 8.dp)) {
            androidx.compose.foundation.lazy.itemsIndexed(entries, key = { i, e -> "$i:${e.source}" }) { i, e ->
                FileRow(st, LibraryItem(e.source, e.title, e.request().mediaType, folder = e.group), i, { a.play(e.request()) }, e.logo, epgNow(e.epgId))
            }
        }
    }
}
