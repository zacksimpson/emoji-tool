package com.zacksimpson.emojis

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.thelightphone.sdk.ui.LightLazyScrollView
import com.thelightphone.sdk.ui.LightScrollBarPosition
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp

private const val COLUMNS = 6
const val PADDING_GRID_UNITS = 1f
const val HORIZONTAL_HEADER_HEIGHT_GRID_UNITS = 3f
// the full width of the scroll bar track, so it never overlaps the last column
const val SCROLL_BAR_SPACE_GRID_UNITS = 2f
// labels line up with where the emojis are drawn, which is inside their cells
private const val LABEL_INSET_GRID_UNITS = 1f

// these mirror the item order each layout builds below
fun verticalCategoryPosition(category: Int, mostUsedCount: Int): Int {
    val mostUsedItems = if (mostUsedCount > 0) 1 + rowCount(mostUsedCount) else 0
    return mostUsedItems + EMOJI_CATEGORIES.take(category).sumOf { 1 + rowCount(it.emojis.size) }
}

fun horizontalCategoryPosition(category: Int, mostUsedCount: Int): Int =
    if (mostUsedCount > 0) category + 1 else category

private fun rowCount(emojiCount: Int): Int = (emojiCount + COLUMNS - 1) / COLUMNS

@Composable
fun EmojiGrid(
    onEmojiTap: (String) -> Unit,
    showMostUsedPreview: Boolean,
    mostUsedPreview: List<String>,
    horizontalLayout: Boolean,
    columnState: LazyListState,
    rowState: LazyListState,
    modifier: Modifier = Modifier,
) {
    if (horizontalLayout) {
        EmojiGridHorizontal(onEmojiTap, showMostUsedPreview, mostUsedPreview, rowState, modifier)
    } else {
        EmojiGridVertical(onEmojiTap, showMostUsedPreview, mostUsedPreview, columnState, modifier)
    }
}

@Composable
fun SectionLabel(label: String, modifier: Modifier = Modifier) {
    LightText(
        text = label,
        variant = LightTextVariant.Detail,
        maxLines = 1,
        modifier = modifier.padding(start = LABEL_INSET_GRID_UNITS.gridUnitsAsDp()),
    )
}

// a list of rows rather than a grid, since the SDK scroll indicator needs a list with equal
// height items. headers are one cell tall for the same reason
@Composable
private fun EmojiGridVertical(
    onEmojiTap: (String) -> Unit,
    showMostUsedPreview: Boolean,
    mostUsedPreview: List<String>,
    state: LazyListState,
    modifier: Modifier,
) {
    val padding = PADDING_GRID_UNITS.gridUnitsAsDp()
    val endPadding = SCROLL_BAR_SPACE_GRID_UNITS.gridUnitsAsDp()
    val cellSize = rememberEmojiCellSize(COLUMNS, (padding + endPadding) / 2)

    // inside, since outside reserves twice the track width
    LightLazyScrollView(
        modifier = modifier,
        scrollBarPosition = LightScrollBarPosition.Inside,
        listState = state,
        uniformItemHeightGridUnits = cellSize / 1f.gridUnitsAsDp(),
    ) {
        if (showMostUsedPreview && mostUsedPreview.isNotEmpty()) {
            emojiSection("Most Used", mostUsedPreview, cellSize, padding, onEmojiTap)
        }
        EMOJI_CATEGORIES.forEach { category ->
            emojiSection(category.label, category.emojis, cellSize, padding, onEmojiTap)
        }
    }
}

private fun LazyListScope.emojiSection(
    label: String,
    emojis: List<String>,
    cellSize: Dp,
    padding: Dp,
    onEmojiTap: (String) -> Unit,
) {
    item(key = "header-$label") {
        Box(
            modifier = Modifier
                .height(cellSize)
                .padding(start = padding),
            contentAlignment = Alignment.BottomStart,
        ) {
            SectionLabel(label, Modifier.padding(bottom = 0.5f.gridUnitsAsDp()))
        }
    }
    items(count = rowCount(emojis.size), key = { "$label-$it" }) { row ->
        Row(modifier = Modifier.padding(start = padding)) {
            for (index in row * COLUMNS until minOf((row + 1) * COLUMNS, emojis.size)) {
                val emoji = emojis[index]
                EmojiCell(emoji = emoji, cellSize = cellSize, onClick = { onEmojiTap(emoji) })
            }
        }
    }
}

/**
 * UX experiment: same category ordering as the vertical grid, just laid out as columns you swipe
 * through left-to-right instead of rows you scroll up-through. Each category is one LazyRow item
 * — a label row above that category's own block of columns, scrolling normally with the rest of
 * the content (no sticky/pinned behavior). Cell size matches the vertical grid's exactly (same
 * COLUMNS divisor against screen width) so spacing between emoji looks identical either way; the
 * row count is instead whatever fits the container's actual measured height (via
 * BoxWithConstraints), since forcing a fixed row count here — the way COLUMNS does for the
 * vertical grid's fixed screen width — was shrinking cells and eating into that spacing.
 */
@Composable
private fun EmojiGridHorizontal(
    onEmojiTap: (String) -> Unit,
    showMostUsedPreview: Boolean,
    mostUsedPreview: List<String>,
    state: LazyListState,
    modifier: Modifier,
) {
    val padding = PADDING_GRID_UNITS.gridUnitsAsDp()
    val headerHeight = HORIZONTAL_HEADER_HEIGHT_GRID_UNITS.gridUnitsAsDp()
    val cellSize = rememberEmojiCellSize(COLUMNS, padding)

    BoxWithConstraints(modifier = modifier) {
        val availableHeight = maxHeight - padding * 2 - headerHeight
        val rows = (availableHeight / cellSize).toInt().coerceAtLeast(1)

        LazyRow(
            state = state,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = padding, vertical = padding),
        ) {
            if (showMostUsedPreview && mostUsedPreview.isNotEmpty()) {
                item(key = "most-used") {
                    CategoryColumnBlock(
                        label = "Most Used",
                        emojis = mostUsedPreview,
                        cellSize = cellSize,
                        rows = rows,
                        headerHeight = headerHeight,
                        onEmojiTap = onEmojiTap,
                    )
                }
            }
            items(EMOJI_CATEGORIES, key = { it.label }) { category ->
                CategoryColumnBlock(
                    label = category.label,
                    emojis = category.emojis,
                    cellSize = cellSize,
                    rows = rows,
                    headerHeight = headerHeight,
                    onEmojiTap = onEmojiTap,
                )
            }
        }
    }
}

@Composable
private fun CategoryColumnBlock(
    label: String,
    emojis: List<String>,
    cellSize: Dp,
    rows: Int,
    headerHeight: Dp,
    onEmojiTap: (String) -> Unit,
) {
    Column {
        Box(
            modifier = Modifier.height(headerHeight),
            contentAlignment = Alignment.CenterStart,
        ) {
            SectionLabel(label)
        }
        Row {
            emojis.chunked(rows).forEach { columnEmojis ->
                Column {
                    columnEmojis.forEach { emoji ->
                        EmojiCell(emoji = emoji, cellSize = cellSize, onClick = { onEmojiTap(emoji) })
                    }
                }
            }
        }
    }
}
