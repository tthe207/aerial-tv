package app.orchard.tv.ui.home

import android.os.SystemClock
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.orchard.tv.R
import app.orchard.tv.settings.AerialSettings
import app.orchard.tv.settings.PinyinChallenge
import app.orchard.tv.settings.PinyinCheck
import app.orchard.tv.ui.components.Pressable
import app.orchard.tv.ui.components.consumeTaps
import app.orchard.tv.ui.components.dismissOnTap
import app.orchard.tv.ui.components.liquidGlass
import app.orchard.tv.ui.components.smoothBackground
import app.orchard.tv.ui.theme.Motion
import app.orchard.tv.ui.theme.Palette
import app.orchard.tv.ui.theme.Type
import kotlinx.coroutines.delay

/** [Verify] asks the questions without unlocking the rest for a while (Kids mode: leaving it, more time). */
enum class PinMode { Unlock, Verify, Create }

/** Kept while Aerial runs: closing the panel does not end the pause after a wrong answer. */
private val tvCheck = PinyinCheck(SystemClock::elapsedRealtime)

private const val COLUMNS = 3

/**
 * The parental check: a reading in pinyin and six characters, pick the one read that way, three
 * times in a row ([PinyinCheck]). Answered with the arrows and OK, or number keys 1 to 6.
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
        // Each opening starts at the first question: the panel leaves composition while hidden.
        shown?.let { PinPanel(it, onDone, onCancel) }
    }
}

@Composable
private fun PinPanel(mode: PinMode, onDone: () -> Unit, onCancel: () -> Unit) {
    var challenge by remember {
        tvCheck.restart()
        mutableStateOf(tvCheck.challenge)
    }
    var solved by remember { mutableIntStateOf(0) }
    var answers by remember { mutableIntStateOf(0) }
    // Seconds left of the pause after a wrong answer.
    var rest by remember { mutableIntStateOf(restSeconds()) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { first.requestFocus() }
    }
    LaunchedEffect(answers) {
        while (true) {
            rest = restSeconds()
            if (rest == 0) break
            delay(200)
        }
    }

    fun pick(shown: PinyinChallenge, index: Int) {
        // A press while the panel fades out after the last answer is not one to the next question.
        val result = if (shown === tvCheck.challenge) tvCheck.answer(shown.options[index]) else null
        if (result == PinyinCheck.Result.Passed) {
            when (mode) {
                PinMode.Unlock -> AerialSettings.markUnlocked()
                PinMode.Verify -> Unit
                PinMode.Create -> AerialSettings.setParentalLock(true)
            }
            onDone()
            return
        }
        challenge = tvCheck.challenge
        solved = tvCheck.solved
        rest = restSeconds()
        answers++
    }

    val title = if (mode == PinMode.Create) R.string.pin_create else R.string.pin_enter
    val hint = if (mode == PinMode.Create) R.string.pin_create_hint else R.string.pin_enter_hint

    Box(
        Modifier
            .fillMaxSize()
            .dismissOnTap(onCancel)
            .background(Color.Black.copy(alpha = 0.45f))
            .onPreviewKeyEvent { e ->
                val index = when (val code = e.nativeKeyEvent.keyCode) {
                    in NativeKeyEvent.KEYCODE_1..NativeKeyEvent.KEYCODE_6 -> code - NativeKeyEvent.KEYCODE_1
                    in NativeKeyEvent.KEYCODE_NUMPAD_1..NativeKeyEvent.KEYCODE_NUMPAD_6 -> code - NativeKeyEvent.KEYCODE_NUMPAD_1
                    else -> return@onPreviewKeyEvent false
                }
                // Held down, a key answers once.
                if (e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0) pick(challenge, index)
                true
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
                .padding(horizontal = 36.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(stringResource(title), style = Type.Title)
            Spacer(Modifier.height(4.dp))
            BasicText(
                if (rest > 0) stringResource(R.string.pin_wrong, rest) else stringResource(hint),
                style = Type.Caption.copy(
                    color = if (rest > 0) Palette.Red else Palette.SecondaryLabel,
                    textAlign = TextAlign.Center,
                ),
                modifier = Modifier.widthIn(max = 340.dp),
            )
            Spacer(Modifier.height(16.dp))
            BasicText(challenge.pinyin, style = Type.LargeTitle.copy(fontSize = 40.sp), modifier = Modifier.alpha(if (rest > 0) 0.35f else 1f))
            Spacer(Modifier.height(2.dp))
            BasicText(stringResource(R.string.pin_step, solved + 1, PinyinCheck.ROUNDS), style = Type.Caption)
            Spacer(Modifier.height(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                challenge.options.chunked(COLUMNS).forEachIndexed { row, chars ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        chars.forEachIndexed { column, char ->
                            val index = row * COLUMNS + column
                            CharacterKey(char, dimmed = rest > 0, focusRequester = if (index == 0) first else null) { pick(challenge, index) }
                        }
                    }
                }
            }
        }
    }
}

private fun restSeconds(): Int = ((tvCheck.restMs + 999) / 1000).toInt()

/** Stays focusable while [dimmed]: focus would otherwise leave the panel during the pause. */
@Composable
private fun CharacterKey(char: Char, dimmed: Boolean, focusRequester: FocusRequester?, onClick: () -> Unit) {
    Pressable(onClick = onClick, focusRequester = focusRequester, focusedScale = 1.08f) { state ->
        val bg by animateColorAsState(if (state.focused) Palette.Focus else Palette.Fill, tween(140, easing = Motion.EaseOut), label = "pin-key")
        Box(Modifier.size(96.dp, 72.dp).smoothBackground({ bg }, 14.dp), contentAlignment = Alignment.Center) {
            BasicText(
                char.toString(),
                style = Type.LargeTitle.copy(fontSize = 32.sp, color = if (state.focused) Palette.OnFocus else Palette.Label),
                modifier = Modifier.alpha(if (dimmed) 0.35f else 1f),
            )
        }
    }
}
