package app.zad

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/** Saying of the day on the home screen. The corner button shows another; midnight brings the next day's. */
class Widget : AppWidgetProvider() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == NEXT) { val p = prefs(c); p.edit().putLong("day", today()).putInt("skip", skip(c) + 1).commit() }
        if (i.action == NEXT || i.action == DAY) work(c) { draw(c) } else super.onReceive(c, i)
    }
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = work(c) { draw(c) }
    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, o: Bundle) = work(c) { draw(c, intArrayOf(id)) }
    private fun work(c: Context, f: suspend () -> Unit) { val r = goAsync(); CoroutineScope(Dispatchers.IO).launch { try { f() } finally { r.finish() } } }

    companion object {
        private const val NEXT = "app.zad.NEXT"; private const val DAY = "app.zad.DAY"
        private fun today() = LocalDate.now().toEpochDay()
        private fun prefs(c: Context) = c.getSharedPreferences("widget", Context.MODE_PRIVATE)
        private fun skip(c: Context) = prefs(c).let { if (it.getLong("day", 0) == today()) it.getInt("skip", 0) else 0 }
        private fun cast(c: Context, a: String, n: Int) = PendingIntent.getBroadcast(c, n, Intent(c, Widget::class.java).setAction(a), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        fun name(c: Context) = ComponentName(c, Widget::class.java)

        suspend fun draw(c: Context, only: IntArray? = null) {
            val m = AppWidgetManager.getInstance(c); val ids = only ?: m.getAppWidgetIds(name(c)); if (ids.isEmpty()) return
            // 37 is coprime with most pool sizes, so "another" jumps around instead of revealing tomorrow's
            val l = Library.load(c.assets); val p = Daily.pick(l, today() + skip(c) * 37L)
            for (id in ids) {
                val o = m.getAppWidgetOptions(id)
                @Suppress("DEPRECATION") val sizes = if (Build.VERSION.SDK_INT >= 31) o.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty().distinct().take(3) else emptyList()
                val v = if (Build.VERSION.SDK_INT >= 31 && sizes.isNotEmpty()) RemoteViews(sizes.associateWith { views(c, l, p, it.width, it.height, sizes.size) })
                else views(c, l, p, o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).let { if (it > 0) it else 300 }.toFloat(), o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0).let { if (it > 0) it else 200 }.toFloat(), 1)
                m.updateAppWidget(id, v)
            }
            // not a wake-up alarm: it runs when the phone is next in use after midnight
            c.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC, LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 1000, cast(c, DAY, 3))
        }

        private fun views(c: Context, l: Library, p: Post, wd: Float, hd: Float, n: Int): RemoteViews {
            val dm = c.resources.displayMetrics; var u = dm.density
            // Android refuses widgets whose bitmaps exceed 1.5 screens in total
            val cap = dm.widthPixels.toFloat() * dm.heightPixels * 1.2f / n; if (wd * hd * u * u > cap) u = kotlin.math.sqrt(cap / (wd * hd))
            val dark = c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES; val t = tone(p, dark, Daily.settings(c).photos)
            return RemoteViews(c.packageName, R.layout.widget).apply {
                setImageViewBitmap(R.id.card, drawCard(c, l, p, t, (wd * u).toInt().coerceAtLeast(60), (hd * u).toInt().coerceAtLeast(60), u, 27f, name = p.s == null))
                setContentDescription(R.id.card, l.plain(p)); setInt(R.id.next, "setColorFilter", t.accent.value.let { androidx.core.graphics.ColorUtils.setAlphaComponent(android.graphics.Color.argb(255, (t.accent.red * 255).toInt(), (t.accent.green * 255).toInt(), (t.accent.blue * 255).toInt()), 220) })
                setOnClickPendingIntent(R.id.card, Daily.open(c, p, 2)); setOnClickPendingIntent(R.id.next, cast(c, NEXT, 4))
            }
        }
    }
}
