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
               ORDER BY
                 -- Priority 1: exact word match first
                 CASE WHEN word = ? COLLATE NOCASE THEN 0 ELSE 1 END,
                 -- Priority 2: frequency (lower bnc = more common, nulls last)
                 CASE WHEN bnc IS NULL THEN 1 ELSE 0 END,
                 bnc ASC,
                 -- Priority 3: exam tags (gk > zk > others > none)
                 CASE
                   WHEN tag LIKE '%gk%' THEN 0
                   WHEN tag LIKE '%zk%' THEN 1
                   WHEN tag IS NOT NULL AND tag != '' THEN 2
                   ELSE 3
                 END,
                 -- Priority 4: alphabetical tiebreaker
                 word COLLATE NOCASE
               LIMIT ?""",
            arrayOf(sw, sw + "￿", prefix, limit.toString())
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
               ORDER BY
                 -- Priority 1: exam tags (gk > zk > others > none)
                 CASE
                   WHEN tag LIKE '%gk%' THEN 0
                   WHEN tag LIKE '%zk%' THEN 1
                   WHEN tag IS NOT NULL AND tag != '' THEN 2
                   ELSE 3
                 END,
                 -- Priority 2: query at position 1 = absolute primary definition
                 CASE WHEN INSTR(translation, ?) = 1 THEN 0 ELSE 1 END,
                 -- Priority 3: query within first 20 chars = direct definition
                 CASE WHEN INSTR(translation, ?) BETWEEN 2 AND 20 THEN 0 ELSE 1 END,
                 -- Priority 4: frequency — common words are more likely the right answer
                 CASE WHEN bnc IS NULL THEN 1 ELSE 0 END,
                 bnc ASC,
                 -- Priority 5: alphabetical tiebreaker
                 word COLLATE NOCASE
               LIMIT ?""",
            arrayOf("%$query%", query, query, limit.toString())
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
