@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.TranslationMeta
import com.example.ui.localization.lString
import com.example.ui.room.RoomButton
import com.example.ui.room.RoomButtonStyle
import com.example.ui.room.RoomHeading
import com.example.ui.room.RoomMark
import com.example.ui.room.RoomSheet
import com.example.ui.room.RoomType
import com.example.ui.room.roomColors

/** About Ikhfa and its sources, as a sheet. Every attribution is shown word for word. */
@Composable
fun AboutDialog(
    translations: List<TranslationMeta> = emptyList(),
    onDismiss: () -> Unit
) {
    RoomSheet(
        onDismiss = onDismiss,
        title = lString(R.string.about_title),
        action = {
            RoomButton(
                text = lString(R.string.action_close),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().testTag("about_close_button"),
                style = RoomButtonStyle.SECONDARY
            )
        }
    ) {
        val colors = roomColors()

        @Composable
        fun body(text: String) = Text(text, style = RoomType.Body, color = colors.ink)

        Column(Modifier.fillMaxWidth().testTag("about_content")) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                RoomMark(size = 96.dp)
                Text(
                    lString(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = RoomType.Small,
                    color = colors.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )
            }
            body(lString(R.string.about_description))

            RoomHeading(lString(R.string.about_tanzil_heading))
            body(lString(R.string.about_tanzil_body))
            SourceLink(lString(R.string.about_tanzil_url), "https://tanzil.net")

            RoomHeading(lString(R.string.about_quranenc_heading))
            body(lString(R.string.about_quranenc_body))
            translations.forEach { meta ->
                Text(
                    lString(R.string.translation_source_line, meta.title, meta.publisher, meta.source, meta.version),
                    style = RoomType.Small,
                    color = colors.muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            RoomHeading(lString(R.string.about_hadeethenc_heading))
            body(lString(R.string.about_hadeethenc_body))
            SourceLink(lString(R.string.about_hadeethenc_url), "https://hadeethenc.com")

            RoomHeading(lString(R.string.about_hadithbooks_heading))
            body(lString(R.string.hadithbooks_source_line))

            RoomHeading(lString(R.string.about_font_heading))
            body(lString(R.string.about_font_body))
        }
    }
}

@Composable
private fun SourceLink(text: String, url: String) {
    val uris = LocalUriHandler.current
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button) { runCatching { uris.openUri(url) } },
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text, style = RoomType.Body, color = roomColors().accent, textDecoration = TextDecoration.Underline)
    }
}
