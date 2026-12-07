package com.abonoura.aura

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/**
 * The three Aura interfaces (each with its own home, title page, player and settings), plus the
 * classic interface kept as it was. Chosen in Settings → المظهر → واجهة التطبيق.
 */
enum class AuraFace(val label: String, val blurb: String) {
    Cinema("قاعة العرض", "أشرطة سينما وشعاع ضوء"),
    Wave("الموجة", "موجات صوت وخط ضخم"),
    Calm("سكون", "مساحة واسعة وتفاصيل أقل"),
    Classic("الكلاسيكية", "الواجهة السابقة بأشكالها الخمسة"),
}

/** Extra colours a face uses beside the shared ones. */
data class FaceTone(val gold: Color, val violet: Color, val raised: Color)

fun AuraFace.colors(): AuraColors = when (this) {
    AuraFace.Cinema -> AuraColors(
        background = Brush.verticalGradient(listOf(Color(0xFF06080F), Color(0xFF06080F))),
        text = Color(0xFFF3F1EA), subText = Color(0xFF9AA6B5), card = Color(0xFF0B0E18),
        line = Color(0x14F3F1EA), accent = Color(0xFF42E8D5), onAccent = Color(0xFF04161A),
        isLight = false, pictureBackground = false,
    )
    AuraFace.Wave -> AuraColors(
        background = Brush.verticalGradient(listOf(Color(0xFF0A0820), Color(0xFF0A0820))),
        text = Color(0xFFF4F1FF), subText = Color(0xFF8F86B8), card = Color(0xFF14103A),
        line = Color(0xFF2C2460), accent = Color(0xFF42E8D5), onAccent = Color(0xFF0A0820),
        isLight = false, pictureBackground = false,
    )
    AuraFace.Calm -> AuraColors(
        background = Brush.verticalGradient(listOf(Color(0xFF101113), Color(0xFF101113))),
        text = Color(0xFFECEAE4), subText = Color(0xFF8C8F94), card = Color(0xFF17181B),
        line = Color(0xFF222428), accent = Color(0xFF9FE8DF), onAccent = Color(0xFF101113),
        isLight = false, pictureBackground = false,
    )
    AuraFace.Classic -> colorsFor(Prefs.look)
}

fun AuraFace.tone(): FaceTone = when (this) {
    AuraFace.Cinema -> FaceTone(Color(0xFFE9B96A), Color(0xFF8B5CF6), Color(0xFF111522))
    AuraFace.Wave -> FaceTone(Color(0xFFE9B96A), Color(0xFF8B5CF6), Color(0xFF14103A))
    AuraFace.Calm -> FaceTone(Color(0xFFD8C9A8), Color(0xFF9FE8DF), Color(0xFF17181B))
    AuraFace.Classic -> FaceTone(Color(0xFFE9B96A), Color(0xFF8B5CF6), Color(0xFF10192B))
}

/** The faces' type: Amiri for cinema titles, Alexandria for the wave, IBM Plex for running text. */
@OptIn(ExperimentalTextApi::class)
object FaceFonts {
    val amiri = FontFamily(Font(R.font.amiri_regular), Font(R.font.amiri_bold, FontWeight.Bold))
    val plex = FontFamily(
        Font(R.font.plex_extralight, FontWeight.ExtraLight),
        Font(R.font.plex_light, FontWeight.Light),
        Font(R.font.plex_regular, FontWeight.Normal),
        Font(R.font.plex_medium, FontWeight.Medium),
        Font(R.font.plex_medium, FontWeight.SemiBold),
    )
    val mono = FontFamily(Font(R.font.plexmono_light, FontWeight.Light), Font(R.font.plexmono_regular, FontWeight.Normal))
    val alexandria = FontFamily(listOf(300, 400, 500, 800, 900).map { w ->
        Font(R.font.alexandria, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    })

    fun body(face: AuraFace): FontFamily = when (face) {
        AuraFace.Wave -> alexandria
        AuraFace.Classic -> FontFamily(Font(R.font.almarai_regular), Font(R.font.almarai_bold, FontWeight.Bold))
        else -> plex
    }
}

/** A looping 0→1 value for drawn motion; still at [rest] when motion is reduced. */
@Composable
fun faceLoop(durationMs: Int, rest: Float = 0.3f, reverse: Boolean = false): State<Float> {
    if (Prefs.reduceMotion) return remember { mutableFloatStateOf(rest) }
    val t = rememberInfiniteTransition(label = "face")
    return t.animateFloat(
        0f, 1f,
        infiniteRepeatable(
            tween(durationMs, easing = if (reverse) FastOutSlowInEasing else LinearEasing),
            if (reverse) RepeatMode.Reverse else RepeatMode.Restart,
        ),
        label = "faceLoop",
    )
}

/** What the home screens show, gathered from the library once. */
data class HomeData(
    val resume: HistoryEntry?,
    val resumeItem: LibraryItem?,
    val history: List<Pair<HistoryEntry, LibraryItem>>,
    val recent: List<LibraryItem>,
    val folders: List<FolderSummary>,
    val videos: Int,
    val audio: Int,
    val channels: Int,
    val servers: Int,
    val favorites: Int,
)

data class FolderSummary(val name: String, val count: Int, val watched: Int, val cover: LibraryItem)

/** Actions every home offers. */
class HomeActions(
    val openTab: (Int) -> Unit,
    val openSettings: () -> Unit,
    val openNetwork: () -> Unit,
    val openFolder: (String) -> Unit,
    val play: (PlayRequest) -> Unit,
    val addFiles: () -> Unit,
    val search: (String) -> Unit,
)

fun buildHomeData(media: List<LibraryItem>, playlists: List<SavedPlaylist>): HomeData {
    val bySource = media.associateBy { it.source }
    val history = Prefs.history().filter { it.durationMs > 0 && it.positionMs > 0 && it.positionMs < it.durationMs - 3000 }
    val pairs = history.map { it to (bySource[it.source] ?: LibraryItem(it.source, it.title, MediaType.Video, durationMs = it.durationMs)) }
    val done = Prefs.history().filter { it.durationMs > 0 && it.positionMs >= it.durationMs - 3000 }.map { it.source }.toSet()
    val folders = media.filter { it.type == MediaType.Video }.groupBy { it.folder }
        .filter { it.value.size >= 2 }
        .map { (name, items) -> FolderSummary(name, items.size, items.count { it.source in done }, items.minBy { it.title.lowercase() }) }
        .sortedByDescending { f -> media.filter { it.folder == f.name }.maxOfOrNull { it.dateAdded } ?: 0L }
    return HomeData(
        resume = history.firstOrNull(),
        resumeItem = pairs.firstOrNull()?.second,
        history = pairs.take(8),
        recent = media.sortedByDescending { it.dateAdded }.take(12),
        folders = folders.take(10),
        videos = media.count { it.type == MediaType.Video },
        audio = media.count { it.type == MediaType.Audio },
        channels = playlists.sumOf { it.entries.size },
        servers = 0,
        favorites = media.count { Prefs.isFavorite(it.source) },
    )
}

/** Videos of one folder in natural order (episode 2 before episode 10). */
fun folderEpisodes(media: List<LibraryItem>, folder: String): List<LibraryItem> =
    media.filter { it.type == MediaType.Video && it.folder == folder }.sortedWith(naturalOrder)

private val naturalOrder = Comparator<LibraryItem> { a, b ->
    val re = Regex("\\d+|\\D+")
    val pa = re.findAll(a.title.lowercase()).map { it.value }.toList()
    val pb = re.findAll(b.title.lowercase()).map { it.value }.toList()
    for (i in 0 until minOf(pa.size, pb.size)) {
        val x = pa[i]; val y = pb[i]
        val c = if (x[0].isDigit() && y[0].isDigit()) (x.toBigIntegerOrNull() ?: 0.toBigInteger()).compareTo(y.toBigIntegerOrNull() ?: 0.toBigInteger()) else x.compareTo(y)
        if (c != 0) return@Comparator c
    }
    pa.size - pb.size
}

/** Arabic-Indic digits for display («٠٤»). */
fun arabicDigits(s: String): String = s.map { if (it in '0'..'9') ('٠' + (it - '0')) else it }.joinToString("")

fun remainingLabel(entry: HistoryEntry): String {
    val left = ((entry.durationMs - entry.positionMs) / 60000).coerceAtLeast(1)
    return if (left >= 60) "${arabicDigits((left / 60).toString())} س ${arabicDigits((left % 60).toString())} د متبقية"
    else "${arabicDigits(left.toString())} د متبقية"
}
