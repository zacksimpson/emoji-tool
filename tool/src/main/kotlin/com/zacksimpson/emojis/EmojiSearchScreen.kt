package com.zacksimpson.emojis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.designVerticalPxToDp
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

private const val QUERY_UNDERLINE_THICKNESS_PX = 3f

private const val COLUMNS = 6
private const val HORIZONTAL_PADDING_GRID_UNITS = 1f

@Composable
fun EmojiSearchContent(
    query: String,
    onBack: () -> Unit,
    onEditQuery: () -> Unit,
    onEmojiTap: (String) -> Unit,
) {
    val results = remember(query) { searchEmoji(query) }

    Column(modifier = Modifier.fillMaxSize()) {
        LightTopBar(
            leftButton = LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = onBack),
            center = LightTopBarCenter.Text("Search"),
            modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp()),
        )

        QueryDisplay(query = query, onClick = onEditQuery)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (results.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LightText(text = "No results", variant = LightTextVariant.Copy, align = TextAlign.Center)
                }
            } else {
                SearchResultsGrid(results = results, onEmojiTap = onEmojiTap)
            }
        }
    }
}

@Composable
private fun QueryDisplay(query: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable(onClick = onClick)
            .padding(horizontal = 1f.gridUnitsAsDp(), vertical = 0.25f.gridUnitsAsDp()),
    ) {
        LightText(
            text = query,
            variant = LightTextVariant.Heading,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(0.5f.gridUnitsAsDp()))
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(QUERY_UNDERLINE_THICKNESS_PX.designVerticalPxToDp())
                .background(LightThemeTokens.colors.content),
        )
    }
}

@Composable
private fun SearchResultsGrid(
    results: List<EmojiEntry>,
    onEmojiTap: (String) -> Unit,
) {
    val horizontalPadding = HORIZONTAL_PADDING_GRID_UNITS.gridUnitsAsDp()
    val cellSize = rememberEmojiCellSize(COLUMNS, horizontalPadding)

    LazyVerticalGrid(
        columns = GridCells.Fixed(COLUMNS),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = horizontalPadding),
    ) {
        items(results, key = { it.emoji }) { entry ->
            EmojiCell(emoji = entry.emoji, cellSize = cellSize, onClick = { onEmojiTap(entry.emoji) })
        }
    }
}
