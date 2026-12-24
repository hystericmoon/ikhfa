package com.example.data

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HadithOfflineFallbackTest {

    private val repository = HadithRepository(
        context = ApplicationProvider.getApplicationContext(),
        httpClient = OkHttpClient.Builder()
            .addInterceptor { throw IOException("offline") }
            .build()
    )

    @Test
    fun uncachedCategoryOffline_failsInsteadOfShowingStarterHadiths() = runBlocking {
        val result = repository.getCategoryHadithsPage("999999", AppLanguage.ENGLISH, page = 1)
        assertTrue(result.isFailure)
    }

    @Test
    fun starterEntryOffline_stillFallsBackToBundledHadiths() = runBlocking {
        val result = repository.getCategoryHadithsPage(
            HadithRepository.CATEGORY_STARTER,
            AppLanguage.ENGLISH,
            page = 1
        )
        assertEquals(
            repository.getStarterHadiths(AppLanguage.ENGLISH).map { it.id },
            result.getOrThrow().items.map { it.id }
        )
    }
}
