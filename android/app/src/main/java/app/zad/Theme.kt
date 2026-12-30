package app.zad

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Amiri = FontFamily(Font(R.font.amiri_regular), Font(R.font.amiri_bold, FontWeight.Bold))
val Plex = FontFamily(Font(R.font.plex_regular), Font(R.font.plex_semibold, FontWeight.SemiBold))

data class Tone(val bg: Color, val ink: Color, val accent: Color, val photo: Int? = null)
private fun t(a: Long, b: Long, c: Long) = Tone(Color(a), Color(b), Color(c))
private val LIGHT = listOf(
    t(0xFFE0EDE4, 0xFF12251C, 0xFF1B6E4C), t(0xFFDFE9F6, 0xFF10203A, 0xFF2559A8), t(0xFFF5EBD6, 0xFF2B2110, 0xFF8A5010),
    t(0xFFF8E3E1, 0xFF34161A, 0xFFA5323F), t(0xFFEAE4F6, 0xFF241A38, 0xFF6440A6), t(0xFFECEDEA, 0xFF1B1E1A, 0xFF476133))
private val DARK = listOf(
    t(0xFF16291F, 0xFFE6F3EA, 0xFF8AD7AE), t(0xFF14233A, 0xFFE3EDFB, 0xFF9CC4FF), t(0xFF2D2413, 0xFFF8EEDA, 0xFFF0C47C),
    t(0xFF341A1E, 0xFFFBE6E6, 0xFFFFA9B0), t(0xFF251C38, 0xFFF0E8FC, 0xFFCBB2FF), t(0xFF202320, 0xFFECEFEA, 0xFFB5D39B))
// Poems get one deep, saturated ground in both themes, so they stand out in the feed.
private val POEM = listOf(t(0xFF0F5B45, 0xFFFFFFFF, 0xFFA8E6C8), t(0xFF1E3A78, 0xFFFFFFFF, 0xFFB5D0FF), t(0xFF7A2A3A, 0xFFFFFFFF, 0xFFFFC2BC))

private val indexes = java.util.concurrent.ConcurrentHashMap<String, Int>()
fun toneIndex(p: Post) = indexes.getOrPut(p.id) { toneIndexOf(p) }
private fun toneIndexOf(p: Post) = if (photoOf(p) != null) 20 + photoOf(p)!!.photo!! else if (p.poem) 10 + p.id.hashCode().mod(POEM.size) else p.id.hashCode().mod(LIGHT.size)
/** About four cards in ten carry a photo that suits their topic; the rest stay plain so the feed can breathe. */
fun photoOf(p: Post): Tone? { val h = p.id.hashCode().mod(1000); if (h >= if (p.poem) 600 else 400) return null; val c = PHOTOS.filter { p.t in it.topics }.ifEmpty { PHOTOS }; return c[(p.id.hashCode() / 1000).mod(c.size)].tone }
class Photo(val tone: Tone, topics: String) { val topics = topics.split(' ') }

fun tone(p: Post, dark: Boolean, photos: Boolean) = (if (photos) photoOf(p) else null) ?: if (p.poem) POEM[p.id.hashCode().mod(POEM.size)] else (if (dark) DARK else LIGHT)[p.id.hashCode().mod(LIGHT.size)]
fun toneAt(i: Int, dark: Boolean) = (if (dark) DARK else LIGHT)[i.mod(LIGHT.size)]

val LocalDark = staticCompositionLocalOf { false }
val LocalPhotos = androidx.compose.runtime.compositionLocalOf { true }
@Composable fun toneOf(p: Post) = tone(p, LocalDark.current, LocalPhotos.current)

@Composable
fun ZadTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val c = if (dark) darkColorScheme(
        primary = Color(0xFF8AD7AE), onPrimary = Color(0xFF0B2A1B), background = Color(0xFF0E100F), surface = Color(0xFF0E100F), onSurface = Color(0xFFECEFEC), onBackground = Color(0xFFECEFEC),
        surfaceVariant = Color(0xFF1A1D1B), onSurfaceVariant = Color(0xFF9BA29E), outlineVariant = Color(0xFF272B29), surfaceContainerLow = Color(0xFF161918), surfaceContainerHigh = Color(0xFF1F2321), error = Color(0xFFFF6B7D))
    else lightColorScheme(
        primary = Color(0xFF1B6E4C), onPrimary = Color.White, background = Color.White, surface = Color.White, onSurface = Color(0xFF141715), onBackground = Color(0xFF141715),
        surfaceVariant = Color(0xFFF3F4F2), onSurfaceVariant = Color(0xFF666D69), outlineVariant = Color(0xFFE6E8E5), surfaceContainerLow = Color.White, surfaceContainerHigh = Color.White, error = Color(0xFFDC2F48))
    fun s(size: Int, line: Int, w: FontWeight = FontWeight.Normal) = TextStyle(fontFamily = Plex, fontSize = size.sp, lineHeight = line.sp, fontWeight = w)
    val sb = FontWeight.SemiBold
    val type = Typography(headlineMedium = s(28, 40, sb), titleLarge = s(20, 30, sb), titleMedium = s(16, 24, sb), titleSmall = s(14, 20, sb), bodyLarge = s(16, 26), bodyMedium = s(14, 22), bodySmall = s(13, 20), labelLarge = s(15, 22, sb), labelMedium = s(13, 18), labelSmall = s(12, 16))
    MaterialTheme(colorScheme = c, typography = type) {
        CompositionLocalProvider(LocalDark provides dark, LocalLayoutDirection provides LayoutDirection.Rtl, content = content)
    }
}

object Ic {
    private fun ic(vararg d: String, fill: Boolean = false) = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        d.forEach { addPath(addPathNodes(it), stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round, fill = if (fill) SolidColor(Color.Black) else null) }
    }.build()
    private fun o(x: Float, y: Float, r: Float) = "M${x - r} ${y}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"
    private const val H = "M12 20.300C5.500 15.800 2.800 12.300 2.800 8.700A4.800 4.800 0 0 1 12 6.600a4.800 4.800 0 0 1 9.200 2.100c0 3.600-2.700 7.100-9.200 11.600z"
    private const val S = "M7.500 3.500h9a1.500 1.500 0 0 1 1.500 1.500v15.500l-6-4.500-6 4.500V5a1.500 1.500 0 0 1 1.500-1.500z"
    val home = ic("M4 10.500 12 4l8 6.500V19a1.500 1.500 0 0 1-1.500 1.500h-13A1.500 1.500 0 0 1 4 19z", "M9.500 20.500v-6h5v6")
    val search = ic(o(11f, 11f, 6.500f), "M16 16l4.500 4.500")
    val reels = ic("M7.500 3h9A1.500 1.500 0 0 1 18 4.500v15a1.500 1.500 0 0 1-1.500 1.500h-9A1.500 1.500 0 0 1 6 19.500v-15A1.500 1.500 0 0 1 7.500 3z", "M2.500 7v10", "M21.500 7v10")
    val book = ic("M12 6.500C9.500 4.800 6.500 4.500 3.500 5v13.500c3-.5 6-.2 8.500 1.500 2.500-1.700 5.500-2 8.500-1.500V5c-3-.5-6-.2-8.500 1.500z", "M12 6.500V20")
    val me = ic(o(12f, 8f, 4f), "M4.500 20.500c.8-4 3.800-6 7.500-6s6.700 2 7.500 6")
    val heart = ic(H); val heartOn = ic(H, fill = true); val save = ic(S); val saveOn = ic(S, fill = true)
    val pen = ic("M4.500 19.500l1-4.500L16 4.500l3.500 3.500L9 18.500z", "M13.500 7l3.500 3.500")
    val share = ic("M12 15V3.500", "M7.500 8 12 3.500 16.500 8", "M5 13v5.500A1.500 1.500 0 0 0 6.500 20h11a1.500 1.500 0 0 0 1.500-1.500V13")
    val more = ic(o(5.500f, 12f, .8f), o(12f, 12f, .8f), o(18.500f, 12f, .8f), fill = true)
    val close = ic("M6 6l12 12", "M18 6 6 18"); val back = ic("M9.500 5.500 16 12l-6.500 6.500"); val list = ic("M4 7h16", "M4 12h16", "M4 17h10")
    val gear = ic("M4 8h9", "M18 8h2", "M4 16h2", "M11 16h9", o(15.500f, 8f, 2.300f), o(8.500f, 16f, 2.300f))
    val sun = ic(o(12f, 12f, 4f), "M12 2.500v2M12 19.500v2M2.500 12h2M19.500 12h2M5.300 5.300l1.400 1.400M17.300 17.300l1.400 1.400M18.700 5.300l-1.400 1.400M6.700 17.300l-1.400 1.400")
}
