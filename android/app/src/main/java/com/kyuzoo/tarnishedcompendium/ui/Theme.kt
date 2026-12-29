package com.kyuzoo.tarnishedcompendium.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kyuzoo.tarnishedcompendium.R
import com.kyuzoo.tarnishedcompendium.data.WallpaperOptions
import com.kyuzoo.tarnishedcompendium.data.customWallpaperFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Palette mapped from the live web compendium.
val Ink = Color(0xFF080605)
val Coal = Color(0xFF0E0B08)
val Charcoal = Color(0xFF15110D)
val Umber = Color(0xFF1E1812)
val Umber2 = Color(0xFF2A2118)
val Bone = Color(0xFFEFE3CB)
val BoneDim = Color(0xFFCDBC9E)
val Parch = Color(0xFFD9C9A8)
val Ash = Color(0xFF9A8970)
val AshDim = Color(0xFF75664F)
val Gold = Color(0xFFC9A45C)
val GoldHi = Color(0xFFF3DC9B)
val GoldLo = Color(0xFF7C5E2C)
val GoldLine = Color(0xFF3A2F1D)
val GoldSoft = Color(0xFF241D13)
val Crimson = Color(0xFF9E2F27)
val CrimsonHi = Color(0xFFD2564A)
val CrimsonSoft = Color(0xFF2B1210)
val CrimsonInk = Color(0xFFF0A79E)
val DlcInk = Color(0xFFE9A39B)
val DlcSoft = Color(0xFF2B1210)
val SageInk = Color(0xFFB9D3A2)
val SageSoft = Color(0xFF16200F)

// Surfaces and gradients for the dark-fantasy shell.
val Panel = Color(0xFF130F0B)
val PanelTop = Color(0xFF1A140E)
val LineSoft = Color(0xFF2A2017)
val GoldInk = Color(0xFF1B1309)
val GoldGrad = Brush.verticalGradient(listOf(Color(0xFFE6C77F), Color(0xFFB58B46)))
val GoldGradSoft = Brush.verticalGradient(listOf(Color(0x33C9A45C), Color(0x0DC9A45C)))
val CrimsonGrad = Brush.verticalGradient(listOf(Color(0xFFE5796E), Color(0xFFA9332A), Color(0xFF7A221C)))
val CardBrush = Brush.verticalGradient(listOf(PanelTop, Panel))
val ScreenBrush = Brush.verticalGradient(listOf(Color(0xFF17110B), Coal, Color(0xFF090705)))
val FadeBottom = Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Ink.copy(alpha = 0.92f)))
val GlassFill = Brush.verticalGradient(listOf(Color(0xE6261D14), Color(0xD90D0A08)))
val GlassEdge = Brush.verticalGradient(
    listOf(GoldHi.copy(alpha = 0.42f), Gold.copy(alpha = 0.14f), Gold.copy(alpha = 0.06f))
)

val LocalMotionEnabled = compositionLocalOf { true }
val LocalHapticsEnabled = compositionLocalOf { true }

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

val Cormorant = FontFamily(
    Font(R.font.cormorant_medium, FontWeight.Normal),
    Font(R.font.cormorant_semibold, FontWeight.SemiBold)
)

val CormorantItalic = FontFamily(
    Font(R.font.cormorant_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.cormorant_italic_semibold, FontWeight.SemiBold, FontStyle.Italic)
)

private val AppColorScheme = darkColorScheme(
    primary = Gold,
    onPrimary = Ink,
    primaryContainer = GoldSoft,
    onPrimaryContainer = GoldHi,
    inversePrimary = GoldLo,
    secondary = CrimsonHi,
    onSecondary = Ink,
    secondaryContainer = CrimsonSoft,
    onSecondaryContainer = CrimsonInk,
    tertiary = BoneDim,
    onTertiary = Ink,
    tertiaryContainer = Umber2,
    onTertiaryContainer = Bone,
    background = Coal,
    onBackground = Bone,
    surface = Charcoal,
    onSurface = Bone,
    surfaceVariant = Umber,
    onSurfaceVariant = BoneDim,
    surfaceTint = Gold,
    inverseSurface = Bone,
    inverseOnSurface = Ink,
    error = CrimsonHi,
    onError = Ink,
    errorContainer = CrimsonSoft,
    onErrorContainer = CrimsonInk,
    outline = GoldLine,
    outlineVariant = Color(0xFF2A2218),
    scrim = Color.Black,
    surfaceBright = Umber2,
    surfaceContainer = Umber,
    surfaceContainerHigh = Umber2,
    surfaceContainerHighest = Color(0xFF33281D),
    surfaceContainerLow = Charcoal,
    surfaceContainerLowest = Coal,
    surfaceDim = Ink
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
fun CompendiumTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = AppTypography,
        content = content
    )
}

/** App background: default gradient, built-in themed presets or a user-picked image with a dark scrim. */
@Composable
fun CompendiumBackground(
    wallpaper: String,
    revision: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(wallpaper, revision) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(wallpaper, revision) {
        bitmap = if (wallpaper == WallpaperOptions.CUSTOM) {
            withContext(Dispatchers.IO) {
                loadWallpaperBitmap(customWallpaperFile(context.applicationContext))
            }
        } else {
            null
        }
    }
    when (wallpaper) {
        "erdtree" -> Box(
            modifier.drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF34270F), Color(0xFF17110A), Color(0xFF090705))))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color(0x66F3DC9B), Color(0x2B7C5E2C), Color.Transparent),
                        center = Offset(size.width * 0.74f, size.height * 0.12f),
                        radius = size.maxDimension * 0.85f
                    )
                )
            }
        )
        "crimson" -> Box(
            modifier.drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF2B1210), Color(0xFF140B09), Color(0xFF080605))))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color(0x55D2564A), Color(0x229E2F27), Color.Transparent),
                        center = Offset(size.width * 0.2f, size.height * 0.85f),
                        radius = size.maxDimension * 0.95f
                    )
                )
            }
        )
        "glintstone" -> Box(
            modifier.drawBehind {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF101B2B), Color(0xFF0B111A), Color(0xFF07080B))))
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color(0x5588B8E8), Color(0x223B5D86), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.78f),
                        radius = size.maxDimension * 0.9f
                    )
                )
            }
        )
        WallpaperOptions.CUSTOM -> Box(modifier.background(ScreenBrush)) {
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(Modifier.fillMaxSize().background(Color(0xA8080605)))
        }
        else -> Box(modifier.background(ScreenBrush))
    }
}

private fun loadWallpaperBitmap(file: java.io.File): Bitmap? = runCatching {
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeFile(file.absolutePath, options)
}.getOrNull()
