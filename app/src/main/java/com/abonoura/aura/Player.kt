package com.abonoura.aura

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.SystemClock
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculatePan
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import `is`.xyz.mpv.Utils
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

/** What to play: a file path or a link, with the name shown in the player. */
data class PlayRequest(
    val source: String,
    val title: String,
    val mediaType: MediaType = MediaType.Video,
    val startMs: Long = 0L,
    val headers: Map<String, String> = emptyMap(),
    val queue:List<QueueItem> = emptyList(),
)
data class QueueItem(val source:String,val title:String,val headers:Map<String,String> = emptyMap())

private enum class Panel { None, Subtitles, Audio, Speed, Appearance, Tools, Effects, Chapters, Bookmarks, Info }

private enum class DragKind { None, Seek, Brightness, Volume }

@Composable
fun PlayerScreen(request: PlayRequest, inPip: Boolean, onEnterPip: () -> Unit, onPlayingChanged: (Boolean) -> Unit, onClose: () -> Unit,onNext:(()->Unit)?=null,onPrevious:(()->Unit)?=null) {
    val context = LocalContext.current
    val activity = context as? Activity
    val colors = LocalAura.current
    val scope = rememberCoroutineScope()
    var view by remember { mutableStateOf<AuraMpvView?>(null) }
    var state by remember { mutableStateOf(PlaybackState()) }
    var controls by remember { mutableStateOf(true) }
    var activity_tick by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf(Panel.None) }
    var onlineSubtitles by remember(request.source) { mutableStateOf(false) }
    var automaticSync by remember {mutableStateOf<String?>(null)}
    var secondarySubtitle by remember {mutableStateOf<Int?>(null)}
    var companion by remember{mutableStateOf(false)}
    var casting by remember{mutableStateOf(false)}
    var reconnects by remember{mutableIntStateOf(0)}
    var resize by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var initializationError by remember{mutableStateOf(false)}
    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }
    var subtitleDelay by remember { mutableIntStateOf(0) }
    var audioDelay by remember { mutableIntStateOf(0) }
    var landscape by remember { mutableStateOf(true) }
    var seekPreviewMs by remember { mutableLongStateOf(-1L) }
    var holdBoost by remember { mutableStateOf(false) }
    var syncByEar by remember { mutableStateOf(false) }
    var earCapture by remember { mutableStateOf(EarSyncCapture()) }
    var syncGeneration by remember { mutableIntStateOf(0) }
    var visualPath by remember { mutableStateOf<String?>(null) }
    var visualPosition by remember { mutableStateOf<Long?>(null) }
    var resumeAfterVisual by remember { mutableStateOf(false) }
    var effects by remember { mutableStateOf(PlayerPreferences.effects(context)) }
    var zoom by remember {mutableFloatStateOf(1f)}
    var panX by remember {mutableFloatStateOf(0f)}
    var panY by remember {mutableFloatStateOf(0f)}
    var sleepAtEnd by remember {mutableStateOf(false)}
    var editingBookmark by remember {mutableStateOf<Long?>(null)}
    var repeatStart by remember { mutableStateOf<Long?>(null) }
    var repeatEnd by remember { mutableStateOf<Long?>(null) }
    var sleepDeadline by remember { mutableStateOf<Long?>(null) }
    var sleepRemaining by remember { mutableStateOf<Long?>(null) }
    var bookmarks by remember(request.source) { mutableStateOf(PlaybackBookmarks.load(context, request.source)) }
    val latestState by rememberUpdatedState(state)
    val latestInPip by rememberUpdatedState(inPip)

    fun flash(text: String) { message = text }
    fun touch() { activity_tick++ }
    fun resetCapture() { syncGeneration++; earCapture = EarSyncCapture() }
    fun openPanel(value: Panel) { syncByEar = false; resetCapture(); panel = value }
    fun changeSubtitleDelay(value: Int) {
        resetCapture()
        subtitleDelay = value.coerceIn(MIN_SUBTITLE_DELAY_MS, MAX_SUBTITLE_DELAY_MS)
        view?.setSubtitleDelay(subtitleDelay)
    }
    fun seekTo(position: Long) { resetCapture(); view?.seekTo(position) }
    fun seekBy(seconds: Int) { resetCapture(); view?.seekBy(seconds) }
    fun captureEar(heard: Boolean) {
        if (latestState.paused || latestState.buffering || latestState.subtitleTracks.none { it.selected }) return
        val generation = syncGeneration
        view?.capturePosition { position ->
            if (!syncByEar || latestInPip || generation != syncGeneration) return@capturePosition
            val capture = if (heard) earCapture.captureHeard(position) else earCapture.captureSaw(position)
            val correction = capture.resolveDelay(subtitleDelay)
            if (correction == null) earCapture = capture else {
                changeSubtitleDelay(correction)
                flash("تم ضبط توقيت الترجمة")
            }
        }
    }
    fun dismissVisual() {
        resetCapture()
        visualPath = null
        visualPosition = null
        if (resumeAfterVisual) view?.setPaused(false)
        resumeAfterVisual = false
    }

    // Full screen, landscape, screen kept on — and everything restored on the way out.
    DisposableEffect(landscape) {
        activity?.requestedOrientation =
            if (landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        onDispose { }
    }
    DisposableEffect(Unit) {
        val window = activity?.window
        val insets = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        insets?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insets?.hide(WindowInsetsCompat.Type.systemBars())
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            view?.release()
            insets?.show(WindowInsetsCompat.Type.systemBars())
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.attributes = window?.attributes?.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            onPlayingChanged(false)
        }
    }
    DisposableEffect(view) {
        val audio=context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val focus=android.media.AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_MOVIE).build())
            .setOnAudioFocusChangeListener{change->if(change==AudioManager.AUDIOFOCUS_LOSS || change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)view?.setPaused(true)}.build()
        if(view!=null)audio.requestAudioFocus(focus)
        onDispose{audio.abandonAudioFocusRequest(focus)}
    }

    fun saveProgress() {
        val s = latestState
        if (Prefs.resume && s.durationMs > 0L) {
            // A video watched to the end starts from the beginning next time.
            val position = if (s.durationMs - s.positionMs < 15_000L) 0L else s.positionMs
            Prefs.saveProgress(request.source, request.title, position, s.durationMs)
        }
    }

    fun close() {
        saveProgress()
        onClose()
    }

    BackHandler {
        when {
            syncByEar -> { syncByEar = false; resetCapture() }
            panel != Panel.None -> panel = Panel.None
            locked -> flash("الشاشة مقفلة · يُضغط على القفل للفتح")
            else -> close()
        }
    }

    // Reads the state four times a second, and saves the position every few seconds.
    LaunchedEffect(view) {
        val v = view ?: return@LaunchedEffect
        var ticks = 0
        while (true) {
            v.readState { fresh ->
                val jump = fresh.positionMs - state.positionMs
                if (jump < -250L || jump > maxOf(2_000L, (state.speed * 1_000).toLong())) resetCapture()
                state = fresh
            }
            ticks++
            if (ticks % 20 == 0) saveProgress()
            delay(250L)
        }
    }
    LaunchedEffect(state.paused) {
        onPlayingChanged(!state.paused && state.error==null)
        if (state.paused) activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    LaunchedEffect(state.buffering,state.ended,state.paused) {
        if((state.buffering || state.ended && state.durationMs<=0) && !state.paused && request.source.startsWith("http") && reconnects<3) {
            delay(20000);reconnects++;view?.load(request.source,state.positionMs,request.headers);flash("إعادة الاتصال بالبث ($reconnects/3)")
        }
    }
    LaunchedEffect(inPip) {
        if (inPip) { syncByEar = false; resetCapture(); visualPath = null; visualPosition = null }
    }
    LaunchedEffect(state.paused, state.subtitleTracks.firstOrNull { it.selected }?.id, state.audioTracks.firstOrNull { it.selected }?.id, audioDelay) { resetCapture() }
    LaunchedEffect(view, SubtitleAppearanceStore.value) { view?.setSubtitleAppearance(SubtitleAppearanceStore.value) }
    LaunchedEffect(view, effects) { view?.setEffects(effects);PlayerPreferences.save(context,effects) }
    // «مطابقة سرعة الشاشة مع الفيلم»: a display mode whose refresh rate is a whole multiple of the film's.
    val fpsKey = if (effects.matchRefresh) (state.fps * 1000).roundToInt() else 0
    DisposableEffect(fpsKey) {
        val window = activity?.window
        if (window != null && fpsKey > 10_000 && android.os.Build.VERSION.SDK_INT >= 23) runCatching {
            val fps = fpsKey / 1000f
            @Suppress("DEPRECATION")
            val display = if (android.os.Build.VERSION.SDK_INT >= 30) activity.display else activity.windowManager.defaultDisplay
            val current = display?.mode
            if (display != null && current != null) {
                val best = display.supportedModes
                    .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
                    .filter { m -> val n = (m.refreshRate / fps).roundToInt(); n >= 1 && abs(m.refreshRate - n * fps) / m.refreshRate < 0.012f }
                    .maxByOrNull { it.refreshRate }
                if (best != null) window.attributes = window.attributes.apply { preferredDisplayModeId = best.modeId }
            }
        }
        onDispose { runCatching { window?.attributes = window?.attributes?.apply { preferredDisplayModeId = 0 } } }
    }
    // Audio delay remembered per headset (Bluetooth or wired); "" is the device speaker.
    val outputDevice = remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            outputDevice.value = currentAudioOutput(context)
            delay(3_000L)
        }
    }
    LaunchedEffect(view, outputDevice.value) {
        audioDelay = PlayerPreferences.audioDelay(context, outputDevice.value)
        view?.setAudioDelay(audioDelay)
    }
    LaunchedEffect(state.ended) {if(state.ended) {if(sleepAtEnd)view?.setPaused(true)else if(state.durationMs>0){saveProgress();onNext?.invoke()}}}
    DisposableEffect(request.source) {onDispose{saveProgress()}}
    LaunchedEffect(sleepDeadline) {
        val deadline = sleepDeadline ?: run { sleepRemaining = null; return@LaunchedEffect }
        while (true) {
            val remaining = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            sleepRemaining = remaining
            if (remaining == 0L) {
                view?.setPaused(true)
                sleepDeadline = null
                flash("انتهى مؤقت الإيقاف")
                break
            }
            delay(minOf(1000L, remaining))
        }
    }
    LaunchedEffect(controls, activity_tick, state.paused, panel, scrubbing, onlineSubtitles, syncByEar, visualPath) {
        if (!controls || state.paused || panel != Panel.None || scrubbing || onlineSubtitles || syncByEar || visualPath != null) return@LaunchedEffect
        delay(3_500L)
        controls = false
    }
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        delay(1_200L)
        message = null
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val path = withContext(Dispatchers.IO) { runCatching { importSubtitle(context, uri) }.getOrNull() }
            if (path != null) {
                view?.addSubtitleFile(path)
                changeSubtitleDelay(0)
                flash("تم تحميل ملف الترجمة")
            } else flash("تعذّر فتح ملف الترجمة")
        }
    }

    editingBookmark?.let {position->
        var note by remember(position){mutableStateOf(PlaybackBookmarks.note(context,request.source,position))}
        androidx.compose.material3.AlertDialog(onDismissRequest={editingBookmark=null},title={Text("ملاحظة عند ${formatDuration(position)}")},text={androidx.compose.material3.OutlinedTextField(note,{note=it.take(1000)})},confirmButton={androidx.compose.material3.TextButton(onClick={PlaybackBookmarks.saveNote(context,request.source,position,note);editingBookmark=null}){Text("حفظ")}},dismissButton={androidx.compose.material3.TextButton(onClick={editingBookmark=null}){Text("إلغاء")}})
    }
    val fontPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->
        if(uri!=null)scope.launch {runCatching{SubtitleFonts.import(context,uri)}.onSuccess{SubtitleAppearanceStore.update(SubtitleAppearanceStore.value.copy(customFont=it));flash("تم استيراد الخط")}.onFailure{flash(it.message ?: "تعذّر استيراد الخط")}}
    }
    automaticSync?.let {path->AutomaticSyncDialog(path,request,{automaticSync=null}){corrected->view?.addSubtitleFile(corrected);changeSubtitleDelay(0);automaticSync=null;flash("تم تطبيق التوقيت المصحّح")}}
    if(companion)CompanionDialog(request.title,state.subtitleTracks.firstOrNull{it.selected}?.externalPath,{companion=false}){path->view?.addSubtitleFile(path);changeSubtitleDelay(0)}
    if(casting)CastDialog(request,{casting=false}){view?.setPaused(true)}
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                AuraMpvView(viewContext).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    runCatching {
                        installFonts(viewContext)
                        Utils.copyAssets(viewContext)
                        initialize(viewContext.filesDir.path, viewContext.cacheDir.path)
                        val start = if (request.startMs > 0) request.startMs else if (Prefs.resume) Prefs.progress(request.source)?.positionMs ?: 0L else 0L
                        load(request.source, start, request.headers)
                    }.onFailure{initializationError=true}
                    view = this
                }
            },
            onRelease = { released ->
                if (view === released) view = null
                released.release()
            },
        )

        if (!inPip) {
            // Touch layer: taps, double taps, hold for speed, and the drag gestures.
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(locked) {
                        if(!locked && Prefs.gestures)awaitEachGesture {
                            awaitFirstDown(requireUnconsumed=false)
                            do {
                                val event=awaitPointerEvent(PointerEventPass.Initial)
                                if(event.changes.count{it.pressed}>=2) {
                                    zoom=(zoom*event.calculateZoom()).coerceIn(1f,5f)
                                    val pan=event.calculatePan()
                                    panX=(panX+pan.x/size.width).coerceIn(-1f,1f);panY=(panY+pan.y/size.height).coerceIn(-1f,1f)
                                    view?.setZoom(zoom,panX,panY);event.changes.forEach{it.consume()}
                                }
                            }while(event.changes.any{it.pressed})
                        }
                    }
                    .pointerInput(locked) {
                        detectTapGestures(
                            onTap = {
                                if (locked) flash("الشاشة مقفلة") else { controls = !controls; touch() }
                            },
                            onDoubleTap = { offset ->
                                if (locked) return@detectTapGestures
                                val third = size.width / 3f
                                when {
                                    offset.x < third -> { seekBy(-Prefs.seekSeconds); flash("−${Prefs.seekSeconds} ث") }
                                    offset.x > third * 2f -> { seekBy(Prefs.seekSeconds); flash("+${Prefs.seekSeconds} ث") }
                                    else -> view?.setPaused(!latestState.paused)
                                }
                            },
                            onLongPress = {
                                if (locked || !Prefs.gestures || latestState.paused) return@detectTapGestures
                                holdBoost = true
                                view?.setSpeed(Prefs.holdSpeed)
                                flash("السرعة ${Prefs.holdSpeed}×")
                            },
                            onPress = {
                                tryAwaitRelease()
                                if (holdBoost) {
                                    holdBoost = false
                                    view?.setSpeed(1f)
                                }
                            },
                        )
                    }
                    .pointerInput(locked) {
                        if (locked || !Prefs.gestures) return@pointerInput
                        var kind = DragKind.None
                        var startPosition = 0L
                        var seekOffsetMs = 0f
                        var level = 0f
                        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                        detectDragGestures(
                            onDragStart = { kind = DragKind.None; seekOffsetMs = 0f; startPosition = latestState.positionMs },
                            onDragEnd = {
                                if (kind == DragKind.Seek && seekPreviewMs >= 0L) seekTo(seekPreviewMs)
                                seekPreviewMs = -1L
                                kind = DragKind.None
                            },
                            onDragCancel = { seekPreviewMs = -1L; kind = DragKind.None },
                        ) { change, drag ->
                            if (kind == DragKind.None) {
                                kind = when {
                                    abs(drag.x) > abs(drag.y) -> DragKind.Seek
                                    change.position.x < size.width / 2f -> DragKind.Brightness
                                    else -> DragKind.Volume
                                }
                                level = when (kind) {
                                    DragKind.Brightness -> activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f
                                    DragKind.Volume -> audio?.let { it.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / it.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) } ?: 0.5f
                                    else -> 0f
                                }
                            }
                            when (kind) {
                                DragKind.Seek -> {
                                    // A full swipe across the screen moves two minutes.
                                    seekOffsetMs += drag.x / size.width * 120_000f
                                    val duration = latestState.durationMs
                                    seekPreviewMs = (startPosition + seekOffsetMs.toLong()).coerceIn(0L, if (duration > 0L) duration else Long.MAX_VALUE)
                                }
                                DragKind.Brightness -> {
                                    level = (level - drag.y / size.height).coerceIn(0.01f, 1f)
                                    activity?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = level } }
                                    flash("السطوع ${(level * 100).roundToInt()}%")
                                }
                                DragKind.Volume -> {
                                    level = (level - drag.y / size.height).coerceIn(0f, 1f)
                                    audio?.let { it.setStreamVolume(AudioManager.STREAM_MUSIC, (level * it.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).roundToInt(), 0) }
                                    flash("الصوت ${(level * 100).roundToInt()}%")
                                }
                                DragKind.None -> Unit
                            }
                        }
                    },
            )

            if (state.buffering && !state.paused) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.Center).size(44.dp))
            }
            if(state.error!=null || initializationError)Column(Modifier.align(Alignment.Center).widthIn(max=460.dp).background(Color.Black.copy(alpha=.85f)).padding(22.dp)) {
                Text(state.error ?: "تعذّر بدء محرّك الفيديو على هذا الجهاز",color=Color.White)
                androidx.compose.material3.TextButton(onClick={close()}){Text("العودة إلى المكتبة")}
            }

            val centerText = if (seekPreviewMs >= 0L) "${formatDuration(seekPreviewMs)} / ${formatDuration(state.durationMs)}" else message
            if(seekPreviewMs>=0L || scrubbing)SeekPreview(request.source,if(scrubbing)scrubValue.toLong() else seekPreviewMs,Modifier.align(Alignment.Center).padding(bottom=110.dp))
            if (centerText != null) {
                Text(
                    centerText,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            // Locked: only the unlock button shows.
            if (locked) {
                AnimatedVisibility(controls, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopStart).padding(16.dp)) {
                    RoundButton(Icons.Rounded.Lock, "فتح القفل") { locked = false; touch() }
                }
            }

            AnimatedVisibility(controls && !locked, enter = fadeIn(), exit = fadeOut()) {
                // The chosen interface (قاعة العرض · الموجة · سكون) draws its own controls.
                if (Prefs.face != AuraFace.Classic) FaceChrome(Prefs.face, request.title, state, scrubbing, scrubValue, ChromeActions(
                    close = { close() },
                    lock = { locked = true; touch() },
                    pip = { onEnterPip() },
                    seekBy = { seekBy(it); touch() },
                    togglePause = { view?.setPaused(!state.paused); touch() },
                    scrub = { scrubbing = true; scrubValue = it; touch() },
                    scrubEnd = { if (scrubbing) seekTo(scrubValue.toLong()); scrubbing = false },
                    tools = { openPanel(Panel.Tools) },
                    subtitles = { openPanel(Panel.Subtitles) },
                    audio = { openPanel(Panel.Audio) },
                    speed = { openPanel(Panel.Speed) },
                    effects = { openPanel(Panel.Effects) },
                    aspect = { resize = (resize + 1) % 3; view?.setResize(resize); flash(listOf("ملاءمة", "تكبير", "تمديد")[resize]); touch() },
                    rotate = { landscape = !landscape; touch() },
                    next = onNext,
                )) else
                // The player keeps a left-to-right layout so the seek bar and skip buttons read naturally.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent, Color.Black.copy(alpha = 0.7f))),
                        ),
                    ) {
                        Row(
                            Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع") { close() }
                            Text(
                                request.title,
                                color = Color.White,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                            )
                            RoundButton(Icons.Rounded.LockOpen, "قفل الشاشة") { locked = true; touch() }
                            Spacer(Modifier.width(8.dp))
                            RoundButton(Icons.Rounded.PictureInPictureAlt, "صورة داخل صورة") { onEnterPip() }
                        }

                        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(36.dp), verticalAlignment = Alignment.CenterVertically) {
                            RoundButton(Icons.Rounded.Replay10, "رجوع ${Prefs.seekSeconds} ثوان", 52) { seekBy(-Prefs.seekSeconds); touch() }
                            RoundButton(if (state.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, if (state.paused) "تشغيل" else "إيقاف مؤقت", 68) {
                                view?.setPaused(!state.paused); touch()
                            }
                            RoundButton(Icons.Rounded.Forward10, "تقديم ${Prefs.seekSeconds} ثوان", 52) { seekBy(Prefs.seekSeconds); touch() }
                        }

                        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                            val duration = state.durationMs.coerceAtLeast(1L).toFloat()
                            Slider(
                                value = if (scrubbing) scrubValue else state.positionMs.toFloat().coerceIn(0f, duration),
                                onValueChange = { scrubbing = true; scrubValue = it; touch() },
                                onValueChangeFinished = { seekTo(scrubValue.toLong()); scrubbing = false },
                                valueRange = 0f..duration,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = colors.accent,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                                ),
                                modifier = Modifier.fillMaxWidth().height(28.dp),
                            )
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${formatDuration(if (scrubbing) scrubValue.toLong() else state.positionMs)} / ${formatDuration(state.durationMs)}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                )
                                Spacer(Modifier.width(12.dp))
                                FlatButton(Icons.Rounded.MoreVert, "أدوات المشغّل") { openPanel(Panel.Tools) }
                                FlatButton(Icons.Rounded.Subtitles, "الترجمة") { openPanel(Panel.Subtitles) }
                                FlatButton(Icons.Rounded.Audiotrack, "الصوت") { openPanel(Panel.Audio) }
                                FlatButton(Icons.Rounded.Speed, "السرعة") { openPanel(Panel.Speed) }
                                FlatButton(Icons.Rounded.AspectRatio, "الأبعاد") {
                                    resize = (resize + 1) % 3
                                    view?.setResize(resize)
                                    flash(listOf("ملاءمة", "تكبير", "تمديد")[resize])
                                    touch()
                                }
                                FlatButton(Icons.Rounded.ScreenRotation, "تدوير") { landscape = !landscape; touch() }
                            }
                        }
                    }
                }
            }

            if (panel != Panel.None) {
                SidePanel(
                    title = when (panel) {
                        Panel.Subtitles -> "الترجمة"; Panel.Audio -> "الصوت"; Panel.Speed -> "السرعة"
                        Panel.Appearance -> "شكل الترجمة"; Panel.Tools -> "أدوات المشغّل"
                        Panel.Effects -> "الصورة والصوت"; Panel.Chapters -> "الفصول"
                        Panel.Bookmarks -> "العلامات المحفوظة"; else -> "معلومات التشغيل"
                    },
                    onClose = { panel = Panel.None },
                ) {
                    when (panel) {
                        Panel.Subtitles -> {
                            Choice("البحث عن ترجمة عبر الإنترنت…", false) { panel = Panel.None; onlineSubtitles = true }
                            Choice("المزامنة بالسمع والرؤية…", false) {
                                if (state.subtitleTracks.none { it.selected }) flash("يلزم تحديد ترجمة أولًا")
                                else { resetCapture(); panel = Panel.None; syncByEar = true }
                            }
                            Choice("المزامنة باختيار جملة…", false) {
                                val path = state.subtitleTracks.firstOrNull { it.selected }?.externalPath
                                if (path == null) flash("يلزم اختيار ترجمة من ملف أو من البحث أولًا")
                                else {
                                    resetCapture(); syncByEar = false; panel = Panel.None
                                    visualPosition = null
                                    resumeAfterVisual = !state.paused
                                    visualPath = if (path.startsWith("file://")) Uri.parse(path).path else path
                                }
                            }
                            Choice("شكل الترجمة…", false) { panel = Panel.Appearance }
                            Choice("مزامنة تلقائية للتوقيت…",false) {
                                val path=state.subtitleTracks.firstOrNull{it.selected}?.externalPath
                                if(path==null)flash("يلزم اختيار ترجمة من ملف أو من البحث أولًا")else{automaticSync=path;panel=Panel.None}
                            }
                            Choice("إلغاء الترجمة الثانية",secondarySubtitle==null){secondarySubtitle=null;view?.selectSecondarySubtitle(null)}
                            state.subtitleTracks.filterNot{it.selected}.forEach{track->Choice("ترجمة ثانية: ${track.label}",secondarySubtitle==track.id){secondarySubtitle=track.id;view?.selectSecondarySubtitle(track.id)}}
                            Choice("إعادة آخر جملة (5 ثوانٍ)",false){seekBy(-5)}
                            Choice("بدون ترجمة", state.subtitleTracks.none { it.selected }) { view?.selectSubtitle(null) }
                            state.subtitleTracks.forEach { track -> Choice(track.label, track.selected) { view?.selectSubtitle(track.id) } }
                            Choice("ترجمة من ملف…", false) { subtitlePicker.launch("*/*") }
                            Stepper("حجم الترجمة", "${(Prefs.subtitleScale * 100).roundToInt()}%",
                                onMinus = { Prefs.putSubScale(Prefs.subtitleScale - 0.1f); view?.setSubtitleScale(Prefs.subtitleScale) },
                                onPlus = { Prefs.putSubScale(Prefs.subtitleScale + 0.1f); view?.setSubtitleScale(Prefs.subtitleScale) })
                            Stepper("توقيت الترجمة", delayLabel(subtitleDelay),
                                onMinus = { changeSubtitleDelay(subtitleDelay - 100) },
                                onPlus = { changeSubtitleDelay(subtitleDelay + 100) })
                            Choice("إعادة توقيت الترجمة إلى الصفر", false) { changeSubtitleDelay(0) }
                        }
                        Panel.Audio -> {
                            state.audioTracks.forEach { track -> Choice(track.label, track.selected) { view?.selectAudio(track.id) } }
                            Stepper("توقيت الصوت", delayLabel(audioDelay),
                                onMinus = { audioDelay -= 50; view?.setAudioDelay(audioDelay); PlayerPreferences.saveAudioDelay(context, outputDevice.value, audioDelay) },
                                onPlus = { audioDelay += 50; view?.setAudioDelay(audioDelay); PlayerPreferences.saveAudioDelay(context, outputDevice.value, audioDelay) })
                        }
                        Panel.Speed -> listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { speed ->
                            Choice("${speed}×", abs(state.speed - speed) < 0.01f) { view?.setSpeed(speed) }
                        }
                        Panel.Appearance -> {
                            Choice("استيراد خط TTF / OTF…",false){fontPicker.launch(arrayOf("*/*"))}
                            if(SubtitleAppearanceStore.value.customFont.isNotBlank())Choice("الخط: ${SubtitleAppearanceStore.value.customFont} · العودة للمدمج",false){SubtitleAppearanceStore.update(SubtitleAppearanceStore.value.copy(customFont=""))}
                            Choice("إخفاء وصف الأصوات SDH",SubtitleAppearanceStore.value.removeSdh){SubtitleAppearanceStore.update(SubtitleAppearanceStore.value.copy(removeSdh=!SubtitleAppearanceStore.value.removeSdh))}
                            SubtitleAppearancePanel(
                            style = SubtitleAppearanceStore.value,
                            onChange = { SubtitleAppearanceStore.update(it) },
                            onReset = { SubtitleAppearanceStore.reset() },
                        )
                        }
                        Panel.Effects -> PlayerEffectsPanel(effects, { effects = it }, { effects = PlayerEffects() })
                        Panel.Tools -> {
                            Choice("مرافق أورا والترجمة · Gemini",false){companion=true;panel=Panel.None}
                            Choice("البث إلى شاشة · DLNA",false){casting=true;panel=Panel.None}
                            Choice("إعادة الاتصال بالمصدر",false){reconnects=0;view?.load(request.source,state.positionMs,request.headers);panel=Panel.None}
                            if(onPrevious!=null)Choice("الملف السابق",false){saveProgress();onPrevious()}
                            if(onNext!=null)Choice("الملف التالي",false){saveProgress();onNext()}
                            Choice("شكل الترجمة", false) { panel = Panel.Appearance }
                            Choice("الصورة ووضوح الحوار والصوت الليلي", false) { panel = Panel.Effects }
                            Choice("الفصول (${state.chapters.size})", false) { panel = Panel.Chapters }
                            Choice("العلامات المحفوظة (${bookmarks.size})", false) { panel = Panel.Bookmarks }
                            Choice("إضافة علامة عند الموضع الحالي", false) {
                                view?.capturePosition { position ->
                                    val previous = bookmarks
                                    bookmarks = PlaybackBookmarks.add(context, request.source, position)
                                    flash(if (previous == bookmarks) "الموضع محفوظ أو بلغت حد العلامات" else "تم حفظ العلامة")
                                }
                            }
                            Choice("بداية التكرار A: ${repeatStart?.let { formatDuration(it) } ?: "غير محددة"}", repeatStart != null) {
                                resetCapture()
                                view?.capturePosition { position -> repeatStart = position; repeatEnd = null; view?.setRepeat(null, null) }
                            }
                            Choice("نهاية التكرار B: ${repeatEnd?.let { formatDuration(it) } ?: "غير محددة"}", repeatEnd != null) {
                                view?.capturePosition { position ->
                                    val start = repeatStart
                                    if (start == null || position - start < 500L) flash("يُحدَّد A ثم B بعده بنصف ثانية على الأقل")
                                    else { resetCapture(); repeatEnd = position; view?.setRepeat(start, position); flash("تم تفعيل تكرار المقطع") }
                                }
                            }
                            if (repeatStart != null) Choice("إلغاء تكرار المقطع", false) { repeatStart = null; repeatEnd = null; resetCapture(); view?.setRepeat(null, null) }
                            Text("مؤقت الإيقاف${sleepRemaining?.let { " · ${formatDuration(it)}" } ?: ""}", color = Color.White, modifier = Modifier.padding(top = 10.dp))
                            listOf(15, 30, 60, 90).forEach { minutes ->
                                Choice("بعد $minutes دقيقة", false) { sleepDeadline = SystemClock.elapsedRealtime() + minutes * 60_000L; flash("تم ضبط مؤقت الإيقاف") }
                            }
                            if (sleepDeadline != null) Choice("إلغاء المؤقت", false) { sleepDeadline = null }
                            Choice("نوم عند نهاية الملف",sleepAtEnd){sleepAtEnd=!sleepAtEnd}
                            Choice("إعادة تكبير الصورة",zoom==1f){zoom=1f;panX=0f;panY=0f;view?.setZoom(1f,0f,0f)}
                            Choice("لقطة للشاشة ومشاركتها", false) {
                                panel = Panel.None
                                val target = File(context.cacheDir, "screenshots").apply { mkdirs() }
                                view?.screenshot(File(target, "Aura-${System.currentTimeMillis()}.png")) { file ->
                                    if (file == null) flash("تعذّر التقاط صورة من هذا الفيديو")
                                    else runCatching {
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }, "لقطة من Aura"))
                                    }.onFailure { flash("تعذّر فتح المشاركة") }
                                }
                            }
                            Choice("معلومات التشغيل", false) { panel = Panel.Info }
                        }
                        Panel.Chapters -> {
                            if (state.chapters.isEmpty()) Text("لا يحتوي هذا الفيديو على فصول متاحة.", color = Color.White)
                            state.chapters.forEach { chapter -> Choice("${formatDuration(chapter.positionMs)} · ${chapter.title}", false) { seekTo(chapter.positionMs); panel = Panel.None } }
                        }
                        Panel.Bookmarks -> {
                            if (bookmarks.isEmpty()) Text("تُضاف العلامات من أدوات المشغّل للعودة إلى المشهد لاحقًا.", color = Color.White)
                            bookmarks.forEach { position -> Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) { Choice(formatDuration(position)+PlaybackBookmarks.note(context,request.source,position).let{if(it.isBlank())""else" · $it"}, false) { seekTo(position); panel = Panel.None } }
                                androidx.compose.material3.TextButton(onClick={editingBookmark=position}){Text("ملاحظة")}
                                androidx.compose.material3.TextButton(onClick = { bookmarks = PlaybackBookmarks.remove(context, request.source, position) }) { Text("حذف") }
                            } }
                        }
                        Panel.Info -> {
                            listOf(
                                request.title,
                                "الدقة: ${state.videoWidth} × ${state.videoHeight}",
                                "الفيديو: ${state.videoCodec.ifBlank { "غير متاح" }}",
                                "الصوت: ${state.audioCodec.ifBlank { "غير متاح" }}",
                                "الإطارات: ${if (state.fps > 0) String.format(java.util.Locale.US, "%.2f", state.fps) else "غير متاح"}",
                                "المدة: ${formatDuration(state.durationMs)}",
                                "مسارات الصوت: ${state.audioTracks.size} · الترجمة: ${state.subtitleTracks.size}",
                            ).forEach { Text(it, color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(vertical = 6.dp)) }
                        }
                        Panel.None -> Unit
                    }
                }
            }

            if (syncByEar) SubtitleSyncCard(
                subtitleDelay, earCapture, { captureEar(true) }, { captureEar(false) },
                onReset = { resetCapture() }, onClose = { syncByEar = false; resetCapture() },
                captureEnabled = !state.paused && !state.buffering && state.subtitleTracks.any { it.selected },
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            )

            visualPath?.let { path -> VisualSubtitleSyncDialog(
                path, visualPosition, state.paused,
                onCapture = {
                    val generation = syncGeneration
                    view?.capturePosition { position ->
                        if (visualPath == path && syncGeneration == generation) {
                            visualPosition = position
                            view?.setPaused(true)
                        }
                    }
                },
                onTogglePlayback = { view?.setPaused(!state.paused) },
                onChoose = { cue -> visualPosition?.let { changeSubtitleDelay(subtitleDelayForCue(it, cue)); dismissVisual(); flash("تم ضبط التوقيت على الجملة المحددة") } },
                onDismiss = { dismissVisual() },
            ) }

            if (onlineSubtitles) {
                key(request.source) {
                    OnlineSubtitlesDialog(
                        videoTitle = request.title,
                        onDismiss = { onlineSubtitles = false; panel = Panel.Subtitles },
                        onDownloaded = { file, subtitle ->
                            view?.let { player ->
                                player.addSubtitleFile(file.path, subtitle.release, subtitle.language)
                                changeSubtitleDelay(0)
                                flash("تم تحميل الترجمة وتشغيلها")
                            }
                            onlineSubtitles = false
                            controls = true
                            touch()
                        },
                    )
                }
            }
        }
    }
}

private fun delayLabel(ms: Int): String = when {
    ms == 0 -> "بدون تعديل"
    ms > 0 -> "تأخير ${ms} مللي ثانية"
    else -> "تقديم ${-ms} مللي ثانية"
}

/** Copies the bundled subtitle font next to mpv's files once. */
private fun installFonts(context: Context) {
    val dir = File(context.filesDir, "fonts").apply { mkdirs() }
    listOf("Almarai-Regular.ttf", "Almarai-Bold.ttf").forEach { name ->
        val target = File(dir, name)
        if (!target.exists() || target.length() == 0L) {
            context.assets.open("fonts/$name").use { input -> target.outputStream().use { input.copyTo(it) } }
        }
    }
}

/** Reads the picked subtitle file in its real encoding and stores it as UTF-8 for the player. */
private fun importSubtitle(context: Context, uri: Uri): String? {
    val bytes = context.contentResolver.openInputStream(uri)?.use { readLimited(it, MAX_SUBTITLE_BYTES) } ?: return null
    if (bytes.isEmpty() || bytes.size > 8 * 1024 * 1024) return null
    val text = SubtitleText.decode(bytes)
    val head = text.trimStart().take(200)
    val extension = when {
        head.startsWith("WEBVTT", ignoreCase = true) -> "vtt"
        head.startsWith("[Script Info]", ignoreCase = true) -> "ass"
        else -> "srt"
    }
    val dir = File(context.cacheDir, "subtitles").apply { mkdirs() }
    val file = File(dir, "picked-${System.currentTimeMillis()}.$extension")
    file.writeText(text, Charsets.UTF_8)
    return file.path
}

@Composable
private fun RoundButton(icon: ImageVector, description: String, sizeDp: Int = 42, onClick: () -> Unit) {
    Box(
        Modifier.size(sizeDp.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.38f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size((sizeDp * 0.55f).dp))
    }
}

@Composable
private fun FlatButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun SidePanel(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    val face = Prefs.face
    val c = LocalAura.current
    // Each interface draws its own panel: a cinema strip, a wave bubble, or a calm sheet.
    val panelShape = when (face) {
        AuraFace.Wave -> RoundedCornerShape(topStart = 34.dp, bottomStart = 34.dp)
        AuraFace.Cinema -> RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
        else -> RoundedCornerShape(0.dp)
    }
    val panelColor = when (face) {
        AuraFace.Classic -> Color(0xF2141414)
        AuraFace.Calm -> Color(0xF5101113)
        else -> c.card.copy(alpha = .96f)
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (face == AuraFace.Calm) 0.55f else 0.35f)).clickable(onClick = onClose)) {
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .widthIn(max = if (face == AuraFace.Calm) 400.dp else 360.dp)
                .fillMaxWidth(0.8f)
                .clip(panelShape)
                .background(panelColor)
                .then(if (face == AuraFace.Classic) Modifier else Modifier.border(if (face == AuraFace.Wave) 2.dp else 1.dp, c.line, panelShape))
                .clickable(enabled = false) { }
                .padding(horizontal = if (face == AuraFace.Calm) 28.dp else 18.dp, vertical = 18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            when (face) {
                AuraFace.Classic -> Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                AuraFace.Cinema -> {
                    Text("AURA", color = c.accent, fontSize = 10.sp, fontFamily = FaceFonts.mono, letterSpacing = 3.sp)
                    Text(title, color = c.text, fontSize = 26.sp, fontFamily = FaceFonts.amiri, fontWeight = FontWeight.Bold)
                    Box(Modifier.fillMaxWidth().padding(bottom = 8.dp).height(1.dp).background(Brush.horizontalGradient(listOf(c.accent.copy(alpha = .5f), Color.Transparent))))
                }
                AuraFace.Wave -> Text(title, color = c.text, fontSize = 28.sp, fontFamily = FaceFonts.alexandria, fontWeight = FontWeight.Black, modifier = Modifier.padding(bottom = 8.dp))
                AuraFace.Calm -> Text(title, color = c.text, fontSize = 24.sp, fontFamily = FaceFonts.plex, fontWeight = FontWeight.ExtraLight, modifier = Modifier.padding(bottom = 14.dp))
            }
            content()
        }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    val face = Prefs.face
    val c = LocalAura.current
    val shape = when (face) { AuraFace.Wave -> RoundedCornerShape(50); AuraFace.Calm -> RoundedCornerShape(0.dp); AuraFace.Cinema -> RoundedCornerShape(4.dp); else -> RoundedCornerShape(12.dp) }
    val selectedFill = when (face) { AuraFace.Wave -> c.text; AuraFace.Cinema -> c.accent.copy(alpha = .16f); AuraFace.Calm -> Color.Transparent; else -> Color.White.copy(alpha = 0.14f) }
    val ink = if (selected && face == AuraFace.Wave) Color(0xFF0A0820) else if (selected && face == AuraFace.Calm) c.accent else Color.White
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(shape)
            .background(if (selected) selectedFill else Color.Transparent)
            .then(if (face == AuraFace.Calm) Modifier.drawBehind { drawLine(c.line, androidx.compose.ui.geometry.Offset(0f, size.height), androidx.compose.ui.geometry.Offset(size.width, size.height), 1f) } else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = ink, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
            fontWeight = when { face == AuraFace.Wave && selected -> FontWeight.ExtraBold; face == AuraFace.Calm -> FontWeight.Light; else -> null })
        if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = if (face == AuraFace.Wave) Color(0xFF0A0820) else c.accent, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun Stepper(title: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(title, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            StepButton("−", onMinus)
            Text(value, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
            StepButton("+", onPlus)
        }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = Color.White, fontSize = 20.sp) }
}


/** Name of the headphones in use, or "" for the device speaker. */
internal fun currentAudioOutput(context: Context): String = runCatching {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
    val bt = devices.firstOrNull { it.type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || (android.os.Build.VERSION.SDK_INT >= 31 && (it.type == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == android.media.AudioDeviceInfo.TYPE_BLE_SPEAKER)) }
    bt?.productName?.toString()?.trim()?.ifBlank { "bluetooth" }
        ?: if (devices.any { it.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES || it.type == android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == android.media.AudioDeviceInfo.TYPE_USB_HEADSET }) "wired" else ""
}.getOrDefault("")
