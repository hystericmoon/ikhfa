package com.example.data.hadithbooks

import android.database.sqlite.SQLiteDatabase
import android.util.JsonReader
import android.util.JsonToken
import com.example.data.hadithbooks.HadithTextNormalizer.Column
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream

internal const val SCHEMA_VERSION = 1

internal fun deflate(text: String): ByteArray? {
    if (text.isEmpty()) return null
    val out = ByteArrayOutputStream(text.length)
    DeflaterOutputStream(out).use { it.write(text.toByteArray(Charsets.UTF_8)) }
    return out.toByteArray()
}

internal fun inflate(blob: ByteArray?): String? =
    blob?.let { InflaterInputStream(it.inputStream()).use { s -> String(s.readBytes(), Charsets.UTF_8) } }

/**
 * Builds one book's database from its Arabic, English and Indonesian edition files. It writes to a
 * temporary file that is renamed only when complete, so a crash never leaves half a book.
 */
object HadithBookImporter {

    fun tempFile(target: File) = File(target.parentFile, target.name + ".tmp")

    fun import(
        book: HadithBook,
        sources: Map<String, File>,
        target: File,
        now: Long = System.currentTimeMillis(),
        /** Wraps the rename over [target], for a caller that may hold the old file open. */
        commit: (rename: () -> Unit) -> Unit = { it() },
        checkCancelled: () -> Unit = {}
    ) {
        target.parentFile?.mkdirs()
        val temp = tempFile(target)
        SQLiteDatabase.deleteDatabase(temp)
        var done = false
        try {
            val db = SQLiteDatabase.openOrCreateDatabase(temp, null)
            try {
                db.beginTransaction()
                try {
                    createSchema(db)
                    writeRows(db, book, sources, now, checkCancelled)
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
                db.version = SCHEMA_VERSION
            } finally {
                db.close()
            }
            checkCancelled()
            commit { if (!temp.renameTo(target)) throw IOException("Could not install ${book.key}") }
            done = true
        } finally {
            if (!done) SQLiteDatabase.deleteDatabase(temp)
        }
    }

    private fun createSchema(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE meta(key TEXT PRIMARY KEY, value TEXT NOT NULL)")
        db.execSQL("CREATE TABLE sections(number INTEGER PRIMARY KEY, title TEXT NOT NULL, count INTEGER NOT NULL, ord INTEGER NOT NULL)")
        // id is the position in the edition, starting at 1.
        db.execSQL(
            "CREATE TABLE hadith(id INTEGER PRIMARY KEY, number TEXT NOT NULL, citation TEXT, citation_int INTEGER, " +
                "section INTEGER NOT NULL, ar BLOB, en BLOB, idn BLOB, grades TEXT NOT NULL, weak INTEGER NOT NULL, shown_grade TEXT NOT NULL)"
        )
        db.execSQL("CREATE VIRTUAL TABLE search USING fts4(content=\"\", ar, en, idn, tokenize=unicode61)")
    }

    private fun writeRows(
        db: SQLiteDatabase,
        book: HadithBook,
        sources: Map<String, File>,
        now: Long,
        checkCancelled: () -> Unit
    ) {
        val readers = ArrayList<EditionReader>()
        try {
            HadithBooksCatalog.LANGUAGES.forEach { lang ->
                readers += EditionReader(sources.getValue(lang))
            }
            val (arabic, english, indonesian) = readers
            val insertRow = db.compileStatement("INSERT INTO hadith VALUES(?,?,?,?,?,?,?,?,?,?,?)")
            val insertIndex = db.compileStatement("INSERT INTO search(docid, ar, en, idn) VALUES(?,?,?,?)")
            val sectionCounts = LinkedHashMap<Int, Int>()
            var id = 0L
            var seen = 0
            while (true) {
                if (seen++ % 100 == 0) checkCancelled()
                val a = arabic.next()
                val e = english.next()
                val i = indonesian.next()
                if (a == null && e == null && i == null) break
                if (a == null || e == null || i == null || a.number != e.number || a.number != i.number) {
                    throw IOException("The ${book.key} editions do not line up at row $seen")
                }
                if (a.text.isEmpty() && e.text.isEmpty() && i.text.isEmpty()) continue
                id++
                val number = HadithCitations.number(a.number)
                val citation = if (book.key == "muslim") {
                    a.arabicNumber?.takeIf { it.isNotBlank() }?.let(HadithCitations::muslim)
                } else {
                    number
                }
                val shown = a.grades.shownGrade()
                insertRow.clearBindings()
                insertRow.bindLong(1, id)
                insertRow.bindString(2, number)
                if (citation != null) insertRow.bindString(3, citation)
                citation?.let(HadithCitations::integerPart)?.let { insertRow.bindLong(4, it.toLong()) }
                insertRow.bindLong(5, a.section.toLong())
                deflate(a.text)?.let { insertRow.bindBlob(6, it) }
                deflate(e.text)?.let { insertRow.bindBlob(7, it) }
                deflate(i.text)?.let { insertRow.bindBlob(8, it) }
                val grades = JSONArray()
                a.grades.forEach { grades.put(JSONObject().put("n", it.grader).put("g", it.grade)) }
                insertRow.bindString(9, grades.toString())
                insertRow.bindLong(10, if (shown?.isWeak == true) 1 else 0)
                insertRow.bindString(11, shown?.let { HadithTextNormalizer.fold(it.grade) }.orEmpty())
                insertRow.executeInsert()

                insertIndex.bindLong(1, id)
                insertIndex.bindString(2, HadithTextNormalizer.indexText(a.text, Column.ARABIC))
                insertIndex.bindString(3, HadithTextNormalizer.indexText(e.text, Column.ENGLISH))
                insertIndex.bindString(4, HadithTextNormalizer.indexText(i.text, Column.INDONESIAN))
                insertIndex.executeInsert()
                sectionCounts.merge(a.section) { old, new -> old + new }
            }
            if (id == 0L) throw IOException("No hadith in ${book.key}")
            db.execSQL("INSERT INTO search(search) VALUES('optimize')")
            db.execSQL("CREATE INDEX hadith_section ON hadith(section, id)")
            db.execSQL("CREATE INDEX hadith_citation ON hadith(citation_int)")

            sectionCounts.keys.sorted().forEachIndexed { ord, number ->
                db.execSQL(
                    "INSERT INTO sections VALUES(?,?,?,?)",
                    arrayOf<Any>(number, english.sections[number].orEmpty().trim(), sectionCounts.getValue(number), ord)
                )
            }
            mapOf(
                "book" to book.key,
                "version" to HadithBooksCatalog.VERSION,
                "count" to id.toString(),
                "languages" to HadithBooksCatalog.LANGUAGES.joinToString(","),
                "installedAt" to now.toString()
            ).forEach { (k, v) -> db.execSQL("INSERT INTO meta VALUES(?,?)", arrayOf<Any>(k, v)) }
        } finally {
            readers.forEach { runCatching { it.close() } }
        }
    }

    private fun MutableMap<Int, Int>.merge(key: Int, combine: (Int, Int) -> Int) {
        this[key] = this[key]?.let { combine(it, 1) } ?: 1
    }

    private class Row(
        val number: String,
        val arabicNumber: String?,
        val text: String,
        val grades: List<HadithGrade>,
        val section: Int
    )

    /** Streams one edition file; the biggest is over 9 MB, too much to hold as a JSON tree. */
    private class EditionReader(file: File) : Closeable {
        private val reader = JsonReader(file.bufferedReader(Charsets.UTF_8))
        val sections = HashMap<Int, String>()
        private var finished = false

        init {
            reader.beginObject()
            var found = false
            while (!found && reader.hasNext()) {
                when (reader.nextName()) {
                    "metadata" -> readMetadata()
                    "hadiths" -> {
                        reader.beginArray()
                        found = true
                    }
                    else -> reader.skipValue()
                }
            }
            if (!found) throw IOException("${file.name} has no hadiths")
        }

        fun next(): Row? {
            if (finished) return null
            if (!reader.hasNext()) {
                reader.endArray()
                while (reader.hasNext()) {
                    if (reader.nextName() == "metadata") readMetadata() else reader.skipValue()
                }
                reader.endObject()
                finished = true
                return null
            }
            var number: String? = null
            var arabicNumber: String? = null
            var text = ""
            var section = 0
            var grades = emptyList<HadithGrade>()
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "hadithnumber" -> number = scalar()
                    "arabicnumber" -> arabicNumber = scalar()
                    // Outer whitespace only; the words stay exactly as published.
                    "text" -> text = scalar().orEmpty().trim()
                    "grades" -> grades = readGrades()
                    "reference" -> {
                        reader.beginObject()
                        while (reader.hasNext()) {
                            if (reader.nextName() == "book") section = scalar()?.toBigDecimalOrNull()?.toInt() ?: 0
                            else reader.skipValue()
                        }
                        reader.endObject()
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            return Row(number ?: throw IOException("Hadith without a number"), arabicNumber, text, grades, section)
        }

        /** A string or number as its literal text, so "8.01" and 402.2 keep their digits. */
        private fun scalar(): String? =
            if (reader.peek() == JsonToken.NULL) {
                reader.nextNull()
                null
            } else {
                reader.nextString()
            }

        private fun readGrades(): List<HadithGrade> {
            val out = ArrayList<HadithGrade>()
            reader.beginArray()
            while (reader.hasNext()) {
                var name = ""
                var grade = ""
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "name" -> name = scalar().orEmpty()
                        "grade" -> grade = scalar().orEmpty()
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
                out += HadithGrade(name, grade)
            }
            reader.endArray()
            return out
        }

        private fun readMetadata() {
            reader.beginObject()
            while (reader.hasNext()) {
                if (reader.nextName() == "sections") {
                    reader.beginObject()
                    while (reader.hasNext()) {
                        val key = reader.nextName().toIntOrNull()
                        val title = scalar()
                        if (key != null) sections[key] = title.orEmpty()
                    }
                    reader.endObject()
                } else {
                    reader.skipValue()
                }
            }
            reader.endObject()
        }

        override fun close() = reader.close()
    }
}
