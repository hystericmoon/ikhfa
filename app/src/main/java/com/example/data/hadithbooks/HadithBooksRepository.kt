package com.example.data.hadithbooks

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import okhttp3.OkHttpClient
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

sealed interface HadithBookState {
    data object NotDownloaded : HadithBookState
    data object Queued : HadithBookState
    data class Downloading(val percent: Int) : HadithBookState
    data object Preparing : HadithBookState
    data class Ready(val count: Int) : HadithBookState
    data class Failed(val reason: HadithFailure) : HadithBookState
}

enum class HadithFailure { NETWORK, CHECKSUM, STORAGE }

/** One file transfer. [cancel] may come from any thread and must make a blocked [open] or read fail. */
fun interface HadithTransfer {
    fun open(): InputStream
    fun cancel() {}
}

fun OkHttpClient.hadithTransfer(url: String): HadithTransfer {
    val call = newCall(Request.Builder().url(url).build())
    return object : HadithTransfer {
        override fun open(): InputStream {
            val response = call.execute()
            if (!response.isSuccessful) {
                response.close()
                throw IOException("HTTP ${response.code}")
            }
            return response.body?.byteStream() ?: throw IOException("Empty response")
        }

        override fun cancel() = call.cancel()
    }
}

/** What the screens need; an interface so view models can be tested without files. */
interface HadithBooksSource {
    val catalog: List<HadithBook>

    /** Null until the installed books have been looked up. */
    val states: StateFlow<Map<String, HadithBookState>?>

    fun download(bookKeys: Collection<String>)
    fun cancel(bookKey: String)
    fun remove(bookKey: String)

    suspend fun search(request: HadithSearchRequest, offset: Int = 0, limit: Int = PAGE_SIZE): HadithSearchPage
    suspend fun sections(bookKey: String): List<HadithSection>
    suspend fun sectionPage(bookKey: String, section: Int, offset: Int, limit: Int = PAGE_SIZE): List<HadithEntry>
    suspend fun entry(bookKey: String, id: Int): HadithEntry?
    suspend fun findByNumber(bookKey: String, number: String): HadithEntry?

    fun book(key: String): HadithBook? = catalog.firstOrNull { it.key == key }

    companion object {
        const val PAGE_SIZE = 50
    }
}

private class ChecksumException(name: String) : IOException("$name failed its checksum")

/**
 * Downloads, installs, removes and searches the hadith books. [scope] outlives the screens, so a
 * download carries on after leaving them.
 */
class HadithBooksRepository(
    directory: File,
    private val downloadDirectory: File,
    private val fetch: (url: String) -> HadithTransfer,
    private val scope: CoroutineScope,
    override val catalog: List<HadithBook> = HadithBooksCatalog.books,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : HadithBooksSource {

    private val store = HadithBooksStore(directory)
    private val _states = MutableStateFlow<Map<String, HadithBookState>?>(null)
    override val states: StateFlow<Map<String, HadithBookState>?> = _states.asStateFlow()

    private val jobs = HashMap<String, Job>()

    /** One book at a time: parsing two large files at once would double peak memory. */
    private val queue = Mutex()

    private val cacheLock = Mutex()
    private var cachedKey: Pair<HadithSearchRequest, Int>? = null
    private var cachedMatches: List<HadithMatch> = emptyList()

    @Volatile
    private var generation = 0

    private val scan: Job = scope.launch(io) {
        store.deleteOrphans()
        downloadDirectory.listFiles()?.filter { it.name.endsWith(".part") }?.forEach { it.delete() }
        _states.value = catalog.associate { book ->
            book.key to (store.installedCount(book.key)?.let(HadithBookState::Ready) ?: HadithBookState.NotDownloaded)
        }
    }

    private fun setState(bookKey: String, state: HadithBookState) {
        _states.update { it.orEmpty() + (bookKey to state) }
    }

    override fun download(bookKeys: Collection<String>) {
        catalog.filter { it.key in bookKeys }.forEach { book ->
            synchronized(jobs) {
                val state = _states.value?.get(book.key)
                // A failed job is still active for a moment after it reports; a retry then must not be lost.
                val busy = jobs[book.key]?.isActive == true && state !is HadithBookState.Failed
                if (busy || state is HadithBookState.Ready) return@forEach
                // Lazy, so that the job is registered before it can run or be cancelled.
                val job = scope.launch(io, start = CoroutineStart.LAZY) { install(book) }
                // Also covers a job cancelled before it ran. A newer download keeps the files.
                job.invokeOnCompletion { cause ->
                    if (cause is CancellationException) synchronized(jobs) {
                        if (jobs[book.key]?.isActive != true) deleteDownloads(book)
                    }
                }
                jobs[book.key] = job
                _states.value?.let { setState(book.key, HadithBookState.Queued) }
                job.start()
            }
        }
    }

    private suspend fun install(book: HadithBook) {
        val self = currentCoroutineContext().job
        // A cancelled job may still be unwinding; only the registered one reports.
        fun report(state: HadithBookState) = synchronized(jobs) {
            if (jobs[book.key] === self) setState(book.key, state)
        }
        try {
            scan.join()
            store.installedCount(book.key)?.let {
                report(HadithBookState.Ready(it))
                return
            }
            report(HadithBookState.Queued)
            queue.withLock {
                val files = downloadFiles(book, ::report)
                report(HadithBookState.Preparing)
                val context = currentCoroutineContext()
                HadithBookImporter.import(
                    book, files, store.file(book.key),
                    // Installing and cancelling exclude each other, so a cancelled book never appears.
                    commit = { rename ->
                        store.writing(book.key) {
                            synchronized(jobs) {
                                if (jobs[book.key] !== self) throw CancellationException()
                                rename()
                                files.values.forEach { it.delete() }
                                generation++
                                setState(book.key, HadithBookState.Ready(store.installedCount(book.key) ?: 0))
                            }
                        }
                    }
                ) { context.ensureActive() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            val reason = when {
                e is ChecksumException -> HadithFailure.CHECKSUM
                e is IOException && downloadDirectory.usableSpace > book.deviceMb * 2_000_000L -> HadithFailure.NETWORK
                else -> HadithFailure.STORAGE
            }
            report(HadithBookState.Failed(reason))
        }
    }

    private fun downloadName(book: HadithBook, file: HadithFile) = "${file.language}-${book.key}.json"

    private fun deleteDownloads(book: HadithBook) {
        book.files.forEach { File(downloadDirectory, downloadName(book, it)).delete() }
    }

    /** Runs [block], calling [cancel] the moment this coroutine is cancelled, even mid blocking call. */
    private suspend fun <T> cancelling(cancel: () -> Unit, block: suspend CoroutineScope.() -> T): T = coroutineScope {
        val watcher = launch(Dispatchers.Unconfined, CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                cancel()
            }
        }
        try {
            block()
        } finally {
            watcher.cancel()
        }
    }

    /** Fetches the files not already here and checks every one against the manifest. */
    private suspend fun downloadFiles(book: HadithBook, report: (HadithBookState) -> Unit): Map<String, File> {
        downloadDirectory.mkdirs()
        val total = book.files.sumOf { it.bytes }.coerceAtLeast(1)
        var done = 0L
        var lastPercent = 0
        report(HadithBookState.Downloading(0))
        return book.files.associate { spec ->
            val target = File(downloadDirectory, downloadName(book, spec))
            if (!matches(target, spec)) {
                val part = File(downloadDirectory, target.name + ".part")
                try {
                    val digest = MessageDigest.getInstance("SHA-256")
                    var length = 0L
                    val transfer = fetch(HadithBooksCatalog.url(book, spec))
                    cancelling(transfer::cancel) {
                        transfer.open().use { input ->
                            part.outputStream().use { output ->
                                val buffer = ByteArray(64 * 1024)
                                while (true) {
                                    ensureActive()
                                    val read = input.read(buffer)
                                    if (read < 0) break
                                    output.write(buffer, 0, read)
                                    digest.update(buffer, 0, read)
                                    length += read
                                    val percent = ((done + length) * 100 / total).toInt().coerceAtMost(100)
                                    if (percent != lastPercent) {
                                        lastPercent = percent
                                        report(HadithBookState.Downloading(percent))
                                    }
                                }
                            }
                        }
                    }
                    // A short file is an interrupted transfer; a full one with other bytes is wrong.
                    if (length < spec.bytes) throw IOException("${spec.language}-${book.key} was cut short")
                    if (length != spec.bytes || hex(digest.digest()) != spec.sha256) {
                        throw ChecksumException("${spec.language}-${book.key}")
                    }
                    target.delete()
                    if (!part.renameTo(target)) throw IOException("Could not save ${target.name}")
                } finally {
                    part.delete()
                }
            }
            done += spec.bytes
            spec.language to target
        }
    }

    private fun matches(file: File, spec: HadithFile): Boolean {
        if (!file.isFile || file.length() != spec.bytes) return false
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return hex(digest.digest()) == spec.sha256
    }

    private fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }

    /** Takes effect on screen at once; the job unwinds and cleans up on its own. */
    override fun cancel(bookKey: String) {
        val job = synchronized(jobs) {
            val job = jobs.remove(bookKey) ?: return
            // Ready means the job got there first.
            if (_states.value != null && _states.value?.get(bookKey) !is HadithBookState.Ready) {
                setState(bookKey, HadithBookState.NotDownloaded)
            }
            job
        }
        job.cancel()
    }

    override fun remove(bookKey: String) {
        scope.launch(io) {
            scan.join()
            store.remove(bookKey)
            generation++
            setState(bookKey, HadithBookState.NotDownloaded)
        }
    }

    private suspend fun installed(): List<String> {
        val states = states.first { it != null }.orEmpty()
        return catalog.map { it.key }.filter { states[it] is HadithBookState.Ready }
    }

    override suspend fun search(request: HadithSearchRequest, offset: Int, limit: Int): HadithSearchPage {
        val installed = installed()
        return withContext(io) {
            val query = HadithQueryParser.parse(request.query)
            val words = (query as? HadithQuery.Text)?.words.orEmpty()
            if (query is HadithQuery.None) return@withContext HadithSearchPage(0, emptyList(), words)
            val books = installed.filter { request.bookKeys == null || it in request.bookKeys }
            val matches = cacheLock.withLock {
                val key = request to (generation * 31 + books.hashCode())
                if (key != cachedKey) {
                    cachedMatches = rank(query, books, request)
                    cachedKey = key
                }
                cachedMatches
            }
            val entries = matches.drop(offset).take(limit).mapNotNull {
                currentCoroutineContext().ensureActive()
                store.entry(it.bookKey, it.id)
            }
            HadithSearchPage(matches.size, entries, words)
        }
    }

    private suspend fun rank(query: HadithQuery, books: List<String>, request: HadithSearchRequest): List<HadithMatch> =
        when (query) {
            is HadithQuery.Number -> books
                .filter { query.bookKey == null || it == query.bookKey }
                .flatMap { key -> requestFor(key, request)?.let { store.findByNumber(key, query.number, it) }.orEmpty() }
                // Stable, so book order and a, b, c survive.
                .sortedByDescending { it.tier }
            is HadithQuery.Text -> books.flatMap { key ->
                currentCoroutineContext().ensureActive()
                requestFor(key, request)?.let { store.search(key, query, it) }.orEmpty()
            }.sortedWith(
                compareByDescending<HadithMatch> { it.tier }.thenByDescending { it.score }
                    .thenBy { m -> catalog.indexOfFirst { it.key == m.bookKey } }.thenBy { it.id }
            )
            HadithQuery.None -> emptyList()
        }

    /**
     * The source has no grades for Bukhari and Muslim, both sahih by name, so a grade filter is
     * answered for them here: all of the book for "sahih", none of it otherwise (null).
     */
    private fun requestFor(bookKey: String, request: HadithSearchRequest): HadithSearchRequest? = when {
        request.gradeWord == null || book(bookKey)?.hasGrading != false -> request
        request.gradeWord == "sahih" -> request.copy(gradeWord = null)
        else -> null
    }

    override suspend fun sections(bookKey: String) = withContext(io) { store.sections(bookKey) }

    override suspend fun sectionPage(bookKey: String, section: Int, offset: Int, limit: Int) =
        withContext(io) { store.sectionPage(bookKey, section, offset, limit) }

    override suspend fun entry(bookKey: String, id: Int) = withContext(io) { store.entry(bookKey, id) }

    override suspend fun findByNumber(bookKey: String, number: String) = withContext(io) {
        store.findByNumber(bookKey, HadithCitations.number(number.lowercase()), HadithSearchRequest(number))
            .firstOrNull()?.let { store.entry(bookKey, it.id) }
    }
}
