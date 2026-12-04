package com.zacksimpson.emojis

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thelightphone.sdk.LightVibrator
import com.thelightphone.sdk.ui.LocalHapticsEnabled
import com.thelightphone.sdk.ui.designVerticalPxToSp

// LocalContext is blocked in tool code, so the screen provides the vibrator
val LocalLightVibrator = staticCompositionLocalOf<LightVibrator?> { null }

private const val EMOJI_FONT_SIZE_PX = 34f

private const val PRESSED_SCALE = 1.25f

@Composable
fun rememberEmojiCellSize(columns: Int, horizontalPadding: Dp): Dp {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    return (screenWidthDp - horizontalPadding * 2) / columns
}

// fixed size because aspectRatio caused scroll jank on the phone. raw pointerInput because
// clickable delays the press in scrollable lists, so fast taps never animated
@Composable
fun EmojiCell(
    emoji: String,
    cellSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isPressed by remember { mutableStateOf(false) }
    val currentOnClick = rememberUpdatedState(onClick)
    val vibrator = LocalLightVibrator.current
    val hapticsEnabled = rememberUpdatedState(LocalHapticsEnabled.current)

    Box(
        modifier = modifier
            .size(cellSize)
            .pointerInput(emoji) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (hapticsEnabled.value) vibrator?.click()
                    isPressed = true
                    val up = waitForUpOrCancellation()
                    isPressed = false
                    if (up != null) currentOnClick.value()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = emoji,
            style = TextStyle(fontSize = EMOJI_FONT_SIZE_PX.designVerticalPxToSp()),
            modifier = Modifier.graphicsLayer {
                val scale = if (isPressed) PRESSED_SCALE else 1f
                scaleX = scale
                scaleY = scale
            },
        )
    }
}
