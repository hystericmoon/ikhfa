package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.localization.lString

/**
 * A pill button with one spoken label, whose text wraps at large font sizes. [active] fills it
 * tonally; callers pair that with a count or an icon so colour is not the only cue.
 */
@Composable
fun FilterRowPill(
    spokenLabel: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val tokens = rememberGlassChromeTokens()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = if (active) tokens.activeFill else tokens.buttonFill,
        contentColor = if (active) tokens.activeContent else tokens.buttonContent,
        border = BorderStroke(1.dp, if (active) tokens.activeBorder else tokens.buttonBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics {
                contentDescription = spokenLabel
                role = Role.Button
            }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 40.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .clearAndSetSemantics {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

@Composable
fun FilterPillText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        modifier = modifier
    )
}

/** A filter that is narrowing the results; tapping it takes it off. */
@Composable
fun RemovableFilterChip(label: String, onRemove: () -> Unit, testTag: String) {
    FilterRowPill(
        spokenLabel = lString(R.string.search_filter_remove_cd, label),
        onClick = onRemove,
        testTag = testTag,
        active = true
    ) {
        FilterPillText(label, Modifier.weight(1f, fill = false))
        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
    }
}
