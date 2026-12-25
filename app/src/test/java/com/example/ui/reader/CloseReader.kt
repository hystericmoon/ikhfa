package com.example.ui.reader

import androidx.lifecycle.viewModelScope
import com.example.data.EveryAyahAudioPlayer
import kotlinx.coroutines.cancel

/** Left open, each reader keeps its own copy of the Quran in memory until the whole test run ends. */
internal fun closeReader(viewModel: ReaderViewModel?, player: EveryAyahAudioPlayer?) {
    viewModel?.viewModelScope?.cancel()
    player?.release()
}
