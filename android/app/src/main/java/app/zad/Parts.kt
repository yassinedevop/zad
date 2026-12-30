package app.zad

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val type @Composable get() = MaterialTheme.typography
val colors @Composable get() = MaterialTheme.colorScheme

/** Quran citations are marked { } in the sources; show them in the usual ornate brackets. */
fun quran(t: String, accent: Color): AnnotatedString = buildAnnotatedString {
    var at = 0
    for (m in Regex("\\{[^{}]+\\}").findAll(t)) { append(t.substring(at, m.range.first)); withStyle(SpanStyle(color = accent)) { append("﴿" + m.value.drop(1).dropLast(1) + "﴾") }; at = m.range.last + 1 }
    append(t.substring(at))
}
fun poemText(verses: List<List<String>>, accent: Color) = buildAnnotatedString {
    verses.forEachIndexed { i, v -> if (i > 0) append("\n"); append(v[0]); v.getOrNull(1)?.let { append("\n"); withStyle(SpanStyle(color = accent)) { append(it) } } }
}

@Composable
fun Act(icon: ImageVector, label: String, tint: Color = colors.onSurface, onClick: () -> Unit) =
    IconButton(onClick, Modifier.size(48.dp)) { Icon(icon, label, Modifier.size(25.dp), tint) }

@Composable
fun Avatar(a: Author, size: Dp = 40.dp) {
    val t = toneAt(a.c, LocalDark.current)
    Box(Modifier.size(size).clip(CircleShape).background(t.bg), Alignment.Center) {
        Text(a.s.removePrefix("ابن ").removePrefix("أبو ").removePrefix("ال").take(1), color = t.accent, fontFamily = Amiri, fontWeight = FontWeight.Bold, fontSize = (size.value * .42f).sp, lineHeight = (size.value * .6f).sp)
    }
}

@Composable
fun By(m: Model, p: Post, ink: Color = colors.onSurface, dim: Color = colors.onSurfaceVariant, modifier: Modifier = Modifier) {
    val l = m.lib!!
    Row(modifier.clip(RoundedCornerShape(12.dp)).clickable { m.open(Dest.AuthorPage(l.book(p).a)) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(l.author(p)); Spacer(Modifier.width(12.dp))
        Column { Text(l.author(p).s, style = type.titleSmall, color = ink); Text(if (p.poem) p.n!! else l.book(p).t, style = type.labelMedium, color = dim, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

/** Card ground: the colour at once, then its photo as soon as it is decoded off the main thread. */
@Composable
fun Modifier.ground(t: Tone, small: Boolean = false): Modifier {
    val base = background(t.bg); val id = t.photo ?: return base; val ctx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val img by produceState(Photos.cached(id, small)?.asImageBitmap(), id) { value = value.takeIf { Photos.cached(id, small) != null } ?: withContext(Dispatchers.IO) { Photos.load(ctx, id, small) }?.asImageBitmap() }
    return base.drawBehind { img?.let { b ->
        val k = maxOf(size.width / b.width, size.height / b.height); val w = (size.width / k).toInt().coerceIn(1, b.width); val h = (size.height / k).toInt().coerceIn(1, b.height)
        drawImage(b, IntOffset((b.width - w) / 2, (b.height - h) / 2), IntSize(w, h), dstSize = IntSize(size.width.toInt() + 1, size.height.toInt() + 1))
    } }
}

private fun size(n: Int) = when { n < 45 -> 38; n < 90 -> 33; n < 150 -> 28; n < 230 -> 25; n < 340 -> 23; else -> 21 }
private fun short(p: Post) = p.x.length < 90
private val Balanced = LineBreak(LineBreak.Strategy.Balanced, LineBreak.Strictness.Default, LineBreak.WordBreak.Default)

/** How many characters open the saying: up to its first pause, or its first few words. */
fun leadEnd(x: String): Int {
    val pause = x.indexOfFirst { it in "،؛:؟!." }
    if (pause in 8..48) return pause + 1
    var at = 0; repeat(4) { at = x.indexOf(' ', at + 1).also { i -> if (i < 0) return x.length } }
    // never stop on a word that leans on the next one
    while (true) { val s = x.lastIndexOf(' ', at - 1); if (s < 0 || x.substring(s + 1, at) !in LEANS) return at; at = s }
}
private val LEANS = "إلى الى على في فى من عن أن إن ان لا ما لم لن أو ثم بل قد هو هي كل بين مع إذا اذا كان الذي التي ولا وما ومن وإن وأن وفي وهو وهي فإن لك له به بها فيه فيها غير حتى يا أي عبد رجل كما هذا هذه".split(' ').toSet()

/** Long sayings get a bold opening over a slightly softer body, so the eye has a place to start. */
private fun saying(p: Post, t: Tone) = buildAnnotatedString {
    append(quran(p.x, t.accent)); if (short(p)) return@buildAnnotatedString
    val e = leadEnd(p.x); addStyle(SpanStyle(fontWeight = FontWeight.Bold), 0, e)
    if ('{' !in p.x) addStyle(SpanStyle(color = t.ink.copy(alpha = .86f)), e, p.x.length)
}

/** Classical layout: the first half of a verse hangs right, its answer hangs left. */
private fun staggered(verses: List<List<String>>, t: Tone) = buildAnnotatedString {
    verses.forEach { v ->
        withStyle(ParagraphStyle(textAlign = TextAlign.Start)) { append(v[0]) }
        v.getOrNull(1)?.let { withStyle(ParagraphStyle(textAlign = TextAlign.End)) { withStyle(SpanStyle(color = t.accent)) { append(it) } } }
    }
}

@Composable
private fun Mark(t: Tone, modifier: Modifier = Modifier) = Canvas(modifier.size(34.dp, 24.dp)) {
    for (x in listOf(0f, size.width * .54f)) { val w = size.width * .46f; val h = size.height
        drawPath(Path().apply { moveTo(x + w, 0f); lineTo(x, 0f); lineTo(x, h * .62f); lineTo(x + w * .5f, h * .62f); quadraticTo(x + w * .5f, h * .86f, x + w * .1f, h); quadraticTo(x + w, h * .95f, x + w, h * .55f); close() }, t.accent.copy(alpha = .55f)) }
}

/** The card in the feed. Grows with its text; poems swipe three verses at a time. */
@Composable
fun QuoteCard(m: Model, p: Post, modifier: Modifier = Modifier) {
    val t = toneOf(p)
    HeartBox({ m.like(p, true) }, modifier.clip(RoundedCornerShape(28.dp)).ground(t)) {
        if (p.poem) {
            val pages = remember(p.id) { p.verses.chunked(3).let { c -> if (c.size > 1 && c.last().size == 1) c.dropLast(2) + listOf(c[c.size - 2].dropLast(1), listOf(c[c.size - 2].last()) + c.last()) else c } }
            val ps = rememberPagerState { pages.size }
            Column(Modifier.fillMaxWidth()) {
                HorizontalPager(ps, beyondViewportPageCount = 1) { i ->
                    Column(Modifier.fillMaxWidth().heightIn(min = 370.dp).padding(28.dp), Arrangement.spacedBy(20.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                        pages[i].forEach { v -> Text(staggered(listOf(v), t), Modifier.fillMaxWidth(), color = t.ink, fontFamily = Amiri, fontWeight = FontWeight.Bold, fontSize = 25.sp, lineHeight = 43.sp) }
                    }
                }
                if (pages.size > 1) Row(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 20.dp), Arrangement.spacedBy(6.dp)) {
                    pages.indices.forEach { Box(Modifier.height(6.dp).width(if (it == ps.currentPage) 18.dp else 6.dp).clip(CircleShape).background(t.ink.copy(if (it == ps.currentPage) .9f else .3f))) }
                }
            }
        } else Column(Modifier.fillMaxWidth().heightIn(min = 370.dp).padding(horizontal = 28.dp, vertical = 32.dp), Arrangement.Center, if (short(p)) Alignment.CenterHorizontally else Alignment.Start) {
            Mark(t); Spacer(Modifier.height(18.dp))
            Text(saying(p, t), color = t.ink, fontFamily = Amiri, fontWeight = if (short(p)) FontWeight.Bold else FontWeight.Normal, fontSize = size(p.x.length).sp, lineHeight = 1.72.em, textAlign = if (short(p)) TextAlign.Center else TextAlign.Start, style = TextStyle(lineBreak = Balanced))
            p.s?.let { Spacer(Modifier.height(14.dp)); Text(it, color = t.accent, style = type.titleSmall) }
        }
    }
}

/** Fills whatever space it is given, shrinking the text until all of it fits. */
@Composable
fun FullQuote(p: Post, t: Tone, modifier: Modifier) = Column(modifier, Arrangement.Center, if (short(p)) Alignment.CenterHorizontally else Alignment.Start) {
    val bold = p.poem || short(p)
    if (!p.poem) { Mark(t); Spacer(Modifier.height(18.dp)) }
    BasicText(if (p.poem) staggered(p.verses.take(5), t) else saying(p, t), Modifier.weight(1f, fill = false).then(if (short(p) && !p.poem) Modifier else Modifier.fillMaxWidth()),
        style = TextStyle(color = t.ink, fontFamily = Amiri, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, lineHeight = 1.72.em, textAlign = if (short(p) && !p.poem) TextAlign.Center else TextAlign.Start, lineBreak = Balanced),
        autoSize = TextAutoSize.StepBased(12.sp, if (p.poem) 27.sp else if (short(p)) 42.sp else 31.sp, 1.sp))
    p.s?.let { Spacer(Modifier.height(14.dp)); Text(it, color = t.accent, style = type.titleSmall) }
}

@Composable
fun HeartBox(onLike: () -> Unit, modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    val s = remember { Animatable(0f) }; val a = remember { Animatable(0f) }; val scope = rememberCoroutineScope(); val h = LocalHapticFeedback.current
    val like by rememberUpdatedState(onLike)
    Box(modifier.pointerInput(Unit) { detectTapGestures(onDoubleTap = {
        like(); h.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch { s.snapTo(.3f); a.snapTo(1f); s.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)); a.animateTo(0f, tween(260)) }
    }) }) {
        content()
        if (a.value > 0f) Icon(Ic.heartOn, null, Modifier.align(Alignment.Center).size(104.dp).graphicsLayer { scaleX = s.value; scaleY = s.value; alpha = a.value }, tint = Color(0xFFEF4058))
    }
}

@Composable
fun PostItem(m: Model, p: Post, share: (Post) -> Unit) {
    val l = m.lib!!; val liked = p.id in m.st.likes; val saved = p.id in m.st.saves
    Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 18.dp)) {
        Row(Modifier.padding(start = 20.dp, end = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) { By(m, p, modifier = Modifier.weight(1f)); Act(Ic.more, "خيارات", colors.onSurfaceVariant) { m.sheet = Sheet.Options(p) } }
        QuoteCard(m, p, Modifier.padding(horizontal = 14.dp))
        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
            Act(if (liked) Ic.heartOn else Ic.heart, "أعجبني", if (liked) colors.error else colors.onSurface) { m.like(p) }
            Act(Ic.pen, "اكتب خاطرة") { m.sheet = Sheet.Note(p) }; Act(Ic.share, "شارك صورة") { share(p) }
            Spacer(Modifier.weight(1f)); Act(if (saved) Ic.saveOn else Ic.save, "احفظ", if (saved) colors.primary else colors.onSurface) { m.save(p) }
        }
        Column(Modifier.padding(horizontal = 22.dp)) {
            Source(m, p, colors.primary)
            Text(l.index.topics.getValue(p.t), Modifier.clip(RoundedCornerShape(8.dp)).clickable { m.openTopic(p.t) }.padding(vertical = 4.dp), style = type.bodySmall, color = colors.onSurfaceVariant)
            if (p.auto) Text("مقتطف اختاره البرنامج آليا، فاقرأه في سياقه.", style = type.bodySmall, color = colors.onSurfaceVariant)
            if (l.book(p).note.isNotEmpty()) Text(l.book(p).note, style = type.bodySmall, color = colors.onSurfaceVariant)
            m.st.notes[p.id]?.let { Text(it, Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surfaceVariant).clickable { m.sheet = Sheet.Note(p) }.padding(14.dp), style = type.bodyLarge) }
        }
    }
}

@Composable
fun Source(m: Model, p: Post, color: Color) = Text("${m.lib!!.ref(p)}  ·  اقرأ في الكتاب",
    Modifier.clip(RoundedCornerShape(8.dp)).clickable { m.open(Dest.Reader(p.b, p.i, p.id)) }.padding(vertical = 6.dp), style = type.titleSmall, color = color)

@Composable
fun Tile(m: Model, p: Post) {
    val t = toneOf(p)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).ground(t, true).clickable { m.open(Dest.PostPage(p.id)) }.padding(16.dp)) {
        Column {
            Text(if (p.poem) poemText(p.verses.take(2), t.accent) else quran(p.x, t.accent), color = t.ink, fontFamily = Amiri, fontSize = 17.sp, lineHeight = 29.sp, maxLines = 7, overflow = TextOverflow.Ellipsis)
            Text(m.lib!!.author(p).s, Modifier.padding(top = 8.dp), color = t.accent, style = type.labelMedium)
        }
    }
}

@Composable
fun Cover(m: Model, b: Book, modifier: Modifier = Modifier, small: Boolean = false) {
    val t = toneAt(m.lib!!.index.books.indexOf(b), LocalDark.current)
    Box(modifier.aspectRatio(.7f).clip(RoundedCornerShape(if (small) 8.dp else 16.dp)).background(t.bg).padding(if (small) 4.dp else 12.dp)) {
        Text(b.t, Modifier.align(Alignment.Center), color = t.ink, fontFamily = Amiri, fontWeight = FontWeight.Bold, fontSize = if (small) 9.sp else 19.sp, lineHeight = if (small) 13.sp else 30.sp, textAlign = TextAlign.Center)
        if (!small) Text(m.lib!!.index.authors.getValue(b.a).s, Modifier.align(Alignment.BottomCenter), color = t.accent, style = type.labelSmall, maxLines = 1)
    }
}

@Composable
fun TopRow(title: String, onBack: () -> Unit, sub: String? = null, actions: @Composable RowScope.() -> Unit = {}) =
    Row(Modifier.fillMaxWidth().background(colors.background).statusBarsPadding().height(60.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Act(Ic.back, "رجوع", onClick = onBack)
        Column(Modifier.weight(1f)) { Text(title, style = type.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis); sub?.let { Text(it, style = type.labelSmall, color = colors.onSurfaceVariant) } }
        actions()
    }
