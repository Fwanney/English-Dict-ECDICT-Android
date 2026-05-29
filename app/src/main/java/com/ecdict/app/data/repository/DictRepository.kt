package com.ecdict.app.data.repository

import android.database.sqlite.SQLiteOpenHelper
import com.ecdict.app.data.model.DictEntry
import com.ecdict.app.data.model.WordExchange
import com.ecdict.app.data.model.PosEntry

class DictRepository(private val dbHelper: SQLiteOpenHelper) {

    fun stripWord(word: String): String {
        return word.filter { it.isLetterOrDigit() }.lowercase()
    }

    fun queryWord(word: String): DictEntry? {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM stardict WHERE word = ? COLLATE NOCASE",
            arrayOf(word)
        )
        return cursor.use {
            if (it.moveToFirst()) cursorToEntry(it) else null
        }
    }

    fun searchSuggestions(prefix: String, limit: Int = 20): List<DictEntry> {
        val sw = stripWord(prefix)
        if (sw.isEmpty()) return emptyList()
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            """SELECT * FROM stardict
               WHERE sw >= ? AND sw < ?
               ORDER BY sw, word COLLATE NOCASE
               LIMIT ?""",
            arrayOf(sw, sw + "￿", limit.toString())
        )
        val results = mutableListOf<DictEntry>()
        cursor.use {
            while (it.moveToNext()) {
                results.add(cursorToEntry(it))
            }
        }
        return results
    }

    /**
     * Search by Chinese text in the translation column.
     * Used when the user types Chinese characters to find words by their Chinese meaning.
     */
    fun searchByTranslation(query: String, limit: Int = 50): List<DictEntry> {
        if (query.isBlank()) return emptyList()
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            """SELECT * FROM stardict
               WHERE translation LIKE ?
               ORDER BY word COLLATE NOCASE
               LIMIT ?""",
            arrayOf("%$query%", limit.toString())
        )
        val results = mutableListOf<DictEntry>()
        cursor.use {
            while (it.moveToNext()) {
                results.add(cursorToEntry(it))
            }
        }
        return results
    }

    /**
     * Determine if a string contains any Chinese characters.
     */
    fun containsChinese(text: String): Boolean {
        return text.any { it in '一'..'鿿' || it in '㐀'..'䶿' }
    }

    fun lookupLemma(inflected: String): String? {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT lemma FROM lemmas WHERE inflected = ? COLLATE NOCASE",
            arrayOf(inflected.lowercase())
        )
        return cursor.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }

    fun getTotalCount(): Long {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM stardict", null)
        return cursor.use {
            if (it.moveToFirst()) it.getLong(0) else 0
        }
    }

    fun getWordAtOffset(offset: Long): DictEntry? {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM stardict ORDER BY word LIMIT 1 OFFSET ?",
            arrayOf(offset.toString())
        )
        return cursor.use {
            if (it.moveToFirst()) cursorToEntry(it) else null
        }
    }

    fun getWordsByTag(tag: String, limit: Int = 100, offset: Int = 0): List<DictEntry> {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM stardict WHERE tag LIKE ? ORDER BY word COLLATE NOCASE LIMIT ? OFFSET ?",
            arrayOf("%$tag%", limit.toString(), offset.toString())
        )
        val results = mutableListOf<DictEntry>()
        cursor.use {
            while (it.moveToNext()) {
                results.add(cursorToEntry(it))
            }
        }
        return results
    }

    fun getTagCount(tag: String): Int {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT COUNT(*) FROM stardict WHERE tag LIKE ?",
            arrayOf("%$tag%")
        )
        return cursor.use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
    }

    fun getDailyWordsByTags(tags: Set<String>, count: Int, seed: Long): List<DictEntry> {
        if (tags.isEmpty()) return emptyList()
        val db = dbHelper.readableDatabase
        val likeClauses = tags.joinToString(" OR ") { "tag LIKE ?" }
        val tagParams = tags.map { "%$it%" }.toTypedArray()

        // Get actual matching row count so OFFSET stays in range
        val countCursor = db.rawQuery(
            "SELECT COUNT(*) FROM stardict WHERE ($likeClauses)", tagParams
        )
        val totalMatching = countCursor.use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        if (totalMatching == 0) return emptyList()

        val results = mutableListOf<DictEntry>()
        for (i in 0 until count) {
            val offset = ((seed + i * 7919) % totalMatching).toInt()
            val params = (tagParams.toList() + offset.toString()).toTypedArray()
            val cursor = db.rawQuery(
                "SELECT * FROM stardict WHERE ($likeClauses) ORDER BY word COLLATE NOCASE LIMIT 1 OFFSET ?",
                params
            )
            cursor.use {
                if (it.moveToFirst()) {
                    results.add(cursorToEntry(it))
                }
            }
        }
        return results
    }

    private fun cursorToEntry(cursor: android.database.Cursor): DictEntry {
        return DictEntry(
            id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
            word = cursor.getString(cursor.getColumnIndexOrThrow("word")),
            phonetic = cursor.getString(cursor.getColumnIndexOrThrow("phonetic")),
            definition = cursor.getString(cursor.getColumnIndexOrThrow("definition")),
            translation = cursor.getString(cursor.getColumnIndexOrThrow("translation")),
            pos = cursor.getString(cursor.getColumnIndexOrThrow("pos")),
            collins = cursor.getInt(cursor.getColumnIndexOrThrow("collins")),
            oxford = cursor.getInt(cursor.getColumnIndexOrThrow("oxford")),
            tag = cursor.getString(cursor.getColumnIndexOrThrow("tag")),
            bnc = if (cursor.isNull(cursor.getColumnIndexOrThrow("bnc"))) null
                   else cursor.getInt(cursor.getColumnIndexOrThrow("bnc")),
            frq = if (cursor.isNull(cursor.getColumnIndexOrThrow("frq"))) null
                   else cursor.getInt(cursor.getColumnIndexOrThrow("frq")),
            exchange = cursor.getString(cursor.getColumnIndexOrThrow("exchange")),
            detail = cursor.getString(cursor.getColumnIndexOrThrow("detail")),
            audio = cursor.getString(cursor.getColumnIndexOrThrow("audio"))
        )
    }
}
