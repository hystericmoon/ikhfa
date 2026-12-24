package com.example.data

import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import okio.BufferedSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AudioLifecycleTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun clientReturning(body: () -> ResponseBody): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(body())
                    .build()
            }
            .build()

    private val offlineClient = OkHttpClient.Builder()
        .addInterceptor { throw IOException("offline") }
        .build()

    @Test
    fun `download writes the target and leaves no temp file`() = runBlocking {
        val dir = File(context.filesDir, "dl-ok")
        val target = File(dir, "001001.mp3")

        downloadAudioFile(
            clientReturning { ByteArray(4_000).toResponseBody() },
            "https://example.invalid/001001.mp3",
            target
        )

        assertEquals(4_000L, target.length())
        assertEquals(listOf("001001.mp3"), dir.list()?.toList())
    }

    @Test
    fun `download shorter than Content-Length is rejected`() = runBlocking {
        val dir = File(context.filesDir, "dl-short")
        val target = File(dir, "001001.mp3")
        val truncated = object : ResponseBody() {
            override fun contentType(): MediaType? = null
            override fun contentLength(): Long = 5_000L
            override fun source(): BufferedSource = Buffer().write(ByteArray(2_000))
        }

        val result = runCatching {
            downloadAudioFile(clientReturning { truncated }, "https://example.invalid/001001.mp3", target)
        }

        assertTrue(result.isFailure)
        assertFalse(target.exists())
        assertTrue(dir.list().isNullOrEmpty())
    }

    @Test
    fun `toggle while loading pauses on the same ayah`() {
        val finish = CountDownLatch(1)
        val stalledClient = OkHttpClient.Builder()
            .addInterceptor {
                finish.await(10, TimeUnit.SECONDS)
                throw IOException("offline")
            }
            .build()
        val player = EveryAyahAudioPlayer(context, stalledClient)
        try {
            player.playRange(surah = 112, startAyah = 1, endAyah = 4)
            assertTrue(player.state.value.isLoading)

            player.togglePlayPause()

            assertFalse(player.state.value.isLoading)
            assertFalse(player.state.value.isPlaying)
            assertEquals(1, player.state.value.currentAyah)
        } finally {
            finish.countDown()
        }
    }

    @Test
    fun `one-off ayah drops the surah queue`() {
        val player = EveryAyahAudioPlayer(context, offlineClient)
        player.playSurahQueue(listOf(SurahQueueItem(112, 4), SurahQueueItem(113, 5)))

        player.playSingleAyahOnce(2, 255)

        assertTrue(player.state.value.surahQueue.isEmpty())
        assertEquals(0, player.state.value.surahQueueIndex)
        assertEquals(255, player.state.value.currentAyah)
    }

    @Test
    fun `refused audio focus leaves playback paused`() {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        shadowOf(audioManager).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        val player = EveryAyahAudioPlayer(context, offlineClient)

        player.playRange(surah = 112, startAyah = 1, endAyah = 4)

        assertFalse(player.state.value.isLoading)
        assertFalse(player.state.value.isPlaying)
        assertNull(player.state.value.errorMessage)
    }
}
