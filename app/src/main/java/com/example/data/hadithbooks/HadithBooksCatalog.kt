package com.example.data.hadithbooks

import androidx.annotation.StringRes
import com.example.R

data class HadithFile(val language: String, val bytes: Long, val sha256: String)

data class HadithBook(
    val key: String,
    @StringRes val nameRes: Int,
    /** Used in citations: "Bukhari 52". */
    @StringRes val shortNameRes: Int,
    val arabicName: String,
    val hadithCount: Int,
    /** Compressed transfer size and installed size, both approximate. */
    val downloadMb: Int,
    val deviceMb: Int,
    val files: List<HadithFile>
) {
    val hasGrading: Boolean get() = key != "bukhari" && key != "muslim"
}

object HadithBooksCatalog {
    const val VERSION = "df57907be35291c91ad6a6691180e22ca9920784"
    val LANGUAGES = listOf("ara", "eng", "ind")

    fun url(book: HadithBook, file: HadithFile): String =
        "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@$VERSION/editions/${file.language}-${book.key}.min.json"

    private fun files(ara: Pair<Long, String>, eng: Pair<Long, String>, ind: Pair<Long, String>) =
        listOf(ara, eng, ind).zip(LANGUAGES) { (bytes, sha), lang -> HadithFile(lang, bytes, sha) }

    val books: List<HadithBook> = listOf(
        HadithBook(
            "bukhari", R.string.hadithbook_name_bukhari, R.string.hadithbook_short_bukhari, "صحيح البخاري", 7581, 4, 19,
            files(
                9409647L to "f887d8724f75fb6e1d5d29342a173af5346ad9b933173c85e6e3cb570063ea33",
                4821289L to "60f8dfcf2cb8bcd2c8e281be68d912ee153e0fc4d02ad317d33c532d3814a04f",
                6551021L to "2222688acca11b122916e302c4a409cfd22b9d4163b0641ac004c88fbc3c2661"
            )
        ),
        HadithBook(
            "muslim", R.string.hadithbook_name_muslim, R.string.hadithbook_short_muslim, "صحيح مسلم", 7397, 3, 16,
            files(
                8329204L to "2cb296f3455ff8a3da9f6a0ca3de75da675788b2fb446ad316df297838e48217",
                3940216L to "b5a04a66206b2cfaab18e2439ed2efeb824c6e179627e36a883dc060c03d4960",
                5665755L to "97a76412987c7f207d02bee4c36e752fa50a5e1e46ad6769892ed7c1491b9636"
            )
        ),
        HadithBook(
            "abudawud", R.string.hadithbook_name_abudawud, R.string.hadithbook_short_abudawud, "سنن أبي داود", 5273, 3, 12,
            files(
                6623115L to "30dd3792ea65abe7fd0be8d568809d4eac04e38cbbd588b9c6055218fe43675f",
                3589001L to "81f711c6240f517b3fce6f97ecb019c1831775297e25f1797e5785c11f61c6d8",
                4893553L to "b00cc9b74b012f3da67c7f3fe8275b61cd223707f9dba7ff68cab38d0b89a69f"
            )
        ),
        HadithBook(
            "tirmidhi", R.string.hadithbook_name_tirmidhi, R.string.hadithbook_short_tirmidhi, "جامع الترمذي", 3977, 2, 11,
            files(
                6583667L to "22b7ffbbca9beb5d4f108cc0389a3cd16917876b3ceb32993c46e1554afd871b",
                2587658L to "cf16ae15f7f6f23faab1c348d3962b49ac96e0e25cac7930b3725773bb6887f3",
                4327581L to "85ecdb090a40630cb9b7ed57b0d67f78d21479c331ea397a61a314ae78256ea8"
            )
        ),
        HadithBook(
            "nasai", R.string.hadithbook_name_nasai, R.string.hadithbook_short_nasai, "سنن النسائي", 5689, 2, 12,
            files(
                6447219L to "18294d8da9ec9a735719f26709858ac30657c1122f6a39d179f128bfc59ecb80",
                3328851L to "07f020084ecd21e647e4efd5b63e2866ab83143d68b470993eec1556e4fe8502",
                4663958L to "24c6f23371de8bef3fa7670e8bb8aa271ca53922df35513f8f373ceaf7dc3963"
            )
        ),
        HadithBook(
            "ibnmajah", R.string.hadithbook_name_ibnmajah, R.string.hadithbook_short_ibnmajah, "سنن ابن ماجه", 4342, 2, 9,
            files(
                4971752L to "495fcccdea5f2d157794d2b1bd1eaa0e0a5ff5aeb6be2d7817de8f25e3b3349c",
                2629738L to "c6966c9a02460817fec348945407b8407fcb9f0b0425022ce625792d0c22078b",
                3694254L to "9fa89db8865c4bd208db66d5f78ca220c797978ac54ab6a8b67eb8a6f96540f8"
            )
        )
    )
}
