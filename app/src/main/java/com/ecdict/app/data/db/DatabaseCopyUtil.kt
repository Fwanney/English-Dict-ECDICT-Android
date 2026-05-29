package com.ecdict.app.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

object DatabaseCopyUtil {

    private const val CHUNK_SIZE = 65536
    private const val TAG = "DatabaseCopyUtil"
    private const val ZIP_ASSET = "dict.zip"
    private const val DB_NAME = DictDatabaseHelper.DATABASE_NAME

    fun copyDatabase(context: Context): Boolean {
        val dbPath = context.getDatabasePath(DB_NAME).absolutePath
        val dbFile = File(dbPath)
        val tempFile = File("$dbPath.tmp")

        if (dbFile.exists() && dbFile.length() > 0) {
            Log.d(TAG, "Database already exists: ${dbFile.length()} bytes")
            if (validateDatabase(dbFile)) {
                return true
            }
            Log.w(TAG, "Existing database is corrupt, re-extracting")
            dbFile.delete()
        }

        dbFile.parentFile?.mkdirs()
        tempFile.delete()

        try {
            val inputStream = context.assets.open(ZIP_ASSET)
            val zipStream = ZipInputStream(inputStream)

            val entry = zipStream.nextEntry
            if (entry == null) {
                Log.e(TAG, "Zip file is empty")
                zipStream.close()
                return false
            }

            val outputStream = FileOutputStream(tempFile)
            val buffer = ByteArray(CHUNK_SIZE)
            var bytesRead: Int
            var extracted = 0L

            while (zipStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
                extracted += bytesRead
            }

            outputStream.close()
            zipStream.closeEntry()
            zipStream.close()

            Log.d(TAG, "Extracted $extracted bytes from zip")

            if (tempFile.length() > 0) {
                dbFile.delete()
                if (tempFile.renameTo(dbFile)) {
                    Log.d(TAG, "Database ready: ${dbFile.length()} bytes")

                    if (validateDatabase(dbFile)) {
                        tempFile.delete()
                        return true
                    }

                    Log.e(TAG, "Validated database is corrupt")
                    dbFile.delete()
                    return false
                } else {
                    Log.e(TAG, "Failed to rename temp file")
                    tempFile.delete()
                    return false
                }
            } else {
                Log.e(TAG, "Extracted database is empty")
                tempFile.delete()
                return false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract database", e)
            tempFile.delete()
            return false
        }
    }

    private fun validateDatabase(file: File): Boolean {
        return try {
            val db = SQLiteDatabase.openDatabase(
                file.absolutePath, null, SQLiteDatabase.OPEN_READONLY
            )
            val cursor = db.rawQuery("SELECT COUNT(*) FROM stardict", null)
            val count = if (cursor.moveToFirst()) cursor.getLong(0) else 0L
            cursor.close()
            db.close()
            val valid = count > 0
            Log.d(TAG, "Database validation: $count entries, valid=$valid")
            valid
        } catch (e: Exception) {
            Log.e(TAG, "Database validation failed", e)
            false
        }
    }
}
