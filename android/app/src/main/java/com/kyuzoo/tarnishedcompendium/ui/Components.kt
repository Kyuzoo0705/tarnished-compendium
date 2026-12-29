package com.kyuzoo.tarnishedcompendium.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyuzoo.tarnishedcompendium.R
import com.kyuzoo.tarnishedcompendium.data.GearItem
import com.kyuzoo.tarnishedcompendium.domain.HuntRules
import com.kyuzoo.tarnishedcompendium.domain.Page
import com.kyuzoo.tarnishedcompendium.domain.formatNumber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object AssetImageCache {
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

@Composable
fun AssetImage(
    path: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f
) {
    val context = LocalContext.current
    var bitmap by remember(path) { mutableStateOf(AssetImageCache.peek(path)) }
    LaunchedEffect(path) {
        if (bitmap == null) bitmap = AssetImageCache.load(context.applicationContext, path)
    }
    Box(modifier.background(Brush.verticalGradient(listOf(Umber, Charcoal)))) {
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
                painter = painterResource(R.drawable.ic_hunt),
                contentDescription = null,
                tint = GoldLine,
                modifier = Modifier.size(28.dp).align(Alignment.Center)
            )
        }
    }
}

@Composable
fun ScreenHeading(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 14.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = Bone
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Ash
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun EmptyDetail(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_skull),
            contentDescription = null,
            tint = GoldLine,
            modifier = Modifier.size(52.dp)
        )
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = Bone, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = Ash,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
        color = Ash,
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
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.2.sp),
        color = contentColor,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(background)
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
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
    val shape = RoundedCornerShape(24.dp)
    val isSelected = selected
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (isSelected) GoldSoft else Umber)
            .border(1.dp, if (isSelected) Gold else GoldLine, shape)
            .semantics {
                this.selected = isSelected
                role = Role.Tab
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            leading?.invoke()
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) GoldHi else BoneDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun <T> DropdownChoice(
    label: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(24.dp)
    Box(modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(shape)
                .background(Umber)
                .border(1.dp, GoldLine, shape)
                .clickable { open = true }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = BoneDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Icon(
                painter = painterResource(R.drawable.ic_chev_down),
                contentDescription = null,
                tint = Ash,
                modifier = Modifier.size(18.dp)
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text, style = MaterialTheme.typography.bodyMedium, color = Bone) },
                    onClick = {
                        open = false
                        onSelect(value)
                    }
                )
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
        shape = RoundedCornerShape(12.dp),
        placeholder = {
            Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = Ash)
        },
        leadingIcon = {
            Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = Ash)
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        painterResource(R.drawable.ic_x),
                        contentDescription = "Clear search",
                        tint = BoneDim
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Bone,
            unfocusedTextColor = Bone,
            cursorColor = GoldHi,
            focusedBorderColor = Gold,
            unfocusedBorderColor = GoldLine,
            focusedContainerColor = Umber,
            unfocusedContainerColor = Umber,
            focusedLeadingIconColor = Ash,
            unfocusedLeadingIconColor = Ash,
            focusedTrailingIconColor = BoneDim,
            unfocusedTrailingIconColor = BoneDim,
            focusedPlaceholderColor = Ash,
            unfocusedPlaceholderColor = Ash
        )
    )
}

@Composable
fun <T> PaginationBar(
    page: Page<T>,
    onPage: (Int) -> Unit,
    onPageSize: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Coal)
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (page.totalItems == 0) "No results" else "${page.fromItem}–${page.toItem} of ${page.totalItems}",
                style = MaterialTheme.typography.labelMedium,
                color = Ash,
                modifier = Modifier.weight(1f)
            )
            DropdownChoice(
                label = "${page.pageSize} / page",
                options = HuntRules.PAGE_SIZE_OPTIONS.map { it to "$it per page" },
                onSelect = onPageSize
            )
        }
        if (page.totalPages > 1) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { onPage(page.page - 1) },
                    enabled = page.page > 1,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_chev_left),
                        contentDescription = "Previous page",
                        tint = if (page.page > 1) GoldHi else GoldLine
                    )
                }
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HuntRules.pagerNumbers(page.page, page.totalPages).forEach { n ->
                        if (n == null) {
                            Text(
                                text = "…",
                                color = AshDim,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(20.dp)
                            )
                        } else {
                            val isCurrent = n == page.page
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (isCurrent) Gold else Color.Transparent)
                                    .semantics {
                                        selected = isCurrent
                                        contentDescription = "Page $n"
                                    }
                                    .clickable(enabled = !isCurrent) { onPage(n) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = n.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) Ink else BoneDim
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = { onPage(page.page + 1) },
                    enabled = page.page < page.totalPages,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_chev_right),
                        contentDescription = "Next page",
                        tint = if (page.page < page.totalPages) GoldHi else GoldLine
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
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .border(1.dp, content.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            painter = painterResource(damageIconRes(label)),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.labelSmall,
            color = content
        )
    }
}

@Composable
fun DifficultyPips(diff: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics { contentDescription = "Difficulty $diff of 5" },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(5) { i ->
            Box(
                Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (i < diff) Gold else GoldLine)
            )
        }
    }
}

fun gearGlyphRes(item: GearItem): Int = when (item.kind) {
    "shields" -> R.drawable.ic_shield
    "armors" -> when (item.category) {
        "Helm" -> R.drawable.ic_helm
        "Chest Armor" -> R.drawable.ic_chest
        "Gauntlets" -> R.drawable.ic_gauntlet
        "Leg Armor" -> R.drawable.ic_greaves
        else -> R.drawable.ic_helm
    }
    else -> when (item.category) {
        "Axes", "Greataxes", "Hammers", "Great Hammers", "Colossal Weapons",
        "Flails", "Fists", "Hand-to-Hand Arts", "Claws", "Beast Claws" -> R.drawable.ic_hammer
        "Light Bows", "Bows", "Greatbows", "Crossbows", "Ballistae" -> R.drawable.ic_bow
        "Glintstone Staffs", "Sacred Seals" -> R.drawable.ic_staff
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
