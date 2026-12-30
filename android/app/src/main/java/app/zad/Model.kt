package app.zad

import android.app.Application
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

sealed interface Item { val key: Int
    data class P(override val key: Int, val post: Post) : Item
    class Dhikr(override val key: Int, val text: String, val n: Int) : Item { var done by mutableIntStateOf(0) }
    class Ask(override val key: Int, val q: String) : Item { var text by mutableStateOf(""); var saved by mutableStateOf(false) }
}
sealed interface Dest {
    data class Reader(val book: String, val at: Int? = null, val post: String? = null) : Dest
    data class AuthorPage(val id: String) : Dest
    data class PostPage(val id: String) : Dest
    data object Settings : Dest
}
sealed interface Sheet { data class Options(val p: Post) : Sheet; data class Note(val p: Post) : Sheet }

private val DHIKR = listOf("أستغفر الله وأتوب إليه" to 33, "سبحان الله وبحمده" to 33, "لا إله إلا الله" to 33, "الحمد لله" to 33, "اللهم صل على محمد" to 10)
private val ASK = listOf("أي ذنب تنوي أن تتركه من اليوم؟", "ما النعمة التي نسيت شكرها هذا الأسبوع؟", "ما العمل الصغير الذي تستطيع أن تداوم عليه؟", "من الذي يحتاج منك إلى اعتذار أو دعاء؟", "أين ضاع وقتك أمس؟")

class Model(app: Application) : AndroidViewModel(app) {
    var lib by mutableStateOf<Library?>(null); private set
    val st = Store(File(app.filesDir, "zad.json"), viewModelScope)
    var tab by mutableIntStateOf(0)
    val stack = mutableStateListOf<Dest>()
    var story by mutableStateOf<String?>(null)
    var sheet by mutableStateOf<Sheet?>(null)
    var message by mutableStateOf<String?>(null)
    var topic by mutableStateOf("")
    var query by mutableStateOf("")
    val feed = mutableStateListOf<Item>(); val feedState = LazyListState()
    val reels = mutableStateListOf<Post>()
    private lateinit var deck: Deck; private lateinit var reelDeck: Deck
    private var made = 0; private var key = 0; private var pauses = (0..9).random()
    lateinit var shuffled: Map<String, Double>; private set

    var pending by mutableStateOf<String?>(null) // post opened from a notification
    fun reschedule() { st.flush(); Daily.schedule(getApplication(), st.notify, st.nh, st.nm) }

    fun redrawWidget() = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { Widget.draw(getApplication()) }

    init { reschedule(); viewModelScope.launch {
        val l = Library.load(app.assets); deck = Deck(l, st); reelDeck = Deck(l, st)
        shuffled = l.posts.associate { it.id to Math.random() + it.a }; moreFeed(l); moreReels(l); lib = l; redrawWidget()
    } }

    fun moreFeed(l: Library = lib!!) = repeat(8) {
        feed += Item.P(key++, deck.next())
        if (++made % 8 == 0) { val k = pauses++; feed += if (k % 3 == 2) Item.Ask(key++, ASK[(k / 3) % ASK.size]) else DHIKR[k % DHIKR.size].let { Item.Dhikr(key++, it.first, it.second) } }
    }
    fun moreReels(l: Library = lib!!) = repeat(6) { reels += reelDeck.next() }
    fun refresh() { feed.clear(); moreFeed() }
    fun open(d: Dest) { sheet = null; story = null; if (stack.lastOrNull() != d) stack += d }
    fun openTopic(t: String) { stack.clear(); topic = t; query = ""; tab = 1 }

    fun like(p: Post, only: Boolean = false) {
        if (p.id in st.likes) { if (only) return; st.likes.remove(p.id); st.nudge(lib!!.book(p), p, -.25) } else { st.likes[p.id] = System.currentTimeMillis(); st.nudge(lib!!.book(p), p, .25) }
    }
    fun save(p: Post) { if (st.saves.remove(p.id) == null) { st.saves[p.id] = System.currentTimeMillis(); st.nudge(lib!!.book(p), p, .4); message = "حفظ في زادك" }; st.touch() }
    fun seen(p: Post) { st.seen[p.id] = System.currentTimeMillis(); st.read() }
    fun storyPosts(a: String): List<Post> { val seed = (a + LocalDate.now()).hashCode(); return lib!!.posts.filter { !it.auto && lib!!.book(it).a == a && it.x.length < 420 }.sortedBy { it.id.hashCode() * 31 xor seed }.take(5) }
    val storyAuthors get() = lib!!.index.authors.keys.filter { a -> lib!!.posts.any { !it.auto && lib!!.book(it).a == a } }.sortedBy { st.storySeen(it) }
}
