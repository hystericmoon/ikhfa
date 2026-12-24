package com.example.data.hadithbooks

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

/** A search match before its text is loaded. */
class HadithMatch(
    val bookKey: String,
    val id: Int,
    /** 2: the words as a phrase (or the exact citation); 1: every word whole; 0: the last only begun. */
    val tier: Int,
    val score: Double
)

/**
 * The installed books: one raw SQLite file each (a contentless FTS4 index cannot delete rows, so
 * removing a book is deleting its file). Blocking; call from an IO dispatcher.
 */
class HadithBooksStore(private val directory: File) {
    private val lock = ReentrantReadWriteLock()
    private val open = HashMap<String, SQLiteDatabase>()

    fun file(bookKey: String) = File(directory, "$bookKey.db")

    /** Deletes what an interrupted import left behind. */
    fun deleteOrphans() = lock.write {
        directory.listFiles()?.filter { ".db.tmp" in it.name }?.forEach { it.delete() }
    }

    /** Number of hadith if the book is completely installed at the current source version. */
    fun installedCount(bookKey: String): Int? = lock.write {
        if (!file(bookKey).isFile) return@write null
        runCatching {
            database(bookKey)?.let { meta(it, "count")?.toIntOrNull() }
        }.getOrNull()
    }

    /** Runs [block], which may replace the book's file, with no reader on it and no handle to it. */
    fun <T> writing(bookKey: String, block: () -> T): T = lock.write {
        open.remove(bookKey)?.close()
        block()
    }

    fun remove(bookKey: String) = lock.write {
        open.remove(bookKey)?.close()
        SQLiteDatabase.deleteDatabase(file(bookKey))
        Unit
    }

    /** Null when the book is missing or was built for another source or schema version. */
    private fun database(bookKey: String): SQLiteDatabase? = synchronized(open) {
        open[bookKey] ?: file(bookKey).takeIf { it.isFile }?.let {
            val db = SQLiteDatabase.openDatabase(it.path, null, SQLiteDatabase.OPEN_READONLY)
            var current = false
            try {
                current = db.version == SCHEMA_VERSION && meta(db, "version") == HadithBooksCatalog.VERSION
            } finally {
                if (!current) db.close()
            }
            db.takeIf { current }?.also { open[bookKey] = db }
        }
    }

    private fun meta(db: SQLiteDatabase, key: String): String? =
        db.rawQuery("SELECT value FROM meta WHERE key = ?", arrayOf(key)).use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }

    private fun <T> query(bookKey: String, sql: String, vararg args: String, map: (Cursor) -> T): List<T> =
        lock.read {
            val db = database(bookKey) ?: return@read emptyList()
            db.rawQuery(sql, args).use { c ->
                val out = ArrayList<T>(c.count)
                while (c.moveToNext()) out += map(c)
                out
            }
        }

    fun sections(bookKey: String): List<HadithSection> =
        query(bookKey, "SELECT number, title, count FROM sections ORDER BY ord") {
            HadithSection(it.getInt(0), it.getString(1), it.getInt(2))
        }

    private val columns =
        "SELECT h.id, h.number, h.citation, h.section, COALESCE(s.title,''), h.ar, h.en, h.idn, h.grades " +
            "FROM hadith h LEFT JOIN sections s ON s.number = h.section "

    private fun entry(bookKey: String, c: Cursor): HadithEntry {
        val grades = JSONArray(c.getString(8))
        return HadithEntry(
            bookKey = bookKey,
            id = c.getInt(0),
            hadithNumber = c.getString(1),
            citation = if (c.isNull(2)) null else c.getString(2),
            section = c.getInt(3),
            sectionTitle = c.getString(4),
            arabic = inflate(if (c.isNull(5)) null else c.getBlob(5)),
            english = inflate(if (c.isNull(6)) null else c.getBlob(6)),
            indonesian = inflate(if (c.isNull(7)) null else c.getBlob(7)),
            grades = (0 until grades.length()).map {
                val g = grades.getJSONObject(it)
                HadithGrade(g.getString("n"), g.getString("g"))
            }
        )
    }

    fun entry(bookKey: String, id: Int): HadithEntry? =
        query(bookKey, "$columns WHERE h.id = CAST(? AS INTEGER)", id.toString()) { entry(bookKey, it) }.firstOrNull()

    fun sectionPage(bookKey: String, section: Int, offset: Int, limit: Int): List<HadithEntry> =
        query(
            bookKey,
            "$columns WHERE h.section = CAST(? AS INTEGER) ORDER BY h.id LIMIT $limit OFFSET $offset",
            section.toString()
        ) { entry(bookKey, it) }

    private fun filterSql(request: HadithSearchRequest, args: MutableList<String>): String = buildString {
        if (request.hideWeak) append(" AND h.weak = 0")
        request.gradeWord?.let {
            append(" AND h.shown_grade LIKE ?")
            args += "%$it%"
        }
    }

    /** Ids whose citation is [number]; the exact citation first, then 1599a, 1599b… for "1599". */
    fun findByNumber(bookKey: String, number: String, request: HadithSearchRequest): List<HadithMatch> {
        val args = mutableListOf<String>()
        val integer = number.toIntOrNull()
        val where = if (integer != null) {
            args += number
            args += integer.toString()
            "(h.citation = ? OR h.citation_int = CAST(? AS INTEGER))"
        } else {
            args += number
            "h.citation = ?"
        }
        val filters = filterSql(request, args)
        args += number
        return query(
            bookKey,
            "SELECT h.id, h.citation FROM hadith h WHERE $where$filters " +
                "ORDER BY h.citation != ?, length(h.citation), h.citation, h.id",
            *args.toTypedArray()
        ) { HadithMatch(bookKey, it.getInt(0), if (it.getString(1) == number) 2 else 0, 0.0) }
    }

    fun search(bookKey: String, text: HadithQuery.Text, request: HadithSearchRequest): List<HadithMatch> {
        val phraseIds = HashSet<Int>()
        // matchinfo column 0 is Arabic: a phrase counts when it is in a translation.
        query(bookKey, "SELECT docid, matchinfo(search, 'pcx') FROM search WHERE search MATCH ?", text.phrase) { c ->
            val info = ints(c.getBlob(1))
            val phrases = info[0]
            val cols = info[1]
            val inTranslation = (0 until phrases).any { p -> (1 until cols).any { info[2 + 3 * (p * cols + it)] > 0 } }
            val arabicQuery = text.words.any { w -> w.any { ch -> ch in '\u0621'..'\u064A' } }
            if (inTranslation || arabicQuery) phraseIds += c.getInt(0)
        }
        // Without this "jual beli*" would let "beliau" rank with "beli".
        val wholeIds = query(bookKey, "SELECT docid FROM search WHERE search MATCH ?", text.words.joinToString(" ")) {
            it.getInt(0)
        }.toHashSet()
        val args = mutableListOf(text.match)
        val filters = filterSql(request, args)
        return query(
            bookKey,
            "SELECT search.docid, matchinfo(search, 'pcxal') FROM search " +
                "JOIN hadith h ON h.id = search.docid WHERE search MATCH ?$filters",
            *args.toTypedArray()
        ) { c ->
            val id = c.getInt(0)
            val tier = if (id in phraseIds) 2 else if (id in wholeIds) 1 else 0
            HadithMatch(bookKey, id, tier, score(ints(c.getBlob(1))))
        }
    }

    /** Term frequency relative to the column's length (BM25 without the corpus-wide term). */
    private fun score(info: IntArray): Double {
        val phrases = info[0]
        val cols = info[1]
        val averages = 2 + 3 * phrases * cols
        val lengths = averages + cols
        var score = 0.0
        for (p in 0 until phrases) {
            var best = 0.0
            for (col in 0 until cols) {
                val hits = info[2 + 3 * (p * cols + col)]
                if (hits == 0) continue
                val average = info[averages + col].coerceAtLeast(1)
                val norm = 0.25 + 0.75 * info[lengths + col] / average
                best = maxOf(best, hits * 2.2 / (hits + 1.2 * norm))
            }
            score += best
        }
        return score
    }

    private fun ints(blob: ByteArray): IntArray {
        val buffer = ByteBuffer.wrap(blob).order(ByteOrder.nativeOrder()).asIntBuffer()
        return IntArray(buffer.remaining()).also { buffer.get(it) }
    }
}
