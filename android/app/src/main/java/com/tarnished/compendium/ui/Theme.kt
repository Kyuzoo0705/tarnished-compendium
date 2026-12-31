package com.tarnished.compendium.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tarnished.compendium.R
import com.tarnished.compendium.data.WallpaperOptions
import com.tarnished.compendium.data.customWallpaperFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class Palette(
    val ink: Color, val coal: Color, val charcoal: Color, val umber: Color, val umber2: Color,
    val bone: Color, val boneDim: Color, val parch: Color, val ash: Color, val ashDim: Color,
    val gold: Color, val goldHi: Color, val goldLo: Color, val goldLine: Color, val goldSoft: Color,
    val crimson: Color, val crimsonHi: Color, val crimsonSoft: Color, val crimsonInk: Color,
    val dlcInk: Color, val dlcSoft: Color, val sageInk: Color, val sageSoft: Color,
    val panel: Color, val panelTop: Color, val lineSoft: Color, val goldInk: Color,
    val screenTop: Color, val screenMid: Color, val screenBot: Color,
    val cardTop: Color, val cardBot: Color, val glassTop: Color, val glassBot: Color,
    val glassEdge: Color, val glassEdgeMid: Color, val fadeMid: Color
)

private val DarkPalette = Palette(
    ink = Color(0xFF080605), coal = Color(0xFF0E0B08), charcoal = Color(0xFF15110D),
    umber = Color(0xFF1E1812), umber2 = Color(0xFF2A2118),
    bone = Color(0xFFEFE3CB), boneDim = Color(0xFFCDBC9E), parch = Color(0xFFD9C9A8),
    ash = Color(0xFF9A8970), ashDim = Color(0xFF75664F),
    gold = Color(0xFFC9A45C), goldHi = Color(0xFFF3DC9B), goldLo = Color(0xFF7C5E2C),
    goldLine = Color(0xFF3A2F1D), goldSoft = Color(0xFF241D13),
    crimson = Color(0xFF9E2F27), crimsonHi = Color(0xFFD2564A), crimsonSoft = Color(0xFF2B1210),
    crimsonInk = Color(0xFFF0A79E), dlcInk = Color(0xFFE9A39B), dlcSoft = Color(0xFF2B1210),
    sageInk = Color(0xFFB9D3A2), sageSoft = Color(0xFF16200F),
    panel = Color(0xFF130F0B), panelTop = Color(0xFF1A140E), lineSoft = Color(0xFF2A2017),
    goldInk = Color(0xFF1B1309),
    screenTop = Color(0xFF17110B), screenMid = Color(0xFF0E0B08), screenBot = Color(0xFF090705),
    cardTop = Color(0xFF1A140E), cardBot = Color(0xFF130F0B),
    glassTop = Color(0xE6261D14), glassBot = Color(0xD90D0A08),
    glassEdge = Color(0x6BF3DC9B), glassEdgeMid = Color(0x24C9A45C), fadeMid = Color(0xC2080605)
)

private val LightPalette = Palette(
    ink = Color(0xFFF8F0E2), coal = Color(0xFFF4EAD9), charcoal = Color(0xFFEFE2CE),
    umber = Color(0xFFFFFCF5), umber2 = Color(0xFFE7D7BF),
    bone = Color(0xFF241B12), boneDim = Color(0xFF463828), parch = Color(0xFF392B1E),
    ash = Color(0xFF6A5944), ashDim = Color(0xFF7D6B55),
    gold = Color(0xFF7A5518), goldHi = Color(0xFF583A08), goldLo = Color(0xFFAE8746),
    goldLine = Color(0xFFD6C2A0), goldSoft = Color(0xFFF3E3C4),
    crimson = Color(0xFF8E2A22), crimsonHi = Color(0xFFA6372E), crimsonSoft = Color(0xFFF6DFDA),
    crimsonInk = Color(0xFF7A1F18), dlcInk = Color(0xFF7A1F18), dlcSoft = Color(0xFFF6DFDA),
    sageInk = Color(0xFF365326), sageSoft = Color(0xFFE3EDD8),
    panel = Color(0xFFFFFBF3), panelTop = Color(0xFFFFFDF8), lineSoft = Color(0xFFDFCEB5),
    goldInk = Color(0xFFFFF9EC),
    screenTop = Color(0xFFFAF3E6), screenMid = Color(0xFFF3E8D5), screenBot = Color(0xFFEBDDC5),
    cardTop = Color(0xFFFFFCF6), cardBot = Color(0xFFFBF3E6),
    glassTop = Color(0xF7FFFDF7), glassBot = Color(0xF2F5EADB),
    glassEdge = Color(0x997A5518), glassEdgeMid = Color(0x447A5518), fadeMid = Color(0xD9F3E8D5)
)

private object ThemeState {
    var dark by mutableStateOf(true)
}

private val palette: Palette get() = if (ThemeState.dark) DarkPalette else LightPalette

val IsDarkTheme: Boolean get() = ThemeState.dark

// Fixed media/scrim tokens: text and overlays over artwork stay legible in both themes.
val OnMedia = Color(0xFFF6ECD8)
val OnMediaDim = Color(0xFFD9CCBB)
val MediaGold = Color(0xFFD8B46B)
val MediaCrimson = Color(0xFFF0A79E)
val MediaScrim = Brush.verticalGradient(
    0f to Color(0x52080605),
    0.45f to Color(0x8F080605),
    1f to Color(0xF0080605)
)

val Ink: Color get() = palette.ink
val Coal: Color get() = palette.coal
val Charcoal: Color get() = palette.charcoal
val Umber: Color get() = palette.umber
val Umber2: Color get() = palette.umber2
val Bone: Color get() = palette.bone
val BoneDim: Color get() = palette.boneDim
val Parch: Color get() = palette.parch
val Ash: Color get() = palette.ash
val AshDim: Color get() = palette.ashDim
val Gold: Color get() = palette.gold
val GoldHi: Color get() = palette.goldHi
val GoldLo: Color get() = palette.goldLo
val GoldLine: Color get() = palette.goldLine
val GoldSoft: Color get() = palette.goldSoft
val Crimson: Color get() = palette.crimson
val CrimsonHi: Color get() = palette.crimsonHi
val CrimsonSoft: Color get() = palette.crimsonSoft
val CrimsonInk: Color get() = palette.crimsonInk
val DlcInk: Color get() = palette.dlcInk
val DlcSoft: Color get() = palette.dlcSoft
val SageInk: Color get() = palette.sageInk
val SageSoft: Color get() = palette.sageSoft
val Panel: Color get() = palette.panel
val PanelTop: Color get() = palette.panelTop
val LineSoft: Color get() = palette.lineSoft
val GoldInk: Color get() = palette.goldInk

val GoldGrad: Brush
    get() = Brush.verticalGradient(
        if (ThemeState.dark) listOf(Color(0xFFE6C77F), Color(0xFFB58B46))
        else listOf(Color(0xFF8A621E), Color(0xFF66460F))
    )
val GoldGradSoft: Brush
    get() = Brush.verticalGradient(listOf(Gold.copy(alpha = 0.20f), Gold.copy(alpha = 0.05f)))
val CrimsonGrad: Brush
    get() = Brush.verticalGradient(
        if (ThemeState.dark) listOf(Color(0xFFB84036), Color(0xFF8E2F27), Color(0xFF6B1F19))
        else listOf(Color(0xFFB84036), Color(0xFF8E2A22), Color(0xFF731A15))
    )
val CardBrush: Brush get() = Brush.verticalGradient(listOf(palette.cardTop, palette.cardBot))
val ScreenBrush: Brush get() = Brush.verticalGradient(
    listOf(palette.screenTop, palette.screenMid, palette.screenBot)
)
val FadeBottom: Brush
    get() = Brush.verticalGradient(
        0f to Color.Transparent,
        0.32f to Ink.copy(alpha = 0.82f),
        0.68f to Ink.copy(alpha = 0.97f),
        1f to Ink
    )
val GlassFill: Brush get() = Brush.verticalGradient(listOf(palette.glassTop, palette.glassBot))
val GlassEdge: Brush
    get() = Brush.verticalGradient(
        listOf(
            palette.glassEdge,
            palette.glassEdgeMid,
            Gold.copy(alpha = 0.06f)
        )
    )

val LocalMotionEnabled = compositionLocalOf { true }
val LocalHapticsEnabled = compositionLocalOf { true }
val LocalCompactMode = compositionLocalOf { false }

val Cinzel = FontFamily(
    Font(R.font.cinzel_regular, FontWeight.Normal),
    Font(R.font.cinzel_semibold, FontWeight.SemiBold),
    Font(R.font.cinzel_bold, FontWeight.Bold)
)

val Jost = FontFamily(
    Font(R.font.jost_regular, FontWeight.Normal),
    Font(R.font.jost_medium, FontWeight.Medium),
    Font(R.font.jost_semibold, FontWeight.SemiBold)
)

/** IM Fell English for lore and prose; regular and italic are bundled. */
val Fell = FontFamily(
    Font(R.font.imfell_regular, FontWeight.Normal),
    Font(R.font.imfell_regular, FontWeight.Medium),
    Font(R.font.imfell_regular, FontWeight.SemiBold),
    Font(R.font.imfell_regular, FontWeight.Bold)
)

val FellItalic = FontFamily(
    Font(R.font.imfell_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.imfell_italic, FontWeight.Medium, FontStyle.Italic),
    Font(R.font.imfell_italic, FontWeight.SemiBold, FontStyle.Italic)
)

private val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = Cinzel, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 50.sp, letterSpacing = 0.5.sp),
    displayMedium = TextStyle(fontFamily = Cinzel, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = 0.4.sp),
    displaySmall = TextStyle(fontFamily = Cinzel, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = 0.3.sp),
    headlineLarge = TextStyle(fontFamily = Cinzel, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = Cinzel, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = 0.2.sp),
    headlineSmall = TextStyle(fontFamily = Cinzel, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 27.sp),
    titleLarge = TextStyle(fontFamily = Cinzel, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp, letterSpacing = 0.2.sp),
    titleMedium = TextStyle(fontFamily = Cinzel, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Jost, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.2.sp),
    bodyLarge = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.3.sp),
    labelMedium = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.8.sp)
)

@Composable
fun CompendiumTheme(themeMode: String = "dark", content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        "light" -> false
        "adaptive" -> isSystemInDarkTheme()
        else -> true
    }
    remember(dark) {
        ThemeState.dark = dark
        Unit
    }
    val scheme = if (dark) {
        darkColorScheme(
            primary = Gold, onPrimary = GoldInk, primaryContainer = GoldSoft,
            onPrimaryContainer = GoldHi, secondary = CrimsonHi, onSecondary = GoldInk,
            secondaryContainer = CrimsonSoft, onSecondaryContainer = CrimsonInk,
            tertiary = BoneDim, onTertiary = Color(0xFF1B1309), tertiaryContainer = Umber2,
            onTertiaryContainer = Bone, background = Coal, onBackground = Bone,
            surface = Charcoal, onSurface = Bone, surfaceVariant = Umber, onSurfaceVariant = BoneDim,
            surfaceTint = Gold, error = CrimsonHi, onError = Color(0xFF1B1309),
            errorContainer = CrimsonSoft, onErrorContainer = CrimsonInk, outline = GoldLine,
            outlineVariant = LineSoft, scrim = Color.Black
        )
    } else {
        lightColorScheme(
            primary = Gold, onPrimary = GoldInk, primaryContainer = GoldSoft,
            onPrimaryContainer = GoldHi, secondary = Crimson, onSecondary = GoldInk,
            secondaryContainer = CrimsonSoft, onSecondaryContainer = CrimsonInk,
            tertiary = BoneDim, onTertiary = Color(0xFFFFF8EA), tertiaryContainer = Umber2,
            onTertiaryContainer = Bone, background = Coal, onBackground = Bone,
            surface = Charcoal, onSurface = Bone, surfaceVariant = Umber, onSurfaceVariant = BoneDim,
            surfaceTint = Gold, error = CrimsonHi, onError = Color(0xFFFFF8EA),
            errorContainer = CrimsonSoft, onErrorContainer = CrimsonInk, outline = GoldLine,
            outlineVariant = LineSoft, scrim = Color.Black
        )
    }
    MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
}

/** App background: default gradient, built-in themed presets or a user-picked image with a scrim. */
@Composable
fun CompendiumBackground(
    wallpaper: String,
    revision: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val effective = if (wallpaper == WallpaperOptions.LEGACY_DEFAULT || wallpaper.isBlank()) {
        WallpaperOptions.DEFAULT
    } else {
        wallpaper
    }
    var bitmap by remember(effective, revision) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(effective, revision) {
        bitmap = if (effective == WallpaperOptions.CUSTOM) {
            withContext(Dispatchers.IO) {
                loadWallpaperBitmap(customWallpaperFile(context.applicationContext))
            }
        } else {
            null
        }
    }
    if (effective in WallpaperOptions.PRESETS) {
        PresetWallpaper(wallpaper = effective, modifier = modifier)
        return
    }
    Box(modifier = modifier.background(ScreenBrush)) {
        if (effective == WallpaperOptions.CUSTOM) {
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(Modifier.fillMaxSize().background(if (ThemeState.dark) Color(0xA8080605) else Color(0x66F6EEDF)))
        }
    }
}

@Composable
private fun PresetWallpaper(
    wallpaper: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val path = "wallpapers/$wallpaper.webp"
    var bitmap by remember(path) { mutableStateOf(AssetImageCache.peek(path)) }
    LaunchedEffect(path) {
        if (bitmap == null) bitmap = AssetImageCache.load(context.applicationContext, path)
    }
    val fallback = when (wallpaper) {
        WallpaperOptions.GRACE -> Brush.verticalGradient(listOf(Color(0xFF241A10), Color(0xFF15100A), Color(0xFF090705)))
        "erdtree" -> Brush.verticalGradient(listOf(Color(0xFF2A2110), Color(0xFF15100A), Color(0xFF090705)))
        "crimson" -> Brush.verticalGradient(listOf(Color(0xFF24110F), Color(0xFF120B09), Color(0xFF080605)))
        else -> Brush.verticalGradient(listOf(Color(0xFF101827), Color(0xFF0B111A), Color(0xFF07080B)))
    }
    Box(modifier = modifier.background(fallback)) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun loadWallpaperBitmap(file: java.io.File): Bitmap? = runCatching {
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeFile(file.absolutePath, opts)
}.getOrNull()


/** Procedural concentric arcs and fine hatch for the boss dossier surface. */
fun Modifier.dossierBackdrop(): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    val hair = 1.dp.toPx()
    val arcColor = Gold.copy(alpha = if (IsDarkTheme) 0.11f else 0.10f)
    val hatchColor = Gold.copy(alpha = if (IsDarkTheme) 0.06f else 0.055f)
    val center = Offset(w * 0.94f, h * 0.06f)
    val base = minOf(w, h)
    for (i in 0 until 5) {
        val radius = base * (0.16f + i * 0.115f)
        drawCircle(arcColor, radius = radius, center = center, style = Stroke(hair))
    }
    val step = 14.dp.toPx()
    val span = 220.dp.toPx()
    var x = -span
    while (x < w * 0.45f) {
        drawLine(
            color = hatchColor,
            start = Offset(x, h),
            end = Offset(x + span, h - span),
            strokeWidth = hair
        )
        x += step
    }
}

/** Procedural concentric rings and soft hatch for the Settings overlay. */
fun Modifier.settingsBackdrop(): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    val hair = 1.dp.toPx()
    val arcColor = Gold.copy(alpha = if (IsDarkTheme) 0.12f else 0.11f)
    val hatchColor = Gold.copy(alpha = if (IsDarkTheme) 0.055f else 0.05f)
    val center = Offset(w * 0.06f, h * 0.12f)
    val base = w * 0.9f
    for (i in 0 until 4) {
        val radius = base * (0.25f + i * 0.18f)
        drawCircle(arcColor, radius = radius, center = center, style = Stroke(hair))
    }
    val step = 11.dp.toPx()
    var x = w * 0.55f
    while (x < w + 40.dp.toPx()) {
        drawLine(
            color = hatchColor,
            start = Offset(x, 0f),
            end = Offset(x - 46.dp.toPx(), 110.dp.toPx()),
            strokeWidth = hair
        )
        x += step
    }
}

/** Procedural hatch and concentric arcs for the Armory surface. */
fun Modifier.armoryBackdrop(): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    val hair = 1.dp.toPx()
    val hatchColor = Gold.copy(alpha = if (IsDarkTheme) 0.045f else 0.04f)
    val arcColor = Gold.copy(alpha = if (IsDarkTheme) 0.10f else 0.09f)
    val step = 18.dp.toPx()
    var x = -h
    while (x < w) {
        drawLine(
            color = hatchColor,
            start = Offset(x, 0f),
            end = Offset(x + h, h),
            strokeWidth = hair
        )
        x += step
    }
    val center = Offset(w * 0.08f, h * 0.22f)
    val base = minOf(w, h)
    for (i in 0 until 3) {
        drawCircle(
            color = arcColor,
            radius = base * (0.34f + i * 0.17f),
            center = center,
            style = Stroke(hair)
        )
    }
}
