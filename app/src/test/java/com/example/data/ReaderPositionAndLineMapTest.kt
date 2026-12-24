package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.test.core.app.ApplicationProvider
import com.example.data.DataStoreUserPreferencesRepository.Companion.KEY_BOOKMARK_AYAH
import com.example.data.DataStoreUserPreferencesRepository.Companion.KEY_BOOKMARK_SURAH
import com.example.data.DataStoreUserPreferencesRepository.Companion.KEY_BOOKMARK_UPDATED_AT
import com.example.data.DataStoreUserPreferencesRepository.Companion.KEY_SAVED_BOOKMARKS
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReaderPositionAndLineMapTest {

    @Test
    fun savingLastRead_keepsTheLegacyBookmarkInsteadOfReplacingIt() {
        val prefs = mutablePreferencesOf(
            KEY_BOOKMARK_SURAH to 2,
            KEY_BOOKMARK_AYAH to 255,
            KEY_BOOKMARK_UPDATED_AT to 10L
        )

        DataStoreUserPreferencesRepository.writeLastRead(prefs, 18, 10, 20L)
        DataStoreUserPreferencesRepository.writeLastRead(prefs, 18, 11, 30L)

        assertEquals("2:255:10", prefs[KEY_SAVED_BOOKMARKS])
        assertEquals(18, prefs[KEY_BOOKMARK_SURAH])
        assertEquals(11, prefs[KEY_BOOKMARK_AYAH])
    }

    @Test
    fun savingLastRead_withNoBookmarks_doesNotInventOne() {
        val prefs = mutablePreferencesOf()

        DataStoreUserPreferencesRepository.writeLastRead(prefs, 36, 1, 20L)

        assertEquals("", prefs[KEY_SAVED_BOOKMARKS])
    }

    @Test
    fun lineMap_loadsOnlyTheWordsTheScriptStyleNeeds() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = DefaultMadinahLineLayoutRepository(context, OkHttpClient())

        val uthmani = repository.getPageLineMap(604, ScriptStyle.UTHMANI)
        assertNotNull(uthmani)
        assertTrue(uthmani!!.imlaeiWords.isEmpty() && uthmani.indopakWords.isEmpty())
        assertNotNull(repository.peekPageLineMap(1, ScriptStyle.UTHMANI))

        val imlaei = repository.getPageLineMap(604, ScriptStyle.LPMQ)!!
        assertTrue(imlaei.imlaeiWords.isNotEmpty() && imlaei.indopakWords.isEmpty())

        val indopak = repository.getPageLineMap(604, ScriptStyle.INDO_PAK)!!
        assertTrue(indopak.indopakWords.isNotEmpty() && indopak.imlaeiWords.isEmpty())

        val all = repository.getPageLineMap(604)!!
        assertTrue(all.imlaeiWords.isNotEmpty() && all.indopakWords.isNotEmpty())
    }
}
