package com.example.data.hadithbooks

import com.example.R
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.security.MessageDigest

/** Tiny invented placeholder editions. No hadith text is ever committed. */
object HadithBooksFixtures {

    data class Row(
        val number: String,
        val arabic: String = "",
        val english: String = "",
        val indonesian: String = "",
        /** Literal JSON: 1, 8.01 or "8.01"; null leaves the field out. */
        val arabicNumber: String? = null,
        val section: Int = 1,
        val grades: List<Pair<String, String>> = emptyList()
    )

    class Fixture(val book: HadithBook, val payloads: Map<String, ByteArray>)

    fun fixture(key: String, rows: List<Row>, sections: Map<Int, String> = mapOf(0 to "", 1 to "Sample chapter")): Fixture {
        val payloads = HadithBooksCatalog.LANGUAGES.associateWith { lang ->
            val meta = JSONObject().put("name", "Sample")
                .put("sections", JSONObject().also { o -> sections.forEach { (k, v) -> o.put(k.toString(), v) } })
            val hadiths = rows.joinToString(",") { row ->
                val text = when (lang) {
                    "ara" -> row.arabic
                    "eng" -> row.english
                    else -> row.indonesian
                }
                val grades = JSONArray()
                row.grades.forEach { grades.put(JSONObject().put("name", it.first).put("grade", it.second)) }
                "{\"hadithnumber\":${row.number}," +
                    (row.arabicNumber?.let { "\"arabicnumber\":$it," } ?: "") +
                    "\"text\":${JSONObject.quote(text)},\"grades\":$grades," +
                    "\"reference\":{\"book\":${row.section},\"hadith\":1}}"
            }
            "{\"metadata\":$meta,\"hadiths\":[$hadiths]}".toByteArray()
        }
        val book = HadithBook(
            key, R.string.hadithbook_name_bukhari, R.string.hadithbook_short_bukhari, "كتاب", rows.size, 1, 1,
            HadithBooksCatalog.LANGUAGES.map { HadithFile(it, payloads.getValue(it).size.toLong(), sha(payloads.getValue(it))) }
        )
        return Fixture(book, payloads)
    }

    fun sha(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }

    fun fetch(fixtures: List<Fixture>): (String) -> ByteArrayInputStream = { url ->
        val name = url.substringAfterLast('/').removeSuffix(".min.json")
        val fixture = fixtures.first { it.book.key == name.substringAfter('-') }
        ByteArrayInputStream(fixture.payloads.getValue(name.substringBefore('-')))
    }
}
