package app.zad

import androidx.compose.ui.graphics.Color

/** Public-domain photos (sources in photo-credits.json), pre-darkened so white text stays readable. */
private fun ph(id: Int, bg: Long, accent: Long, topics: String) = Photo(Tone(Color(bg), Color.White, Color(accent), id), topics)
val PHOTOS = listOf(
    ph(R.drawable.ph_dunes_snow, 0xFF35313D, 0xFFFFD9A8, "dunya time sabr"),
    ph(R.drawable.ph_dunes_red, 0xFF392B29, 0xFFFFC9A3, "dunya sabr desire"),
    ph(R.drawable.ph_sahara, 0xFF434547, 0xFFFFD9A8, "dunya sabr time ikhlas"),
    ph(R.drawable.ph_mosque_moon, 0xFF212730, 0xFFFFDF9E, "dhikr love ilm"),
    ph(R.drawable.ph_mosque_gold, 0xFF262521, 0xFFFFDF9E, "dhikr ilm ikhlas"),
    ph(R.drawable.ph_moon, 0xFF0B0D16, 0xFFCFE0FF, "night heart ikhlas"),
    ph(R.drawable.ph_crescent, 0xFF2D3340, 0xFFCFE0FF, "night time tawba"),
    ph(R.drawable.ph_crescent_star, 0xFF020C25, 0xFFCFE0FF, "night love death"),
    ph(R.drawable.ph_storm, 0xFF342928, 0xFFFFCDB0, "desire death tawba"),
    ph(R.drawable.ph_snow_lake, 0xFF1E2631, 0xFFCFE0FF, "heart jannah sabr"),
    ph(R.drawable.ph_violet_lake, 0xFF1E1D2A, 0xFFE3CCFF, "night love heart jannah"),
    ph(R.drawable.ph_milky_trees, 0xFF2E2B2C, 0xFFF3CDE0, "night dhikr ilm"),
    ph(R.drawable.ph_green_lake, 0xFF31322E, 0xFFD8E8A0, "jannah heart dhikr"),
    ph(R.drawable.ph_blue_stars, 0xFF072559, 0xFFCFE0FF, "night love ilm"),
    ph(R.drawable.ph_milky_cliff, 0xFF222429, 0xFFCFDCFF, "night love dhikr"),
    ph(R.drawable.ph_peak_cloud, 0xFF3A404B, 0xFFD3DDF5, "heart sabr ikhlas"),
    ph(R.drawable.ph_snow_wood, 0xFF2C2F33, 0xFFCFE3F2, "death heart time"),
    ph(R.drawable.ph_sea, 0xFF252E31, 0xFFA9E6E0, "desire tawba dunya"),
    ph(R.drawable.ph_fog_wood, 0xFF303133, 0xFFD5E4DC, "heart tawba ikhlas desire"),
)
