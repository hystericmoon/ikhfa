package com.example.ui.glass

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** How glass is drawn: bent and frosted, frosted only, or opaque. */
enum class GlassTier { LENS, FROST, SOLID }

/** A tier already decided further up (by a room, or by a test). Null means work it out. */
val LocalGlassTier = compositionLocalOf<GlassTier?> { null }

/** The Glass switch in Settings. */
val LocalGlassEnabled = compositionLocalOf { true }

internal fun glassTier(enabled: Boolean, powerSave: Boolean, sdk: Int): GlassTier = when {
    !enabled || powerSave -> GlassTier.SOLID
    sdk >= Build.VERSION_CODES.TIRAMISU -> GlassTier.LENS
    else -> GlassTier.FROST
}

/** One Battery Saver listener for the whole app, alive while anything is watching. */
private object PowerSaver {
    var on by mutableStateOf(false)
        private set
    private var watchers = 0
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = read(context)
    }

    private fun read(context: Context) {
        on = (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
    }

    fun watch(context: Context) {
        if (watchers++ == 0) {
            context.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        }
        read(context)
    }

    fun unwatch(context: Context) {
        if (--watchers == 0) context.unregisterReceiver(receiver)
    }
}

@Composable
fun rememberGlassTier(): GlassTier {
    LocalGlassTier.current?.let { return it }
    val context = LocalContext.current.applicationContext
    DisposableEffect(context) {
        PowerSaver.watch(context)
        onDispose { PowerSaver.unwatch(context) }
    }
    return glassTier(LocalGlassEnabled.current, PowerSaver.on, Build.VERSION.SDK_INT)
}
