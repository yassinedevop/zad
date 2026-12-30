package app.zad

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.text.LineBreaker
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.AlignmentSpan
import android.text.style.ForegroundColorSpan
import android.util.LruCache
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import kotlin.math.max

/** Decoded card photos. Kept few, because each is several megabytes in memory. */
object Photos {
    private val cache = object : LruCache<Pair<Int, Boolean>, Bitmap>(40 shl 20) { override fun sizeOf(k: Pair<Int, Boolean>, v: Bitmap) = v.byteCount }
    fun cached(id: Int, small: Boolean): Bitmap? = cache.get(id to small)
    fun load(c: Context, id: Int, small: Boolean): Bitmap? = cached(id, small) ?: BitmapFactory.decodeResource(c.resources, id, BitmapFactory.Options().apply { inScaled = false; if (small) { inJustDecodeBounds = true; BitmapFactory.decodeResource(c.resources, id, this); inJustDecodeBounds = false; inSampleSize = if (outWidth > 700) 2 else 1 } })?.also { cache.put(id to small, it) }
}

/** The feed card drawn on a bitmap: used by the widget and by shared images. [u] is the size of one dp in pixels. */
fun drawCard(ctx: Context, l: Library, p: Post, t: Tone, w: Int, h: Int, u: Float, maxText: Float, name: Boolean = true): Bitmap {
    val bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(bm); c.drawColor(t.bg.toArgb())
    t.photo?.let { Photos.load(ctx, it, w < 700) }?.let { b ->
        val k = max(w / b.width.toFloat(), h / b.height.toFloat()); val sw = (w / k).toInt(); val sh = (h / k).toInt(); val x = (b.width - sw) / 2; val y = (b.height - sh) / 2
        c.drawBitmap(b, Rect(x, y, x + sw, y + sh), Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
    }
    val pad = 22 * u; val iw = (w - 2 * pad).toInt().coerceAtLeast(1)
    val amiri = Typeface.create(ResourcesCompat.getFont(ctx, R.font.amiri_regular), Typeface.NORMAL); val bold = ResourcesCompat.getFont(ctx, R.font.amiri_bold)!!
    val short = p.x.length < 90 && !p.poem; val s = SpannableStringBuilder()
    fun span(o: Any, a: Int, b: Int) = s.setSpan(o, a, b, SPAN_EXCLUSIVE_EXCLUSIVE)
    if (p.poem) p.verses.take(6).forEachIndexed { i, v -> if (i > 0) s.append("\n"); s.append(v[0]); v.getOrNull(1)?.let { s.append("\n"); val a = s.length; s.append(it); span(ForegroundColorSpan(t.accent.toArgb()), a, s.length); span(AlignmentSpan.Standard(Layout.Alignment.ALIGN_OPPOSITE), a, s.length) } }
    else { s.append(p.x.replace('{', '﴿').replace('}', '﴾')); Regex("\\{[^{}]+\\}").findAll(p.x).forEach { span(ForegroundColorSpan(t.accent.toArgb()), it.range.first, it.range.last + 1) }; if (!short) span(HeavySpan(bold), 0, leadEnd(p.x)) }
    fun lay(x: CharSequence, f: Typeface, size: Float, color: Int, sp: Float, al: Layout.Alignment, lines: Int = 99) = StaticLayout.Builder.obtain(x, 0, x.length, TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = f; textSize = size; this.color = color }, iw)
        .setAlignment(al).setLineSpacing(0f, sp).setTextDirection(TextDirectionHeuristics.RTL).setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED).setIncludePad(false).setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).build()
    val footer = (p.s?.let { "$it، نقله " } ?: "") + (if (name) l.author(p).s + "  ·  " else "") + l.ref(p)
    // the footer leaves room at the left for the widget's button
    val foot = StaticLayout.Builder.obtain(footer, 0, footer.length, TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = ResourcesCompat.getFont(ctx, R.font.plex_semibold); textSize = 12.5f * u; color = t.accent.toArgb() }, (iw - 30 * u).toInt().coerceAtLeast(1))
        .setTextDirection(TextDirectionHeuristics.RTL).setMaxLines(1).setEllipsize(TextUtils.TruncateAt.END).build()
    val footY = h - 17 * u - foot.height; val mark = if (p.poem || h < 190 * u) 0f else 34 * u; val room = footY - 14 * u - 16 * u - mark
    val al = if (short) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
    var fs = maxText * u; var body: StaticLayout
    do { body = lay(s, if (short || p.poem) bold else amiri, fs, t.ink.toArgb(), 1.02f, al); fs -= u * .75f } while (body.height > room && fs > 12 * u)
    if (body.height > room) { var n = body.lineCount; while (n > 1 && body.getLineBottom(n - 1) > room) n--; body = lay(s, if (short || p.poem) bold else amiri, 12 * u, t.ink.toArgb(), 1.02f, al, n) }
    var y = 16 * u + max(0f, (room - body.height) / 2)
    if (mark > 0) { quoteMark(c, if (short) w / 2f - 14 * u else w - pad - 28 * u, y, 28 * u, 20 * u, t.accent.copy(alpha = .6f).toArgb()); y += mark }
    c.save(); c.translate(pad, y); body.draw(c); c.restore()
    c.save(); c.translate(w - pad - foot.width, footY); foot.draw(c); c.restore()
    return bm
}

private class HeavySpan(val f: Typeface) : android.text.style.MetricAffectingSpan() { override fun updateMeasureState(p: TextPaint) { p.typeface = f }; override fun updateDrawState(p: TextPaint) { p.typeface = f } }

private fun quoteMark(c: Canvas, x0: Float, y: Float, w: Float, h: Float, color: Int) {
    val pt = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }; val k = w * .46f
    for (x in listOf(x0, x0 + w * .54f)) c.drawPath(Path().apply { moveTo(x + k, y); lineTo(x, y); lineTo(x, y + h * .62f); lineTo(x + k * .5f, y + h * .62f); quadTo(x + k * .5f, y + h * .86f, x + k * .1f, y + h); quadTo(x + k, y + h * .95f, x + k, y + h * .55f); close() }, pt)
}
