package com.zacksimpson.emojis

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Grid is the app's main/default content — not a "Home tab" among equals. */
enum class EmojiMode { Grid, Search, Recents, Categories, Settings }

private const val COPIED_RESET_DELAY_MS = 2000L

class EmojiToolViewModel(private val recentsStore: RecentsStore) : LightViewModel<Unit>() {
    private val _mode = MutableStateFlow(EmojiMode.Grid)
    val mode: StateFlow<EmojiMode> = _mode.asStateFlow()

    private val _copied = MutableStateFlow(false)
    val copied: StateFlow<Boolean> = _copied.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val gridState = LazyGridState()
    val rowState = LazyListState()

    val sortMode: StateFlow<SortMode> = recentsStore.sortMode
    val showMostUsedPreview: StateFlow<Boolean> = recentsStore.showMostUsedPreview
    val horizontalLayout: StateFlow<Boolean> = recentsStore.horizontalLayout

    // Both are snapshots, not live views of RecentsStore — refreshed only when arriving at that
    // screen (including cold start for the Grid's preview), not on every tap while already
    // sitting there. Otherwise tapping an emoji on the Recents tab would shift it (now most
    // recent) out from under the next tap.
    private val _mostUsedPreview = MutableStateFlow<List<String>>(emptyList())
    val mostUsedPreview: StateFlow<List<String>> = _mostUsedPreview.asStateFlow()

    private val _recentsSnapshot = MutableStateFlow<List<String>>(emptyList())
    val recentsSnapshot: StateFlow<List<String>> = _recentsSnapshot.asStateFlow()

    init {
        viewModelScope.launch {
            recentsStore.awaitLoaded()
            _mostUsedPreview.value = recentsStore.mostUsedPreview.value
        }
    }

    fun showSearchResults(query: String) {
        if (query.isBlank()) {
            closeToGrid()
            return
        }
        _searchQuery.value = query
        _mode.value = EmojiMode.Search
    }

    fun openRecents() {
        _recentsSnapshot.value = recentsStore.recents.value
        _mode.value = EmojiMode.Recents
    }

    fun openCategories() {
        _mode.value = EmojiMode.Categories
    }

    // backing out of the list keeps your place, unlike closeToGrid
    fun closeCategories() {
        _mode.value = EmojiMode.Grid
    }

    // topOffsetPx drops the header below where the selection tray sits
    fun jumpToCategory(category: Int, topOffsetPx: Int) {
        val mostUsedCount = if (showMostUsedPreview.value) _mostUsedPreview.value.size else 0
        gridState.requestScrollToItem(verticalCategoryPosition(category, mostUsedCount), -topOffsetPx)
        rowState.requestScrollToItem(horizontalCategoryPosition(category, mostUsedCount))
        _mode.value = EmojiMode.Grid
    }

    fun openSettings() {
        _mode.value = EmojiMode.Settings
    }

    fun closeToGrid() {
        gridState.requestScrollToItem(0)
        rowState.requestScrollToItem(0)
        _mostUsedPreview.value = recentsStore.mostUsedPreview.value
        _mode.value = EmojiMode.Grid
    }

    fun selectEmoji(emoji: String) {
        SelectionStore.addEmoji(emoji)
        recentsStore.track(emoji)
    }

    fun clearSelection() {
        SelectionStore.clear()
    }

    fun resetRecents() {
        recentsStore.reset()
    }

    fun setSortMode(mode: SortMode) {
        recentsStore.setSortMode(mode)
    }

    fun setShowMostUsedPreview(value: Boolean) {
        recentsStore.setShowMostUsedPreview(value)
    }

    fun setHorizontalLayout(value: Boolean) {
        recentsStore.setHorizontalLayout(value)
    }

    fun copySelection() {
        if (SelectionStore.selected.value.isEmpty()) return
        // TODO(clipboard): the Light SDK has no clipboard API yet (no LightServiceMethod, and
        // getSystemService()/Context access are blocked by the plugin's lint rules). Light's
        // internal team is already working on it — wire the real call in here once it ships,
        // following the shape of LightServiceMethod.SetRingtone.
        _copied.value = true
        viewModelScope.launch {
            delay(COPIED_RESET_DELAY_MS)
            _copied.value = false
        }
    }
}
