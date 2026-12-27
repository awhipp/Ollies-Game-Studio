package com.example.gamelets.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gamelets.GameletAudioCallbacks
import com.example.gamelets.LearningCardItem
import com.example.ui.components.SparkleBurstOverlay
import com.example.ui.components.ToyBlockCard
import com.example.ui.theme.InkNavy
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyOrange
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySun

/**
 * Reusable landscape 4x2 toddler tap-to-learn grid shared across Animal Friends,
 * Color Splash, Shape Playground, and any future tap-to-hear packs.
 * Guarantees huge touch targets, vibrant contrast, bounce + sparkles on tap,
 * and the clear item name directly under each visual.
 */
@Composable
fun TapToLearnGrid(
    gameletId: String,
    items: List<LearningCardItem>,
    audio: GameletAudioCallbacks,
    columns: Int = 4,
    burstColorsForItem: (LearningCardItem) -> List<Color> = {
        listOf(ToySun, ToyCoral, ToySky, ToyMeadow, ToyOrange)
    },
    artwork: @Composable (item: LearningCardItem, tapCount: Int, modifier: Modifier) -> Unit,
    modifier: Modifier = Modifier,
    onItemTap: ((item: LearningCardItem, label: String) -> Unit)? = null,
) {
    val rows = remember(items, columns) { items.chunked(columns) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                rowItems.forEach { item ->
                    LearningTileCard(
                        gameletId = gameletId,
                        item = item,
                        audio = audio,
                        burstColors = burstColorsForItem(item),
                        artwork = artwork,
                        onItemTap = onItemTap,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun LearningTileCard(
    gameletId: String,
    item: LearningCardItem,
    audio: GameletAudioCallbacks,
    burstColors: List<Color>,
    artwork: @Composable (item: LearningCardItem, tapCount: Int, modifier: Modifier) -> Unit,
    onItemTap: ((item: LearningCardItem, label: String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(item.labelRes)
    var tapCount by remember(item.id) { mutableIntStateOf(0) }

    ToyBlockCard(
        backgroundColor = item.surfaceTint,
        shadowColor = item.shadowColor,
        borderColor = item.cardColor,
        cornerRadius = 28.dp,
        depth = 8.dp,
        bounceTrigger = tapCount,
        testTag = "${gameletId}_item_${item.id}",
        onClick = {
            tapCount++
            if (onItemTap != null) {
                onItemTap(item, label)
            } else {
                audio.speakItem(text = label, noteIndex = item.noteIndex)
            }
        },
        modifier = modifier,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Large expressive artwork area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    artwork(item, tapCount, Modifier.fillMaxSize())
                }

                // Clear, high-contrast item name directly under each image
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaperWhite,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkNavy,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }

            SparkleBurstOverlay(
                trigger = tapCount,
                burstColors = burstColors,
            )
        }
    }
}
