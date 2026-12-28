package com.example.kingdom.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.kingdom.audio.MusicTheme
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BronzeHighlight
import com.example.ui.theme.ObsidianWood
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutSurface

private data class GalleryArtwork(
    val titleFa: String,
    val captionFa: String,
    val drawableRes: Int,
    val aspect: Float,
)

private val ROYAL_ARTWORKS = listOf(
    GalleryArtwork(
        titleFa = "پانورامای دژ پادشاهی",
        captionFa = "قلعه اصلی بر فراز تپه‌های سبز، پل سنگی رودخانه، کاروان‌های ارابه گاو، باغ‌های سیب، آهنگری و مرداب قیر در افق",
        drawableRes = R.drawable.img_royal_citadel_vista_1798454471480,
        aspect = 16f / 9f,
    ),
    GalleryArtwork(
        titleFa = "فرمانده شمشیرزن",
        captionFa = "زره پولادی حکاکی‌شده با طلا، شنل مخمل سرخ و کلاه‌خود سلطنتی بر باروی دژ",
        drawableRes = R.drawable.img_portrait_knight_1798454467707,
        aspect = 1f,
    ),
    GalleryArtwork(
        titleFa = "کماندار جنگل",
        captionFa = "کمان سرخدار خمیده با تیرهای پر سفید و ردای سبز استتار در انبوه کاج‌ها",
        drawableRes = R.drawable.img_portrait_archer_1798454468812,
        aspect = 1f,
    ),
    GalleryArtwork(
        titleFa = "استادکار و معمار",
        captionFa = "پیش‌بند چرمی، تبر فولادی بر دوش و نقشه ساخت‌وساز دژ در دست",
        drawableRes = R.drawable.img_portrait_worker_1798454468861,
        aspect = 1f,
    ),
    GalleryArtwork(
        titleFa = "سواره‌نظام نیزه‌دار",
        captionFa = "اسپ زره‌پوش با پرچم آبی و طلایی در حال تاخت در دشت‌های مرتفع",
        drawableRes = R.drawable.img_portrait_cavalry_1798454469581,
        aspect = 1f,
    ),
    GalleryArtwork(
        titleFa = "محاصره دژ",
        captionFa = "طبل جنگ، منجنیق‌های شعله‌ور و نبرد سرنوشت بر سر دیوارهای سنگی",
        drawableRes = R.drawable.img_story_siege_banner_1798453977544,
        aspect = 16f / 9f,
    ),
    GalleryArtwork(
        titleFa = "جشن پیروزی",
        captionFa = "برافراشته شدن پرچم‌های شاهی و شادی سپاه پس از فتح",
        drawableRes = R.drawable.img_victory_mural_1798453979011,
        aspect = 16f / 9f,
    ),
    GalleryArtwork(
        titleFa = "خزانه سلطنتی",
        captionFa = "صندوقچه‌های طلا، جواهرات و ذخایر گران‌بهای پادشاهی",
        drawableRes = R.drawable.img_store_treasury_1798453980325,
        aspect = 16f / 9f,
    ),
)

@Composable
fun RoyalGalleryDialog(
    selectedMusicTrack: MusicTheme?,
    activeMusicTrack: MusicTheme,
    onSelectMusicTrack: (MusicTheme?) -> Unit,
    onDismiss: () -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Paintings, 1 = Soundtrack
    var selectedArtIdx by remember { mutableIntStateOf(0) }
    val currentArt = ROYAL_ARTWORKS[selectedArtIdx]

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WalnutSurface,
            border = BorderStroke(1.5.dp, RoyalGold),
            tonalElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 390.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (activeTab == 0) Icons.Filled.Collections else Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "نگارخانه و تالار موسیقی",
                            style = MaterialTheme.typography.headlineSmall,
                            color = BrightGold,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("gallery_close_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن", tint = ParchmentCream)
                    }
                }

                // Segmented tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GalleryTabButton(
                        label = "نگارخانه آثار",
                        selected = activeTab == 0,
                        modifier = Modifier.weight(1f).testTag("gallery_tab_art"),
                        onClick = { activeTab = 0 },
                    )
                    GalleryTabButton(
                        label = "تالار موسیقی (۴۸kHz)",
                        selected = activeTab == 1,
                        modifier = Modifier.weight(1f).testTag("gallery_tab_music"),
                        onClick = { activeTab = 1 },
                    )
                }

                HorizontalDivider(color = StoneBorder, modifier = Modifier.padding(vertical = 6.dp))

                if (activeTab == 0) {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(currentArt.drawableRes)
                        } else null
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianWood),
                            contentAlignment = Alignment.Center,
                        ) {
                            AsyncImage(
                                model = currentArt.drawableRes,
                                contentDescription = currentArt.titleFa,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(172.dp),
                            )
                        }
                        Text(
                            text = currentArt.titleFa,
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = currentArt.captionFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentCream.copy(alpha = 0.9f),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ROYAL_ARTWORKS.forEachIndexed { idx, item ->
                                val thumbPreview = if (LocalInspectionMode.current) {
                                    painterResource(item.drawableRes)
                                } else null
                                Surface(
                                    onClick = { selectedArtIdx = idx },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        width = if (idx == selectedArtIdx) 2.dp else 1.dp,
                                        color = if (idx == selectedArtIdx) BrightGold else StoneBorder,
                                    ),
                                    color = ObsidianWood,
                                    modifier = Modifier.size(64.dp),
                                ) {
                                    AsyncImage(
                                        model = item.drawableRes,
                                        contentDescription = item.titleFa,
                                        placeholder = thumbPreview,
                                        error = thumbPreview,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MusicTrackRow(
                            title = "پخش هوشمند (مطابق نبرد و آرامش)",
                            subtitle = "در حال پخش: ${activeMusicTrack.titleFa}",
                            isSelected = selectedMusicTrack == null,
                            onClick = { onSelectMusicTrack(null) },
                        )
                        MusicTheme.entries.forEach { theme ->
                            MusicTrackRow(
                                title = theme.titleFa,
                                subtitle = theme.subtitleFa,
                                isSelected = selectedMusicTrack == theme,
                                onClick = { onSelectMusicTrack(theme) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryTabButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) RoyalGold else WalnutElevated,
        border = BorderStroke(1.dp, if (selected) BrightGold else BronzeHighlight.copy(alpha = 0.5f)),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ObsidianWood else ParchmentCream,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MusicTrackRow(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) WalnutElevated else ObsidianWood.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, if (isSelected) BrightGold else StoneBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isSelected) BrightGold else ParchmentCream,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentMuted,
                )
            }
            Icon(
                imageVector = if (isSelected) Icons.Filled.GraphicEq else Icons.Filled.PlayArrow,
                contentDescription = title,
                tint = if (isSelected) BrightGold else ParchmentCream.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
