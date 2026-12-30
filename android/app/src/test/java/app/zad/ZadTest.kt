package app.zad

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate
import kotlin.random.Random

class ZadTest {
    private val data = File("../../web/data")
    private val lib = Library(json.decodeFromString(File(data, "index.json").readText()),
        json.decodeFromString<List<Post>>(File(data, "posts.json").readText()) + json.decodeFromString<List<Post>>(File(data, "more.json").readText()), null)
    private fun store(f: File = File.createTempFile("zad", ".json").also { it.delete() }) = Store(f, CoroutineScope(Dispatchers.Unconfined))
    private fun blocks(b: Book) = b.s.indices.flatMap { n ->
        json.decodeFromString<List<kotlinx.serialization.json.JsonArray>>(File(data, "books/${b.id}/$n.json").readText()).map { r ->
            val s = r.map { (it as kotlinx.serialization.json.JsonPrimitive).content }
            Block(s[0][0], s[1], s[2].toInt(), s[3].toInt())
        }
    }

    @Test fun deckIsEndlessAndVaried() {
        val d = Deck(lib, store(), Random(1)); val x = List(700) { d.next() }
        assertEquals(500, x.take(500).map { it.id }.toSet().size); assertTrue(x.take(5).none { it.auto })
        assertTrue(x.take(100).windowed(4).count { w -> w.map { lib.book(it).a }.toSet().size == 1 } <= 1)
    }
    @Test fun autoCanBeTurnedOff() { val s = store(); s.auto = false; val d = Deck(lib, s, Random(2)); assertTrue(List(400) { d.next() }.none { it.auto }) }

    @Test fun everyQuoteIsHighlightedInItsBookAndNoTextIsLost() {
        for (b in lib.index.books) { val bl = blocks(b); assertEquals(b.n, bl.size)
            val plain = rows(bl, null); assertEquals(b.id, bl.joinToString("") { it.t }, plain.joinToString("") { it.t }); assertTrue(plain.all { it.k != 'p' || it.t.length <= 902 })
            for (p in lib.posts.filter { it.b == b.id }) {
                val near = bl.subList(0, minOf(bl.size, p.i + 401)); val hl = rows(near, p).filter { it.hl != null }.map { r -> r.t.substring(r.hl!!.first, r.hl.last + 1) }
                if (p.poem) p.x.split('\n').forEach { assertTrue("${p.id} $it", it in hl) } else assertEquals(p.id, p.x, hl.joinToString(""))
            } }
    }
    @Test fun dailySayingNeverRepeatsEarlyAndTimeIsNext() {
        val n = lib.posts.count { !it.auto && !it.poem && it.x.length <= 230 }; assertTrue(n > 90)
        assertEquals(n, (20000L until 20000L + n).map { Daily.pick(lib, it).id }.toSet().size)
        val t = java.time.LocalDateTime.of(2026, 12, 31, 8, 0); assertEquals(t.plusDays(1), Daily.next(t, 8, 0)); assertEquals(t, Daily.next(t.minusMinutes(1), 8, 0))
    }
    @Test fun openingPhraseEndsOnAWord() = lib.posts.forEach { val e = leadEnd(it.x); assertTrue(it.id, e in 1..it.x.length && (e == it.x.length || it.x[e] == ' ' || it.x[e - 1] in "،؛:؟!.")) }
    @Test fun savesAndReloads() {
        val f = File.createTempFile("zad", ".json"); f.delete(); val s = store(f); s.saves["a"] = 5; s.notes["a"] = "خاطرة \"١\""; s.read(); s.flush()
        val t = store(f); assertEquals(5L, t.saves["a"]); assertEquals("خاطرة \"١\"", t.notes["a"]); assertEquals(1, t.streak())
        f.writeText("{broken"); val u = store(f); assertTrue(u.saves.isEmpty()); assertTrue(File(f.path + ".bad").exists())
    }
    @Test fun streakCountsBackAndSurvivesUntilTonight() {
        val s = store(); (1L..3L).forEach { s.days[LocalDate.now().minusDays(it).toString()] = Day(1) }; assertEquals(3, s.streak()); s.read(); assertEquals(4, s.streak())
    }
    @Test fun readsWebBackupAndRefusesOthers() {
        val s = store(); assertTrue(s.import("""{"likes":{"x":1767000000000},"saves":{"y":1},"notes":{"x":"n"},"seen":{},"w":{"t:heart":1.25,"a:qayyim":2},"days":{"2026-12-30":{"r":3,"d":33}},"place":{"fawaid":{"i":60,"p":31,"at":5}},"stories":{"rajab":"2026-12-30"},"auto":false,"rf":24,"journal":[{"q":"q","a":"a","at":1}]}"""))
        assertEquals(60, s.place["fawaid"]!!.i); assertFalse(s.auto); assertEquals(24, s.rf); assertEquals(2.0, s.w["a:qayyim"]!!, 0.0)
        assertFalse(s.import("nope")); assertFalse(s.import("{}")); assertFalse(s.import("[1]")); assertEquals(1, s.saves.size)
    }
}
