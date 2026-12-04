package com.zacksimpson.emojis

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// in memory only. lives outside the ViewModel so it survives mode switches
object SelectionStore {
    private val _selected = MutableStateFlow<List<String>>(emptyList())
    val selected: StateFlow<List<String>> = _selected.asStateFlow()

    fun addEmoji(emoji: String) {
        _selected.value = _selected.value + emoji
    }

    fun clear() {
        _selected.value = emptyList()
    }
}
