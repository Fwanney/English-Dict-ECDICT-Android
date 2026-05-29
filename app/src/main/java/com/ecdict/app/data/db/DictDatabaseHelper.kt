package com.ecdict.app.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DictDatabaseHelper(private val appContext: Context) : SQLiteOpenHelper(
    appContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        // Database is pre-built, copied from assets on first launch
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        appContext.getDatabasePath(DATABASE_NAME).delete()
    }

    companion object {
        const val DATABASE_NAME = "dict.db"
        const val DATABASE_VERSION = 1
    }
}
