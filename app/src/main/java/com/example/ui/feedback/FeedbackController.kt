package com.example.ui.feedback

import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

@Immutable
class FeedbackController(
    private val context: Context,
    private val view: View,
    val hapticsEnabled: Boolean,
    val soundEnabled: Boolean
) {
    private val audioManager: AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    fun tap() {
        if (hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (soundEnabled) {
            audioManager?.playSoundEffect(SoundEffectConstants.CLICK, 0.45f)
        }
    }

    fun confirm() {
        if (hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        if (soundEnabled) {
            audioManager?.playSoundEffect(SoundEffectConstants.CLICK, 0.65f)
        }
    }
}

val LocalFeedbackController = staticCompositionLocalOf<FeedbackController?> { null }

@Composable
fun rememberFeedbackController(
    hapticsEnabled: Boolean,
    soundEnabled: Boolean
): FeedbackController {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context, view, hapticsEnabled, soundEnabled) {
        FeedbackController(context, view, hapticsEnabled, soundEnabled)
    }
}
