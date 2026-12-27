package com.example.ui.hub

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Toys
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.gamelets.GameletCategory
import com.example.gamelets.GameletDefinition
import com.example.ui.components.SettingsIconButton
import com.example.ui.components.ToyBlockCard
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.ToyCharcoalDeep
import com.example.ui.theme.ToyCoral
import com.example.ui.theme.ToyCoralSoft
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkySoft
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.ToySunSoft
import com.example.ui.theme.ToyTangerine
import com.example.ui.theme.ToyTangerineDeep
import com.example.ui.theme.WarmSandSurface
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// WCAG AA amber icon ink (~5.2:1 on PaperWhite) for unselected Favorites chip
private val FavoritesChipIconInk = Color(0xFF8C6200)

@Composable
fun StudioHubScreen(
    gamelets: List<GameletDefinition>,
    onOpenGamelet: (gameletId: String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    selectedFilter: HubFilter = HubFilter.All,
    favoriteIds: Set<String> = emptySet(),
    recentIds: List<String> = emptyList(),
    initialScrollIndex: Int = 0,
    initialScrollOffset: Int = 0,
    initialScrollAnchorKey: String? = null,
    onSaveScrollPosition: (index: Int, offset: Int, anchorKey: String?) -> Unit = { _, _, _ -> },
    onSelectFilter: (HubFilter) -> Unit = {},
    onToggleFavorite: (gameletId: String) -> Unit = {},
) {
    val recentGamelets = remember(gamelets, recentIds) {
        resolveRecentGamelets(gamelets, recentIds)
    }
    val sections = remember(gamelets) {
        groupGameletsByCategory(gamelets)
    }
    val filteredGamelets = remember(gamelets, selectedFilter, favoriteIds, recentIds) {
        filterHubGamelets(
            allGamelets = gamelets,
            filter = selectedFilter,
            favoriteIds = favoriteIds,
            recentIds = recentIds,
        )
    }
    val resolvedInitialIndex = remember {
        resolveHubScrollIndex(
            gamelets = gamelets,
            filter = selectedFilter,
            favoriteIds = favoriteIds,
            recentIds = recentIds,
            anchorKey = initialScrollAnchorKey,
            fallbackIndex = initialScrollIndex,
        )
    }
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = resolvedInitialIndex,
        initialFirstVisibleItemScrollOffset = if (resolvedInitialIndex == 0 && initialScrollAnchorKey == null) {
            0
        } else {
            initialScrollOffset
        },
    )
    val latestOnSaveScroll by rememberUpdatedState(onSaveScrollPosition)
    val openGameletWithScroll: (String) -> Unit = { gameletId ->
        val index = gridState.firstVisibleItemIndex
        val offset = gridState.firstVisibleItemScrollOffset
        val anchorKey = if (index == 0 && offset == 0) {
            null
        } else {
            gridState.layoutInfo.visibleItemsInfo.firstOrNull()?.key as? String
                ?: initialScrollAnchorKey
        }
        latestOnSaveScroll(index, offset, anchorKey)
        onOpenGamelet(gameletId)
    }

    LaunchedEffect(gridState) {
        snapshotFlow {
            val visible = gridState.layoutInfo.visibleItemsInfo
            if (visible.isEmpty()) {
                null
            } else {
                val index = gridState.firstVisibleItemIndex
                val offset = gridState.firstVisibleItemScrollOffset
                val key = if (index == 0 && offset == 0) null else visible.first().key as? String
                Triple(index, offset, key)
            }
        }
            .distinctUntilChanged()
            .collect { snapshot ->
                if (snapshot != null) {
                    latestOnSaveScroll(snapshot.first, snapshot.second, snapshot.third)
                }
            }
    }

    var lastHandledFilter by remember { mutableStateOf(selectedFilter) }
    LaunchedEffect(selectedFilter) {
        if (selectedFilter != lastHandledFilter) {
            lastHandledFilter = selectedFilter
            gridState.scrollToItem(0)
            latestOnSaveScroll(0, 0, null)
        }
    }
    LaunchedEffect(recentGamelets.isNotEmpty()) {
        if (
            selectedFilter == HubFilter.All &&
            recentGamelets.isNotEmpty() &&
            initialScrollAnchorKey == null &&
            gridState.firstVisibleItemIndex <= 1 &&
            gridState.firstVisibleItemScrollOffset == 0
        ) {
            gridState.scrollToItem(0)
        }
    }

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
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StudioHubHeader(onOpenSettings = onOpenSettings)

            HubFilterBar(
                selectedFilter = selectedFilter,
                onSelectFilter = onSelectFilter,
            )

            // Adaptive grid gives 4 roomy columns on 1280x800 and 3 spacious columns on 1024x600
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 260.dp),
                state = gridState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("gamelet_hub_grid"),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 18.dp),
            ) {
                when (selectedFilter) {
                    HubFilter.All -> {
                        if (recentGamelets.isNotEmpty()) {
                            item(
                                key = "hub_recent_strip_section",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                RecentGameletsStrip(
                                    recentGamelets = recentGamelets,
                                    onOpenGamelet = openGameletWithScroll,
                                )
                            }
                        }

                        sections.forEach { section ->
                            item(
                                key = "section_${section.category.id}",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                HubSectionHeader(
                                    icon = categoryIcon(section.category),
                                    title = stringResource(section.category.labelRes),
                                    accentColor = section.category.accentColor,
                                    contentColor = section.category.contentColor,
                                    softTintColor = section.category.softTintColor,
                                    testTag = "hub_section_${section.category.id}",
                                )
                            }
                            items(
                                items = section.gamelets,
                                key = { it.id },
                            ) { gamelet ->
                                GameletHubCard(
                                    gamelet = gamelet,
                                    isFavorite = gamelet.id in favoriteIds,
                                    onOpen = { openGameletWithScroll(gamelet.id) },
                                    onToggleFavorite = { onToggleFavorite(gamelet.id) },
                                )
                            }
                        }
                    }

                    HubFilter.Favorites -> {
                        if (filteredGamelets.isEmpty()) {
                            item(
                                key = "hub_empty_favorites",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                HubEmptyStateCard(
                                    icon = Icons.Rounded.Star,
                                    iconBg = ToySun,
                                    iconTint = InkNavy,
                                    title = stringResource(R.string.hub_empty_favorites_title),
                                    hint = stringResource(R.string.hub_empty_favorites_hint),
                                    testTag = "hub_empty_favorites",
                                )
                            }
                        } else {
                            items(
                                items = filteredGamelets,
                                key = { it.id },
                            ) { gamelet ->
                                GameletHubCard(
                                    gamelet = gamelet,
                                    isFavorite = gamelet.id in favoriteIds,
                                    onOpen = { openGameletWithScroll(gamelet.id) },
                                    onToggleFavorite = { onToggleFavorite(gamelet.id) },
                                )
                            }
                        }
                    }

                    HubFilter.Recent -> {
                        if (filteredGamelets.isEmpty()) {
                            item(
                                key = "hub_empty_recent",
                                span = { GridItemSpan(maxLineSpan) },
                            ) {
                                HubEmptyStateCard(
                                    icon = Icons.Rounded.History,
                                    iconBg = ToyTangerine,
                                    iconTint = PaperWhite,
                                    title = stringResource(R.string.hub_empty_recent_title),
                                    hint = stringResource(R.string.hub_empty_recent_hint),
                                    testTag = "hub_empty_recent",
                                )
                            }
                        } else {
                            items(
                                items = filteredGamelets,
                                key = { it.id },
                            ) { gamelet ->
                                GameletHubCard(
                                    gamelet = gamelet,
                                    isFavorite = gamelet.id in favoriteIds,
                                    onOpen = { openGameletWithScroll(gamelet.id) },
                                    onToggleFavorite = { onToggleFavorite(gamelet.id) },
                                )
                            }
                        }
                    }

                    is HubFilter.Category -> {
                        items(
                            items = filteredGamelets,
                            key = { it.id },
                        ) { gamelet ->
                            GameletHubCard(
                                gamelet = gamelet,
                                isFavorite = gamelet.id in favoriteIds,
                                onOpen = { openGameletWithScroll(gamelet.id) },
                                onToggleFavorite = { onToggleFavorite(gamelet.id) },
                            )
                        }
                    }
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
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f),
        ) {
            Surface(
                shape = CircleShape,
                color = WarmSandSurface,
                border = BorderStroke(3.dp, ToySun),
                shadowElevation = 4.dp,
                modifier = Modifier.size(56.dp),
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

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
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
private fun HubFilterBar(
    selectedFilter: HubFilter,
    onSelectFilter: (HubFilter) -> Unit,
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .testTag("hub_filter_bar"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
    ) {
        item(key = "filter_all") {
            HubFilterChip(
                label = stringResource(R.string.hub_filter_all),
                icon = Icons.Rounded.GridView,
                isSelected = selectedFilter == HubFilter.All,
                selectedBg = InkNavy,
                selectedShadow = ToyCharcoalDeep,
                selectedContent = PaperWhite,
                unselectedIconTint = InkNavy,
                testTag = "hub_filter_all",
                onClick = { onSelectFilter(HubFilter.All) },
            )
        }
        item(key = "filter_favorites") {
            HubFilterChip(
                label = stringResource(R.string.hub_filter_favorites),
                icon = Icons.Rounded.Star,
                isSelected = selectedFilter == HubFilter.Favorites,
                selectedBg = ToySun,
                selectedShadow = ToySunDeep,
                selectedContent = InkNavy,
                unselectedIconTint = FavoritesChipIconInk,
                testTag = "hub_filter_favorites",
                onClick = { onSelectFilter(HubFilter.Favorites) },
            )
        }
        item(key = "filter_recent") {
            HubFilterChip(
                label = stringResource(R.string.hub_filter_recent),
                icon = Icons.Rounded.History,
                isSelected = selectedFilter == HubFilter.Recent,
                selectedBg = ToyTangerine,
                selectedShadow = ToyTangerineDeep,
                selectedContent = PaperWhite,
                unselectedIconTint = ToyTangerine,
                testTag = "hub_filter_recent",
                onClick = { onSelectFilter(HubFilter.Recent) },
            )
        }
        items(
            items = GameletCategory.entries,
            key = { "filter_${it.id}" },
        ) { category ->
            HubFilterChip(
                label = stringResource(category.labelRes),
                icon = categoryIcon(category),
                isSelected = selectedFilter == HubFilter.Category(category),
                selectedBg = category.accentColor,
                selectedShadow = category.accentShadowColor,
                selectedContent = category.contentColor,
                unselectedIconTint = category.accentColor,
                testTag = "hub_filter_category_${category.id}",
                onClick = { onSelectFilter(HubFilter.Category(category)) },
            )
        }
    }
}

@Composable
private fun HubFilterChip(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    selectedBg: Color,
    selectedShadow: Color,
    selectedContent: Color,
    unselectedIconTint: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val depth = 4.dp
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed) 2.5.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "hubChipPress",
    )

    val shape = RoundedCornerShape(24.dp)
    val bg = if (isSelected) selectedBg else PaperWhite
    val shadow = if (isSelected) selectedShadow else SoftBorder
    val textColor = if (isSelected) selectedContent else InkNavy
    val iconTint = if (isSelected) selectedContent else unselectedIconTint
    val borderColor = if (isSelected) InkNavy else SoftBorder

    Box(
        modifier = Modifier.heightIn(min = 52.dp),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = depth)
                .clip(shape)
                .background(shadow),
        )
        Surface(
            shape = shape,
            color = bg,
            border = BorderStroke(if (isSelected) 2.dp else 1.5.dp, borderColor),
            modifier = Modifier
                .padding(bottom = depth)
                .offset(y = pressOffset)
                .heightIn(min = 48.dp)
                .clip(shape)
                .testTag(testTag)
                .selectable(
                    selected = isSelected,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick,
                ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HubSectionHeader(
    icon: ImageVector,
    title: String,
    accentColor: Color,
    contentColor: Color,
    softTintColor: Color,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = accentColor,
            border = BorderStroke(2.dp, InkNavy),
            modifier = Modifier.size(34.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = InkNavy,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(softTintColor),
        )
    }
}

@Composable
private fun RecentGameletsStrip(
    recentGamelets: List<GameletDefinition>,
    onOpenGamelet: (gameletId: String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HubSectionHeader(
            icon = Icons.Rounded.History,
            title = stringResource(R.string.hub_section_recent),
            accentColor = ToyTangerine,
            contentColor = PaperWhite,
            softTintColor = ToyCoralSoft,
            testTag = "hub_section_recent",
        )
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hub_recent_strip"),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                items = recentGamelets,
                key = { "recent_${it.id}" },
            ) { gamelet ->
                ToyBlockCard(
                    backgroundColor = gamelet.primaryColor,
                    shadowColor = gamelet.shadowColor,
                    onClick = { onOpenGamelet(gamelet.id) },
                    cornerRadius = 22.dp,
                    depth = 5.dp,
                    testTag = "hub_recent_card_${gamelet.id}",
                    modifier = Modifier
                        .width(214.dp)
                        .height(74.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PaperWhite.copy(alpha = 0.96f),
                            border = BorderStroke(2.dp, Color.White),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                gamelet.badgeContent(Modifier.fillMaxSize())
                            }
                        }
                        Text(
                            text = stringResource(gamelet.titleRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = gamelet.contentColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubEmptyStateCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    hint: String,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = PaperWhite,
        border = BorderStroke(3.dp, SoftBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = iconBg,
                border = BorderStroke(3.dp, InkNavy),
                modifier = Modifier.size(84.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(46.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = InkNavy,
                textAlign = TextAlign.Center,
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyLarge,
                color = InkNavyMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun GameletHubCard(
    gamelet: GameletDefinition,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val gameletTitle = stringResource(gamelet.titleRes)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(158.dp),
    ) {
        ToyBlockCard(
            backgroundColor = gamelet.primaryColor,
            shadowColor = gamelet.shadowColor,
            onClick = onOpen,
            cornerRadius = 26.dp,
            depth = 7.dp,
            testTag = "gamelet_card_${gamelet.id}",
            modifier = Modifier.fillMaxSize(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Illustrated emblem container
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PaperWhite.copy(alpha = 0.94f),
                    border = BorderStroke(2.5.dp, Color.White),
                    modifier = Modifier.size(80.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        gamelet.badgeContent(Modifier.fillMaxSize())
                    }
                }

                // Title clears the 48dp top-end star touch target with 6dp spare margin
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = gameletTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = gamelet.contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 42.dp),
                    )
                    Text(
                        text = stringResource(gamelet.subtitleRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = gamelet.contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        // Flush top-end sibling star toggle closes outer corner tap leak completely
        FavoriteStarButton(
            gameletTitle = gameletTitle,
            isFavorite = isFavorite,
            testTag = "gamelet_favorite_${gamelet.id}",
            onToggle = onToggleFavorite,
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

@Composable
private fun FavoriteStarButton(
    gameletTitle: String,
    isFavorite: Boolean,
    testTag: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(
        if (isFavorite) R.string.hub_favorite_remove_description else R.string.hub_favorite_add_description,
        gameletTitle,
    )
    val scale = remember { Animatable(1f) }
    val sparkleProgress = remember { Animatable(1f) }
    var previousFavorite by remember { mutableStateOf(isFavorite) }

    LaunchedEffect(isFavorite) {
        if (isFavorite != previousFavorite) {
            previousFavorite = isFavorite
            if (isFavorite) {
                launch {
                    scale.snapTo(1.24f)
                    scale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )
                }
                launch {
                    sparkleProgress.snapTo(0f)
                    sparkleProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 440, easing = FastOutSlowInEasing),
                    )
                }
            } else {
                sparkleProgress.snapTo(1f)
                scale.snapTo(0.86f)
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .testTag(testTag)
            .semantics {
                contentDescription = description
                selected = isFavorite
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = description,
                onClick = onToggle,
            ),
    ) {
        if (sparkleProgress.value < 0.99f && isFavorite) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { clip = false },
            ) {
                val t = sparkleProgress.value
                val cx = size.width / 2f
                val cy = size.height / 2f
                val dist = 20.dp.toPx() + 14.dp.toPx() * t
                val dotColors = listOf(ToySun, ToyCoral, ToySky)
                for (i in 0 until 6) {
                    val angle = i * PI / 3.0
                    val x = cx + (cos(angle) * dist).toFloat()
                    val y = cy + (sin(angle) * dist).toFloat()
                    drawCircle(
                        color = dotColors[i % dotColors.size].copy(alpha = 1f - t),
                        radius = 3.2.dp.toPx() * (1f - t * 0.4f),
                        center = Offset(x, y),
                    )
                }
            }
        }

        // High-contrast state flip: InkNavy badge + bright ToySun star vs hollow white badge
        Surface(
            shape = CircleShape,
            color = if (isFavorite) InkNavy else PaperWhite,
            border = BorderStroke(2.dp, if (isFavorite) PaperWhite else InkNavy),
            shadowElevation = 2.dp,
            modifier = Modifier
                .size(36.dp)
                .scale(scale.value),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outerR = size.minDimension * 0.47f
                val innerR = outerR * 0.47f
                val path = Path()
                for (i in 0 until 10) {
                    val angle = -PI / 2.0 + i * PI / 5.0
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = cx + (cos(angle) * r).toFloat()
                    val y = cy + (sin(angle) * r).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                if (isFavorite) {
                    drawPath(path, ToySun)
                }
                drawPath(
                    path,
                    if (isFavorite) ToySunDeep else InkNavyMuted,
                    style = Stroke(
                        width = if (isFavorite) 1.6.dp.toPx() else 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

private fun categoryIcon(category: GameletCategory): ImageVector = when (category) {
    GameletCategory.ART -> Icons.Rounded.Palette
    GameletCategory.LEARN -> Icons.Rounded.School
    GameletCategory.MUSIC_SENSORY -> Icons.Rounded.MusicNote
    GameletCategory.PLAY_SURPRISE -> Icons.Rounded.Toys
}
