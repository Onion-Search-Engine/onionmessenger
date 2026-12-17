package com.onionmessenger.app.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.onionmessenger.app.R

/** Short advice for people at risk, in the app so that it can be read without internet. */
private val GUIDE_SECTIONS = listOf(
    R.string.guide_limits_title to R.string.guide_limits,
    R.string.guide_verify_title to R.string.guide_verify,
    R.string.guide_lock_title to R.string.guide_lock,
    R.string.guide_taken_title to R.string.guide_taken,
    R.string.guide_media_title to R.string.guide_media,
    R.string.guide_located_title to R.string.guide_located,
    R.string.guide_censored_title to R.string.guide_censored,
    R.string.guide_install_title to R.string.guide_install,
    R.string.guide_phone_title to R.string.guide_phone,
)

@Composable
internal fun GuideScreen(onBack: () -> Unit) = ScrollingPage(stringResource(R.string.guide), onBack) {
    Text(stringResource(R.string.guide_body))
    for ((title, body) in GUIDE_SECTIONS) {
        Section(stringResource(title)) { Text(stringResource(body)) }
    }
}
