package com.example.ui.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.gamelets.GameletDefinition
import com.example.ui.components.SettingsIconButton
import com.example.ui.components.ToyBlockCard
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyCoralSoft
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunSoft
import com.example.ui.theme.WarmSandSurface

@Composable
fun StudioHubScreen(
    gamelets: List<GameletDefinition>,
    onOpenGamelet: (gameletId: String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CreamBackground, WarmSandSurface),
                ),
            ),
    ) {
        // Subtle playful storybook atmosphere circles
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = ToySunSoft.copy(alpha = 0.7f),
                radius = size.minDimension * 0.34f,
                center = Offset(size.width * 0.06f, size.height * 0.12f),
            )
            drawCircle(
                color = ToySkySoft.copy(alpha = 0.55f),
                radius = size.minDimension * 0.28f,
                center = Offset(size.width * 0.94f, size.height * 0.16f),
            )
            drawCircle(
                color = ToyCoralSoft.copy(alpha = 0.45f),
                radius = size.minDimension * 0.26f,
                center = Offset(size.width * 0.88f, size.height * 0.92f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StudioHubHeader(onOpenSettings = onOpenSettings)

            // Expandable 2-column horizontal tablet grid: fits 4 gamelets comfortably
            // on one screen and smoothly scrolls as more gamelets are registered.
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("gamelet_hub_grid"),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(
                    items = gamelets,
                    key = { it.id },
                ) { gamelet ->
                    GameletHubCard(
                        gamelet = gamelet,
                        onOpen = { onOpenGamelet(gamelet.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioHubHeader(
    onOpenSettings: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ollie_mascot_1798325505246)
    } else {
        null
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f),
        ) {
            Surface(
                shape = CircleShape,
                color = WarmSandSurface,
                border = BorderStroke(3.dp, ToySun),
                shadowElevation = 4.dp,
                modifier = Modifier.size(72.dp),
            ) {
                AsyncImage(
                    model = R.drawable.img_ollie_mascot_1798325505246,
                    contentDescription = stringResource(R.string.hub_mascot_description),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayMedium,
                    color = InkNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.hub_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkNavyMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        SettingsIconButton(
            onClick = onOpenSettings,
            testTag = "hub_settings_button",
        )
    }
}

@Composable
private fun GameletHubCard(
    gamelet: GameletDefinition,
    onOpen: () -> Unit,
) {
    ToyBlockCard(
        backgroundColor = gamelet.primaryColor,
        shadowColor = gamelet.shadowColor,
        onClick = onOpen,
        cornerRadius = 28.dp,
        depth = 8.dp,
        testTag = "gamelet_card_${gamelet.id}",
        modifier = Modifier
            .fillMaxWidth()
            .height(186.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Illustrated emblem container
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PaperWhite.copy(alpha = 0.94f),
                border = BorderStroke(2.5.dp, Color.White),
                modifier = Modifier.size(124.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    gamelet.badgeContent(Modifier.fillMaxSize())
                }
            }

            // Title & description (tapping anywhere on the card always opens unlocked)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(gamelet.titleRes),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = gamelet.contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(gamelet.subtitleRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = gamelet.contentColor.copy(alpha = 0.90f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}
