package com.zacksimpson.emojis

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.textentry.LightTextEditResult
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightSurfaceScheme
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.designVerticalPxToDp
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable
import kotlinx.coroutines.launch

private const val HEADER_HEIGHT_GRID_UNITS = 3f
private const val HEADER_HORIZONTAL_PADDING_GRID_UNITS = 1f
private const val SELECTION_UNDERLINE_THICKNESS_PX = 4f
// wider than the grid padding so the line ends with the outer emojis, not their cells
private const val SELECTION_HORIZONTAL_PADDING_GRID_UNITS = 2f
private const val CATEGORY_JUMP_OFFSET_GRID_UNITS = 3f

@InitialScreen
class EmojiToolScreen(private val sealedActivity: SealedLightActivity) :
    LightScreen<Unit, EmojiToolViewModel>(sealedActivity) {

    override val viewModelClass: Class<EmojiToolViewModel>
        get() = EmojiToolViewModel::class.java

    override fun createViewModel(): EmojiToolViewModel =
        EmojiToolViewModel(RecentsStore.getInstance { lightContext.dataStore })

    private fun editSearchQuery(query: String) {
        editText(
            title = "Search",
            text = query,
            singleLine = true,
            autoCapitalize = false,
            submitLabel = "DONE",
        ) { result ->
            if (result is LightTextEditResult.Submitted) viewModel.showSearchResults(result.text)
        }
    }

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val mode by viewModel.mode.collectAsState()
        val selected by SelectionStore.selected.collectAsState()
        val copied by viewModel.copied.collectAsState()
        val recentsSnapshot by viewModel.recentsSnapshot.collectAsState()
        val mostUsedPreview by viewModel.mostUsedPreview.collectAsState()
        val showMostUsedPreview by viewModel.showMostUsedPreview.collectAsState()
        val horizontalLayout by viewModel.horizontalLayout.collectAsState()
        val searchQuery by viewModel.searchQuery.collectAsState()
        val clipboard = LocalClipboard.current
        val scope = rememberCoroutineScope()
        // android clipboard until the SDK has its own
        val copySelection: () -> Unit = {
            val text = SelectionStore.selected.value.joinToString("")
            if (text.isNotEmpty()) {
                scope.launch {
                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("emoji", text)))
                    viewModel.showCopied()
                }
            }
        }
        val jumpOffsetPx = with(LocalDensity.current) {
            CATEGORY_JUMP_OFFSET_GRID_UNITS.gridUnitsAsDp().roundToPx()
        }

        CompositionLocalProvider(LocalLightVibrator provides sealedActivity.vibrator) {
            LightTheme(colors = themeColors) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LightThemeTokens.colors.background),
                ) {
                    when (mode) {
                        EmojiMode.Grid -> GridModeContent(
                            selected = selected,
                            copied = copied,
                            showMostUsedPreview = showMostUsedPreview,
                            mostUsedPreview = mostUsedPreview,
                            horizontalLayout = horizontalLayout,
                            columnState = viewModel.columnState,
                            rowState = viewModel.rowState,
                            onCopy = copySelection,
                            onClear = viewModel::clearSelection,
                            onEmojiTap = viewModel::selectEmoji,
                            onOpenRecents = viewModel::openRecents,
                            onOpenCategories = viewModel::openCategories,
                            onOpenSearch = { editSearchQuery("") },
                            onOpenSettings = viewModel::openSettings,
                        )

                        EmojiMode.Search -> EmojiSearchContent(
                            query = searchQuery,
                            onBack = viewModel::closeToGrid,
                            onEditQuery = { editSearchQuery(searchQuery) },
                            onEmojiTap = viewModel::selectEmoji,
                        )

                        EmojiMode.Recents -> RecentsModeContent(
                            selected = selected,
                            copied = copied,
                            recents = recentsSnapshot,
                            horizontalLayout = horizontalLayout,
                            onCopy = copySelection,
                            onClear = viewModel::clearSelection,
                            onEmojiTap = viewModel::selectEmoji,
                            onBack = viewModel::closeToGrid,
                        )

                        EmojiMode.Categories -> CategoryListContent(
                            onBack = viewModel::closeCategories,
                            onCategoryTap = { viewModel.jumpToCategory(it, jumpOffsetPx) },
                        )

                        EmojiMode.Settings -> SettingsModeContent(
                            showMostUsedPreview = showMostUsedPreview,
                            onShowMostUsedPreviewChange = viewModel::setShowMostUsedPreview,
                            horizontalLayout = horizontalLayout,
                            onHorizontalLayoutChange = viewModel::setHorizontalLayout,
                            onBack = viewModel::closeToGrid,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GridModeContent(
    selected: List<String>,
    copied: Boolean,
    showMostUsedPreview: Boolean,
    mostUsedPreview: List<String>,
    horizontalLayout: Boolean,
    columnState: LazyListState,
    rowState: LazyListState,
    onCopy: () -> Unit,
    onClear: () -> Unit,
    onEmojiTap: (String) -> Unit,
    onOpenRecents: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmojiHeaderBar(
                leftLabel = if (copied) "COPIED" else "COPY",
                onLeftClick = onCopy,
                rightLabel = "CLEAR",
                onRightClick = onClear,
            )

            EmojiGrid(
                onEmojiTap = onEmojiTap,
                showMostUsedPreview = showMostUsedPreview,
                mostUsedPreview = mostUsedPreview,
                horizontalLayout = horizontalLayout,
                columnState = columnState,
                rowState = rowState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )

            LightBottomBar(
                items = listOf(
                    LightBarButton.Icon(
                        painter = recentsIconPainter(),
                        onClick = onOpenRecents,
                        contentDescription = "Recents",
                    ),
                    LightBarButton.LightIcon(icon = LightIcons.LIST, onClick = onOpenCategories),
                    LightBarButton.LightIcon(icon = LightIcons.SEARCH, onClick = onOpenSearch),
                    LightBarButton.LightIcon(icon = LightIcons.SETTINGS, onClick = onOpenSettings),
                ),
            )
        }

        // the vertical layout has narrower columns to make room for its scroll bar
        SelectionTray(selected, narrowColumns = !horizontalLayout)
    }
}

/**
 * LightBarButton.Icon (custom icons) renders via a plain Image, not the tint-aware LightIcon
 * composable, so — matching how the SDK's own built-in icons ship white/black pairs — we supply
 * a pre-colored drawable per theme rather than relying on runtime tinting.
 */
@Composable
private fun recentsIconPainter() = painterResource(
    if (LightThemeTokens.surfaceScheme == LightSurfaceScheme.Dark) {
        R.drawable.ic_recents_white
    } else {
        R.drawable.ic_recents_black
    },
)

private const val RECENTS_COLUMNS = 6

@Composable
private fun RecentsModeContent(
    selected: List<String>,
    copied: Boolean,
    recents: List<String>,
    horizontalLayout: Boolean,
    onCopy: () -> Unit,
    onClear: () -> Unit,
    onEmojiTap: (String) -> Unit,
    onBack: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmojiHeaderBar(
                leftLabel = if (copied) "COPIED" else "COPY",
                onLeftClick = onCopy,
                rightLabel = "CLEAR",
                onRightClick = onClear,
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (recents.isEmpty()) {
                    PlaceholderContent("Tap emoji to build your Recents list.")
                } else {
                    RecentsGrid(recents, horizontalLayout, onEmojiTap)
                }
            }

            LightBottomBar(
                items = listOf(
                    LightBarButton.LightIcon(icon = LightIcons.CLOSE, onClick = onBack),
                ),
            )
        }

        SelectionTray(selected, narrowColumns = !horizontalLayout)
    }
}

// laid out like the main grid so nothing shifts when switching between them
@Composable
private fun RecentsGrid(
    recents: List<String>,
    horizontalLayout: Boolean,
    onEmojiTap: (String) -> Unit,
) {
    val startPadding = PADDING_GRID_UNITS.gridUnitsAsDp()
    val endPadding = if (horizontalLayout) {
        startPadding
    } else {
        SCROLL_BAR_SPACE_GRID_UNITS.gridUnitsAsDp()
    }
    val cellSize = rememberEmojiCellSize(RECENTS_COLUMNS, (startPadding + endPadding) / 2)

    LazyVerticalGrid(
        columns = GridCells.Fixed(RECENTS_COLUMNS),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = startPadding, end = endPadding),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            if (horizontalLayout) {
                Box(
                    modifier = Modifier
                        .padding(top = startPadding)
                        .height(HORIZONTAL_HEADER_HEIGHT_GRID_UNITS.gridUnitsAsDp()),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    SectionLabel("Recents")
                }
            } else {
                Box(modifier = Modifier.height(cellSize), contentAlignment = Alignment.BottomStart) {
                    SectionLabel("Recents", Modifier.padding(bottom = 0.5f.gridUnitsAsDp()))
                }
            }
        }
        itemsIndexed(recents, key = { index, _ -> index }) { _, emoji ->
            EmojiCell(emoji = emoji, cellSize = cellSize, onClick = { onEmojiTap(emoji) })
        }
    }
}

@Composable
private fun SettingsModeContent(
    showMostUsedPreview: Boolean,
    onShowMostUsedPreviewChange: (Boolean) -> Unit,
    horizontalLayout: Boolean,
    onHorizontalLayoutChange: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            leftButton = LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = onBack),
            center = LightTopBarCenter.Text("Settings"),
            modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp()),
        )
        ToggleSwitch(
            label = "Show Most Used",
            value = showMostUsedPreview,
            onValueChange = onShowMostUsedPreviewChange,
        )
        SelectSettingRow(
            label = "Scroll Direction",
            value = if (horizontalLayout) "Horizontal" else "Vertical",
            onClick = { onHorizontalLayoutChange(!horizontalLayout) },
        )
    }
}

/**
 * Overlaid on top of the screen's Column (positioned just below the header) instead of taking a
 * flow slot inside it — a flow-positioned tray occupies zero height until the first emoji is
 * selected, then suddenly claims space and shifts the whole grid down, misaligning a fast second
 * tap. As an overlay, appearing/disappearing never moves anything underneath it.
 */
@Composable
private fun SelectionTray(selected: List<String>, narrowColumns: Boolean = false) {
    if (selected.isEmpty()) return
    // the background has to stop short of the scroll bar or it paints over it. the line still
    // ends with the last column either way
    val scrollBarSpace = if (narrowColumns) SCROLL_BAR_SPACE_GRID_UNITS else 0f
    val lineEndPadding = if (narrowColumns) 1f else SELECTION_HORIZONTAL_PADDING_GRID_UNITS
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = HEADER_HEIGHT_GRID_UNITS.gridUnitsAsDp(), end = scrollBarSpace.gridUnitsAsDp())
            .background(LightThemeTokens.colors.background)
            .padding(
                start = SELECTION_HORIZONTAL_PADDING_GRID_UNITS.gridUnitsAsDp(),
                end = lineEndPadding.gridUnitsAsDp(),
                top = 0.5f.gridUnitsAsDp(),
                bottom = 0.5f.gridUnitsAsDp(),
            ),
    ) {
        LightText(
            text = selected.joinToString(""),
            variant = LightTextVariant.Subtitle,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        )
        Spacer(modifier = Modifier.height(0.4f.gridUnitsAsDp()))
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(SELECTION_UNDERLINE_THICKNESS_PX.designVerticalPxToDp())
                .background(LightThemeTokens.colors.content),
        )
    }
}

@Composable
private fun PlaceholderContent(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        LightText(
            text = text,
            variant = LightTextVariant.Copy,
            align = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 2f.gridUnitsAsDp()),
        )
    }
}

// LightTopBar locks its buttons to Fine, and COPY/CLEAR need the Button variant
@Composable
private fun EmojiHeaderBar(
    leftLabel: String,
    onLeftClick: () -> Unit,
    rightLabel: String,
    onRightClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(HEADER_HEIGHT_GRID_UNITS.gridUnitsAsDp())
            .padding(horizontal = HEADER_HORIZONTAL_PADDING_GRID_UNITS.gridUnitsAsDp()),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LightText(
            text = leftLabel,
            variant = LightTextVariant.Button,
            modifier = Modifier.lightClickable(onClick = onLeftClick),
        )
        LightText(
            text = rightLabel,
            variant = LightTextVariant.Button,
            modifier = Modifier.lightClickable(onClick = onRightClick),
        )
    }
}
