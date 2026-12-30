package app.zad

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** One saying a day, chosen on the phone. Also re-arms itself after a restart, an update or a clock change. */
class Daily : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val app = ctx.applicationContext; val done = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val s = settings(app)
                if (intent.action == RING && s.notify) show(app)
                schedule(app, s.notify, s.nh, s.nm); if (intent.action != RING) Widget.draw(app)
            } finally { done.finish() }
        }
    }

    companion object {
        const val RING = "app.zad.RING"; private const val CH = "daily"
        fun settings(c: Context) = runCatching { json.decodeFromString<Saved>(File(c.filesDir, "zad.json").readText()) }.getOrDefault(Saved())
        fun allowed(c: Context) = NotificationManagerCompat.from(c).areNotificationsEnabled()

        fun next(now: LocalDateTime, h: Int, min: Int): LocalDateTime = now.toLocalDate().atTime(h, min).let { if (it > now) it else it.plusDays(1) }

        /** Walks a fixed shuffle of the reviewed sayings, so none returns until all have been sent. */
        fun pick(l: Library, day: Long): Post = l.posts.filter { !it.auto && !it.poem && it.x.length <= 230 }.sortedBy { it.id.reversed() }.let { it[day.mod(it.size)] }

        fun schedule(c: Context, on: Boolean, h: Int, min: Int) {
            val pi = PendingIntent.getBroadcast(c, 0, Intent(c, Daily::class.java).setAction(RING), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val am = c.getSystemService(AlarmManager::class.java); am.cancel(pi)
            if (!on) return
            val at = next(LocalDateTime.now(), h, min).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            // On time where the phone allows it; otherwise Android may deliver it a little late.
            if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }

        fun open(c: Context, p: Post, n: Int): PendingIntent = PendingIntent.getActivity(c, n, Intent(c, MainActivity::class.java).putExtra("post", p.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        suspend fun show(c: Context) {
            if (!allowed(c)) return
            val l = Library.load(c.assets); val p = pick(l, LocalDate.now().toEpochDay()); val nm = c.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CH, "قول اليوم", NotificationManager.IMPORTANCE_DEFAULT))
            val text = p.x.replace('{', '﴿').replace('}', '﴾')
            val n = NotificationCompat.Builder(c, CH).setSmallIcon(R.drawable.ic_note).setColor(0xFF1B6E4C.toInt()).setContentTitle(p.s ?: l.author(p).s).setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText("$text\n\n${l.ref(p)}")).setContentIntent(open(c, p, 1)).setAutoCancel(true).setCategory(NotificationCompat.CATEGORY_RECOMMENDATION).build()
            try { nm.notify(1, n) } catch (_: SecurityException) { }
        }
    }
}
