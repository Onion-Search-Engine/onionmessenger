package com.onionmessenger.app.ui

import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputMethodRequest

/**
 * Asks the keyboard not to learn from anything typed in [content]: no new words in its dictionary,
 * no suggestions drawn from it, nothing it might copy to the cloud. Keyboards are free to ignore
 * this, though the common ones respect it; Gboard then shows its incognito sign.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun IncognitoKeyboard(content: @Composable () -> Unit) = InterceptPlatformTextInput(
    interceptor = { request, nextHandler ->
        val incognito = PlatformTextInputMethodRequest { info ->
            request.createInputConnection(info).also {
                info.imeOptions = info.imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
            }
        }
        nextHandler.startInputMethod(incognito)
    },
    content = content,
)
