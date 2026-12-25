package com.example.ui.localization

import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.example.data.AppLanguage
import java.util.Locale

val LocalLocalizedResources = staticCompositionLocalOf<Resources> {
    error("LocalLocalizedResources not provided")
}

val LocalAppLanguage = staticCompositionLocalOf {
    AppLanguage.ENGLISH
}

/**
 * Provides reactive in-app English/Indonesian string resources from values/ and values-in/
 * without requiring an Activity restart.
 */
@Composable
fun ProvideLocalizedStrings(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val localizedResources = remember(context, language) {
        val locale = when (language) {
            AppLanguage.INDONESIAN -> Locale.forLanguageTag("id")
            AppLanguage.ENGLISH -> Locale.ENGLISH
        }
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
        }
        context.createConfigurationContext(config).resources
    }

    CompositionLocalProvider(
        LocalLocalizedResources provides localizedResources,
        LocalAppLanguage provides language,
        content = content
    )
}

@Composable
@ReadOnlyComposable
fun lString(@StringRes id: Int): String {
    return LocalLocalizedResources.current.getString(id)
}

@Composable
@ReadOnlyComposable
fun lString(@StringRes id: Int, vararg formatArgs: Any): String {
    return LocalLocalizedResources.current.getString(id, *formatArgs)
}

/** A count and its noun, "1 day" or "2 days". The count is the first format argument. */
@Composable
@ReadOnlyComposable
fun lPlural(@PluralsRes id: Int, count: Int): String {
    return LocalLocalizedResources.current.getQuantityString(id, count, count)
}
