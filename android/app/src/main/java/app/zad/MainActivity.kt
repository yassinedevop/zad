package app.zad

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val m by viewModels<Model>()
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); enableEdgeToEdge(); if (b == null) m.pending = intent.getStringExtra("post")
        setContent { ZadTheme { CompositionLocalProvider(LocalPhotos provides m.st.photos) { Surface(Modifier.fillMaxSize(), color = colors.background) { if (m.lib != null) App(m) } } } }
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); i.getStringExtra("post")?.let { m.pending = it } }
    override fun onStop() { super.onStop(); m.st.flush() }
}

@Composable
fun BarIcons(darkIcons: Boolean) {
    val v = LocalView.current; val base = !LocalDark.current
    DisposableEffect(darkIcons) { val c = WindowCompat.getInsetsController((v.context as Activity).window, v); c.isAppearanceLightStatusBars = darkIcons; onDispose { c.isAppearanceLightStatusBars = base } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(m: Model) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val dark = LocalDark.current; val holder = rememberSaveableStateHolder()
    val share: (Post) -> Unit = { p -> scope.launch { runCatching { shareImage(ctx, m.lib!!, p, tone(p, dark, m.st.photos)) }.onFailure { m.message = "تعذر إنشاء الصورة" } } }
    val out = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u -> if (u != null) scope.launch {
        val s = m.st.export(); val ok = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openOutputStream(u, "wt")!!.use { it.write(s.toByteArray()) } }.isSuccess }; m.message = if (ok) "حفظت النسخة" else "تعذر حفظ النسخة" } }
    val inn = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) scope.launch {
        val s = withContext(Dispatchers.IO) { runCatching { ctx.contentResolver.openInputStream(u)!!.use { it.readBytes().decodeToString() } }.getOrNull() }; m.message = if (s != null && m.st.import(s)) "استرجعت نسختك".also { m.reschedule() } else "هذا الملف ليس نسخة من زاد" } }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) { if (android.os.Build.VERSION.SDK_INT >= 33 && !m.st.asked && m.st.notify && !Daily.allowed(ctx)) { m.st.asked = true; m.st.touch(); delay(1200); ask.launch(android.Manifest.permission.POST_NOTIFICATIONS) } }
    LaunchedEffect(m.pending) { m.pending?.let { if (it in m.lib!!.byId) m.open(Dest.PostPage(it)); m.pending = null } }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(m.stack.lastOrNull(), m.tab) { focus.clearFocus() }
    BackHandler(m.stack.isNotEmpty() || m.story != null || m.tab != 0) { if (m.story != null) m.story = null else if (m.stack.isNotEmpty()) m.stack.removeLastOrNull() else m.tab = 0 }

    Box(Modifier.fillMaxSize()) {
        holder.SaveableStateProvider(m.tab) { when (m.tab) { 0 -> Feed(m, share); 1 -> Explore(m); 2 -> Reels(m, share); 3 -> Shelf(m); else -> Mine(m) } }
        Tabs(m, Modifier.align(Alignment.BottomCenter)) { scope.launch { if (m.feedState.firstVisibleItemIndex > 12) m.feedState.scrollToItem(12); m.feedState.animateScrollToItem(0) } }
        AnimatedContent(m.stack.lastOrNull(), transitionSpec = { (fadeIn() + slideInHorizontally { -it / 6 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 6 }) }, label = "page") { d ->
            if (d != null) Surface(Modifier.fillMaxSize(), color = colors.background) { when (d) {
                is Dest.Reader -> Reader(m, d); is Dest.AuthorPage -> AuthorPage(m, d.id); is Dest.Settings -> Settings(m, { out.launch("zad-${LocalDate.now()}.json") }, { inn.launch(arrayOf("application/json", "text/*", "application/octet-stream")) })
                is Dest.PostPage -> Column { TopRow("", { m.stack.removeLastOrNull() }); Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().column(600)) { m.lib!!.byId[d.id]?.let { PostItem(m, it, share) } } }
            } }
        }
        m.story?.let { Story(m, it) }
        AnimatedVisibility(m.message != null, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = BAR), enter = fadeIn(), exit = fadeOut()) { var last by remember { mutableStateOf("") }; m.message?.let { last = it }; Text(last, Modifier.clip(CircleShape).background(colors.onSurface).padding(horizontal = 20.dp, vertical = 10.dp), color = colors.background, style = type.bodyMedium) }
        LaunchedEffect(m.message) { if (m.message != null) { delay(1800); m.message = null } }
    }
    when (val s = m.sheet) {
        is Sheet.Options -> ModalBottomSheet({ m.sheet = null }) { Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
            val l = m.lib!!; Text(l.ref(s.p), style = type.titleLarge); Spacer(Modifier.height(8.dp))
            Opt("انسخ النص مع المصدر") { ctx.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("زاد", l.plain(s.p))); m.sheet = null; m.message = "نسخ" }
            Opt("أظهر أقل من هذا", "${l.index.topics[s.p.t]}، ${l.author(s.p).s}") { m.st.nudge(l.book(s.p), s.p, -.4); m.sheet = null; m.message = "سيقل ظهوره" }
        } }
        is Sheet.Note -> ModalBottomSheet({ m.sheet = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) { Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp).imePadding()) {
            var t by remember { mutableStateOf(m.st.notes[s.p.id].orEmpty()) }
            Text("خاطرة", style = type.titleLarge); Text(s.p.short, style = type.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Field(t, { t = it }, "ماذا أيقظ فيك هذا الكلام؟", Modifier.padding(vertical = 16.dp), lines = 4)
            Button({ if (t.isBlank()) m.st.notes.remove(s.p.id) else m.st.notes[s.p.id] = t.trim(); m.st.touch(); m.sheet = null; m.message = "حفظت الخاطرة" }, Modifier.fillMaxWidth().height(52.dp)) { Text("احفظ") }
        } }
        null -> {}
    }
}

@Composable
private fun Opt(a: String, b: String? = null, click: () -> Unit) = Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = click).padding(vertical = 14.dp)) { Text(a, style = type.bodyLarge); b?.let { Text(it, style = type.bodySmall, color = colors.onSurfaceVariant) } }

@Composable
private fun Tabs(m: Model, modifier: Modifier, top: () -> Unit) = Row(modifier.navigationBarsPadding().padding(bottom = 14.dp).shadow(16.dp, CircleShape).clip(CircleShape).background(colors.surfaceContainerHigh).padding(6.dp), Arrangement.spacedBy(4.dp)) {
    listOf(Ic.home to "الرئيسية", Ic.search to "استكشف", Ic.reels to "ومضات", Ic.book to "المكتبة", Ic.me to "زادك").forEachIndexed { i, (ic, t) ->
        val on = m.tab == i
        Box(Modifier.size(58.dp, 52.dp).clip(CircleShape).background(if (on) colors.primary else colors.surfaceContainerHigh).selectable(on, role = Role.Tab) { if (on && i == 0) top() else m.tab = i }, Alignment.Center) { Icon(ic, t, Modifier.size(24.dp), if (on) colors.onPrimary else colors.onSurface) }
    }
}

suspend fun shareImage(ctx: Context, l: Library, p: Post, t: Tone) {
    val uri = withContext(Dispatchers.Default) {
        val bm = drawCard(ctx, l, p, t, 1080, 1350, 1080 / 380f, 34f)
        val dir = File(ctx.cacheDir, "share").apply { deleteRecursively(); mkdirs() }; val f = File(dir, "zad-${p.id}.png"); f.outputStream().use { bm.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(ctx, "app.zad.files", f)
    }
    ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).apply { clipData = ClipData.newRawUri(null, uri) }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null))
}
