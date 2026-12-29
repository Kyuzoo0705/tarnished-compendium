package com.kyuzoo.tarnishedcompendium.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyuzoo.tarnishedcompendium.R
import com.kyuzoo.tarnishedcompendium.data.Boss

@Composable
fun BossCard(
    boss: Boss,
    regionName: String,
    killed: Boolean,
    selected: Boolean,
    onOpen: () -> Unit,
    onToggleKilled: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        color = if (selected) Umber2 else Charcoal,
        shape = shape,
        border = BorderStroke(1.dp, if (selected) Gold else GoldLine.copy(alpha = 0.75f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .clip(shape)
                .clickable(onClickLabel = "Open dossier", onClick = onOpen)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                AssetImage(
                    path = "bosses/${boss.id}.webp",
                    contentDescription = "Artwork of ${boss.name}",
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .height(54.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Ink.copy(alpha = 0.85f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (boss.isMain) {
                        TagBadge(
                            text = "Main",
                            contentColor = Ink,
                            background = Gold,
                            borderColor = GoldHi
                        )
                    }
                    if (boss.isDlc) TagBadge("DLC")
                }
                if (killed) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Crimson)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = Bone,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "SLAIN",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Bone
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${boss.n.toString().padStart(3, '0')}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldHi,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .toggleable(
                                value = killed,
                                role = Role.Checkbox,
                                onValueChange = { onToggleKilled() }
                            )
                            .semantics {
                                contentDescription = if (killed) {
                                    "Mark ${boss.name} as not slain"
                                } else {
                                    "Mark ${boss.name} as slain"
                                }
                                stateDescription = if (killed) "Slain" else "Still standing"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (killed) Crimson else Ink.copy(alpha = 0.78f))
                                .border(1.dp, if (killed) CrimsonInk else GoldLine, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(if (killed) R.drawable.ic_check else R.drawable.ic_sword),
                                contentDescription = null,
                                tint = if (killed) Bone else BoneDim,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)) {
                Text(
                    text = boss.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Bone,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_pin),
                        contentDescription = null,
                        tint = Ash,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "${boss.location} · $regionName",
                        style = MaterialTheme.typography.bodySmall,
                        color = Ash,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        DifficultyPips(boss.diff)
                        Text(
                            text = "${boss.type}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BoneDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(GoldSoft)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_hunt),
                            contentDescription = null,
                            tint = Gold,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = if (boss.runes != null && boss.runes > 0) {
                                "${com.kyuzoo.tarnishedcompendium.domain.formatNumber(boss.runes)} runes"
                            } else {
                                "Runes vary"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (boss.runes != null && boss.runes > 0) GoldHi else Ash
                        )
                    }
                }
            }
        }
    }
}
