package app.zad

import android.content.res.AssetManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.time.LocalDate
import kotlin.math.ln
import kotlin.random.Random

@Serializable
data class Post(
    val id: String, val b: String, val i: Int, val v: Int, val p: Int, val t: String, val x: String,
    val pe: Int? = null, val a: Int = 0, val k: String? = null, val n: String? = null, val s: String? = null,
) {
    val auto get() = a == 1
    val poem get() = k == "q"
    val short get() = x.replace(" * ", " … ").replace("\n", "، ")
    val verses get() = x.split('\n').map { it.split(" * ") }
}

@Serializable data class Author(val s: String, val n: String, val d: String, val c: Int)
@Serializable data class Book(val id: String, val t: String, val a: String, val k: String, val n: Int, val s: List<Int>, val vols: Int, val last: Int, val note: String)
@Serializable data class Index(val authors: Map<String, Author>, val books: List<Book>, val topics: Map<String, String>)
data class Block(val k: Char, val t: String, val v: Int, val p: Int)
data class TocRow(val name: String, val i: Int, val p: Int, val v: Int)

val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

fun ar(n: Int) = n.toString().map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")
fun fold(s: String) = s.replace(Regex("[\u064b-\u0652\u0640]"), "").replace(Regex("[أإآ]"), "ا").replace('ى', 'ي').replace('ة', 'ه')

class Library(val index: Index, val posts: List<Post>, private val assets: AssetManager?) {
    val books = index.books.associateBy { it.id }
    val byId = posts.associateBy { it.id }
    private val folded by lazy { posts.associate { it.id to fold("${it.x} ${it.n.orEmpty()} ${book(it).t} ${author(it).n}") } }
    fun book(p: Post) = books.getValue(p.b)
    fun author(p: Post) = index.authors.getValue(book(p).a)
    fun ref(p: Post) = "${book(p).t}، ${if (book(p).vols > 1) "ج ${ar(p.v)}، " else ""}ص ${ar(p.p)}${p.pe?.let { "–" + ar(it) } ?: ""}"
    fun plain(p: Post) = "${p.x.replace(" * ", " … ")}\n${p.s?.let { "$it، نقله " } ?: ""}${author(p).s}، ${ref(p)}"
    fun search(q: String): List<Post> { val f = fold(q.trim()); return if (f.isEmpty()) posts else posts.filter { f in folded.getValue(it.id) } }

    suspend fun blocks(b: Book): List<Block> = withContext(Dispatchers.IO) {
        b.s.indices.flatMap { n -> rows("books/${b.id}/$n.json").map { r -> Block(r[0].jsonPrimitive.content[0], r[1].jsonPrimitive.content, r[2].jsonPrimitive.int, r[3].jsonPrimitive.int) } }
    }
    suspend fun toc(b: Book): List<TocRow> = withContext(Dispatchers.IO) {
        rows("books/${b.id}/toc.json").map { r -> TocRow(r[0].jsonPrimitive.content, r[1].jsonPrimitive.int, r[2].jsonPrimitive.int, r[3].jsonPrimitive.int) }
    }
    private fun rows(path: String): List<JsonArray> = json.parseToJsonElement(assets!!.text(path)).jsonArray.map { it.jsonArray }

    companion object {
        private fun AssetManager.text(p: String) = open(p).use { it.readBytes().decodeToString() }
        suspend fun load(a: AssetManager) = withContext(Dispatchers.IO) {
            Library(json.decodeFromString(a.text("index.json")), json.decodeFromString<List<Post>>(a.text("posts.json")) + json.decodeFromString<List<Post>>(a.text("more.json")), a)
        }
    }
}

/* ---- what the reader keeps. Same file format as the web version's backup. ---- */
@Serializable data class Day(val r: Int = 0, val d: Int = 0)
@Serializable data class Place(val i: Int = 0, val p: Int = 1, val at: Long = 0)
@Serializable data class Entry(val q: String, val a: String, val at: Long = 0)
@Serializable
data class Saved(
    val likes: Map<String, Long> = emptyMap(), val saves: Map<String, Long> = emptyMap(), val notes: Map<String, String> = emptyMap(),
    val seen: Map<String, Long> = emptyMap(), val w: Map<String, Double> = emptyMap(), val days: Map<String, Day> = emptyMap(),
    val place: Map<String, Place> = emptyMap(), val stories: Map<String, String> = emptyMap(),
    val auto: Boolean = true, val rf: Int = 22, val journal: List<Entry> = emptyList(),
    val notify: Boolean = true, val nh: Int = 8, val nm: Int = 0, val asked: Boolean = false, val photos: Boolean = true,
)

class Store(private val file: File, private val scope: CoroutineScope) {
    val likes = mutableStateMapOf<String, Long>(); val saves = mutableStateMapOf<String, Long>(); val notes = mutableStateMapOf<String, String>()
    val seen = HashMap<String, Long>(); val w = mutableStateMapOf<String, Double>(); val days = mutableStateMapOf<String, Day>()
    val place = mutableStateMapOf<String, Place>(); val stories = mutableStateMapOf<String, String>(); val journal = mutableStateListOf<Entry>()
    var auto by mutableStateOf(true); var rf by mutableIntStateOf(22)
    var notify by mutableStateOf(true); var nh by mutableIntStateOf(8); var nm by mutableIntStateOf(0); var asked = false; var photos by mutableStateOf(true)
    private var job: Job? = null

    init {
        if (file.exists()) runCatching { set(json.decodeFromString(file.readText())) }
            .onFailure { file.copyTo(File(file.path + ".bad"), overwrite = true) } // never silently lose someone's notes
    }

    fun set(s: Saved) {
        likes.clear(); likes.putAll(s.likes); saves.clear(); saves.putAll(s.saves); notes.clear(); notes.putAll(s.notes)
        seen.clear(); seen.putAll(s.seen); w.clear(); w.putAll(s.w); days.clear(); days.putAll(s.days)
        place.clear(); place.putAll(s.place); stories.clear(); stories.putAll(s.stories); journal.clear(); journal.addAll(s.journal)
        auto = s.auto; rf = s.rf.coerceIn(16, 38)
        notify = s.notify; nh = s.nh.coerceIn(0, 23); nm = s.nm.coerceIn(0, 59); asked = s.asked; photos = s.photos
    }
    fun get() = Saved(likes.toMap(), saves.toMap(), notes.toMap(), seen.toMap(), w.toMap(), days.toMap(), place.toMap(), stories.toMap(), auto, rf, journal.toList(), notify, nh, nm, asked, photos)
    fun export() = json.encodeToString(get())
    fun import(text: String): Boolean {
        val o = runCatching { json.parseToJsonElement(text) as? kotlinx.serialization.json.JsonObject }.getOrNull() ?: return false
        if (listOf("likes", "saves", "days").any { it !in o }) return false
        val s = runCatching { json.decodeFromString<Saved>(text) }.getOrNull() ?: return false
        set(s); flush(); return true
    }
    fun touch() { if (job?.isActive != true) job = scope.launch { delay(600); val s = get(); withContext(Dispatchers.IO) { write(s) } } }
    fun flush() { job?.cancel(); write(get()) }
    @Synchronized private fun write(s: Saved) {
        val t = File(file.path + ".tmp"); t.writeText(json.encodeToString(s)); if (!t.renameTo(file)) { file.delete(); t.renameTo(file) }
    }

    private val today get() = LocalDate.now().toString()
    fun day() = days[today] ?: Day()
    fun read() { days[today] = day().let { it.copy(r = it.r + 1) }; touch() }
    fun dhikr() { days[today] = day().let { it.copy(d = it.d + 1) }; touch() }
    fun streak(): Int { var d = LocalDate.now(); if (day().r == 0) d = d.minusDays(1); var n = 0; while ((days[d.toString()]?.r ?: 0) > 0) { n++; d = d.minusDays(1) }; return n }
    fun storySeen(a: String) = stories[a] == today
    fun storyDone(a: String) { stories[a] = today; touch() }
    fun nudge(book: Book, p: Post, by: Double) { for (k in listOf("t:${p.t}", "a:${book.a}")) w[k] = ((w[k] ?: 1.0) + by).coerceIn(.15, 4.0); touch() }
}

/** Endless order: unseen first and weighted by taste, then whatever was seen longest ago. */
class Deck(private val lib: Library, private val st: Store, private val rnd: Random = Random.Default) {
    private val used = HashSet<String>(); private val tail = ArrayDeque<Post>()
    fun next(): Post {
        fun pool() = lib.posts.filter { it.id !in used && (!it.auto || (st.auto && tail.size > 5)) }
        var c = pool(); if (c.isEmpty()) { used.clear(); tail.forEach { used += it.id }; c = pool() }
        val now = System.currentTimeMillis(); val last = tail.lastOrNull(); val prev = tail.getOrNull(tail.size - 2)
        val best = c.maxBy { p ->
            val a = lib.book(p).a; val s = st.seen[p.id]
            val fresh = if (s == null) 1.0 else ((now - s) / 864e5 / 120).coerceIn(0.0, .25) + .005
            var v = (st.w["t:${p.t}"] ?: 1.0) * (st.w["a:$a"] ?: 1.0) * fresh * (if (p.auto) .12 else if (p.poem) 1.6 else 1.0) / -ln(rnd.nextDouble(1e-9, 1.0))
            if (last != null) {
                if (a == lib.book(last).a) v *= if (prev != null && lib.book(prev).a == a) .02 else .3
                if (p.t == last.t) v *= .3
                if (p.poem && last.poem) v *= .05
                if (toneIndex(p) == toneIndex(last)) v *= .1
            }
            v
        }
        used += best.id; tail += best; if (tail.size > 12) tail.removeFirst(); return best
    }
}

/* ---- reader rows: very long paragraphs are cut at a space so they scroll smoothly ---- */
data class Row(val i: Int, val k: Char, val t: String, val v: Int, val p: Int, val newPage: Boolean, val more: Boolean, val hl: IntRange?)

fun rows(blocks: List<Block>, post: Post?, limit: Int = 900): List<Row> {
    val out = ArrayList<Row>(blocks.size); var pv = 0; var pp = 0
    blocks.forEachIndexed { i, b ->
        val np = i > 0 && (b.v != pv || b.p != pp); pv = b.v; pp = b.p
        var hl: IntRange? = null
        if (post != null) {
            if (post.poem) { if (b.k == 'v' && i >= post.i && i < post.i + 400 && b.t in post.x.split('\n')) hl = b.t.indices }
            else if (i == post.i) { val s = b.t.indexOf(post.x); if (s >= 0) hl = s until s + post.x.length }
        }
        if (b.k != 'p' || b.t.length <= limit) { out += Row(i, b.k, b.t, b.v, b.p, np, false, hl); return@forEachIndexed }
        var at = 0
        while (at < b.t.length) {
            var end = minOf(at + limit, b.t.length)
            if (end < b.t.length) { val dot = b.t.lastIndexOf(". ", end); val sp = b.t.lastIndexOf(' ', end); end = if (dot > at + limit / 2) dot + 2 else if (sp > at) sp + 1 else end }
            val part = hl?.let { maxOf(it.first, at) - at..minOf(it.last, end - 1) - at }?.takeIf { !it.isEmpty() }
            out += Row(i, 'p', b.t.substring(at, end), b.v, b.p, np && at == 0, end < b.t.length, part); at = end
        }
    }
    return out
}
