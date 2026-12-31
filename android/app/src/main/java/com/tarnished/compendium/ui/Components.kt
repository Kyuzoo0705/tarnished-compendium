package com.tarnished.compendium.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tarnished.compendium.R
import com.tarnished.compendium.data.GearItem
import com.tarnished.compendium.domain.HuntRules
import com.tarnished.compendium.domain.Page
import com.tarnished.compendium.domain.formatNumber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal object AssetImageCache {
    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceAtLeast(1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }

    fun peek(path: String): Bitmap? = cache.get(path)

    suspend fun load(context: Context, path: String): Bitmap? {
        cache.get(path)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(path).use { BitmapFactory.decodeStream(it) }
            }.getOrNull()?.also { cache.put(path, it) }
        }
    }
}

/** Shared card shell: clipped, gradient surface with a hairline gold frame. */
fun Modifier.panel(
    shape: Shape = RoundedCornerShape(10.dp),
    selected: Boolean = false,
    background: Brush = CardBrush,
    borderColor: Color = if (selected) Gold else LineSoft
): Modifier = this
    .clip(shape)
    .background(background, shape)
    .border(1.dp, borderColor, shape)

@Composable
fun AssetImage(
    path: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f,
    showBackground: Boolean = true,
    fallbackIconRes: Int = R.drawable.ic_brand
) {
    val context = LocalContext.current
    var bitmap by remember(path) { mutableStateOf(AssetImageCache.peek(path)) }
    LaunchedEffect(path) {
        if (bitmap == null) bitmap = AssetImageCache.load(context.applicationContext, path)
    }
    Box(modifier.then(if (showBackground) Modifier.background(Brush.verticalGradient(listOf(Umber, Panel))) else Modifier)) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                alpha = alpha,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                painter = painterResource(fallbackIconRes),
                contentDescription = null,
                tint = GoldLine,
                modifier = Modifier.size(24.dp).align(Alignment.Center)
            )
        }
    }
}

@Composable
fun BrandMark(size: Dp = 34.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(listOf(GoldSoft, Ink.copy(alpha = 0.9f))),
                CircleShape
            )
            .border(1.dp, GoldLine, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_brand),
            contentDescription = "Tarnished Compendium crest",
            tint = GoldHi,
            modifier = Modifier.size(size * 0.68f)
        )
    }
}

@Composable
fun rememberSlainSlash(killed: Boolean, motion: Boolean): Float {
    val slash = remember { Animatable(if (killed) 1f else 0f) }
    var last by remember { mutableStateOf(killed) }
    LaunchedEffect(killed, motion) {
        if (last != killed) {
            last = killed
            if (killed) {
                if (motion) {
                    slash.snapTo(0f)
                    slash.animateTo(1f, tween(680, easing = LinearEasing))
                } else {
                    slash.snapTo(1f)
                }
            } else {
                slash.snapTo(0f)
            }
        }
    }
    return slash.value
}

/** Blood-red slash that cuts across a slain boss name, then leaves a thin scar. */
fun Modifier.slainSlash(
    progress: Float,
    visible: Boolean = true,
    permanent: Boolean = true
): Modifier = if (!visible) this else drawBehind {
    val p = progress.coerceIn(0f, 1f)
    val w = size.width
    val h = size.height
    val start = Offset(w * 0.02f, h * 0.78f)
    val end = Offset(w * 0.98f, h * 0.22f)
    if (permanent && p >= 0.995f) {
        drawLine(CrimsonHi.copy(alpha = 0.62f), start, end, strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawLine(Color(0xFFFFE3DD).copy(alpha = 0.35f), start, end, strokeWidth = 0.8.dp.toPx(), cap = StrokeCap.Round)
    }
    val sweep = ((p - 0.12f) / 0.5f).coerceIn(0f, 1f)
    if (sweep > 0f && sweep < 1f) {
        val cur = Offset(
            start.x + (end.x - start.x) * sweep,
            start.y + (end.y - start.y) * sweep
        )
        drawLine(Crimson.copy(alpha = 0.50f), start, cur, strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
        drawLine(CrimsonHi.copy(alpha = 0.95f), start, cur, strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
        drawLine(Color(0xFFFFF0EB), start, cur, strokeWidth = 0.9.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(CrimsonHi.copy(alpha = 0.45f), radius = 5.5.dp.toPx(), center = cur)
        drawCircle(Color(0xFFFFEDE7), radius = 2.6.dp.toPx(), center = cur)
    }
}

/**
 * Glowing, slowly orbiting rune ring shared by the header, Armory and Hunt gauges.
 * The orbiting arc and pulse stay alive even at 0% so it never reads as a loading spinner.
 */
@Composable
fun GlowRingGauge(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    strokeWidth: Dp? = null,
    percent: Int = (progress.coerceIn(0f, 1f) * 100f).roundToInt(),
    label: String? = null,
    sublabel: String? = null
) {
    val clamped = progress.coerceIn(0f, 1f)
    val motion = LocalMotionEnabled.current
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(
            durationMillis = if (motion) 900 else 0,
            easing = FastOutSlowInEasing
        ),
        label = "glowRingProgress"
    )
    val shown = if (motion) animated else clamped
    val rotation = if (motion) {
        val transition = rememberInfiniteTransition(label = "glowRingOrbit")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(4600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "glowRingOrbitValue"
        )
        value
    } else {
        0f
    }
    val pulse = if (motion) {
        val transition = rememberInfiniteTransition(label = "glowRingPulse")
        val value by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glowRingPulseValue"
        )
        value
    } else {
        0.55f
    }
    val resolvedStroke = strokeWidth ?: when {
        size >= 90.dp -> 5.dp
        size >= 64.dp -> 4.dp
        else -> 2.5.dp
    }
    val large = size >= 64.dp
    val decorated = size >= 76.dp
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = resolvedStroke.toPx()
            // Leave enough room for the orbiting shine's outer glow.
            val inset = stroke * 1.55f + 1.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val ringRadius = arcSize.width / 2f
            val outerRadius = this.size.minDimension / 2f
            // Soft halo behind the complete ring.
            drawCircle(
                color = GoldHi.copy(alpha = 0.035f + 0.05f * pulse),
                radius = outerRadius,
                center = center
            )
            drawArc(
                color = GoldHi.copy(alpha = 0.04f + 0.05f * pulse),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke * 2.2f, cap = StrokeCap.Round)
            )
            drawCircle(
                color = Gold.copy(alpha = 0.10f),
                radius = ringRadius,
                center = center
            )
            if (decorated) {
                drawCircle(
                    color = GoldLine.copy(alpha = 0.75f),
                    radius = (ringRadius - stroke * 2.9f).coerceAtLeast(1f),
                    center = center,
                    style = Stroke(1.dp.toPx())
                )
                repeat(12) { i ->
                    val angle = Math.toRadians((i * 30f - 90f).toDouble())
                    val dirX = cos(angle).toFloat()
                    val dirY = sin(angle).toFloat()
                    val inner = ringRadius - stroke * 2.1f
                    val outer = ringRadius - stroke * 1.35f
                    drawLine(
                        color = if (i == 0 && shown > 0f) GoldHi else GoldLine.copy(alpha = 0.85f),
                        start = Offset(center.x + dirX * inner, center.y + dirY * inner),
                        end = Offset(center.x + dirX * outer, center.y + dirY * outer),
                        strokeWidth = 1.1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            // The ring stays complete when empty; progress simply brightens it.
            val baseBrush = Brush.sweepGradient(
                colors = listOf(Gold, GoldHi, Gold, GoldHi, Gold),
                center = center
            )
            drawArc(
                brush = baseBrush,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                alpha = 0.58f,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            if (shown > 0f) {
                val progressBrush = Brush.sweepGradient(
                    colors = listOf(Gold, Color(0xFFFFF3D4), GoldHi, Gold, GoldHi),
                    center = center
                )
                drawArc(
                    brush = progressBrush,
                    startAngle = -90f,
                    sweepAngle = 360f * shown,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            // A bright white-gold comet circles the complete ring like a moving indicator,
            // with a wide soft halo so it reads clearly even at 0%.
            val clearGold = GoldHi.copy(alpha = 0f)
            val shineCore = Brush.sweepGradient(
                0f to clearGold,
                0.02f to clearGold,
                0.065f to GoldHi.copy(alpha = 0.35f),
                0.11f to GoldHi.copy(alpha = 0.86f),
                0.135f to Color(0xFFFFFAEC),
                0.165f to GoldHi.copy(alpha = 0.78f),
                0.22f to Gold.copy(alpha = 0.18f),
                0.26f to clearGold,
                0.60f to clearGold,
                0.66f to GoldHi.copy(alpha = 0.16f),
                0.70f to GoldHi.copy(alpha = 0.46f),
                0.73f to clearGold,
                1f to clearGold,
                center = center
            )
            val shineGlow = Brush.sweepGradient(
                0f to clearGold,
                0.02f to clearGold,
                0.09f to GoldHi.copy(alpha = 0.30f),
                0.14f to GoldHi.copy(alpha = 0.62f),
                0.18f to GoldHi.copy(alpha = 0.24f),
                0.26f to clearGold,
                0.62f to clearGold,
                0.69f to GoldHi.copy(alpha = 0.18f),
                0.74f to clearGold,
                1f to clearGold,
                center = center
            )
            rotate(degrees = rotation, pivot = center) {
                drawArc(
                    brush = shineGlow,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke * 3.0f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = shineCore,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    alpha = 0.85f,
                    style = Stroke(stroke * 1.55f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = shineCore,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val shownLabel = label ?: "$percent%"
            val labelSize = when {
                size >= 96.dp -> 24.sp
                size >= 64.dp -> 19.sp
                size >= 44.dp -> 14.sp
                else -> 9.sp
            }
            val labelLineHeight = when {
                size >= 96.dp -> 26.sp
                size >= 64.dp -> 21.sp
                size >= 44.dp -> 16.sp
                else -> 12.sp
            }
            Text(
                text = shownLabel,
                style = if (large) {
                    MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = Cinzel,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = labelSize,
                        lineHeight = labelLineHeight
                    )
                } else {
                    MaterialTheme.typography.labelSmall.copy(
                        fontSize = labelSize,
                        lineHeight = labelLineHeight,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.sp
                    )
                },
                color = GoldHi,
                maxLines = 1
            )
            if (!sublabel.isNullOrBlank()) {
                Text(
                    text = sublabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = when {
                            large -> 6.5.sp
                            size >= 44.dp -> 6.sp
                            else -> 7.sp
                        },
                        letterSpacing = if (size >= 44.dp) 0.9.sp else 1.2.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Ash,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    strokeWidth: Dp = 3.dp,
    label: String? = null,
    sublabel: String? = null
) {
    GlowRingGauge(
        progress = progress,
        modifier = modifier,
        size = size,
        strokeWidth = strokeWidth,
        label = label,
        sublabel = sublabel
    )
}

@Composable
fun GraceRingGauge(
    progress: Float,
    percent: Int,
    gaugeSize: Dp,
    compact: Boolean,
    modifier: Modifier = Modifier,
    sublabel: String = "SLAIN"
) {
    GlowRingGauge(
        progress = progress,
        modifier = modifier,
        size = gaugeSize,
        strokeWidth = if (compact) 5.dp else 6.dp,
        percent = percent,
        sublabel = sublabel
    )
}

@Composable
fun EmptyDetail(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Panel, CircleShape)
                .border(1.dp, LineSoft, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_skull),
                contentDescription = null,
                tint = Gold,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = Bone, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = Ash,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Gold
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = color,
        modifier = modifier
    )
}

@Composable
fun TagBadge(
    text: String,
    modifier: Modifier = Modifier,
    contentColor: Color = DlcInk,
    background: Color = DlcSoft,
    borderColor: Color = Crimson.copy(alpha = 0.55f)
) {
    val shape = RoundedCornerShape(3.dp)
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 8.5.sp,
            letterSpacing = 1.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = contentColor,
        maxLines = 1,
        modifier = modifier
            .clip(shape)
            .background(background, shape)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 5.dp, vertical = 2.dp)
    )
}

@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(6.dp)
    val motion = LocalMotionEnabled.current
    val mix by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (motion) spring(dampingRatio = 0.78f, stiffness = 420f) else tween(0),
        label = "chipMix"
    )
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .semantics {
                this.selected = selected
                role = Role.Tab
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(32.dp)
                .graphicsLayer {
                    scaleX = 0.96f + mix * 0.04f
                    scaleY = 0.96f + mix * 0.04f
                }
                .clip(shape)
                .background(Panel, shape)
                .background(GoldGrad, shape, alpha = mix)
                .border(1.dp, lerp(LineSoft, GoldHi, mix), shape)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            leading?.invoke()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    letterSpacing = 0.3.sp
                ),
                color = lerp(BoneDim, GoldInk, mix),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 5.dp,
    color: Color = GoldHi,
    trackColor: Color = GoldSoft
) {
    val clamped = progress.coerceIn(0f, 1f)
    val motion = LocalMotionEnabled.current
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(
            durationMillis = if (motion) 700 else 0,
            easing = FastOutSlowInEasing
        ),
        label = "progressBar"
    )
    val shown = if (motion) animated else clamped
    LinearProgressIndicator(
        progress = { shown },
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2)),
        color = color,
        trackColor = trackColor
    )
}

@Composable
fun <T> DropdownChoice(
    label: String,
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
    showLabel: Boolean = true,
    fillWidth: Boolean = true
) {
    var open by remember { mutableStateOf(false) }
    val motion = LocalMotionEnabled.current
    val chevronTurn by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = tween(if (motion) 180 else 0),
        label = "dropdownChevron"
    )
    val selectedLabel = options.firstOrNull { it.first == selected }?.second
        ?: options.firstOrNull()?.second.orEmpty()
    val fieldShape = RoundedCornerShape(6.dp)
    val itemShape = RoundedCornerShape(5.dp)
    Box(modifier = modifier) {
        Column(modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier) {
            if (showLabel) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        lineHeight = 11.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (open) Gold else Ash,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
                )
            }
            Box(
                modifier = Modifier
                    .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                    .heightIn(min = 48.dp)
                    .clip(fieldShape)
                    .semantics { role = Role.Button }
                    .clickable(role = Role.Button, onClickLabel = "Open $label menu") { open = true },
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier
                        .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                        .height(40.dp)
                        .clip(fieldShape)
                        .background(CardBrush, fieldShape)
                        .border(1.dp, if (open) Gold else GoldLine, fieldShape)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (iconRes != null) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = if (open) GoldHi else Gold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = selectedLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.5.sp,
                            letterSpacing = 0.2.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = if (open) GoldHi else Bone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (fillWidth) Modifier.weight(1f) else Modifier
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_chev_down),
                        contentDescription = null,
                        tint = if (open) GoldHi else Gold,
                        modifier = Modifier
                            .size(13.dp)
                            .graphicsLayer { rotationZ = chevronTurn }
                    )
                }
            }
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier
                .widthIn(min = 240.dp, max = 336.dp)
                .heightIn(max = 316.dp)
                .padding(horizontal = 6.dp),
            offset = DpOffset(0.dp, 4.dp),
            shape = RoundedCornerShape(7.dp),
            containerColor = Panel,
            tonalElevation = 0.dp,
            shadowElevation = 16.dp,
            border = BorderStroke(1.dp, GoldLine)
        ) {
            options.forEachIndexed { index, (value, text) ->
                if (index > 0) Spacer(Modifier.height(4.dp))
                val isSelected = value == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(itemShape)
                        .background(if (isSelected) GoldSoft else Panel, itemShape)
                        .border(1.dp, if (isSelected) Gold else LineSoft, itemShape)
                        .selectable(selected = isSelected, role = Role.RadioButton) {
                            open = false
                            onSelect(value)
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            letterSpacing = 0.2.sp
                        ),
                        color = if (isSelected) GoldHi else Bone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = "Selected",
                            tint = GoldHi,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(8.dp),
        textStyle = MaterialTheme.typography.bodyMedium,
        placeholder = {
            Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = AshDim)
        },
        leadingIcon = {
            Icon(
                painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = Ash,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        painterResource(R.drawable.ic_x),
                        contentDescription = "Clear search",
                        tint = BoneDim,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Bone,
            unfocusedTextColor = Bone,
            cursorColor = GoldHi,
            focusedBorderColor = Gold,
            unfocusedBorderColor = LineSoft,
            focusedContainerColor = Panel,
            unfocusedContainerColor = Panel,
            focusedLeadingIconColor = Ash,
            unfocusedLeadingIconColor = Ash,
            focusedTrailingIconColor = BoneDim,
            unfocusedTrailingIconColor = BoneDim,
            focusedPlaceholderColor = AshDim,
            unfocusedPlaceholderColor = AshDim
        )
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> PaginationBar(
    page: Page<T>,
    onPage: (Int) -> Unit,
    onPageSize: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSheet by remember { mutableStateOf(false) }
    val totalPages = maxOf(page.totalPages, 1)
    val current = page.page.coerceIn(1, totalPages)
    val numbers = remember(current, totalPages) {
        if (totalPages <= 1) emptyList() else HuntRules.pagerNumbers(current, totalPages)
    }
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .shadow(6.dp, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(PanelTop, Panel)), shape)
                .border(1.dp, Gold.copy(alpha = 0.32f), shape)
        ) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.55f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, GoldHi.copy(alpha = 0.75f), Color.Transparent)
                        )
                    )
            )
            if (numbers.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (page.totalItems == 0) {
                            "NO RESULTS · ${page.pageSize} PER PAGE"
                        } else {
                            "${page.totalItems} ${if (page.totalItems == 1) "ENTRY" else "ENTRIES"} · ${page.pageSize} PER PAGE"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.1.sp
                        ),
                        color = BoneDim,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { showSheet = true }
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                    )
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
                    val available = (maxWidth - 16.dp - 96.dp).coerceAtLeast(0.dp)
                    val slotWidth = (available / numbers.size.toFloat()).coerceIn(28.dp, 38.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        PagerArrowButton(
                            iconRes = R.drawable.ic_chev_left,
                            description = "Previous page",
                            enabled = current > 1,
                            onClick = { onPage(current - 1) }
                        )
                        numbers.forEach { n ->
                            if (n == null) {
                                Box(
                                    modifier = Modifier.width(slotWidth * 0.55f).height(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "…",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AshDim,
                                        maxLines = 1
                                    )
                                }
                            } else {
                                val isCurrent = n == current
                                val cellShape = RoundedCornerShape(9.dp)
                                Box(
                                    modifier = Modifier
                                        .width(slotWidth)
                                        .height(48.dp)
                                        .clip(cellShape)
                                        .semantics {
                                            this.selected = isCurrent
                                            contentDescription = if (isCurrent) {
                                                "Page $n of $totalPages. Open page and rows picker"
                                            } else {
                                                "Go to page $n"
                                            }
                                        }
                                        .clickable(role = Role.Button) {
                                            if (isCurrent) showSheet = true else onPage(n)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(36.dp)
                                                .clip(cellShape)
                                                .background(GoldGradSoft, cellShape)
                                                .border(1.dp, Gold, cellShape)
                                        )
                                    }
                                    Text(
                                        text = n.toString(),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isCurrent) GoldHi else BoneDim,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        PagerArrowButton(
                            iconRes = R.drawable.ic_chev_right,
                            description = "Next page",
                            enabled = current < page.totalPages,
                            onClick = { onPage(current + 1) }
                        )
                    }
                }
            }
        }
    }
    if (showSheet) {
        Dialog(
            onDismissRequest = { showSheet = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = { showSheet = false }
                    )
                    .padding(horizontal = 22.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                val modalShape = RoundedCornerShape(18.dp)
                Column(
                    modifier = Modifier
                        .widthIn(max = 430.dp)
                        .fillMaxWidth()
                        .shadow(24.dp, modalShape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                        .panel(
                            shape = modalShape,
                            background = Brush.verticalGradient(listOf(PanelTop, Panel)),
                            borderColor = Gold.copy(alpha = 0.45f)
                        )
                        .pointerInput(Unit) { detectTapGestures { } }
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, GoldHi, Gold, Color.Transparent)
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(GoldGradSoft, CircleShape)
                                .border(1.dp, GoldLine, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_view_grid),
                                contentDescription = null,
                                tint = GoldHi,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Pages & rows", style = MaterialTheme.typography.titleLarge, color = Bone)
                            Text(
                                text = "Page $current of $totalPages · ${page.pageSize} per page",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = Ash
                            )
                        }
                        IconButton(
                            onClick = { showSheet = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_x),
                                contentDescription = "Close page picker",
                                tint = BoneDim,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 430.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "CURRENT PAGE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.5.sp,
                                        letterSpacing = 1.4.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Ash
                                )
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = current.toString(),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontSize = 34.sp,
                                            lineHeight = 38.sp
                                        ),
                                        color = GoldHi
                                    )
                                    Text(
                                        text = " / $totalPages",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Ash,
                                        modifier = Modifier.padding(bottom = 5.dp)
                                    )
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "ENTRIES",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.5.sp,
                                        letterSpacing = 1.4.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Ash
                                )
                                Text(
                                    text = "${page.totalItems} total",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Bone
                                )
                                Spacer(Modifier.height(5.dp))
                                ProgressBar(
                                    progress = current.toFloat() / totalPages,
                                    height = 4.dp
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        SectionLabel("Jump to page", color = Ash)
                        Spacer(Modifier.height(4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val pages = (1..totalPages).toList()
                            pages.forEach { n ->
                                ChoiceChip(
                                    label = n.toString(),
                                    selected = n == current,
                                    onClick = {
                                        onPage(n)
                                        showSheet = false
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        SectionLabel("Rows per page", color = Ash)
                        Spacer(Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HuntRules.PAGE_SIZE_OPTIONS.forEach { size ->
                                ChoiceChip(
                                    label = "$size rows",
                                    selected = size == page.pageSize,
                                    onClick = {
                                        onPageSize(size)
                                        showSheet = false
                                    }
                                )
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(LineSoft))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (page.totalItems == 1) "1 entry indexed" else "${page.totalItems} entries indexed",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = Ash,
                            modifier = Modifier.weight(1f)
                        )
                        val doneShape = RoundedCornerShape(8.dp)
                        Box(
                            modifier = Modifier
                                .clip(doneShape)
                                .background(GoldGrad, doneShape)
                                .clickable(role = Role.Button, onClick = { showSheet = false })
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Done",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = GoldInk
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PagerArrowButton(
    iconRes: Int,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(48.dp)
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = description,
            tint = if (enabled) GoldHi else GoldLine
        )
    }
}

@Composable
fun FilterToggleButton(
    open: Boolean,
    activeCount: Int,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    val motion = LocalMotionEnabled.current
    val chevron by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = tween(if (motion) 180 else 0),
        label = "filterChevron"
    )
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .semantics {
                role = Role.Button
                contentDescription = if (open) "Hide filters" else "Show filters"
            }
            .clickable(role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(38.dp)
                .clip(shape)
                .background(CardBrush, shape)
                .border(1.dp, if (open || activeCount > 0) Gold else GoldLine, shape)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_filter),
                contentDescription = null,
                tint = if (open || activeCount > 0) GoldHi else Gold,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Filters",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                color = if (open) GoldHi else Bone
            )
            if (activeCount > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Gold, RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = GoldInk
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.ic_chev_down),
                contentDescription = null,
                tint = if (open) GoldHi else Gold,
                modifier = Modifier
                    .size(13.dp)
                    .graphicsLayer { rotationZ = chevron }
            )
        }
    }
}

@Composable
fun ViewModeSwitch(
    options: List<Triple<String, String, Int>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (value, label, iconRes) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .semantics {
                        this.selected = isSelected
                        role = Role.RadioButton
                        contentDescription = "$label view"
                    }
                    .clickable(role = Role.RadioButton) { onSelect(value) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) GoldGrad else CardBrush,
                            RoundedCornerShape(8.dp)
                        )
                        .border(
                            1.dp,
                            if (isSelected) Gold else LineSoft,
                            RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = if (isSelected) GoldInk else Ash,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

fun runesLabel(runes: Int?): String =
    if (runes != null && runes > 0) "${formatNumber(runes)} runes" else "Varies by encounter"

fun damageIconRes(name: String): Int = when (name.lowercase()) {
    "physical" -> R.drawable.ic_dmg_physical
    "slash" -> R.drawable.ic_dmg_slash
    "pierce" -> R.drawable.ic_dmg_pierce
    "strike" -> R.drawable.ic_dmg_strike
    "magic" -> R.drawable.ic_dmg_magic
    "fire" -> R.drawable.ic_dmg_fire
    "lightning" -> R.drawable.ic_dmg_lightning
    "holy" -> R.drawable.ic_dmg_holy
    "bleed" -> R.drawable.ic_dmg_bleed
    "frostbite" -> R.drawable.ic_dmg_frostbite
    "poison" -> R.drawable.ic_dmg_poison
    "scarlet rot" -> R.drawable.ic_dmg_scarlet_rot
    "sleep" -> R.drawable.ic_dmg_sleep
    "madness" -> R.drawable.ic_dmg_madness
    "death" -> R.drawable.ic_skull
    else -> R.drawable.ic_weak
}

@Composable
fun DamageChip(
    label: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(container, shape)
            .border(1.dp, content.copy(alpha = 0.25f), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            painter = painterResource(damageIconRes(label)),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.labelSmall,
            color = content
        )
    }
}

@Composable
fun DifficultyPips(
    diff: Int,
    modifier: Modifier = Modifier,
    skullSize: Dp = 11.dp,
    activeColor: Color = Gold,
    inactiveColor: Color = GoldLine
) {
    val level = diff.coerceIn(0, 5)
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Difficulty $level of 5"
        },
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(5) { i ->
            Icon(
                painter = painterResource(R.drawable.ic_skull),
                contentDescription = null,
                tint = if (i < level) activeColor else inactiveColor,
                modifier = Modifier.size(skullSize)
            )
        }
    }
}

@Composable
fun DeathsStepper(
    deaths: Int,
    onDelta: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Deaths",
    compact: Boolean = false,
    showLabel: Boolean = !compact
) {
    val shape = RoundedCornerShape(if (compact) 9.dp else 10.dp)
    val hapticsOn = LocalHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val stepWidth = 48.dp
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(PanelTop, Ink)), shape)
            .border(1.dp, GoldLine, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = stepWidth, height = 48.dp)
                .semantics {
                    contentDescription = "Decrease $label"
                    role = Role.Button
                }
                .clickable(enabled = deaths > 0, role = Role.Button) {
                    if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDelta(-1)
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_minus),
                contentDescription = null,
                tint = if (deaths > 0) BoneDim else GoldLine,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
        }
        Box(Modifier.width(1.dp).height(24.dp).background(LineSoft))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(min = if (showLabel) 38.dp else 30.dp)
                .padding(horizontal = if (showLabel) 6.dp else 0.dp)
        ) {
            Text(
                text = deaths.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (compact) 15.sp else 17.sp,
                    lineHeight = if (compact) 16.sp else 18.sp
                ),
                color = if (deaths > 0) GoldHi else BoneDim,
                maxLines = 1
            )
            if (showLabel) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 6.5.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Ash,
                    maxLines = 1
                )
            }
        }
        Box(Modifier.width(1.dp).height(24.dp).background(LineSoft))
        Box(
            modifier = Modifier
                .size(width = stepWidth, height = 48.dp)
                .semantics {
                    contentDescription = "Increase $label"
                    role = Role.Button
                }
                .clickable(role = Role.Button) {
                    if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDelta(1)
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_plus),
                contentDescription = null,
                tint = GoldHi,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
        }
    }
}

fun gearGlyphRes(item: GearItem): Int = when (item.kind) {
    "shields" -> R.drawable.ic_shield
    "talismans" -> R.drawable.ic_talisman
    "armors" -> when (item.category) {
        "Helm" -> R.drawable.ic_helm
        "Chest Armor" -> R.drawable.ic_chest
        "Gauntlets" -> R.drawable.ic_gauntlet
        "Leg Armor" -> R.drawable.ic_greaves
        else -> R.drawable.ic_helm
    }
    "ashes" -> R.drawable.ic_armory
    "spells" -> R.drawable.ic_staff
    "goods" -> R.drawable.ic_flask
    "spirits" -> R.drawable.ic_hunt
    "runes" -> R.drawable.ic_hunt
    "classes" -> R.drawable.ic_chest
    else -> when (item.category) {
        "Axes", "Greataxes", "Hammers", "Great Hammers", "Colossal Weapons",
        "Flails", "Fists", "Claws", "Beast Claws" -> R.drawable.ic_hammer
        "Light Bows", "Bows", "Greatbows", "Crossbows", "Ballistae",
        "Arrows", "Greatarrows", "Bolts", "Greatbolts" -> R.drawable.ic_bow
        "Staves", "Seals" -> R.drawable.ic_staff
        "Spears", "Great Spears", "Halberds", "Reapers", "Whips" -> R.drawable.ic_halberd
        "Torches" -> R.drawable.ic_hunt
        "Perfume Bottles" -> R.drawable.ic_flask
        "Thrusting Shields" -> R.drawable.ic_shield
        else -> R.drawable.ic_sword
    }
}

val ROMAN_NUMERALS = listOf(
    "0", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X",
    "XI", "XII", "XIII", "XIV", "XV"
)

private val SHORT_TAB_NAMES = listOf(
    "",
    "Limgrave", "Liurnia", "Caelid", "Altus & Gelmir", "Leyndell",
    "Mountaintops", "Farum Azula", "Siofra & Nokron", "Ainsel & Rot", "Deeproot",
    "Gravesite & Ensis", "Rauh", "Scadu Altus", "Cerulean Coast", "Abyss & Peak"
)

fun romanTab(id: Int): String = ROMAN_NUMERALS.getOrElse(id) { id.toString() }

fun shortTabName(id: Int, fallback: String): String =
    SHORT_TAB_NAMES.getOrNull(id)?.takeIf { it.isNotEmpty() } ?: fallback

@Composable
fun FilterChipRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
