package app.orchard.tv.ui.home

import android.view.KeyEvent as NativeKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.orchard.tv.R
import app.orchard.tv.settings.AerialSettings
import app.orchard.tv.settings.MathChallenge
import app.orchard.tv.ui.components.Pressable
import app.orchard.tv.ui.components.consumeTaps
import app.orchard.tv.ui.components.dismissOnTap
import app.orchard.tv.ui.components.liquidGlass
import app.orchard.tv.ui.components.smoothBackground
import app.orchard.tv.ui.components.smoothBorder
import app.orchard.tv.ui.theme.Glyph
import app.orchard.tv.ui.theme.GlyphIcon
import app.orchard.tv.ui.theme.Motion
import app.orchard.tv.ui.theme.Palette
import app.orchard.tv.ui.theme.Type

/** [Verify] checks the multiplication answer without unlocking the rest for a while (Kids mode: leaving it, more time). */
enum class PinMode { Unlock, Verify, Create }

/**
 * Parental verification via a two-digit by one-digit multiplication challenge, answered with the
 * remote's number keys or the on-screen numeric keypad. Replaces the fixed PIN completely.
 */
@Composable
fun PinPad(visible: Boolean, mode: PinMode?, onDone: () -> Unit, onCancel: () -> Unit) {
    BackHandler(enabled = visible, onBack = onCancel)
    // The mode is gone once the overlay changes; keep the last one while the panel fades out.
    var shown by remember { mutableStateOf(mode) }
    if (mode != null) shown = mode
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200, easing = Motion.EaseOut)) + scaleIn(tween(300, easing = Motion.Drawer), initialScale = 0.94f),
        exit = fadeOut(tween(150, easing = Motion.EaseOut)) + scaleOut(tween(150, easing = Motion.EaseOut), targetScale = 0.97f),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Each opening generates a fresh challenge: the panel leaves composition while hidden.
        shown?.let { PinPanel(it, onDone, onCancel) }
    }
}

@Composable
private fun PinPanel(mode: PinMode, onDone: () -> Unit, onCancel: () -> Unit) {
    var challenge by remember { mutableStateOf(MathChallenge.next()) }
    var entered by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    val one = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { one.requestFocus() }
    }

    fun complete(answer: String) {
        if (challenge.matches(answer)) {
            when (mode) {
                PinMode.Unlock -> {
                    AerialSettings.markUnlocked()
                    onDone()
                }
                PinMode.Verify -> onDone()
                PinMode.Create -> {
                    AerialSettings.setParentalLock(true)
                    onDone()
                }
            }
        } else {
            error = R.string.pin_wrong
            challenge = MathChallenge.next(previous = challenge)
        }
        entered = ""
    }

    fun type(digit: Char) {
        val targetLen = challenge.answerText.length
        if (entered.length >= targetLen) return
        error = null
        entered += digit
        if (entered.length == targetLen) complete(entered)
    }

    fun erase() {
        if (entered.isNotEmpty()) entered = entered.dropLast(1)
    }

    val title = if (mode == PinMode.Create) R.string.pin_create else R.string.pin_enter
    val hint = if (mode == PinMode.Create) R.string.pin_create_hint else R.string.pin_enter_hint

    Box(
        Modifier
            .fillMaxSize()
            .dismissOnTap(onCancel)
            .background(Color.Black.copy(alpha = 0.45f))
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (val code = e.nativeKeyEvent.keyCode) {
                    in NativeKeyEvent.KEYCODE_0..NativeKeyEvent.KEYCODE_9 -> {
                        type('0' + (code - NativeKeyEvent.KEYCODE_0))
                        true
                    }
                    in NativeKeyEvent.KEYCODE_NUMPAD_0..NativeKeyEvent.KEYCODE_NUMPAD_9 -> {
                        type('0' + (code - NativeKeyEvent.KEYCODE_NUMPAD_0))
                        true
                    }
                    NativeKeyEvent.KEYCODE_DEL -> {
                        erase()
                        true
                    }
                    else -> false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .consumeTaps()
                // The arrows stay among the keys: what lies under the panel can be focused too, and
                // was nearer than 8 for 5, 7 and 9, so focus went out of sight and a second press
                // was needed (Hisense E7Q, Android 14, leaving Kids mode, issue #1766).
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup()
                .liquidGlass(28.dp)
                .padding(horizontal = 36.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(stringResource(title), style = Type.Title)
            Spacer(Modifier.height(4.dp))
            BasicText(
                stringResource(error ?: hint),
                style = Type.Caption.copy(
                    color = if (error != null) Palette.Red else Palette.SecondaryLabel,
                    textAlign = TextAlign.Center,
                ),
                modifier = Modifier.widthIn(max = 340.dp),
            )
            Spacer(Modifier.height(14.dp))
            BasicText(challenge.expression, style = Type.LargeTitle)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val targetLen = challenge.answerText.length
                repeat(targetLen) { i ->
                    val digit = entered.getOrNull(i)
                    val active = i == entered.length
                    Box(
                        Modifier
                            .size(44.dp, 44.dp)
                            .smoothBackground(if (digit != null) Palette.FillStrong else Palette.Fill, 10.dp)
                            .smoothBorder(
                                1.5.dp,
                                when {
                                    error != null -> Palette.Red.copy(alpha = 0.8f)
                                    active -> Palette.Label.copy(alpha = 0.85f)
                                    else -> Palette.Hairline
                                },
                                10.dp,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (digit != null) BasicText(digit.toString(), style = Type.Title)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            val keys = listOf("123", "456", "789", " 0<")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                keys.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { key ->
                            when (key) {
                                ' ' -> Spacer(Modifier.size(64.dp, 48.dp))
                                '<' -> PinKey(onClick = ::erase, label = stringResource(R.string.a11y_delete)) { fg ->
                                    GlyphIcon(Glyph.ChevronLeft, fg, 18.dp)
                                }
                                else -> PinKey(onClick = { type(key) }, focusRequester = if (key == '1') one else null) { fg ->
                                    BasicText(key.toString(), style = Type.Title.copy(color = fg))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKey(onClick: () -> Unit, focusRequester: FocusRequester? = null, width: Dp = 64.dp, label: String? = null, content: @Composable (Color) -> Unit) {
    Pressable(onClick = onClick, focusRequester = focusRequester, focusedScale = 1.08f, label = label) { state ->
        val bg by animateColorAsState(if (state.focused) Palette.Focus else Palette.Fill, tween(140, easing = Motion.EaseOut), label = "pin-key")
        Box(Modifier.size(width, 48.dp).smoothBackground({ bg }, 12.dp), contentAlignment = Alignment.Center) {
            content(if (state.focused) Palette.OnFocus else Palette.Label)
        }
    }
}
