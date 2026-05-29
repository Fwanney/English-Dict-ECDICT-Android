package com.ecdict.app

import android.app.Application
import android.util.Log
import com.ecdict.app.data.audio.Accent
import com.ecdict.app.data.audio.TtsManager
import com.ecdict.app.data.db.DatabaseCopyUtil
import com.ecdict.app.data.db.DictDatabaseHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class EcdictApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _dbReady = MutableStateFlow(false)
    val dbReady: StateFlow<Boolean> = _dbReady.asStateFlow()

    private val _dbError = MutableStateFlow<String?>(null)
    val dbError: StateFlow<String?> = _dbError.asStateFlow()

    val ttsManager by lazy { TtsManager(this) }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            try {
                Log.d(TAG, "Starting database copy...")
                val success = DatabaseCopyUtil.copyDatabase(this@EcdictApplication)
                if (success) {
                    Log.d(TAG, "Database copy completed successfully")
                    _dbReady.value = true
                } else {
                    val dbPath = getDatabasePath(DictDatabaseHelper.DATABASE_NAME).absolutePath
                    if (File(dbPath).exists() && File(dbPath).length() > 0) {
                        Log.d(TAG, "Database already exists on disk, proceeding")
                        _dbReady.value = true
                    } else {
                        _dbError.value = "Failed to prepare dictionary database"
                        Log.e(TAG, "Database copy failed and no existing database found")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Database initialization error", e)
                _dbError.value = e.message ?: "Unknown database error"
            }
        }
    }

    companion object {
        private const val TAG = "EcdictApp"
    }
}
