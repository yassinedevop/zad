package app.zad

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.TextStyle as DayStyle
import java.util.Locale

val BAR = 96.dp // room for the floating tab bar
/** Keeps lines readable on tablets: a centred column of at most [w] dp. */
fun Modifier.column(w: Int) = wrapContentWidth().widthIn(max = w.dp)

/* ---------- feed ---------- */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Feed(m: Model, share: (Post) -> Unit) {
    val ls = m.feedState; val scope = rememberCoroutineScope(); var busy by remember { mutableStateOf(false) }
    LaunchedEffect(ls) { snapshotFlow { (ls.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) > ls.layoutInfo.totalItemsCount - 5 }.distinctUntilChanged().collect { near -> var n = near; while (n) { m.moreFeed(); withFrameNanos { }; n = (ls.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) > ls.layoutInfo.totalItemsCount - 5 } } }
    val center by remember { derivedStateOf { val i = ls.layoutInfo; val mid = (i.viewportStartOffset + i.viewportEndOffset) / 2; i.visibleItemsInfo.firstOrNull { mid in it.offset..it.offset + it.size }?.index } }
    val covered = m.stack.isNotEmpty() || m.story != null
    LaunchedEffect(center, covered) { val p = (m.feed.getOrNull((center ?: 0) - 1) as? Item.P)?.post ?: return@LaunchedEffect; if (covered) return@LaunchedEffect; delay(1500); m.seen(p); delay(7500); m.st.nudge(m.lib!!.book(p), p, .05) }
    PullToRefreshBox(busy, { scope.launch { busy = true; m.refresh(); delay(350); busy = false } }) {
        LazyColumn(Modifier.fillMaxSize().column(600), ls, contentPadding = PaddingValues(bottom = BAR + 24.dp)) {
            item(key = "top") { Column {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 22.dp, end = 14.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("زاد", fontFamily = Amiri, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 54.sp); Spacer(Modifier.weight(1f)); val n = m.st.streak()
                    if (n > 0) Row(Modifier.clip(CircleShape).clickable(onClickLabel = "أيام المداومة") { m.tab = 4 }.background(colors.surfaceVariant).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Ic.sun, null, Modifier.size(18.dp), Color(0xFFD9861A)); Spacer(Modifier.width(6.dp)); Text(ar(n), style = type.titleSmall) }
                }
                LazyRow(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(m.storyAuthors, key = { it }) { a -> val x = m.lib!!.index.authors.getValue(a)
                        Column(Modifier.width(72.dp).clip(RoundedCornerShape(16.dp)).clickable { m.story = a }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.border(2.dp, if (m.st.storySeen(a)) colors.outlineVariant else colors.primary, CircleShape).padding(5.dp)) { Avatar(x, 60.dp) }
                            Text(x.s, Modifier.padding(top = 6.dp), style = type.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } }
            items(m.feed, key = { it.key }, contentType = { it::class }) { when (it) { is Item.P -> PostItem(m, it.post, share); is Item.Dhikr -> DhikrCard(m, it); is Item.Ask -> AskCard(m, it) } }
        }
    }
    Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(colors.background.copy(.94f)))
}

@Composable
private fun DhikrCard(m: Model, d: Item.Dhikr) {
    val h = LocalHapticFeedback.current; val f by animateFloatAsState(d.done / d.n.toFloat(), label = "dhikr"); val line = colors.outlineVariant; val on = colors.primary
    Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("قبل أن تكمل", style = type.titleLarge); Text("اضغط مع كل ذكرة، بقلب حاضر.", style = type.bodyMedium, color = colors.onSurfaceVariant); Spacer(Modifier.height(22.dp))
        Column(Modifier.size(224.dp).clip(CircleShape).clickable(enabled = d.done < d.n) { d.done++; m.st.dhikr(); h.performHapticFeedback(if (d.done == d.n) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove) }
            .drawBehind { val w = 8.dp.toPx(); val o = Offset(w, w); val s = Size(size.width - 2 * w, size.height - 2 * w); drawArc(line, 0f, 360f, false, o, s, style = Stroke(w)); drawArc(on, -90f, -360f * f, false, o, s, style = Stroke(w, cap = StrokeCap.Round)) }.padding(28.dp),
            Arrangement.Center, Alignment.CenterHorizontally) {
            Text(d.text, fontFamily = Amiri, fontWeight = FontWeight.Bold, fontSize = 25.sp, lineHeight = 40.sp, textAlign = TextAlign.Center)
            Text(if (d.done == d.n) "تقبل الله" else ar(d.n - d.done), style = type.titleMedium, color = colors.primary)
        }
    }
}

@Composable
private fun AskCard(m: Model, a: Item.Ask) = Column(Modifier.fillMaxWidth().padding(14.dp).clip(RoundedCornerShape(28.dp)).background(colors.surfaceVariant).padding(24.dp)) {
    if (a.saved) { Text("حفظ في زادك", style = type.titleLarge); Text("أعانك الله عليه.", style = type.bodyMedium, color = colors.onSurfaceVariant); return@Column }
    Text(a.q, style = type.titleLarge); Text("يبقى الجواب على جهازك وحدك.", style = type.bodyMedium, color = colors.onSurfaceVariant)
    Field(a.text, { a.text = it }, "اكتب هنا", Modifier.padding(vertical = 16.dp), colors.background, 3)
    Button({ m.st.journal += Entry(a.q, a.text.trim(), System.currentTimeMillis()); m.st.touch(); a.saved = true }, enabled = a.text.isNotBlank(), modifier = Modifier.height(48.dp)) { Text("احفظ") }
}

@Composable
fun Field(v: String, on: (String) -> Unit, hint: String, modifier: Modifier = Modifier, bg: Color = colors.surfaceVariant, lines: Int = 1, icon: Boolean = false) =
    BasicTextField(v, on, modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg), textStyle = type.bodyLarge.copy(color = colors.onSurface), singleLine = lines == 1, minLines = lines, maxLines = if (lines == 1) 1 else 8, cursorBrush = SolidColor(colors.primary)) { inner ->
        Row(Modifier.heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = if (lines == 1) Alignment.CenterVertically else Alignment.Top) {
            if (icon) { Icon(Ic.search, null, Modifier.size(20.dp), colors.onSurfaceVariant); Spacer(Modifier.width(10.dp)) }
            Box(Modifier.weight(1f)) { if (v.isEmpty()) Text(hint, style = type.bodyLarge, color = colors.onSurfaceVariant); inner() }
        }
    }

/* ---------- explore ---------- */
@Composable
fun Explore(m: Model) {
    val l = m.lib!!; val list = remember(m.topic, m.query, m.st.auto) { l.search(m.query).filter { (if (m.topic == "poem") it.poem else m.topic.isEmpty() || it.t == m.topic) && (m.st.auto || !it.auto) }.sortedBy { m.shuffled[it.id] } }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Field(m.query, { m.query = it }, "ابحث في الأقوال والقصائد", Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp), icon = true)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp)) {
            (listOf("" to "الكل", "poem" to "قصائد") + l.index.topics.toList()).forEach { (k, t) -> Pill(t, m.topic == k) { m.topic = k } }
        }
        if (list.isEmpty()) Text("لم نجد شيئا. جرب كلمة واحدة، مثل: الصبر.", Modifier.fillMaxWidth().padding(40.dp), textAlign = TextAlign.Center, color = colors.onSurfaceVariant)
        else key(m.topic, m.query) { LazyVerticalStaggeredGrid(StaggeredGridCells.Adaptive(164.dp), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = BAR + 24.dp), verticalItemSpacing = 10.dp, horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(list, key = { it.id }) { Tile(m, it) } } }
    }
}

@Composable
fun Pill(t: String, on: Boolean, click: () -> Unit) = Box(Modifier.height(44.dp).clip(CircleShape).background(if (on) colors.onSurface else colors.surfaceVariant).clickable(onClick = click).padding(horizontal = 18.dp), Alignment.Center) { Text(t, style = type.bodyMedium, color = if (on) colors.background else colors.onSurface) }

/* ---------- reels ---------- */
@Composable
fun Reels(m: Model, share: (Post) -> Unit) {
    val ps = rememberPagerState { m.reels.size }; val dark = LocalDark.current
    LaunchedEffect(ps.currentPage) { if (ps.currentPage > m.reels.size - 4) m.moreReels(); delay(1500); if (m.stack.isEmpty()) m.reels.getOrNull(ps.currentPage)?.let { m.seen(it) } }
    m.reels.getOrNull(ps.currentPage)?.let { if (m.stack.isEmpty() && m.story == null) BarIcons(toneOf(it).bg.luminance() > .5f) }
    VerticalPager(ps, Modifier.fillMaxSize(), beyondViewportPageCount = 1) { i ->
        val p = m.reels[i]; val t = toneOf(p); val liked = p.id in m.st.likes; val saved = p.id in m.st.saves
        HeartBox({ m.like(p, true) }, Modifier.fillMaxSize().ground(t)) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(bottom = BAR)) {
                FullQuote(p, t, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 30.dp, vertical = 20.dp))
                Row(Modifier.padding(horizontal = 12.dp)) {
                    Act(if (liked) Ic.heartOn else Ic.heart, "أعجبني", if (liked) Color(0xFFEF4058) else t.ink) { m.like(p) }; Act(Ic.pen, "اكتب خاطرة", t.ink) { m.sheet = Sheet.Note(p) }; Act(Ic.share, "شارك صورة", t.ink) { share(p) }
                    Spacer(Modifier.weight(1f)); Act(if (saved) Ic.saveOn else Ic.save, "احفظ", t.ink) { m.save(p) }
                }
                Column(Modifier.padding(horizontal = 24.dp)) { Source(m, p, t.accent); if (p.auto) Text("مقتطف اختاره البرنامج آليا، فاقرأه في سياقه.", style = type.labelMedium, color = t.ink.copy(.75f)) }
            }
        }
    }
}

/* ---------- stories ---------- */
@Composable
fun Story(m: Model, a: String) {
    val list = remember(a) { m.storyPosts(a) }; var i by remember(a) { mutableIntStateOf(0) }; var held by remember { mutableStateOf(false) }
    val p = list[i]; val t = toneOf(p); val prog = remember(a, i) { Animatable(0f) }; val ms = 5000 + p.x.length * 45
    BarIcons(t.bg.luminance() > .5f)
    fun step(d: Int) { if (i + d in list.indices) i += d else if (d > 0) { val order = m.storyAuthors; m.st.storyDone(a); m.story = order.drop(order.indexOf(a) + 1).firstOrNull { !m.st.storySeen(it) } } }
    LaunchedEffect(a, i) { m.seen(p) }
    LaunchedEffect(a, i, held) { if (!held) { prog.animateTo(1f, tween(((1 - prog.value) * ms).toInt(), easing = LinearEasing)); step(1) } }
    val go by rememberUpdatedState(::step)
    Column(Modifier.fillMaxSize().ground(t).pointerInput(Unit) { detectTapGestures(onPress = { held = true; tryAwaitRelease(); held = false }, onLongPress = {}, onTap = { go(if (it.x < size.width * .67f) 1 else -1) }) }.systemBarsPadding().padding(horizontal = 14.dp)) {
        Row(Modifier.padding(top = 10.dp, bottom = 8.dp), Arrangement.spacedBy(5.dp)) { list.indices.forEach { n -> Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(t.ink.copy(.2f))) { Box(Modifier.fillMaxHeight().fillMaxWidth(if (n < i) 1f else if (n == i) prog.value else 0f).background(t.ink)) } } }
        Row(verticalAlignment = Alignment.CenterVertically) { By(m, p, t.ink, t.ink.copy(.75f), Modifier.weight(1f)); Act(Ic.close, "إغلاق", t.ink) { m.story = null } }
        FullQuote(p, t, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp))
        Box(Modifier.fillMaxWidth().padding(bottom = 14.dp), Alignment.Center) { Source(m, p, t.accent) }
    }
}

/* ---------- library ---------- */
@Composable
fun Shelf(m: Model) {
    val l = m.lib!!; val cur = l.index.books.filter { it.id in m.st.place }.maxByOrNull { m.st.place.getValue(it.id).at }
    LazyVerticalGrid(GridCells.Adaptive(104.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = BAR + 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val full: androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
        item(span = full) { Text("المكتبة", Modifier.statusBarsPadding().padding(top = 14.dp), style = type.headlineMedium) }
        cur?.let { b -> item(span = full) { Row(Modifier.clip(RoundedCornerShape(22.dp)).background(colors.surfaceVariant).clickable { m.open(Dest.Reader(b.id)) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Cover(m, b, Modifier.width(48.dp), true); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { Text("أكمل ${b.t}", style = type.titleMedium); Text("وقفت عند ص ${ar(m.st.place.getValue(b.id).p)}", style = type.bodySmall, color = colors.onSurfaceVariant); Spacer(Modifier.height(8.dp)); Line(m.st.place.getValue(b.id).i / b.n.toFloat()) }
        } } }
        listOf("نثر" to "كتب القلوب", "شعر" to "الدواوين والقصائد").forEach { (k, t) -> item(span = full) { Text(t, Modifier.padding(top = 12.dp), style = type.titleMedium) }; items(l.index.books.filter { it.k == k }, key = { it.id }) { b -> Cover(m, b, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { m.open(Dest.Reader(b.id)) }) } }
    }
}

@Composable
fun Line(f: Float, modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(colors.outlineVariant)) { Box(Modifier.fillMaxHeight().fillMaxWidth(f.coerceIn(0f, 1f)).background(colors.primary)) }

@Composable
fun AuthorPage(m: Model, id: String) {
    val l = m.lib!!; val a = l.index.authors.getValue(id); val posts = remember(id, m.st.auto) { l.posts.filter { l.book(it).a == id && (m.st.auto || !it.auto) } }
    Column(Modifier.fillMaxSize().background(colors.background)) {
        TopRow(a.n, { m.stack.removeLastOrNull() }, a.d)
        LazyVerticalStaggeredGrid(StaggeredGridCells.Adaptive(164.dp), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 40.dp), verticalItemSpacing = 10.dp, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item(span = StaggeredGridItemSpan.FullLine) { LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) { items(l.index.books.filter { it.a == id }) { b -> Cover(m, b, Modifier.width(108.dp).clip(RoundedCornerShape(16.dp)).clickable { m.open(Dest.Reader(b.id)) }) } } }
            items(posts, key = { it.id }) { Tile(m, it) }
        }
    }
}

/* ---------- reader ---------- */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Reader(m: Model, d: Dest.Reader) {
    val l = m.lib!!; val b = l.books.getValue(d.book); val post = d.post?.let { l.byId[it] }; val scope = rememberCoroutineScope()
    var rows by remember(d) { mutableStateOf<List<Row>?>(null) }; val ls = rememberLazyListState(); var toc by remember { mutableStateOf<List<TocRow>?>(null) }; var failed by remember { mutableStateOf(false) }
    var aim by remember(d) { mutableStateOf(-1) } // row whose highlight should be brought into view once laid out
    LaunchedEffect(d) {
        val r = try { val bl = l.blocks(b); kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { rows(bl, post) } } catch (e: java.io.IOException) { failed = true; return@LaunchedEffect }
        val want = d.at ?: m.st.place[b.id]?.i ?: 0; val hl = if (post != null) r.indexOfFirst { it.hl != null } else -1
        rows = r; val at = if (hl >= 0) hl else r.indexOfFirst { it.i >= want }.coerceAtLeast(0); aim = hl; ls.scrollToItem(at)
    }
    val first by remember { derivedStateOf { ls.firstVisibleItemIndex } }; val cur = rows?.getOrNull(first)
    LaunchedEffect(rows) { if (rows != null) snapshotFlow { ls.firstVisibleItemIndex }.distinctUntilChanged().collect { i -> rows?.getOrNull(i)?.let { m.st.place[b.id] = Place(it.i, it.p, System.currentTimeMillis()); if (i % 5 == 0 || m.st.day().r == 0) m.st.read() else m.st.touch() } } }
    Column(Modifier.fillMaxSize().background(colors.background)) {
        TopRow(b.t, { m.stack.removeLastOrNull() }, cur?.let { "${if (b.vols > 1) "ج ${ar(it.v)}، " else ""}ص ${ar(it.p)} من ${ar(b.last)}" }) {
            TextButton({ m.st.rf = (m.st.rf - 2).coerceAtLeast(16); m.st.touch() }) { Text("ا−", style = type.titleSmall, color = colors.onSurface) }
            TextButton({ m.st.rf = (m.st.rf + 2).coerceAtMost(38); m.st.touch() }) { Text("ا+", style = type.titleMedium, color = colors.onSurface) }
            Act(Ic.list, "الفهرس") { scope.launch { toc = l.toc(b) } }
        }
        Line(if (cur == null) 0f else cur.i / b.n.toFloat(), Modifier.height(2.dp))
        val r = rows
        if (r == null) Box(Modifier.fillMaxSize(), Alignment.Center) { if (failed) Text("تعذر فتح الكتاب.") else CircularProgressIndicator() }
        else LazyColumn(Modifier.fillMaxSize().column(720), ls, contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 80.dp)) { items(r.size, contentType = { r[it].k }) { n -> RowView(m, r[n], b.vols > 1) { y -> if (n == aim) { aim = -1; scope.launch { ls.scrollToItem(n, (y - ls.layoutInfo.viewportSize.height / 3)) } } } } }
    }
    toc?.let { list -> ModalBottomSheet({ toc = null }) { Text("الفهرس", Modifier.padding(horizontal = 24.dp), style = type.titleLarge); LazyColumn(contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)) {
        if (list.isEmpty()) item { Text("ليس لهذا الكتاب فهرس.", color = colors.onSurfaceVariant) }
        items(list) { x -> Row(Modifier.fillMaxWidth().clickable { toc = null; rows?.indexOfFirst { it.i >= x.i }?.takeIf { it >= 0 }?.let { scope.launch { ls.scrollToItem(it) } } }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) { Text(x.name, Modifier.weight(1f), style = type.bodyLarge); Text((if (b.vols > 1) ar(x.v) + "/" else "") + ar(x.p), Modifier.padding(start = 12.dp), style = type.labelMedium, color = colors.onSurfaceVariant) } }
    } } }
}

@Composable
private fun RowView(m: Model, r: Row, vols: Boolean, onMark: (Int) -> Unit) {
    val fs = m.st.rf.sp; val hi = if (LocalDark.current) Color(0xFF3E4A1E) else Color(0xFFFFF0B8); val accent = colors.primary
    if (r.newPage) Text((if (vols) "ج ${ar(r.v)} · " else "") + "ص ${ar(r.p)}", Modifier.fillMaxWidth().padding(vertical = 10.dp), textAlign = TextAlign.Center, style = type.labelSmall, color = colors.onSurfaceVariant)
    when (r.k) {
        'h' -> Text(r.t, Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 10.dp), fontFamily = Amiri, fontWeight = FontWeight.Bold, fontSize = fs * 1.15f, lineHeight = 1.6.em, textAlign = TextAlign.Center, color = accent)
        'v' -> Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(12.dp)).background(if (r.hl != null) hi else Color.Transparent), horizontalAlignment = Alignment.CenterHorizontally) { r.t.split(" * ").forEachIndexed { i, h -> Text(h, fontFamily = Amiri, fontSize = fs, lineHeight = 1.7.em, textAlign = TextAlign.Center, color = if (i == 0) colors.onSurface else accent) } }
        else -> Text(remember(r, hi, accent) { buildAnnotatedString {
            append(r.t.replace('{', '﴿').replace('}', '﴾')); Regex("\\{[^{}]+\\}").findAll(r.t).forEach { addStyle(SpanStyle(color = accent), it.range.first, it.range.last + 1) }
            r.hl?.let { addStyle(SpanStyle(background = hi), it.first, it.last + 1) }
        } }, Modifier.fillMaxWidth().padding(bottom = if (r.more) 0.dp else 14.dp), fontFamily = Amiri, fontSize = fs, lineHeight = 1.85.em, textAlign = TextAlign.Justify,
            onTextLayout = { x -> r.hl?.let { onMark(x.getLineTop(x.getLineForOffset(it.first)).toInt()) } })
    }
}

/* ---------- mine ---------- */
@Composable
fun Mine(m: Model) {
    val l = m.lib!!; val st = m.st; var part by rememberSaveable { mutableIntStateOf(0) }
    fun pick(x: Map<String, Long>) = x.entries.sortedByDescending { it.value }.mapNotNull { l.byId[it.key] }
    LazyVerticalStaggeredGrid(StaggeredGridCells.Adaptive(164.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = BAR + 24.dp), verticalItemSpacing = 10.dp, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item(span = StaggeredGridItemSpan.FullLine) { Column(Modifier.statusBarsPadding().padding(top = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("زادك", Modifier.weight(1f), style = type.headlineMedium); Act(Ic.gear, "الإعدادات") { m.open(Dest.Settings) } }
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp).clip(RoundedCornerShape(24.dp)).background(colors.surfaceVariant).padding(vertical = 20.dp)) { listOf(st.streak() to "أيام متصلة", st.day().r to "قراءات اليوم", st.day().d to "أذكار اليوم").forEach { (n, t) -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Text(ar(n), style = type.headlineMedium); Text(t, style = type.labelMedium, color = colors.onSurfaceVariant) } } }
            Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), Arrangement.SpaceBetween) { (6 downTo 0).forEach { n -> val d = LocalDate.now().minusDays(n.toLong()); val on = (st.days[d.toString()]?.r ?: 0) > 0
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(32.dp).clip(CircleShape).background(if (on) colors.primary else colors.surfaceVariant)); Text(d.dayOfWeek.getDisplayName(DayStyle.SHORT, Locale.forLanguageTag("ar")), Modifier.padding(top = 4.dp), style = type.labelSmall, color = colors.onSurfaceVariant) } } }
            Row(Modifier.padding(bottom = 6.dp), Arrangement.spacedBy(8.dp)) { listOf("المحفوظات", "الإعجابات", "الخواطر").forEachIndexed { i, t -> Pill(t, part == i) { part = i } } }
        } }
        fun empty(t: String) = item(span = StaggeredGridItemSpan.FullLine) { Text(t, Modifier.padding(vertical = 30.dp), textAlign = TextAlign.Center, color = colors.onSurfaceVariant) }
        when (part) {
            0 -> pick(st.saves).let { if (it.isEmpty()) empty("اضغط علامة الحفظ تحت أي قول لتجده هنا.") else items(it, key = { p -> p.id }) { p -> Tile(m, p) } }
            1 -> pick(st.likes).let { if (it.isEmpty()) empty("اضغط مرتين على أي بطاقة أعجبتك.") else items(it, key = { p -> p.id }) { p -> Tile(m, p) } }
            else -> { val notes = st.notes.entries.mapNotNull { e -> l.byId[e.key]?.let { it to e.value } }
                if (notes.isEmpty() && st.journal.isEmpty()) empty("ما تكتبه يبقى على جهازك.")
                items(notes, span = { StaggeredGridItemSpan.FullLine }) { (p, n) -> NoteRow(n, p.short.take(70) + "…") { m.open(Dest.PostPage(p.id)) } }
                items(st.journal.reversed(), span = { StaggeredGridItemSpan.FullLine }) { NoteRow(it.a, it.q, null) } }
        }
    }
}
@Composable
private fun NoteRow(a: String, b: String, click: (() -> Unit)?) = Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceVariant).let { if (click != null) it.clickable(onClick = click) else it }.padding(16.dp)) { Text(a, style = type.bodyLarge); Text(b, Modifier.padding(top = 4.dp), style = type.bodySmall, color = colors.onSurfaceVariant) }

@Composable
fun Settings(m: Model, export: () -> Unit, import: () -> Unit) = Column(Modifier.fillMaxSize().background(colors.background)) {
    TopRow("الإعدادات", { m.stack.removeLastOrNull() })
    Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 22.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().clickable { m.st.auto = !m.st.auto; m.st.touch() }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) { Two("المقتطفات الآلية", "فقرات من الكتب لم تراجع واحدة واحدة", Modifier.weight(1f)); Switch(m.st.auto, null) }
        val c = androidx.compose.ui.platform.LocalContext.current
        Row(Modifier.fillMaxWidth().clickable { m.st.photos = !m.st.photos; m.st.flush(); m.redrawWidget() }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) { Two("صور خلف الأقوال", "سماء وجبال وعمارة، بلا أشخاص", Modifier.weight(1f)); Switch(m.st.photos, null) }
        if (android.appwidget.AppWidgetManager.getInstance(c).isRequestPinAppWidgetSupported) Two("أضف قول اليوم إلى الشاشة الرئيسية", "أداة تتجدد كل يوم", Modifier.fillMaxWidth().clickable { android.appwidget.AppWidgetManager.getInstance(c).requestPinAppWidget(Widget.name(c), null, null) }.padding(vertical = 14.dp))
        Reminder(m)
        Two("نسخة احتياطية", "محفوظاتك وخواطرك في ملف", Modifier.fillMaxWidth().clickable(onClick = export).padding(vertical = 14.dp))
        Two("استرجاع نسخة", "من هذا التطبيق أو من نسخة المتصفح", Modifier.fillMaxWidth().clickable(onClick = import).padding(vertical = 14.dp))
        Text("ما يميل إليه قلبك", Modifier.padding(top = 26.dp), style = type.titleMedium)
        Text("يتعلم الترتيب من إعجابك وحفظك وطول وقوفك.", Modifier.padding(bottom = 10.dp), style = type.bodySmall, color = colors.onSurfaceVariant)
        m.lib!!.index.topics.map { (k, t) -> t to (m.st.w["t:$k"] ?: 1.0) }.sortedByDescending { it.second }.take(6).forEach { (t, w) -> Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Text(t, Modifier.width(130.dp), style = type.bodyMedium); Line((w / 4).toFloat()) } }
        Text("لا يتصل التطبيق بالإنترنت أبدا، ولا يخرج شيء من جهازك إلا ما تشاركه بنفسك.\n\nالصور ملك عام، من ويكيميديا كومنز وOpenverse.\n\nنصوص الكتب من مدونة OpenITI برخصة CC BY-NC-SA 4.0. النص رقمي وقد تقع فيه أخطاء نسخ، فارجع إلى المطبوع عند النقل. والأحاديث المذكورة داخل الكتب لم تخرج هنا.", Modifier.padding(vertical = 28.dp), style = type.bodySmall, color = colors.onSurfaceVariant)
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Reminder(m: Model) {
    val ctx = androidx.compose.ui.platform.LocalContext.current; val st = m.st; val scope = rememberCoroutineScope(); var pick by remember { mutableStateOf(false) }; var ok by remember { mutableStateOf(Daily.allowed(ctx)) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) { ok = Daily.allowed(ctx); onPauseOrDispose { } }
    val phone = { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)) }
    Row(Modifier.fillMaxWidth().clickable { if (!ok) phone() else { st.notify = !st.notify; m.reschedule() } }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Two("إشعار كل يوم", if (ok) "قول واحد من كلام العلماء" else "الإشعارات مقفلة. اضغط لتفتحها من إعدادات الهاتف", Modifier.weight(1f)); Switch(st.notify && ok, null) }
    if (st.notify && ok) {
        Row(Modifier.fillMaxWidth().clickable { pick = true }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) { Text("وقت الإشعار", Modifier.weight(1f), style = type.titleMedium); Text("${ar(st.nh).padStart(2, '٠')}:${ar(st.nm).padStart(2, '٠')}", style = type.titleMedium, color = colors.primary) }
        Two("أرسل إشعارا الآن", "لترى كيف يظهر", Modifier.fillMaxWidth().clickable { scope.launch(kotlinx.coroutines.Dispatchers.IO) { Daily.show(ctx) } }.padding(vertical = 14.dp))
    }
    if (pick) { val t = rememberTimePickerState(st.nh, st.nm, true); AlertDialog({ pick = false }, { TextButton({ st.nh = t.hour; st.nm = t.minute; m.reschedule(); pick = false }) { Text("حسنا") } }, dismissButton = { TextButton({ pick = false }) { Text("إلغاء") } }, text = { TimeInput(t) }) }
}

@Composable
private fun Two(a: String, b: String, modifier: Modifier) = Column(modifier) { Text(a, style = type.titleMedium); Text(b, style = type.bodySmall, color = colors.onSurfaceVariant) }
