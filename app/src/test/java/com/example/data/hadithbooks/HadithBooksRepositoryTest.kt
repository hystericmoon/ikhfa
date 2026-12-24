package com.example.data.hadithbooks

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.example.data.hadithbooks.HadithBooksFixtures.Row
import com.example.data.hadithbooks.HadithBooksFixtures.fixture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import kotlin.concurrent.thread
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.TimeUnit
import java.util.concurrent.CountDownLatch
import java.net.Socket
import java.net.ServerSocket
import java.net.Proxy
import java.net.InetAddress
import okhttp3.OkHttpClient
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HadithBooksRepositoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val root = File(context.filesDir, "books-test-${System.nanoTime()}")
    private val downloads = File(root, "downloads")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() {
        scope.cancel()
        root.deleteRecursively()
    }

    private val muslim = fixture(
        "muslim",
        listOf(
            Row("1", "نص", "sample intro", "contoh pembuka", section = 0),
            Row("2", "نص", "sample text one", "contoh teks satu", arabicNumber = "\"8.01\""),
            Row("3", "نص", "sample text two", "", arabicNumber = "\"8.02\""),
            Row("4", "", "", "", arabicNumber = "9"),
            Row("5", "", "sample without arabic", "", arabicNumber = "9"),
            Row("6", "نص", "  sample padded \"\n ", "contoh", arabicNumber = "8.27")
        ),
        sections = mapOf(0 to "Introduction", 1 to "Sample chapter")
    )

    private val other = fixture(
        "tirmidhi",
        listOf(
            Row("52", "نَمُوذَجٌ بِالنَّمُونَةِ", "market buy and sell sample", "jual beli contoh", "52",
                grades = listOf("Sample Grader" to "Sahih", "Al-Albani" to "Hasan")),
            Row("52.2", "نص", "buy now, sell later, with many other filler words in this sample sentence here",
                "beli dulu jual nanti", "\"52.2\"", section = 0, grades = listOf("Al-Albani" to "Daif")),
            Row("53", "نص", "ungraded sample about sholat", "contoh salah satu shalat", "53")
        )
    )

    private fun repository(
        fixtures: List<HadithBooksFixtures.Fixture>,
        transfer: ((String) -> HadithTransfer)? = null,
        fetch: ((String) -> java.io.InputStream)? = null
    ) = HadithBooksRepository(
        directory = root,
        downloadDirectory = downloads,
        fetch = transfer ?: (fetch ?: HadithBooksFixtures.fetch(fixtures)).let { get -> { url -> HadithTransfer { get(url) } } },
        scope = scope,
        catalog = fixtures.map { it.book }
    )

    private suspend fun HadithBooksRepository.install(vararg keys: String) {
        download(keys.toList())
        withTimeout(20_000) {
            states.first { s -> s != null && keys.all { s[it] is HadithBookState.Ready || s[it] is HadithBookState.Failed } }
        }
    }

    private suspend fun HadithBooksRepository.find(query: String, hideWeak: Boolean = false, books: Set<String>? = null) =
        search(HadithSearchRequest(query, bookKeys = books, hideWeak = hideWeak))

    @Test
    fun `importer keeps the source as it is`() = runBlocking {
        val repo = repository(listOf(muslim))
        repo.install("muslim")

        assertEquals(HadithBookState.Ready(5), repo.states.value!!["muslim"])
        val rows = (1..5).map { repo.entry("muslim", it)!! }
        assertNull(rows[0].citation)
        assertEquals("1", rows[0].hadithNumber)
        assertEquals(listOf("8a", "8b", "9", "8aa"), rows.drop(1).map { it.citation })
        assertNull("missing Indonesian stays missing", rows[2].indonesian)
        assertNull("missing Arabic stays missing", rows[3].arabic)
        assertEquals("outer whitespace only", "sample padded \"", rows[4].english)
        assertEquals("contoh teks satu", rows[1].indonesian)
        assertEquals(listOf(HadithSection(0, "Introduction", 1), HadithSection(1, "Sample chapter", 4)), repo.sections("muslim"))
        assertEquals(listOf(2, 3), repo.sectionPage("muslim", 1, offset = 0, limit = 2).map { it.id })
        assertEquals(listOf(4, 5), repo.sectionPage("muslim", 1, offset = 2, limit = 2).map { it.id })
        assertTrue("downloads are cleared", downloads.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `decimal numbers and grades survive`() = runBlocking {
        val repo = repository(listOf(other))
        repo.install("tirmidhi")

        val decimal = repo.entry("tirmidhi", 2)!!
        assertEquals("52.2", decimal.citation)
        assertEquals(listOf(HadithGrade("Al-Albani", "Daif")), decimal.grades)
        assertEquals("Hasan", repo.entry("tirmidhi", 1)!!.grades.shownGrade()!!.grade)
        assertEquals("52.2", repo.findByNumber("tirmidhi", "52.2")!!.citation)
    }

    @Test
    fun `number lookup puts the exact citation first`() = runBlocking {
        val repo = repository(listOf(muslim, other))
        repo.install("muslim", "tirmidhi")

        assertEquals(listOf("8a", "8b", "8aa"), repo.find("muslim 8").entries.map { it.citation })
        assertEquals(listOf("8b"), repo.find("HR. Muslim no. 8b").entries.map { it.citation })
        assertEquals(listOf("52", "52.2"), repo.find("tirmizi 52").entries.map { it.citation })
        assertEquals(listOf("52", "52.2"), repo.find("52").entries.map { it.citation })
        assertEquals(0, repo.find("bukhari 52").total)
    }

    @Test
    fun `text search needs every word and ranks the phrase first`() = runBlocking {
        val repo = repository(listOf(muslim, other))
        repo.install("muslim", "tirmidhi")

        assertEquals(listOf(1, 2), repo.find("jual beli").entries.map { it.id })
        assertEquals("phrase beats scattered words", listOf(1, 2), repo.find("buy and").entries.map { it.id }.take(1) + 2)
        assertEquals(0, repo.find("jual nothing").total)
        assertEquals("last word is a prefix", 1, repo.find("mark").total)
        assertEquals("variants", listOf(3), repo.find("shalat").entries.map { it.id })
        assertEquals("salah is not prayer in Indonesian", listOf(3), repo.find("salah satu").entries.map { it.id })
        assertEquals("tashkeel and proclitic", listOf(1), repo.find("النمونة").entries.map { it.id })
        assertEquals("both languages", 1, repo.find("jual contoh market").total)
    }

    @Test
    fun `a word that only begins like the last one ranks below the whole word`() = runBlocking {
        val book = fixture(
            "nasai",
            listOf(
                Row("1", "نص", "alpha beta", "jual dan beliau"),
                Row("2", "نص", "alpha beta", "beli lalu jual lagi dengan banyak kata tambahan di sini")
            )
        )
        val repo = repository(listOf(book))
        repo.install("nasai")

        assertEquals(listOf(2, 1), repo.find("jual beli").entries.map { it.id })
        val snippet = HadithSnippets.of(
            repo.entry("nasai", 2)!!.copy(indonesian = "beliau jual beli"), listOf("jual", "beli"), indonesianUi = true
        )!!
        assertEquals(listOf("jual", "beli"), snippet.highlights.map { snippet.text.substring(it.first, it.last + 1) })
    }

    @Test
    fun `filters and paging`() = runBlocking {
        val repo = repository(listOf(muslim, other))
        repo.install("muslim", "tirmidhi")

        assertEquals(listOf(1, 2), repo.find("sell").entries.map { it.id })
        assertEquals(listOf(1), repo.find("sell", hideWeak = true).entries.map { it.id })
        assertEquals("ungraded stays", listOf(3), repo.find("sholat", hideWeak = true).entries.map { it.id })
        val all = repo.find("sample")
        assertEquals(setOf("muslim", "tirmidhi"), all.entries.map { it.bookKey }.toSet())
        assertEquals(setOf("muslim"), repo.find("sample", books = setOf("muslim")).entries.map { it.bookKey }.toSet())
        val second = repo.search(HadithSearchRequest("sample"), offset = 2, limit = 2)
        assertEquals(all.total, second.total)
        assertEquals(all.entries.drop(2).take(2), second.entries)
        assertEquals(listOf(1), repo.search(HadithSearchRequest("sell", gradeWord = "hasan")).entries.map { it.id })
    }

    @Test
    fun `books without grading count as sahih`() = runBlocking {
        val repo = repository(listOf(muslim, other))
        repo.install("muslim", "tirmidhi")
        suspend fun books(query: String, grade: String) =
            repo.search(HadithSearchRequest(query, gradeWord = grade)).entries.map { it.ref }.toSet()

        assertEquals(setOf("muslim:1", "muslim:2", "muslim:3", "muslim:4", "muslim:5"), books("sample", "sahih"))
        assertEquals("by number too", setOf("muslim:2"), books("muslim 8a", "sahih"))
        assertEquals("Muslim is not hasan", setOf("tirmidhi:1"), books("sell", "hasan") + books("text", "hasan"))
        assertEquals(emptySet<String>(), books("muslim 8a", "hasan"))
        assertEquals("graded books keep their own rule", emptySet<String>(), books("sholat", "sahih"))
        assertEquals("nothing graded weak in Muslim", 2, repo.find("text", hideWeak = true).total)
    }

    @Test
    fun `removing a book deletes its file and its results`() = runBlocking {
        val repo = repository(listOf(muslim, other))
        repo.install("muslim", "tirmidhi")
        repo.find("sample")

        repo.remove("muslim")
        withTimeout(10_000) { repo.states.first { it!!["muslim"] == HadithBookState.NotDownloaded } }

        assertFalse(File(root, "muslim.db").exists())
        assertEquals(setOf("tirmidhi"), repo.find("sample").entries.map { it.bookKey }.toSet())
    }

    @Test
    fun `a checksum mismatch imports nothing`() = runBlocking {
        val good = HadithBooksFixtures.fetch(listOf(other))
        val repo = repository(listOf(other)) { url ->
            val bytes = good(url).readBytes()
            if ("ind-" in url) bytes[bytes.size - 5] = 'X'.code.toByte()
            bytes.inputStream()
        }
        repo.install("tirmidhi")

        assertEquals(HadithBookState.Failed(HadithFailure.CHECKSUM), repo.states.value!!["tirmidhi"])
        assertTrue(root.listFiles().orEmpty().none { it.name.startsWith("tirmidhi.db") })
        assertEquals(0, repo.find("sample").total)
    }

    @Test
    fun `cancelling a download leaves nothing behind`() = runBlocking {
        val good = HadithBooksFixtures.fetch(listOf(other))
        val reachedLast = java.util.concurrent.CountDownLatch(1)
        val release = java.util.concurrent.CountDownLatch(1)
        val repo = repository(listOf(other)) { url ->
            if ("ind-" in url) {
                reachedLast.countDown()
                release.await(10, java.util.concurrent.TimeUnit.SECONDS)
            }
            good(url)
        }
        repo.download(listOf("tirmidhi"))
        assertTrue(reachedLast.await(10, java.util.concurrent.TimeUnit.SECONDS))

        val running = scope.coroutineContext.job.children.toList()
        repo.cancel("tirmidhi")
        release.countDown()
        withTimeout(10_000) { running.joinAll() }

        assertEquals(HadithBookState.NotDownloaded, repo.states.value!!["tirmidhi"])
        assertTrue(downloads.listFiles().orEmpty().isEmpty())
        assertTrue(root.listFiles().orEmpty().none { it.name.startsWith("tirmidhi.db") })
    }

    @Test
    fun `a retry downloads only the missing files`() = runBlocking {
        val good = HadithBooksFixtures.fetch(listOf(other))
        val asked = mutableListOf<String>()
        var fail = true
        val repo = repository(listOf(other)) { url ->
            asked += url.substringAfterLast('/')
            if (fail && "ind-" in url) throw IOException("offline")
            good(url)
        }
        repo.install("tirmidhi")
        assertEquals(HadithBookState.Failed(HadithFailure.NETWORK), repo.states.value!!["tirmidhi"])

        fail = false
        asked.clear()
        repo.download(listOf("tirmidhi"))
        withTimeout(10_000) { repo.states.first { it!!["tirmidhi"] is HadithBookState.Ready } }
        assertEquals(listOf("ind-tirmidhi.min.json"), asked)
    }

    @Test
    fun `a retry at the moment of failure is not lost`() = runBlocking {
        val good = HadithBooksFixtures.fetch(listOf(other))
        var fail = true
        val repo = repository(listOf(other)) { url -> if (fail) throw IOException("offline") else good(url) }

        // Unconfined runs the retry inside the failing job's own report, before that job ends.
        val retry = launch(Dispatchers.Unconfined) {
            repo.states.first { it?.get("tirmidhi") is HadithBookState.Failed }
            fail = false
            repo.download(listOf("tirmidhi"))
        }
        repo.download(listOf("tirmidhi"))

        withTimeout(10_000) {
            retry.join()
            repo.states.first { it!!["tirmidhi"] is HadithBookState.Ready }
        }
        Unit
    }

    @Test
    fun `an interrupted import leaves no half book`() {
        root.mkdirs()
        val files = other.payloads.mapValues { (lang, bytes) -> File(root, "$lang.json").apply { writeBytes(bytes) } }
        val target = File(root, "tirmidhi.db")
        var checks = 0

        runCatching {
            // The second check comes after every row is written and before the rename.
            HadithBookImporter.import(other.book, files, target) { if (++checks == 2) throw IOException("killed") }
        }

        assertEquals(2, checks)
        assertFalse(target.exists())
        assertFalse(HadithBookImporter.tempFile(target).exists())
    }

    @Test
    fun `orphans of a killed import are deleted at start`() = runBlocking {
        root.mkdirs()
        val orphan = File(root, "tirmidhi.db.tmp")
        SQLiteDatabase.openOrCreateDatabase(orphan, null).close()
        val repo = repository(listOf(other))
        withTimeout(10_000) { repo.states.first { it != null } }

        assertFalse(orphan.exists())
        assertEquals(HadithBookState.NotDownloaded, repo.states.value!!["tirmidhi"])
    }

    @Test
    fun `installed books are found again`() = runBlocking {
        repository(listOf(other)).install("tirmidhi")
        val reopened = repository(listOf(other))
        withTimeout(10_000) { reopened.states.first { it != null } }
        assertEquals(HadithBookState.Ready(3), reopened.states.value!!["tirmidhi"])
    }

    @Test
    fun `an outdated book can be downloaded again without a restart`() = runBlocking {
        repository(listOf(other)).install("tirmidhi")
        SQLiteDatabase.openDatabase(File(root, "tirmidhi.db").path, null, SQLiteDatabase.OPEN_READWRITE).use {
            it.execSQL("UPDATE meta SET value = 'old' WHERE key = 'version'")
        }
        val repo = repository(listOf(other))
        withTimeout(10_000) { repo.states.first { it != null } }
        assertEquals(HadithBookState.NotDownloaded, repo.states.value!!["tirmidhi"])
        assertNull("the old text is not served", repo.entry("tirmidhi", 1))

        repo.install("tirmidhi")

        assertEquals(HadithBookState.Ready(3), repo.states.value!!["tirmidhi"])
        assertEquals("53", repo.entry("tirmidhi", 3)!!.citation)
    }

    /**
     * Sends [head] to the first request and then nothing, until the client hangs up. Serves the
     * fixtures to every later one.
     */
    private class StallingServer(
        private val head: String,
        private val fixtures: List<HadithBooksFixtures.Fixture>
    ) : java.io.Closeable {
        private val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        private val stall = AtomicBoolean(true)
        val stalled = CountDownLatch(1)
        val hungUp = CountDownLatch(1)

        private val client = OkHttpClient.Builder().proxy(Proxy.NO_PROXY).readTimeout(0, TimeUnit.SECONDS).build()

        val transfer: (String) -> HadithTransfer = { url ->
            client.hadithTransfer("http://127.0.0.1:${server.localPort}/${url.substringAfterLast('/')}")
        }

        init {
            thread(isDaemon = true) {
                while (true) {
                    val socket = runCatching { server.accept() }.getOrNull() ?: break
                    thread(isDaemon = true) { socket.use(::answer) }
                }
            }
        }

        private fun answer(socket: Socket) {
            val request = socket.getInputStream().bufferedReader()
            val path = request.readLine().split(' ')[1]
            while (!request.readLine().isNullOrEmpty()) {}
            val out = socket.getOutputStream()
            if (stall.getAndSet(false)) {
                out.write(head.toByteArray())
                out.flush()
                stalled.countDown()
                runCatching { request.read() }
                hungUp.countDown()
            } else {
                val body = HadithBooksFixtures.fetch(fixtures)(path).readBytes()
                out.write("HTTP/1.1 200 OK\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".toByteArray())
                out.write(body)
                out.flush()
            }
        }

        override fun close() = server.close()
    }

    /** Cancel while stalled, tap Download again at once, with a second book waiting in the queue. */
    private fun cancelAStalledTransfer(head: String) = runBlocking {
        StallingServer(head, listOf(muslim, other)).use { server ->
            val repo = repository(listOf(muslim, other), transfer = server.transfer)
            withTimeout(10_000) { repo.states.first { it != null } }
            repo.download(listOf("muslim"))
            assertTrue(server.stalled.await(10, TimeUnit.SECONDS))
            repo.download(listOf("tirmidhi"))

            repo.cancel("muslim")
            assertEquals("at once", HadithBookState.NotDownloaded, repo.states.value!!["muslim"])
            assertTrue("the call is cancelled", server.hungUp.await(10, TimeUnit.SECONDS))
            repo.install("muslim", "tirmidhi")

            assertEquals(HadithBookState.Ready(5), repo.states.value!!["muslim"])
            assertEquals(HadithBookState.Ready(3), repo.states.value!!["tirmidhi"])
            assertTrue(downloads.listFiles().orEmpty().isEmpty())
        }
    }

    @Test
    fun `cancel aborts a transfer stalled before the response`() = cancelAStalledTransfer("")

    @Test
    fun `cancel aborts a transfer stalled mid file`() =
        cancelAStalledTransfer("HTTP/1.1 200 OK\r\nContent-Length: 100000\r\n\r\nsome")

    @Test
    fun `a cancelled download removes its partial and finished files`() = runBlocking {
        val good = HadithBooksFixtures.fetch(listOf(other))
        StallingServer("HTTP/1.1 200 OK\r\nContent-Length: 100000\r\n\r\nsome", listOf(other)).use { server ->
            val repo = repository(listOf(other), transfer = { url ->
                if ("ind-" in url) server.transfer(url) else HadithTransfer { good(url) }
            })
            withTimeout(10_000) { repo.states.first { it != null } }
            repo.download(listOf("tirmidhi"))
            assertTrue(server.stalled.await(10, TimeUnit.SECONDS))
            val running = scope.coroutineContext.job.children.toList()

            repo.cancel("tirmidhi")
            withTimeout(10_000) { running.joinAll() }

            assertEquals(HadithBookState.NotDownloaded, repo.states.value!!["tirmidhi"])
            assertTrue(downloads.listFiles().orEmpty().isEmpty())
            assertTrue(root.listFiles().orEmpty().none { it.name.startsWith("tirmidhi.db") })
        }
    }

    @Test
    fun `editions that do not line up are rejected`() = runBlocking {
        val short = fixture("nasai", listOf(Row("1", "نص", "sample", "contoh")))
        val long = fixture("nasai", listOf(Row("1", "نص", "sample", "contoh"), Row("2", "نص", "sample", "contoh")))
        root.mkdirs()
        val files = HadithBooksCatalog.LANGUAGES.associateWith { lang ->
            File(root, "$lang.json").apply { writeBytes((if (lang == "ind") short else long).payloads.getValue(lang)) }
        }
        val target = File(root, "nasai.db")
        assertTrue(runCatching { HadithBookImporter.import(long.book, files, target) }.exceptionOrNull() is IOException)
        assertFalse(target.exists())
    }

    @Test
    fun `snippets centre on the match and pick the matching language`() {
        val filler = "filler ".repeat(60)
        val entry = HadithEntry("muslim", 1, "1", "1", 1, "", "نَمُوذَج", filler + "needle here " + filler, "contoh jarum", emptyList())

        val english = HadithSnippets.of(entry, listOf("needle"), indonesianUi = false)!!
        assertFalse(english.otherLanguage)
        assertEquals("needle", english.text.substring(english.highlights.single().first, english.highlights.single().last + 1))
        assertTrue(english.text.startsWith("…") && english.text.endsWith("…"))

        val fromEnglish = HadithSnippets.of(entry, listOf("needle"), indonesianUi = true)!!
        assertEquals(HadithTextNormalizer.Column.ENGLISH, fromEnglish.column)
        assertTrue(fromEnglish.otherLanguage)

        val arabic = HadithSnippets.of(entry, listOf("نموذج"), indonesianUi = false)!!
        assertEquals("نَمُوذَج", arabic.text.substring(arabic.highlights.single().first, arabic.highlights.single().last + 1))
        assertEquals("contoh jarum", HadithSnippets.of(entry, emptyList(), indonesianUi = true)!!.text)
    }
}
